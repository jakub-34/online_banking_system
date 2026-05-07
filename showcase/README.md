# Showcase scenario — banking system load demonstration

This Locust scenario simulates three concurrent user populations against the
banking microservices to demonstrate end-to-end behaviour and produce live
metrics for the Grafana dashboard at `http://localhost:3000/d/banking-overview`.

## What it shows

| User class | Weight | Behaviour |
|---|---|---|
| `Onboarder` | 1 | Creates new customers (POST `/customers`). Drives `account_customers_created` and triggers JMS audit events. |
| `DailyUser` | 3 | Lists customers, opens accounts, performs credit/debit cycles. Drives request latency, balance churn, and per-customer account volume. |
| `Auditor` | 1 | Polls `/audit-logs` on the audit-service, validating cross-service end-to-end propagation of audit events. |

## Pre-requisites

- The full stack is running: `docker compose up`. Wait until Prometheus
  (`http://localhost:9090/targets`) shows all four services UP.
- An OAuth2 access token from the security seminar's authorization server,
  carrying both `test_read` and `test_write` scopes. The seminar client_id
  is `d57b3a8f-156e-46de-9f27-39c4daee05e1`.
- Python 3.10+ and Locust:
  ```bash
  pip install locust
  ```

## Running

```bash
export BANKING_TOKEN=eyJhbGciOi...   # seminar JWT with test_read + test_write
locust -f showcase/locustfile.py \
       --host http://localhost:8081 \
       --headless -u 30 -r 5 -t 2m
```

`-u 30` ramps up to 30 concurrent users at 5 users/sec for 2 minutes. While the
run is in progress, open the Grafana dashboard — you should see HTTP request
rate climb on every service, the `account_customers_current` and
`account_accounts_current` gauges grow, and `audit_logs_current` rise as audit
events are forwarded.

## Expected outcome

- POST `/customers` p95 latency stays below ~250 ms on a developer laptop.
- Several hundred new customers and accounts are created.
- Zero 5xx responses. 401 / 403 indicate a missing or insufficient-scope token.
- Audit log count climbs at roughly the same rate as account creation +
  credit/debit operations.

## Resetting state between runs

Use the admin endpoints (both protected by `test_write`):

```bash
curl -X POST   -H "Authorization: Bearer $BANKING_TOKEN" http://localhost:8081/api/v1/admin/seed
curl -X DELETE -H "Authorization: Bearer $BANKING_TOKEN" http://localhost:8081/api/v1/admin/data
```
