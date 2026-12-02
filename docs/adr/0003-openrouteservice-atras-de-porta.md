# 0003. OpenRouteService como provedor de mapas, isolado atrás de uma porta

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

Para calcular o custo da corrida a partir de endereços, o sistema precisa de duas operações externas: **geocodificação** (texto → coordenadas) e **roteamento** (coordenadas → distância pela malha viária). O autocomplete de endereço é desejável. O projeto é pessoal e de portfólio, então não deve depender de cartão de crédito para funcionar.

## Decisão

1. Usar o **OpenRouteService (ORS)**, da HeiGIT, como provedor padrão: tem plano gratuito com chave e sem cartão, e oferece geocodificação, autocomplete e rotas.
2. Definir a porta `ProvedorDeMapas` no módulo `mapa` com três operações: `geocodificar`, `sugerir` e `rotear`. Nenhuma outra parte do sistema conhece o ORS.
3. Oferecer um segundo adaptador, `ProvedorDeMapasSimulado`, para desenvolvimento e demonstração sem chave.
4. A chave fica **só no backend** (variável `ORS_API_KEY`). O frontend chama `/api/mapa/...`.
5. Motos usam o perfil `driving-car` do ORS, que não tem perfil específico para motocicleta. A diferença de trajeto é pequena para entregas urbanas.

## Alternativas consideradas

- **Google Maps Platform.** Melhor qualidade de endereço no Brasil, mas exige conta de faturamento com cartão. É o candidato natural a um segundo adaptador real.
- **Nominatim + OSRM (servidores públicos).** Sem chave, mas as políticas de uso dos servidores públicos proíbem uso intenso e autocomplete.
- **Mapbox.** Bom autocomplete, mas também exige cartão.

## Consequências

- Adicionar o Google Maps é escrever `GoogleMapsProvedor implements ProvedorDeMapas` e ativá-lo por propriedade. Nenhum caso de uso muda.
- O plano gratuito do ORS tem limite diário de requisições. O autocomplete usa *debounce* no frontend e mínimo de 3 caracteres para economizar cota.
- Quando o ORS falha ou fica sem cota, o sistema responde `503` e o usuário pode informar a distância manualmente (RF08).
- A qualidade da geocodificação depende do OpenStreetMap, que pode ser fraca para endereços muito específicos. Por isso o sistema mostra o endereço que o provedor entendeu antes de salvar (simulação, RF09).

## Nota de 02/12/2026

A HeiGIT desligou o endereço `api.openrouteservice.org` em novembro de 2026 e passou a servir as mesmas APIs em `api.heigit.org` (geocodificação em `/pelias/v1`, rotas em `/openrouteservice/v2`). A decisão continua válida. A migração confirmou a consequência prevista acima: só o adaptador `OpenRouteServiceProvedor` e a URL base mudaram, sem tocar em nenhum caso de uso.
