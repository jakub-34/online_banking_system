# Transaction Service

Financial operations management microservice for the Online Banking System.

## Responsibility

This service handles:
- Execution of financial transactions (deposits, withdrawals, transfers)
- Cross-currency transfer logic with automatic exchange rate conversion
- Management and execution of recurring scheduled payments
- Validation of funds and account status via Account Service integration

## Build & Run

```bash
# From the project root
mvn clean install

# Run the service
cd transaction-service
mvn spring-boot:run
```

The service starts at `http://localhost:8082/api/v1`.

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
| Integration | `integration/` | JMS clients for Account and Currency services, audit producer |
| Repository | `data/repository/` | Data access (in-memory for M1) |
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
  "accountId": 1,
  "amount": 500.00
}
```

#### Transfer
```json
{
  "sourceAccountId": 1,
  "destinationAccountId": 2,
  "amount": 100.00
}
```
> **Note:** The `amount` is interpreted in the currency of the **source account**. If the destination account has a different currency, the amount is automatically converted using the current exchange rate.

#### Create Scheduled Payment
```json
{
  "sourceAccountId": 1,
  "destinationAccountId": 2,
  "amount": 50.00,
  "recurrence": "MONTHLY",
  "startDate": "2024-01-01"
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

Extensive test suite covering all layers using Mockito.

| Layer | Type | Count | Description |
|-------|------|------|-------------|
| Service | Unit | 15 | Covers business logic, currency conversion, scheduling logic, and edge cases |
| Facade | Unit | 8 | Verifies orchestration and mapping |
| Controller | Unit | 8 | Verifies HTTP endpoints and status codes |

Run tests:
```bash
mvn test -pl transaction-service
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

## Async Audit Integration (Artemis)

`transaction-service` publishes audit events asynchronously to Artemis queue.

- Destination queue property: `audit.queue.name`
- Default queue value: `audit.logs.queue`
- Broker properties: `spring.artemis.mode`, `spring.artemis.broker-url`, `spring.artemis.user`, `spring.artemis.password`
- Producer implementation: `src/main/java/cz/muni/fi/pa165/banking/transaction/messaging/AuditLogMessageProducer.java`

Message payload schema (JSON):

```json
{
  "entity_type": "TRANSACTION",
  "entity_id": 123,
  "action": "TRANSFER",
  "performed_by": "system",
  "details": "{\"amount\":100.00,\"currency\":\"CZK\",\"sourceAccountId\":1,\"destinationAccountId\":2}"
}
```

The producer uses transacted JMS template configuration in `src/main/java/cz/muni/fi/pa165/banking/transaction/config/JmsConfig.java`.

