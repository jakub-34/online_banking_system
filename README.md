# Online Banking System

## Project Description

Online Banking System is an enterprise Java application developed as a semester project for the PA165 course at Masaryk University. The platform allows customers to manage their bank accounts, perform financial transactions (deposits, withdrawals, transfers), set up scheduled recurring payments, and review their financial history. Bank employees have access to administrative tools for managing customer accounts, monitoring transactions, detecting irregular financial activity, and generating statistical reports.

The system is built as a set of 4 independent Spring Boot microservices, each packaged as a separate Maven module. The architecture follows an N-tier layered design (REST Controller → Facade → Service → Repository) with clear separation of concerns. Cross-currency transactions are handled automatically using current exchange rates.

### Tech Stack

- **Language**: Java 25
- **Framework**: Spring Boot 4.0.3
- **Build**: Apache Maven (multi-module)
- **Mapping**: MapStruct 1.6.3
- **Testing**: JUnit 5, Mockito, AssertJ, WireMock
- **Database**: H2 (in-memory for development/testing)
- **API Documentation**: OpenAPI / Swagger

## Team Members

| Name | UCO | Role | Microservice |
|------|-----|------|-------------|
| Hrdlička Jakub | 582924 | Team Leader | TBD |
| Viktora Dorián | 536313 | Member | TBD |
| Kabašta Šimon | 536672 | Member | Account Service |
| Přikryl Stanislav | 553623 | Member | TBD |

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

## Microservices

### Account Service

Manages customer registration, profile management, and bank account lifecycle. Each customer can own multiple bank accounts, each associated with a specific currency. Bank employees can search customers, view their accounts, and change account statuses (activate, freeze, close).

**Entities**: `Customer`, `BankAccount`

**Non-trivial business logic**:
- **Account freeze/unfreeze with cascading effects** — When a bank employee freezes an account, the service notifies the Transaction Service to pause all scheduled payments linked to that account. Unfreezing resumes them. Accounts with pending transactions cannot be closed.
- **Customer onboarding with validation** — Registration validates uniqueness constraints (email, national ID), creates a default bank account in the customer's preferred currency, and applies initial account limits based on customer verification tier.

### Transaction Service

Handles all financial operations — deposits, withdrawals, and transfers between accounts. Manages scheduled (recurring) payments. Validates sufficient funds by calling the Account Service to verify account status and balances. For cross-currency transfers, calls the Currency Service to obtain exchange rates.

**Entities**: `Transaction`, `ScheduledPayment`

**Non-trivial business logic**:
- **Cross-currency transfer with exchange rate conversion** — When a transfer involves accounts with different currencies, the service fetches the current exchange rate from the Currency Service, calculates the converted amount, records both source and destination amounts in the transaction, and atomically updates both account balances via the Account Service.
- **Scheduled payment execution engine** — A `@Scheduled` background job periodically scans for due scheduled payments, executes them as transfers, handles failures with retry logic (marking as failed after max retries), and computes the next execution date based on the recurrence rule (daily, weekly, monthly). Payments on frozen accounts are automatically skipped.

### Currency Service

Maintains supported currencies and their exchange rates. Provides conversion calculations for the Transaction Service. Fetches exchange rates from an external API (mocked with WireMock in tests). Produces statistical reports on exchange rate trends for bank employees.

**Entities**: `Currency`, `ExchangeRate`

**Non-trivial business logic**:
- **Exchange rate fetching with caching and fallback** — A scheduled job fetches current exchange rates from an external provider. Rates are cached with a configurable TTL. If the external API is unavailable, the service falls back to the last known rates and logs a warning. Includes staleness detection to alert employees when rates are outdated.
- **Exchange rate statistical reports** — Computes statistical summaries (min, max, average, trend direction) for currency pairs over configurable time periods. Employees can generate reports showing currency volatility and historical trends.

### Audit Service

Records all significant actions across the system for compliance and monitoring. Other services call this service to log events (account creation, transactions, status changes). Detects irregular transaction patterns and produces statistical reports on transaction volumes and customer activity for bank employees.

**Entities**: `AuditLog`, `Alert`

