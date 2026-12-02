# 0006. `BigDecimal` para dinheiro e medidas

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

`double` e `float` não representam valores decimais com exatidão (`0.1 + 0.2 = 0.30000000000000004`). Somando centenas de corridas por mês, o erro aparece em centavos e quebra a confiança no relatório.

## Decisão

- Valores monetários, distâncias, litros, consumos e preços são `BigDecimal` no Java e `numeric(p,s)` no PostgreSQL.
- Escalas definidas no domínio:

  | Grandeza | Escala | Exemplo |
  |---|---|---|
  | Reais | 2 | `1.22` |
  | Preço do litro | 3 | `6.299` |
  | Litros | 3 | `0.195` |
  | Quilômetros | 2 | `7.40` |
  | Consumo (km/l) | 2 | `38.00` |

- Arredondamento `RoundingMode.HALF_UP`, aplicado **uma vez**, no fim do cálculo (RN07).
- Na API JSON os valores trafegam como números. No frontend são formatados com `Intl.NumberFormat('pt-BR')` e nunca usados para recalcular custos: quem calcula é o backend.

## Consequências

- Código um pouco mais verboso (`a.multiply(b)` em vez de `a * b`), concentrado na `CalculadoraDeCombustivel`.
- Testes comparam valores com `isEqualByComparingTo`, para que `1.2` e `1.20` sejam considerados iguais.
