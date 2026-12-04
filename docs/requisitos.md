# Requisitos

## 1. Visão do produto

O RotaCerta organiza a **agenda de uma frota**: quais veículos saem, com qual motorista, levando quem, para onde e em que horário. O sistema não deixa marcar duas coisas ao mesmo tempo. Um carro, um motorista ou um passageiro não aparecem em duas viagens que se cruzam, e motorista de férias ou de atestado não entra na escala.

Cada viagem também mostra quanto custou: a distância vem de uma API de mapas, o combustível sai do consumo do veículo, e entram ainda o desgaste por km e as despesas lançadas (alimentação, pedágio, hospedagem).

| | |
|---|---|
| **Para quem** | Quem organiza veículos e motoristas de uma frota: prefeituras, secretarias, empresas de serviço, guinchos, transportadoras pequenas |
| **Problema** | A escala vive em planilhas e grupos de mensagem; dois pedidos usam o mesmo carro, o motorista escalado estava de folga, e ninguém sabe quanto cada viagem custou |
| **Proposta** | Uma agenda única que recusa choques de horário na hora de salvar e calcula o custo de cada viagem |

> A versão 0.x do RotaCerta era um controle de custos para entregadores autônomos. A evolução está no [README](../README.md#evolução-do-projeto) e no [ADR 0010](adr/0010-de-entregadores-para-gestao-de-frota.md).

## 2. Personas

- **Administrador (Lucas, 34 anos):** organiza a frota da secretaria. Recebe os pedidos de viagem, escolhe veículo e motorista, avisa os passageiros e presta contas dos gastos. Usa o computador no escritório e o celular para consultar a agenda na rua.
- **Motorista (não usa o sistema):** recebe a escala do administrador. Seus dados (CNH, afastamentos) são mantidos pelo administrador.

## 3. Requisitos funcionais

| Código | Requisito |
|---|---|
| RF01 | O sistema tem **um único login**, o do administrador, definido nas variáveis de ambiente. Não há cadastro público. |
| RF02 | O administrador cadastra **veículos**: prefixo, tipo (carro, caminhonete, van, caminhão ou guincho), marca, modelo, ano, placa, lugares para passageiros, CNH exigida e consumo por combustível. Pode desativar e reativar. |
| RF03 | O administrador cadastra **motoristas**: nome, telefone, categoria e validade da CNH. Pode desativar e reativar. |
| RF04 | O administrador registra **afastamentos** do motorista: férias, atestado, folga, licença ou outro motivo, com primeiro e último dia. |
| RF05 | O administrador cadastra **passageiros**: nome, documento e telefone. Pode cadastrar um passageiro na hora, dentro da viagem. |
| RF06 | O administrador **agenda viagens**: veículo, motorista, passageiros, local de saída, destinos em ordem, se volta ao local de saída, data e hora de saída e de retorno, combustível, preço do litro e observação. |
| RF07 | Antes de salvar, a tela mostra quem está **ocupado no horário** (veículo ou motorista em outra viagem, motorista afastado, passageiro em outra viagem), com o motivo. Ao salvar, choques são recusados com a lista completa. |
| RF08 | A **distância** da viagem é calculada por uma API de mapas, passando pelos destinos na ordem e, se for o caso, voltando ao local de saída. Caminhões e guinchos usam o perfil de veículo pesado. |
| RF09 | Os campos de local **sugerem endereços** enquanto o administrador digita (autocomplete). |
| RF10 | Se o mapa não encontrar o local ou estiver fora do ar, o administrador pode **informar os km** à mão. |
| RF11 | O sistema mostra o **custo estimado** antes de salvar: litros, combustível, desgaste, total, custo por km e por passageiro. |
| RF12 | O administrador lança **despesas** da viagem por categoria (alimentação, hospedagem, pedágio, estacionamento, manutenção, lavagem, outros). |
| RF13 | A **agenda** mostra a frota na semana ou num dia, com uma linha por veículo ou por motorista, as viagens e os afastamentos. No celular, aparece em lista dia a dia. |
| RF14 | Cada viagem tem uma **página própria** com percurso, veículo, motorista, passageiros, custos e despesas. |
| RF15 | O administrador pode **editar, cancelar ou excluir** uma viagem. Cancelada, ela fica no histórico e libera o horário. |
| RF16 | O sistema apresenta o **relatório de um período**: viagens, km, passageiros, combustível, desgaste, despesas, custo total, custo por km e os mesmos totais por veículo, por motorista e por dia. |
| RF17 | A tela de **portarias** mostra as viagens do mês numa tabela, uma linha por viagem, com as colunas da planilha da frota: portaria, passageiros, cidades, saída e retorno, veículo e placa, motorista e situação. Tem busca, filtro por situação e ordenação por coluna. O veículo e o motorista **se trocam direto na linha**, numa lista que já apaga quem está ocupado; o resto da viagem se edita no formulário. A linha também permite abrir, editar, **duplicar** e cancelar a viagem. |
| RF18 | A tela de **disponibilidade** mostra veículos e motoristas com a situação num horário (agora, se nenhum for escolhido): disponível, em viagem (com portaria, destino e hora da volta), em uso, em manutenção, afastado ou conferir CNH. De cada linha se agenda uma portaria com o recurso e o horário já preenchidos. |
| RF19 | O administrador marca um veículo como **em uso fora da agenda** ou **em manutenção**, com previsão de volta opcional, e o libera depois. |
| RF20 | O administrador escolhe o **veículo preferido** de cada motorista. Sem preferência, vale o veículo que ele **mais usou** nos últimos 90 dias. Ao agendar, escolher o motorista já marca esse veículo, se estiver livre. |
| RF21 | Quando o veículo volta antes do previsto, o administrador **registra o retorno** e o horário seguinte fica livre. |

## 4. Regras de negócio

| Código | Regra |
|---|---|
| RN01 | Existe **um administrador**. Na inicialização, o sistema cria ou atualiza o administrador com `ADMIN_NOME`, `ADMIN_EMAIL` e `ADMIN_SENHA` e remove qualquer outro. A senha do `.env` é sempre a que vale (de 8 a 72 caracteres). Tokens sem a marca de administrador são recusados. |
| RN02 | O **prefixo** do veículo é único, guardado em maiúsculas e sem espaços repetidos: "v-01" e "V-01" são o mesmo. Aceita letras, números, hífen, barra e espaço, até 20 caracteres. |
| RN03 | **Lugares** são os assentos para passageiros, sem contar o motorista (de 0 a 60). Uma viagem não leva mais passageiros do que o veículo comporta. |
| RN04 | Todo veículo tem consumo para pelo menos um combustível, entre 1 e 100 km/l. |
| RN05 | Veículo, motorista ou passageiro **desativado** não entra em viagem. Nada é apagado: viagens antigas continuam apontando para eles. |
| RN06 | A viagem usa o **consumo do veículo no combustível escolhido**. O veículo precisa ter consumo cadastrado para esse combustível. |
| RN07 | **Combustível** = distância × preço do litro ÷ consumo, em 2 casas (half-up). **Litros** = distância ÷ consumo, em 3 casas. O valor é calculado a partir da conta exata, não dos litros arredondados. |
| RN08 | O consumo, o preço do litro e a média de desgaste usados ficam **guardados na viagem** (snapshot). Editar o veículo depois não muda viagens antigas; editar a viagem recalcula o custo com os valores do momento. |
| RN09 | Na edição, a rota só é recalculada no mapa se os locais, a volta ou o veículo mudarem. |
| RN10 | A distância informada à mão é maior que zero e no máximo 20.000 km. |
| RN11 | A **CNH exigida** pelo veículo é B, C, D ou E; com mais de 8 lugares para passageiros, no mínimo D (CTB, art. 143). A CNH do motorista precisa **cobrir** a exigida: as categorias formam uma escada (B < C < D < E) e cada uma permite as de baixo. AB, AC, AD e AE valem como B, C, D e E. A categoria A sozinha não dirige veículo da frota. |
| RN12 | A CNH do motorista precisa **valer até o último dia** da viagem. |
| RN13 | Motorista **afastado** em qualquer dia da viagem não pode ser escalado. |
| RN14 | Um motorista não tem dois afastamentos no mesmo dia, e não pode ser afastado num período em que já está escalado: primeiro troca-se o motorista das viagens. |
| RN15 | Afastamento do tipo "Outro" e despesa da categoria "Outros" precisam de descrição. Um afastamento tem no máximo 366 dias. |
| RN16 | O **documento** do passageiro é opcional e único quando informado. É guardado só com letras e números em maiúsculas: "123.456.789-09" e "12345678909" são o mesmo. |
| RN17 | Uma viagem tem pelo menos 1 e no máximo **10 destinos**, e no máximo 60 passageiros. |
| RN18 | O **retorno** precisa ser depois da saída, e a viagem dura no máximo 31 dias. |
| RN19 | Os horários são gravados em UTC e exibidos no fuso de Brasília (configurável em `FUSO_HORARIO`). Um "dia" (afastamentos, filtros, relatórios) vai da 00:00 às 24:00 nesse fuso. |
| RN20 | Um **veículo** não pode estar em duas viagens que se cruzam. |
| RN21 | Um **motorista** não pode estar em duas viagens que se cruzam, mesmo em veículos diferentes. Se precisar de dois motoristas, são duas viagens em dois veículos. |
| RN22 | Um **passageiro** não pode estar em duas viagens que se cruzam. |
| RN23 | O período da viagem inclui a saída e exclui o retorno. Quem volta às 12:00 não choca com quem sai às 12:00. |
| RN24 | Viagem **cancelada** não ocupa a agenda e não pode mais ser editada. Pode receber despesas, porque um gasto feito antes do cancelamento continua sendo gasto. |
| RN25 | **Desgaste** = distância × média de desgaste por km do tipo do veículo, em 2 casas. As médias são configuráveis ([ADR 0013](adr/0013-desgaste-por-tipo-de-veiculo-da-frota.md)). |
| RN26 | **Custo da viagem** = combustível + desgaste + despesas. Custo por km = custo ÷ distância. Custo por passageiro = custo ÷ passageiros, quando há passageiros. |
| RN27 | Não existe despesa de "abastecimento": o combustível já é estimado pela distância, e lançar os dois duplicaria o gasto. |
| RN28 | O relatório considera as viagens não canceladas que **saíram** no período (de até 366 dias). Uma viagem entra no dia da saída, mesmo que volte depois. |
| RN29 | A **portaria** é o número do documento que autoriza a viagem. É opcional e única quando informada, guardada em maiúsculas e sem espaços, com até 20 caracteres (letras, números, barra, ponto e hífen): " 75 / 2026 " e "75/2026" são a mesma. Uma viagem cancelada mantém o número. A sugestão para a próxima é o maior número só com algarismos mais um. |
| RN30 | Veículo marcado como **em uso fora da agenda** ou **em manutenção** não entra em viagem que cruze o período da marcação, que vai do momento em que foi marcado até a previsão de volta ou, sem previsão, até ser liberado. Passada a previsão, o veículo volta sozinho para a escala. Trocar só a previsão mantém o início; trocar o motivo recomeça agora. Veículo desativado não pode ser marcado ([ADR 0014](adr/0014-situacao-do-veiculo-pela-agenda-com-marcacao-a-mao.md)). |
| RN31 | Trocar o veículo ou o motorista na tabela de portarias é uma edição como outra qualquer: mantém locais, horários, combustível e preço, e passa por todas as regras da escala. Se o novo veículo não tiver consumo para o combustível da viagem, a troca é recusada e a viagem se edita no formulário. |
| RN32 | Só uma viagem **em andamento** pode ter o retorno registrado. O retorno passa a ser o momento do registro, e o custo não muda, porque a distância é a da viagem planejada. |
| RN33 | O veículo preferido é só uma sugestão: não reserva o veículo nem impede outro motorista de usá-lo, e precisa estar ativo quando é escolhido. O veículo **mais usado** é o ativo com mais viagens não canceladas do motorista saindo nos últimos 90 dias; no empate, o da viagem mais recente. |

### Exemplo de cálculo (RN07, RN25, RN26)

Van que faz **9 km/l** no diesel, diesel a **R$ 6,10**, viagem Goiânia, Anápolis e volta com **112 km**, 3 passageiros e R$ 45,00 de almoço:

```
litros       = 112 ÷ 9               = 12,444 L
combustível  = 112 × 6,10 ÷ 9        = R$ 75,91
desgaste     = 112 × R$ 0,65 (van)   = R$ 72,80
despesas                             = R$ 45,00
custo        = 75,91 + 72,80 + 45,00 = R$ 193,71
por km       = 193,71 ÷ 112          = R$ 1,73
por pessoa   = 193,71 ÷ 3            = R$ 64,57
```

### Exemplo de choque de horário (RN20 a RN23)

O V-01 está numa viagem de **10/12, 07:00 às 12:00**.

| Nova viagem com o V-01 | Resultado |
|---|---|
| 10/12, 11:00 às 15:00 | Recusada: "O veículo V-01 já está em uso 10/12 das 07:00 às 12:00 (viagem para Anápolis)." |
| 10/12, 12:00 às 15:00 | Aceita: volta e saída no mesmo minuto não se cruzam |
| 10/12, 08:00 às 09:00, depois de cancelar a primeira | Aceita: cancelada não ocupa a agenda |

## 5. Requisitos não funcionais

| Código | Requisito |
|---|---|
| RNF01 | **Segurança:** senha com hash BCrypt, API stateless com JWT, chave da API de mapas só no backend. |
| RNF02 | **Integridade da agenda:** as regras de choque de veículo e motorista são garantidas também pelo banco (restrições de exclusão), para valer mesmo com duas gravações simultâneas ([ADR 0011](adr/0011-choque-de-horario-na-aplicacao-e-no-banco.md)). |
| RNF03 | **Precisão:** dinheiro e medidas com `BigDecimal` e arredondamento half-up. |
| RNF04 | **Economia da cota de mapas:** rotas calculadas ficam em cache por 6 horas; o autocomplete espera o usuário parar de digitar. |
| RNF05 | **Usabilidade:** interface em português do Brasil, mobile-first, com foco visível, rótulos em todos os campos e contraste adequado. A agenda funciona no celular como lista. |
| RNF06 | **Testabilidade:** domínio em Java puro, testes de arquitetura (ArchUnit) e testes de integração com PostgreSQL real (Testcontainers). |
| RNF07 | **Portabilidade:** sobe inteiro com `docker compose up`; sem chave de mapas, usa um provedor simulado. |

## 6. Fora do escopo desta versão

- Login de motoristas e aplicativo do motorista.
- Vários administradores, perfis e permissões.
- Odômetro e km reais ao fim da viagem.
- Registro de abastecimentos reais.
- Notificações (WhatsApp, e-mail) para motoristas e passageiros.
- Manutenção preventiva por veículo (a marcação "em manutenção" da RN30 é manual, sem plano de revisões).
- Importação da planilha da frota. Os dados de exemplo são fictícios.
