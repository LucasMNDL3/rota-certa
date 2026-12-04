# 0014. Situação do veículo pela agenda, com marcação à mão para o que a agenda não sabe

- **Status:** Aceito
- **Data:** 2026-12-04

## Contexto

Na planilha da frota, a aba de disponibilidade é atualizada à mão: alguém escreve se o carro está em uso, livre ou na oficina. No RotaCerta, quase tudo isso já sai da agenda: o veículo está em uso quando tem uma viagem marcada naquele horário. Faltavam dois casos que a agenda não conhece:

- o veículo saiu sem portaria no sistema (um uso de última hora);
- o veículo está na oficina.

Sistemas de frota resolvem isso de jeitos diferentes. O Fleetio guarda um campo de situação livre por veículo (ativo, na oficina, fora de serviço). O Motive troca a situação numa lista e recusa escalar um veículo indisponível.

## Decisão

1. A situação mostrada continua vindo **da agenda**: em viagem quando há viagem no horário, disponível quando não há.
2. Para o que a agenda não sabe, o veículo ganha uma **indisponibilidade marcada à mão**, com motivo (`EM_USO` ou `MANUTENCAO`), início (o momento da marcação) e previsão de volta opcional. Ela fica em três colunas do próprio `veiculo`, sem histórico.
3. A marcação vale como um compromisso da agenda: o veículo **não entra em viagem que cruze** o período de início até a previsão (ou até ser liberado, sem previsão). A recusa volta na mesma lista de `choques` dos conflitos de horário e aparece no aviso antecipado do formulário.
4. Passada a previsão, o veículo volta sozinho para a escala. Trocar só a previsão mantém o início; trocar o motivo recomeça agora.

## Alternativas consideradas

- **Campo de situação livre, como na planilha:** duplicaria o que a agenda já sabe e ficaria desatualizado. Um carro marcado "livre" com viagem marcada no mesmo horário é o erro que o sistema existe para evitar.
- **Só avisar, sem recusar:** seria mais flexível, mas um carro na oficina escalado por engano é exatamente o problema. O Motive também recusa.
- **Tabela de indisponibilidades com histórico, como os afastamentos:** mais completa, mas pede um cadastro a mais para cada ida à oficina. Fica para quando houver manutenção preventiva.

## Consequências

- Um clique numa lista tira o veículo da escala, e a mesma lista o devolve.
- Sem previsão, o veículo fica fora até alguém liberar. A tela de disponibilidade mostra "Sem previsão de volta" para lembrar disso.
- Não há histórico de idas à oficina: só a marcação atual.
