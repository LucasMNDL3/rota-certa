# Requisitos e regras de negócio

## 1. Visão do produto

Entregadores autônomos (iFood, 99Food, Rappi, Lalamove, Loggi, entregas particulares) normalmente sabem **quanto receberam** no dia, mas não sabem **quanto gastaram** para receber. Combustível, alimentação, pedágio e manutenção somem no meio da rotina, e o "ganho" do aplicativo é confundido com lucro.

O **RotaCerta** resolve isso com três ideias:

1. **Cada dia trabalhado é uma jornada.** Tudo o que acontece no dia fica agrupado nela.
2. **Cada corrida tem custo de combustível calculado automaticamente.** O entregador informa origem e destino, o sistema descobre a distância por uma API de mapas e usa o consumo do veículo para calcular litros e reais.
3. **Qualquer outro gasto vira uma despesa da jornada**, com categoria.

4. **O desgaste do veículo também entra na conta.** Pneus, óleo, revisão e desvalorização viram um custo por km, somado a cada corrida.

O resultado é um painel com o **lucro real** por dia e por período.

## 2. Personas

| Persona | Contexto | O que precisa |
|---|---|---|
| **Entregador de moto** | 15 a 30 corridas por dia, usa o celular entre uma entrega e outra | Registrar a corrida em segundos, ver o custo na hora |
| **Entregador de carro** | Menos corridas, distâncias maiores, às vezes paga pedágio e estacionamento | Saber se a corrida longa compensa e controlar despesas extras |

## 3. Requisitos funcionais

| Código | Requisito |
|---|---|
| RF01 | O entregador cria uma conta com nome, e-mail e senha. |
| RF02 | O entregador faz login com e-mail e senha e recebe um token de acesso. |
| RF03 | O entregador cadastra, edita, lista e desativa os próprios veículos (moto ou carro). |
| RF04 | Cada veículo informa o consumo médio (km/l) para cada combustível que aceita (ex.: flex com gasolina e etanol). |
| RF05 | O entregador abre uma **jornada** para uma data, informando o combustível e o preço do litro daquele dia, e opcionalmente o veículo padrão. |
| RF06 | O entregador lista as jornadas por intervalo de datas. |
| RF07 | O entregador registra uma **corrida** na jornada informando origem e destino por endereço. O sistema calcula a distância pela API de mapas. |
| RF08 | Quando a API de mapas não estiver disponível ou o endereço não for encontrado, o entregador pode informar a distância manualmente. |
| RF09 | Antes de salvar, o entregador pode **simular** a corrida e ver km, litros e custo estimado. |
| RF10 | O entregador informa opcionalmente o valor recebido, a plataforma (iFood, 99 etc.) e uma observação na corrida, e pode editar esses campos depois. |
| RF11 | O entregador registra **despesas** na jornada (alimentação, pedágio, manutenção, estacionamento, lavagem, celular/internet, outros) com descrição e valor. |
| RF12 | O sistema apresenta o **resumo da jornada**: km rodados, litros, custo de combustível, despesas por categoria, ganhos e lucro líquido. |
| RF13 | O sistema apresenta o **resumo de um período** (ex.: semana, mês) com os mesmos totais e a evolução dia a dia. |
| RF14 | O campo de endereço sugere endereços enquanto o entregador digita (autocomplete). |
| RF15 | O entregador pode excluir corridas, despesas e jornadas. Excluir uma jornada exclui suas corridas e despesas. |
| RF16 | O entregador cadastra no veículo os **itens de desgaste** (pneus, óleo, revisão, desvalorização…), cada um com o custo para repor e a durabilidade em km. O sistema mostra o custo de desgaste por km e soma esse custo em cada corrida. |

## 4. Regras de negócio

