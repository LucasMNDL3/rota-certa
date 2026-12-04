# Changelog

Mudanças relevantes do projeto. O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o versionamento segue o [SemVer](https://semver.org/lang/pt-BR/).

## [1.2.0] - 2026-12-04

### Adicionado

- **Portarias:** as viagens do mês numa tabela, uma linha por viagem, com as colunas da planilha da frota (portaria, passageiros, cidades, saída e retorno, veículo e placa, motorista, situação). Busca, filtro por situação, ordenação por coluna e navegação de mês em mês.
- Troca de **veículo e motorista direto na linha** da tabela, numa lista que já apaga quem está ocupado e diz por quê. A gravação passa pelas mesmas regras de uma edição (`PATCH /api/viagens/{id}/escala`).
- Campo **portaria** na viagem: opcional, único e sugerido com o próximo número (`GET /api/viagens/proxima-portaria`).
- **Duplicar** uma viagem: a nova nasce igual, com o próximo número de portaria.
- **Registrar retorno** quando o veículo volta antes do previsto, liberando o resto do horário (`POST /api/viagens/{id}/retorno`).
- **Disponibilidade:** veículos e motoristas com a situação agora ou num horário escolhido (disponível, em viagem com portaria e hora da volta, em uso, em manutenção, afastado, conferir CNH) e um atalho para agendar com o recurso preenchido.
- Veículo **em uso fora da agenda** ou **em manutenção**, com previsão de volta opcional. Enquanto marcado, não entra em viagens ([ADR 0014](docs/adr/0014-situacao-do-veiculo-pela-agenda-com-marcacao-a-mao.md)).
- **Veículo preferido** do motorista e veículo **mais usado** nos últimos 90 dias. Ao agendar, escolher o motorista já marca esse veículo, se estiver livre.

### Alterado

- Visual de sistema de escritório: cantos quase retos, controles de 36 px no computador, tabelas densas e menu lateral agrupado em Operação, Cadastros e Custos ([ADR 0015](docs/adr/0015-tabelas-editaveis-na-linha.md)).
- Veículos e motoristas aparecem em tabela, com o filtro "Ativos | Desativados" no lugar da caixa "Mostrar desativados".
- Agendar uma viagem é um clique só: o custo é calculado ao salvar, e "Ver o custo antes" continua disponível.
- A situação usa forma, cor e texto juntos, para não depender só da cor.

## [1.1.0] - 2026-12-04

### Alterado

- Nova identidade visual em grafite, laranja e branco: menu lateral grafite, botão principal laranja com texto escuro, campos e selos redesenhados e a fonte Archivo, mais larga nos títulos, no lugar da Overpass.
- Nova marca: quadrado laranja com o ponto de saída e o "certo" da rota conferida.
- Agenda da semana: cada viagem ocupa os dias que toca, com hora, destino e quem vai escritos. Viagens do mesmo dia ficam uma embaixo da outra. Marcadas aparecem em grafite, em andamento em laranja e concluídas em cinza.
- Afastamentos aparecem hachurados, no lugar das listras de obra.
- O visor de custos passa a ter tela escura com dígitos laranja, como um computador de bordo, e o percurso da viagem vira um roteiro com as paradas ligadas por uma linha.
- Tela de entrada dividida: formulário de um lado e o exemplo de cálculo num painel grafite do outro.

### Adicionado

- Veículos e motoristas desativados aparecem na agenda nas semanas em que têm viagem, para o histórico não sumir.
- Scripts de dados de exemplo em `scripts/`, para colar no console do navegador: uma frota completa com viagens e afastamentos, e três veículos desativados.

## [1.0.0] - 2026-12-04

O RotaCerta deixa de ser um controle de custos para entregadores e passa a ser uma agenda de frota ([ADR 0010](docs/adr/0010-de-entregadores-para-gestao-de-frota.md)).

### Adicionado

- Agenda da frota na semana ou num dia, com uma linha por veículo ou por motorista. No celular, a semana aparece em lista. Clicar num espaço livre abre uma viagem já com o dia, o horário e o recurso preenchidos.
- Viagens com veículo, motorista, passageiros, local de saída, até 10 destinos em ordem, volta à origem, saída e retorno com data e hora, combustível, observação e despesas.
- Choque de horário recusado para veículo, motorista e passageiro, com a resposta `409` listando todos os choques e um link para cada viagem que ocupa o horário ([ADR 0011](docs/adr/0011-choque-de-horario-na-aplicacao-e-no-banco.md)).
- Restrições de exclusão no PostgreSQL (`btree_gist`) para veículo, motorista e afastamentos, valendo também para gravações simultâneas.
- Consulta de disponibilidade: o formulário mostra quem está ocupado no horário, e por quê, antes de salvar.
- Motoristas com categoria e validade da CNH. A viagem confere se a CNH cobre a exigida pelo veículo e se vale até o fim da viagem.
- Afastamentos de motoristas: férias, atestado, folga, licença e outros. Motorista afastado não entra na escala e um afastamento não é aceito sobre uma viagem marcada.
- Passageiros, com documento opcional e único.
- Prefixo único por veículo, lugares para passageiros e CNH exigida. A viagem não leva mais passageiros que os lugares do veículo.
- Tipos de veículo da frota: carro, caminhonete, van, caminhão e guincho, cada um com sua média de desgaste ([ADR 0013](docs/adr/0013-desgaste-por-tipo-de-veiculo-da-frota.md)).
- Rotas com várias paradas e perfil de veículo pesado (`driving-hgv`) para caminhão e guincho.
- Cancelamento de viagem com motivo, liberando o horário.
- Relatório do período por veículo, por motorista e por dia, com custo por km e por passageiro.
- Fuso horário configurável (`FUSO_HORARIO`, padrão `America/Sao_Paulo`) para os dias da agenda e as mensagens.

### Alterado

- Um único login, o do administrador, criado e atualizado a partir de `ADMIN_NOME`, `ADMIN_EMAIL` e `ADMIN_SENHA` ([ADR 0012](docs/adr/0012-administrador-unico-definido-no-ambiente.md)). O token passa a exigir o claim `papel = ADMIN`, então tokens da versão 0.x deixam de valer.
- Custos passam a ser da viagem: combustível, desgaste e despesas.
- Médias de desgaste configuráveis por `DESGASTE_CARRO_POR_KM`, `DESGASTE_CAMINHONETE_POR_KM`, `DESGASTE_VAN_POR_KM`, `DESGASTE_CAMINHAO_POR_KM` e `DESGASTE_GUINCHO_POR_KM`.

### Removido

- Cadastro de entregadores, jornadas e corridas. A migração `V4` apaga esses dados e mantém os veículos: eles recebem os prefixos V-01, V-02…, 4 lugares e CNH B, e as motos passam a carro. Ajuste-os depois da atualização.
- Veículo do tipo moto e a variável `DESGASTE_MOTO_POR_KM`.

## [0.4.0] - 2026-12-02

### Adicionado

- Escolha do combustível na hora de registrar a corrida, entre os que o veículo tem consumo cadastrado. O cálculo usa o consumo do veículo nesse combustível (RF17).
- Quando o combustível da corrida é diferente do da jornada, a tela pede o preço do litro dele, já sugerindo o último preço usado.
- O visor do recibo mostra qual combustível foi usado (ex.: "Preço do etanol") e a lista de corridas indica as que usaram outro combustível.

### Alterado

- Corrida com combustível diferente do da jornada e sem preço do litro passa a ser recusada (RN18). Antes, o preço da jornada era aplicado a outro combustível.

## [0.3.0] - 2026-12-02

### Alterado

- O desgaste do veículo passa a ser uma média fixa por km, aplicada automaticamente pelo tipo do veículo: R$ 0,20 para moto e R$ 0,30 para carro. Os valores são configuráveis por `DESGASTE_MOTO_POR_KM` e `DESGASTE_CARRO_POR_KM` ([ADR 0009](docs/adr/0009-desgaste-por-media-por-tipo-de-veiculo.md)).
- O recibo da corrida mostra a média aplicada (R$/km × km) somada ao combustível.

### Removido

- Cadastro de itens de desgaste por veículo e a tabela `veiculo_item_desgaste` (migração V3).

## [0.2.0] - 2026-12-02

### Adicionado

- Itens de desgaste no cadastro do veículo (pneus, óleo, relação, revisão, freios, desvalorização ou qualquer outro), com custo para repor e durabilidade em km. O sistema calcula o custo de desgaste por km ([ADR 0008](docs/adr/0008-custo-de-desgaste-por-itens.md)).
- Cada corrida soma o desgaste ao combustível e guarda a taxa usada. Saldo da corrida, lucro do dia, custo por km e relatórios passam a incluir o desgaste.
- Migração `V2__custo_de_desgaste.sql`. Corridas antigas ficam com desgaste zero.

## [0.1.1] - 2026-12-02

### Corrigido

- Integração de mapas apontada para a API unificada da HeiGIT (`api.heigit.org`), que substituiu `api.openrouteservice.org`, desligada em novembro de 2026. Sem a correção, toda busca de endereço e todo cálculo de rota falhavam com "A API de mapas recusou a requisição".
- A chave da API agora também vai no cabeçalho `Authorization` nas buscas de endereço.
- O erro genérico da API de mapas informa o status HTTP, para facilitar o diagnóstico.
- Na tela de nova corrida, a mensagem de erro some assim que o formulário é alterado (antes continuava visível depois de trocar para "Digitar os km").

## [0.1.0] - 2026-12-02

Primeira versão.

### Adicionado

- Cadastro e login de entregadores com JWT.
- Veículos (moto e carro) com consumo por combustível, inclusive flex.
- Jornadas por data com combustível e preço do litro do dia.
- Corridas com distância calculada pelo OpenRouteService ou informada manualmente, simulação antes de salvar e custo de combustível guardado como snapshot.
- Despesas da jornada por categoria.
- Resumo financeiro por jornada e por período, com lucro líquido, custo e ganho por km.
- Interface web mobile-first com visor de bomba de combustível, autocomplete de endereços e gráfico de lucro diário.
- Docker Compose com PostgreSQL, backend e frontend.
- CI com testes unitários, de arquitetura, de integração (Testcontainers), lint e build.
