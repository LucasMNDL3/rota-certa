# 0009. Desgaste do veículo por média fixa para moto e carro

- **Status:** Substituído por [0013](0013-desgaste-por-tipo-de-veiculo-da-frota.md)
- **Data:** 2026-12-02
- **Substitui:** [0008](0008-custo-de-desgaste-por-itens.md)

## Contexto

A versão 0.2.0 pedia que o entregador cadastrasse cada item de desgaste do veículo (pneus, óleo, revisão, desvalorização) com custo e durabilidade em km ([ADR 0008](0008-custo-de-desgaste-por-itens.md)). Na prática, isso exige informação que a maioria dos entregadores não tem à mão e deixa o cadastro longo. O dono do produto preferiu uma **média direta**, aplicada automaticamente e visível no recibo da corrida.

## Decisão

1. O desgaste por km é uma **média fixa por tipo de veículo**:

   | Tipo | Média | Composição aproximada |
   |---|---|---|
   | Moto | **R$ 0,20/km** | manutenção (óleo, revisões, freios, relação) ~R$ 0,07 + pneus ~R$ 0,03 + desvalorização ~R$ 0,10 |
   | Carro | **R$ 0,30/km** | manutenção ~R$ 0,08 + pneus ~R$ 0,035 + desvalorização ~R$ 0,18 |

2. Seguro e IPVA ficam de fora, porque dependem do tempo e não dos km rodados.
3. Os valores vêm da configuração (`rotacerta.desgaste.moto-por-km` e `carro-por-km`, ou as variáveis `DESGASTE_MOTO_POR_KM` e `DESGASTE_CARRO_POR_KM`), para serem atualizados sem mudar código.
4. A corrida continua guardando a média usada e o valor calculado (snapshot, [ADR 0005](0005-snapshot-de-custos-na-corrida.md)). Mudar a configuração não altera corridas antigas.
5. A tabela `veiculo_item_desgaste` é removida (migração V3).

## Fontes das estimativas (pesquisa em dezembro de 2026)

- Moto:
  - troca de óleo a cada 1.000 a 2.000 km, de R$ 50 a R$ 100 (Diário do Comércio);
  - três primeiras revisões de uma moto econômica somando cerca de R$ 570, kit de relação de cerca de R$ 180 e pneu traseiro de cerca de R$ 295 (Vrum, outubro de 2026);
  - depreciação de cerca de R$ 813 por mês e manutenção de cerca de R$ 200 por mês para um motoboy (AutoPapo, novembro de 2025). A desvalorização adotada aqui (R$ 0,10/km) é mais conservadora que essa reportagem.
- Carro:
  - jogo de quatro pneus de compacto entre R$ 800 e R$ 1.600, com vida útil de 30.000 a 40.000 km em uso intensivo, e manutenção de R$ 3.600 por ano em 60.000 km, ou R$ 0,06/km (NaPista, 2026);
  - reserva de R$ 200 a R$ 500 por mês para manutenção de motoristas profissionais (Guardar Dinheiro, 2026);
  - depreciação de um carro popular de cerca de R$ 8.500 por ano (ValorFinal, 2026). Rodando uns 48.000 km por ano, dá cerca de R$ 0,18/km.

## Alternativas consideradas

- **Manter os itens por veículo (ADR 0008).** Mais preciso para quem sabe os números, mas pouco usado na prática.
- **Média configurável por veículo.** Possível evolução: um campo opcional no veículo que, quando preenchido, substitui a média do tipo.

## Consequências

- Zero esforço de cadastro: todo veículo já sai com desgaste.
- A média não reflete diferenças entre modelos (uma moto 110 cc custa menos que uma 300 cc). O roadmap prevê a média configurável por veículo.
- As corridas registradas com a versão 0.2.0 mantêm o desgaste calculado pelos itens da época.
