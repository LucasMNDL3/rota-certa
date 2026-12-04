# 0013. Média de desgaste por tipo de veículo da frota

- **Status:** Aceito
- **Data:** 2026-12-04
- **Substitui:** [0009](0009-desgaste-por-media-por-tipo-de-veiculo.md)

## Contexto

O [ADR 0009](0009-desgaste-por-media-por-tipo-de-veiculo.md) definiu uma média de desgaste por km para moto e carro. A frota da versão 1.0 tem carros, caminhonetes, vans, caminhões e guinchos, e não tem motos. Pneus, manutenção e desvalorização de um caminhão custam bem mais por km que os de um carro.

## Decisão

1. A `TabelaDeDesgaste` passa a ter uma média para **cada tipo** de veículo, e todo tipo precisa ter a sua:

   | Tipo | Média padrão | Variável |
   |---|---|---|
   | Carro | R$ 0,30/km | `DESGASTE_CARRO_POR_KM` |
   | Caminhonete | R$ 0,55/km | `DESGASTE_CAMINHONETE_POR_KM` |
   | Van | R$ 0,65/km | `DESGASTE_VAN_POR_KM` |
   | Caminhão | R$ 1,00/km | `DESGASTE_CAMINHAO_POR_KM` |
   | Guincho | R$ 0,90/km | `DESGASTE_GUINCHO_POR_KM` |

2. Como antes, a média cobre manutenção, pneus e desvalorização e deixa de fora seguro e IPVA, que dependem do tempo e não dos km.
3. A viagem guarda a média usada (snapshot); mudar a configuração não altera viagens já salvas.

## Fontes das estimativas (pesquisa em dezembro de 2026)

As médias são estimativas de ordem de grandeza, para o custo da viagem não ignorar o desgaste. Quem tiver o custo real da própria frota deve ajustar as variáveis.

- **Carro:** mantém R$ 0,30/km do [ADR 0009](0009-desgaste-por-media-por-tipo-de-veiculo.md).
- **Caminhonete:**
  - jogo de quatro pneus de cerca de R$ 3.000 para uma Hilux (O Antagonista, 2025);
  - revisões e óleo de R$ 3.500 a R$ 5.000 por ano (Carro.blog.br, 2026);
  - preço de compra de R$ 200 mil a R$ 270 mil (FIPE, junho de 2026), cerca de três vezes o de um carro popular, o que puxa a desvalorização.
- **Van:**
  - revisão da Sprinter de cerca de R$ 1.800 a cada 10 a 15 mil km (Mago dos Carros), ou cerca de R$ 0,14/km;
  - Sprinter 317 2027 a R$ 344 mil (JK Carros, 2026), com desvalorização proporcional ao preço.
- **Caminhão:**
  - o piso mínimo de frete da ANTT para veículo de dois eixos é de cerca de R$ 3,98 por km com tudo incluído: diesel, motorista, pneus, manutenção e desvalorização (Resolução ANTT 6.084/2026, via Mundo Logística);
  - tirando diesel e motorista, a parte de pneus, manutenção e desvalorização fica perto de R$ 1,00/km.
- **Guincho:**
  - guincheiros cobram a partir de R$ 2 por km rodado, mais a saída (Monitor Mercantil; GetNinjas);
  - um guincho plataforma é um caminhão leve, por isso a média fica um pouco abaixo da de caminhão.

## Alternativas consideradas

- **Média por veículo.** Mais precisa (uma Hilux e uma Strada têm custos diferentes), e continua no roadmap como campo opcional que substitui a média do tipo.

## Consequências

- O custo de viagens de caminhão e guincho fica mais realista.
- As médias são estimativas e estão documentadas como tal: o recibo mostra a média aplicada ("média de van: R$ 0,65/km × 112 km"), o que deixa a conta auditável.
