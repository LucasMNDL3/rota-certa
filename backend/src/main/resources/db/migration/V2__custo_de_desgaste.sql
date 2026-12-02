-- =====================================================================
-- RotaCerta - custo de desgaste do veículo (RF16, RN16, RN17, ADR 0008)
-- =====================================================================

-- Itens que se desgastam com o uso: pneus, óleo, revisão, desvalorização...
-- Custo por km do item = custo ÷ durabilidade_km. O veículo soma todos.
create table veiculo_item_desgaste (
    veiculo_id       uuid           not null references veiculo (id) on delete cascade,
    posicao          integer        not null check (posicao >= 0),
    nome             varchar(60)    not null,
    custo            numeric(12, 2) not null check (custo > 0),
    durabilidade_km  integer        not null check (durabilidade_km between 1 and 1000000),
    primary key (veiculo_id, posicao)
);

-- Snapshot na corrida: a taxa usada e o valor calculado (RN08).
-- Corridas registradas antes desta versão ficam com desgaste zero.
alter table corrida
    add column custo_desgaste_km numeric(8, 4) not null default 0 check (custo_desgaste_km >= 0),
    add column custo_desgaste    numeric(10, 2) not null default 0 check (custo_desgaste >= 0);
