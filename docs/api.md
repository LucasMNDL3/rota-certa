# API REST

A documentação interativa completa fica no Swagger UI, em `http://localhost:8080/swagger-ui.html` com o backend rodando. Este arquivo é o resumo para leitura rápida.

## Convenções

- Base: `/api`. JSON em UTF-8.
- Autenticação: `Authorization: Bearer <token>` em tudo, exceto `/api/auth/**`.
- Datas: `AAAA-MM-DD`. Instantes: ISO 8601 em UTC (`2026-12-02T15:04:05Z`).
- Valores monetários e medidas: números decimais (`6.29`, `7.40`). O frontend só exibe, quem calcula é o backend.
- Recursos de outro entregador respondem `404` (RN02).
- Erros seguem o **Problem Details** (RFC 9457):

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos estão inválidos.",
  "instance": "/api/auth/registro",
  "erros": { "email": "E-mail inválido." }
}
```

## Endpoints

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/auth/registro` | Cria conta e devolve token |
| `POST` | `/api/auth/login` | Autentica e devolve token |
| `GET` | `/api/conta` | Dados do entregador autenticado |
| `GET` | `/api/veiculos?incluirInativos=false` | Lista veículos |
| `POST` | `/api/veiculos` | Cadastra veículo |
| `GET` `PUT` | `/api/veiculos/{id}` | Busca ou atualiza veículo |
| `DELETE` | `/api/veiculos/{id}` | Desativa veículo (RN09) |
| `POST` | `/api/veiculos/{id}/reativacao` | Reativa veículo |
| `GET` | `/api/jornadas?de=&ate=` | Lista jornadas do período (padrão: 30 dias) |
| `POST` | `/api/jornadas` | Abre jornada |
| `GET` `PUT` `DELETE` | `/api/jornadas/{id}` | Busca, atualiza ou exclui jornada |
| `GET` `POST` | `/api/jornadas/{id}/corridas` | Lista ou registra corridas |
| `POST` | `/api/jornadas/{id}/corridas/simulacao` | Calcula a corrida sem salvar |
| `PATCH` | `/api/jornadas/{id}/corridas/{corridaId}` | Atualiza valor recebido, plataforma e observação |
| `DELETE` | `/api/jornadas/{id}/corridas/{corridaId}` | Exclui corrida |
| `GET` `POST` | `/api/jornadas/{id}/despesas` | Lista ou registra despesas |
| `PUT` `DELETE` | `/api/jornadas/{id}/despesas/{despesaId}` | Atualiza ou exclui despesa |
| `GET` | `/api/relatorios/jornadas/{id}` | Resumo financeiro da jornada |
| `GET` | `/api/relatorios/periodo?de=&ate=` | Resumo do período, com totais e dias |
| `GET` | `/api/mapa/sugestoes?texto=` | Autocomplete de endereço (mínimo de 3 caracteres) |
| `GET` | `/api/mapa/provedor` | Provedor de mapas ativo e se é simulado |

## Exemplo: um dia de trabalho

```http
POST /api/veiculos
{ "apelido": "Titan 160", "tipo": "MOTO", "placa": "ABC1D23", "consumos": { "GASOLINA": 38 } }

POST /api/jornadas
{ "data": "2026-12-02", "veiculoPadraoId": "…", "combustivel": "GASOLINA", "precoLitro": 6.29 }

POST /api/jornadas/{id}/corridas
{ "origem": "Praça Cívica, Goiânia", "destino": "Rua T-63, Setor Bueno, Goiânia", "valorRecebido": 12.00, "plataforma": "iFood" }

POST /api/jornadas/{id}/corridas
{ "distanciaKm": 17, "combustivel": "ETANOL", "precoLitro": 4.49, "valorRecebido": 20.00 }
```

`combustivel` e `precoLitro` são opcionais: sem eles vale o que está na jornada. Se `combustivel` for diferente do da jornada, `precoLitro` é obrigatório (RN18); sem ele a resposta é `422`:

```json
{ "status": 422, "title": "Regra de negócio violada", "detail": "Informe o preço do litro de etanol: a jornada está com gasolina." }
```

Resposta da corrida (resumida):

```json
{
  "id": "6f1c…",
  "origem": { "endereco": "Praça Cívica, Centro, Goiânia, GO, Brasil", "latitude": -16.6799, "longitude": -49.2539 },
  "destino": { "endereco": "Rua T-63, Setor Bueno, Goiânia, GO, Brasil", "latitude": -16.7061, "longitude": -49.2701 },
  "distanciaKm": 7.40,
  "duracaoMinutos": 14,
  "modoDistancia": "ROTA_CALCULADA",
  "combustivel": "GASOLINA",
  "precoLitro": 6.290,
  "consumoKmPorLitro": 38.00,
  "litros": 0.195,
  "custoCombustivel": 1.22,
  "custoDesgasteKm": 0.20,
  "custoDesgaste": 1.48,
  "custoTotal": 2.70,
  "valorRecebido": 12.00,
  "saldo": 9.30,
  "plataforma": "iFood"
}
```

A resposta do veículo traz em `custoDesgastePorKm` a média de desgaste do tipo dele: R$ 0,20 para moto e R$ 0,30 para carro (RN16).

Para informar a distância sem usar o mapa (RF08), envie `distanciaKm` no lugar de `origem` e `destino`:

```json
{ "distanciaKm": 7.4, "valorRecebido": 12.00 }
```

## Códigos de resposta

| Status | Quando |
|---|---|
| `200` / `201` / `204` | Sucesso |
| `400` | Corpo mal formatado ou campo inválido (lista em `erros`) |
| `401` | Sem token, token expirado ou login incorreto |
| `404` | Recurso inexistente ou de outro entregador |
| `409` | E-mail já cadastrado, jornada já existente na data |
| `422` | Regra de negócio violada, endereço não encontrado |
| `503` | API de mapas fora do ar, sem cota ou com chave inválida |
