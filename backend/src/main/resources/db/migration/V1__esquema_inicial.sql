-- =====================================================================
-- RotaCerta - esquema inicial
-- Documentação: docs/modelo-de-dados.md
-- =====================================================================

create table entregador (
    id          uuid         primary key,
    nome        varchar(120) not null,
    email       varchar(160) not null,
    senha_hash  varchar(100) not null,
    criado_em   timestamptz  not null,
    constraint uk_entregador_email unique (email),
    constraint ck_entregador_email_minusculo check (email = lower(email))
);

create table veiculo (
    id             uuid         primary key,
    entregador_id  uuid         not null references entregador (id) on delete cascade,
    apelido        varchar(60)  not null,
    tipo           varchar(20)  not null check (tipo in ('MOTO', 'CARRO')),
    marca          varchar(60),
    modelo         varchar(60),
    ano            integer      check (ano between 1950 and 2100),
    placa          varchar(7),
    ativo          boolean      not null default true,
    criado_em      timestamptz  not null
);

create index ix_veiculo_entregador on veiculo (entregador_id);

create table veiculo_consumo (
    veiculo_id    uuid          not null references veiculo (id) on delete cascade,
    combustivel   varchar(20)   not null check (combustivel in ('GASOLINA', 'ETANOL', 'DIESEL', 'GNV')),
    km_por_litro  numeric(6, 2) not null check (km_por_litro between 1 and 100),
    primary key (veiculo_id, combustivel)
);

create table jornada (
    id                 uuid          primary key,
    entregador_id      uuid          not null references entregador (id) on delete cascade,
    data               date          not null,
    veiculo_padrao_id  uuid          references veiculo (id),
    combustivel        varchar(20)   not null check (combustivel in ('GASOLINA', 'ETANOL', 'DIESEL', 'GNV')),
    preco_litro        numeric(6, 3) not null check (preco_litro > 0),
    observacao         varchar(500),
    criado_em          timestamptz   not null,
    constraint uk_jornada_entregador_data unique (entregador_id, data)
);

create table corrida (
    id                    uuid             primary key,
    entregador_id         uuid             not null references entregador (id) on delete cascade,
    jornada_id            uuid             not null references jornada (id) on delete cascade,
    veiculo_id            uuid             not null references veiculo (id),
    origem_endereco       varchar(300),
    origem_latitude       double precision,
    origem_longitude      double precision,
    destino_endereco      varchar(300),
    destino_latitude      double precision,
    destino_longitude     double precision,
    distancia_km          numeric(8, 2)    not null check (distancia_km > 0),
    duracao_minutos       integer          check (duracao_minutos >= 0),
    modo_distancia        varchar(20)      not null check (modo_distancia in ('ROTA_CALCULADA', 'MANUAL')),
    combustivel           varchar(20)      not null check (combustivel in ('GASOLINA', 'ETANOL', 'DIESEL', 'GNV')),
    preco_litro           numeric(6, 3)    not null check (preco_litro > 0),
    consumo_km_por_litro  numeric(6, 2)    not null check (consumo_km_por_litro > 0),
    litros                numeric(8, 3)    not null check (litros >= 0),
    custo_combustivel     numeric(10, 2)   not null check (custo_combustivel >= 0),
    valor_recebido        numeric(10, 2)   check (valor_recebido >= 0),
    plataforma            varchar(40),
    observacao            varchar(500),
    registrada_em         timestamptz      not null
);

create index ix_corrida_jornada on corrida (jornada_id);
create index ix_corrida_entregador on corrida (entregador_id);
create index ix_corrida_veiculo on corrida (veiculo_id);

create table despesa (
    id             uuid           primary key,
    entregador_id  uuid           not null references entregador (id) on delete cascade,
    jornada_id     uuid           not null references jornada (id) on delete cascade,
    categoria      varchar(30)    not null check (categoria in (
                       'ALIMENTACAO', 'MANUTENCAO', 'PEDAGIO', 'ESTACIONAMENTO',
                       'LAVAGEM', 'CELULAR_INTERNET', 'OUTROS')),
    descricao      varchar(200),
    valor          numeric(10, 2) not null check (valor > 0),
    registrada_em  timestamptz    not null
);

create index ix_despesa_jornada on despesa (jornada_id);
create index ix_despesa_entregador on despesa (entregador_id);
