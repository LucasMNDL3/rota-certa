# Changelog

Mudanças relevantes do projeto. O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o versionamento segue o [SemVer](https://semver.org/lang/pt-BR/).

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
