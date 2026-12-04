# Modelo de dados

O esquema é criado e evoluído exclusivamente por migrações Flyway em [`backend/src/main/resources/db/migration`](../backend/src/main/resources/db/migration). O Hibernate roda com `ddl-auto: validate` e falha na inicialização se as entidades JPA divergirem das tabelas ([ADR 0007](adr/0007-migracoes-com-flyway.md)).

| Migração | O que faz |
|---|---|
| `V1__esquema_inicial.sql` | Esquema da versão 0.x (entregadores, jornadas, corridas) |
| `V2__custo_de_desgaste.sql`, `V3__desgaste_por_media.sql` | Desgaste do veículo na versão 0.x |
| `V4__gestao_de_frota.sql` | Versão 1.0: remove jornadas, corridas e despesas antigas; administrador; frota; motoristas; afastamentos; passageiros; viagens; restrições de exclusão |

## Diagrama entidade-relacionamento

```mermaid
erDiagram
    VEICULO ||--|{ VEICULO_CONSUMO : "consome"
    VEICULO ||--o{ VIAGEM : "faz"
    VEICULO |o--o{ MOTORISTA : "é o preferido de"
    MOTORISTA ||--o{ VIAGEM : "dirige"
    MOTORISTA ||--o{ AFASTAMENTO : "fica fora em"
    VIAGEM ||--|{ VIAGEM_DESTINO : "passa por"
    VIAGEM ||--o{ VIAGEM_PASSAGEIRO : "leva"
    PASSAGEIRO ||--o{ VIAGEM_PASSAGEIRO : "vai em"
    VIAGEM ||--o{ DESPESA : "gera"

    ADMINISTRADOR {
        uuid id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        timestamptz criado_em
    }
    VEICULO {
        uuid id PK
        varchar prefixo UK
        varchar tipo "CARRO | CAMINHONETE | VAN | CAMINHAO | GUINCHO"
        varchar marca
        varchar modelo
        int ano
        varchar placa
        int lugares
        varchar cnh_categoria "B | C | D | E"
        boolean ativo
        varchar indisponivel_motivo "EM_USO | MANUTENCAO"
        timestamptz indisponivel_desde
        timestamptz indisponivel_ate
        timestamptz criado_em
    }
    VEICULO_CONSUMO {
        uuid veiculo_id PK, FK
        varchar combustivel PK
        numeric km_por_litro
    }
    MOTORISTA {
        uuid id PK
        varchar nome
        varchar telefone
        varchar cnh_categoria
        date cnh_validade
        boolean ativo
        uuid veiculo_preferido_id FK
        timestamptz criado_em
    }
    AFASTAMENTO {
        uuid id PK
        uuid motorista_id FK
        varchar tipo "FERIAS | ATESTADO | FOLGA | LICENCA | OUTRO"
        date inicio
        date fim
        varchar observacao
        timestamptz criado_em
    }
    PASSAGEIRO {
        uuid id PK
        varchar nome
        varchar documento UK
        varchar telefone
        boolean ativo
        timestamptz criado_em
    }
    VIAGEM {
        uuid id PK
        uuid veiculo_id FK
        uuid motorista_id FK
        timestamptz saida
        timestamptz retorno
        varchar origem_endereco
        boolean retorna_a_origem
        numeric distancia_km
        varchar modo_distancia
        varchar combustivel
        numeric preco_litro
        numeric consumo_km_por_litro
        numeric custo_desgaste_km
        numeric litros
        numeric custo_combustivel
        numeric custo_desgaste
        boolean cancelada
        timestamptz criada_em
    }
    VIAGEM_DESTINO {
        uuid viagem_id PK, FK
        int ordem PK
        varchar endereco
        float latitude
        float longitude
    }
    VIAGEM_PASSAGEIRO {
        uuid viagem_id PK, FK
        uuid passageiro_id PK, FK
    }
    DESPESA {
        uuid id PK
        uuid viagem_id FK
        varchar categoria
        varchar descricao
        numeric valor
        timestamptz registrada_em
    }
```

## Dicionário de dados

### `administrador`

A única conta do sistema, criada e atualizada na inicialização a partir do `.env` (RN01).

| Coluna | Tipo | Regra |
|---|---|---|
| `email` | `varchar(160)` | Único, sempre em minúsculas (`check`) |
| `senha_hash` | `varchar(100)` | BCrypt |

### `veiculo` e `veiculo_consumo`

