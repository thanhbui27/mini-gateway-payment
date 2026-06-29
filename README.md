# Mini Payment Gateway & Digital Wallet System

A simulated payment gateway and digital wallet backend built with **Java 21 + Spring Boot 3**. It is
modelled on how a real payment backend works — users, wallets, peer-to-peer transfers, merchant
payments, refunds, a double-entry transaction ledger, idempotency keys, webhook delivery with retry,
audit logging, JWT security and admin dashboards. No real money is involved.

> Built as a portfolio / CV project to demonstrate production-style backend design.

---

## Main features

- **Auth** – register, login, refresh token, JWT auth, role-based access (`USER`, `MERCHANT`, `ADMIN`), BCrypt password hashing.
- **Wallet** – every user gets a default wallet; top-up and withdraw with strict balance rules.
- **Transfer** – peer-to-peer transfer with double-entry ledger (sender `DEBIT`, receiver `CREDIT`).
- **Payment gateway** – merchants create payments for orders; users pay from their wallet; cancel pending payments.
- **Refund** – full and partial refunds, automatic status transitions (`REFUNDED` / `PARTIALLY_REFUNDED`).
- **Transaction ledger** – `WalletTransaction` + immutable `LedgerEntry` rows with balance-before / balance-after.
- **Idempotency keys** – safe retries for top-up, withdraw, transfer, pay and refund via the `Idempotency-Key` header.
- **Webhooks** – webhook events on payment success/failure/refund, delivered with exponential backoff and a scheduled retry job (max 5 attempts).
- **Audit log** – records important actions (register, login, top-up, withdraw, transfer, payment, refund, webhook).
- **Admin APIs** – system overview, plus listings for users, transactions, payments, webhooks and audit logs.
- **Cross-cutting** – global exception handler, standard API response envelope, validation, pagination, JPA auditing, BigDecimal money, Swagger.

---

## Tech stack

| Area            | Technology                                  |
|-----------------|---------------------------------------------|
| Language        | Java 21                                     |
| Framework       | Spring Boot 3.3                             |
| Security        | Spring Security + JWT (jjwt)                |
| Persistence     | Spring Data JPA / Hibernate                 |
| Database        | PostgreSQL                                  |
| Cache           | Redis                                       |
| API docs        | springdoc-openapi (Swagger UI)             |
| Build           | Maven                                       |
| Boilerplate     | Lombok                                      |
| Tests           | JUnit 5, Mockito, Testcontainers            |
| Container       | Docker / Docker Compose                     |

---

## Architecture

Clean layered architecture, organised by feature module. Each module contains its own
`controller / service / repository / entity / dto / mapper`.

```
src/main/java/com/example/payment
├── auth          # register / login / refresh, JWT issuing
├── user          # user profile
├── wallet        # wallet + top-up / withdraw
├── transaction   # wallet transactions + transfer
├── ledger        # double-entry ledger engine
├── payment       # payment gateway (create / pay / cancel)
├── refund        # full & partial refunds
├── merchant      # merchant profile
├── webhook       # webhook events + retry scheduler
├── audit         # audit logging
├── admin         # admin dashboards / listings
└── common
    ├── config        # security, OpenAPI, beans
    ├── entity        # BaseEntity (JPA auditing)
    ├── exception     # error codes + global handler
    ├── idempotency   # idempotency key store + guard
    ├── response      # ApiResponse / PageResponse
    ├── security      # JWT service, filter, principal
    └── util          # money & code helpers
```

### Money engine (the important bit)

All balance changes go through `LedgerService`, which is the only place wallet balances are mutated.
Every mutation:

1. Loads the wallet with a **pessimistic write lock** (`SELECT ... FOR UPDATE`).
2. Computes `balanceBefore` / `balanceAfter`.
3. Writes a `LedgerEntry` (`DEBIT` or `CREDIT`).

Operations that move money between two wallets (transfer, payment, refund) create **one
`WalletTransaction`** and **two ledger entries** in a single `@Transactional` boundary, so they
either fully commit or fully roll back. Wallets are always locked in a deterministic order
(lowest `userId` first) to avoid deadlocks.

---

## Database design (core tables)

| Table                | Purpose                                                            |
|----------------------|--------------------------------------------------------------------|
| `users`              | Accounts and roles                                                 |
| `wallets`            | One per user; available / pending / frozen balances (BigDecimal)   |
| `wallet_transactions`| High-level money movements (TOP_UP, WITHDRAW, TRANSFER, PAYMENT, REFUND) |
| `ledger_entries`     | Double-entry lines with balance-before / balance-after            |
| `merchants`          | Merchant profile linked to a user                                  |
| `payments`           | Payment requests with full status lifecycle                        |
| `refunds`            | Refund records (supports partial)                                  |
| `webhook_events`     | Outbound webhook deliveries with retry metadata                    |
| `idempotency_keys`   | Cached responses keyed by (user, key, endpoint)                    |
| `audit_logs`         | Audit trail of important actions                                   |

---

## How to run

> For a detailed build & run guide (including troubleshooting), see [BUILD.md](BUILD.md).

### Prerequisites

- **JDK 21**
- **Maven 3.9+**
- **Docker Desktop** (for PostgreSQL + Redis, or to run the full stack)

