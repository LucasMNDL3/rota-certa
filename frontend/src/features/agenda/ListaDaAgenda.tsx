import { Link } from 'react-router'
import { dataEHora, diasDaSemana } from '../../lib/datas'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarDataLonga, formatarDiaMes, formatarPeriodo } from '../../lib/formatar'
import type { Afastamento, Motorista, Viagem } from '../../types/api'
import { ESTILO_VIAGEM } from './estiloDaViagem'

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
          <h2 id="titulo-afastados" className="text-sm font-bold text-grafite-suave">
            Afastados nesta semana
          </h2>
          <ul className="mt-2 grid gap-2">
            {afastamentos.map((afastamento) => (
              <li key={afastamento.id} className="flex items-center gap-3 rounded-lg border border-linha bg-white px-3 py-2">
                <span className="hachura h-8 w-1.5 shrink-0 rounded-sm ring-1 ring-inset ring-linha-forte" aria-hidden="true" />
                <span className="font-semibold">{nomes.get(afastamento.motoristaId) ?? 'Motorista'}</span>
                <span className="text-sm text-grafite-suave">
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
            <h2 className="font-bold [font-stretch:112.5%]">{formatarDataLonga(dia)}</h2>
            {doDia.length === 0 ? (
              <p className="mt-1 text-sm text-grafite-suave">Nenhuma saída.</p>
            ) : (
              <ul className="mt-2 grid gap-2">
                {doDia.map((viagem) => (
                  <li key={viagem.id}>
                    <Link
                      to={`/viagens/${viagem.id}`}
                      className="flex overflow-hidden rounded-lg border border-linha bg-white transition-colors hover:border-linha-forte"
                    >
                      <span className={`w-1.5 shrink-0 ${ESTILO_VIAGEM[viagem.situacao].barra}`} aria-hidden="true" />
                      <span className="block min-w-0 px-3 py-2.5">
                        <span className="block text-base font-bold leading-tight [font-stretch:112.5%]">{descreverDestinos(viagem.destinos)}</span>
                        <span className="mt-0.5 block text-sm text-grafite-suave">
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
