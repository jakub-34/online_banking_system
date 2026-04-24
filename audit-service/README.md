# Audit Service

It is responsible for centralizing audit logs and automatically detecting suspicious activities using a built-in Alert Engine, and generating statistical reports.

## Features
* **Audit Logging:** Stores records of actions performed on various entities.
* **Alert Engine:** Automatically analyzes incoming logs to detect anomalies:
  * *High Velocity Rule:* Triggers a HIGH severity alert if more than 3 actions occur on the same entity within 1 minute.
  * *Night-time Activity Rule:* Triggers a LOW severity alert if an action occurs between 00:00 and 05:00.
* **Statistical Reports:** Aggregates data to calculate transaction volumes, peak usage hours, and account activity.
* **Asynchronous Processing:** Utilizes Apache ActiveMQ Artemis for resilient, non-blocking log ingestion.
* **Data Persistence:** Backed by a relational database using Spring Data JPA (currently configured for H2 in-memory).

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

## REST API Endpoints

The service exposes the following endpoints. The default context path is `/api/v1`.

### Audit Logs (`/audit-logs`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/audit-logs` | Creates a new audit log synchronously.
| `GET`  | `/audit-logs` | Retrieves a basic list of all recorded audit logs in the system. |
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

## Running with Docker
This service is fully containerized and linked to the shared `docker-compose.yml` in the project's root directory, which also handles starting the asynchronous ActiveMQ Artemis broker.

To run the service, navigate to the root directory of the entire project and execute the following command:
`docker-compose up --build`
The service will then be running on port `8084`.