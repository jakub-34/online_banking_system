# Currency Service

Currency and exchange-rate management microservice for the Online Banking System.

## Responsibility

This service handles:
- Supported currency management
- Exchange rate storage and lookup
- Currency amount conversion
- Asynchronous audit logging via JMS
- JMS request-reply operations for the transaction-service (exchange rate lookup, amount conversion)

## Build & Run

```bash
# From the project root
mvn clean install

# Run the service
cd currency-service
mvn spring-boot:run
```

The service starts at `http://localhost:8083/api/v1`.

### Docker

```bash
# From the project root
mvn clean package -DskipTests
docker-compose up --build
```

This starts the `currency-service` together with an Apache ActiveMQ Artemis broker. The Artemis web console is available at `http://localhost:8161` (credentials: `artemis`/`artemis`).

#### Verifying async messaging

1. Start the services: `docker-compose up --build`
2. Make some requests such as creating a currency or an exchange rate
3. Open the Artemis console at `http://localhost:8161` and log in with `artemis` / `artemis`
4. Navigate to **Queues** → `audit.logs.queue`
5. You will see the audit log messages produced by `currency-service` queued up, confirming the JMS producer works correctly

## M3 — Security, Observability, Persistence

### OAuth2 Resource Server (JWT)

The service is protected by Spring Security OAuth2 Resource Server in JWT mode,
following the `seminar-security` pattern. All endpoints require a Bearer token
from the MUNI identity provider; scopes are mapped per HTTP method:

| Endpoint | Method | Required scope |
|----------|--------|----------------|
| `/currencies/**`, `/exchange-rates/**` | GET | `test_read` |
| `/currencies/**`, `/exchange-rates/**` | POST, DELETE | `test_write` |
| `/actuator/health`, `/actuator/prometheus`, `/swagger-ui/**` | any | public |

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
4. In the seminar `confidential-client` terminal log, find the line
   `access token value: eyJ…` and copy the JWT.

```bash
export TOKEN='eyJ…'
curl -H "Authorization: Bearer $TOKEN" http://localhost:8083/api/v1/currencies
```

The token is valid for ~1 hour. To refresh, log out in the seminar app and repeat the steps.

### Observability — Actuator + Prometheus

Exposed actuator endpoints: `/actuator/health`, `/actuator/info`,
`/actuator/metrics`, `/actuator/prometheus`. Health and Prometheus are public
(scraped by the docker-compose Prometheus instance); the rest require
authentication.

Domain metrics published by `CurrencyMetricsService`:

| Metric | Type | Description |
|--------|------|-------------|
| `currency_currencies_created`  | counter | New currencies persisted |
| `currency_currencies_deleted`  | counter | Currencies deleted |
| `currency_rates_created`       | counter | New exchange rates persisted |
| `currency_rates_deleted`       | counter | Exchange rates deleted |
| `currency_conversions_performed` | counter | Successful cross-currency conversions |
| `currency_currencies_current`  | gauge   | Live `currencies` row count |
| `currency_rates_current`       | gauge   | Live `exchange_rates` row count |

Visualised in the preloaded Grafana dashboard `Banking — Overview` at
`http://localhost:3000/d/banking-overview`.

### Persistence — Liquibase + H2

Schema and seed data are managed by Liquibase changesets at
`src/main/resources/db/changelog/`:

- `db.changelog-master.yaml` — master include file (Spring Boot default location).
- `changesets/001_schema.xml` — `currencies` and `exchange_rates` tables.
- `changesets/002_seed_data.xml` — 8 realistic world currencies (EUR, USD, CZK, GBP, CHF, JPY, PLN, HUF) and 12 exchange rates with 2024-era values between common pairs.

Hibernate runs in `validate` mode; Liquibase is the only source of truth for
the schema. The Liquibase context defaults to `seed` (controlled by
`LIQUIBASE_CONTEXTS`) — set to e.g. `schema` to skip seed inserts.

## Architecture

The service follows an N-tier layered architecture:

```
REST Controller  -->  Facade  -->  Service  -->  Repository
```

