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
| Repository | `data/repository/` | Data access via Spring Data JPA |
| Model | `data/model/` | JPA entities (`Customer`, `BankAccount`) |
| DTOs | `api/` | Data transfer objects for REST layer |
| Mappers | `mappers/` | MapStruct interfaces for entity-DTO conversion |
| Integration | `integration/` | JMS producer for audit logging, JMS request-reply listener for account operations |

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
��   ├── AuditClient                   -- JMS producer for async audit logging via Artemis
│   ├── AccountOperationsListener     -- JMS request-reply listener for account operations
│   └── dto/
│       ├── AccountOperationType      -- enum: GET_ACCOUNT, CREDIT, DEBIT
│       ├── AccountOperationRequest   -- inbound message DTO
│       └── AccountOperationResponse  -- outbound message DTO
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

99 tests across all layers, all passing (90 unit + 9 integration).

| Layer | Test Class | Tests | Approach |
|-------|-----------|-------|----------|
| Repository | `CustomerRepositoryTest` | 11 | `@DataJpaTest`, embedded H2 |
| Repository | `BankAccountRepositoryTest` | 10 | `@DataJpaTest`, embedded H2 |
| Service | `CustomerServiceTest` | 11 | `@ExtendWith(MockitoExtension)`, mocked repository |
| Service | `BankAccountServiceTest` | 18 | `@ExtendWith(MockitoExtension)`, mocked repository |
| Facade | `CustomerFacadeTest` | 5 | `@ExtendWith(MockitoExtension)`, mocked service + mapper |
| Facade | `BankAccountFacadeTest` | 8 | `@ExtendWith(MockitoExtension)`, mocked service + mapper |
| Controller | `CustomerRestControllerTest` | 5 | `@ExtendWith(MockitoExtension)`, mocked facade |
| Controller | `BankAccountRestControllerTest` | 8 | `@ExtendWith(MockitoExtension)`, mocked facade |
| Controller | `CustomerRestControllerWebMvcTest` | 5 | `@WebMvcTest` + `MockMvc`, full HTTP layer |
| Integration (JMS) | `AccountOperationsListenerTest` | 9 | `@ExtendWith(MockitoExtension)`, real ObjectMapper + mocked service |
| Integration | `CustomerIntegrationIT` | 4 | `@SpringBootTest` + `MockMvc`, full end-to-end |
| Integration | `BankAccountIntegrationIT` | 5 | `@SpringBootTest` + `MockMvc`, full end-to-end |

Test naming convention: `methodName_stateUnderTest_expectedBehavior`

Run unit tests:
```bash
mvn test -pl account-service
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

`application.yml`:

| Property | Value | Purpose |
|----------|-------|---------|
| `server.port` | `8081` | HTTP port |
| `server.servlet.context-path` | `/api/v1` | API base path |
| `spring.jackson.property-naming-strategy` | `SNAKE_CASE` | JSON field naming |
| `spring.datasource.url` | `jdbc:h2:mem:accountdb` | H2 in-memory database |
| `spring.jpa.hibernate.ddl-auto` | `update` | Auto-create/update schema |
| `spring.artemis.broker-url` | `tcp://localhost:61616` | ActiveMQ Artemis broker |
| `audit.queue.name` | `audit.logs.queue` | JMS queue for audit messages |
| `account.operations.queue.name` | `account.operations.queue` | JMS queue for account operations (request-reply) |
