# Modelo de dados

O esquema é criado e evoluído exclusivamente por migrações Flyway em [`backend/src/main/resources/db/migration`](../backend/src/main/resources/db/migration). O Hibernate roda com `ddl-auto: validate` e falha na inicialização se as entidades JPA divergirem das tabelas ([ADR 0007](adr/0007-migracoes-com-flyway.md)).

## Diagrama entidade-relacionamento

```mermaid
erDiagram
    ENTREGADOR ||--o{ VEICULO : possui
    ENTREGADOR ||--o{ JORNADA : trabalha
    VEICULO ||--|{ VEICULO_CONSUMO : "consome"
    VEICULO ||--o{ VEICULO_ITEM_DESGASTE : "se desgasta em"
    VEICULO |o--o{ JORNADA : "é padrão de"
    JORNADA ||--o{ CORRIDA : contém
    JORNADA ||--o{ DESPESA : contém
    VEICULO ||--o{ CORRIDA : "realiza"

    ENTREGADOR {
        uuid id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        timestamptz criado_em
    }
    VEICULO {
        uuid id PK
        uuid entregador_id FK
        varchar apelido
        varchar tipo "MOTO | CARRO"
        varchar marca
        varchar modelo
        int ano
        varchar placa
        boolean ativo
        timestamptz criado_em
    }
    VEICULO_CONSUMO {
        uuid veiculo_id PK,FK
        varchar combustivel PK "GASOLINA | ETANOL | DIESEL | GNV"
        numeric km_por_litro
    }
    VEICULO_ITEM_DESGASTE {
        uuid veiculo_id PK,FK
        int posicao PK
        varchar nome
        numeric custo
        int durabilidade_km
    }
    JORNADA {
        uuid id PK
        uuid entregador_id FK
        date data "única por entregador"
        uuid veiculo_padrao_id FK
        varchar combustivel
        numeric preco_litro
        varchar observacao
        timestamptz criado_em
    }
    CORRIDA {
        uuid id PK
        uuid entregador_id FK
        uuid jornada_id FK
        uuid veiculo_id FK
        varchar origem_endereco
        varchar destino_endereco
        numeric distancia_km
        int duracao_minutos
        varchar modo_distancia "ROTA_CALCULADA | MANUAL"
        varchar combustivel "snapshot"
        numeric preco_litro "snapshot"
        numeric consumo_km_por_litro "snapshot"
        numeric litros
        numeric custo_combustivel
        numeric custo_desgaste_km "snapshot"
        numeric custo_desgaste
        numeric valor_recebido
        varchar plataforma
        timestamptz registrada_em
    }
    DESPESA {
        uuid id PK
        uuid entregador_id FK
        uuid jornada_id FK
        varchar categoria
        varchar descricao
        numeric valor
        timestamptz registrada_em
    }
```

## Dicionário de dados

### `entregador`

| Coluna | Tipo | Regra |
|---|---|---|
| `id` | `uuid` | Gerado pela aplicação |
| `nome` | `varchar(120)` | Obrigatório |
| `email` | `varchar(160)` | Obrigatório, armazenado em minúsculas, único (RN01) |
| `senha_hash` | `varchar(100)` | Hash BCrypt (RNF01) |
| `criado_em` | `timestamptz` | |

### `veiculo` e `veiculo_consumo`

| Coluna | Tipo | Regra |
|---|---|---|
| `tipo` | `varchar(20)` | `MOTO` ou `CARRO`. Define o perfil de rota usado na API de mapas. |
| `ativo` | `boolean` | `false` = desativado (RN09). Não existe exclusão física. |
| `veiculo_consumo.combustivel` | `varchar(20)` | `GASOLINA`, `ETANOL`, `DIESEL` ou `GNV`. Um carro flex tem duas linhas. |
| `veiculo_consumo.km_por_litro` | `numeric(6,2)` | Entre 1 e 100 (RN04). Para GNV, km por m³. |
| `veiculo_item_desgaste.posicao` | `integer` | Ordem do item na lista, como o entregador cadastrou |
| `veiculo_item_desgaste.custo` | `numeric(12,2)` | Quanto custa repor o item. Maior que zero. |
| `veiculo_item_desgaste.durabilidade_km` | `integer` | A cada quantos km o item é reposto, de 1 a 1.000.000 (RN16) |

### `jornada`

| Coluna | Tipo | Regra |
|---|---|---|
| `data` | `date` | Única por entregador: `unique (entregador_id, data)` (RN03) |
| `veiculo_padrao_id` | `uuid` | Opcional. Usado quando a corrida não informa veículo (RN05). |
| `combustivel`, `preco_litro` | `varchar(20)`, `numeric(6,3)` | Combustível e preço do litro do dia (RN06). Três casas porque postos usam R$ 6,299. |

### `corrida`

| Coluna | Tipo | Regra |
|---|---|---|
| `origem_*`, `destino_*` | `varchar(300)`, `double precision` | Endereço como o provedor de mapas devolveu, mais as coordenadas. Nulos no modo manual. |
| `distancia_km` | `numeric(8,2)` | Maior que zero |
| `modo_distancia` | `varchar(20)` | `ROTA_CALCULADA` (API de mapas) ou `MANUAL` (RF08) |
| `combustivel`, `preco_litro`, `consumo_km_por_litro` | | **Snapshot** dos valores usados no cálculo (RN08) |
| `litros` | `numeric(8,3)` | `distancia ÷ consumo` (RN07) |
| `custo_combustivel` | `numeric(10,2)` | `distancia × preço ÷ consumo` (RN07) |
| `custo_desgaste_km` | `numeric(8,4)` | **Snapshot** do custo de desgaste por km do veículo (RN16). Zero em corridas anteriores à versão 0.2.0. |
| `custo_desgaste` | `numeric(10,2)` | `distancia × custo_desgaste_km` (RN17) |
| `valor_recebido` | `numeric(10,2)` | Opcional (RN11) |

### `despesa`

| Coluna | Tipo | Regra |
|---|---|---|
| `categoria` | `varchar(30)` | `ALIMENTACAO`, `MANUTENCAO`, `PEDAGIO`, `ESTACIONAMENTO`, `LAVAGEM`, `CELULAR_INTERNET`, `OUTROS` (RN10) |
| `valor` | `numeric(10,2)` | Maior que zero (RN14) |

## Integridade referencial

- Apagar um entregador apaga em cascata veículos, jornadas, corridas e despesas.
- Apagar uma jornada apaga em cascata as corridas e despesas dela (RF15).
- `corrida.veiculo_id` **não** tem cascata: o veículo é protegido enquanto houver corridas, por isso só é desativado (RN09).
- `corrida.entregador_id` e `despesa.entregador_id` são redundantes com a jornada, de propósito: permitem filtrar por dono com um índice simples, sem `join`, em todas as consultas (RN02).
