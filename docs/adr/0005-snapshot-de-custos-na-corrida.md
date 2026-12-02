# 0005. Snapshot dos parâmetros de custo em cada corrida

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

O custo de uma corrida depende de três valores que mudam com o tempo: o **consumo** do veículo (o entregador pode corrigir de 35 para 38 km/l), o **combustível** e o **preço do litro** (muda de um dia para o outro). Se o custo fosse calculado na hora da consulta, a partir dos valores atuais, corrigir o consumo do veículo hoje mudaria retroativamente o lucro de meses atrás.

## Decisão

Cada corrida grava, no momento do registro:

- `combustivel`, `preco_litro` e `consumo_km_por_litro` usados no cálculo;
- os resultados `litros` e `custo_combustivel`.

Relatórios somam os valores gravados e nunca recalculam.

## Alternativas consideradas

- **Calcular na consulta.** Menos colunas, mas o histórico muda sozinho e os relatórios ficam inconsistentes ao longo do tempo.
- **Versionar veículos e preços.** Preserva o histórico, mas é bem mais complexo do que o problema exige.

## Consequências

- O histórico é estável e auditável: dá para saber exatamente por que uma corrida custou R$ 1,22.
- Se o entregador **quiser** corrigir corridas antigas (ex.: errou o preço do litro do dia), precisa excluir e registrar de novo. Uma ação de "recalcular jornada" está no roadmap.
- Há redundância intencional de dados (o preço do litro está na jornada e em cada corrida).
