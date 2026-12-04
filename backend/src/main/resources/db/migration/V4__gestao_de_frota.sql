-- =====================================================================
-- RotaCerta 1.0 - gestão de frota
--
-- O sistema deixa de ser um controle de corridas por entregador e passa a ser a agenda de uma frota,
-- organizada por um administrador único. Jornadas, corridas e despesas da versão 0.x são removidas;
-- os veículos ficam, com prefixo gerado (V-01, V-02...) e tipo "moto" convertido em "carro".
-- Documentação: docs/modelo-de-dados.md e docs/adr/0010 a 0013.
-- =====================================================================

-- Restrições de exclusão com "=" em colunas uuid precisam do btree_gist (extensão "trusted" do PostgreSQL)
create extension if not exists btree_gist;

-- ---------------------------------------------------------------------
-- 1. Sai o modelo de entregadores
-- ---------------------------------------------------------------------
drop table despesa;
drop table corrida;
drop table jornada;

alter table veiculo drop column entregador_id;
drop table entregador;

-- O administrador é criado na inicialização a partir de ADMIN_EMAIL e ADMIN_SENHA (ADR 0012)
create table administrador (
    id          uuid         primary key,
    nome        varchar(120) not null,
    email       varchar(160) not null,
    senha_hash  varchar(100) not null,
    criado_em   timestamptz  not null,
    constraint uk_administrador_email unique (email),
    constraint ck_administrador_email_minusculo check (email = lower(email))
);

-- ---------------------------------------------------------------------
-- 2. Veículo da frota: prefixo, tipos de frota, lugares e CNH exigida
-- ---------------------------------------------------------------------
alter table veiculo add column prefixo varchar(20);
update veiculo
set prefixo = numerados.prefixo
from (select id, 'V-' || lpad((row_number() over (order by criado_em, id))::text, 2, '0') as prefixo
      from veiculo) as numerados
where veiculo.id = numerados.id;
alter table veiculo alter column prefixo set not null;
alter table veiculo add constraint uk_veiculo_prefixo unique (prefixo);
alter table veiculo add constraint ck_veiculo_prefixo_maiusculo check (prefixo = upper(prefixo));
alter table veiculo drop column apelido;

alter table veiculo drop constraint veiculo_tipo_check;
update veiculo set tipo = 'CARRO' where tipo = 'MOTO';
alter table veiculo add constraint ck_veiculo_tipo
    check (tipo in ('CARRO', 'CAMINHONETE', 'VAN', 'CAMINHAO', 'GUINCHO'));

-- Lugares para passageiros, sem contar o motorista (RN03)
alter table veiculo add column lugares integer not null default 4;
alter table veiculo alter column lugares drop default;
alter table veiculo add constraint ck_veiculo_lugares check (lugares between 0 and 60);

-- Categoria mínima de CNH para dirigir o veículo (RN11)
alter table veiculo add column cnh_categoria varchar(2) not null default 'B';
alter table veiculo alter column cnh_categoria drop default;
alter table veiculo add constraint ck_veiculo_cnh_categoria check (cnh_categoria in ('B', 'C', 'D', 'E'));
alter table veiculo add constraint ck_veiculo_mais_de_8_lugares_exige_d
    check (lugares <= 8 or cnh_categoria in ('D', 'E'));

-- ---------------------------------------------------------------------
-- 3. Motoristas e afastamentos
-- ---------------------------------------------------------------------
create table motorista (
    id             uuid         primary key,
    nome           varchar(120) not null,
    telefone       varchar(20),
    cnh_categoria  varchar(2)   not null
                   check (cnh_categoria in ('A', 'B', 'C', 'D', 'E', 'AB', 'AC', 'AD', 'AE')),
    cnh_validade   date         not null,
    ativo          boolean      not null default true,
    criado_em      timestamptz  not null
);

create table afastamento (
    id            uuid         primary key,
    motorista_id  uuid         not null references motorista (id) on delete cascade,
    tipo          varchar(20)  not null check (tipo in ('FERIAS', 'ATESTADO', 'FOLGA', 'LICENCA', 'OUTRO')),
    inicio        date         not null,
    fim           date         not null,
    observacao    varchar(300),
    criado_em     timestamptz  not null,
    constraint ck_afastamento_periodo check (fim >= inicio),
    -- Um motorista não tem dois afastamentos no mesmo dia ('[]': o último dia também conta)
    constraint ex_afastamento_sem_sobreposicao
        exclude using gist (motorista_id with =, daterange(inicio, fim, '[]') with &&)
);

