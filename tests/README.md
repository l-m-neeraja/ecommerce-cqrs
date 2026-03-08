# Tests

Unit and integration tests live in each service's `src/test/java`:

- **command-service** – ProductService, OrderService, ProductController, OrderController, EventPublisher
- **query-service** – AnalyticsTopology (TopologyTestDriver), InteractiveQueryService, AnalyticsController

Run tests:

```bash
cd command-service && mvn test
cd query-service && mvn test
```

Coverage reports: `target/site/jacoco/index.html` after `mvn test`
