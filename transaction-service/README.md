# Transaction Service

Financial operations management microservice for the Online Banking System.

## Responsibility

This service handles:
- Execution of financial transactions (deposits, withdrawals, transfers)
- Cross-currency transfer logic with automatic exchange rate conversion
- Management and execution of recurring scheduled payments
- Validation of funds and account status via Account Service integration (JMS request/reply)
- Exchange rate lookups via Currency Service integration (JMS request/reply)
- Asynchronous audit log delivery via Audit Service integration (JMS one-way)

## Build & Run

```bash
# From the project root
mvn clean install

# Run the service
cd transaction-service
mvn spring-boot:run
```

The service starts at `http://localhost:8082/api/v1`.

## Security, Observability, Persistence

### OAuth2 Resource Server (JWT)

The service is protected by Spring Security OAuth2 Resource Server in JWT mode,
following the `seminar-security` pattern. All endpoints require a Bearer token
from the MUNI identity provider; scopes are mapped per HTTP method:

| Endpoint | Method | Required scope |
|----------|--------|----------------|
| `/transactions/**`, `/scheduled-payments/**` | GET | `test_read` |
| `/transactions/**`, `/scheduled-payments/**` | POST, PUT, DELETE | `test_write` |
| `/admin/seed`, `/admin/data` | POST, DELETE | `test_write` |
| `/actuator/health`, `/actuator/prometheus`, `/swagger-ui/**` | GET | public |

Configuration (overridable via env vars):

| Property | Default |
|----------|---------|
| `OAUTH2_ISSUER_URI` | `https://id.muni.cz/oidc/` |
| `OAUTH2_AUDIENCE`   | `7e02a0a9-446a-412d-ad2b-90add47b0fdd` (seminar OIDC client_id) |

The MUNI IdP issues access tokens with `"typ": "at+jwt"` (RFC 9068). Spring
Boot's default JWT validator only accepts `"typ": "JWT"`, so `SecurityConfig`
declares a custom `JwtDecoder` bean built with
`JwtValidators.createAtJwtValidator()` — same pattern as the seminar's
`MyResourceServer`. The bean is `@Profile("!test")`; `TestSecurityConfig`
provides a stub decoder for the integration test suite.

```bash
export TOKEN='eyJ…'
curl -H "Authorization: Bearer $TOKEN" http://localhost:8082/api/v1/transactions/1
```

See the root README for token acquisition steps via the seminar `confidential-client`.

### Observability — Actuator + Prometheus

Exposed actuator endpoints: `/actuator/health`, `/actuator/info`,
`/actuator/metrics`, `/actuator/prometheus`. Health and Prometheus are public
(scraped by the docker-compose Prometheus instance); the rest require
authentication.

Domain metrics published by `TransactionMetricsService`:

| Metric | Type | Description |
|--------|------|-------------|
| `transaction_deposits` | counter | Successful deposits |
| `transaction_withdrawals` | counter | Successful withdrawals |
| `transaction_transfers` | counter | Successful transfers |
| `transaction_failures` | counter | Transactions rejected by business rules / remote services |
| `transaction_scheduled_payments_created` | counter | New scheduled payments |
| `transaction_scheduled_payments_executed` | counter | Successful scheduled-payment executions |
| `transaction_scheduled_payments_failed` | counter | Failed scheduled-payment executions |
| `transaction_transactions_current` | gauge | Live `transactions` row count |
| `transaction_scheduled_payments_current` | gauge | Live `scheduled_payments` row count |

Visualised in the preloaded Grafana dashboard `Banking — Overview` at
`http://localhost:3000/d/banking-overview`.

### Persistence — Liquibase + H2

Schema and seed data are managed by Liquibase changesets at
`src/main/resources/db/changelog/`:

- `db.changelog-master.yaml` — master include file (Spring Boot default location).
- `changesets/001_schema.xml` — `transactions` and `scheduled_payments` tables.
- `changesets/002_seed_data.xml` — eight realistic historical transactions
  (deposits, withdrawals, single- and cross-currency transfers) and four
  scheduled payments (mix of `ACTIVE`, `PAUSED`, daily/weekly/monthly).

Hibernate runs in `validate` mode; Liquibase is the only source of truth for
schema. The Liquibase context defaults to `seed` (controlled by
`LIQUIBASE_CONTEXTS`) — set to e.g. `schema` to skip seed inserts.

