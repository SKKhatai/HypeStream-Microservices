# HypeStream — Event-Driven Sneaker Commerce Microservices

<div align="center">

![Java](https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.0-6DB33F?style=for-the-badge&logo=springboot)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2023.0.0-6DB33F?style=for-the-badge&logo=spring)
![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-7.5.0-231F20?style=for-the-badge&logo=apachekafka)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql)
![Redis](https://img.shields.io/badge/Redis-7.0-DC382D?style=for-the-badge&logo=redis)
![React](https://img.shields.io/badge/React-18-61DAFB?style=for-the-badge&logo=react)

**An event-driven sneaker release platform built with 6 Spring Boot microservices, a React + Vite storefront, Kafka choreography SAGA, optimistic locking, RS256 JWT edge security, Redis rate limiting, and Resilience4j circuit breakers.**

[Architecture](#-system-architecture) · [Workflows](#-core-workflows) · [Tech Stack](#-tech-stack) · [API Reference](#-key-api-endpoints) · [Local Setup](#-local-setup--running-guide) · [Engineering Decisions](#-engineering-decisions--challenges-solved)

</div>

---

## Overview & Key Capabilities

High-demand sneaker releases expose common distributed backend failure modes: overselling under concurrent checkouts, partial state between orders/inventory/payments, stale catalog reads, and cascading downstream outages.

HypeStream addresses these with:
- **Database-per-Service Isolation:** 4 separate MySQL 8.0 schemas (`hypestream_auth`, `hypestream_inventory`, `hypestream_orders`, `hypestream_payments`) fronted by Eureka discovery and Spring Cloud Gateway.
- **Choreographed Kafka SAGA + Compensation:** Asynchronous checkout over 3 Kafka topics (`order-placed`, `order-stock-status`, `payment-status`) with compensating stock rollback (`releaseStock`), scheduled stale `PENDING` cleanup (`OrderTimeoutSweeper`), and Dead Letter Topic (`.DLT`) recovery.
- **Concurrency & Idempotency:** JPA `@Version` optimistic locking with a 3-attempt retry loop in `OrderConsumer`, database-backed idempotency (`StockReservation` and unique `orderId` payment constraint), and Stripe `Idempotency-Key` support.
- **Edge Security & User Isolation:** RS256 JWT issuance + JWKS (`/.well-known/jwks.json`), persisted RSA signing keys (`auth.jwt.jwk-file` or `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`), gateway header anti-spoofing (`UserContextGatewayFilter`), role-based admin routes (`SCOPE_ADMIN`), and strict `userId` ownership checks across orders and payments.
- **Caching, Rate Limiting & Fault Tolerance:** Redis cache-aside (`@Cacheable` / `@CacheEvict`), per-IP Redis token-bucket rate limiting, Resilience4j circuit breakers with `/fallback/**` handlers, DTO request validation, and uniform `@RestControllerAdvice` error envelopes.

---

## System Architecture

![HypeStream System Architecture](./docs/architecture.jpg)

```mermaid
flowchart LR
    UI["React Storefront (:5173) / Bruno"] --> GW["API Gateway (:8080)"]
    GW <--> EUR["Eureka Server (:8761)"]

    GW --> AUTH["Auth Service (:8084)"]
    GW --> INV["Inventory Service (:8081)"]
    GW --> ORD["Order Service (:8082)"]
    GW --> PAY["Payment Service (:8083)"]

    GW <--> REDIS[("Redis (:6379) - Rate Limit & Cache")]
    INV <--> REDIS

    AUTH --> DB_AUTH[("MySQL: hypestream_auth")]
    INV --> DB_INV[("MySQL: hypestream_inventory")]
    ORD --> DB_ORD[("MySQL: hypestream_orders")]
    PAY --> DB_PAY[("MySQL: hypestream_payments")]

    ORD -. "Client Price Lookup" .-> INV

    ORD -- "order-placed" --> KAFKA["Apache Kafka (:9092)"]
    KAFKA -- "order-placed" --> INV
    INV -- "order-stock-status" --> KAFKA
    KAFKA -- "order-stock-status" --> ORD
    KAFKA -- "order-stock-status" --> PAY
    PAY -- "payment-status" --> KAFKA
    KAFKA -- "payment-status" --> ORD
    KAFKA -- "payment-status" --> INV
    PAY -. "Optional Sandbox" .-> STRIPE["Stripe API / Mock Gateway"]
```

### Component Responsibilities

| Component | Port | Responsibility |
| :--- | :--- | :--- |
| **`eureka-server`** | `8761` | Netflix Eureka service registry for dynamic service lookup (`lb://...`). |
| **`api-gateway`** | `8080` | Single entry point: RS256 JWT validation via JWKS, `UserContextGatewayFilter` header sanitization, Redis per-IP rate limiting, Resilience4j circuit breakers, CORS. |
| **`auth-service`** | `8084` | Registration/login (`BCrypt`), persisted RS256 RSA key management, JWKS endpoint (`/.well-known/jwks.json`), seeded `ADMIN` account (`AdminSeeder`). |
| **`inventory-service`** | `8081` | Product catalog (`ProductRequest`/`ProductResponse` DTOs), multi-brand seeder, Redis cache-aside, `@Version` stock reservation, compensating stock release. |
| **`order-service`** | `8082` | Order creation with live price verification (`InventoryClient`), ownership enforcement, Kafka SAGA listeners, `.DLT` error recovery, `OrderTimeoutSweeper`. |
| **`payment-service`** | `8083` | Idempotent payment processing (`StripePaymentGateway` / `MockPaymentGateway`), `userId`-scoped receipt queries. |
| **`hypestream-ui`** | `5173` | React + Vite sneaker storefront with catalog search/brand filters, size/color selection, live SAGA order polling, order history, and admin drop manager. |

---

## Core Workflows

### 1. Happy-Path Checkout SAGA

```mermaid
sequenceDiagram
    actor User
    participant GW as "API Gateway (:8080)"
    participant ORD as "Order Service (:8082)"
    participant INV as "Inventory Service (:8081)"
    participant K as "Kafka (:9092)"
    participant PAY as "Payment Service (:8083)"

    User->>GW: "POST /api/v1/orders (Bearer JWT)"
    GW->>GW: "Validate JWT, Rate Limit, Inject X-User-Id"
    GW->>ORD: "Forward POST /api/v1/orders"
    ORD->>INV: "GET /api/v1/products/id/{id} (Live Price)"
    INV-->>ORD: "ProductSnapshot (price, stock)"
    ORD->>ORD: "Save PENDING Order in MySQL"
    ORD->>K: "Publish order-placed (orderId, userId, productId, qty, amount)"
    ORD-->>User: "201 Created (PENDING)"

    K->>INV: "Consume order-placed"
    INV->>INV: "Idempotent StockReservation + @Version Deduct + Cache Evict"
    INV->>K: "Publish order-stock-status (RESERVED)"

    K->>PAY: "Consume order-stock-status"
    PAY->>PAY: "Idempotent Charge (Stripe / Mock) & Save SUCCESS"
    PAY->>K: "Publish payment-status (SUCCESS)"

    K->>ORD: "Consume payment-status"
    ORD->>ORD: "Update Order -> CONFIRMED"
```

### 2. Failure, Compensation & Gateway Resilience

```mermaid
flowchart TD
    A["Order Placed (PENDING)"] --> B{"Stock Available & Optimistic Lock OK?"}
    B -- "No / Retries Exhausted" --> C["Publish order-stock-status: FAILED"]
    C --> D["Order Service -> CANCELLED"]

    B -- "Yes (RESERVED)" --> E{"Payment Charge Succeeds?"}
    E -- "Yes" --> F["Publish payment-status: SUCCESS -> Order CONFIRMED"]
    E -- "No (Declined / Invalid Amount)" --> G["Publish payment-status: FAILED"]
    G --> H["Inventory Service: releaseStock() + Evict Redis Cache"]
    G --> I["Order Service -> CANCELLED"]

    J["Stale PENDING > 5 min"] --> K["OrderTimeoutSweeper -> CANCELLED"]
    L["Downstream 5xx / Timeout (>3s)"] --> M["Gateway CircuitBreaker -> 503 FALLBACK"]
```

**Walkthrough:**
1. Every client request passes through `api-gateway`, which enforces Redis token-bucket limits, verifies RS256 JWTs via `auth-service` JWKS, strips any forged `X-User-*` headers, and forwards verified `X-User-Id` and `X-User-Role` claims.
2. `order-service` never trusts client-supplied totals; it fetches the current price from `inventory-service`, persists a `PENDING` order, and emits `order-placed`.
3. `inventory-service` checks `StockReservation` idempotently, deducts stock using JPA `@Version` (retrying up to 3 times on concurrent conflict), evicts the Redis `products` cache, and emits `order-stock-status`.
4. `payment-service` executes an idempotent charge (`StripePaymentGateway` when `STRIPE_API_KEY` is set, otherwise `MockPaymentGateway`) and emits `payment-status`.
5. If payment fails, `inventory-service` restores the reserved pairs via `releaseStock()` and `order-service` marks the order `CANCELLED`. If an event is lost or delayed past 5 minutes, `OrderTimeoutSweeper` cancels stale `PENDING` orders, while `KafkaErrorHandlerConfig` routes poison-pill messages to `.DLT` after 2 retries.

---

## Tech Stack

| Category | Technologies |
| :--- | :--- |
| **Language & Runtime** | Java 21, JavaScript (ES Modules), Node.js |
| **Backend Frameworks** | Spring Boot `3.2.0`, Spring Cloud Gateway, Spring Cloud Netflix Eureka (`2023.0.0`), Spring Data JPA, Lombok |
| **Frontend** | React `18.3`, Vite `6.0`, React Router `6`, TanStack Query `5`, CSS Modules |
| **Databases & Caching** | MySQL `8.0` (4 isolated schemas), Redis `7.0` (Spring Cache + Reactive Rate Limiter) |
| **Messaging & Async** | Apache Kafka (`confluentinc/cp-kafka:7.5.0`), ZooKeeper (`7.5.0`), Spring Kafka + `.DLT` |
| **Resilience & Security** | Resilience4j Circuit Breaker & TimeLimiter, Spring Security OAuth2 Resource Server (RS256 JWT/JWKS), BCrypt, `@RestControllerAdvice` |
| **Payments** | Stripe Java SDK `34.2.0` (`Idempotency-Key`), `MockPaymentGateway` |
| **DevOps & Testing** | Docker Compose, Gradle Multi-Project, JUnit 5, Mockito, MockMvc, Bruno API Collection |

---

## Key API Endpoints

All external requests route through `api-gateway` (`http://localhost:8080`).

| Method | Endpoint | Service | Auth / Notes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | `auth-service` | Public — registers customer (`USER`) and returns JWT. |
| `POST` | `/api/v1/auth/login` | `auth-service` | Public — authenticates credentials and returns JWT. |
| `GET` | `/.well-known/jwks.json` | `auth-service` | Internal/JWKS — exposes RSA public keys for JWT verification. |
| `GET` | `/api/v1/products` | `inventory-service` | Public — lists catalog (`ProductResponse`, Redis cached). |
| `GET` | `/api/v1/products/id/{id}` | `inventory-service` | Public — fetch product by numeric ID (Redis cached). |
| `GET` | `/api/v1/products/{sku}` | `inventory-service` | Public — fetch product by SKU (Redis cached). |
| `POST` | `/api/v1/products` | `inventory-service` | `ADMIN` only — creates validated product (`ProductRequest`). |
| `PUT` | `/api/v1/products/{id}` | `inventory-service` | `ADMIN` only — updates/restocks product and evicts cache. |
| `DELETE` | `/api/v1/products/{id}` | `inventory-service` | `ADMIN` only — deletes product and evicts cache. |
| `GET` | `/api/v1/orders` | `order-service` | Authenticated — lists caller's orders (`X-User-Id`), or all for `ADMIN`. |
| `GET` | `/api/v1/orders/{id}` | `order-service` | Authenticated — returns order if owner or `ADMIN` (`403` otherwise). |
| `POST` | `/api/v1/orders` | `order-service` | Authenticated — validates bounds (`1..10`), fetches live price, starts SAGA. |
| `GET` | `/api/v1/payments` | `payment-service` | Authenticated — lists caller's payments (`X-User-Id`), or all for `ADMIN`. |
| `GET` | `/api/v1/payments/order/{orderId}` | `payment-service` | Authenticated — returns payment receipt if owner or `ADMIN`. |
| `GET` | `/actuator/health`, `/actuator/circuitbreakers` | `api-gateway` | Gateway health and Resilience4j circuit breaker state. |

---

## Project Structure

```text
hypestream/
├── api-gateway/           # Spring Cloud Gateway, JWT/JWKS security, header filter, rate limiter, fallbacks (:8080)
├── auth-service/          # User auth, persisted RS256 RSA key management, JWKS, AdminSeeder (:8084)
├── eureka-server/         # Netflix Eureka service discovery (:8761)
├── inventory-service/     # Product DTOs/CRUD, Redis cache-aside, @Version stock reservation, seeder (:8081)
├── order-service/         # Order API, InventoryClient, Kafka SAGA consumers, .DLT, timeout sweeper (:8082)
├── payment-service/       # Idempotent Stripe/Mock payment processing, user-scoped receipt API (:8083)
├── hypestream-ui/         # React + Vite sneaker storefront (:5173)
├── bruno-collection/      # Ready-to-run Bruno API security & validation test suite
├── mysql-init/init.sql    # Creates the 4 isolated MySQL schemas
├── docker-compose.yml     # ZooKeeper, Kafka, MySQL 8.0, Redis 7.0
└── settings.gradle        # Multi-module Gradle configuration
```

---

## Local Setup & Running Guide

### Prerequisites
- **Java 21** (e.g., Microsoft OpenJDK 21 / Temurin 21)
- **Node.js 18+** & npm (for `hypestream-ui`)
- **Docker Desktop** (running)

### 1. Clone the Repository
```bash
git clone https://github.com/SKKhatai/HypeStream-Microservices.git
cd HypeStream-Microservices
```

### 2. Start Infrastructure Containers
```bash
docker-compose up -d
```
Starts MySQL (`3306`), Redis (`6379`), ZooKeeper (`2181`), and Kafka (`9092`), and initializes all 4 databases via `mysql-init/init.sql`.

### 3. Run the Backend Microservices
Start `eureka-server` first, then start the remaining services (in separate terminals):

```bash
# Terminal 1
./gradlew :eureka-server:bootRun

# Terminal 2
./gradlew :auth-service:bootRun

# Terminal 3
./gradlew :inventory-service:bootRun

# Terminal 4
./gradlew :order-service:bootRun

# Terminal 5
./gradlew :payment-service:bootRun

# Terminal 6
./gradlew :api-gateway:bootRun
```

*(Optional: Set `STRIPE_API_KEY` before starting `payment-service` to use Stripe Test Mode instead of `MockPaymentGateway`; set `JWT_PRIVATE_KEY` / `JWT_PUBLIC_KEY` or `JWT_JWK_FILE` for custom RSA key storage.)*

### 4. Run the Frontend Storefront
```bash
cd hypestream-ui
npm install
npm run dev
```
Open `http://localhost:5173` (or inspect Eureka at `http://localhost:8761`).
- Seeded admin account for `/admin`: `admin@hypestream.com` / `admin123` (configurable via `ADMIN_EMAIL` / `ADMIN_PASSWORD`).

### 5. Run Tests & API Collection
- **Unit & MockMvc tests:**
  ```bash
  ./gradlew test
  ```
- **Frontend production build:**
  ```bash
  cd hypestream-ui && npm run build
  ```
- **Bruno API tests:** Open `bruno-collection/` in Bruno, select the **`Local`** environment, and run the requests in sequence (`01-fix1-cross-user-security` and `02-fix2-validation-and-errors`).

---

## Engineering Decisions & Challenges Solved

1. **Cross-Service Kafka Deserialization (`RecordDeserializationException`):** Spring Kafka's `JsonSerializer` embeds producer package headers (`com.hypestream.order.event.*`), causing `ClassNotFoundException` in decoupled consumer services. Resolved by setting `spring.json.use.type.headers: "false"` and explicit `spring.json.value.default.type` per consumer.
2. **Preventing Overselling Without Long Row Locks:** Added JPA `@Version` with `saveAndFlush()` and a 3-attempt retry loop in `OrderConsumer` (`ObjectOptimisticLockingFailureException`), paired with `StockReservation` keyed by `orderId` so Kafka redeliveries are idempotent.
3. **Eliminating Unscoped Data Leaks & Forged Headers:** `UserContextGatewayFilter` strips any client-supplied `X-User-Id` / `X-User-Role` headers before injecting verified JWT claims, `userId` flows through the SAGA into `Payment`, and `OrderController` / `PaymentController` block cross-user reads (`403`) and missing auth (`401`).
4. **Surviving `auth-service` Restarts Without Breaking Sessions:** Replaced purely ephemeral startup keys with persisted local JWK file storage (`auth.jwt.jwk-file`) and env-var key loading (`JWT_PRIVATE_KEY` / `JWT_PUBLIC_KEY`).
5. **Docker Desktop ZooKeeper & Gradle/JDK 21 Compatibility:** Upgraded Confluent Kafka/ZooKeeper images to `7.5.0` to resolve cgroup v2 NPE crashes on Docker Desktop, and standardized Spring Dependency Management `1.1.6` across modules for Java 21. *(Note: On local Gradle `9.0.0`, use `-x bootJar` or align `gradle-wrapper.properties` to Gradle `8.11.1` for packaging Spring Boot `3.2.0` fat JARs.)*

---

## Roadmap

- [ ] Align `gradle-wrapper.properties` to Gradle `8.11.1` and add GitHub Actions CI (`./gradlew build` + `npm run build`).
- [ ] Add Spring Data `Pageable` pagination and server-side filtering on `/products`, `/orders`, and `/payments`.
- [ ] Replace `ddl-auto: update` with versioned **Flyway** database migrations.
- [ ] Implement the **Transactional Outbox** pattern for atomic MySQL + Kafka publishing and add **Micrometer / Zipkin** distributed tracing.

---

## Author

**Sourav Kumar Khatai** — [@SKKhatai](https://github.com/SKKhatai)
