# Audit Service

It is responsible for centralizing audit logs and automatically detecting suspicious activities using a built-in Alert Engine, and generating statistical reports.

## Features
* **Audit Logging:** Stores records of actions performed on various entities.
* **Alert Engine:** Automatically analyzes incoming logs to detect anomalies:
  * *High Velocity Rule:* Triggers a HIGH severity alert if more than 3 actions occur on the same entity within 1 minute.
  * *Night-time Activity Rule:* Triggers a LOW severity alert if an action occurs between 00:00 and 05:00.
* **Statistical Reports:** Aggregates data to calculate transaction volumes, peak usage hours, and account activity.
* **Asynchronous Processing:** Utilizes Apache ActiveMQ Artemis for resilient, non-blocking log ingestion.
* **Data Persistence:** Backed by Spring Data JPA and H2, with schema and seed data managed by Liquibase.
* **Security:** Protected as an OAuth2 Resource Server using JWT access tokens and `test_read` / `test_write` scopes.
* **Observability:** Exposes Actuator health, metrics, and Prometheus endpoints with audit-specific domain metrics.


## API Integration

Other microservices can integrate with the Audit Service in two ways: **Asynchronously** (Recommended) or **Synchronously**. 
*Note: The API and Queue consume JSON in `snake_case` format.*
*Note: Supported entity_type values are defined by the internal Enum*

### Option A: Asynchronous Messaging (Recommended)
Send a JSON message to the ActiveMQ queue. This ensures that the caller microservice is not blocked and logs are not lost during temporary network outages.
* **Broker:** `tcp://localhost:61616` (Development)
* **Queue Name:** `audit.logs.queue`

### Option B: Synchronous REST API
Send a `POST` request to `/audit-logs` for every significant business action.

### 1. Standard Logging (e.g., Account creation)
For standard actions, the `details` field is a simple string.

**Request Body Example:**
```json
{
  "entity_type": "ACCOUNT",
  "entity_id": 123,
  "action": "CREATE",
  "performed_by": "system",
  "details": "Account created successfully"
}
```

### 2. Transaction Logging Contract

To ensure the `AuditReportService` can accurately calculate transaction volumes and personal account statistics, **Transaction Service** must embed a specific JSON structure as an escaped string inside the `details` field.

**Required embedded JSON fields for Transactions:**
* `amount` (Number)
* `currency` (String)
* `sourceAccountId` (Number)
* `destinationAccountId` (Number)

**Request Body Example:**
```json
{
  "entity_type": "TRANSACTION",
  "entity_id": 999,
  "action": "TRANSFER",
  "performed_by": "customer_42",
  "details": "{\"amount\": 500.00, \"currency\": \"CZK\", \"sourceAccountId\": 1, \"destinationAccountId\": 2}"
}
```

## Security

The audit-service REST API is protected by Spring Security OAuth2 Resource Server in JWT mode, following the PA165 security seminar pattern. Tokens are validated locally against the MUNI identity provider.

Configuration:

| Property | Default |
|----------|---------|
| `OAUTH2_ISSUER_URI` | `https://id.muni.cz/oidc/` |
| `OAUTH2_AUDIENCE` | `7e02a0a9-446a-412d-ad2b-90add47b0fdd` |

The custom `JwtDecoder` accepts RFC 9068 `at+jwt` access tokens using `JwtValidators.createAtJwtValidator()`.

Scopes:

| Scope | Purpose |
|-------|---------|
| `test_read` | Read audit logs, alerts, reports. |
| `test_write` | Create audit logs, resolve alerts, run admin seed/clear. |

Public endpoints:

- `GET /actuator/health`
- `GET /actuator/prometheus`
- Swagger/OpenAPI endpoints

## Persistence And Seed Data

Liquibase owns the audit-service schema and startup seed data:

- `db/changelog/db.changelog-master.yaml`
- `db/changelog/changesets/001_schema.xml`
- `db/changelog/changesets/002_seed_data.xml`

Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`. The default Liquibase context is `seed`, so the service starts with realistic audit logs and alerts. Tests use the `schema` context to avoid loading demo data into repository tests.

Seed data includes customer, account, transaction, and currency audit logs, transaction details for report aggregation, a high-velocity alert, and a night-time activity alert.

## Admin Data Reset

Runtime reset endpoints are available for the showcase scenario and manual testing. They are protected by `test_write` scope.

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/admin/seed` | Clears audit data and inserts a deterministic demo dataset. |
| `DELETE` | `/admin/data` | Clears audit logs and alerts. |

## Observability

Actuator endpoints are available under `/api/v1/actuator`.

| Endpoint | Access |
|----------|--------|
| `/actuator/health` | Public |
| `/actuator/prometheus` | Public |
| `/actuator/metrics` | Authenticated |

Domain metrics:

- `audit_logs_created_total`
- `audit_messages_processed_total`
- `audit_messages_failed_total`
- `audit_alerts_created_total`
- `audit_logs_current`
- `audit_alerts_current`
- `audit_alerts_open_current`

The service registers these as Micrometer counters; Prometheus exposes them
with the conventional counter names shown above.


## REST API Endpoints

The service exposes the following endpoints. The default context path is `/api/v1`.

### Audit Logs (`/audit-logs`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/audit-logs` | Creates a new audit log synchronously.
| `GET`  | `/audit-logs?page=0&size=50` | Retrieves a paginated list of audit logs. Default page size is 50, max page size is 200. |
| `GET`  | `/audit-logs/{id}` | Retrieves detailed information about a specific audit log by its ID. |
| `GET`  | `/audit-logs/entity/{entityType}/{entityId}` | Retrieves all audit logs related to a specific entity. |

### Alerts (`/alerts`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET`  | `/alerts` | Retrieves a list of all system alerts. |
| `GET`  | `/alerts/status/{status}` | Retrieves alerts filtered by their current status (`OPEN`, `RESOLVED`, etc.). |
| `PUT`  | `/alerts/{id}/resolve` | Marks a specific alert as `RESOLVED` after it has been reviewed by a bank employee. |

### Audit Reports (`/reports`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET`  | `/reports/activity` | Generates a statistical report of transaction volumes and account activity. <br> *Optional query parameters:* `?days={int}&accountId={long}` |

### Admin (`/admin`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/admin/seed` | Resets audit data to a deterministic demo dataset. |
| `DELETE` | `/admin/data` | Clears audit logs and alerts. |

## Running with Docker
This service is fully containerized and linked to the shared `docker-compose.yml` in the project's root directory, which also handles starting the asynchronous ActiveMQ Artemis broker.

To run the service, navigate to the root directory of the entire project and execute the following command:
`docker-compose up --build`
The service will then be running on port `8084`.

Useful local checks:

```bash
curl http://localhost:8084/api/v1/actuator/health
curl http://localhost:8084/api/v1/actuator/prometheus
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8084/api/v1/audit-logs?page=0&size=50"
