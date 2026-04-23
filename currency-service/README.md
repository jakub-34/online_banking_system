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
| Repository | `data/repository/` | Data access via Spring Data JPA |
| Model | `data/model/` | JPA entities (`Currency`, `ExchangeRate`) |
| DTOs | `api/` | Data transfer objects for REST layer |
| Mappers | `mappers/` | MapStruct interfaces for entity-DTO conversion |
| Integration | `integration/` | JMS producer for audit logging, request/reply DTOs |
| Listener | `listeners/` | JMS request-reply listener for currency operations |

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
├── data/
│   ├── model/
│   │   ├── Currency                         -- JPA entity with unique currency code
│   │   └── ExchangeRate                     -- JPA entity with unique from/to pair
│   └── repository/
│       ├── CurrencyRepository               -- Spring Data JPA (findByCodeIgnoreCase, findByNameContainingIgnoreCase)
│       └── ExchangeRateRepository           -- Spring Data JPA (findByFromCurrencyCodeIgnoreCaseAndToCurrencyCodeIgnoreCase)
├── exceptions/
│   └── ResourceNotFoundException
├── facade/
│   ├── CurrencyFacade                       -- currency CRUD orchestration, audit logging
│   └── ExchangeRateFacade                   -- rate CRUD + conversion orchestration, audit logging
├── integration/
│   ├── AuditClient                          -- JMS producer for async audit logging via Artemis
│   └── dto/
│       ├── CurrencyOperationRequest         -- inbound JMS request payload
│       └── CurrencyOperationResponse        -- outbound JMS response payload (success + errorMessage fields)
├── listeners/
│   └── CurrencyOperationMessageListener     -- JMS request-reply listener for GET_EXCHANGE_RATE and CONVERT_AMOUNT
├── mappers/
│   ├── CurrencyMapper                       -- MapStruct, componentModel = "spring"
│   └── ExchangeRateMapper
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
| `GET` | `/exchange-rates?from={code}&to={code}` | Get exchange rate for a currency pair | `200` — `ExchangeRateDto` |
| `GET` | `/exchange-rates/all` | List all exchange rates | `200` — `List<ExchangeRateDto>` |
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

All significant write operations are logged asynchronously to the **audit-service** via JMS (Apache ActiveMQ Artemis). The `AuditClient` produces JSON messages to the `audit.logs.queue` queue. Audit failures are logged with `log.warn()` and never break currency operations.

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
2. Both currencies must already exist in the `currencies` table
3. `fetchedAt` is automatically set to `LocalDateTime.now()`
4. The rate is persisted with a unique database constraint on the currency pair

When conversion is requested:
1. Codes are normalized case-insensitively
2. Same-currency conversions return the original amount immediately
3. Cross-currency conversions use `BigDecimal`
4. The result is rounded to 2 decimal places with `RoundingMode.HALF_UP`

## Tests

75 tests across all layers, all passing.

| Layer | Test Class | Tests | Approach |
|-------|------------|-------|----------|
| Repository | `CurrencyRepositoryTest` | 9 | `@DataJpaTest`, embedded H2 |
| Repository | `ExchangeRateRepositoryTest` | 9 | `@DataJpaTest`, embedded H2 |
| Service | `CurrencyServiceTest` | 6 | `@ExtendWith(MockitoExtension.class)`, mocked repository |
| Service | `ExchangeRateServiceTest` | 9 | `@ExtendWith(MockitoExtension.class)`, mocked repositories |
| Facade | `CurrencyFacadeTest` | 6 | `@ExtendWith(MockitoExtension.class)`, mocked service + mapper + audit client |
| Facade | `ExchangeRateFacadeTest` | 7 | `@ExtendWith(MockitoExtension.class)`, mocked service + mapper + audit client |
| Controller | `CurrencyRestControllerTest` | 6 | `@WebMvcTest` + `MockMvc` |
| Controller | `ExchangeRateRestControllerTest` | 6 | `@WebMvcTest` + `MockMvc` |
| Messaging | `AuditClientTest` | 3 | `@ExtendWith(MockitoExtension.class)`, mocked `JmsTemplate` |
| Messaging | `CurrencyOperationMessageListenerTest` | 5 | `@ExtendWith(MockitoExtension.class)`, SNAKE_CASE ObjectMapper + mocked service |
| Integration | `CurrencyIntegrationIT` | 4 | `@SpringBootTest` + `MockMvc`, full REST-to-database flow |
| Integration | `ExchangeRateIntegrationIT` | 5 | `@SpringBootTest` + `MockMvc`, full REST-to-database flow |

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

The service uses Spring Data JPA with an H2 in-memory database.

- `Currency.code` is unique and non-null
- `ExchangeRate` has a unique constraint on `(from_currency_code, to_currency_code)`
- Exchange rates are stored with a `fetchedAt` timestamp
- Repository lookups are case-insensitive for currency codes and exchange-rate pairs

Custom repository methods:
- `CurrencyRepository`: `findByCodeIgnoreCase`, `findByNameContainingIgnoreCase`
- `ExchangeRateRepository`: `findByFromCurrencyCodeIgnoreCaseAndToCurrencyCodeIgnoreCase`, `findByFromCurrencyCodeIgnoreCase`, `findByToCurrencyCodeIgnoreCase`

## Configuration

`application.yml`:

| Property | Value | Purpose |
|----------|-------|---------|
| `server.port` | `8083` | HTTP port |
| `server.servlet.context-path` | `/api/v1` | API base path |
| `spring.jackson.property-naming-strategy` | `SNAKE_CASE` | JSON field naming |
| `spring.datasource.url` | `jdbc:h2:mem:currencydb;DB_CLOSE_DELAY=-1` | H2 in-memory database |
| `spring.jpa.hibernate.ddl-auto` | `update` | Auto-create/update schema |
| `spring.artemis.broker-url` | `tcp://localhost:61616` | ActiveMQ Artemis broker |
| `audit.queue.name` | `audit.logs.queue` | JMS queue for audit log messages |
| `currency.queue.operations` | `currency.operations.queue` | JMS queue for currency operations (request-reply) |
