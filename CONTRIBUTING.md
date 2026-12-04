# Como contribuir

## Fluxo

1. Crie uma branch a partir da `main`: `feat/nome-curto`, `fix/nome-curto` ou `docs/nome-curto`.
2. Faça commits pequenos seguindo o padrão abaixo.
3. Rode as verificações locais.
4. Abra um pull request. O CI precisa passar antes do merge.

## Mensagens de commit

O projeto segue [Conventional Commits](https://www.conventionalcommits.org/pt-br/), em português:

```
<tipo>(<escopo opcional>): <resumo no imperativo, minúsculo, sem ponto final>

<corpo opcional explicando o porquê>
```

| Tipo | Uso |
|---|---|
| `feat` | Nova funcionalidade |
| `fix` | Correção de bug |
| `docs` | Só documentação |
| `test` | Testes novos ou ajustes em testes |
| `refactor` | Mudança de código sem alterar comportamento |
| `build` | Dependências, Docker, configuração de build |
| `ci` | Pipeline de integração contínua |
| `chore` | Manutenção que não se encaixa acima |

Escopos usados: `conta`, `veiculo`, `motorista`, `passageiro`, `viagem`, `agenda`, `mapa`, `relatorio`, `banco`, `backend`, `frontend`.

Exemplo: `feat(viagem): avisar quem está ocupado antes de salvar`

## Verificações locais

```bash
# Backend: unitários, ArchUnit e integração (precisa do Docker rodando, por causa do Testcontainers)
cd backend && mvn verify

# Frontend
cd frontend && npm run lint && npm test && npm run build
```

## Regras da arquitetura

- Regra de negócio nova vai para `dominio/`, em Java puro. O `ArquiteturaTest` quebra o build se o domínio importar Spring ou JPA.
- Mudança de esquema do banco vai em uma **nova** migração `V<n>__descricao.sql`. Migrações aplicadas não são editadas.
- Decisão de arquitetura relevante ganha um ADR em `docs/adr/`.
- Mudança de contrato da API atualiza também `frontend/src/types/api.ts` e `docs/api.md`, no mesmo commit.
