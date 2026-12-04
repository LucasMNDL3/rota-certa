# 0010. Transformar o controle de entregadores em gestão de frota

- **Status:** Aceito
- **Data:** 2026-12-04

## Contexto

Até a versão 0.4, o RotaCerta era o controle de custos de um entregador autônomo: cada pessoa tinha conta, cadastrava os próprios veículos, abria uma jornada por dia e registrava corridas com o custo de combustível e desgaste.

O dono do produto passou a precisar de outra coisa: organizar uma **frota**, com prefixo por veículo, motoristas e passageiros, e uma agenda que não aceite horários em conflito. Os motoristas não usam o sistema; quem escala é um administrador.

Boa parte do que existia continua útil: o cadastro de veículos com consumo por combustível, o cálculo de combustível e desgaste, a integração com mapas, o visor de bomba e a arquitetura hexagonal. O que não serve mais é a ideia de "conta por pessoa" e de "jornada por dia".

## Decisão

1. A versão **1.0** troca o domínio no mesmo repositório. O histórico do Git mostra a evolução, e a versão de entregadores fica no commit `e259aa2` (tag `v0.4.0`).
2. A unidade de trabalho passa a ser a **viagem**: um veículo, um motorista, passageiros, saída, destinos em ordem e um período (saída e retorno). O custo continua sendo calculado e guardado na viagem, com a mesma lógica de snapshot do [ADR 0005](0005-snapshot-de-custos-na-corrida.md).
3. Módulos:

   | Módulo | 0.x | 1.0 |
   |---|---|---|
   | `conta` | entregador com cadastro público | administrador único ([ADR 0012](0012-administrador-unico-definido-no-ambiente.md)) |
   | `veiculo` | moto ou carro de um entregador | veículo da frota com prefixo, tipo de frota, lugares e CNH exigida |
   | `motorista` | não existia | motoristas, CNH e afastamentos |
   | `passageiro` | não existia | passageiros |
   | `jornada`, `corrida`, `despesa` | dia de trabalho, corridas e gastos | substituídos por `viagem` (viagens e despesas da viagem) |
   | `mapa` | rota entre dois pontos | rota com várias paradas e perfil de veículo pesado |
   | `relatorio` | lucro por jornada e período | custo por período, veículo, motorista e dia |

4. A migração `V4__gestao_de_frota.sql` apaga jornadas, corridas e despesas, mantém os veículos (com prefixo gerado V-01, V-02… e "moto" convertido em "carro") e cria as tabelas novas.
5. A rota passa a ter **várias paradas**: saída, destinos na ordem e, se marcado, a volta. Caminhões e guinchos usam o perfil `driving-hgv` do OpenRouteService, que respeita restrições para veículos pesados.

## Alternativas consideradas

- **Repositório novo para a frota.** Deixaria a versão de entregadores intacta, mas perderia a história da evolução, que é justamente o que interessa num portfólio. A tag preserva a versão antiga.
- **Manter jornadas e corridas e somar a agenda.** Duas formas de registrar uso de veículo confundiriam o administrador, e "lucro do dia" não faz sentido para uma frota sem receita por viagem.

## Consequências

- O núcleo de cálculo (combustível, desgaste, `BigDecimal`, snapshot) foi reaproveitado sem mudança de regra.
- Quem atualizar um banco da versão 0.x perde as jornadas e corridas. Isso foi aceito porque eram dados de teste.
- Os ADRs 0001 a 0007 continuam valendo; onde falam de "corrida", leia "viagem".