**Non-trivial business logic**:
- **Irregular activity detection** — When a new audit log entry for a transaction is recorded, the service evaluates a set of detection rules: (a) single transaction exceeding a configurable threshold, (b) more than N transactions from one account within a time window, (c) transactions outside the customer's typical activity hours. When a rule triggers, an `Alert` is created and flagged for employee review.
- **Transaction volume statistical reports** — Aggregates audit log data to produce reports summarizing total transaction counts by type, total deposits and withdrawals, average transaction values, peak usage hours, and most active accounts over selected time periods.

## Inter-Service Communication

| From | To | Purpose |
|------|----|---------|
| Transaction Service | Account Service | Verify account status, check/update balances |
| Transaction Service | Currency Service | Get exchange rates for cross-currency transfers |
| Transaction Service | Audit Service | Log transaction events |
| Account Service | Audit Service | Log account creation, status changes |
| Account Service | Transaction Service | Notify to pause/resume scheduled payments on freeze/unfreeze |
| Currency Service | Audit Service | Log exchange rate refresh events |

Communication between services uses synchronous REST calls via Spring's `RestClient`.

## Use Case Diagram

```plantuml
@startuml
left to right direction
skinparam actorStyle awesome

actor Customer as C
actor "Bank Employee" as E

rectangle "Online Banking System" {
    together {
        usecase "Register" as UC1
        usecase "Manage profile" as UC2
        usecase "Create bank account" as UC3
        usecase "View account balance" as UC4
        usecase "Deposit money" as UC5
        usecase "Withdraw money" as UC6
        usecase "Transfer money\n(incl. cross-currency)" as UC7
        usecase "View transaction history" as UC8
        usecase "Create scheduled payment" as UC9
        usecase "Manage scheduled payments" as UC10
    }

    together {
        usecase "Search customers" as UC11
        usecase "Freeze / unfreeze account" as UC12
        usecase "Close account" as UC13
        usecase "Monitor alerts" as UC14
        usecase "Resolve alerts" as UC15
        usecase "View statistical reports" as UC16
        usecase "Manage currencies" as UC17
        usecase "Refresh exchange rates" as UC18
        usecase "View audit logs" as UC19
    }
}

C --> UC1
C --> UC2
C --> UC3
C --> UC4
C --> UC5
C --> UC6
C --> UC7
C --> UC8
C --> UC9
C --> UC10

E --> UC4
E --> UC8
E --> UC11
E --> UC12
E --> UC13
E --> UC14
E --> UC15
E --> UC16
E --> UC17
E --> UC18
E --> UC19
@enduml
```

## Class Diagram — DTOs

