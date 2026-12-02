# 0008. Custo de desgaste do veículo por itens com durabilidade em km

- **Status:** Substituído por [0009](0009-desgaste-por-media-por-tipo-de-veiculo.md)
- **Data:** 2026-12-02

## Contexto

Considerar só o combustível subestima o custo real de uma corrida. Pneus, troca de óleo, kit de relação, revisões e a própria desvalorização do veículo também são consumidos a cada km. Numa moto de entrega, esses itens costumam custar por km tanto quanto a gasolina, às vezes mais. O entregador precisa de um número que ele consiga montar com o que já sabe: quanto custa trocar cada coisa e de quanto em quanto tempo troca.

## Decisão

1. Cada veículo tem uma lista de **itens de desgaste**, cada um com nome, custo para repor e durabilidade em km.
2. O **custo de desgaste por km** do veículo é a soma de `custo ÷ durabilidade` de cada item. Cada parcela usa 6 casas e a soma é arredondada para 4 casas (RN16).
3. Cada corrida calcula `desgaste = distância × custo por km` (2 casas) e guarda **a taxa e o valor** como snapshot, seguindo o [ADR 0005](0005-snapshot-de-custos-na-corrida.md) (RN17).
4. Saldo da corrida, lucro líquido e custo por km passam a considerar `combustível + desgaste`.
5. Custos que dependem do tempo, e não do km (IPVA, seguro), entram como item com a durabilidade igual aos km rodados no período. Ex.: IPVA de R$ 400 por ano, rodando 30.000 km por ano.

## Alternativas consideradas

- **Um único campo "custo por km".** Mais simples, mas obriga o entregador a fazer a conta de cabeça e esconde de onde vem o número.
- **Itens por tempo (mensais) e por km.** Mais fiel para IPVA e seguro, mas exige estimar km por mês e ratear por corrida, o que complica o modelo para um ganho pequeno. Pode virar um ADR futuro.
- **Calcular o desgaste na consulta, sem snapshot.** Descartado pelo mesmo motivo do ADR 0005: editar o veículo mudaria o histórico.

## Consequências

- O custo por corrida fica muito mais próximo do real, e o entregador vê o peso de cada item no cadastro do veículo.
- Corridas registradas antes desta versão ficam com desgaste zero, porque não havia taxa para guardar.
- A tela de cadastro ficou mais longa. As sugestões de itens (pneus, óleo, relação, revisão, freios, desvalorização) reduzem a digitação.
