# E-Commerce Order Processing Test Plan

This checklist is designed for quick demos, interviews, and regression verification.

## Preconditions

- Docker Desktop is installed and running.
- You are in repository root (`e-commerce-app`).

Start the full stack:

```bash
docker compose up --build
```

Wait until all services are healthy/running:

- `ecommerce-db`
- `java-inventory-service`
- `dotnet-sales-app`

---

## Core 5 Test Cases (10 Minutes)

### 1) Startup and Seed Data Validation

**Action**

```bash
curl http://localhost:8080/api/products
```

**Expected**

- HTTP `200`
- JSON array includes seeded products:
  - `Developer Laptop` with stock `5`
  - `Mechanical Keyboard` with stock `15`
  - `UltraWide Monitor` with stock `8`

---

### 2) Happy Path Order Placement

**Action (via .NET sales terminal)**

- Enter Product ID: `1`
- Enter Quantity: `2`

**Expected**

- Order succeeds
- Receipt displays order ID
- Total price is `2400.00`
- Status is `SUCCESS`

---

### 3) Stock Deduction Verification

**Action**

```bash
curl http://localhost:8080/api/products
```

**Expected**

- Product `1` stock is reduced from `5` to `3`

---

### 4) Insufficient Stock Rejection

**Action (via .NET sales terminal)**

- Enter Product ID: `1`
- Enter Quantity: `999`

**Expected**

- Request fails with HTTP `400`
- Error message displayed in red:
  - `Insufficient stock available.`
- No stock deduction for failed request
- No order persisted for failed request

---

### 5) Input/API Validation Edge Case

**Action**

```bash
curl -X POST http://localhost:8080/api/orders -H "Content-Type: application/json" -d "{\"productId\":1,\"quantity\":0}"
```

**Expected**

- HTTP `400 Bad Request`
- Validation error response
- No stock change
- No order created

---

## Optional Concurrency Sanity Check (2 Minutes)

Goal: verify no oversell and no negative stock during near-simultaneous ordering.

**Action**

Run two requests at the same time for the same product with low remaining stock:

```bash
curl -X POST http://localhost:8080/api/orders -H "Content-Type: application/json" -d "{\"productId\":1,\"quantity\":1}"
```

Execute from two terminals quickly one after another.

**Expected**

- One request may succeed and another may fail depending on remaining stock
- Failing request returns `400` with `Insufficient stock available.`
- Stock never goes negative

---

## Pass Criteria

- All containers start cleanly and remain stable (no crash loops).
- API returns expected status codes and payloads.
- Successful orders deduct stock correctly.
- Failed orders do not mutate stock or orders.
- Concurrency behavior prevents overselling.

---

## Useful Diagnostics

```bash
docker compose ps
docker compose logs -f java-inventory-service
docker compose logs -f ecommerce-db
```

Reset state if needed:

```bash
docker compose down -v
docker compose up --build
```
