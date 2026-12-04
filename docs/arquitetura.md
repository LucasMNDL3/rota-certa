# Arquitetura

Este documento descreve o RotaCerta em três níveis de zoom, inspirado no [modelo C4](https://c4model.com/): contexto, containers e componentes. As decisões que levaram a esse desenho estão registradas nos [ADRs](adr/).

## 1. Contexto

Quem usa o sistema e com quais sistemas externos ele conversa.

```mermaid
flowchart LR
    adm(["👤 Administrador da frota<br/><small>computador e celular</small>"])
    sistema["<b>RotaCerta</b><br/><small>agenda de viagens sem choque de horário,<br/>motoristas, passageiros e custos</small>"]
    ors["<b>OpenRouteService</b><br/><small>API externa de geocodificação<br/>e cálculo de rotas</small>"]
    motoristas(["Motoristas e passageiros<br/><small>não usam o sistema</small>"])

    adm -- "cadastra a frota, agenda viagens,<br/>registra afastamentos e despesas" --> sistema
    sistema -- "local → coordenadas<br/>paradas → distância" --> ors
    adm -. "repassa a escala" .-> motoristas
```

## 2. Containers

O sistema é um **monorepo** com duas aplicações e um banco ([ADR 0001](adr/0001-monorepo.md)).

```mermaid
flowchart TB
    adm(["👤 Administrador"])

    subgraph rotacerta["RotaCerta (docker compose)"]
        web["<b>Frontend</b><br/>React 19 + TypeScript + Vite<br/><small>SPA servida pelo Nginx</small>"]
        api["<b>Backend</b><br/>Java 21 + Spring Boot 3<br/><small>API REST stateless com JWT</small>"]
        db[("<b>PostgreSQL 16</b><br/><small>Flyway + restrições de exclusão</small>")]
    end

    ors["OpenRouteService"]

    adm -- "HTTPS" --> web
    web -- "JSON/HTTPS<br/>Authorization: Bearer" --> api
    api -- "JDBC" --> db
    api -- "HTTPS<br/>(chave só no backend)" --> ors
```

| Container | Responsabilidade | Tecnologias |
|---|---|---|
| Frontend | Agenda, formulários, gráficos, cache das requisições | React 19, TypeScript, Vite, Tailwind CSS, TanStack Query, React Router, React Hook Form + Zod, Recharts |
| Backend | Regras de negócio, agenda, segurança, cálculo de custos, integração com mapas | Java 21, Spring Boot 3.5, Spring Security (OAuth2 Resource Server), Spring Data JPA, Flyway, Caffeine, springdoc-openapi |
| Banco | Persistência e a última barreira contra choque de horário | PostgreSQL 16 com `btree_gist` |

## 3. Componentes do backend

### 3.1 Arquitetura hexagonal organizada por módulo

O backend é dividido em **módulos de negócio**. Dentro de cada módulo, o código segue **Portas e Adaptadores** ([ADR 0002](adr/0002-arquitetura-hexagonal-por-modulo.md)):

```
br.com.rotacerta
├── compartilhado/   Periodo, exceções, segurança (JWT), tratamento de erros, relógio e fuso
├── conta/           administrador único e login
├── veiculo/         frota: prefixo, tipo, lugares, CNH exigida, consumo, média de desgaste
├── motorista/       motoristas, CNH e afastamentos
├── passageiro/      passageiros
├── mapa/            geocodificação e rotas com várias paradas (porta + ORS e simulado)
├── viagem/          viagens, choque de horário, custos, despesas e disponibilidade
└── relatorio/       custos por período, veículo, motorista e dia
```

Cada módulo tem a mesma anatomia:

```
<modulo>/
├── dominio/              regras de negócio em Java puro (sem Spring, sem JPA)
├── aplicacao/            casos de uso (serviços) e portas de saída
│   └── porta/            interfaces que o caso de uso precisa (repositórios, provedores externos)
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

**Regra de dependência:** as setas sempre apontam para dentro. O domínio não conhece Spring, JPA, HTTP nem a API de mapas. A regra é **verificada por testes de arquitetura** com ArchUnit (`ArquiteturaTest`), que quebram o build se alguém violar.

### 3.2 Como os módulos conversam

Módulos se comunicam pela **camada de aplicação**, nunca acessando o repositório de outro módulo.

```mermaid
flowchart TB
    viagem["viagem"] --> veiculo["veiculo"]
    viagem --> motorista["motorista"]
    viagem --> passageiro["passageiro"]
    viagem --> mapa["mapa"]
    motorista -. "porta ViagensDoMotorista<br/>(implementada por viagem)" .-> viagem
    relatorio["relatorio"] --> viagem
    conta["conta"]
```

Um caso de inversão de dependência: para recusar um afastamento sobre uma viagem já marcada (RN14), o `AfastamentoServico` precisa saber das viagens do motorista. Como `viagem` já depende de `motorista`, a dependência inversa criaria um ciclo. A solução é a porta `ViagensDoMotorista`, declarada no módulo de motoristas e implementada por um adaptador do módulo de viagens.

### 3.3 Fluxo principal: agendar uma viagem

```mermaid
sequenceDiagram
    autonumber
    actor A as Administrador
    participant W as Frontend
    participant C as ViagemController
    participant S as ViagemServico
    participant R as ServicoDeRotas
    participant P as ProvedorDeMapas (ORS)
    participant D as Domínio (Viagem)
    participant B as ViagemRepositorio
    participant PG as PostgreSQL

    A->>W: horário, veículo, motorista, passageiros, saída e destinos
    W->>C: GET /api/viagens/disponibilidade
    C-->>W: quem está ocupado e por quê (a tela bloqueia as opções)
    W->>C: POST /api/viagens/simulacao
    C->>S: simular
    S->>R: calcular(saída + destinos, volta, perfil)
    R->>P: geocodificar cada local e rotear pelas paradas
    P-->>R: distância e duração
    S->>D: Viagem.agendar (combustível e desgaste)
    C-->>W: recibo de custo
    W->>C: POST /api/viagens
    C->>S: agendar
    S->>R: calcular (resposta já em cache)
    S->>S: garantirEscalaValida: ativos, CNH, lotação, afastamento, choques
    alt algum choque
        S-->>C: ConflitoDeAgendaException
        C-->>W: 409 com a lista "choques"
    else agenda livre
        S->>B: salvar (saveAndFlush)
        B->>PG: insert (restrições de exclusão conferem de novo)
        C-->>W: 201 Created
    end
```

Com a distância informada à mão, a chamada ao mapa não acontece e a viagem fica com `modoDistancia = MANUAL`.

### 3.4 Choque de horário em duas camadas

Detalhado no [ADR 0011](adr/0011-choque-de-horario-na-aplicacao-e-no-banco.md):

| Camada | Garante | Por quê |
|---|---|---|
| `ViagemServico.garantirEscalaValida` | Veículo, motorista, passageiros, afastamento, CNH, lotação, cadastros ativos | Mensagem clara e todos os choques numa resposta |
| Restrições `ex_viagem_veiculo_sem_choque`, `ex_viagem_motorista_sem_choque` e `ex_afastamento_sem_sobreposicao` | Veículo, motorista e afastamentos | Vale mesmo com duas gravações ao mesmo tempo |

O `Periodo` do domínio e o `tstzrange(saida, retorno, '[)')` do banco usam a mesma semântica: inclui a saída e exclui o retorno (RN23).

### 3.5 Integração com mapas

A API de mapas é isolada atrás da porta `ProvedorDeMapas` ([ADR 0003](adr/0003-openrouteservice-atras-de-porta.md)):

| Implementação | Quando é usada | Comportamento |
|---|---|---|
| `OpenRouteServiceProvedor` | `rotacerta.mapa.provedor=ors` (padrão quando há chave) | API unificada da HeiGIT (`api.heigit.org`): `/pelias/v1/search`, `/pelias/v1/autocomplete` e `/openrouteservice/v2/directions/{perfil}` com todas as paradas. Perfil `driving-car` para carro, caminhonete e van; `driving-hgv` para caminhão e guincho. Busca restrita ao Brasil, com foco configurável (padrão: Goiânia). |
| `ProvedorDeMapasSimulado` | `rotacerta.mapa.provedor=simulado` | Coordenadas determinísticas a partir do texto e distância em linha reta × 1,3 por trecho. Para desenvolvimento e demonstração sem chave. **Não usar em produção.** |

As rotas ficam em cache (Caffeine, 6 horas): calcular e salvar a mesma viagem consome a cota uma vez só. Falhas viram exceções de aplicação: local não encontrado → `422`; provedor fora do ar ou sem cota → `503`. Nos dois casos a tela oferece informar os km (RF10).

### 3.6 Segurança

- Só `POST /api/auth/login` é público, junto com a documentação da API e o health check. Todo o resto exige `Authorization: Bearer <jwt>`.
- O token é emitido pelo próprio backend com `JwtEncoder` (Nimbus) e validado pelo **OAuth2 Resource Server** do Spring Security ([ADR 0004](adr/0004-autenticacao-jwt-stateless.md)). Além do emissor e da validade, o decoder exige o claim `papel = ADMIN`.
- O administrador é único e vem do ambiente ([ADR 0012](adr/0012-administrador-unico-definido-no-ambiente.md)). Não há cadastro pela API.

### 3.7 Tratamento de erros

Um único `@RestControllerAdvice` converte exceções em respostas **Problem Details** (RFC 9457):

| Exceção | Status | Quando |
|---|---|---|
| `MethodArgumentNotValidException` | 400 | DTO inválido (campo obrigatório, formato). Lista os campos em `erros`. |
| `CredenciaisInvalidasException` | 401 | Login com e-mail ou senha errados |
| `RecursoNaoEncontradoException` | 404 | Recurso inexistente |
| `ConflitoException` | 409 | Prefixo ou documento repetido, afastamento sobreposto |
| `ConflitoDeAgendaException` | 409 | Choque de horário. Traz a lista `choques` com recurso, id, viagem e mensagem. |
| `DataIntegrityViolationException` | 409 | Restrição do banco disparada; o nome da restrição vira mensagem |
| `RegraDeNegocioException` | 422 | Regra de domínio (CNH, lotação, veículo desativado, retorno antes da saída, viagem cancelada) |
| `ServicoExternoIndisponivelException` | 503 | API de mapas fora do ar, sem cota ou com chave inválida |

### 3.8 Dinheiro, medidas e tempo

- Valores monetários, distâncias, litros e consumos usam `BigDecimal` com escala e arredondamento definidos no domínio, e `numeric` no banco ([ADR 0006](adr/0006-bigdecimal-para-dinheiro-e-medidas.md)).
- Horários são `Instant` (UTC) e `timestamptz`. O fuso (`FUSO_HORARIO`, padrão `America/Sao_Paulo`) só decide o que é "um dia" e como as horas aparecem nas mensagens. O relógio é um `Clock` injetado, controlado nos testes.

## 4. Frontend

```
frontend/src/
├── api/              cliente HTTP (fetch), funções por recurso e chaves do cache
├── auth/             contexto de autenticação e rota protegida
├── components/       UI kit próprio, logo, visor de custos, placa Mercosul, aviso de choques
├── features/
│   ├── agenda/       linha do tempo (semana e dia) e lista para o celular
│   ├── viagens/      lista, formulário com disponibilidade, página da viagem, despesas
│   ├── veiculos/  motoristas/  passageiros/
│   ├── relatorios/
│   └── auth/
├── lib/              formatação, datas no fuso de Brasília, regras de CNH, preferências
└── types/            tipos TypeScript espelhando os DTOs da API
```

- **Estado do servidor** fica no TanStack Query (cache, revalidação e invalidação após gravações). Não há store global.
- **Formulários** usam React Hook Form + Zod, com as mesmas regras de validação da API.
- **Aviso antecipado de choque:** o formulário de viagem consulta `GET /api/viagens/disponibilidade` assim que saída e retorno estão preenchidos e bloqueia, com o motivo, veículos, motoristas e passageiros ocupados. Também avisa CNH incompatível, CNH vencida e lotação, com as regras repetidas em `lib/cnh.ts`. O backend confere tudo de novo ao salvar.
- **Linha do tempo:** na semana, `distribuirNaSemana` coloca cada viagem e afastamento nos dias inteiros que eles tocam, com hora e destino escritos; o que divide um dia (o mesmo carro de manhã e à tarde) vai para outra faixa da linha. No dia, `posicaoNoIntervalo` posiciona as barras em porcentagem das 24 horas, e como as regras de choque impedem sobreposição num mesmo veículo ou motorista, uma faixa basta.
- **Identidade visual:** tokens de cor e fonte no `@theme` do Tailwind (`index.css`): grafite, laranja e branco, com cores de situação reservadas (alerta, sucesso, perigo) e a Archivo variável, mais larga nos títulos. Os botões compartilham `estiloBotao`, usado também pelos links que parecem botão.
- **Horários:** os campos de data e hora são lidos no fuso de Brasília (sem horário de verão desde 2019, `-03:00`) e enviados em UTC.

## 5. Implantação local

```mermaid
flowchart LR
    browser["Navegador"] -- ":3000" --> nginx["frontend (Nginx)<br/>serve a SPA e faz proxy de /api"]
    nginx -- "/api → :8080" --> backend["backend (Spring Boot)"]
    backend -- ":5432" --> postgres[("postgres")]
```

O Nginx do frontend faz proxy de `/api` para o backend, então navegador e API ficam na mesma origem e não há problema de CORS. Em desenvolvimento, o Vite faz o mesmo proxy.

## 6. Qualidade

| Camada | Ferramenta | O que verifica |
|---|---|---|
| Domínio | JUnit 5 + AssertJ | Período semiaberto, CNH, lotação, afastamentos, cálculo de custos, validações |
| Aplicação | JUnit 5 + Mockito | Choques de horário e suas mensagens, CNH, afastamento, reaproveitamento da rota, disponibilidade |
| Adaptador ORS | `MockRestServiceServer` | Requisições com várias paradas, perfil de veículo pesado, erros da API |
| Integração | Spring Boot Test + Testcontainers (PostgreSQL real) | Agenda pela API, choques, cancelamento, afastamento, relatórios, login, migrações |
| Banco | `BancoImpedeChoqueIT` | As restrições de exclusão recusam choques gravados direto no banco |
| Arquitetura | ArchUnit | Regra de dependência entre camadas |
| Frontend | Vitest + Testing Library, ESLint, `tsc` | Datas no fuso, CNH, posições na linha do tempo, situação do motorista, formatação |
| CI | GitHub Actions | Tudo acima em cada push no `main` e em cada pull request, mais o build das imagens Docker |
