# Online Banking System

## Project Description

Online Banking System is an enterprise Java application developed as a semester project for the PA165 course at Masaryk University. The platform allows customers to manage their bank accounts, perform financial transactions (deposits, withdrawals, transfers), set up scheduled recurring payments, and review their financial history. Bank employees have access to administrative tools for managing customer accounts, monitoring transactions, detecting irregular financial activity, and generating statistical reports.

The system is built as a set of 4 independent Spring Boot microservices, each packaged as a separate Maven module. The architecture follows an N-tier layered design (REST Controller → Facade → Service → Repository) with clear separation of concerns. Cross-currency transactions are handled automatically using current exchange rates.

In **M3** the project gains: OAuth2 Resource Server protection (JWT, two scopes per service), versioned schema + realistic seed data via Liquibase, Prometheus metrics scraped from every service, a preloaded Grafana dashboard, a Locust load scenario, and a GitLab CI pipeline. See the **Running the full stack (M3)** and **Showcase scenario** sections below.

### Tech Stack

- **Language**: Java 25
- **Framework**: Spring Boot 4.0.3
- **Build**: Apache Maven (multi-module)
- **Persistence**: Spring Data JPA + H2 (in-memory), schema and seed managed by **Liquibase**
- **Security**: Spring Security 7, OAuth2 Resource Server (JWT, MUNI identity provider)
- **Observability**: Spring Actuator, Micrometer + Prometheus, Grafana (preloaded dashboard)
- **Mapping**: MapStruct 1.6.3
- **Testing**: JUnit 5, Mockito, AssertJ, Spring Security Test
- **Database**: H2 (in-memory for development/testing)
- **Messaging**: Apache ActiveMQ Artemis (JMS) — used by transaction/audit pipelines
- **Containerization**: Docker / Docker Compose
- **Load testing**: Locust (showcase scenario)
- **API Documentation**: OpenAPI / Swagger
- **CI**: GitLab CI

## Team Members

| Name | UCO | Role | Microservice |
|------|-----|------|----|
| Hrdlička Jakub | 582924 | Team Leader | Transaction Service |
| Viktora Dorián | 536313 | Member | Currency Service |
| Kabašta Šimon | 536672 | Member | Account Service |
| Přikryl Stanislav | 553623 | Member | Audit Service |

## Executable Modules

The project consists of the following Spring Boot applications, each in a separate Maven module:

| Module | Default Port | Description |
|--------|-------------|-------------|
| `account-service` | 8081 | Customer and bank account management |
| `transaction-service` | 8082 | Financial transactions and scheduled payments |
| `currency-service` | 8083 | Currency management and exchange rates |
| `audit-service` | 8084 | Activity logging, alerts, and reporting |

### Build & Run

Build the entire project:
```bash
mvn clean install
```

Run an individual service (from its module directory):
```bash
mvn spring-boot:run
```

### Docker

Build and run with Docker Compose:
```bash
mvn clean package -DskipTests
docker-compose up --build
```

The compose setup starts:
- `artemis`
- `account-service`
- `currency-service`
- `transaction-service`
- `audit-service`

The Artemis web console is accessible at `http://localhost:8161` (credentials: `artemis`/`artemis`).

To verify async messaging end-to-end:
1. create any transaction via `transaction-service` REST API,
2. open Artemis console and inspect queue `audit.logs.queue`,
3. verify that `audit-service` consumed and persisted the message (e.g., through its REST endpoints).

## Microservices

### Account Service

Manages customer registration, profile management, and bank account lifecycle. Each customer can own multiple bank accounts, each associated with a specific currency. Bank employees can search customers, view their accounts, and change account statuses (activate, freeze, close).

**Entities**: `Customer`, `BankAccount` (JPA entities, H2-backed)

**Functionality**:
- Account state transitions (ACTIVE → FROZEN → ACTIVE, ACTIVE → CLOSED) with validation at each step: only ACTIVE accounts can be frozen, only FROZEN accounts can be unfrozen, closing requires zero balance, and debit/credit are rejected on non-ACTIVE accounts
- Insufficient balance on debit throws a dedicated `InsufficientFundsException`
- Customer registration and email updates enforce uniqueness — duplicate email throws `IllegalArgumentException`
- All account and customer events are logged to the Audit Service

**M3 additions**:
- OAuth2 Resource Server (JWT) — `test_read` for GETs, `test_write` for mutations and admin endpoints
- Liquibase schema + 6 customers / 10 accounts seeded with realistic Czech/Slovak data
- Domain Prometheus metrics (`account_customers_*`, `account_accounts_*`, `account_credit_operations`, `account_debit_operations`, `account_operation_failures`, gauges for live row counts)
- Runtime admin endpoints `POST /admin/seed`, `DELETE /admin/data` for showcase resets
- 114 tests (95 unit + 19 integration), including a 401/403/200 OAuth2 scope matrix and a full REST → JPA end-to-end flow against H2

