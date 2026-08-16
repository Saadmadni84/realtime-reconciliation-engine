# Real-Time Event Reconciliation Engine for Distributed Financial Transactions

A deterministic, high-throughput backend service built with **Spring Boot** and **PostgreSQL** that ingests financial transaction events from multiple sources, detects duplicates, resolves out-of-order/conflicting events deterministically, and maintains a strict audit log.

---

## 1. Project Overview

In distributed financial processing systems, events from payment gateways, partner banks, and mobile apps often arrive out-of-order, duplicated, or with conflicting values (e.g., amount or status discrepancies).

This engine guarantees that **the exact same set of events always yields the exact same final transaction state and audit trail**, regardless of event arrival order or network delays.

---

## 2. Architecture

```
Client / HTTP / CLI
       │
       ▼
[ Controller ]  (POST /events, POST /replay, GET /transactions, GET /audit)
       │
       ▼
[ Reconciliation Service ]  (Idempotency check, transactional flow, state persistence)
       │
       ▼
[ Deterministic Engine ]  (Rule-based evaluation: Timestamp > Source Reliability > Status > Sequence)
       │
       ▼
[ Repositories / Data Layer ]  (Spring Data JPA)
       │
       ▼
[ PostgreSQL Database ]  (transaction_events, transactions, audit_logs)
```

---

## 3. Technology Stack

- **Java 21**
- **Spring Boot 3.2.3** (Spring Web, Spring Data JPA, Validation)
- **PostgreSQL** (Primary database)
- **H2 Database** (In-memory testing profile)
- **Maven** (Build and dependency management)
- **Bash CLI** (Replay script runner)

---

## 4. Database Setup

The database schema uses three main tables:

### Table: `transaction_events`
- `id` (BIGINT PRIMARY KEY AUTO_INCREMENT)
- `transaction_id` (VARCHAR NOT NULL, INDEXED)
- `source` (VARCHAR NOT NULL)
- `event_timestamp` (TIMESTAMP WITH TIME ZONE NOT NULL)
- `amount` (NUMERIC(19, 4) NOT NULL)
- `status` (VARCHAR NOT NULL)
- `sequence_number` (BIGINT NOT NULL)
- `created_at` (TIMESTAMP WITH TIME ZONE NOT NULL)
- **Unique Constraint:** `(transaction_id, sequence_number)`

### Table: `transactions`
- `transaction_id` (VARCHAR PRIMARY KEY)
- `current_amount` (NUMERIC(19, 4) NOT NULL)
- `current_status` (VARCHAR NOT NULL)
- `current_source` (VARCHAR NOT NULL)
- `current_event_timestamp` (TIMESTAMP WITH TIME ZONE NOT NULL)
- `state` (VARCHAR NOT NULL — `PENDING`, `CONFIRMED`, `RECONCILED`, `CONFLICTED`)
- `updated_at` (TIMESTAMP WITH TIME ZONE NOT NULL)

### Table: `audit_logs`
- `id` (BIGINT PRIMARY KEY AUTO_INCREMENT)
- `transaction_id` (VARCHAR NOT NULL, INDEXED)
- `event_timestamp` (TIMESTAMP WITH TIME ZONE NOT NULL)
- `source` (VARCHAR NOT NULL)
- `amount` (NUMERIC(19, 4) NOT NULL)
- `status` (VARCHAR NOT NULL)
- `decision` (VARCHAR NOT NULL — `ACCEPTED` or `REJECTED`)
- `reason` (VARCHAR NOT NULL)
- `created_at` (TIMESTAMP WITH TIME ZONE NOT NULL)

---

## 5. Configuration

Source reliability levels are configurable in `src/main/resources/application.yml`:

```yaml
reconciliation:
  source-reliability:
    PAYMENT_GATEWAY: 100
    PARTNER_BANK: 80
    MOBILE_APP: 60
```

Sensible defaults are provided if configuration values are omitted.

---

## 6. Conflict Resolution Rules

For events belonging to the same transaction, winner precedence is evaluated deterministically in order:

1. **RULE 1 (Timestamp):** Prefer event with the latest `event_timestamp`.
2. **RULE 2 (Source Reliability):** If timestamps are equal, prefer the source with higher configured reliability (`PAYMENT_GATEWAY` [100] > `PARTNER_BANK` [80] > `MOBILE_APP` [60]).
3. **RULE 3 (Status Preference):** If timestamp and source reliability are equal, prefer status = `confirmed` over `pending`.
4. **RULE 4 (Tie-Breaker):** If all above criteria match, use a deterministic tie-breaker (higher `sequence_number`).

