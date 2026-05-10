"""
Showcase scenario for the PA165 banking system.

Five user behaviours:
  - Onboarder:        creates customers (high write rate). Drives `account_customers_created`.
  - DailyUser:        reads customers, opens accounts, performs credit/debit cycles.
  - CurrencyExplorer: looks up exchange rates and converts amounts. Drives
                      `currency_conversions_performed`.
  - Trader:           deposits, withdraws, and transfers via transaction-service.
                      Drives `transaction_deposits_total`, `transaction_withdrawals_total`,
                      `transaction_transfers_total`.
  - Auditor:          polls the audit-service for logs.

The OAuth2 access token is read from the BANKING_TOKEN env var. Obtain a token
via the seminar OAuth2 client (client_id=d57b3a8f-...; scopes test_read test_write)
and export it before running:

    export BANKING_TOKEN=eyJ...
    locust -f showcase/locustfile.py --headless -u 30 -r 5 -t 2m

Do NOT pass `--host` on the CLI: it overrides the per-class `host` attribute
and would funnel every request to one port (typically :8081, account-service).
As a defensive fallback, every task here also targets an absolute URL
(`f"{TRANSACTION_HOST}/api/v1/..."` etc.) so accidental `--host` use does not
misroute Trader/Auditor traffic.

While the run is in progress, watch the Grafana dashboard at
http://localhost:3000/d/banking-overview to see the rates climb.

Expected outcome with -u 30 over 2 minutes:
  * /customers POST p95 < 250 ms
  * Several hundred new customers and accounts in the seed DB
  * currency_conversions_performed counter climbs in Grafana
  * transaction-service deposit/withdraw/transfer rates climb during the run
  * Audit log count climbs steadily as account-service and transaction-service
    forward events
  * No 5xx responses; 401/403 indicate a missing/insufficient token
"""

import os
import random
import string
from typing import Any

import requests as _requests
from locust import HttpUser, between, events, task

ACCOUNT_HOST = os.environ.get("ACCOUNT_HOST", "http://localhost:8081")
TRANSACTION_HOST = os.environ.get("TRANSACTION_HOST", "http://localhost:8082")
AUDIT_HOST = os.environ.get("AUDIT_HOST", "http://localhost:8084")
CURRENCY_HOST = os.environ.get("CURRENCY_HOST", "http://localhost:8083")
TOKEN = os.environ.get("BANKING_TOKEN", "")

SEEDED_ACTIVE_ACCOUNT_IDS = [1, 2, 3]

CZECH_FIRST_NAMES = ["Adam", "Eva", "Martin", "Petra", "Tomas", "Lucia", "Jan", "Hana", "Pavel", "Klara"]
CZECH_LAST_NAMES = ["Novak", "Svoboda", "Horak", "Kovac", "Dvorak", "Polak", "Mares", "Vesely", "Bartos", "Cerny"]


def auth_headers() -> dict[str, str]:
    if not TOKEN:
        raise RuntimeError(
            "BANKING_TOKEN env var is empty. Obtain a JWT from the seminar OAuth2 "
            "client (scopes: test_read test_write) and export it before running locust."
        )
    return {"Authorization": f"Bearer {TOKEN}"}


def random_customer_payload() -> dict[str, Any]:
    suffix = "".join(random.choices(string.ascii_lowercase + string.digits, k=6))
    return {
        "first_name": random.choice(CZECH_FIRST_NAMES),
        "last_name": random.choice(CZECH_LAST_NAMES),
        "email": f"user.{suffix}@example.cz",
        "preferred_currency": random.choice(["CZK", "EUR"]),
    }


def _seed_services() -> None:
    """Call /admin/seed on every service so the baseline data is always present."""
    headers = auth_headers()
    services = {
        "account-service":     f"{ACCOUNT_HOST}/api/v1/admin/seed",
        "transaction-service": f"{TRANSACTION_HOST}/api/v1/admin/seed",
        "currency-service":    f"{CURRENCY_HOST}/api/v1/admin/seed",
        "audit-service":       f"{AUDIT_HOST}/api/v1/admin/seed",
    }
    for name, url in services.items():
        try:
            resp = _requests.post(url, headers=headers, timeout=15)
            if resp.status_code in (200, 204):
                print(f"[seed] {name} OK")
            else:
                print(f"[seed] {name} WARNING: HTTP {resp.status_code}")
        except Exception as exc:
            print(f"[seed] {name} ERROR: {exc}")


@events.test_start.add_listener
def on_test_start(environment, **kwargs):
    if not TOKEN:
        environment.runner.quit()
        raise RuntimeError("BANKING_TOKEN must be set; aborting locust run.")
    _seed_services()


class Onboarder(HttpUser):
    """Heavy write workload: creates customers and accounts."""
    weight = 1
    wait_time = between(0.5, 1.5)
    host = ACCOUNT_HOST

    @task
    def create_customer(self):
        with self.client.post(
            f"{ACCOUNT_HOST}/api/v1/customers",
            json=random_customer_payload(),
            headers=auth_headers(),
            catch_response=True,
            name="POST /customers",
        ) as response:
            if response.status_code not in (200, 201):
                response.failure(f"unexpected status {response.status_code}")


