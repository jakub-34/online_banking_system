# Online Banking System

## Project Description

Online Banking System is an enterprise Java application developed as a semester project for the PA165 course at Masaryk University. The platform allows customers to manage their bank accounts, perform financial transactions (deposits, withdrawals, transfers), set up scheduled recurring payments, and review their financial history. Bank employees have access to administrative tools for managing customer accounts, monitoring transactions, detecting irregular financial activity, and generating statistical reports.

The system is built as a set of 4 independent Spring Boot microservices, each packaged as a separate Maven module. The architecture follows an N-tier layered design (REST Controller → Facade → Service → Repository) with clear separation of concerns. Cross-currency transactions are handled automatically using current exchange rates.

### Tech Stack

- **Language**: Java 25
- **Framework**: Spring Boot 4.0.3
- **Build**: Apache Maven (multi-module)
- **Mapping**: MapStruct 1.6.3
- **Testing**: JUnit 5, Mockito, AssertJ
- **Database**: H2 (in-memory for development/testing)
- **Messaging**: Apache ActiveMQ Artemis (JMS)
- **Containerization**: Docker / Docker Compose
- **API Documentation**: OpenAPI / Swagger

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

**Entities**: `Customer`, `BankAccount`

**Functionality**:
- Account state transitions (ACTIVE → FROZEN → ACTIVE, ACTIVE → CLOSED) with validation at each step: only ACTIVE accounts can be frozen, only FROZEN accounts can be unfrozen, closing requires zero balance, and debit/credit are rejected on non-ACTIVE accounts
- Insufficient balance on debit throws a dedicated `InsufficientFundsException`
- Customer registration and email updates enforce uniqueness — duplicate email throws `IllegalArgumentException`
- All account and customer events are logged to the Audit Service

### Transaction Service

Handles all financial operations — deposits, withdrawals, and transfers between accounts. Manages scheduled (recurring) payments. Calls the Account Service to verify account status and update balances, and the Currency Service to obtain exchange rates for cross-currency transfers.

**Entities**: `Transaction`, `ScheduledPayment`

**Functionality**:
- For cross-currency transfers, fetches the current exchange rate from the Currency Service, computes the converted amount, records both original and converted amounts in the transaction, and updates both account balances via the Account Service
- A `@Scheduled` background job (configurable cron) scans for due payments, executes them as transfers, tracks failure count with a retry limit before marking the payment as FAILED, and computes the next execution date based on the recurrence rule (DAILY, WEEKLY, MONTHLY)
- Payments linked to frozen accounts are automatically skipped during execution
- All transaction and scheduled payment events are logged to the Audit Service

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

## Use Case Diagram

![Use Case Diagram](diagrams/use_case_diagram.png)


## Class Diagram — DTOs

![Class Diagram - DTO](diagrams/class_diagram.png)

## GenAI Usage Disclosure

Generative AI tools (e.g., ChatGPT) were used as assistance during the development process.
They were mainly used for general consultation, support during work, and occasionally for tasks such as drafting unit tests or checking code against common best practices.

All generated content was reviewed and adjusted by the authors, and all final decisions and implementations were carried out by the authors.
