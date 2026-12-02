# 0007. Esquema versionado com Flyway e Hibernate em modo `validate`

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

`spring.jpa.hibernate.ddl-auto=update` é cômodo no começo, mas não versiona as mudanças, não cria constraints de forma previsível (`check`, `unique` composto, `on delete cascade`) e pode alterar o banco de produção de forma silenciosa.

## Decisão

- Todas as mudanças de esquema são scripts SQL versionados em `db/migration` (`V1__esquema_inicial.sql`, `V2__...`), aplicados pelo Flyway na inicialização.
- O Hibernate roda com `ddl-auto: validate`: confere se as entidades batem com as tabelas e falha na inicialização se não baterem.
- Os testes de integração rodam as migrações reais contra um PostgreSQL real (Testcontainers), não contra H2.

## Consequências

- O banco é reproduzível em qualquer máquina e o histórico de mudanças fica no git.
- Toda mudança de entidade exige uma migração correspondente. O `validate` lembra disso na hora.
- Migrações já aplicadas **nunca** são editadas. Correções viram uma nova versão.
