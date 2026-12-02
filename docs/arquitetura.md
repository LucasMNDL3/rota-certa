# Arquitetura

Este documento descreve o RotaCerta em três níveis de zoom, inspirado no [modelo C4](https://c4model.com/): contexto, containers e componentes. As decisões que levaram a esse desenho estão registradas nos [ADRs](adr/).

## 1. Contexto

Quem usa o sistema e com quais sistemas externos ele conversa.

```mermaid
flowchart LR
    entregador(["👤 Entregador<br/><small>usa pelo celular ou computador</small>"])
    sistema["<b>RotaCerta</b><br/><small>controle de corridas, combustível<br/>e despesas por jornada</small>"]
    ors["<b>OpenRouteService</b><br/><small>API externa de geocodificação<br/>e cálculo de rotas</small>"]

    entregador -- "registra jornadas, corridas<br/>e despesas; consulta relatórios" --> sistema
    sistema -- "endereço → coordenadas<br/>coordenadas → distância" --> ors
```

## 2. Containers

O sistema é um **monorepo** com duas aplicações e um banco ([ADR 0001](adr/0001-monorepo.md)).

```mermaid
flowchart TB
    entregador(["👤 Entregador"])

    subgraph rotacerta["RotaCerta (docker compose)"]
        web["<b>Frontend</b><br/>React 19 + TypeScript + Vite<br/><small>SPA mobile-first servida pelo Nginx</small>"]
        api["<b>Backend</b><br/>Java 21 + Spring Boot 3<br/><small>API REST stateless com JWT</small>"]
        db[("<b>PostgreSQL 16</b><br/><small>esquema versionado com Flyway</small>")]
    end

    ors["OpenRouteService"]

    entregador -- "HTTPS" --> web
    web -- "JSON/HTTPS<br/>Authorization: Bearer" --> api
    api -- "JDBC" --> db
    api -- "HTTPS<br/>(chave só no backend)" --> ors
```

| Container | Responsabilidade | Tecnologias |
|---|---|---|
| Frontend | Telas, formulários, gráficos, cache das requisições | React 19, TypeScript, Vite, Tailwind CSS, TanStack Query, React Router, React Hook Form + Zod, Recharts |
| Backend | Regras de negócio, segurança, cálculo de custos, integração com mapas | Java 21, Spring Boot 3.5, Spring Security (OAuth2 Resource Server), Spring Data JPA, Flyway, springdoc-openapi |
| Banco | Persistência | PostgreSQL 16 |

## 3. Componentes do backend

### 3.1 Arquitetura hexagonal organizada por módulo

O backend é dividido em **módulos de negócio**. Dentro de cada módulo, o código segue **Portas e Adaptadores** (arquitetura hexagonal) ([ADR 0002](adr/0002-arquitetura-hexagonal-por-modulo.md)):

```
br.com.rotacerta
├── compartilhado/        exceções de domínio, segurança (JWT), tratamento de erros, OpenAPI
├── conta/                cadastro e login do entregador
├── veiculo/              veículos e consumo por combustível
├── jornada/              dias trabalhados
├── mapa/                 geocodificação e rotas (porta + adaptadores ORS e simulado)
├── corrida/              corridas e cálculo de combustível
├── despesa/              gastos da jornada
└── relatorio/            consolidação de resultados por jornada e período
```

Cada módulo tem a mesma anatomia:

```
<modulo>/
├── dominio/              regras de negócio em Java puro (sem Spring, sem JPA)
├── aplicacao/            casos de uso (serviços) e portas de saída
│   └── porta/            interfaces que o domínio precisa (repositórios, provedores externos)
└── adaptador/
    ├── web/              controllers REST e DTOs de entrada/saída
    └── persistencia/     entidades JPA, repositórios Spring Data, mapeamento domínio ↔ tabela
```

```mermaid
flowchart LR
    subgraph adaptadores_entrada["Adaptadores de entrada"]
        ctrl["Controllers REST<br/><small>DTOs + Bean Validation</small>"]
    end

    subgraph nucleo["Núcleo (independente de framework)"]
        app["Aplicação<br/><small>casos de uso, transações</small>"]
        dom["Domínio<br/><small>entidades, regras, cálculos</small>"]
        porta["Portas<br/><small>interfaces</small>"]
    end

    subgraph adaptadores_saida["Adaptadores de saída"]
        jpa["Persistência JPA"]
        orsA["Cliente OpenRouteService"]
        sim["Provedor simulado"]
    end

    ctrl --> app
    app --> dom
    app --> porta
    jpa -. implementa .-> porta
    orsA -. implementa .-> porta
    sim -. implementa .-> porta
```

**Regra de dependência:** as setas sempre apontam para dentro. O domínio não conhece Spring, JPA, HTTP nem a API de mapas. Essa regra não depende de disciplina: ela é **verificada por testes de arquitetura** com ArchUnit (`ArquiteturaTest`), que quebram o build se alguém violar.

### 3.2 Como os módulos conversam

Módulos se comunicam pela **camada de aplicação**, nunca acessando o repositório ou a tabela de outro módulo.

```mermaid
flowchart TB
    corrida["corrida"] --> jornada["jornada"]
    corrida --> veiculo["veiculo"]
    corrida --> mapa["mapa"]
    despesa["despesa"] --> jornada
    jornada --> veiculo
    relatorio["relatorio"] --> jornada
    relatorio --> corrida
    relatorio --> despesa
    conta["conta"]
```

Exemplo: para registrar uma corrida, o `CorridaServico` pede ao `JornadaServico` a jornada (que já valida se pertence ao entregador), ao `VeiculoServico` o veículo, e ao `ServicoDeRotas` a distância.

### 3.3 Fluxo principal: registrar uma corrida

```mermaid
sequenceDiagram
    autonumber
    actor E as Entregador
    participant W as Frontend
    participant C as CorridaController
    participant S as CorridaServico
    participant J as JornadaServico
    participant V as VeiculoServico
    participant R as ServicoDeRotas
    participant P as ProvedorDeMapas (ORS)
    participant D as Domínio (Corrida + CalculadoraDeCombustivel)
    participant B as CorridaRepositorio

    E->>W: origem, destino, valor recebido
    W->>C: POST /api/jornadas/{id}/corridas (JWT)
    C->>S: registrar(entregadorId, jornadaId, comando)
    S->>J: buscar jornada do entregador
    S->>V: buscar veículo (da corrida ou padrão da jornada)
    S->>R: calcular trajeto(origem, destino, perfil do veículo)
    R->>P: geocodificar origem e destino
    R->>P: rotear entre as coordenadas
    P-->>R: distância (m) e duração (s)
    R-->>S: Trajeto
    S->>D: Corrida.registrar(..., consumo, preço)
    D-->>S: corrida com litros e custo calculados (snapshot)
    S->>B: salvar
    S-->>C: corrida
    C-->>W: 201 Created + JSON
```

Quando o entregador informa a distância manualmente, os passos 6 a 9 não acontecem e a corrida fica marcada com `modoDistancia = MANUAL`.

### 3.4 Integração com mapas

A API de mapas é isolada atrás da porta `ProvedorDeMapas` ([ADR 0003](adr/0003-openrouteservice-atras-de-porta.md)):

| Implementação | Quando é usada | Comportamento |
|---|---|---|
| `OpenRouteServiceProvedor` | `rotacerta.mapa.provedor=ors` (padrão quando há chave) | Usa a API unificada da HeiGIT (`api.heigit.org`): geocodifica com `/pelias/v1/search`, sugere com `/pelias/v1/autocomplete` e calcula a rota com `/openrouteservice/v2/directions/{perfil}`. Busca restrita ao Brasil e com foco configurável (padrão: Goiânia). |
| `ProvedorDeMapasSimulado` | `rotacerta.mapa.provedor=simulado` | Gera coordenadas determinísticas a partir do texto e usa distância em linha reta × 1,3. Serve para desenvolvimento e demonstração sem chave. **Não usar em produção.** |

Falhas do provedor viram exceções de aplicação: endereço não encontrado → `422`, provedor fora do ar ou sem cota → `503`. Nos dois casos o frontend oferece o modo manual (RF08).

### 3.5 Segurança

- `POST /api/auth/registro` e `POST /api/auth/login` são públicos. Todo o resto exige `Authorization: Bearer <jwt>`.
- O token é emitido pelo próprio backend com `JwtEncoder` (Nimbus) e validado pelo **OAuth2 Resource Server** do Spring Security, sem filtro JWT escrito à mão ([ADR 0004](adr/0004-autenticacao-jwt-stateless.md)).
- O `sub` do token é o UUID do entregador. Os controllers recebem esse id pela anotação `@IdEntregador`, resolvida por um `HandlerMethodArgumentResolver`.
- **Isolamento de dados:** toda consulta filtra por `entregador_id`. Buscar um recurso de outra pessoa resulta em `404`, sem revelar que ele existe (RN02).

### 3.6 Tratamento de erros

Um único `@RestControllerAdvice` converte exceções em respostas **Problem Details** (RFC 9457):

| Exceção | Status | Quando |
|---|---|---|
| `MethodArgumentNotValidException` | 400 | DTO inválido (campo obrigatório, formato). Lista os campos em `erros`. |
| `CredenciaisInvalidasException` | 401 | Login com e-mail ou senha errados |
| `RecursoNaoEncontradoException` | 404 | Recurso inexistente ou de outro entregador |
| `ConflitoException` | 409 | E-mail já cadastrado, jornada já existente na data |
| `RegraDeNegocioException` | 422 | Regra de domínio violada (ex.: veículo não aceita etanol) |
| `ProvedorDeMapasIndisponivelException` | 503 | API de mapas fora do ar, sem cota ou sem chave |

### 3.7 Dinheiro e medidas

Todos os valores monetários, distâncias, litros e consumos usam `BigDecimal` com escala e arredondamento definidos no domínio, e `numeric` no banco. Nada de `double` para dinheiro ([ADR 0006](adr/0006-bigdecimal-para-dinheiro-e-medidas.md)).

## 4. Frontend

```
frontend/src/
├── api/              cliente HTTP (fetch) e funções por recurso
├── auth/             contexto de autenticação e rota protegida
├── components/       componentes visuais reutilizáveis (UI kit próprio)
├── features/         telas organizadas por funcionalidade
│   ├── auth/         login e cadastro
│   ├── painel/       resumo do período com gráfico
│   ├── veiculos/
│   ├── jornadas/     lista, detalhe, corridas e despesas
│   └── relatorios/
├── lib/              formatação (moeda, km, datas) e utilitários
└── types/            tipos TypeScript espelhando os DTOs da API
```

- **Estado do servidor** fica no TanStack Query (cache, revalidação e invalidação após mutações). Não há store global.
- **Formulários** usam React Hook Form + Zod, com as mesmas regras de validação da API.
- **Autocomplete de endereço** chama `GET /api/mapa/sugestoes` com *debounce*, nunca o provedor de mapas direto (RNF03).

## 5. Implantação local

```mermaid
flowchart LR
    browser["Navegador"] -- ":3000" --> nginx["frontend (Nginx)<br/>serve a SPA e faz proxy de /api"]
    nginx -- "/api → :8080" --> backend["backend (Spring Boot)"]
    backend -- ":5432" --> postgres[("postgres")]
```

O Nginx do frontend faz proxy de `/api` para o backend, então navegador e API ficam na mesma origem e não há problema de CORS em produção. Em desenvolvimento, o Vite faz o mesmo proxy.

## 6. Qualidade

| Camada | Ferramenta | O que verifica |
|---|---|---|
| Domínio | JUnit 5 + AssertJ | Cálculo de combustível, validações das entidades, consolidação de relatórios |
| Aplicação | JUnit 5 + Mockito | Casos de uso com portas simuladas |
| Adaptador ORS | `MockRestServiceServer` | Montagem das requisições e leitura das respostas da API de mapas |
| Integração | Spring Boot Test + Testcontainers (PostgreSQL real) | Fluxos HTTP completos, segurança, isolamento entre entregadores, migrações |
| Arquitetura | ArchUnit | Regra de dependência entre camadas |
| Frontend | Vitest + Testing Library, ESLint, `tsc` | Formatação, cálculos de exibição, componentes |
| CI | GitHub Actions | Tudo acima em cada push e pull request |