See [`account-service/README.md`](account-service/README.md) for full details.

### Transaction Service

Handles all financial operations — deposits, withdrawals, and transfers between accounts. Manages scheduled (recurring) payments. Calls the Account Service to verify account status and update balances, and the Currency Service to obtain exchange rates for cross-currency transfers.

**Entities**: `Transaction`, `ScheduledPayment`

**Functionality**:
- For cross-currency transfers, fetches the current exchange rate from the Currency Service, computes the converted amount, records both original and converted amounts in the transaction, and updates both account balances via the Account Service
- A `@Scheduled` background job (configurable cron) scans for due payments, executes them as transfers, tracks failure count with a retry limit before marking the payment as FAILED, and computes the next execution date based on the recurrence rule (DAILY, WEEKLY, MONTHLY)
- Payments linked to frozen accounts are automatically skipped during execution
- All transaction and scheduled payment events are logged to the Audit Service

**M3 additions**:
- OAuth2 Resource Server (JWT) — `test_read` for GETs, `test_write` for mutations and admin endpoints
- Liquibase schema + 8 transactions / 4 scheduled payments seeded with realistic data, account ids aligned to the account-service seed (1..10)
- Domain Prometheus metrics (`transaction_deposits`, `transaction_withdrawals`, `transaction_transfers`, `transaction_failures`, `transaction_scheduled_payments_*`, gauges for live row counts)
- Runtime admin endpoints `POST /admin/seed`, `DELETE /admin/data` for showcase resets
- 56 tests (48 unit + 8 integration), including a 401/403/200 OAuth2 scope matrix and a full REST → JPA flow against H2

See [`transaction-service/README.md`](transaction-service/README.md) for full details.

### Currency Service

Maintains supported currencies and their exchange rates. Provides conversion calculations used by the Transaction Service for cross-currency transfers.

**Entities**: `Currency`, `ExchangeRate`

**Functionality**:
- `convert` endpoint computes the converted amount using `BigDecimal` arithmetic with `HALF_UP` rounding to 2 decimal places; same-currency conversions (case-insensitive) short-circuit without hitting the repository
- Currency creation enforces ISO code uniqueness — duplicate code throws `IllegalArgumentException`
- Exchange rate saves auto-stamp `fetchedAt` with the current timestamp
- Supported currencies and exchange rates are persisted in H2 via Spring Data JPA, with repository and integration test coverage for the REST-to-database flow

### Audit Service

Records all significant actions across the system for compliance and monitoring. Other services call this service to log events (account creation, transactions, status changes). Detects irregular activity patterns and produces statistical reports on transaction volumes and customer activity.

**Entities**: `AuditLog`, `Alert`

**Functionality**:
- Evaluates each incoming log entry against two detection rules: high-velocity activity (3 or more actions from the same account within 60 seconds → HIGH severity alert) and night-time activity (any transaction between 00:00 and 05:00 → LOW severity alert)
- Alerts can be listed by status and resolved by employees via a dedicated endpoint
- Activity reports aggregate log data by action type, account, and hour — producing total counts, transaction volumes by currency, peak usage hours, and most active accounts over a configurable time window

**M3 additions**:
- OAuth2 Resource Server (JWT) - `test_read` for GETs, `test_write` for mutations and admin endpoints
- Liquibase schema + realistic audit logs and alerts seeded with transaction details for report aggregation
- Domain Prometheus metrics (`audit_logs_created_total`, `audit_messages_processed_total`, `audit_messages_failed_total`, `audit_alerts_created_total`, gauges for live audit log and alert counts)
- Runtime admin endpoints `POST /admin/seed`, `DELETE /admin/data` for showcase resets
- Paginated `GET /audit-logs` with default page size 50 and max page size 200 for stable load-test behaviour
- 94 tests (85 unit + 9 integration), including a 401/403/200 OAuth2 scope matrix and REST -> JPA flow against H2

See [`audit-service/README.md`](audit-service/README.md) for full details.

## Inter-Service Communication

| From | To | Method | Purpose |
|------|----|--------|---------|
| Transaction Service | Account Service | **JMS (Artemis)** | Request-reply for account lookups, credit, and debit operations |
| Transaction Service | Currency Service | **JMS (Artemis)** | Request-reply for exchange rates on cross-currency transfers |
| Transaction Service | Audit Service | **JMS (Artemis)** | Asynchronous audit log delivery from transaction events |
| Account Service | Audit Service | **JMS (Artemis)** | Log account and customer events asynchronously |