| Layer | Package | Responsibility |
|-------|---------|----------------|
| REST | `rest/` | HTTP endpoints, request/response handling, input validation |
| Exception Handling | `rest/exceptionhandling/` | Global error responses (`@RestControllerAdvice`) |
| Facade | `facade/` | Orchestrates services, maps entities to DTOs, triggers audit logging |
| Service | `service/` | Business logic, normalization, validation, conversion rules |
| Repository | `data/repository/` | Data access via Spring Data JPA; seeded by Liquibase (M3) |
| Model | `data/model/` | JPA entities (`Currency`, `ExchangeRate`) |
| DTOs | `api/` | Data transfer objects for REST layer |
| Mappers | `mappers/` | MapStruct interfaces for entity-DTO conversion |
| Integration | `integration/` | JMS producer for audit logging, request/reply DTOs |
| Listener | `listeners/` | JMS request-reply listener for currency operations |
| Security | `config/SecurityConfig` | OAuth2 Resource Server (JWT), scope-per-endpoint (M3) |
| Metrics | `metrics/` | `CurrencyMetricsService` — domain counters & gauges for Prometheus (M3) |

## Package Structure

```
cz.muni.fi.pa165.banking.currency
├── App.java                                 -- Spring Boot entry point
├── api/                                     -- DTOs
│   ├── CurrencyCreateDto                    -- input: currency creation
│   ├── CurrencyDto                          -- output: currency view
│   ├── ExchangeRateCreateDto                -- input: exchange rate creation
│   ├── ExchangeRateDto                      -- output: exchange rate view
│   └── ConvertRequestDto                    -- input: conversion request
├── config/
│   └── SecurityConfig                       -- OAuth2 Resource Server (JWT, seminar-aligned) (M3)
├── data/
│   ├── model/
│   │   ├── Currency                         -- JPA entity with unique currency code
│   │   └── ExchangeRate                     -- JPA entity; fromCurrency/toCurrency are @ManyToOne FK refs to Currency
│   └── repository/
│       ├── CurrencyRepository               -- Spring Data JPA (findByCodeIgnoreCase, findByNameContainingIgnoreCase)
│       └── ExchangeRateRepository           -- Spring Data JPA (findTopBy...OrderByFetchedAtDesc for most-recent pair lookup)
├── exceptions/
│   └── ResourceNotFoundException
├── facade/
│   ├── CurrencyFacade                       -- currency CRUD orchestration, audit logging
│   └── ExchangeRateFacade                   -- rate CRUD + conversion orchestration, audit logging
├── integration/
│   ├── AuditClient                          -- JMS producer; serializes AuditLogMessage DTO to JSON
│   └── dto/
│       ├── AuditLogMessage                  -- audit event payload (entityType, entityId, action, performedBy, details)
│       ├── CurrencyOperationRequest         -- inbound JMS request payload
│       └── CurrencyOperationResponse        -- outbound JMS response payload (success + errorMessage fields)
├── listeners/
│   └── CurrencyOperationMessageListener     -- JMS request-reply listener for GET_EXCHANGE_RATE and CONVERT_AMOUNT
├── mappers/
│   ├── CurrencyMapper                       -- MapStruct, componentModel = "spring"
│   └── ExchangeRateMapper
├── metrics/
│   └── CurrencyMetricsService               -- Micrometer counters + gauges (Prometheus) (M3)
├── rest/
│   ├── CurrencyRestController               -- /currencies endpoints
│   ├── ExchangeRateRestController           -- /exchange-rates endpoints
│   └── exceptionhandling/
│       ├── ApiError                         -- error response DTO
│       └── CustomRestGlobalExceptionHandling
└── service/
    ├── CurrencyService                      -- code normalization, uniqueness validation
    └── ExchangeRateService                  -- currency existence validation, conversion, timestamping
```

## REST API

### Currencies

| Method | Endpoint | Description | Response |
|--------|----------|-------------|----------|
| `GET` | `/currencies` | List all currencies | `200` — `List<CurrencyDto>` |
| `GET` | `/currencies/{id}` | Get currency by id | `200` — `CurrencyDto` |
| `GET` | `/currencies/code/{code}` | Get currency by ISO code | `200` — `CurrencyDto` |
| `POST` | `/currencies` | Create a new currency | `201` — `CurrencyDto` |
| `DELETE` | `/currencies/{id}` | Delete a currency | `204` |

### Exchange Rates

| Method | Endpoint | Description | Response |
|--------|----------|-------------|----------|
| `GET` | `/exchange-rates/{id}` | Get exchange rate by id | `200` — `ExchangeRateDto` |
| `GET` | `/exchange-rates` | List all exchange rates | `200` — `List<ExchangeRateDto>` |
| `GET` | `/exchange-rates?from={code}&to={code}` | Get most recent exchange rate for a currency pair | `200` — `ExchangeRateDto` |
| `POST` | `/exchange-rates` | Create an exchange rate | `201` — `ExchangeRateDto` |
| `POST` | `/exchange-rates/convert` | Convert an amount between currencies | `200` — `BigDecimal` |
| `DELETE` | `/exchange-rates/{id}` | Delete an exchange rate | `204` |