create index ix_afastamento_periodo on afastamento (inicio, fim);

-- ---------------------------------------------------------------------
-- 4. Passageiros
-- ---------------------------------------------------------------------
create table passageiro (
    id         uuid         primary key,
    nome       varchar(120) not null,
    documento  varchar(20),
    telefone   varchar(20),
    ativo      boolean      not null default true,
    criado_em  timestamptz  not null
);

-- Documento é opcional, mas único quando informado (RN16)
create unique index uk_passageiro_documento on passageiro (documento) where documento is not null;

-- ---------------------------------------------------------------------
-- 5. Viagens
-- ---------------------------------------------------------------------
create table viagem (
    id                    uuid             primary key,
    veiculo_id            uuid             not null references veiculo (id),
    motorista_id          uuid             not null references motorista (id),
    saida                 timestamptz      not null,
    retorno               timestamptz      not null,
    origem_endereco       varchar(300)     not null,
    origem_latitude       double precision,
    origem_longitude      double precision,
    retorna_a_origem      boolean          not null,
    distancia_km          numeric(8, 2)    not null check (distancia_km > 0),
    duracao_minutos       integer          check (duracao_minutos >= 0),
    modo_distancia        varchar(20)      not null check (modo_distancia in ('ROTA_CALCULADA', 'MANUAL')),
    combustivel           varchar(20)      not null check (combustivel in ('GASOLINA', 'ETANOL', 'DIESEL', 'GNV')),
    preco_litro           numeric(6, 3)    not null check (preco_litro > 0),
    consumo_km_por_litro  numeric(6, 2)    not null check (consumo_km_por_litro > 0),
    custo_desgaste_km     numeric(8, 4)    not null check (custo_desgaste_km >= 0),
    litros                numeric(9, 3)    not null check (litros >= 0),
    custo_combustivel     numeric(10, 2)   not null check (custo_combustivel >= 0),
    custo_desgaste        numeric(10, 2)   not null check (custo_desgaste >= 0),
    observacao            varchar(500),
    cancelada             boolean          not null default false,
    motivo_cancelamento   varchar(300),
    cancelada_em          timestamptz,
    criada_em             timestamptz      not null,
    constraint ck_viagem_retorno_depois_da_saida check (retorno > saida),
    -- Choque de horário (RN20, RN21, RN23): '[)' inclui a saída e exclui o retorno, então quem volta
    -- às 12:00 não choca com quem sai às 12:00. Viagens canceladas não ocupam a agenda (RN24).
    constraint ex_viagem_veiculo_sem_choque
        exclude using gist (veiculo_id with =, tstzrange(saida, retorno, '[)') with &&) where (not cancelada),
    constraint ex_viagem_motorista_sem_choque
        exclude using gist (motorista_id with =, tstzrange(saida, retorno, '[)') with &&) where (not cancelada)
);

create index ix_viagem_periodo on viagem (saida, retorno);

-- Destinos na ordem da visita
create table viagem_destino (
    viagem_id  uuid             not null references viagem (id) on delete cascade,
    ordem      integer          not null check (ordem >= 0),
    endereco   varchar(300)     not null,
    latitude   double precision,
    longitude  double precision,
    primary key (viagem_id, ordem)
);

-- O choque de horário dos passageiros (RN22) é conferido pela aplicação
create table viagem_passageiro (
    viagem_id      uuid not null references viagem (id) on delete cascade,
    passageiro_id  uuid not null references passageiro (id),
    primary key (viagem_id, passageiro_id)
);

create index ix_viagem_passageiro_passageiro on viagem_passageiro (passageiro_id);

-- ---------------------------------------------------------------------
-- 6. Despesas, agora da viagem
-- ---------------------------------------------------------------------
create table despesa (
    id             uuid           primary key,
    viagem_id      uuid           not null references viagem (id) on delete cascade,
    categoria      varchar(30)    not null check (categoria in (
                       'ALIMENTACAO', 'HOSPEDAGEM', 'PEDAGIO', 'ESTACIONAMENTO',
                       'MANUTENCAO', 'LAVAGEM', 'OUTROS')),
    descricao      varchar(200),
    valor          numeric(10, 2) not null check (valor > 0),
    registrada_em  timestamptz    not null
);

create index ix_despesa_viagem on despesa (viagem_id);
