# 0001. Monorepo com backend e frontend

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

O RotaCerta tem um backend (Spring Boot) e um frontend (React). É um projeto de uma pessoa, usado também como portfólio. Quem avalia o projeto precisa conseguir entender e rodar tudo com o mínimo de passos.

## Decisão

Manter backend e frontend no mesmo repositório, em `backend/` e `frontend/`, com documentação, `docker-compose.yml` e pipeline de CI na raiz.

## Alternativas consideradas

- **Dois repositórios.** Separa melhor os ciclos de versão, mas duplica a documentação, exige coordenar mudanças de contrato da API entre dois PRs e obriga o avaliador a clonar e configurar duas coisas.

## Consequências

- Uma mudança de contrato da API (DTO no backend + tipo no frontend) vai num único commit.
- `docker compose up` na raiz sobe o sistema completo.
- O CI roda os dois jobs em paralelo. Se o projeto crescer, dá para filtrar por caminho (`paths:`) para não rodar o job do frontend quando só o backend mudar.