| Código | Regra |
|---|---|
| RN01 | O e-mail é único no sistema (sem diferenciar maiúsculas e minúsculas). |
| RN02 | Cada entregador só enxerga e altera os próprios dados. Recursos de outro entregador são tratados como inexistentes (HTTP 404). |
| RN03 | Existe no máximo **uma jornada por data** para cada entregador. |
| RN04 | Um veículo precisa ter consumo informado para pelo menos um combustível. O consumo deve estar entre 1 e 100 km/l. |
| RN05 | Uma corrida usa o veículo informado nela ou, se não informado, o veículo padrão da jornada. Sem nenhum dos dois, a corrida é rejeitada. |
| RN06 | A corrida usa o combustível e o preço do litro da jornada, a menos que sejam informados na própria corrida. O veículo precisa aceitar esse combustível. |
| RN07 | **Fórmula do combustível:** `litros = distância (km) ÷ consumo (km/l)` e `custo = distância × preço do litro ÷ consumo`. Litros são arredondados para 3 casas e reais para 2 casas (arredondamento *half-up*). O custo é calculado a partir do valor exato, não dos litros já arredondados. |
| RN08 | A corrida **guarda uma cópia** (snapshot) do consumo, do combustível e do preço usados no cálculo. Alterar o veículo ou a jornada depois **não muda** o custo de corridas já registradas. ([ADR 0005](adr/0005-snapshot-de-custos-na-corrida.md)) |
| RN09 | Veículos não são apagados, apenas desativados, porque corridas antigas fazem referência a eles. Veículos desativados não podem receber novas corridas. |
| RN10 | O custo de combustível é sempre **estimado pela distância**. Por isso não existe a categoria "abastecimento" em despesas, para não contar o mesmo gasto duas vezes. |
| RN11 | **Lucro líquido** = soma dos valores recebidos − custo de combustível − desgaste do veículo − despesas. Corridas sem valor recebido contam como R$ 0,00 de ganho. |
| RN12 | **Custo por km** = (custo de combustível + desgaste + despesas) ÷ km rodados. Se não houver km rodados, o indicador não é exibido. |
| RN13 | O período de um relatório pode ter no máximo 366 dias. |
| RN14 | Valores monetários são positivos, com no máximo 2 casas decimais. Distância informada manualmente deve ser maior que zero e no máximo 2.000 km. |
| RN15 | Uma despesa da categoria **Outros** precisa de descrição, para o entregador saber depois do que se tratava. |
| RN16 | **Custo de desgaste por km** do veículo = soma, para cada item, de `custo ÷ durabilidade em km`. Cada parcela usa 6 casas e a soma é arredondada para 4 casas (*half-up*). Sem itens cadastrados, o desgaste é zero. Máximo de 20 itens por veículo. |
| RN17 | **Desgaste da corrida** = distância × custo de desgaste por km, arredondado para 2 casas. A taxa usada fica guardada na corrida (snapshot, RN08). **Custo da corrida** = combustível + desgaste, e o saldo da corrida é o valor recebido menos esse custo. ([ADR 0008](adr/0008-custo-de-desgaste-por-itens.md)) |

### Exemplo de cálculo (RN07)

Moto que faz **38 km/l** na gasolina, gasolina a **R$ 6,29**, corrida de **7,4 km**:

```
litros = 7,4 ÷ 38           = 0,194736... → 0,195 L
custo  = 7,4 × 6,29 ÷ 38    = 1,22489...  → R$ 1,22
```

### Exemplo de desgaste (RN16 e RN17)

A mesma moto com três itens de desgaste:

| Item | Custo | Troca a cada | Custo por km |
|---|---|---|---|
| Pneus | R$ 450 | 12.000 km | R$ 0,0375 |
| Troca de óleo | R$ 50 | 1.000 km | R$ 0,0500 |
| Desvalorização | R$ 3.000 | 30.000 km | R$ 0,1000 |
| **Total** | | | **R$ 0,1875/km** |

```
desgaste da corrida = 7,4 × 0,1875 = 1,3875 → R$ 1,39
custo da corrida    = 1,22 + 1,39            = R$ 2,61
```

Se a corrida pagou R$ 12,00, sobram R$ 9,39, e não os R$ 10,78 que apareceriam olhando só para o combustível.

## 5. Requisitos não funcionais

| Código | Requisito |
|---|---|
| RNF01 | Senhas armazenadas apenas como hash BCrypt. |
| RNF02 | Autenticação *stateless* com JWT assinado (HS256), expiração configurável. |
| RNF03 | A chave da API de mapas fica só no backend. O frontend nunca fala direto com o provedor de mapas. |
| RNF04 | O provedor de mapas pode ser trocado sem alterar regras de negócio (porta + adaptador). |
| RNF05 | A interface é *mobile-first*: tudo precisa funcionar bem em uma tela de celular. |
| RNF06 | Erros da API seguem o formato **Problem Details** (RFC 9457). |
| RNF07 | O esquema do banco é versionado com Flyway. O Hibernate só valida o esquema, nunca o altera. |
| RNF08 | A API é documentada com OpenAPI e Swagger UI. |
| RNF09 | Toda alteração no repositório passa por integração contínua (build, testes e lint). |
| RNF10 | O projeto inteiro sobe com um único `docker compose up`. |

## 6. Fora do escopo da primeira versão

- Corridas com várias paradas (rota com mais de dois pontos).
- Importação automática de ganhos das plataformas.
- Registro de abastecimentos reais e comparação com o consumo estimado.
- Veículos elétricos (custo por kWh).
- Aplicativo nativo. A interface web responsiva cobre o uso no celular.

Esses itens estão no [roadmap do README](../README.md#roadmap).
