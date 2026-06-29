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

- **Query** all products or filter by category
- **Mutate** stock levels and receive warehouse shipments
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
| GraphQL API | http://localhost:9191/graphql | HTTP POST endpoint for queries and mutations |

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

## Configuration

Default settings are in `src/main/resources/application.properties`:

| Property | Default |
|----------|---------|
| Server port | `9191` |
| GraphQL HTTP endpoint | `POST /graphql` |
| GraphiQL dashboard | enabled at `/graphiql` |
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
│   ├── entity/Product.java
│   ├── repository/ProductRepository.java
│   ├── resource/ProductController.java
│   └── service/ProductService.java
├── src/main/resources/
│   ├── application.properties
│   └── graphql/schema.graphqls
└── src/test/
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