### Error Responses

All errors return an `ApiError` body:

```json
{
  "timestamp": "2026-03-15T10:16:35",
  "status": "NOT_FOUND",
  "message": "Currency not found with code: EUR",
  "path": "/currencies/code/EUR"
}
```

| HTTP Status | Trigger |
|-------------|---------|
| `400` | Validation errors, duplicate currency code, missing referenced currency, invalid request body |
| `404` | Currency or exchange rate not found |
| `500` | Unexpected server error |

## JMS Currency Operations

The service exposes a JMS request-reply listener on `currency.operations.queue` for the transaction-service. The `CurrencyOperationMessageListener` receives JSON requests, delegates to `ExchangeRateService`, and returns JSON responses. Spring automatically routes the response back to the caller via `JMSReplyTo`/`JMSCorrelationID` — no static reply queue is needed. Business errors (`ResourceNotFoundException`, `IllegalArgumentException`) are returned as error responses and do not trigger message redelivery.

**Supported operations:**

| Operation | Description | Required Fields |
|-----------|-------------|-----------------|
| `GET_EXCHANGE_RATE` | Return the exchange rate for a currency pair | `from_currency_code`, `to_currency_code` |
| `CONVERT_AMOUNT` | Convert an amount between currencies | `from_currency_code`, `to_currency_code`, `amount` |

**Request format:**
```json
{"operation": "GET_EXCHANGE_RATE", "from_currency_code": "CZK", "to_currency_code": "EUR"}
```

**Success response:**
```json
{"success": true, "operation": "GET_EXCHANGE_RATE", "from_currency_code": "CZK", "to_currency_code": "EUR", "rate": 0.04, "error_message": null}
```

**Error response:**
```json
{"success": false, "operation": null, "from_currency_code": null, "to_currency_code": null, "rate": null, "error_message": "Exchange rate not found for CZK->USD"}
```

## Audit Logging

All significant write operations are logged asynchronously to the **audit-service** via JMS (Apache ActiveMQ Artemis). The `AuditClient` serializes an `AuditLogMessage` DTO (Jackson SNAKE_CASE) to JSON and produces it to the `audit.logs.queue` queue. Audit failures are logged with `log.warn()` and never break currency operations.

| Operation | Action Logged | Details |
|-----------|--------------|---------|
| Create currency | `CURRENCY_CREATED` | code, name |
| Delete currency | `CURRENCY_DELETED` | code, name |
| Create exchange rate | `EXCHANGE_RATE_CREATED` | pair, rate |
| Delete exchange rate | `EXCHANGE_RATE_DELETED` | pair, rate |

All logs use `entityType: CURRENCY` and `performedBy: currency-service`.

## Non-Trivial Business Logic

### 1. Currency Normalization and Uniqueness (`CurrencyService`)

When a currency is created:
1. The currency code is normalized to uppercase using `Locale.ROOT`
2. Existing currencies are checked case-insensitively
3. Duplicate codes are rejected with `IllegalArgumentException`

This means requests for `eur`, `Eur`, and `EUR` all resolve to the same stored code.

### 2. Exchange Rate Validation and Conversion (`ExchangeRateService`)

When an exchange rate is created:
1. Both source and target currency codes are normalized to uppercase
2. Both currencies must already exist in the `currencies` table (FK enforcement + explicit validation)
3. `fetchedAt` is automatically set to `LocalDateTime.now()`
4. Multiple rates for the same pair are allowed — historical data is preserved

When conversion is requested:
1. Codes are normalized case-insensitively
2. Both currencies are validated to exist even for same-currency conversions
3. Cross-currency conversions use the **most recently fetched** rate for the pair
4. The result is rounded to 2 decimal places with `RoundingMode.HALF_UP`

## Tests

72 tests across all layers, all passing (57 unit + 15 integration).

