# Relato de incidente – Falha no checkout

> Preencha com os dados reais da sua execução e anexe os prints.

| Campo | Valor |
|---|---|
| Data e hora | (preencher) |
| Serviço | ByteStore – `POST /api/carrinho/checkout` |
| Origem da falha | falha controlada (`FALHA_CHECKOUT=true`) |
| Duração | (preencher: do início da falha até a correção) |

## 1. Sintoma

O que foi percebido primeiro (alerta, erro para o cliente).
Exemplo: o alerta `TaxaDeErrosAlta` entrou em Firing e o checkout passou a retornar HTTP 500.

## 2. Métrica

O que o dashboard mostrou (taxa de erros, tempo de resposta p95, requisições por segundo).
Anexar print: `evidencias/incidente-dashboard.png`.

## 3. Trace (requestId)

`X-Request-Id` capturado na resposta com erro: `(preencher)`.

## 4. Log

Log encontrado com esse `requestId`:

```json
(colar a linha de log com level ERROR e error_code)
```

## 5. Causa-raiz

(preencher) Exemplo: o checkout não conseguiu se comunicar com o banco de dados (`DB_TIMEOUT`); a falha estava ativa por configuração.

## 6. Correção

(preencher) Exemplo: a falha foi desativada (`FALHA_CHECKOUT=false`) e a aplicação foi recriada com `docker compose up -d`.

## Resultado

(preencher) Exemplo: a taxa de erros voltou a 0% e os alertas retornaram a Inactive. Anexar print.

## Lições aprendidas

(preencher) Exemplo: o `requestId` nos logs permite ligar o sintoma observado pelo cliente à causa registrada; os alertas avisaram antes de qualquer reclamação.