Seed inserts deliberately **do not** specify explicit `id` values — IDENTITY
assigns them, so the auto-increment counter advances naturally and runtime
inserts cannot collide with seeded rows.

#### Admin endpoints (test_write scope)

```bash
# Reset DB to a small deterministic baseline
curl -X POST   -H "Authorization: Bearer $TOKEN" http://localhost:8082/api/v1/admin/seed

# Truncate everything
curl -X DELETE -H "Authorization: Bearer $TOKEN" http://localhost:8082/api/v1/admin/data
```

## Architecture

The service follows an N-tier layered architecture:

```
REST Controller  -->  Facade  -->  Service  -->  Integration Clients  -->  External Services
                                      |
                                      v
                                  Repository
```

| Layer | Package | Responsibility |
|-------|---------|---------------|
| REST | `rest/` | HTTP endpoints, schema validation (`@Valid`) |
| Exception Handling | `rest/exceptionhandling/` | Global error responses |
| Facade | `facade/` | Orchestrates logic, maps internal entities to public DTOs |
| Service | `service/` | Core business logic, transaction execution, scheduling |
| Integration | `integration/` | JMS clients for Account and Currency services |
| Messaging | `messaging/` | JMS producers (audit logs) |
| Repository | `data/repository/` | Spring Data JPA repositories on H2 |
| Model | `data/model/` | Domain entities (`Transaction`, `ScheduledPayment`) |
| DTOs | `api/` | Data transfer objects for REST layer |
| Mappers | `mappers/` | MapStruct interfaces for entity-DTO conversion |

## Package Structure

```
cz.muni.fi.pa165.banking.transaction
├── App.java                          -- Spring Boot entry point
├── api/                              -- DTOs
│   ├── DepositRequestDto             -- input: deposit
│   ├── WithdrawRequestDto            -- input: withdrawal
│   ├── TransferRequestDto            -- input: transfer
│   ├── TransactionDetailedViewDto    -- output: transaction details
│   ├── ScheduledPaymentCreateDto     -- input: create recurring payment
│   └── ...
├── config/
│   ├── ClientConfig                  -- Jackson ObjectMapper configuration
│   └── JmsConfig                     -- JmsTemplate (transacted, request-reply)
├── data/
│   ├── enums/
│   │   ├── TransactionType           -- DEPOSIT, WITHDRAWAL, TRANSFER
│   │   ├── TransactionStatus         -- PENDING, COMPLETED, FAILED
│   │   ├── Recurrence                -- DAILY, WEEKLY, MONTHLY
│   │   └── ScheduledPaymentStatus    -- ACTIVE, PAUSED, FAILED
│   ├── model/
│   │   ├── Transaction               -- Financial record entity
│   │   └── ScheduledPayment          -- Recurring payment rule
│   └── repository/
│       ├── TransactionRepository
│       └── ScheduledPaymentRepository
├── exceptions/
│   └── ResourceNotFoundException
├── facade/
│   ├── TransactionFacade             -- Transaction processing entry point
│   └── ScheduledPaymentFacade        -- Scheduled payment management
├── integration/
│   ├── AccountClient                 -- Account Service contract
│   ├── JmsAccountClient              -- JMS request/reply impl of AccountClient
│   ├── CurrencyClient                -- Currency Service contract
│   ├── JmsCurrencyClient             -- JMS request/reply impl of CurrencyClient
│   └── dto/                          -- DTOs for external service responses
├── messaging/
│   └── AuditLogMessageProducer       -- Publishes audit events to Artemis
├── mappers/
│   ├── TransactionMapper             -- MapStruct
│   └── ScheduledPaymentMapper
├── rest/
│   ├── TransactionRestController     -- /transactions endpoints
│   ├── ScheduledPaymentRestController -- /scheduled-payments endpoints
│   └── exceptionhandling/
│       └── CustomRestGlobalExceptionHandling
└── service/
    ├── TransactionService            -- Executes payments, handles conversions
    └── ScheduledPaymentService       -- Background job for recurring payments
```

## REST API

### Transactions

