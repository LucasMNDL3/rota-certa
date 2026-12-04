import { Link } from 'react-router'
import { dataEHora, diasDaSemana } from '../../lib/datas'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarDataLonga, formatarDiaMes, formatarPeriodo } from '../../lib/formatar'
import type { Afastamento, Motorista, Viagem } from '../../types/api'

/** A semana em lista, dia por dia, para telas estreitas. Cada viagem aparece no dia da saída. */
export function ListaDaAgenda({
  segunda,
  viagens,
  afastamentos,
  motoristas,
}: {
  segunda: string
  viagens: Viagem[]
  afastamentos: Afastamento[]
  motoristas: Motorista[]
}) {
  const nomes = new Map(motoristas.map((motorista) => [motorista.id, motorista.nome]))
  const validas = viagens.filter((viagem) => viagem.situacao !== 'CANCELADA')

  return (
    <div className="grid gap-5">
      {afastamentos.length > 0 && (
        <section aria-labelledby="titulo-afastados">
          <h2 id="titulo-afastados" className="text-sm font-bold text-asfalto-suave">
            Afastados nesta semana
          </h2>
          <ul className="mt-2 grid gap-2">
            {afastamentos.map((afastamento) => (
              <li key={afastamento.id} className="flex items-center gap-3 rounded-lg border border-linha bg-white px-3 py-2">
                <span className="faixa-de-obra h-8 w-1.5 shrink-0 rounded-sm" aria-hidden="true" />
                <span className="font-semibold">{nomes.get(afastamento.motoristaId) ?? 'Motorista'}</span>
                <span className="text-sm text-asfalto-suave">
                  {NOMES_AFASTAMENTO[afastamento.tipo]},{' '}
                  {afastamento.inicio === afastamento.fim
                    ? formatarDiaMes(afastamento.inicio)
                    : `${formatarDiaMes(afastamento.inicio)} a ${formatarDiaMes(afastamento.fim)}`}
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}

      {diasDaSemana(segunda).map((dia) => {
        const doDia = validas.filter((viagem) => dataEHora(viagem.saida).data === dia)
        return (
          <section key={dia} aria-label={formatarDataLonga(dia)}>
            <h2 className="font-bold">{formatarDataLonga(dia)}</h2>
            {doDia.length === 0 ? (
              <p className="mt-1 text-sm text-asfalto-suave">Nenhuma saída.</p>
            ) : (
              <ul className="mt-2 grid gap-2">
                {doDia.map((viagem) => (
                  <li key={viagem.id}>
                    <Link
                      to={`/viagens/${viagem.id}`}
                      className="block rounded-lg bg-placa p-1 text-white hover:brightness-110"
                    >
                      <span className="block rounded-md border-2 border-white/90 px-3 py-2">
                        <span className="block text-lg font-extrabold leading-tight">{descreverDestinos(viagem.destinos)}</span>
                        <span className="block text-sm text-white/85">
                          {formatarPeriodo(viagem.saida, viagem.retorno)}. {viagem.veiculo.prefixo} com {viagem.motorista.nome}
                          {viagem.passageiros.length > 0 && `, ${viagem.passageiros.length} passageiro(s)`}
                        </span>
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </section>
        )
      })}
    </div>
  )
}