```plantuml
@startuml
skinparam classAttributeIconSize 0
skinparam classFontSize 11
hide methods

package "Account Service DTOs" <<Rectangle>> {
    class CustomerCreateDto {
        firstName: String
        lastName: String
        email: String
        dateOfBirth: LocalDate
        phone: String
        address: String
        preferredCurrency: String
    }

    class CustomerBasicViewDto {
        id: Long
        firstName: String
        lastName: String
        email: String
    }

    class CustomerDetailedViewDto {
        id: Long
        firstName: String
        lastName: String
        email: String
        dateOfBirth: LocalDate
        phone: String
        address: String
        accounts: List<BankAccountBasicViewDto>
    }

    class BankAccountCreateDto {
        customerId: Long
        currencyCode: String
    }

    class BankAccountBasicViewDto {
        id: Long
        accountNumber: String
        currencyCode: String
        balance: BigDecimal
        status: AccountStatus
    }

    class BankAccountDetailedViewDto {
        id: Long
        accountNumber: String
        currencyCode: String
        balance: BigDecimal
        status: AccountStatus
        createdAt: LocalDateTime
        customerId: Long
    }

    enum AccountStatus {
        ACTIVE
        FROZEN
        CLOSED
    }

    CustomerDetailedViewDto "1" *-- "0..*" BankAccountBasicViewDto
    BankAccountBasicViewDto -- AccountStatus
    BankAccountDetailedViewDto -- AccountStatus
}

package "Transaction Service DTOs" <<Rectangle>> {
    class DepositRequestDto {
        accountId: Long
        amount: BigDecimal
    }

    class WithdrawRequestDto {
        accountId: Long
        amount: BigDecimal
    }

    class TransferRequestDto {
        sourceAccountId: Long
        destinationAccountId: Long
        amount: BigDecimal
    }

    class TransactionBasicViewDto {
        id: Long
        type: TransactionType
        amount: BigDecimal
        currency: String
        status: TransactionStatus
        timestamp: LocalDateTime
    }

    class TransactionDetailedViewDto {
        id: Long
        type: TransactionType
        amount: BigDecimal
        currency: String
        sourceAccountId: Long
        destinationAccountId: Long
        status: TransactionStatus
        timestamp: LocalDateTime
        exchangeRate: BigDecimal
        convertedAmount: BigDecimal
    }

    class ScheduledPaymentCreateDto {
        sourceAccountId: Long
        destinationAccountId: Long
        amount: BigDecimal
        recurrence: Recurrence
        startDate: LocalDate
    }

    class ScheduledPaymentBasicViewDto {
        id: Long
        sourceAccountId: Long
        destinationAccountId: Long
        amount: BigDecimal
        recurrence: Recurrence
        nextExecutionDate: LocalDate
        status: ScheduledPaymentStatus
    }

    class ScheduledPaymentDetailedViewDto {
        id: Long
        sourceAccountId: Long
        destinationAccountId: Long
        amount: BigDecimal
        recurrence: Recurrence
        nextExecutionDate: LocalDate
        status: ScheduledPaymentStatus
        createdAt: LocalDateTime
        lastExecutedAt: LocalDateTime
        failureCount: int
    }

    enum TransactionType {
        DEPOSIT
        WITHDRAWAL
        TRANSFER
    }

    enum TransactionStatus {
        PENDING
        COMPLETED
        FAILED
        CANCELLED
    }

    enum Recurrence {
        DAILY
        WEEKLY
        MONTHLY
    }

    enum ScheduledPaymentStatus {
        ACTIVE
        PAUSED
        CANCELLED
        COMPLETED
    }

    TransactionBasicViewDto -- TransactionType
    TransactionBasicViewDto -- TransactionStatus
    ScheduledPaymentBasicViewDto -- Recurrence
    ScheduledPaymentBasicViewDto -- ScheduledPaymentStatus
}

package "Currency Service DTOs" <<Rectangle>> {
    class CurrencyCreateDto {
        code: String
        name: String
        symbol: String
    }

    class CurrencyDto {
        id: Long
        code: String
        name: String
        symbol: String
    }

    class ExchangeRateDto {
        id: Long
        sourceCurrencyCode: String
        targetCurrencyCode: String
        rate: BigDecimal
        validFrom: LocalDateTime
    }

    class ConversionResultDto {
        sourceCurrency: String
        targetCurrency: String
        sourceAmount: BigDecimal
        convertedAmount: BigDecimal
        rateApplied: BigDecimal
        timestamp: LocalDateTime
    }

    class ExchangeRateStatisticsDto {
        sourceCurrencyCode: String
        targetCurrencyCode: String
        period: String
        minRate: BigDecimal
        maxRate: BigDecimal
        avgRate: BigDecimal
        rateChange: BigDecimal
        trendDirection: String
    }
}

package "Audit Service DTOs" <<Rectangle>> {
    class AuditLogCreateDto {
        entityType: String
        entityId: Long
        action: String
        performedBy: String
        details: String
    }

    class AuditLogBasicViewDto {
        id: Long
        entityType: String
        entityId: Long
        action: String
        timestamp: LocalDateTime
    }

    class AuditLogDetailedViewDto {
        id: Long
        entityType: String
        entityId: Long
        action: String
        performedBy: String
        timestamp: LocalDateTime
        details: String
    }

    class AlertBasicViewDto {
        id: Long
        ruleType: String
        severity: AlertSeverity
        accountId: Long
        status: AlertStatus
        createdAt: LocalDateTime
    }

    class AlertDetailedViewDto {
        id: Long
        ruleType: String
        severity: AlertSeverity
        accountId: Long
        customerId: Long
        status: AlertStatus
        createdAt: LocalDateTime
        resolvedAt: LocalDateTime
        resolvedBy: String
        description: String
    }

    class TransactionReportDto {
        period: String
        totalTransactions: Long
        totalDeposits: BigDecimal
        totalWithdrawals: BigDecimal
        averageTransactionAmount: BigDecimal
    }

    enum AlertSeverity {
        LOW
        MEDIUM
        HIGH
    }

    enum AlertStatus {
        OPEN
        UNDER_REVIEW
        RESOLVED
        DISMISSED
    }

    AlertBasicViewDto -- AlertSeverity
    AlertBasicViewDto -- AlertStatus
}

@enduml
```
