# Spring GraphQL Inventory Service

[![CI](https://github.com/SrinathRayabarapu/spring-graphql/actions/workflows/ci.yml/badge.svg)](https://github.com/SrinathRayabarapu/spring-graphql/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A small **Spring Boot 3** service that exposes an inventory/product catalog over **GraphQL**. It demonstrates schema-first GraphQL with Spring for GraphQL, JPA persistence, and a local MySQL database via Docker Compose.

Inspired by and adapted from [Java-Techie-jt/spring-graphql](https://github.com/Java-Techie-jt/spring-graphql).

## Tech stack

| Layer | Choice |
|-------|--------|
| Runtime | Java 21 |
| Framework | Spring Boot 3.4 |
| API | Spring for GraphQL |
| Persistence | Spring Data JPA + MySQL 8.4 |
| Build | Maven |
| Local DB | Docker Compose |

## What this service does

- **Query** all products, by id, by category, with filters, or with pagination
- **Mutate** create, update stock, receive shipments, and delete products
- **Subscribe** to real-time stock updates over WebSocket
- **Resolve** computed fields (`stockStatus`) via `@SchemaMapping`
- **Handle** GraphQL errors with `@GraphQlExceptionHandler` in `GraphQlControllerAdvice`
- **Explore** the API interactively via the built-in **GraphiQL dashboard** at `/graphiql`
- **Seed** sample products on first startup when the database is empty

## Architecture

```text
GraphiQL / GraphQL HTTP
        │
        ▼
ProductController  (@QueryMapping / @MutationMapping)
        │
        ▼
ProductService
        │
        ▼
ProductRepository (Spring Data JPA)
        │
        ▼
MySQL (product_db)
```

GraphQL schema: `src/main/resources/graphql/schema.graphqls`

## Prerequisites

Install these before you start:

| Tool | Version | Check |
|------|---------|-------|
| JDK | 21 | `java -version` |
| Maven | 3.9+ | `mvn -version` |
| Docker Desktop | latest | `docker version` |

Docker Desktop must be **running** before you start MySQL.

## Installation

### 1. Clone the repository

```bash
git clone -b main https://github.com/SrinathRayabarapu/spring-graphql.git
cd spring-graphql
```

> **Note:** The default branch is `main`. If you previously ran this project with `inventory_db`, reset the Docker volume after pulling latest (`docker compose down -v && docker compose up -d`) so MySQL creates `product_db`.

### 2. Start MySQL

From the project root:

```bash
docker compose up -d
```

Wait until the container is healthy:

```bash
docker compose ps
```

Expected output:

```text
NAME                   STATUS                    PORTS
spring-graphql-mysql   Up (healthy)              0.0.0.0:3306->3306/tcp
```

Verify MySQL accepts connections:

```bash
docker exec spring-graphql-mysql mysqladmin ping -h 127.0.0.1 -uroot -ppassw@rd
```

Expected: `mysqld is alive`

### 3. Build the project

```bash
mvn clean package -DskipTests
```

### 4. Run tests (optional)

Tests use an ephemeral MySQL schema (`create-drop`) against the same local database:

```bash
mvn test
```

## Run locally

### Start the application

```bash
mvn spring-boot:run
```

The app starts on **http://localhost:9191**.

On first run, six sample products are inserted automatically.

### GraphiQL dashboard

This project uses Spring Boot’s **built-in GraphiQL UI** (no custom HTML under `src/main/resources`). It is enabled in `application.properties`:

```properties
spring.graphql.graphiql.enabled=true
spring.graphql.graphiql.path=/graphiql
```

| Endpoint | URL | Purpose |
|----------|-----|---------|
| GraphiQL dashboard | http://localhost:9191/graphiql | Interactive query editor and schema explorer |
| GraphQL API | http://localhost:9191/graphql | HTTP POST for queries and mutations |
| GraphQL WebSocket | ws://localhost:9191/graphql | Subscriptions (`stockUpdated`) |

**Open the dashboard**

1. Ensure the app is running (`mvn spring-boot:run`).
2. Open **http://localhost:9191/graphiql** in your browser.
3. Run a query in the editor and click the play button (or press `Ctrl+Enter` / `Cmd+Enter`).

**Customize the path** (optional): change `spring.graphql.graphiql.path` in `application.properties`, for example `/graphql-dashboard`. Restart the app and use the new URL.

> **Note:** Spring Boot **3.4+** is required for the stock GraphiQL page to load correctly (older versions can get stuck on “Loading…” due to a CDN change upstream).

### Sample GraphQL operations

**List all products**

```graphql
query {
  getProducts {
    id
    name
    category
    price
    stock
  }
}
```

**Filter by category**

```graphql
query {
  getProductsByCategory(category: "Electronics") {
    id
    name
    stock
  }
}
```

**Update stock**

```graphql
mutation {
  updateStock(id: 1, stock: 40) {
    id
    name
    stock
  }
}
```

**Receive shipment**

```graphql
mutation {
  receiveNewShipment(id: 1, quantity: 10) {
    id
    name
    stock
  }
}
```

### cURL (GraphQL over HTTP)

```bash
curl -s http://localhost:9191/graphql \
  -H 'Content-Type: application/json' \
  -d '{"query":"{ getProducts { id name category stock } }"}' | jq .
```

## GraphQL learning topics (interview prep)

The original example covered basic **queries** and **mutations**. This repo now extends it with topics commonly asked in GraphQL / Spring interviews.

| Topic | Covered here? | API / concept | Spring mechanism |
|-------|---------------|---------------|------------------|
| Queries & field selection | Yes | `getProducts`, `getProductById` | `@QueryMapping` |
| Variables | Yes (examples below) | `$id`, `$input` | GraphQL operation variables |
| Fragments | Yes (examples below) | Reusable field sets | Client-side GraphQL feature |
| Aliases | Yes (examples below) | Multiple calls in one request | Client-side GraphQL feature |
| Input types | Yes | `ProductInput`, `ProductFilter` | Schema `input` types |
| Filtering | Yes | `searchProducts(filter:)` | `@Argument` + JPA `@Query` |
| Pagination | Yes | `getProductsPage(page, size)` | `ProductPage` + Spring Data `Page` |
| Enums | Yes | `StockStatus` | GraphQL `enum` + Java enum |
| Field resolvers | Yes | `Product.stockStatus` | `@SchemaMapping` |
| Mutations | Yes | `createProduct`, `updateStock`, … | `@MutationMapping` |
| Error handling | Yes | NOT_FOUND, validation errors | `@GraphQlExceptionHandler` |
| Subscriptions | Yes | `stockUpdated` | `@SubscriptionMapping` + WebSocket |
| Introspection | Yes (examples below) | `__schema`, `__type` | Built into GraphQL |
| N+1 / DataLoader | No (read note below) | Batch loading related data | `@BatchMapping` + DataLoader |

> **N+1 note:** Not implemented here to keep the example small. In interviews, explain that nested lists (e.g. `Order → items → product`) can cause N+1 DB calls, and Spring GraphQL solves this with `@BatchMapping` and `DataLoaderRegistry`.

### 1. Variables

Use variables instead of hard-coding arguments (recommended for clients and GraphiQL).

**Query variables panel** in GraphiQL:

```json
{ "id": 1 }
```

```graphql
query ProductById($id: ID!) {
  getProductById(id: $id) {
    id
    name
    stock
    stockStatus
  }
}
```

**cURL with variables:**

```bash
curl -s http://localhost:9191/graphql \
  -H 'Content-Type: application/json' \
  -d '{"query":"query($id: ID!) { getProductById(id: $id) { id name } }","variables":{"id":1}}'
```

### 2. Fragments

Reuse a field selection across multiple queries in one request.

```graphql
fragment ProductCard on Product {
  id
  name
  stock
  stockStatus
}

query {
  electronics: getProductsByCategory(category: "Electronics") {
    ...ProductCard
  }
  furniture: getProductsByCategory(category: "Furniture") {
    ...ProductCard
  }
}
```

### 3. Aliases

Fetch the same field multiple times with different arguments in one round trip.

```graphql
query {
  laptop: getProductById(id: 1) { name stock }
  phone: getProductById(id: 2) { name stock }
}
```

### 4. Input types & create mutation

```graphql
mutation {
  createProduct(input: {
    name: "Wireless Mouse"
    category: "Electronics"
    price: 1499.99
    stock: 75
  }) {
    id
    name
    stockStatus
  }
}
```

**Debug tip:** try `stock: -1` and observe a GraphQL error (`BAD_REQUEST` extension).

### 5. Filtering

```graphql
query {
  searchProducts(filter: {
    category: "Electronics"
    minPrice: 1000.0
    maxPrice: 50000.0
  }) {
    id
    name
    price
    stockStatus
  }
}
```

### 6. Pagination

```graphql
query {
  getProductsPage(page: 0, size: 3, filter: { category: "Electronics" }) {
    page
    size
    totalElements
    totalPages
    content {
      id
      name
      price
    }
  }
}
```

Try `page: 1` to fetch the next page. Watch SQL logs to see `LIMIT` / `OFFSET` behaviour.

### 7. Field resolvers (`@SchemaMapping`)

`stockStatus` is **not** a DB column — it is computed in Java:

| `stock` value | `stockStatus` |
|---------------|---------------|
| `0` | `OUT_OF_STOCK` |
| `1–5` | `LOW_STOCK` |
| `> 5` | `IN_STOCK` |

```graphql
query {
  getProducts {
    name
    stock
    stockStatus
  }
}
```

Set a breakpoint in `ProductController.stockStatus()` to step through resolver execution.

### 8. Error handling

**Not found** — returns a GraphQL error with `extensions.code = NOT_FOUND`:

```graphql
query {
  getProductById(id: 99999) {
    id
  }
}
```

**Validation** — negative stock on create:

```graphql
mutation {
  createProduct(input: {
    name: "Bad Product"
    category: "Test"
    price: 1.0
    stock: -5
  }) { id }
}
```

Inspect the `errors` array in the response (partial data may be `null` for the failing field).

### 9. Subscriptions (WebSocket)

1. Open **http://localhost:9191/graphiql**
2. Run this subscription (play button starts listening):

```graphql
subscription {
  stockUpdated {
    id
    name
    stock
    stockStatus
  }
}
```

3. In a **second** GraphiQL tab (or via cURL), trigger a mutation:

```graphql
mutation {
  updateStock(id: 1, stock: 25) {
    id
    stock
  }
}
```

4. The subscription tab should receive the updated `Product`.

**Debug:** enable WebSocket logging:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--logging.level.org.springframework.web.socket=DEBUG"
```

### 10. Introspection

Explore the schema programmatically (also powers GraphiQL Docs panel).

```graphql
query {
  __schema {
    types { name kind }
    queryType { name }
    mutationType { name }
    subscriptionType { name }
  }
}
```

```graphql
query {
  __type(name: "Product") {
    name
    fields { name type { name kind ofType { name } } }
  }
}
```

### 11. Automated GraphQL tests

```bash
mvn test -Dtest=ProductGraphQlTests
```

Uses Spring’s `HttpGraphQlTester` (`@AutoConfigureHttpGraphQlTester`) to assert queries and error responses without a browser.

## Configuration

Default settings are in `src/main/resources/application.properties`:

| Property | Default |
|----------|---------|
| Server port | `9191` |
| GraphQL HTTP endpoint | `POST /graphql` |
| GraphiQL dashboard | enabled at `/graphiql` |
| GraphQL WebSocket | `/graphql` (subscriptions) |
| Database URL | `jdbc:mysql://localhost:3306/product_db` |
| Database user | `root` |
| Database password | `passw@rd` |
| Hibernate DDL | `update` |

These values match `docker-compose.yml`. Override locally by creating `src/main/resources/application-local.properties` (gitignored) or by exporting environment variables supported by Spring Boot.

## Debugging

### Application logs

Run with debug logging:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--logging.level.org.springframework.graphql=DEBUG --logging.level.org.hibernate.SQL=DEBUG"
```

SQL statements are also printed when `spring.jpa.show-sql=true` (default in this project).

### Attach a debugger (IntelliJ / VS Code)

1. Start the app in debug mode:

   ```bash
   mvn spring-boot:run -Dspring-boot.run.jvmArguments="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
   ```

2. Attach your IDE remote debugger to **port 5005**.

### MySQL logs

```bash
docker compose logs -f mysql
```

### Connect to MySQL directly

```bash
docker exec -it spring-graphql-mysql mysql -uroot -ppassw@rd product_db
```

Useful checks:

```sql
SHOW TABLES;
SELECT * FROM Product;
```

### Common issues

| Symptom | Likely cause | Fix |
|---------|--------------|-----|
| `Communications link failure` | MySQL not running | `docker compose up -d` and wait for healthy status |
| `Access denied for user 'root'` | Wrong password | Use `passw@rd` or align `application.properties` with `docker-compose.yml` |
| Port `3306` already in use | Another MySQL container/process | `docker ps --filter publish=3306` then stop the conflicting container |
| Port `9191` already in use | Another app on 9191 | Stop the other process or set `server.port` in `application-local.properties` |
| Empty `getProducts` result | Seed skipped because data already exists | `TRUNCATE TABLE Product;` then restart the app, or insert rows manually |
| GraphiQL stuck on **Loading...** | Old Spring Boot / broken CDN | Use Spring Boot **3.4+** (this repo); open **http://localhost:9191/graphiql** after startup |
| GraphiQL 404 | Wrong URL or UI disabled | Confirm `spring.graphql.graphiql.enabled=true` and use `/graphiql` (or your custom `spring.graphql.graphiql.path`) |

### Reset the database

```bash
docker compose down -v
docker compose up -d
```

This removes the Docker volume and recreates a fresh `product_db`.

## Stop services

```bash
# Stop the Spring Boot app: Ctrl+C in the terminal running mvn spring-boot:run

# Stop MySQL
docker compose down
```

## Project layout

```text
spring-graphql/
├── docker-compose.yml          # Local MySQL
├── pom.xml
├── src/main/java/com/javatechie/
│   ├── InventoryServiceApplication.java
│   ├── dto/                    # Input types, enums, pagination DTOs
│   ├── entity/Product.java
│   ├── exception/              # GraphQL error handling
│   ├── repository/ProductRepository.java
│   ├── resource/ProductController.java
│   └── service/ProductService.java
├── src/main/resources/
│   ├── application.properties
│   └── graphql/schema.graphqls
└── src/test/
    ├── ProductGraphQlTests.java
    └── InventoryServiceApplicationTests.java
```

## Development

```bash
# Format check + compile
mvn -B verify

# Run only unit/integration tests
mvn test

# Package runnable JAR
mvn -B package -DskipTests
java -jar target/inventory-service-0.0.1-SNAPSHOT.jar
```

## License

MIT — see [LICENSE](LICENSE).