class DailyUser(HttpUser):
    """Mixed read/write: browse customers, open accounts, credit and debit."""
    weight = 3
    wait_time = between(1, 3)
    host = ACCOUNT_HOST
    customer_ids: list[int] = []

    @task(3)
    def list_customers(self):
        with self.client.get(
            f"{ACCOUNT_HOST}/api/v1/customers",
            headers=auth_headers(),
            catch_response=True,
            name="GET /customers",
        ) as response:
            if response.status_code == 200:
                ids = [c.get("id") for c in response.json() if isinstance(c, dict) and c.get("id")]
                if ids:
                    DailyUser.customer_ids = ids[:50]
            elif response.status_code not in (200, 304):
                response.failure(f"unexpected status {response.status_code}")

    @task(2)
    def open_account(self):
        if not DailyUser.customer_ids:
            return
        payload = {
            "customer_id": random.choice(DailyUser.customer_ids),
            "currency_code": random.choice(["CZK", "EUR", "USD"]),
        }
        self.client.post(
            f"{ACCOUNT_HOST}/api/v1/accounts",
            json=payload,
            headers=auth_headers(),
            name="POST /accounts",
        )

    @task(4)
    def credit_then_debit(self):
        if not DailyUser.customer_ids:
            return
        customer_id = random.choice(DailyUser.customer_ids)
        accounts_response = self.client.get(
            f"{ACCOUNT_HOST}/api/v1/accounts?customerId={customer_id}",
            headers=auth_headers(),
            name="GET /accounts?customerId",
        )
        if accounts_response.status_code != 200:
            return
        accounts = accounts_response.json()
        active = [a for a in accounts if a.get("status") == "ACTIVE"]
        if not active:
            return
        account = random.choice(active)
        amount = round(random.uniform(10, 500), 2)
        self.client.put(
            f"{ACCOUNT_HOST}/api/v1/accounts/{account['id']}/credit",
            json={"amount": amount},
            headers=auth_headers(),
            name="PUT /accounts/{id}/credit",
        )
        self.client.put(
            f"{ACCOUNT_HOST}/api/v1/accounts/{account['id']}/debit",
            json={"amount": round(amount / 2, 2)},
            headers=auth_headers(),
            name="PUT /accounts/{id}/debit",
        )


class CurrencyExplorer(HttpUser):
    """Exchange rate lookups and currency conversions. Drives currency_conversions_performed."""
    weight = 2
    wait_time = between(1, 3)
    host = CURRENCY_HOST

    PAIRS = [
        ("EUR", "CZK"), ("CZK", "EUR"),
        ("EUR", "USD"), ("USD", "EUR"),
        ("GBP", "EUR"), ("EUR", "GBP"),
        ("CHF", "EUR"), ("EUR", "CHF"),
    ]

    @task(3)
    def get_exchange_rate(self):
        from_code, to_code = random.choice(self.PAIRS)
        self.client.get(
            f"/api/v1/exchange-rates?from={from_code}&to={to_code}",
            headers=auth_headers(),
            name="GET /exchange-rates?from=&to=",
        )

    @task(3)
    def convert_amount(self):
        from_code, to_code = random.choice(self.PAIRS)
        amount = round(random.uniform(100, 10000), 2)
        self.client.post(
            "/api/v1/exchange-rates/convert",
            json={
                "from_currency_code": from_code,
                "to_currency_code": to_code,
                "amount": amount,
            },
            headers=auth_headers(),
            name="POST /exchange-rates/convert",
        )

    @task(1)
    def list_all_rates(self):
        self.client.get(
            "/api/v1/exchange-rates",
            headers=auth_headers(),
            name="GET /exchange-rates",
        )


class Trader(HttpUser):
    """Drives transaction-service: deposits, withdrawals, transfers."""
    weight = 2
    wait_time = between(1, 2)
    host = TRANSACTION_HOST

    @task(4)
    def deposit(self):
        account_id = random.choice(SEEDED_ACTIVE_ACCOUNT_IDS)
        self.client.post(
            f"{TRANSACTION_HOST}/api/v1/transactions/deposit",
            json={"account_id": account_id, "amount": round(random.uniform(50, 1000), 2)},
            headers=auth_headers(),
            name="POST /transactions/deposit",
        )

    @task(2)
    def withdraw(self):
        account_id = random.choice(SEEDED_ACTIVE_ACCOUNT_IDS)
        self.client.post(
            f"{TRANSACTION_HOST}/api/v1/transactions/withdraw",
            json={"account_id": account_id, "amount": round(random.uniform(5, 100), 2)},
            headers=auth_headers(),
            name="POST /transactions/withdraw",
        )

    @task(3)
    def transfer(self):
        source_id, dest_id = random.sample(SEEDED_ACTIVE_ACCOUNT_IDS, 2)
        self.client.post(
            f"{TRANSACTION_HOST}/api/v1/transactions/transfer",
            json={
                "source_account_id": source_id,
                "destination_account_id": dest_id,
                "amount": round(random.uniform(10, 200), 2),
            },
            headers=auth_headers(),
            name="POST /transactions/transfer",
        )

    @task(2)
    def list_transactions_for_account(self):
        account_id = random.choice(SEEDED_ACTIVE_ACCOUNT_IDS)
        self.client.get(
            f"{TRANSACTION_HOST}/api/v1/transactions/account/{account_id}",
            headers=auth_headers(),
            name="GET /transactions/account/{id}",
        )


class Auditor(HttpUser):
    """Read-only audit log polling against audit-service."""
    weight = 1
    wait_time = between(2, 5)
    host = AUDIT_HOST

    @task
    def poll_audit_logs(self):
        self.client.get(
            f"{AUDIT_HOST}/api/v1/audit-logs?page=0&size=50",
            headers=auth_headers(),
            name="GET /audit-logs?page",
        )
