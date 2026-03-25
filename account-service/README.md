# Account Service

Customer and bank account management microservice for the Online Banking System.

## Responsibility

This service handles:
- Customer registration, profile management, and deletion
- Bank account creation, status management, and querying
- Customer onboarding with automatic default account creation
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
| Repository | `data/repository/` | Data access (in-memory for M1, JPA in M2) |
| Model | `data/model/` | Domain entities (`Customer`, `BankAccount`) |
| DTOs | `api/` | Data transfer objects for REST layer |
| Mappers | `mappers/` | MapStruct interfaces for entity-DTO conversion |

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
├── config/
│   ├── ClientConfig                  -- RestClient bean for inter-service HTTP calls
│   └── ServiceConfig                 -- Spring configuration
├── data/
│   ├── enums/
│   │   └── AccountStatus             -- ACTIVE, FROZEN, CLOSED
│   ├── model/
│   │   ├── Customer                  -- id, name, email, dateOfBirth, phone, address, preferredCurrency
│   │   └── BankAccount               -- id, accountNumber, currencyCode, balance, status, createdAt, customerId
│   └── repository/
│       ├── CustomerRepository        -- interface
│       ├── CustomerInMemoryRepository -- ConcurrentHashMap-backed implementation
│       ├── BankAccountRepository     -- interface
│       └── BankAccountInMemoryRepository
├── exceptions/
│   ├── ResourceNotFoundException
│   └── InsufficientFundsException
├── facade/
│   ├── CustomerFacade                -- onboarding logic, entity-DTO mapping, audit logging
│   └── BankAccountFacade             -- account lifecycle operations, audit logging
├── integration/
│   └── AuditClient                   -- HTTP client for audit-service (fire-and-forget)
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

## Audit Logging

All significant operations are logged to the **audit-service** via `POST /api/v1/audit-logs`. The `AuditClient` sends requests in a fire-and-forget manner — audit failures are silently caught and never break account operations.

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

60 tests across all layers, all passing.

| Layer | Test Class | Tests | Approach |
|-------|-----------|-------|----------|
| Service | `CustomerServiceTest` | 11 | `@ExtendWith(MockitoExtension)`, mocked repository |
| Service | `BankAccountServiceTest` | 18 | `@ExtendWith(MockitoExtension)`, mocked repository |
| Facade | `CustomerFacadeTest` | 5 | `@ExtendWith(MockitoExtension)`, mocked service + mapper |
| Facade | `BankAccountFacadeTest` | 8 | `@ExtendWith(MockitoExtension)`, mocked service + mapper |
| Controller | `CustomerRestControllerTest` | 5 | `@ExtendWith(MockitoExtension)`, mocked facade |
| Controller | `BankAccountRestControllerTest` | 8 | `@ExtendWith(MockitoExtension)`, mocked facade |
| Controller | `CustomerRestControllerWebMvcTest` | 5 | `@WebMvcTest` + `MockMvc`, full HTTP layer |

Test naming convention: `methodName_stateUnderTest_expectedBehavior`

Run tests:
```bash
mvn test -pl account-service
```

## Configuration

`application.yml`:

| Property | Value | Purpose |
|----------|-------|---------|
| `server.port` | `8081` | HTTP port |
| `server.servlet.context-path` | `/api/v1` | API base path |
| `spring.jackson.property-naming-strategy` | `SNAKE_CASE` | JSON field naming |
| `services.audit.url` | `http://localhost:8084/api/v1` | Audit-service base URL |
