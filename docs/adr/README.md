# Registros de Decisão de Arquitetura (ADRs)

Cada ADR registra **uma** decisão relevante: o contexto em que foi tomada, o que foi decidido e as consequências, inclusive as negativas. O formato segue a proposta de [Michael Nygard](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions).

ADRs não são editados depois de aceitos. Se uma decisão mudar, um novo ADR a substitui e o antigo recebe o status *Substituído*.

| Nº | Decisão | Status |
|---|---|---|
| [0001](0001-monorepo.md) | Monorepo com backend e frontend | Aceito |
| [0002](0002-arquitetura-hexagonal-por-modulo.md) | Arquitetura hexagonal organizada por módulo de negócio | Aceito |
| [0003](0003-openrouteservice-atras-de-porta.md) | OpenRouteService como provedor de mapas, isolado atrás de uma porta | Aceito |
| [0004](0004-autenticacao-jwt-stateless.md) | Autenticação stateless com JWT via OAuth2 Resource Server | Aceito |
| [0005](0005-snapshot-de-custos-na-corrida.md) | Snapshot dos parâmetros de custo em cada corrida | Aceito |
| [0006](0006-bigdecimal-para-dinheiro-e-medidas.md) | `BigDecimal` para dinheiro e medidas | Aceito |
| [0007](0007-migracoes-com-flyway.md) | Esquema versionado com Flyway e Hibernate em modo `validate` | Aceito |
| [0008](0008-custo-de-desgaste-por-itens.md) | Custo de desgaste do veículo por itens com durabilidade em km | Substituído por 0009 |
| [0009](0009-desgaste-por-media-por-tipo-de-veiculo.md) | Desgaste do veículo por média fixa para moto e carro | Substituído por 0013 |
| [0010](0010-de-entregadores-para-gestao-de-frota.md) | Transformar o controle de entregadores em gestão de frota | Aceito |
| [0011](0011-choque-de-horario-na-aplicacao-e-no-banco.md) | Impedir choque de horário na aplicação e no banco | Aceito |
| [0012](0012-administrador-unico-definido-no-ambiente.md) | Administrador único, definido nas variáveis de ambiente | Aceito |
| [0013](0013-desgaste-por-tipo-de-veiculo-da-frota.md) | Média de desgaste por tipo de veículo da frota | Aceito |
| [0014](0014-situacao-do-veiculo-pela-agenda-com-marcacao-a-mao.md) | Situação do veículo pela agenda, com marcação à mão para o que a agenda não sabe | Aceito |
| [0015](0015-tabelas-editaveis-na-linha.md) | Tabelas densas que se editam na linha, como a planilha da frota | Aceito |

## Modelo para novos ADRs

```markdown
# NNNN. Título no imperativo

- **Status:** Proposto | Aceito | Substituído por NNNN
- **Data:** AAAA-MM-DD

## Contexto
Qual problema ou força motivou a decisão?

## Decisão
O que foi decidido.

## Alternativas consideradas
O que mais foi avaliado e por que não foi escolhido.

## Consequências
O que fica mais fácil, o que fica mais difícil.
```
