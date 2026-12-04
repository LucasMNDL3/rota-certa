-- =====================================================================
-- RotaCerta 1.2 - operação da frota no dia a dia
--
-- 1. Portaria: o número do documento que autoriza a viagem, como na planilha da frota.
-- 2. Indisponibilidade do veículo marcada à mão: em uso fora da agenda ou em manutenção.
-- 3. Veículo preferido do motorista, sugerido ao agendar.
-- Documentação: docs/modelo-de-dados.md e docs/adr/0014.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Portaria da viagem: opcional e única quando informada (RN29)
-- ---------------------------------------------------------------------
alter table viagem add column portaria varchar(20);
alter table viagem add constraint ck_viagem_portaria_maiuscula check (portaria = upper(portaria));
create unique index uk_viagem_portaria on viagem (portaria) where portaria is not null;

-- ---------------------------------------------------------------------
-- 2. Veículo em uso fora da agenda ou em manutenção (RN30)
--    Vale de "desde" até a previsão de liberação; sem previsão, até o administrador liberar.
-- ---------------------------------------------------------------------
alter table veiculo add column indisponivel_motivo varchar(20);
alter table veiculo add column indisponivel_desde timestamptz;
alter table veiculo add column indisponivel_ate timestamptz;
alter table veiculo add constraint ck_veiculo_indisponivel_motivo
    check (indisponivel_motivo in ('EM_USO', 'MANUTENCAO'));
alter table veiculo add constraint ck_veiculo_indisponivel_completo
    check ((indisponivel_motivo is null) = (indisponivel_desde is null)
           and (indisponivel_ate is null or indisponivel_motivo is not null));
alter table veiculo add constraint ck_veiculo_indisponivel_previsao
    check (indisponivel_ate is null or indisponivel_ate > indisponivel_desde);

-- ---------------------------------------------------------------------
-- 3. Veículo preferido do motorista (RN33): só uma sugestão, não reserva o veículo
-- ---------------------------------------------------------------------
alter table motorista add column veiculo_preferido_id uuid references veiculo (id) on delete set null;
