# API REST

A documentação interativa completa fica no Swagger UI, em `http://localhost:8080/swagger-ui.html` com o backend rodando. Este arquivo é o resumo para leitura rápida.

## Convenções

- Base: `/api`. JSON em UTF-8.
- Autenticação: `Authorization: Bearer <token>` em tudo, exceto `POST /api/auth/login`.
- Datas: `AAAA-MM-DD`. Horários: ISO 8601 em UTC (`2026-12-10T10:00:00Z` é 07:00 em Brasília).
- Valores monetários e medidas: números decimais (`6.29`, `112.00`). O frontend só exibe, quem calcula é o backend.
- Erros seguem o **Problem Details** (RFC 9457):

```json
{
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos estão inválidos.",
  "erros": { "prefixo": "Informe o prefixo do veículo." }
}
```

## Endpoints

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/auth/login` | Autentica o administrador e devolve o token |
| `GET` | `/api/conta` | Dados do administrador |
| `GET` `POST` | `/api/veiculos` | Lista (`?incluirInativos=true`) ou cadastra veículos |
| `GET` `PUT` `DELETE` | `/api/veiculos/{id}` | Busca, atualiza ou desativa |
| `POST` | `/api/veiculos/{id}/reativacao` | Reativa |
| `PUT` | `/api/veiculos/{id}/situacao` | Marca em uso fora da agenda ou em manutenção, com previsão opcional; sem `motivo`, libera |
| `GET` `POST` | `/api/motoristas` | Lista ou cadastra motoristas |
| `GET` `PUT` `DELETE` | `/api/motoristas/{id}` | Busca, atualiza ou desativa |
| `POST` | `/api/motoristas/{id}/reativacao` | Reativa |
| `PUT` | `/api/motoristas/{id}/veiculo-preferido` | Define ou tira (`veiculoId` nulo) o veículo preferido |
| `GET` `POST` | `/api/motoristas/{id}/afastamentos` | Afastamentos do motorista |
| `PUT` `DELETE` | `/api/motoristas/{id}/afastamentos/{afastamentoId}` | Atualiza ou exclui |
| `GET` | `/api/afastamentos?de=&ate=` | Afastamentos de todos os motoristas no período (agenda) |
| `GET` `POST` | `/api/passageiros` | Lista ou cadastra passageiros |
| `GET` `PUT` `DELETE` | `/api/passageiros/{id}` | Busca, atualiza ou desativa |
| `POST` | `/api/passageiros/{id}/reativacao` | Reativa |
| `GET` | `/api/viagens?de=&ate=` | Viagens com algum horário no período. Filtros: `veiculoId`, `motoristaId`, `passageiroId`, `incluirCanceladas` |
| `POST` | `/api/viagens` | Agenda uma viagem (`409` com `choques` se houver conflito) |
| `POST` | `/api/viagens/simulacao` | Calcula percurso e custo sem salvar |
| `GET` | `/api/viagens/disponibilidade?saida=&retorno=&ignorar=` | Quem está ocupado no horário, e por quê (inclui veículos em uso ou em manutenção) |
| `GET` | `/api/viagens/proxima-portaria` | Sugere o próximo número de portaria |
| `GET` `PUT` `DELETE` | `/api/viagens/{id}` | Busca, altera ou exclui |
| `PATCH` | `/api/viagens/{id}/escala` | Troca o veículo e/ou o motorista, mantendo o resto (`409` com `choques` se houver conflito) |
| `POST` | `/api/viagens/{id}/retorno` | Registra que o veículo voltou agora (só viagem em andamento) |
| `POST` | `/api/viagens/{id}/cancelamento` | Cancela e libera o horário |
| `GET` `POST` | `/api/viagens/{id}/despesas` | Despesas da viagem |
| `PUT` `DELETE` | `/api/viagens/{id}/despesas/{despesaId}` | Atualiza ou exclui |
| `GET` | `/api/relatorios/periodo?de=&ate=` | Custos por período, veículo, motorista e dia |
| `GET` | `/api/mapa/sugestoes?texto=` | Autocomplete de endereços |
| `GET` | `/api/mapa/provedor` | Provedor de mapas ativo (real ou simulado) |

## Exemplos

### Login

```http
POST /api/auth/login
{ "email": "admin@rotacerta.local", "senha": "rotacerta123" }
```

```json
{ "token": "eyJ…", "expiraEm": "2026-12-04T23:00:00Z", "administrador": { "nome": "Administrador", "email": "admin@rotacerta.local" } }
```

### Veículo

```http
POST /api/veiculos
{
  "prefixo": "VAN-01", "tipo": "VAN", "modelo": "Sprinter 416", "placa": "UIO3C45",
  "lugares": 15, "categoriaCnh": "D", "consumos": { "DIESEL": 9 }
}
```

A resposta traz `custoDesgastePorKm`, a média do tipo (R$ 0,65 para van, RN25). Van com mais de 8 lugares e `categoriaCnh` B responde `422`.

### Agendar viagem

```http
POST /api/viagens
{
  "veiculoId": "…", "motoristaId": "…", "passageiroIds": ["…", "…", "…"],
  "saida": "2026-12-10T10:00:00Z", "retorno": "2026-12-10T21:00:00Z",
  "origem": "Garagem da Secretaria, Goiânia, GO",
  "destinos": ["Anápolis, GO"],
  "retornaAOrigem": true,
  "combustivel": "DIESEL", "precoLitro": 6.10,
  "observacao": "Levar documentos do convênio"
}
```

Sem `distanciaKm`, o mapa calcula a rota pelas paradas. Com `distanciaKm`, vale a distância informada (RF10).

Resposta (resumida):

```json
{
  "id": "6f1c…",
  "situacao": "AGENDADA",
  "veiculo": { "prefixo": "VAN-01", "tipo": "VAN", "lugares": 15, "categoriaCnh": "D" },
  "motorista": { "nome": "João Pereira" },
  "passageiros": [{ "nome": "Beatriz Alves" }, { "nome": "Luana Martins" }, { "nome": "Rafael Costa" }],
  "destinos": [{ "endereco": "Anápolis, GO, Brasil", "latitude": -16.33, "longitude": -48.95 }],
  "distanciaKm": 112.00,
  "modoDistancia": "ROTA_CALCULADA",
  "litros": 12.444,
  "custoDesgasteKm": 0.6500,
  "custos": {
    "combustivel": 75.91, "desgaste": 72.80, "despesas": 0.00,
    "total": 148.71, "custoPorKm": 1.33, "custoPorPassageiro": 49.57
  },
  "despesas": []
}
```

### Choque de horário

Se o veículo, o motorista ou algum passageiro já estiverem em outra viagem no horário, ou se o motorista estiver afastado, a resposta é `409` com todos os choques:

```json
{
  "title": "Choque de horário",
  "status": 409,
  "detail": "O veículo VAN-01 já está em uso 10/12 das 07:00 às 12:00 (viagem para Anápolis).",
  "choques": [
    { "recurso": "VEICULO", "recursoId": "…", "viagemId": "…",
      "mensagem": "O veículo VAN-01 já está em uso 10/12 das 07:00 às 12:00 (viagem para Anápolis)." },
    { "recurso": "PASSAGEIRO", "recursoId": "…", "viagemId": "…",
      "mensagem": "Beatriz Alves já está em outra viagem 10/12 das 07:00 às 12:00 (VAN-01 para Anápolis)." },
    { "recurso": "MOTORISTA", "recursoId": "…", "viagemId": null,
      "mensagem": "Ana Rocha está afastado nesse período (férias de 02/12 a 12/12)." }
  ]
}
```

### Disponibilidade

```http
GET /api/viagens/disponibilidade?saida=2026-12-10T10:00:00Z&retorno=2026-12-10T21:00:00Z
```

```json
[
  { "recurso": "VEICULO", "recursoId": "…", "viagemId": "…", "motivo": "Em viagem para Anápolis, 10/12 das 07:00 às 12:00" },
  { "recurso": "MOTORISTA", "recursoId": "…", "viagemId": null, "motivo": "Afastado: férias de 02/12 a 12/12" }
]
```

Na edição de uma viagem, envie `ignorar` com o id dela, para ela não aparecer como ocupando o próprio horário.

### Afastamento

```http
POST /api/motoristas/{id}/afastamentos
{ "tipo": "ATESTADO", "inicio": "2026-12-10", "fim": "2026-12-12", "observacao": null }
```

Se o motorista já estiver escalado no período, a resposta é `409` com as viagens em `choques`: troque o motorista delas antes (RN14).

## Códigos de resposta

| Status | Quando |
|---|---|
| `200` / `201` / `204` | Sucesso |
| `400` | Corpo mal formatado ou campo inválido (lista em `erros`) |
| `401` | Sem token, token inválido ou expirado, login incorreto |
| `404` | Recurso inexistente |
| `409` | Choque de horário (`choques`), prefixo ou documento repetido, afastamento sobreposto |
| `422` | Regra de negócio: CNH, lotação, cadastro desativado, retorno antes da saída, viagem cancelada, local não encontrado |
| `503` | API de mapas fora do ar, sem cota ou com chave inválida |

### Portaria, troca na tabela e retorno antecipado

A viagem aceita o campo opcional `portaria` (único quando informado). Para sugerir o número:

```http
GET /api/viagens/proxima-portaria
```

```json
{ "portaria": "76" }
```

Trocar o veículo e o motorista direto na lista de portarias (o que vier nulo continua como está):

```http
PATCH /api/viagens/{id}/escala
{ "veiculoId": "8a1c…", "motoristaId": "f02b…" }
```

O veículo voltou antes do previsto:

```http
POST /api/viagens/{id}/retorno
```

### Veículo em uso ou em manutenção

```http
PUT /api/veiculos/{id}/situacao
{ "motivo": "MANUTENCAO", "previsao": "2026-12-06T21:00:00Z" }
```

O veículo passa a ter `indisponibilidade` na resposta e não entra em viagem que cruze o período, de agora até a previsão. Para liberar, envie `{}` ou `{ "motivo": null }`. Uma viagem que esbarra na marcação volta com `409`:

```json
{
  "title": "Choque de horário",
  "choques": [
    { "recurso": "VEICULO", "viagemId": null, "mensagem": "O veículo VAN-01 está em manutenção desde 04/12 às 14:30, com previsão até 06/12 às 18:00." }
  ]
}
```

### Veículo preferido do motorista

```http
PUT /api/motoristas/{id}/veiculo-preferido
{ "veiculoId": "8a1c…" }
```

Cada motorista na resposta traz `veiculoPreferidoId` (escolhido pelo administrador) e `veiculoMaisUsadoId` (o veículo ativo com mais viagens dele nos últimos 90 dias).

