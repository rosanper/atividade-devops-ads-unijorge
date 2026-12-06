# Prática 5 – Observabilidade

Logs estruturados, métricas, dashboard, alertas e simulação de incidente para a ByteStore.

```text
observability/
├── docker-compose.yml           # aplicação + Prometheus + Grafana
├── gerar-trafego.ps1            # gera requisições para alimentar o dashboard
├── prometheus/
│   ├── prometheus.yml           # coleta de métricas
│   └── alerts.yml               # regras de alerta
├── grafana/
│   ├── provisioning/            # datasource e dashboard carregados automaticamente
│   └── dashboards/bytestore.json
└── INCIDENTE.md                 # relato da simulação de incidente
```

Mudanças no código da aplicação:

| Arquivo | O que mudou |
|---|---|
| `pom.xml` | dependências `spring-boot-starter-actuator` e `micrometer-registry-prometheus` |
| `application.properties` | endpoint de métricas, histograma de tempo de resposta, logs em JSON, flag da falha simulada |
| `config/RequestIdFilter.java` | cria um `requestId` por requisição (aparece nos logs e no cabeçalho `X-Request-Id`) |
| `service/CheckoutService.java` e `controller/CheckoutController.java` | novo `POST /api/carrinho/checkout`, com logs estruturados e a falha controlada |
| `dto/CheckoutResponse.java` | resposta do checkout |
| testes | `CheckoutControllerTest` e `CheckoutFalhaSimuladaTest` |

## Pré-requisitos

- Docker Desktop em execução.
- Portas livres: `8081` (aplicação), `9090` (Prometheus) e `3000` (Grafana).
- JAR atualizado, pois o Dockerfile copia `target/bytestore-0.0.1-SNAPSHOT.jar`:
  ```powershell
  .\mvnw.cmd -B -ntp clean verify
  ```

---

## Procedimento 1 – Logs estruturados

**O que foi feito:** o Spring Boot foi configurado para escrever os logs em JSON (`logging.structured.format.console=logstash`). Os campos `@timestamp`, `@version` e outros foram renomeados ou removidos para chegar ao formato pedido. A classe `CheckoutService` registra `action` e `error_code` em cada evento. O `RequestIdFilter` inclui o `requestId`.

Exemplo de log de erro (saída real da aplicação):

```json
{"timestamp":"2026-12-06T19:57:27.939Z","message":"Falha na comunicação com o banco de dados","logger_name":"com.bytestore.bytestore.service.CheckoutService","level":"ERROR","requestId":"f3cc5648","action":"checkout","error_code":"DB_TIMEOUT"}
```

**Como verificar:**

```powershell
cd observability
docker compose up -d --build
curl.exe -i -X POST http://127.0.0.1:8081/api/carrinho/checkout
docker logs bytestore-obs 2>&1 | Select-String checkout
```

A chamada acima, com o carrinho vazio, devolve 400 e gera um log `WARN` com `error_code` igual a `CARRINHO_VAZIO`. Veja também o cabeçalho `X-Request-Id` na resposta: ele aparece no log da mesma requisição.

---

## Procedimento 2 – Métricas

O Actuator expõe as métricas em `/actuator/prometheus`:

```powershell
curl.exe -s http://127.0.0.1:8081/actuator/prometheus | Select-String "process_cpu_usage|jvm_memory_used_bytes|http_server_requests_seconds_count"
```

| Requisito | Métrica no Prometheus |
|---|---|
| Utilização de CPU | `process_cpu_usage` (processo) e `system_cpu_usage` (sistema) |
| Memória | `jvm_memory_used_bytes` e `jvm_memory_max_bytes` (filtrar `area="heap"`) |
| Quantidade de requisições | `http_server_requests_seconds_count` |
| Taxa de erros | a mesma métrica, filtrando `status=~"5.."` e dividindo pelo total |
| Tempo de resposta | `http_server_requests_seconds_sum`, `_count` e `_bucket` (p95) |

