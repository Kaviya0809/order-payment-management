# Order & Payment Service (Reactive Demo)

A small **reactive Order + Payment service** built with **Spring Boot WebFlux**, designed as an interview project.

It exposes REST APIs to:

- Create and manage **orders** (items, totals, statuses).
- Create and manage **payments** for those orders.
- Enforce **business rules** (order status transitions, payment checks).
- Support **idempotent** order creation via an `Idempotency-Key` header.

For simplicity, this version uses **in‑memory repositories** instead of a real database, so it runs easily from IDE / command line and is perfect for demos.

---

## 1. Tech Stack

- **Language**: Java 21
- **Framework**: Spring Boot 3.x, Spring WebFlux
- **Reactive library**: Project Reactor (`Mono`, `Flux`)
- **API docs**: springdoc‑openapi (Swagger UI)
- **Mapping**: MapStruct
- **Validation**: Jakarta Bean Validation (`jakarta.validation`)
- **Logging**: logback + logstash JSON encoder
- **Testing**: JUnit 5, Spring Boot Test, WebTestClient

---

## 2. Business Overview

This service models a simplified **e‑commerce order and payment** flow:

- A customer **creates an order** with:
    - customer id
    - one or more items (product, unit price, quantity)
    - tax, shipping fee
    - payment method (e.g., CARD, COD)

- The service:
    - Computes `subTotal`, `tax`, `shippingFee`, and `grandTotal`.
    - Generates an `orderNumber` like `ORD-YYYYMMDD-XXXXXXX`.
    - Sets initial status to `CREATED`.

- For non‑COD orders, the client:
    - Creates a **payment** for that order.
    - Captures the payment.

- Order status then moves through:
    - `CREATED → CONFIRMED → PACKED → SHIPPED → DELIVERED`
    - Or `CANCELLED` at certain stages.

- The service enforces:
    - Only valid **status transitions**.
    - Non‑COD orders can’t be **CONFIRMED** unless their payment is in a valid state (`AUTHORIZED` or `CAPTURED`).
    - **Idempotent** order creation: retrying `POST /orders` with the same `Idempotency-Key` and same body returns the same order instead of creating duplicates.

All data is stored in memory (using `ConcurrentHashMap`) for this demo build.

---

## 3. Running the Application

### 3.1 Prerequisites

- Java 21 installed
- Maven installed (or let IntelliJ handle it)
- No database or Docker required

### 3.2 Build

From the project root:

```bash
mvn clean install