| Coluna | Tipo | Regra |
|---|---|---|
| `prefixo` | `varchar(20)` | Único e em maiúsculas (RN02) |
| `tipo` | `varchar(20)` | `CARRO`, `CAMINHONETE`, `VAN`, `CAMINHAO` ou `GUINCHO` |
| `lugares` | `integer` | Passageiros além do motorista, de 0 a 60 (RN03) |
| `cnh_categoria` | `varchar(2)` | `B`, `C`, `D` ou `E`; com mais de 8 lugares, `D` ou `E` (`check`, RN11) |
| `placa` | `varchar(7)` | Opcional, padrão antigo ou Mercosul, sem hífen |
| `ativo` | `boolean` | Veículos não são apagados (RN05) |
| `indisponivel_motivo`, `indisponivel_desde`, `indisponivel_ate` | `varchar(20)`, `timestamptz` | Em uso fora da agenda ou em manutenção, marcado à mão (RN30). Motivo e início andam juntos (`check`); a previsão de volta é opcional e depois do início |
| `veiculo_consumo.km_por_litro` | `numeric(6,2)` | De 1 a 100 (RN04) |

### `motorista`

| Coluna | Tipo | Regra |
|---|---|---|
| `cnh_categoria` | `varchar(2)` | `A`, `B`, `C`, `D`, `E`, `AB`, `AC`, `AD` ou `AE` |
| `cnh_validade` | `date` | Precisa valer até o último dia de cada viagem (RN12) |
| `veiculo_preferido_id` | `uuid` | Opcional; `on delete set null`. Só uma sugestão ao agendar (RN33) |

### `afastamento`

| Coluna | Tipo | Regra |
|---|---|---|
| `inicio`, `fim` | `date` | Dias inteiros, fim inclusive, `fim >= inicio` |
| `observacao` | `varchar(300)` | Obrigatória no tipo `OUTRO` (RN15, conferido pelo domínio) |
| restrição `ex_afastamento_sem_sobreposicao` | `exclude using gist` | Um motorista não tem dois afastamentos no mesmo dia (RN14) |

### `passageiro`

| Coluna | Tipo | Regra |
|---|---|---|
| `documento` | `varchar(20)` | Opcional, só letras e números; índice único parcial (`where documento is not null`, RN16) |

### `viagem`, `viagem_destino` e `viagem_passageiro`

| Coluna | Tipo | Regra |
|---|---|---|
| `portaria` | `varchar(20)` | Opcional, em maiúsculas (`check`); índice único parcial `uk_viagem_portaria` (`where portaria is not null`, RN29) |
| `saida`, `retorno` | `timestamptz` | `retorno > saida` (`check`); no máximo 31 dias (domínio, RN18) |
| `origem_*`, `viagem_destino.*` | | Local de saída e destinos; coordenadas só quando a rota veio do mapa |
| `viagem_destino.ordem` | `integer` | Ordem da visita, de 0 a 9 (RN17) |
| `retorna_a_origem` | `boolean` | A distância inclui a volta |
| `distancia_km` | `numeric(8,2)` | Maior que zero |
| `combustivel`, `preco_litro`, `consumo_km_por_litro`, `custo_desgaste_km` | | Snapshot dos parâmetros de custo (RN08) |
| `litros`, `custo_combustivel`, `custo_desgaste` | `numeric` | Custo calculado ao salvar (RN07, RN25) |
| `cancelada`, `motivo_cancelamento`, `cancelada_em` | | Cancelada não ocupa a agenda (RN24) |
| restrição `ex_viagem_veiculo_sem_choque` | `exclude using gist` | `(veiculo_id with =, tstzrange(saida, retorno, '[)') with &&) where (not cancelada)` (RN20, RN23) |
| restrição `ex_viagem_motorista_sem_choque` | `exclude using gist` | O mesmo para `motorista_id` (RN21) |

O choque de passageiros (RN22) é conferido só pela aplicação ([ADR 0011](adr/0011-choque-de-horario-na-aplicacao-e-no-banco.md)).

### `despesa`

| Coluna | Tipo | Regra |
|---|---|---|
| `categoria` | `varchar(30)` | `ALIMENTACAO`, `HOSPEDAGEM`, `PEDAGIO`, `ESTACIONAMENTO`, `MANUTENCAO`, `LAVAGEM` ou `OUTROS` (RN27) |
| `valor` | `numeric(10,2)` | Maior que zero |

Apagar uma viagem apaga os destinos, os passageiros dela e as despesas (`on delete cascade`).
