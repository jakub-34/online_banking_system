# Audit Service

It is responsible for centralizing audit logs and automatically detecting suspicious activities using a built-in Alert Engine, and generating statistical reports.

## Features
* **Audit Logging:** Stores records of actions performed on various entities.
* **Alert Engine:** Automatically analyzes incoming logs to detect anomalies:
  * *High Velocity Rule:* Triggers a HIGH severity alert if more than 3 actions occur on the same entity within 1 minute.
  * *Night-time Activity Rule:* Triggers a LOW severity alert if an action occurs between 00:00 and 05:00.
* **Statistical Reports:** Aggregates data to calculate transaction volumes, peak usage hours, and account activity.

## API Integration

To integrate your microservice with Audit Service, send a `POST` request to `/api/v1/audit-logs` for every significant business action. 
*Note: The API consumes JSON in `snake_case` format.*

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