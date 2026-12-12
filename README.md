# 🥑 AbacatePay Payment API

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![OpenTelemetry](https://img.shields.io/badge/OpenTelemetry-Tracing-7B61FF?style=for-the-badge&logo=opentelemetry&logoColor=white)

API REST para processamento de pagamentos Pix por meio da AbacatePay.

A aplicação cria cobranças, retorna o QR Code e o código Pix copia e cola, registra as transações no PostgreSQL e acompanha automaticamente a confirmação do pagamento via webhook.

## 🔄 Fluxo completo do pagamento

```mermaid
flowchart LR
    C[Cliente] -->|Solicita pagamento| API[Payment API]
    API -->|Valida os dados| V{Dados válidos?}

    V -->|Não| C
    V -->|Sim| ABA[AbacatePay]

    ABA -->|QR Code e Pix copia e cola| API
    API -->|Salva como PENDING| DB[(PostgreSQL)]
    API -->|Retorna a cobrança| C

    C -->|Realiza o Pix| ABA
    ABA -->|Envia webhook| API

    API -->|Valida secret e assinatura HMAC| W{Webhook válido?}
    W -->|Não| ABA
    W -->|Sim| DB

    DB -->|Atualiza PENDING para PAID| API
    API -->|Pagamento confirmado| C
    API -->|Libera pedido ou serviço| S[Aplicação integrada]
```

A criação e a confirmação são etapas independentes, seguindo uma máquina de estados controlada:

```text
PENDING ──► PAID ──► REFUNDED
   │         │
   │         └──► UNDER_DISPUTE ──► PAID / REFUNDED
   └──► EXPIRED
```

O pagamento começa como `PENDING`. Após o cliente realizar o Pix, a AbacatePay envia um webhook para a Payment API, que valida o segredo e a assinatura HMAC-SHA256, garante idempotência e atualiza automaticamente o status para `PAID`.

## Observabilidade e Resiliência

A aplicação conta com instrumentação completa utilizando **OpenTelemetry** (OTLP) e padrões de resiliência com **Resilience4j** (Circuit Breaker e Retry com *exponential backoff*):

* **Tracing Distribuído:** Exportação de traces e spans customizados (`abacatepay.create-pix`) via OpenTelemetry Collector para o **Grafana Tempo**.
* **Métricas e Health Checks:** Exposição de indicadores de saúde do Circuit Breaker e métricas via Spring Boot Actuator e **Prometheus**.
  ![img.png](img.png)

## ✨ Funcionalidades

- **Cobranças Pix (`POST /payments/pix`):** gera cobranças via AbacatePay e retorna QR Code em Base64 e código copia e cola.
- **Consulta de Pagamentos (`GET /payments/{id}`):** acompanha o ciclo de vida da transação (`PENDING`, `PAID`, `EXPIRED`, `REFUNDED`, `UNDER_DISPUTE`).
- **Confirmação via Webhook (`POST /webhooks/abacatepay`):** processa eventos assíncronos (`transparent.completed`, `transparent.refunded`, `transparent.disputed`) e atualiza o status automaticamente.
- **Observabilidade (`GET /actuator/health`):** expõe health checks e propaga `X-Trace-Id` e `X-Span-Id` via OpenTelemetry / Micrometer Tracing.

## 🛡️ Problemas Resolvidos

- **Idempotência de Webhooks:** registra o `id` de cada evento recebido na tabela `webhook_events`, evitando duplicidade de processamento e cobranças contabilizadas duas vezes caso o gateway reenvie notificações.
- **Autenticidade e Integridade:** valida o segredo (`X-Webhook-Secret`) em tempo constante e a assinatura `HMAC-SHA256` sobre o payload bruto antes de processar qualquer evento.
- **Consistência de Estado:** impõe uma máquina de estados rígida (ex.: impede que um pagamento já `REFUNDED` volte para `PAID` por eventos fora de ordem).
- **Resiliência e Isolamento de Falhas (Circuit Breaker / Timeouts):** protege a aplicação contra indisponibilidades ou lentidão na API externa da AbacatePay, evitando esgotamento de threads e falhas em cascata.
- **Consistência de Schema:** gerencia alterações estruturais do PostgreSQL com migrations versionadas via Flyway (`ddl-auto=validate`).

## 🔗 Endpoints

```http
POST /payments/pix          # Cria uma nova cobrança Pix
GET  /payments/{id}         # Consulta os detalhes e status de um pagamento
POST /webhooks/abacatepay   # Recebe e processa eventos de webhook da AbacatePay
GET  /actuator/health       # Verifica a saúde da aplicação e do banco
GET  /swagger-ui.html       # Documentação interativa da API
```
A documentação interativa ficará disponível em `http://localhost:8080/swagger-ui.html`.
## 👨‍💻 Autor

Desenvolvido por **Cauã Dantas Barbosa**