| Method | Endpoint | Description | Response |
|--------|----------|-------------|----------|
| `POST` | `/transactions/deposit` | Deposit funds to an account | `201` — `TransactionDetailedViewDto` |
| `POST` | `/transactions/withdraw` | Withdraw funds from an account | `201` — `TransactionDetailedViewDto` |
| `POST` | `/transactions/transfer` | Transfer funds between accounts | `201` — `TransactionDetailedViewDto` |
| `GET` | `/transactions/{id}` | Get transaction details | `200` — `TransactionDetailedViewDto` |
| `GET` | `/transactions/account/{id}`| List transactions for account | `200` — `List<TransactionBasicViewDto>` |

### Scheduled Payments

| Method | Endpoint | Description | Response |
|--------|----------|-------------|----------|
| `POST` | `/scheduled-payments` | Create a new recurring payment | `201` — `ScheduledPaymentDetailedViewDto` |
| `GET` | `/scheduled-payments/{id}`| Get scheduled payment details | `200` — `ScheduledPaymentDetailedViewDto` |
| `GET` | `/scheduled-payments/account/{id}` | List scheduled payments for account | `200` — `List<ScheduledPaymentBasicViewDto>` |

### Request Body Examples

#### Deposit / Withdraw
```json
{
  "account_id": 1,
  "amount": 500.00
}
```

#### Transfer
```json
{
  "source_account_id": 1,
  "destination_account_id": 2,
  "amount": 100.00
}
```
> **Note:** The `amount` is interpreted in the currency of the **source account**. If the destination account has a different currency, the amount is automatically converted using the current exchange rate.

#### Create Scheduled Payment
```json
{
  "source_account_id": 1,
  "destination_account_id": 2,
  "amount": 50.00,
  "recurrence": "MONTHLY",
  "start_date": "2026-06-01"
}
```

### Error Responses

| HTTP Status | Trigger |
|-------------|---------|
| `400` | Validation errors, insufficient funds (via Account Service) |
| `404` | Transaction/Payment/Account not found |
| `500` | External service (Currency/Account) unavailable |

## Non-Trivial Business Logic

### 1. Cross-Currency Transfers

When a transfer is requested between accounts with different currencies:
1. The service detects the currency mismatch by querying Account Service.
2. It fetches the current exchange rate from **Currency Service**.
3. It calculates the converted amount (`sourceAmount * rate`).
4. It atomically (logically) creates a transaction record containing:
   - Original amount and currency
   - Exchange rate used
   - Converted amount
5. It instructs Account Service to debit the source and credit the destination with the respective calculated amounts.

### 2. Scheduled Payment Execution Engine

A background job (`@Scheduled`) runs periodically (configured via cron) to process recurring payments:
1. Scans the database for active payments due for execution.
2. Verifies that the source account is `ACTIVE` (skips frozen accounts).
3. Executes a standard transfer transaction.
4. On success: Updates the `lastExecutedAt` timestamp and calculates the next execution date based on recurrence (DAILY/WEEKLY/MONTHLY).
5. On failure: Increments a failure counter. If max retries are exceeded, the payment is marked as `FAILED`.

## Tests

Test suite covers every layer with a mix of Mockito unit tests, Spring Data JPA slice tests, and a full Spring Boot integration test.

| Layer | Type | Count | Description |
|-------|------|------|-------------|
| Service | Unit (Mockito) | 18 | Business logic, currency conversion, scheduling, retry/failure handling, metrics interactions |
| Facade | Unit (Mockito) | 12 | Orchestration, entity-DTO mapping, error propagation |
| Controller | Unit (Mockito) | 8 | Direct controller method invocation, status codes |
| Controller | `@WebMvcTest` (M3) | 12 | Full MVC stack: serialization, request validation, error mapping |
| Repository | `@DataJpaTest` | 13 | Custom finders + CRUD coverage on both repositories |
| JMS Clients | Unit (Mockito) | 7 | `JmsAccountClient`, `JmsCurrencyClient` request/reply success and error paths |
| Messaging | Unit (Mockito) | 4 | `AuditLogMessageProducer` JSON serialization, JMS dispatch, failure swallowing |
| Metrics (M3) | Unit (`SimpleMeterRegistry`) | 5 | `TransactionMetricsService` counter/gauge wiring + increments |
| Admin (M3) | `@SpringBootTest` + Unit | 6 | `AdminDataService` clear/reseed + `AdminDataController` delegation |
| Exception handling (M3) | Unit | 7 | `CustomRestExceptionHandler` per-exception status + body mapping |
| Spring Context | `@SpringBootTest` | 1 | Application context loads with mocked external clients |
| Integration | `@SpringBootTest` | 1 | End-to-end deposit flow: REST → Service → JPA → H2 |
| Integration (M3) | `@SpringBootTest` + `MockMvc` | 7 | OAuth2 401/403/200 scope matrix, public actuator endpoints |
| **Total** | | **101** | |

