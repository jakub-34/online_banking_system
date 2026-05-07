# Account Service

Customer and bank account management microservice for the Online Banking System.

## Responsibility

This service handles:
- Customer registration, profile management, and deletion
- Bank account creation, status management, and querying
- Customer onboarding with automatic default account creation
- JMS request-reply operations for the transaction-service (account lookup, credit, debit)
- Account state transitions (freeze, unfreeze, close) with validation

## Build & Run

```bash
# From the project root
mvn clean install

# Run the service
cd account-service
mvn spring-boot:run
```

The service starts at `http://localhost:8081/api/v1`.

### Docker

```bash
# From the project root
mvn clean package -DskipTests
docker-compose up --build
```

This starts the account-service together with an Apache ActiveMQ Artemis broker. The Artemis web console is available at `http://localhost:8161` (credentials: `artemis`/`artemis`).

#### Verifying async messaging

1. Start the services: `docker-compose up --build`
2. Make some requests (e.g., create a customer, credit an account)
3. Open the Artemis console at `http://localhost:8161` → login with `artemis`/`artemis`
4. Navigate to **Queues** → `audit.logs.queue`
5. You will see the audit log messages produced by account-service queued up, confirming the JMS producer works correctly

## M3 — Security, Observability, Persistence

### OAuth2 Resource Server (JWT)

The service is protected by Spring Security OAuth2 Resource Server in JWT mode,
following the `seminar-security` pattern. All endpoints require a Bearer token
from the MUNI identity provider; scopes are mapped per HTTP method:

| Endpoint | Method | Required scope |
|----------|--------|----------------|
| `/customers/**`, `/accounts/**` | GET | `test_read` |
| `/customers/**`, `/accounts/**` | POST, PUT, DELETE | `test_write` |
| `/admin/seed`, `/admin/data` | POST, DELETE | `test_write` |
| `/actuator/health`, `/actuator/prometheus`, `/swagger-ui/**` | GET | public |

Configuration (overridable via env vars):

| Property | Default |
|----------|---------|
| `OAUTH2_ISSUER_URI` | `https://id.muni.cz/oidc/` |
| `OAUTH2_AUDIENCE`   | `7e02a0a9-446a-412d-ad2b-90add47b0fdd` (seminar OIDC client_id, matches the `aud` claim in tokens issued via the seminar `confidential-client`) |

The MUNI IdP issues access tokens with `"typ": "at+jwt"` (RFC 9068). Spring
Boot's default JWT validator only accepts `"typ": "JWT"`, so `SecurityConfig`
declares a custom `JwtDecoder` bean built with
`JwtValidators.createAtJwtValidator()` — same pattern as the seminar's
`MyResourceServer`. The bean is `@Profile("!test")`; `TestSecurityConfig`
provides a stub decoder for the integration test suite.

**Obtain a token** via the seminar OAuth2 client
(`gitlab.fi.muni.cz/pa165/seminar-security`, the `confidential-client`
module on port 8080):

1. Run the seminar `confidential-client` and open
   <http://localhost:8080/> in a private/incognito browser window.
2. Click **Login MUNI**, log in with your UČO + secondary password.
3. On the consent screen, ensure both `test_read` and `test_write` are
   checked, click **Yes, continue**.
