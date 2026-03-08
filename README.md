# E-commerce Analytics – CQRS with Kafka Streams

Event-driven analytics system using CQRS. Writes go through a command service and get published to Kafka; a query service runs Kafka Streams to build materialized views that answer analytics questions.

## What's in here

- **Command Service** (port 8080) – REST API for products and orders. Writes to PostgreSQL and publishes events to Kafka.
- **Query Service** (port 8081) – Consumes events, runs aggregations in Kafka Streams, and serves analytics over REST.
- **PostgreSQL** – Command-side persistence.
- **Kafka + Zookeeper** – Event streaming.

## Quick start

```bash
docker-compose up --build -d
```

Give it a minute for services to come up. The command service waits for the DB; the query service needs Kafka Streams to initialize.

## Using the APIs

### Command Service (8080)

Create a product:

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Laptop", "category": "Electronics", "price": 999.99}'
```

Create an order (use a real product ID):

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": 1,
    "items": [{"productId": 1, "quantity": 2, "price": 999.99}]
  }'
```

Update order status:

```bash
curl -X PUT http://localhost:8080/api/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "PAID"}'
```

### Query Service (8081)

Product sales:

```bash
curl http://localhost:8081/api/analytics/products/1/sales
```

Category revenue:

```bash
curl http://localhost:8081/api/analytics/categories/Electronics/revenue
```

Hourly sales (use ISO timestamps):

```bash
curl "http://localhost:8081/api/analytics/hourly-sales?start=2024-01-01T00:00:00Z&end=2024-01-31T23:59:59Z"
```

Topology:

```bash
curl http://localhost:8081/api/analytics/topology
```

## Architecture

Commands (create product/order, update status) hit the command service. It persists to PostgreSQL and emits events to Kafka topics (`product-events`, `order-events`).

The query service consumes these topics with Kafka Streams. It builds:

- A product KTable from `product-events`
- Order-item enrichment by joining orders with products (category)
- State stores for product sales, category revenue, and hourly sales

Analytics endpoints read from these stores via Interactive Queries. No DB reads for analytics.

## Local development

Copy `.env.example` to `.env` if you want to override defaults.

Tests:

```bash
# Command service
cd command-service && mvn test

# Query service  
cd query-service && mvn test
```

Coverage reports go to `target/site/jacoco/` after `mvn test`.

## Environment variables

See `.env.example` for the full list. Main ones:

- `KAFKA_BOOTSTRAP_SERVERS` – Kafka broker(s)
- `SPRING_DATASOURCE_*` – PostgreSQL connection for the command service
- `KAFKA_STREAMS_APPLICATION_ID` – Application ID for Kafka Streams
