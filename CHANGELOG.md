# Changelog

Mudanças relevantes do projeto. O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o versionamento segue o [SemVer](https://semver.org/lang/pt-BR/).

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