Run unit tests:
```bash
mvn test -pl transaction-service
```

Run unit + integration tests:
```bash
mvn verify -pl transaction-service
```

## Configuration

`application.yml`:

| Property | Value | Purpose |
|----------|-------|---------|
| `server.port` | `8082` | HTTP port |
| `account.queue.name` | `account.operations.queue` | JMS queue for account operations (request/reply) |
| `currency.queue.operations` | `currency.operations.queue` | JMS queue for currency operations (request/reply) |
| `audit.queue.name` | `audit.logs.queue` | JMS queue for audit log events |
| `app.jms.request-timeout-ms` | `5000` | Reply timeout for synchronous JMS calls |
| `app.scheduled-payments.cron` | `0 0 10 * * *` | Cron expression for payment job (default: daily 10 AM) |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Hibernate validates only; Liquibase owns the schema|
| `spring.liquibase.contexts` | `seed` (`LIQUIBASE_CONTEXTS`) | Set to `schema` to skip seed inserts|
| `spring.security.oauth2.resourceserver.jwt.issuer-uri` | `https://id.muni.cz/oidc/` (`OAUTH2_ISSUER_URI`) | JWT issuer|
| `spring.security.oauth2.resourceserver.jwt.audiences` | seminar client_id (`OAUTH2_AUDIENCE`) | Expected `aud` claim|
| `management.endpoints.web.exposure.include` | `health,info,metrics,prometheus` | Actuator endpoints (M3) |

## JMS Integrations (Artemis)

`transaction-service` is a pure JMS client — it talks to other services exclusively through Artemis. The shared `JmsTemplate` is configured with `sessionTransacted = true` in `config/JmsConfig.java`, so each outgoing send participates in the calling `@Transactional` boundary.

| Integration | Direction | Queue | Pattern | Implementation |
|-------------|-----------|-------|---------|----------------|
| Audit | one-way send | `audit.queue.name` (default `audit.logs.queue`) | fire-and-forget | `messaging/AuditLogMessageProducer.java` |
| Account ops | request/reply | `account.queue.name` (default `account.operations.queue`) | `JmsTemplate.sendAndReceive` (auto `JMSReplyTo`) | `integration/JmsAccountClient.java` |
| Currency ops | request/reply | `currency.queue.operations` (default `currency.operations.queue`) | `JmsTemplate.sendAndReceive` (auto `JMSReplyTo`) | `integration/JmsCurrencyClient.java` |

Broker connection: `spring.artemis.mode`, `spring.artemis.broker-url`, `spring.artemis.user`, `spring.artemis.password` — all environment-overridable.

### Audit message payload (JSON)

```json
{
  "entity_type": "TRANSACTION",
  "entity_id": 123,
  "action": "TRANSFER",
  "performed_by": "system",
  "details": "{\"amount\":100.00,\"currency\":\"CZK\",\"sourceAccountId\":1,\"destinationAccountId\":2}"
}
```

### Account ops request/response (JSON)

Request:
```json
{ "operation": "DEBIT", "account_id": 1, "amount": 100.00 }
```
Response:
```json
{ "success": true, "account_id": 1, "status": "ACTIVE", "currency_code": "CZK", "balance": 900.00 }
```

### Currency ops request/response (JSON)

Request:
```json
{ "operation": "GET_EXCHANGE_RATE", "from_currency_code": "CZK", "to_currency_code": "EUR" }
```
Response:
```json
{ "success": true, "operation": "GET_EXCHANGE_RATE", "from_currency_code": "CZK", "to_currency_code": "EUR", "rate": 0.04 }
```

Failed remote operations return `{"success": false, "error_message": "..."}` and surface on the caller as `IllegalStateException`.

