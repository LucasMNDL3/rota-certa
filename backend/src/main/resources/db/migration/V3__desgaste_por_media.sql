-- =====================================================================
-- RotaCerta - desgaste passa a ser uma média fixa por tipo de veículo (ADR 0009)
-- Os itens cadastrados por veículo (V2) deixam de existir. As colunas de
-- snapshot da corrida (custo_desgaste_km, custo_desgaste) continuam valendo.
-- =====================================================================

drop table veiculo_item_desgaste;
