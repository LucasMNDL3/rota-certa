import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronRight, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, CabecalhoDePagina, Carregando, Selo, Superficie, Vazio } from '../../components/ui'
import { cnhVencidaEm } from '../../lib/cnh'
import { hojeIso, somarDias } from '../../lib/datas'
import { formatarDiaMes } from '../../lib/formatar'
import type { Motorista, MotoristaEntrada } from '../../types/api'
import { FormMotorista } from './FormMotorista'
import { situacaoDoMotorista, type SituacaoMotorista } from './situacaoMotorista'

export function MotoristasPage() {
  const queryClient = useQueryClient()
  const [novo, setNovo] = useState(false)
  const [mostrarInativos, setMostrarInativos] = useState(false)
  const hoje = hojeIso()

  const motoristas = useQuery({
    queryKey: chaves.motoristas(mostrarInativos),
    queryFn: () => api.motoristas.listar(mostrarInativos),
  })
  const filtroHoje = { de: hoje, ate: hoje }
  const viagensDeHoje = useQuery({ queryKey: chaves.viagens(filtroHoje), queryFn: () => api.viagens.listar(filtroHoje) })
  const afastamentosDeHoje = useQuery({
    queryKey: chaves.afastamentosNoPeriodo(hoje, hoje),
    queryFn: () => api.afastamentos.noPeriodo(hoje, hoje),
  })

  const cadastrar = useMutation({
    mutationFn: (dados: MotoristaEntrada) => api.motoristas.cadastrar(dados),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: chaves.todosMotoristas })
      setNovo(false)
    },
  })

  return (
    <div>
      <CabecalhoDePagina
        titulo="Motoristas"
        descricao="CNH, afastamentos e como cada motorista está hoje."
        acoes={
          !novo && (
            <Botao variante="secundario" icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setNovo(true)}>
              Cadastrar
            </Botao>
          )
        }
      />

      {novo && (
        <Superficie className="mt-4 max-w-3xl p-4 sm:p-6">
          <p className="mb-4 text-lg font-bold">Novo motorista</p>
          <FormMotorista enviando={cadastrar.isPending} aoEnviar={(d) => cadastrar.mutate(d)} aoCancelar={() => setNovo(false)} />
          {cadastrar.isError && (
            <div className="mt-4">
              <Aviso>{mensagemDeErro(cadastrar.error)}</Aviso>
            </div>
          )}
        </Superficie>
      )}

      <label className="mt-5 flex min-h-11 w-fit cursor-pointer items-center gap-2 text-sm font-semibold text-asfalto-suave">
        <input
          type="checkbox"
          checked={mostrarInativos}
          onChange={(evento) => setMostrarInativos(evento.target.checked)}
          className="size-5 accent-placa"
        />
        Mostrar desativados
      </label>

      {motoristas.isPending ? (
        <Carregando />
      ) : motoristas.isError ? (
        <Aviso>{mensagemDeErro(motoristas.error)}</Aviso>
      ) : motoristas.data.length === 0 ? (
        !novo && (
          <Vazio
            titulo="Nenhum motorista cadastrado"
            texto="Cadastre os motoristas com a categoria e a validade da CNH para escalá-los nas viagens."
            acao={<Botao onClick={() => setNovo(true)}>Cadastrar motorista</Botao>}
          />
        )
      ) : (
        <ul className="mt-2 grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
          {motoristas.data.map((motorista) => (
            <li key={motorista.id}>
              <CartaoMotorista
                motorista={motorista}
                hoje={hoje}
                situacao={situacaoDoMotorista(motorista.id, viagensDeHoje.data ?? [], afastamentosDeHoje.data ?? [])}
              />
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

function CartaoMotorista({ motorista, hoje, situacao }: { motorista: Motorista; hoje: string; situacao: SituacaoMotorista }) {
  const vencida = cnhVencidaEm(motorista.validadeCnh, hoje)
  const venceLogo = !vencida && motorista.validadeCnh <= somarDias(hoje, 30)

  return (
    <Link
      to={`/motoristas/${motorista.id}`}
      className={`flex h-full items-start gap-3 rounded-xl border border-linha bg-white p-4 hover:border-asfalto-suave ${motorista.ativo ? '' : 'opacity-70'}`}
    >
      <div className="min-w-0 flex-1">
        <p className="truncate text-lg font-bold">{motorista.nome}</p>
        <div className="mt-1.5 flex flex-wrap gap-1.5">
          <Selo>CNH {motorista.categoriaCnh}</Selo>
          {vencida && <Selo tom="prejuizo">CNH vencida em {formatarDiaMes(motorista.validadeCnh)}</Selo>}
          {venceLogo && <Selo tom="faixa">CNH vence em {formatarDiaMes(motorista.validadeCnh)}</Selo>}
          {!motorista.ativo && <Selo tom="prejuizo">Desativado</Selo>}
        </div>
        <p className="mt-3 text-sm">
          {situacao.tipo === 'livre' ? (
            <span className="text-asfalto-suave">Livre hoje</span>
          ) : (
            <span className={situacao.tipo === 'afastado' ? 'font-semibold text-prejuizo' : 'font-semibold text-placa-escura'}>
              {situacao.texto}
            </span>
          )}
        </p>
      </div>
      <ChevronRight className="mt-1 size-5 shrink-0 text-asfalto-suave" aria-hidden="true" />
    </Link>
  )
}