4. Click **Go to My Calendar user interface** (or open
   <http://localhost:8080/mycalendar>).
5. In the seminar `confidential-client` terminal log, find the line
   `MainController : access token value: eyJ…` and copy the JWT.

```bash
export TOKEN='eyJ…'
curl -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/v1/customers
```

The token is valid for ~1 hour. To refresh, log out in the seminar app
and repeat the steps.

### Observability — Actuator + Prometheus

Exposed actuator endpoints: `/actuator/health`, `/actuator/info`,
`/actuator/metrics`, `/actuator/prometheus`. Health and Prometheus are public
(scraped by the docker-compose Prometheus instance); the rest require
authentication.

Domain metrics published by `AccountMetricsService`:

| Metric | Type | Description |
|--------|------|-------------|
| `account_customers_created` | counter | New customers persisted |
| `account_customers_deleted` | counter | Customers deleted |
| `account_accounts_opened`   | counter | New bank accounts |
| `account_accounts_frozen`   | counter | Accounts moved to FROZEN |
| `account_accounts_closed`   | counter | Accounts moved to CLOSED |
| `account_credit_operations` | counter | Successful credits |
| `account_debit_operations`  | counter | Successful debits |
| `account_operation_failures`| counter | Operations rejected by business rules |
| `account_customers_current` | gauge   | Live `customer` row count |
| `account_accounts_current`  | gauge   | Live `bank_account` row count |

Visualised in the preloaded Grafana dashboard `Banking — Overview` at
`http://localhost:3000/d/banking-overview`.

### Persistence — Liquibase + H2

Schema and seed data are managed by Liquibase changesets at
`src/main/resources/db/changelog/`:

- `db.changelog-master.yaml` — master include file (Spring Boot default location).
- `changesets/001_schema.xml` — `customer` and `bank_account` tables.
- `changesets/002_seed_data.xml` — six realistic Czech/Slovak customers and ten accounts
  (mix of `ACTIVE`, `FROZEN`, `CLOSED`).

Hibernate runs in `validate` mode; Liquibase is the only source of truth for
schema. The Liquibase context defaults to `seed` (controlled by
`LIQUIBASE_CONTEXTS`) — set to e.g. `schema` to skip seed inserts.

Seed inserts deliberately **do not** specify explicit `id` values — IDENTITY
assigns them, so the auto-increment counter advances naturally and the next
runtime `INSERT … id=DEFAULT` cannot collide with a seeded row. Bank-account
inserts resolve the FK via the `customers.email` natural key
(`SELECT id FROM customers WHERE email = '…'`), keeping the seed file
decoupled from id assignment order.

#### Admin endpoints (test_write scope)

```bash
# Reset DB to a small deterministic baseline (3 customers, 3 accounts)
curl -X POST   -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/v1/admin/seed

# Truncate everything
curl -X DELETE -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/v1/admin/data
```

## Architecture

The service follows an N-tier layered architecture:

```
REST Controller  -->  Facade  -->  Service  -->  Repository
```

| Layer | Package | Responsibility |
|-------|---------|---------------|
| REST | `rest/` | HTTP endpoints, request/response handling, input validation |
| Exception Handling | `rest/exceptionhandling/` | Global error responses (`@RestControllerAdvice`) |
| Facade | `facade/` | Orchestrates services, maps entities to DTOs |
| Service | `service/` | Business logic, state validation |
| Repository | `data/repository/` | Spring Data JPA repositories backed by H2; seeded by Liquibase (M3) |
| Model | `data/model/` | JPA entities (`Customer`, `BankAccount`) |
| DTOs | `api/` | Data transfer objects for REST layer |
| Mappers | `mappers/` | MapStruct interfaces for entity-DTO conversion |
| Integration | `integration/` | JMS producer for audit logging, JMS request-reply listener for account operations |
| Security | `config/SecurityConfig` | OAuth2 Resource Server (JWT), scope-per-endpoint (M3) |
| Metrics | `metrics/` | `AccountMetricsService` — domain counters & gauges for Prometheus (M3) |
| Admin | `admin/` | Runtime seed/clear endpoints for the showcase scenario (M3) |

## Package Structure

```
cz.muni.fi.pa165.banking.account
├── App.java                          -- Spring Boot entry point
├── api/                              -- DTOs
│   ├── CustomerCreateDto             -- input: registration
│   ├── CustomerBasicViewDto          -- output: list view
│   ├── CustomerDetailedViewDto       -- output: detail view (includes accounts)
│   ├── BankAccountCreateDto          -- input: account creation
│   ├── BankAccountBasicViewDto       -- output: list/nested view
│   ├── BankAccountDetailedViewDto    -- output: detail view
│   └── BalanceUpdateDto              -- input: credit/debit operations
├── admin/
│   ├── AdminDataController           -- POST /admin/seed, DELETE /admin/data (M3)
│   └── AdminDataService              -- runtime reset/reseed for showcase scenario (M3)
├── config/
│   └── SecurityConfig                -- OAuth2 Resource Server (JWT, seminar-aligned) (M3)
├── data/
│   ├── enums/
│   │   └── AccountStatus             -- ACTIVE, FROZEN, CLOSED
│   ├── model/
│   │   ├── Customer                  -- JPA entity (@OneToMany → BankAccount)
│   │   └── BankAccount               -- JPA entity (@ManyToOne → Customer)
│   └── repository/
│       ├── CustomerRepository        -- Spring Data JPA (findByEmail, findByLastName, findByPreferredCurrency)
│       └── BankAccountRepository     -- Spring Data JPA (findByCustomerId, findByStatus, findByAccountNumber)
├── exceptions/
│   ├── ResourceNotFoundException
│   └── InsufficientFundsException
├── facade/
│   ├── CustomerFacade                -- onboarding logic, entity-DTO mapping, audit logging
│   └── BankAccountFacade             -- account lifecycle operations, audit logging
├── integration/
│   ├── AuditClient                   -- JMS producer for async audit logging via Artemis
│   ├── AccountOperationsListener     -- JMS request-reply listener for account operations
│   └── dto/
│       ├── AccountOperationType      -- enum: GET_ACCOUNT, CREDIT, DEBIT
│       ├── AccountOperationRequest   -- inbound message DTO
│       └── AccountOperationResponse  -- outbound message DTO
├── metrics/
│   └── AccountMetricsService         -- Micrometer counters + gauges (Prometheus) (M3)
├── mappers/
│   ├── CustomerMapper                -- MapStruct, componentModel = "spring"
│   └── BankAccountMapper
├── rest/
│   ├── CustomerRestController        -- /customers endpoints
│   ├── BankAccountRestController     -- /accounts endpoints
│   └── exceptionhandling/
│       ├── ApiError                   -- error response DTO
│       └── CustomRestGlobalExceptionHandling
└── service/
    ├── CustomerService               -- email uniqueness validation
    └── BankAccountService            -- freeze/unfreeze/close state transitions, credit/debit
```

## REST API

### Customers

| Method | Endpoint | Description | Response |
|--------|----------|-------------|----------|
| `GET` | `/customers` | List all customers | `200` — `List<CustomerBasicViewDto>` |
| `GET` | `/customers/{id}` | Get customer detail with accounts | `200` — `CustomerDetailedViewDto` |
| `POST` | `/customers` | Register customer (creates default account) | `201` — `CustomerDetailedViewDto` |
| `PUT` | `/customers/{id}` | Update customer profile | `200` — `CustomerDetailedViewDto` |
| `DELETE` | `/customers/{id}` | Delete customer | `204` |

### Bank Accounts

| Method | Endpoint | Description | Response |
|--------|----------|-------------|----------|
| `GET` | `/accounts/{id}` | Get account detail | `200` — `BankAccountDetailedViewDto` |
| `GET` | `/accounts?customerId={id}` | List accounts for customer | `200` — `List<BankAccountBasicViewDto>` |
| `POST` | `/accounts` | Create a new account | `201` — `BankAccountDetailedViewDto` |
| `PUT` | `/accounts/{id}/freeze` | Freeze an active account | `200` — `BankAccountDetailedViewDto` |
| `PUT` | `/accounts/{id}/unfreeze` | Unfreeze a frozen account | `200` — `BankAccountDetailedViewDto` |
| `PUT` | `/accounts/{id}/close` | Close account (balance must be zero) | `200` — `BankAccountDetailedViewDto` |
| `PUT` | `/accounts/{id}/credit` | Credit amount to account (must be ACTIVE) | `200` — `BankAccountDetailedViewDto` |
| `PUT` | `/accounts/{id}/debit` | Debit amount from account (must be ACTIVE, sufficient funds) | `200` — `BankAccountDetailedViewDto` |

### Error Responses

All errors return an `ApiError` body:

```json
{
  "timestamp": "2026-03-15T10:16:35",
  "status": "NOT_FOUND",
  "message": "Customer not found with id: 99",
  "path": "/customers/99"
}
```

| HTTP Status | Trigger |
|-------------|---------|
| `400` | Validation errors, illegal state transitions, duplicate email, insufficient funds |
| `404` | Entity not found |
| `500` | Unexpected server error |

## JMS Account Operations

The service exposes a JMS request-reply listener on `account.operations.queue` for the transaction-service. The `AccountOperationsListener` receives JSON requests, delegates to `BankAccountService`, and returns JSON responses. Business errors (not found, insufficient funds, invalid status) are returned as error responses — they do not trigger message redelivery.

**Supported operations:**

| Operation | Description | Required Fields |
|-----------|-------------|-----------------|
| `GET_ACCOUNT` | Return account details | `account_id` |
| `CREDIT` | Credit amount to account | `account_id`, `amount` |
| `DEBIT` | Debit amount from account (validates funds and status) | `account_id`, `amount` |

**Request format:**
```json
{"operation": "DEBIT", "account_id": 1, "amount": 100.00}
```

**Success response:**
```json
{"success": true, "account_id": 1, "status": "ACTIVE", "currency_code": "CZK", "balance": 900.00, "error_message": null}
```

**Error response:**
```json
{"success": false, "account_id": null, "status": null, "currency_code": null, "balance": null, "error_message": "Insufficient funds. Available: 50, requested: 100"}
```

## Audit Logging

All significant operations are logged asynchronously to the **audit-service** via JMS (Apache ActiveMQ Artemis). The `AuditClient` produces JSON messages to the `audit.logs.queue` queue, which the audit-service consumes and persists. Audit failures are logged with `log.warn()` and never break account operations. Both producer and consumer sides implement local transactions (`@Transactional`) to preserve data consistency.

| Operation | Action Logged | Details |
|-----------|--------------|---------|
| Create customer | `CUSTOMER_CREATED` | customerId |
| Update customer | `CUSTOMER_UPDATED` | customerId |
| Delete customer | `CUSTOMER_DELETED` | customerId |
| Create account | `ACCOUNT_CREATED` | — |
| Freeze account | `ACCOUNT_FROZEN` | — |
| Unfreeze account | `ACCOUNT_UNFROZEN` | — |
| Close account | `ACCOUNT_CLOSED` | — |
| Credit account | `ACCOUNT_CREDITED` | amount |
| Debit account | `ACCOUNT_DEBITED` | amount |

All logs use `entityType: ACCOUNT` and `performedBy: account-service`.

## Non-Trivial Business Logic

### 1. Customer Onboarding (`CustomerFacade.createCustomer`)

When a new customer is registered:
1. Email uniqueness is validated — duplicate emails are rejected with `400`
2. The customer entity is created and persisted
3. A default `BankAccount` is automatically created in the customer's preferred currency (defaults to `CZK` if not specified)
4. The full customer detail with the new account is returned

### 2. Account State Transitions (`BankAccountService`)

Account status changes follow strict validation rules:

```
         freeze              unfreeze
ACTIVE ---------> FROZEN ------------> ACTIVE
  |                 |
  |     close       |      close
  +---------------> CLOSED <----------+
       (balance=0)        (balance=0)
```

- **Freeze**: Only `ACTIVE` accounts can be frozen
- **Unfreeze**: Only `FROZEN` accounts can be unfrozen
- **Close**: Account must not already be `CLOSED` and balance must be exactly zero
- Invalid transitions throw `IllegalArgumentException` (returned as `400`)

## Tests

Tests across all layers, covering both M2 (persistence + JMS) and M3 (security, metrics, admin, end-to-end) deliverables.

| Layer | Test Class | Tests | Approach |
|-------|-----------|-------|----------|
| Repository | `CustomerRepositoryTest` | 11 | `@DataJpaTest`, embedded H2 |
| Repository | `BankAccountRepositoryTest` | 10 | `@DataJpaTest`, embedded H2 |
| Service | `CustomerServiceTest` | 11 | `@ExtendWith(MockitoExtension)`, mocked repository + metrics |
| Service | `BankAccountServiceTest` | 18 | `@ExtendWith(MockitoExtension)`, mocked repository + metrics |
| Facade | `CustomerFacadeTest` | 5 | `@ExtendWith(MockitoExtension)`, mocked service + mapper |
| Facade | `BankAccountFacadeTest` | 8 | `@ExtendWith(MockitoExtension)`, mocked service + mapper |
| Controller | `CustomerRestControllerTest` | 5 | `@ExtendWith(MockitoExtension)`, mocked facade |
| Controller | `BankAccountRestControllerTest` | 8 | `@ExtendWith(MockitoExtension)`, mocked facade |
| Controller | `CustomerRestControllerWebMvcTest` | 5 | `@WebMvcTest` + `MockMvc`, security filter disabled |
| Integration (JMS) | `AccountOperationsListenerTest` | 9 | `@ExtendWith(MockitoExtension)`, real ObjectMapper + mocked service |
| Integration | `CustomerIntegrationIT` | 4 | `@SpringBootTest` + `MockMvc`, full end-to-end |
| Integration | `BankAccountIntegrationIT` | 5 | `@SpringBootTest` + `MockMvc`, full end-to-end |
| Metrics (M3) | `AccountMetricsServiceTest` | 3 | `SimpleMeterRegistry`, asserts counter/gauge wiring |
| Admin (M3) | `AdminDataServiceTest` | 2 | `@SpringBootTest`, JPA + Liquibase against H2 |
| Integration (M3) | `SecurityIntegrationIT` | 7 | `@SpringBootTest` + `MockMvc`, validates 401/403/200 scope matrix |
| Integration (M3) | `AccountServiceIntegrationIT` | 3 | End-to-end: REST → facade → service → JPA → H2, with seeded data |

Test naming convention: `methodName_stateUnderTest_expectedBehavior`

Run unit tests:
```bash
# Unit tests only
mvn test -pl account-service

# Unit + integration tests
mvn verify -pl account-service
```

Run unit + integration tests:
```bash
mvn verify -pl account-service
```

## Persistence

The service uses **Spring Data JPA** with an **H2 in-memory database**. JPA entities use a bidirectional `@ManyToOne`/`@OneToMany` relationship between `BankAccount` and `Customer`.

Custom repository methods:
- `CustomerRepository`: `findByEmail`, `findByLastName`, `findByPreferredCurrency`
- `BankAccountRepository`: `findByCustomerId`, `findByStatus`, `findByAccountNumber`

## Configuration

`application.yml` — selected properties (all overridable via env vars):

| Property | Default | Purpose |
|----------|---------|---------|
| `server.port` | `8081` | HTTP port |
| `server.servlet.context-path` | `/api/v1` | API base path |
| `spring.jackson.property-naming-strategy` | `SNAKE_CASE` | JSON field naming |
| `spring.datasource.url` | `jdbc:h2:mem:accountdb;DB_CLOSE_DELAY=-1` | In-memory H2 |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Hibernate validates only; Liquibase owns the schema (M3) |
| `spring.liquibase.change-log` | `classpath:db/changelog/db.changelog-master.yaml` (Spring Boot default) | Migration entry point (M3) |
| `spring.liquibase.contexts` | `seed` (`LIQUIBASE_CONTEXTS`) | Set to `schema` to skip seed inserts (M3) |
| `spring.security.oauth2.resourceserver.jwt.issuer-uri` | `https://id.muni.cz/oidc/` (`OAUTH2_ISSUER_URI`) | JWT issuer (M3) |
| `oauth2.audience` | seminar client_id (`OAUTH2_AUDIENCE`) | Expected `aud` claim (M3) |
| `spring.artemis.broker-url` | `tcp://localhost:61616` (`SPRING_ARTEMIS_BROKER_URL`) | ActiveMQ Artemis broker |
| `audit.queue.name` | `audit.logs.queue` | JMS queue for audit messages |
| `account.operations.queue.name` | `account.operations.queue` | JMS queue for account operations (request-reply) |
| `management.endpoints.web.exposure.include` | `health,info,metrics,prometheus` | Actuator endpoints (M3) |