Check your setup:

```bash
java -version
mvn -version
docker --version
```

> If `docker` is *not recognized*, Docker Desktop is not installed or not started.
> Install it from https://www.docker.com/products/docker-desktop, start it, then open a **new** terminal so the PATH is refreshed.

### Option A — Docker Compose (app + postgres + redis)

Runs everything together:

```bash
docker compose up --build
```

The API will be available at `http://localhost:8080`. Stop with `docker compose down` (add `-v` to also drop the DB volume).

### Option B — Run app locally, infra in Docker (recommended for dev)

1. Start PostgreSQL + Redis:

   ```bash
   docker compose up -d postgres redis
   ```

2. Run the application:

   ```bash
   mvn spring-boot:run
   ```

   Or run the built JAR:

   ```bash
   mvn clean package -DskipTests
   java -jar target/mini-payment-gateway-0.0.1-SNAPSHOT.jar
   ```

### Option C — Use a locally installed PostgreSQL/Redis

Create the database/user to match the defaults, then run `mvn spring-boot:run`:

```sql
CREATE DATABASE payment_db;
CREATE USER payment WITH PASSWORD 'payment';
GRANT ALL PRIVILEGES ON DATABASE payment_db TO payment;
```

### Environment variables

Defaults are shown in `application.yml`:

```
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/payment_db
SPRING_DATASOURCE_USERNAME=payment
SPRING_DATASOURCE_PASSWORD=payment
SPRING_DATA_REDIS_HOST=localhost
APP_JWT_SECRET=<at least 32 characters>
```

### Swagger UI

```
http://localhost:8080/swagger-ui.html
```

Authenticate by calling `/api/auth/login`, then click **Authorize** and paste the `accessToken`.

### Troubleshooting

- **`Connection to localhost:5432 refused`** — PostgreSQL isn't running. Start it first: `docker compose up -d postgres redis`.
- **`docker: command not found` / `not recognized`** — Docker Desktop isn't installed or started. Open Docker Desktop, wait until it's running, then open a new terminal.
- **Wrong Java version** — this project requires Java 21. Verify with `java -version` and point `JAVA_HOME` to a JDK 21 if needed.

---

## API flow example

```bash
# 1. Register a user (gets a default wallet)
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"secret123","fullName":"Alice"}'

# 2. Top-up the wallet (idempotent)
curl -X POST http://localhost:8080/api/wallets/top-up \
  -H 'Authorization: Bearer <accessToken>' \
  -H 'Idempotency-Key: topup-001' \
  -H 'Content-Type: application/json' \
  -d '{"amount":100000,"description":"initial funds"}'

# 3. Transfer to another user
curl -X POST http://localhost:8080/api/transfers \
  -H 'Authorization: Bearer <accessToken>' \
  -H 'Idempotency-Key: transfer-001' \
  -H 'Content-Type: application/json' \
  -d '{"receiverId":2,"amount":25000,"description":"Coffee money"}'
```

### Example response envelope

```json
{
  "success": true,
  "message": "Top-up successful",
  "data": {
    "transactionCode": "TX-XXXX-YYYYYY",
    "type": "TOP_UP",
    "amount": 100000.00,
    "status": "SUCCESS"
  },
  "timestamp": "2026-06-29T12:00:00Z"
}
```

### Payment flow

```
MERCHANT  POST /api/merchant/profile        -> create merchant profile (returns apiKey)
MERCHANT  POST /api/merchant/payments       -> create payment (status PENDING)
USER      POST /api/payments/{code}/pay     -> pay from wallet (status SUCCESS, webhook queued)
MERCHANT  POST /api/payments/{code}/refund  -> partial/full refund (status PARTIALLY_REFUNDED/REFUNDED)
```

---

## Testing

```bash
mvn test
```

- **Unit tests** cover the money logic (top-up, withdraw with insufficient balance, transfer success/failure, ledger entries, refund partial/full, idempotency replay).
- **Integration tests** use **Testcontainers** to spin up a real PostgreSQL instance and exercise the full register → login → wallet flow.

---

## Future improvements

- Move balances to a pending/settled two-phase model for card-style authorizations.
- Real message queue (Kafka/RabbitMQ) for webhook delivery instead of a DB-polling scheduler.
- Outbox pattern for transactional webhook publishing.
- Rate limiting and API-key auth for merchant server-to-server calls.
- Multi-currency support with FX conversion.
- Flyway/Liquibase migrations instead of `ddl-auto`.

---

## CV bullet points

- Designed and built a **payment gateway & digital wallet backend** in Java 21 / Spring Boot 3 with a **double-entry ledger**, ensuring every balance change is atomic and fully auditable.
- Implemented **idempotency-key handling** to make money-moving endpoints safe against duplicate requests and client retries.
- Built a **webhook delivery system** with exponential-backoff retries driven by a scheduled job, plus an audit-log trail of all critical actions.
- Secured the API with **JWT authentication and role-based authorization** (USER / MERCHANT / ADMIN) and BCrypt password hashing.
- Wrote **unit and Testcontainers-based integration tests**, containerised the stack with **Docker Compose** (app + PostgreSQL + Redis), and documented the API with **Swagger/OpenAPI**.
```
