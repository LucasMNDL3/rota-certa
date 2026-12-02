# RotaCerta

[![CI](https://github.com/LucasMNDL3/rota-certa/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasMNDL3/rota-certa/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-0a6b48)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-0a6b48)
![React 19](https://img.shields.io/badge/React-19-0a6b48)
![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-22262a)

**Controle de custos para entregadores autônomos.** O entregador informa de onde saiu e para onde foi; o RotaCerta calcula a distância por uma API de mapas, converte em litros e reais usando o consumo do veículo e mostra, no fim do dia, quanto realmente sobrou depois de combustível, comida e qualquer outro gasto.

<p align="center">
  <img src="docs/imagens/nova-corrida-celular.png" width="300" alt="Tela de nova corrida no celular, com o visor de bomba mostrando R$ 1,22 para 7,40 km">
  &nbsp;&nbsp;
  <img src="docs/imagens/hoje-celular.png" width="300" alt="Tela do dia com o combustível gasto, o extrato e a lista de corridas">
</p>

## O problema

Quem faz entrega por aplicativo sabe quanto **recebeu** no dia, mas raramente sabe quanto **gastou para receber**. O combustível de cada corrida, o almoço, o estacionamento e a troca de óleo somem na rotina, e o ganho do aplicativo vira "lucro" na cabeça. O RotaCerta separa os dois números, corrida por corrida.

## Funcionalidades

- **Conta própria** para cada entregador, com dados isolados entre usuários.
- **Veículos** (moto ou carro) com consumo por combustível, incluindo carros flex.
- **Jornadas por data:** cada dia trabalhado guarda o combustível e o preço do litro daquele dia.
- **Corridas com custo automático:**
  - origem e destino com autocomplete, distância calculada pelo [OpenRouteService](https://openrouteservice.org/);
  - prévia no visor antes de salvar (km, litros, total a pagar);
  - se o mapa falhar, dá para digitar os km.
- **Desgaste do veículo:** uma média por km de manutenção, pneus e desvalorização (R$ 0,20 para moto, R$ 0,30 para carro) entra automaticamente em cada corrida.
- **Despesas** da jornada por categoria (alimentação, pedágio, manutenção…).
- **Relatórios** por período: lucro líquido, custo e ganho por km, gráfico diário e para onde foi o dinheiro.

## Como o custo é calculado

```
combustível = distância × preço do litro ÷ consumo do veículo
desgaste    = distância × média de desgaste do tipo (moto R$ 0,20/km, carro R$ 0,30/km)
custo       = combustível + desgaste
```

Exemplo: moto que faz **38 km/l**, gasolina a **R$ 6,29**, corrida de **7,4 km**: **R$ 1,22** de combustível + **R$ 1,48** de desgaste = **R$ 2,70**. As médias e suas fontes estão no [ADR 0009](docs/adr/0009-desgaste-por-media-por-tipo-de-veiculo.md).

Cada corrida guarda uma cópia do consumo e do preço usados no cálculo. Corrigir o consumo do veículo amanhã não muda o custo das corridas de hoje ([ADR 0005](docs/adr/0005-snapshot-de-custos-na-corrida.md)). Todas as regras estão em [`docs/requisitos.md`](docs/requisitos.md).

## Arquitetura

Monorepo com uma API REST em **Spring Boot** e uma SPA em **React**, sobre **PostgreSQL**.

```mermaid
flowchart LR
    usuario(["Entregador"]) --> web["Frontend<br/>React + TypeScript"]
    web -- "/api (JWT)" --> api["Backend<br/>Spring Boot"]
    api --> db[("PostgreSQL")]
    api -- "porta ProvedorDeMapas" --> ors["OpenRouteService"]
```

O backend usa **arquitetura hexagonal organizada por módulo de negócio** (`conta`, `veiculo`, `jornada`, `mapa`, `corrida`, `despesa`, `relatorio`). Em cada módulo:

```
dominio/       regras em Java puro: sem Spring, sem JPA
aplicacao/     casos de uso + portas (interfaces)
adaptador/     web (controllers), persistencia (JPA), ors (API de mapas)
```

A regra de dependência (o domínio não conhece frameworks) é **verificada por testes ArchUnit**: se alguém quebrar, o build falha. A API de mapas fica atrás da porta `ProvedorDeMapas`, então trocar o OpenRouteService pelo Google Maps é escrever um adaptador novo, sem tocar nas regras de negócio.

Documentação completa:

| Documento | Conteúdo |
|---|---|
| [Requisitos](docs/requisitos.md) | Personas, requisitos funcionais e não funcionais, regras de negócio |
| [Arquitetura](docs/arquitetura.md) | Diagramas C4, módulos, fluxo de uma corrida, segurança, erros |
| [Modelo de dados](docs/modelo-de-dados.md) | Diagrama ER e dicionário de dados |
| [API](docs/api.md) | Endpoints, exemplos e códigos de resposta |
| [ADRs](docs/adr/) | As decisões de arquitetura e seus porquês |

## Stack

| Camada | Tecnologias |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Security (OAuth2 Resource Server + JWT), Spring Data JPA, Flyway, Caffeine, springdoc-openapi |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, TanStack Query, React Router, React Hook Form + Zod, Recharts |
| Banco | PostgreSQL 16 |
| Mapas | OpenRouteService (geocodificação, autocomplete e rotas) |
| Testes | JUnit 5, AssertJ, Mockito, Testcontainers, ArchUnit, MockRestServiceServer, Vitest, Testing Library |
| Infra | Docker, Docker Compose, Nginx, GitHub Actions |

## Como rodar

### Com Docker (recomendado)

```bash
git clone https://github.com/LucasMNDL3/rota-certa.git
cd rota-certa
cp .env.example .env      # opcional: coloque sua ORS_API_KEY aqui
docker compose up --build
```

| Serviço | Endereço |
|---|---|
| Aplicação | http://localhost:3000 |
| API | http://localhost:8080/api |
| Swagger | http://localhost:8080/swagger-ui.html |

Sem `ORS_API_KEY`, o sistema sobe com o **provedor de mapas simulado**: tudo funciona, mas as distâncias são aproximadas. A chave do OpenRouteService é gratuita e não pede cartão: crie a conta em [account.heigit.org/signup](https://account.heigit.org/signup) e copie a chave do painel.

### Em modo de desenvolvimento

Pré-requisitos: Java 21, Maven 3.9+, Node 22 e Docker (para o PostgreSQL).

```bash
# 1. Banco
docker compose up -d postgres

# 2. Backend em http://localhost:8080 (perfil dev já traz um segredo JWT local)
cd backend
ORS_API_KEY=sua-chave mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 3. Frontend em http://localhost:5173 (o Vite encaminha /api para o backend)
cd frontend
npm install
npm run dev
```

## Testes

```bash
cd backend && mvn verify                         # unitários, ArchUnit e integração com PostgreSQL real
cd frontend && npm run lint && npm test          # lint e testes do frontend
```

| Tipo | O que cobre |
|---|---|
| Domínio | Cálculo de combustível, arredondamento, validações das entidades, consolidação dos relatórios |
| Aplicação | Casos de uso com portas simuladas (Mockito) |
| Adaptador de mapas | Requisições e respostas do OpenRouteService, incluindo cota esgotada e chave inválida, sem chamar a internet |
| Integração | Dia de trabalho completo pela API, autenticação e isolamento de dados entre entregadores, com PostgreSQL em container |
| Arquitetura | Regra de dependência da arquitetura hexagonal |
| Frontend | Formatação pt-BR, datas no fuso de Brasília, visor da bomba |

O relatório de cobertura (JaCoCo) fica em `backend/target/site/jacoco/index.html` e é publicado como artefato em cada execução do CI.

## Estrutura do repositório

```
.
├── backend/                  API Spring Boot
│   └── src/main/java/br/com/rotacerta/
│       ├── compartilhado/    segurança, erros, configuração
│       ├── conta/  veiculo/  jornada/  mapa/  corrida/  despesa/  relatorio/
│       └── …/resources/db/migration/   migrações Flyway
├── frontend/                 SPA React
│   └── src/
│       ├── api/  auth/  components/  lib/  types/
│       └── features/         telas por funcionalidade
├── docs/                     requisitos, arquitetura, dados, API e ADRs
├── .github/workflows/ci.yml
└── docker-compose.yml
```

## Roadmap

- [ ] Corridas com várias paradas
- [ ] Registro de abastecimentos reais para comparar com o consumo estimado
- [ ] Refresh token e sessão em cookie `HttpOnly`
- [ ] Adaptador do Google Maps como segundo provedor de mapas
- [ ] Exportar relatório do período em PDF
- [ ] Média de desgaste ajustável por veículo
- [ ] Suporte a veículos elétricos (custo por kWh)
- [ ] Migração para Spring Boot 4

## Autor

**Lucas Mendes**, estudante de Análise e Desenvolvimento de Sistemas no SENAI Goiás.

## Licença

[MIT](LICENSE)
