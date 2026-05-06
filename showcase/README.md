# Showcase scenario — banking system load demonstration

This Locust scenario simulates four concurrent user populations against the
banking microservices to demonstrate end-to-end behaviour and produce live
metrics for the Grafana dashboard at `http://localhost:3000/d/banking-overview`.

## What it shows

| User class | Weight | Behaviour |
|---|---|---|
| `Onboarder` | 1 | Creates new customers (POST `/customers`). Drives `account_customers_created` and triggers JMS audit events. |
| `DailyUser` | 3 | Lists customers, opens accounts, performs credit/debit cycles. Drives request latency, balance churn, and per-customer account volume. |
| `Trader` | 2 | Posts deposits, withdrawals, and transfers against transaction-service (which fans out to account-service via JMS). Drives `transaction_deposits_total`, `transaction_withdrawals_total`, `transaction_transfers_total`. |
| `Auditor` | 1 | Polls `/audit-logs` on the audit-service, validating cross-service end-to-end propagation of audit events. |

## Pre-requisites

- The full stack is running: `docker compose up`. Wait until Prometheus
  (`http://localhost:9090/targets`) shows account-service and
  transaction-service UP. currency-service and audit-service will appear
  DOWN until their M3 PRs merge — that's expected and the showcase still
  produces meaningful traffic on the two services that are M3-ready.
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
       --headless -u 30 -r 5 -t 2m
```

> **Do not pass `--host`.** Locust's `--host` CLI flag overrides the per-class
> `host` attribute and would funnel every Trader/Auditor request to whatever
> URL you pass (typically `:8081`, account-service). Each user class in this
> scenario already sets its own host (`ACCOUNT_HOST`/`TRANSACTION_HOST`/
> `AUDIT_HOST`), and each task uses absolute URLs as a belt-and-braces
> safeguard. To redirect a service (e.g. point at a remote stack), use env
> vars instead: `$env:TRANSACTION_HOST = "http://other-host:8082"` before
> launching locust.

`-u 30` ramps up to 30 concurrent users at 5 users/sec for 2 minutes. While the
run is in progress, open the Grafana dashboard — you should see HTTP request
rate climb on account-service and transaction-service, the
`account_customers_current` / `account_accounts_current` gauges grow, and the
transaction counters (`transaction_deposits_total`,
`transaction_withdrawals_total`, `transaction_transfers_total`) climb. Once
audit-service M3 lands, `audit_logs_current` will also rise as audit events
are forwarded.


## Expected outcome

- POST `/customers` p95 latency stays below ~250 ms on a developer laptop.
- Several hundred new customers and accounts are created.
- `Trader` posts hundreds of deposits / withdrawals / transfers against
  transaction-service; `transaction_*_total` counters grow steadily.
- Zero 5xx responses. 401 / 403 indicate a missing or insufficient-scope token.
- Once audit-service M3 lands, audit log count climbs at roughly the same
  rate as account-service mutations + transaction-service operations.

## Resetting state between runs

Each service exposes its own admin endpoints (all protected by `test_write`).
Reset the services you exercised — typically all of the ones below before a
clean re-run:

```bash
# account-service — customers + bank accounts
curl -X POST   -H "Authorization: Bearer $BANKING_TOKEN" http://localhost:8081/api/v1/admin/seed
curl -X DELETE -H "Authorization: Bearer $BANKING_TOKEN" http://localhost:8081/api/v1/admin/data

# transaction-service — transactions + scheduled payments
curl -X POST   -H "Authorization: Bearer $BANKING_TOKEN" http://localhost:8082/api/v1/admin/seed
curl -X DELETE -H "Authorization: Bearer $BANKING_TOKEN" http://localhost:8082/api/v1/admin/data
```

`POST /admin/seed` clears existing rows and re-inserts a small deterministic
baseline. `DELETE /admin/data` truncates everything. After a reset, wait one
Prometheus scrape (~12 s) for the gauges (`account_*_current`,
`transaction_*_current`) to reflect the new row counts.
