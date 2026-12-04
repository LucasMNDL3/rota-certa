# 0011. Impedir choque de horário na aplicação e no banco

- **Status:** Aceito
- **Data:** 2026-12-04

## Contexto

A regra central da agenda: um veículo, um motorista ou um passageiro não podem estar em duas viagens que se cruzam (RN20 a RN22), e motorista afastado não é escalado (RN13).

Conferir isso só na aplicação tem uma falha conhecida: duas requisições simultâneas leem a agenda, as duas veem o horário livre e as duas gravam. Conferir só no banco resolve a concorrência, mas a mensagem de erro seria genérica ("violação de restrição") e só apareceria um choque por vez.

## Decisão

As regras ficam em **duas camadas**, cada uma com um papel:

1. **Aplicação: mensagem e lista completa.** O `ViagemServico` busca as viagens válidas que cruzam o período e monta a lista de choques (veículo, motorista, cada passageiro e afastamentos), com textos como "O veículo V-01 já está em uso 10/12 das 07:00 às 12:00 (viagem para Anápolis)". A API responde `409` com todos de uma vez, no campo `choques` do Problem Details. A mesma consulta alimenta `GET /api/viagens/disponibilidade`, que a tela usa para bloquear as opções antes de salvar.
2. **Banco: garantia sob concorrência.** O PostgreSQL recusa duas viagens válidas do mesmo veículo, ou do mesmo motorista, com períodos que se cruzam:

   ```sql
   constraint ex_viagem_veiculo_sem_choque
       exclude using gist (veiculo_id with =, tstzrange(saida, retorno, '[)') with &&)
       where (not cancelada)
   ```

   A extensão `btree_gist` permite usar `=` em `uuid` dentro de um índice GiST. Afastamentos têm uma restrição parecida, com `daterange`. Se a restrição disparar, o `TratadorDeErros` traduz o nome dela em mensagem (`409`).

O intervalo é **semiaberto** (`[)`): inclui a saída e exclui o retorno, no banco e no `Periodo` do domínio. Quem volta às 12:00 não choca com quem sai às 12:00 (RN23).

## Alternativas consideradas

- **Bloqueio pessimista (`SELECT ... FOR UPDATE`) por veículo e motorista.** Funciona, mas espalha a regra pelo código de persistência e exige cuidado com a ordem dos bloqueios para não travar.
- **Isolamento `SERIALIZABLE`.** Resolve, ao custo de tentar de novo quando a transação falha, num caso que é raro.
- **Só a aplicação.** Mais simples e com risco real de choque gravado.

## Consequências

- A agenda fica correta mesmo com duas pessoas salvando ao mesmo tempo, e o teste `BancoImpedeChoqueIT` prova isso gravando direto no banco.
- O choque de **passageiros** fica só na aplicação: a restrição exigiria copiar o período para a tabela `viagem_passageiro`. Uma corrida simultânea com o mesmo passageiro é muito improvável no uso de um administrador só.
- O PostgreSQL passa a ser requisito (exclusion constraints não existem em todos os bancos), o que já era o caso.
