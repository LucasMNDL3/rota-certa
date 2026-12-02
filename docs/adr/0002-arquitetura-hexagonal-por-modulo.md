# 0002. Arquitetura hexagonal organizada por módulo de negócio

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

O núcleo de valor do sistema é uma regra de negócio (quanto custou cada corrida e quanto sobrou no fim do dia) que depende de dois detalhes que podem mudar: o banco de dados e, principalmente, o provedor de mapas. A organização tradicional por camada técnica (`controller/`, `service/`, `repository/`, `model/`) espalha cada funcionalidade por pastas distantes e não impede que regras de negócio dependam de JPA ou de HTTP.

## Decisão

1. **Pacotes por módulo de negócio** no primeiro nível: `conta`, `veiculo`, `jornada`, `mapa`, `corrida`, `despesa`, `relatorio`.
2. **Portas e Adaptadores dentro de cada módulo:**
   - `dominio/`: classes Java puras com as regras. Sem anotações de Spring ou JPA.
   - `aplicacao/`: serviços de caso de uso (transacionais) e as **portas** (`aplicacao/porta/`), que são interfaces para o que o caso de uso precisa do mundo externo.
   - `adaptador/web/` e `adaptador/persistencia/` (e `adaptador/ors/` no módulo de mapas): implementações concretas.
3. **Entidades JPA separadas do domínio.** Cada adaptador de persistência tem sua `*Entity` e converte de/para o objeto de domínio.
4. **Módulos conversam pela camada de aplicação** (ex.: `CorridaServico` usa `JornadaServico`), nunca pelo repositório de outro módulo.
5. **Aggregates pequenos referenciados por id.** `Corrida` e `Despesa` guardam `jornadaId`, em vez de serem coleções dentro de `Jornada`.
6. A regra de dependência é **verificada automaticamente** por testes ArchUnit.

## Alternativas consideradas

- **Camadas técnicas globais.** Mais conhecida, mas mistura módulos e não protege o domínio.
- **Anotações JPA direto nas classes de domínio.** Reduz o número de classes e é uma escolha pragmática comum. Foi descartada porque acopla o modelo de negócio ao Hibernate (construtor vazio obrigatório, setters, proxies) e impediria testar o domínio sem o framework.
- **`Jornada` como aggregate contendo corridas e despesas.** Modela bem o "dia", mas cada nova corrida carregaria e regravaria o dia inteiro, e o mapeamento JPA de coleções com remoção de órfãos é fonte comum de bugs. Referência por id resolve com menos acoplamento.

## Consequências

- **Positivas:** o domínio é testado com JUnit puro, em milissegundos. Trocar o provedor de mapas é escrever um novo adaptador. Cada módulo pode ser lido de forma isolada.
- **Negativas:** mais classes (entidade de domínio + entidade JPA + mapeamento). O mapeamento é escrito à mão, em métodos `de(...)` e `paraDominio()`, para ficar explícito. Se o volume crescer, dá para adotar MapStruct.