---

## 7. Duplicate & Idempotency Behavior

- A duplicate is defined as an event with the **same `transactionId` + same `sequenceNumber`**.
- Duplicates trigger HTTP **409 Conflict**.
- Duplicate events **do not modify transaction state**, **do not create new event records**, and **do not create additional state-changing side effects**.
- Database-level unique constraint `(transaction_id, sequence_number)` acts as secondary safety protection.

---

## 8. How to Build & Run

### Prerequisites
- Java 21
- PostgreSQL running locally (Database name: `reconciliation_db`)

### Build
```bash
mvn clean package
```

### Run Tests
```bash
mvn test
```

### Run Application
```bash
java -jar target/realtime-reconciliation-engine-1.0.0.jar
```

The application starts on `http://localhost:8080`.

---

## 9. API Reference

### 1. Ingest Event: `POST /events`

#### Request:
```json
{
  "transactionId": "TX1001",
  "source": "PAYMENT_GATEWAY",
  "timestamp": "2026-08-16T12:30:00Z",
  "amount": 1500.00,
  "status": "pending",
  "sequenceNumber": 1
}
```

#### Response (200 OK):
```json
{
  "transactionId": "TX1001",
  "decision": "ACCEPTED",
  "state": "PENDING",
  "reason": "Initial transaction event"
}
```

#### Duplicate Event Response (409 Conflict):
```json
{
  "error": "DUPLICATE_EVENT",
  "message": "Duplicate event detected for transactionId 'TX1001' and sequenceNumber '1'",
  "transactionId": "TX1001",
  "sequenceNumber": 1,
  "timestamp": "2026-08-16T12:30:05.123456Z"
}
```

---

### 2. Replay Fixture: `POST /replay`

#### Request:
```json
{
  "events": [
    {
      "transactionId": "TX_REPLAY_1008",
      "source": "MOBILE_APP",
      "timestamp": "2026-08-16T12:00:00Z",
      "amount": 900.00,
      "status": "pending",
      "sequenceNumber": 1
    },
    {
      "transactionId": "TX_REPLAY_1008",
      "source": "PAYMENT_GATEWAY",
      "timestamp": "2026-08-16T12:02:00Z",
      "amount": 900.00,
      "status": "confirmed",
      "sequenceNumber": 2
    }
  ]
}
```

---

## 10. CLI Replay Tool

Use `./replay.sh` to run replay scenarios directly against a running server:

```bash
# Run default replay scenario
./replay.sh

# Run specific fixture file
./replay.sh fixtures/3_amount-conflict.json
```

---

## 11. Fixtures Overview

Located in `fixtures/`:

1. `1_normal-event.json` — Standard sequential payment flow.
2. `2_duplicate-event.json` — Duplicate sequence number detection (returns 409).
3. `3_amount-conflict.json` — Conflicting transaction amounts.
4. `4_status-conflict.json` — Conflicting status values (pending vs confirmed).
5. `5_late-event.json` — Out-of-order arrival (newer event arrives before older event).
6. `6_timestamp-tie.json` — Identical timestamp resolved by source reliability score.
7. `7_confirmed-tie.json` — Identical timestamp and reliability resolved by `confirmed` status.
8. `8_replay-scenario.json` — Multi-event sequence demonstrating deterministic replay.

---

## 12. Edge Cases Tested

The automated test suite (`ReconciliationEngineApplicationTests.java`) covers:
1. Valid event ingestion
2. Malformed request validation (400)
3. Duplicate event detection (409)
4. Duplicate state idempotency
5. Amount conflict resolution
6. Status conflict resolution
7. Latest timestamp priority
8. Source reliability priority on timestamp tie
9. Confirmed status priority
10. Out-of-order / late event rejection & handling
11. Deterministic replay execution
12. Audit log creation & preservation

---

## 13. Determinism Explanation

`same input events + same source reliability configuration = same final transaction state and audit log decisions.`

Event arrival order has **zero impact** on the final state of the transaction. Because the reconciliation engine evaluates all received events for a transaction using a total order comparator (Timestamp > Reliability > Status > Sequence Number), late-arriving events are correctly placed into historical context without corrupting state.
