# 0015. Tabelas densas que se editam na linha, como a planilha da frota

- **Status:** Aceito
- **Data:** 2026-12-04

## Contexto

A frota que usa o RotaCerta trabalhava numa planilha com uma aba por assunto: portarias (uma linha por viagem), disponibilidade, motoristas, frota e afastamentos. A versão 1.1 mostrava veículos e motoristas em cartões arredondados e as viagens agrupadas por dia. Funcionava, mas pedia mais cliques que a planilha e tinha cara de aplicativo de consumo, não de sistema de escritório.

## Decisão

1. **Portarias, Disponibilidade, Veículos e Motoristas viram tabelas densas**: linhas de 40 px, cabeçalho fixo, busca, filtro em botões colados ("Ativos | Desativados") e ordenação por coluna.
2. **Só o que é simples se edita na linha**: veículo e motorista da viagem, situação marcada do veículo e veículo preferido do motorista. Cada uma é uma lista (`<select>` nativo sob a célula), e a escolha já grava. O resto, com várias regras (horários, percurso, combustível), continua no formulário.
3. As listas da linha já **apagam quem não pode** ser escolhido e dizem por quê ("em uso na portaria 76", "CNH B, o CM-01 exige C"). A API confere tudo de novo ao gravar; a resposta aparece num aviso flutuante.
4. A situação usa **forma, cor e texto** juntos, para não depender só da cor: círculo verde (disponível), quadrado vermelho (ocupado), triângulo âmbar (manutenção), losango âmbar (conferir), quadrado hachurado (afastado).
5. Cantos quase retos (3 a 5 px) e controles de 36 px no computador. O número da portaria ganha um selo de documento, em largura expandida.

## Alternativas consideradas

- **Grade de planilha completa (AG Grid, Handsontable):** edição de qualquer célula, seleção de intervalos e colar do Excel. É muito mais do que a frota precisa, traz uma dependência pesada e deixaria passar dados que as regras recusam.
- **Editar a linha inteira em modo de edição:** mais cliques para a troca mais comum, que é só o carro ou só o motorista.
- **Arrastar viagens na agenda:** bom para mudar horários, mas a troca de recurso é mais rápida numa lista.

## Consequências

- Trocar o carro de uma portaria leva dois cliques, como na planilha, sem perder a conferência da agenda.
- No celular, as tabelas rolam para o lado. A agenda continua com a visão em lista para o celular.
- As listas da linha calculam a ocupação com as viagens do mês carregadas; uma viagem fora desse período só aparece como conflito ao gravar.