| Layer | Test Class | Tests | Approach |
|-------|------------|-------|----------|
| Repository | `CurrencyRepositoryTest` | 9 | `@DataJpaTest`, embedded H2 |
| Service | `CurrencyServiceTest` | 6 | `@ExtendWith(MockitoExtension.class)`, mocked repository + metrics |
| Service | `ExchangeRateServiceTest` | 9 | `@ExtendWith(MockitoExtension.class)`, mocked repositories + metrics |
| Facade | `CurrencyFacadeTest` | 6 | `@ExtendWith(MockitoExtension.class)`, mocked service + mapper + audit client |
| Facade | `ExchangeRateFacadeTest` | 7 | `@ExtendWith(MockitoExtension.class)`, mocked service + mapper + audit client |
| Controller | `CurrencyRestControllerTest` | 6 | `@WebMvcTest` + `MockMvc`, `SecurityConfig` imported, jwt() post-processors |
| Controller | `ExchangeRateRestControllerTest` | 6 | `@WebMvcTest` + `MockMvc`, `SecurityConfig` imported, jwt() post-processors |
| Messaging | `AuditClientTest` | 3 | `@ExtendWith(MockitoExtension.class)`, mocked `JmsTemplate` |
| Messaging | `CurrencyOperationMessageListenerTest` | 5 | `@ExtendWith(MockitoExtension.class)`, SNAKE_CASE ObjectMapper + mocked service |
| Integration | `CurrencyIntegrationIT` | 4 | `@SpringBootTest` + `MockMvc`, full REST-to-database flow |
| Integration | `ExchangeRateIntegrationIT` | 5 | `@SpringBootTest` + `MockMvc`, full REST-to-database flow |
| Security (M3) | `SecurityIntegrationIT` | 6 | `@SpringBootTest` + `MockMvc`, validates 401/403/200 scope matrix and public actuator endpoints |

Test naming convention: `methodName_stateUnderTest_expectedBehavior`

Run unit tests:
```bash
mvn test -pl currency-service
```

Run unit + integration tests:
```bash
mvn verify -pl currency-service
```

## Persistence

The service uses Spring Data JPA with an H2 in-memory database. Schema is managed exclusively by Liquibase (M3); Hibernate runs in `validate` mode.

- `Currency.code` is unique and non-null
- `ExchangeRate.fromCurrency` and `toCurrency` are `@ManyToOne` FK references to `Currency` (joined on `code`)
- Multiple exchange rates for the same currency pair are allowed — historical rates are preserved
- Exchange rates are stored with a `fetchedAt` timestamp; conversions always use the most recently fetched rate
- Repository lookups are case-insensitive for currency codes and exchange-rate pairs

Custom repository methods:
- `CurrencyRepository`: `findByCodeIgnoreCase`, `findByNameContainingIgnoreCase`
- `ExchangeRateRepository`: `findTopByFromCurrency_CodeIgnoreCaseAndToCurrency_CodeIgnoreCaseOrderByFetchedAtDesc`, `findByFromCurrency_CodeIgnoreCase`, `findByToCurrency_CodeIgnoreCase`

## Configuration

`application.yml` — selected properties (all overridable via env vars):

| Property | Default | Purpose |
|----------|---------|---------|
| `server.port` | `8083` | HTTP port |
| `server.servlet.context-path` | `/api/v1` | API base path |
| `spring.jackson.property-naming-strategy` | `SNAKE_CASE` | JSON field naming |
| `spring.datasource.url` | `jdbc:h2:mem:currencydb;DB_CLOSE_DELAY=-1` | H2 in-memory database |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Hibernate validates only; Liquibase owns the schema (M3) |
| `spring.liquibase.change-log` | `classpath:db/changelog/db.changelog-master.yaml` (Spring Boot default) | Migration entry point (M3) |
| `spring.liquibase.contexts` | `seed` (`LIQUIBASE_CONTEXTS`) | Set to `schema` to skip seed inserts (M3) |
| `spring.security.oauth2.resourceserver.jwt.issuer-uri` | `https://id.muni.cz/oidc/` (`OAUTH2_ISSUER_URI`) | JWT issuer (M3) |
| `spring.security.oauth2.resourceserver.jwt.audiences` | seminar client_id (`OAUTH2_AUDIENCE`) | Expected `aud` claim (M3) |
| `spring.artemis.broker-url` | `tcp://localhost:61616` (`SPRING_ARTEMIS_BROKER_URL`) | ActiveMQ Artemis broker |
| `audit.queue.name` | `audit.logs.queue` | JMS queue for audit log messages |
| `currency.queue.operations` | `currency.operations.queue` | JMS queue for currency operations (request-reply) |
| `management.endpoints.web.exposure.include` | `health,info,metrics,prometheus` | Actuator endpoints (M3) |
