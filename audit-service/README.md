# Audit Service

It is responsible for centralizing audit logs and automatically detecting suspicious activities using a built-in Alert Engine.

## Features
* **Audit Logging:** Stores records of actions performed on various entities.
* **Alert Engine:** Automatically analyzes incoming logs to detect anomalies:
  * *High Velocity Rule:* Triggers a HIGH severity alert if more than 3 actions occur on the same entity within 1 minute.
  * *Night-time Activity Rule:* Triggers a LOW severity alert if an action occurs between 00:00 and 05:00.

## API Integration

To integrate your microservice with Audit Service, send a POST request for every significant business action.

### `POST /audit-logs`

**Request Body Example:**
```json
{
  "entityType": "BANK_ACCOUNT",
  "entityId": 123,
  "action": "CREATE",
  "performedBy": "system",
  "details": "Account created successfully"
}