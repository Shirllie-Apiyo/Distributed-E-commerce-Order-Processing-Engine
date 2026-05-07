# E-Commerce Order Processing System

This repository contains a fully containerized split-stack e-commerce order flow:

- `java-inventory-service` (Spring Boot 3, Java 17): inventory validation, order processing, persistence.
- `dotnet-sales-app` (.NET 8 console): user-facing terminal for browsing products and placing orders.
- `ecommerce-db` (PostgreSQL 16): persistent transactional database.

## Architecture

- The .NET app is decoupled from core business logic and only talks to the Java API over HTTP.
- The Java service owns stock validation, order creation, and database updates.
- PostgreSQL stores products and orders with durable volume-backed data.

## Concurrency Safety

The inventory service protects stock consistency using both locking models:

- **Pessimistic locking**: `ProductRepository.findByIdForUpdate(...)` uses `PESSIMISTIC_WRITE`, so concurrent transactions serialize updates to the same product row.
- **Optimistic locking**: `Product` includes a `@Version` column, adding version-based conflict detection for non-pessimistic update paths.

This combination prevents overselling under concurrent order placement.

## Prerequisites

- Docker Desktop with Compose support

## Run the Full System

From repository root:

```bash
docker compose up --build
```

Services:

- PostgreSQL: `localhost:5432`
- Java API: `http://localhost:8080`
- .NET terminal: interactive console in `dotnet-sales-app` container

## Usage Flow

When the .NET console starts, it will:

1. Fetch catalog from `GET /api/products`
2. Display products in a formatted table
3. Prompt:
   - `Enter Product ID to purchase:`
   - `Enter Quantity:`
4. Submit `POST /api/orders`
5. Print:
   - receipt (success), or
   - red out-of-stock message for `400` responses
6. Loop for additional purchases

## API Contract

### `GET /api/products`

Returns all products.

### `POST /api/orders`

Request:

```json
{
  "productId": 1,
  "quantity": 2
}
```

Response on success (`201 Created`):

```json
{
  "id": 10,
  "productId": 1,
  "quantity": 2,
  "totalPrice": 2400.0,
  "status": "SUCCESS"
}
```

Response on insufficient stock (`400 Bad Request`):

```json
{
  "message": "Insufficient stock available."
}
```

## Seed Data

On startup, if product table is empty:

- `1` - Developer Laptop - `1200.00` - stock `5`
- `2` - Mechanical Keyboard - `150.00` - stock `15`
- `3` - UltraWide Monitor - `450.00` - stock `8`

## Integration Tests (Java)

Order flow tests are in:

- `java-inventory-service/src/test/java/com/ecommerce/inventory/OrderFlowIntegrationTest.java`

Covered scenarios:

- successful order creates order and deducts stock
- insufficient stock returns `400` and leaves stock/order data unchanged

Run tests:

```bash
cd java-inventory-service
mvn test
```

## Troubleshooting

- **`dotnet-sales-app` cannot reach backend**
  - Ensure `java-inventory-service` is healthy: `docker compose ps`
  - Check Java logs: `docker compose logs java-inventory-service`

- **Database connection errors**
  - Verify `ecommerce-db` health in `docker compose ps`
  - Confirm credentials in `docker-compose.yml` match Spring datasource env vars

- **Port conflicts**
  - Free local ports `5432` or `8080`, or remap them in `docker-compose.yml`

- **Need a clean reset**
  - `docker compose down -v`
  - `docker compose up --build`
