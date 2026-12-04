# RotaCerta

[![CI](https://github.com/LucasMNDL3/rota-certa/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasMNDL3/rota-certa/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-0a6b48)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-0a6b48)
![React 19](https://img.shields.io/badge/React-19-0a6b48)
![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-22262a)

**Agenda de frota que não deixa marcar errado.** O administrador agenda cada viagem com veículo, motorista, passageiros, destinos e horários. O RotaCerta recusa qualquer choque: carro já em uso, motorista em outra viagem ou de férias, passageiro em dois lugares ao mesmo tempo. Também mostra quanto cada viagem custou em combustível, desgaste e despesas.

<p align="center">
  <img src="docs/imagens/agenda-semana.png" alt="Agenda da semana com uma linha por veículo: viagens marcadas em grafite, em andamento em laranja e concluídas em cinza, cada uma com hora, destino e motorista">
</p>

## O problema

Em muitas frotas a escala vive em planilhas e grupos de mensagem. Dois pedidos usam o mesmo carro no mesmo horário, o motorista escalado estava de folga, o caminhão vai com um motorista de CNH B e ninguém sabe quanto cada viagem custou. O RotaCerta junta tudo numa agenda que confere as regras na hora de salvar.

## Funcionalidades

- **Portarias** numa tabela, como na planilha da frota: uma linha por viagem com portaria, passageiros, cidades, saída e retorno, veículo, placa, motorista e situação.
  - veículo e motorista se trocam direto na linha, numa lista que já apaga quem está ocupado;
  - busca, filtro por situação, ordenação por coluna e navegação de mês em mês;
  - duplicar uma viagem, registrar o retorno antecipado e cancelar pelo menu da linha;
  - o número da portaria vem sugerido e não se repete.
- **Disponibilidade** de veículos e motoristas agora ou num horário escolhido, com o motivo de quem está ocupado:
  - veículo em uso fora da agenda ou em manutenção, marcado numa lista, com previsão de volta;
  - veículo preferido de cada motorista, sugerido ao agendar (sem preferência, vale o que ele mais usou);
  - atalho para agendar com o veículo ou o motorista já preenchido.
- **Agenda** da frota na semana ou num dia, com uma linha por veículo ou por motorista:
  - cada viagem mostra hora, destino e quem vai: grafite para as marcadas, laranja para as que estão na rua agora e cinza para as que já voltaram;
  - viagens do mesmo dia ficam uma embaixo da outra, e os afastamentos aparecem hachurados;
  - clicar num espaço livre agenda naquele dia ou horário;
  - no celular, a semana aparece em lista.
- **Viagens:**
  - veículo, motorista, passageiros, local de saída, destinos em ordem e volta;
  - saída e retorno com data e hora;
  - distância pelo [OpenRouteService](https://openrouteservice.org/), com várias paradas e perfil de veículo pesado para caminhão e guincho, ou km informados à mão.
- **Sem choque de horário:**
  - o formulário já mostra quem está ocupado e por quê, antes de salvar;
  - ao salvar, a API devolve todos os choques de uma vez;
  - o banco garante as mesmas regras mesmo com duas gravações simultâneas.
- **Frota:**
  - veículos com prefixo (V-01, VAN-01, CM-01), tipo (carro, caminhonete, van, caminhão, guincho), lugares para passageiros, CNH exigida e consumo por combustível;
  - motoristas com categoria e validade da CNH e afastamentos (férias, atestado, folga, licença);
  - passageiros com documento.
- **Custo de cada viagem:** combustível pelo consumo do veículo, desgaste pela média do tipo do veículo e despesas lançadas (alimentação, pedágio, hospedagem…).
- **Relatórios** por período, por veículo, por motorista e por dia.
- **Um login só**, o do administrador, definido no `.env`.

<p align="center">
  <img src="docs/imagens/portarias.png" alt="Tabela de portarias do mês: cada linha com o número da portaria em selo, passageiros, cidades, saída e retorno, veículo e placa numa lista, motorista numa lista e a situação">
</p>

<p align="center">
  <img src="docs/imagens/disponibilidade.png" alt="Disponibilidade agora: veículos e motoristas com a situação (disponível, em viagem com portaria e hora da volta, manutenção com previsão, férias, conferir CNH), a marcação à mão e o veículo preferido">
</p>

<p align="center">
  <img src="docs/imagens/nova-viagem.png" width="720" alt="Formulário de nova viagem: a van VAN-01 e o motorista João aparecem bloqueados por estarem em outra viagem, e Ana Rocha por estar de férias">
</p>

## As regras da agenda

| Regra | Exemplo de aviso |
|---|---|
| Um veículo não está em duas viagens que se cruzam | "O veículo V-01 já está em uso 10/12 das 07:00 às 12:00 (viagem para Anápolis)." |
| Um motorista não está em duas viagens que se cruzam, nem em outro carro | "João Pereira já tem viagem 10/12 das 07:00 às 12:00 (V-02 para Anápolis)." |
| Um passageiro não está em duas viagens ao mesmo tempo | "Beatriz Alves já está em outra viagem 10/12 das 07:00 às 12:00 (VAN-01 para Anápolis)." |
| Motorista afastado não entra na escala | "Ana Rocha está afastado nesse período (férias de 02/12 a 12/12)." |
| Veículo marcado em uso ou em manutenção não entra na escala | "O veículo VAN-01 está em manutenção desde 04/12 às 14:30, com previsão até 06/12 às 18:00." |
| Duas viagens não têm a mesma portaria | "Já existe uma viagem com a portaria 75." |
| A CNH do motorista cobre a exigida pelo veículo e vale até o fim da viagem | "Maria Souza tem CNH categoria B e o veículo CM-01 exige categoria C." |
| A viagem não leva mais passageiros que os lugares do veículo | "O veículo G-01 tem 1 lugar para passageiros e a viagem tem 2." |

Voltar às 12:00 e sair às 12:00 não é choque: o período inclui a saída e exclui o retorno. Viagem cancelada libera o horário. Todas as regras estão em [`docs/requisitos.md`](docs/requisitos.md).

## Como o custo é calculado

```
combustível = distância × preço do litro ÷ consumo do veículo no combustível escolhido
desgaste    = distância × média de desgaste do tipo do veículo
custo       = combustível + desgaste + despesas
```

| Tipo | Desgaste médio |
|---|---|
| Carro | R$ 0,30/km |
| Caminhonete | R$ 0,55/km |
| Van | R$ 0,65/km |
| Caminhão | R$ 1,00/km |
| Guincho | R$ 0,90/km |

Exemplo: van que faz **9 km/l**, diesel a **R$ 6,10**, Goiânia–Anápolis ida e volta com **112 km**: R$ 75,91 de combustível + R$ 72,80 de desgaste = **R$ 148,71**. As médias são configuráveis e suas fontes estão no [ADR 0013](docs/adr/0013-desgaste-por-tipo-de-veiculo-da-frota.md). Cada viagem guarda o consumo, o preço e a média usados ([ADR 0005](docs/adr/0005-snapshot-de-custos-na-corrida.md)).

<p align="center">
  <img src="docs/imagens/viagem.png" width="720" alt="Página da viagem: o roteiro com as paradas, quem vai e o recibo com o visor de custos">
</p>

## Arquitetura

Monorepo com uma API REST em **Spring Boot** e uma SPA em **React**, sobre **PostgreSQL**.

```mermaid
flowchart LR
    usuario(["Administrador"]) --> web["Frontend<br/>React + TypeScript"]
    web -- "/api (JWT)" --> api["Backend<br/>Spring Boot"]
    api --> db[("PostgreSQL<br/>restrições de exclusão")]
    api -- "porta ProvedorDeMapas" --> ors["OpenRouteService"]
```

O backend usa **arquitetura hexagonal organizada por módulo de negócio** (`conta`, `veiculo`, `motorista`, `passageiro`, `mapa`, `viagem`, `relatorio`). Em cada módulo:

```
dominio/       regras em Java puro: sem Spring, sem JPA
aplicacao/     casos de uso + portas (interfaces)
adaptador/     web (controllers), persistencia (JPA), ors (API de mapas)
```

A regra de dependência é **verificada por testes ArchUnit**. Três decisões que valem destacar:

- **Choque de horário em duas camadas** ([ADR 0011](docs/adr/0011-choque-de-horario-na-aplicacao-e-no-banco.md)): o serviço monta a lista completa de choques com mensagens claras; o PostgreSQL garante a regra com `EXCLUDE USING gist (veiculo_id WITH =, tstzrange(saida, retorno, '[)') WITH &&)`.
- **Inversão de dependência entre módulos:** o módulo de motoristas precisa consultar viagens para recusar um afastamento sobre uma viagem marcada. Como viagens já dependem de motoristas, ele declara a porta `ViagensDoMotorista`, que o módulo de viagens implementa.
- **Mapas atrás de uma porta** ([ADR 0003](docs/adr/0003-openrouteservice-atras-de-porta.md)): trocar o OpenRouteService pelo Google Maps é escrever um adaptador novo.

| Documento | Conteúdo |
|---|---|
| [Requisitos](docs/requisitos.md) | Personas, requisitos funcionais e não funcionais, regras de negócio com exemplos |
| [Arquitetura](docs/arquitetura.md) | Diagramas C4, módulos, fluxo de agendamento, choque de horário, segurança, erros |
| [Modelo de dados](docs/modelo-de-dados.md) | Diagrama ER, dicionário de dados e restrições |
| [API](docs/api.md) | Endpoints, exemplos e códigos de resposta |
| [ADRs](docs/adr/) | As decisões de arquitetura e seus porquês |

## Stack

| Camada | Tecnologias |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Security (OAuth2 Resource Server + JWT), Spring Data JPA, Flyway, Caffeine, springdoc-openapi |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, TanStack Query, React Router, React Hook Form + Zod, Recharts |
| Banco | PostgreSQL 16 com `btree_gist` |
| Mapas | OpenRouteService (geocodificação, autocomplete e rotas com várias paradas) |
| Testes | JUnit 5, AssertJ, Mockito, Testcontainers, ArchUnit, MockRestServiceServer, Vitest, Testing Library |
| Infra | Docker, Docker Compose, Nginx, GitHub Actions |

## Como rodar

### Com Docker (recomendado)

```bash
git clone https://github.com/LucasMNDL3/rota-certa.git
cd rota-certa
cp .env.example .env      # ajuste ADMIN_EMAIL, ADMIN_SENHA e, se tiver, ORS_API_KEY
docker compose up --build
```

| Serviço | Endereço |
|---|---|
| Aplicação | http://localhost:3000 |
| API | http://localhost:8080/api |
| Swagger | http://localhost:8080/swagger-ui.html |

Entre com o `ADMIN_EMAIL` e a `ADMIN_SENHA` do `.env` (padrão: `admin@rotacerta.local` e `rotacerta123`). Para trocar a senha, mude o `.env` e suba de novo.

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

### Dados de exemplo

Para ver o sistema com uma frota de verdade, entre no RotaCerta, abra o console do navegador (F12, aba Console), cole o conteúdo de [`scripts/dados-de-exemplo.js`](scripts/dados-de-exemplo.js) e aperte Enter. O script usa a sessão aberta e a própria API para cadastrar 7 veículos, 6 motoristas, 16 passageiros, 4 afastamentos e 19 viagens em volta da data de hoje. No fim, tenta dois agendamentos que o sistema deve recusar.

[`scripts/veiculos-desativados.js`](scripts/veiculos-desativados.js) acrescenta três veículos que saíram da frota, um deles com uma viagem antiga no histórico. Os dois scripts podem rodar de novo sem duplicar nada.

## Testes

```bash
cd backend && mvn verify                         # unitários, ArchUnit e integração com PostgreSQL real
cd frontend && npm run lint && npm test          # lint e testes do frontend
```

| Tipo | O que cobre |
|---|---|
| Domínio | Período semiaberto, escada de categorias da CNH, lotação, afastamentos, cálculo de custos, validações |
| Aplicação | Choques de veículo, motorista e passageiro com as mensagens, afastamento, CNH, reaproveitamento da rota, disponibilidade |
| Adaptador de mapas | Requisições com várias paradas, perfil de veículo pesado, cota esgotada e chave inválida, sem chamar a internet |
| Integração | Agenda pela API com PostgreSQL em container: choques, cancelamento, afastamento, CNH, lotação, relatórios e login |
| Banco | As restrições de exclusão recusam choques gravados direto no banco (`BancoImpedeChoqueIT`) |
| Arquitetura | Regra de dependência da arquitetura hexagonal |
| Frontend | Datas e horários no fuso de Brasília, regras de CNH, posição das viagens na linha do tempo, disponibilidade de veículos e motoristas |

O relatório de cobertura (JaCoCo) fica em `backend/target/site/jacoco/index.html` e é publicado como artefato em cada execução do CI.

## Evolução do projeto

O RotaCerta começou como um **controle de custos para entregadores autônomos** e virou **gestão de frota** na versão 1.0. A mudança está registrada no [ADR 0010](docs/adr/0010-de-entregadores-para-gestao-de-frota.md) e no [CHANGELOG](CHANGELOG.md).

| Versão | O que trouxe |
|---|---|
| 0.1 | Contas de entregador, veículos com consumo por combustível, jornadas por dia, corridas com km pelo mapa e custo de combustível, despesas e relatórios |
| 0.2 e 0.3 | Desgaste do veículo, primeiro por itens e depois por uma média por tipo |
| 0.4 | Escolha do combustível na hora da corrida (carro flex) |
| 1.0 | Gestão de frota: administrador único, prefixos, motoristas, afastamentos, passageiros, agenda sem choque de horário, rotas com várias paradas e relatórios por veículo e motorista |
| 1.1 | Nova identidade visual em grafite, laranja e branco, agenda da semana com hora e destino legíveis, e dados de exemplo para demonstração |
| **1.2** | Portarias em tabela que se edita na linha, disponibilidade de veículos e motoristas, veículo em uso ou em manutenção, veículo preferido e visual de sistema de escritório |

O que passou de uma versão para a outra sem mudar de regra: o cálculo de combustível e desgaste com `BigDecimal`, o snapshot dos parâmetros de custo, a integração com mapas atrás de uma porta, o visor de dígitos de 7 segmentos e a arquitetura hexagonal.

<p align="center">
  <img src="docs/imagens/v0-nova-corrida-celular.png" width="260" alt="Versão 0.4: tela de nova corrida do entregador, com o visor de bomba em verde">
  &nbsp;&nbsp;
  <img src="docs/imagens/agenda-celular.png" width="260" alt="Versão 1.1: agenda da semana no celular">
</p>

A versão de entregadores está no commit `e259aa2`, marcado com a tag `v0.4.0`.

## Estrutura do repositório

```
.
├── backend/                  API Spring Boot
│   └── src/main/java/br/com/rotacerta/
│       ├── compartilhado/    período, segurança, erros, configuração
│       ├── conta/  veiculo/  motorista/  passageiro/  mapa/  viagem/  relatorio/
│       └── …/resources/db/migration/   migrações Flyway
├── frontend/                 SPA React
│   └── src/
│       ├── api/  auth/  components/  lib/  types/
│       └── features/         agenda, viagens, veículos, motoristas, passageiros, relatórios
├── docs/                     requisitos, arquitetura, dados, API, ADRs e imagens
├── scripts/                  dados de exemplo para colar no console do navegador
├── .github/workflows/ci.yml
└── docker-compose.yml
```

## Roadmap

- [ ] Vários administradores, com perfis e permissões
- [ ] Odômetro e km reais no fim da viagem, para comparar com a estimativa
- [ ] Aviso aos motoristas e passageiros por WhatsApp ou e-mail
- [ ] Média de desgaste ajustável por veículo
- [ ] Agenda de manutenção preventiva por veículo
- [ ] Exportar a agenda e o relatório em PDF
- [ ] Adaptador do Google Maps como segundo provedor de mapas
- [ ] Refresh token e sessão em cookie `HttpOnly`

## Autor

**Lucas Mendes**, estudante de Análise e Desenvolvimento de Sistemas no SENAI Goiás.

## Licença

[MIT](LICENSE)
