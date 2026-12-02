import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Carregando, Superficie, Vazio } from '../../components/ui'
import { hojeIso, somarDias } from '../../lib/datas'
import { formatarDataLonga } from '../../lib/formatar'
import type { JornadaEntrada } from '../../types/api'
import { FormJornada } from '../jornadas/FormJornada'
import { JornadaDetalhe } from '../jornadas/JornadaDetalhe'

/** Tela inicial: a jornada de hoje, ou o convite para abri-la. */
export function HojePage() {
  const queryClient = useQueryClient()
  const hoje = hojeIso()
  const inicio = somarDias(hoje, -30)

  const veiculos = useQuery({ queryKey: chaves.veiculos(), queryFn: () => api.veiculos.listar() })
  const jornadas = useQuery({ queryKey: chaves.jornadas(inicio, hoje), queryFn: () => api.jornadas.listar(inicio, hoje) })

  const abrir = useMutation({
    mutationFn: (dados: JornadaEntrada) => api.jornadas.abrir(dados),
    onSuccess: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todasJornadas }),
        queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
      ]),
  })

  if (veiculos.isPending || jornadas.isPending) return <Carregando />
  if (veiculos.isError) return <Aviso>{mensagemDeErro(veiculos.error)}</Aviso>
  if (jornadas.isError) return <Aviso>{mensagemDeErro(jornadas.error)}</Aviso>

  const jornadaDeHoje = jornadas.data.find((j) => j.data === hoje)
  if (jornadaDeHoje) return <JornadaDetalhe jornada={jornadaDeHoje} titulo="Hoje" />

  if (veiculos.data.length === 0) {
    return (
      <div>
        <h1 className="text-3xl font-extrabold tracking-tight">Boas-vindas ao RotaCerta</h1>
        <p className="mt-1 text-asfalto-suave">Primeiro passo: diga com o que você roda.</p>
        <div className="mt-6">
          <Vazio
            titulo="Cadastre seu veículo"
            texto="Com o consumo da sua moto ou carro, o RotaCerta calcula o combustível de cada corrida."
            acao={
              <Link
                to="/veiculos?novo=1"
                className="inline-flex min-h-12 items-center rounded-lg bg-placa px-5 font-semibold text-white hover:bg-placa-escura"
              >
                Cadastrar veículo
              </Link>
            }
          />
        </div>
      </div>
    )
  }

  // A jornada mais recente sugere veículo, combustível e preço, que costumam se repetir
  const ultima = jornadas.data[0]

  return (
    <div>
      <h1 className="text-3xl font-extrabold tracking-tight">{formatarDataLonga(hoje)}</h1>
      <p className="mt-1 text-asfalto-suave">Abra o dia informando o combustível e quanto pagou no litro.</p>
      <Superficie className="mt-6 p-4 sm:p-6">
        <FormJornada
          veiculos={veiculos.data}
          dataFixa
          padrao={{
            data: hoje,
            veiculoPadraoId: ultima?.veiculoPadraoId ?? veiculos.data[0].id,
            combustivel: ultima?.combustivel,
            precoLitro: ultima?.precoLitro,
          }}
          rotuloEnviar="Começar o dia"
          enviando={abrir.isPending}
          aoEnviar={(dados) => abrir.mutate(dados)}
        />
        {abrir.isError && (
          <div className="mt-4">
            <Aviso>{mensagemDeErro(abrir.error)}</Aviso>
          </div>
        )}
      </Superficie>
    </div>
  )
}