O histograma (`_bucket`) é habilitado em `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.

---

## Procedimento 3 – Dashboard (Prometheus + Grafana)

```powershell
cd observability
docker compose up -d --build
```

1. Abra `http://127.0.0.1:9090/targets` e confirme que o alvo `bytestore` está **UP**.
2. Abra `http://127.0.0.1:3000` (sem login), vá em **Dashboards** e abra **ByteStore - Observabilidade**.
3. Gere tráfego em outro terminal:
   ```powershell
   .\gerar-trafego.ps1 -Repeticoes 100
   ```
4. Os painéis (CPU, memória, requisições por segundo, taxa de erros, tempo de resposta e "aplicação no ar") passam a mostrar dados em poucos segundos.

O datasource e o dashboard são carregados automaticamente a partir de `grafana/provisioning` e `grafana/dashboards`.

---

## Procedimento 4 – Alertas

Definidos em `prometheus/alerts.yml`:

| Alerta | Condição | Duração |
|---|---|---|
| `CpuAlta` | `process_cpu_usage` acima de 80% | 1 min |
| `TaxaDeErrosAlta` | requisições 5xx acima de 5% do total | 30 s |
| `TempoDeRespostaAlto` | p95 do tempo de resposta acima de 1 s | 30 s |
| `AplicacaoForaDoAr` | alvo `up == 0` | 30 s |

Para ver o estado, abra `http://127.0.0.1:9090/alerts`. Cada alerta passa por **Inactive**, **Pending** (condição verdadeira, aguardando a duração) e **Firing** (disparado).

> O alerta de CPU dificilmente dispara no laboratório, pois a aplicação usa pouca CPU. Para demonstrar, reduza temporariamente o limite em `alerts.yml` (por exemplo `> 0.01`) e reinicie o Prometheus com `docker compose restart prometheus`.

---

## Procedimento 5 – Simulação de incidente

A falha controlada simula um timeout de banco no checkout: com `FALHA_CHECKOUT=true`, o endpoint espera 2 segundos e responde 500 com `error_code: DB_TIMEOUT`.

**1. Provocar a falha**

```powershell
cd observability
$env:FALHA_CHECKOUT = "true"
docker compose up -d
.\gerar-trafego.ps1 -Repeticoes 60
```

**2. Investigar seguindo o fluxo**

| Etapa | O que fazer |
|---|---|
| **Sintoma** | Em `http://127.0.0.1:9090/alerts`, `TaxaDeErrosAlta` e `TempoDeRespostaAlto` ficam em Firing. Os clientes recebem 500 no checkout. |
| **Métrica** | No dashboard, a taxa de erros sobe e o tempo de resposta (p95) passa de 1 s. |
| **Trace (simplificado)** | Faça uma requisição e anote o `X-Request-Id`: `curl.exe -i -X POST http://127.0.0.1:8081/api/carrinho/checkout` |
| **Log** | `docker logs bytestore-obs 2>&1 \| Select-String <requestId>` mostra o log `ERROR` com `error_code: DB_TIMEOUT`. |
| **Causa-raiz** | O checkout falha ao acessar o banco (no laboratório, a falha foi ligada por `FALHA_CHECKOUT=true`). |
| **Correção** | Desligar a falha e recriar a aplicação (abaixo). |

**3. Corrigir e confirmar**

```powershell
$env:FALHA_CHECKOUT = "false"
docker compose up -d
.\gerar-trafego.ps1 -Repeticoes 30
```

A taxa de erros volta a zero e os alertas retornam a Inactive após cerca de 1 minuto.

Registre o resultado em [INCIDENTE.md](INCIDENTE.md).

> **Sobre o trace:** não foi instalado um APM completo. O `requestId` faz o papel do Trace ID: liga a resposta que o cliente recebeu ao log da mesma requisição. Para rastreamento distribuído de verdade seria preciso Micrometer Tracing com Zipkin ou Jaeger.

---

## Encerrar

```powershell
docker compose down
```

## Evidências sugeridas

- `curl` do `/actuator/prometheus` mostrando as métricas;
- logs JSON (`docker logs bytestore-obs`);
- Prometheus em **Targets** (UP) e em **Alerts**;
- dashboard do Grafana com tráfego normal;
- dashboard e alertas durante o incidente;
- log `DB_TIMEOUT` localizado pelo `requestId`;
- dashboard após a correção.