All inter-service communication uses JMS via Apache ActiveMQ Artemis:
- The account-service exposes a JMS request-reply listener on `account.operations.queue` supporting `GET_ACCOUNT`, `CREDIT`, and `DEBIT` operations, used by the transaction-service.
- The currency-service exposes a JMS request-reply listener on `currency.operations.queue` supporting `GET_EXCHANGE_RATE` and `CONVERT_AMOUNT` operations, used by the transaction-service.
- The transaction-service and account-service produce JSON audit messages to `audit.logs.queue` after successful local processing; the audit-service consumes them with a `@JmsListener` and persists to the database.

Both sides implement local transactions to preserve data consistency.

### JMS Configuration Notes (`transaction-service`)

- `spring.artemis.*` values are environment-overridable (compose sets broker host to `artemis`).
- Queue names are configurable via `ACCOUNT_QUEUE_NAME`, `CURRENCY_QUEUE_OPERATIONS`, and `AUDIT_QUEUE_NAME`.
- Producer/request-reply behavior is configurable via:
  - `APP_JMS_REQUEST_TIMEOUT_MS`
  - `APP_JMS_DELIVERY_PERSISTENT`

## Running the full stack (M3)

```bash
# Build everything
mvn clean install -DskipTests

# Start services + Prometheus + Grafana
docker compose up --build
```

| URL | What |
|-----|------|
| `http://localhost:8081/api/v1`   | account-service REST + Swagger UI |
| `http://localhost:8082/api/v1`   | transaction-service |
| `http://localhost:8083/api/v1`   | currency-service |
| `http://localhost:8084/api/v1`   | audit-service |
| `http://localhost:9090/targets`  | Prometheus - scrape targets (account-service, transaction-service, and audit-service UP) |
| `http://localhost:3000/d/banking-overview` | Grafana — preloaded "Banking — Overview" dashboard (anonymous viewer enabled) |

> **Current state of the team's M3 work:** account-service,
> transaction-service, and audit-service have the full M3 stack - OAuth2,
> Liquibase, Actuator/Prometheus, and custom domain metrics. currency-service
> may still appear **DOWN** on the Prometheus targets page until its M3 PR
> lands. The cross-cutting infra (`docker-compose.yml`, `monitoring/`,
> `showcase/`, `.gitlab-ci.yml`) is in place for every service to plug into.

account-service and transaction-service endpoints are protected by OAuth2
Resource Server (JWT) against the MUNI identity provider at
`https://id.muni.cz/oidc/`. Two scopes: `test_read` for GETs, `test_write`
for state-changing operations and admin endpoints. The custom `JwtDecoder`
in each service's `SecurityConfig` accepts RFC 9068 `at+jwt` tokens (the
type MUNI's IdP issues).

**Obtain a token** via the seminar OAuth2 client
(`gitlab.fi.muni.cz/pa165/seminar-security`, the `confidential-client`
module on port 8080):

1. Run the seminar `confidential-client` and open
   <http://localhost:8080/> in a private/incognito browser window.
2. Click **Login MUNI**, log in with your UČO + secondary password.
3. On the consent screen, make sure both `test_read` and `test_write`
   scopes are checked, click **Yes, continue**.
4. Click **Go to My Calendar user interface** (or open
   <http://localhost:8080/mycalendar>).
5. In the seminar `confidential-client` terminal log, find the line
   `MainController : access token value: eyJ…` and copy the JWT.
6. Pass it as `Authorization: Bearer <token>` on requests to any
   account-service, transaction-service, or audit-service endpoint. The token is valid for
   ~1 hour.

See [`account-service/README.md`](account-service/README.md),
[`transaction-service/README.md`](transaction-service/README.md), and
[`audit-service/README.md`](audit-service/README.md) for each service's full
scope matrix and `curl` examples.

## Showcase scenario

A Locust load scenario at `showcase/locustfile.py` exercises the system as
four user populations (`Onboarder`, `DailyUser`, `Trader`, `Auditor`). It
produces live traffic that is visible on the Grafana dashboard. See
[`showcase/README.md`](showcase/README.md) for prerequisites and run
instructions; expected outcome is hundreds of new customers/accounts,
deposits/withdrawals/transfers landing on transaction-service, and a
steady climb in audit log count over a 2-minute run with `-u 30` users.

## Use Case Diagram

![Use Case Diagram](diagrams/use_case_diagram.png)


## Class Diagram — DTOs

![Class Diagram - DTO](diagrams/class_diagram.png)

## GenAI Usage Disclosure

Generative AI tools (e.g., ChatGPT) were used as assistance during the development process.
They were mainly used for general consultation, support during work, and occasionally for tasks such as drafting unit tests or checking code against common best practices.

All generated content was reviewed and adjusted by the authors, and all final decisions and implementations were carried out by the authors.
