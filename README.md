# Polaris Delivery API

Assessment project for **Polaris Digitech Limited**.

A Spring Boot REST service for managing delivery boxes and their items. Boxes can be created, loaded with items (within weight and battery constraints), and marked as loaded. All data is persisted in an embedded H2 database with file-based storage, so data survives application restarts.

## Problem the application solves

The API models a delivery loading workflow:

1. A **box** is created with a unique reference (`txref`), a weight limit (grams), and a battery capacity (percentage). New boxes start in the `IDLE` state.
2. **Items** can be loaded into a box, provided the box is idle, has sufficient battery (>= 25%), and the combined weight of existing and new items does not exceed the box's weight limit. Loading is transactional — either all items are saved or none are. While loading, the box enters the `LOADING` state.
3. Loading is **completed** by moving the box from `LOADING` to `LOADED`, provided at least one item exists.
4. Clients can query boxes eligible for loading (`IDLE` with battery >= 25%), check a box's battery level and state, and list all boxes and their items.

## Technologies and dependencies

- Java 17
- Spring Boot 3.3.5
- Spring Web — REST controllers
- Spring Data JPA (Hibernate 6) — data access
- Spring Boot Validation — Bean Validation (Jakarta Validation)
- H2 Database — embedded, file-based persistence
- JUnit 5 + Spring Boot Test — integration tests
- Maven 3.9.9 — build

## Prerequisites

- Java 17 or newer (`java -version`, `javac -version`)
- Apache Maven 3.3+ (`mvn -version`)

No external database server is required: the embedded H2 database is used.

## Project structure

```
polaris-delivery-api/
├── pom.xml
├── README.md
├── .gitignore
├── src/
│   ├── main/
│   │   ├── java/com/polaris/delivery/
│   │   │   ├── PolarisDeliveryApiApplication.java   # Spring Boot entry point
│   │   │   ├── controller/                           # REST layer (HTTP in/out)
│   │   │   │   ├── BoxController.java
│   │   │   │   └── HealthController.java
│   │   │   ├── service/                              # Business logic layer
│   │   │   │   └── BoxService.java
│   │   │   ├── repository/                           # Data access layer (Spring Data JPA)
│   │   │   │   ├── BoxRepository.java
│   │   │   │   └── ItemRepository.java
│   │   │   ├── entity/                               # JPA domain models
│   │   │   │   ├── Box.java
│   │   │   │   └── Item.java
│   │   │   ├── enums/
│   │   │   │   └── BoxState.java
│   │   │   ├── dto/                                  # Request/Response DTOs
│   │   │   │   ├── ApiError.java
│   │   │   │   ├── BatteryResponse.java
│   │   │   │   ├── BoxRequest.java
│   │   │   │   ├── BoxResponse.java
│   │   │   │   ├── ItemRequest.java
│   │   │   │   └── ItemResponse.java
│   │   │   └── exception/                            # Custom exceptions + global handler
│   │   │       ├── BoxNotFoundException.java
│   │   │       ├── DuplicateTxrefException.java
│   │   │       ├── GlobalExceptionHandler.java
│   │   │       ├── InsufficientBatteryException.java
│   │   │       ├── InvalidBoxStateException.java
│   │   │       └── WeightLimitExceededException.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/polaris/delivery/
│       │   ├── ApplicationContextTest.java
│       │   └── BoxControllerIntegrationTest.java
│       └── resources/
│           └── application.properties
```

### Layer responsibilities

| Layer | Purpose |
|-------|---------|
| **Controller** (`BoxController`, `HealthController`) | Receives HTTP requests, delegates to the service layer, returns DTOs. Contains no business logic. |
| **Service** (`BoxService`) | Contains all business rules: validation, state transitions, weight/battery checks, transaction boundaries, locking. |
| **Repository** (`BoxRepository`, `ItemRepository`) | Spring Data JPA interfaces for CRUD and custom queries (e.g. pessimistic lock, available-box query). |
| **Entity** (`Box`, `Item`) | JPA domain models mapped to database tables. Contains persistence constraints and bean validation. |
| **DTO** (`BoxRequest`, `BoxResponse`, `ItemRequest`, `ItemResponse`, `BatteryResponse`, `ApiError`) | Plain Java objects that define the API contract. Internal entities are never exposed directly to clients. |
| **Exception** (`GlobalExceptionHandler` + custom exceptions) | Centralized `@RestControllerAdvice` that maps exceptions to consistent JSON error responses with appropriate HTTP status codes. No stack traces are leaked. |

## Installation

Clone or copy this project into an empty folder. The project root contains `pom.xml` and `src/`. No other installation steps are required — Maven resolves all dependencies automatically from Maven Central on first build.

## Build instructions

From the project root:

```
mvn clean package
```

This compiles the application, runs the test suite, and produces `target/polaris-delivery-api-1.0.0.jar`.

To skip tests during build:

```
mvn clean package -DskipTests
```

## Run instructions

From the project root:

```
java -jar target/polaris-delivery-api-1.0.0.jar
```

The application starts on port 8080 (configurable via `server.port`). The API is available at `http://localhost:8080/api`.

Alternatively, run with Maven:

```
mvn spring-boot:run
```

## Test instructions

```
mvn test
```

Tests use an isolated in-memory H2 database (`src/test/resources/application.properties`) and do not touch the file-based development database. All tests run against a random port.

## Configuration instructions

**Development (`src/main/resources/application.properties`):**

```
spring.application.name=polaris-delivery-api
server.port=8080
spring.datasource.url=jdbc:h2:file:./data/polarisdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

No credentials or secrets are present in configuration.

## Database configuration

**Development — file-based H2:**

- JDBC URL: `jdbc:h2:file:./data/polarisdb`
- Data is stored under `./data/polarisdb` relative to the working directory
- Data survives application restarts
- `spring.jpa.hibernate.ddl-auto=update` — schema is created/updated automatically
- H2 console available at `http://localhost:8080/h2-console`

**Tests — in-memory H2:**

- JDBC URL: `jdbc:h2:mem:polaristest;DB_CLOSE_DELAY=-1`
- `spring.jpa.hibernate.ddl-auto=create-drop` — fresh schema per test run
- Isolated from development data

## API endpoints

Base path: `/api`

| Method | Endpoint | Description | Success status |
|--------|----------|-------------|----------------|
| GET | `/api/health` | Application health check | 200 |
| POST | `/api/boxes` | Create a box (initial state: IDLE) | 201 |
| GET | `/api/boxes` | List all boxes | 200 |
| GET | `/api/boxes/{txref}` | Get box details by reference | 200 |
| POST | `/api/boxes/{txref}/items` | Load items into a box (transactional) | 200 |
| GET | `/api/boxes/{txref}/items` | Get items of a box | 200 |
| POST | `/api/boxes/{txref}/load/complete` | Complete loading (LOADING -> LOADED) | 200 |
| GET | `/api/boxes/available` | Boxes eligible for loading (IDLE, battery >= 25%) | 200 |
| GET | `/api/boxes/{txref}/battery` | Box battery level and state | 200 |

### Example requests and responses

**Create a box**

```bash
curl -i -X POST http://localhost:8080/api/boxes \
  -H "Content-Type: application/json" \
  -d '{"txref":"BOX001","weightLimit":500,"batteryCapacity":85}'
```

Response (201 Created):

```json
{
  "id": 1,
  "txref": "BOX001",
  "weightLimit": 500,
  "batteryCapacity": 85,
  "state": "IDLE",
  "items": []
}
```

**Load a box with items**

```bash
curl -i -X POST http://localhost:8080/api/boxes/BOX001/items \
  -H "Content-Type: application/json" \
  -d '[{"name":"Laptop_01","weight":200,"code":"ITEM_001"},{"name":"Phone-02","weight":150,"code":"ITEM_002"}]'
```

Response (200 OK):

```json
{
  "id": 1,
  "txref": "BOX001",
  "weightLimit": 500,
  "batteryCapacity": 85,
  "state": "LOADING",
  "items": [
    {"id": 1, "name": "Laptop_01", "weight": 200, "code": "ITEM_001"},
    {"id": 2, "name": "Phone-02", "weight": 150, "code": "ITEM_002"}
  ]
}
```

**Complete loading**

```bash
curl -i -X POST http://localhost:8080/api/boxes/BOX001/load/complete
```

Response (200 OK):

```json
{
  "id": 1,
  "txref": "BOX001",
  "weightLimit": 500,
  "batteryCapacity": 85,
  "state": "LOADED",
  "items": [...]
}
```

**Get items of a box**

```bash
curl -i http://localhost:8080/api/boxes/BOX001/items
```

**Get available boxes**

```bash
curl -i http://localhost:8080/api/boxes/available
```

**Get battery level**

```bash
curl -i http://localhost:8080/api/boxes/BOX001/battery
```

Response (200 OK):

```json
{"txref":"BOX001","batteryCapacity":85,"state":"LOADED"}
```

**Health**

```bash
curl -i http://localhost:8080/api/health
```

### HTTP status codes

| Code | Meaning |
|------|---------|
| 200 | OK — request succeeded |
| 201 | Created — box created successfully |
| 400 | Bad Request — invalid input (validation failure) |
| 404 | Not Found — box does not exist |
| 409 | Conflict — duplicate txref, insufficient battery, invalid state transition, or weight limit exceeded |
| 500 | Internal Server Error — unexpected error (no stack traces exposed) |

Error response format:

```json
{
  "timestamp": "2026-12-07T10:00:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "Total item weight exceeds the box weight limit.",
  "path": "uri=/api/boxes/BOX001/items"
}
```

## Validation rules

| Field | Rule |
|-------|------|
| Box `txref` | Required, unique, max 20 characters |
| Box `weightLimit` | Required, 1–500 grams |
| Box `batteryCapacity` | Required, 0–100 percent |
| Item `name` | Required, matches `^[A-Za-z0-9_-]+$` |
| Item `weight` | Required, greater than 0 |
| Item `code` | Required, matches `^[A-Z0-9_]+$` |

## Box loading workflow and state transitions

```
IDLE  --(load items, battery >= 25%)-->  LOADING  --(complete, has items)-->  LOADED
```

- `IDLE` → `LOADING`: via `POST /api/boxes/{txref}/items`. Requires battery >= 25%, box in IDLE, total weight within limit.
- `LOADING` → `LOADED`: via `POST /api/boxes/{txref}/load/complete`. Requires at least one item.
- States `DELIVERING`, `DELIVERED`, `RETURNING` are defined in `BoxState` but no transitions to them are implemented, per the assessment scope.
- Once `LOADED`, a box cannot be loaded again.

## Business rules

- Maximum box weight limit is 500 g; a box may not exceed its configured weight limit.
- Item weight must be greater than zero.
- Item name must match `^[A-Za-z0-9_-]+$`.
- Item code must match `^[A-Z0-9_]+$`.
- Box `txref` is required, unique, and at most 20 characters.
- Box battery must be between 0 and 100.
- A new box starts in state `IDLE`.
- Loading is only allowed from state `IDLE` (boxes that are LOADING, LOADED, DELIVERING, DELIVERED, or RETURNING are rejected).
- A box must have at least 25% battery to enter `LOADING`.
- Item loading is transactional: either all valid items are saved or none are.
- Loading completion requires state `LOADING` and at least one item; it transitions the box to `LOADED`.
- Boxes eligible for loading (`/api/boxes/available`) are `IDLE` with battery >= 25%.
- Concurrent loading requests are protected with pessimistic database locking (`SELECT ... FOR UPDATE`) plus optimistic locking (`@Version`).
- All responses use DTOs; internal entities are never exposed directly, and no stack traces are returned to clients.

## Important implementation decisions and assumptions

1. **No external database**: H2 is used with file-based storage (`./data/polarisdb`) so data persists across restarts without requiring a database server.
2. **DTO-based API**: Request and response DTOs decouple the API contract from the JPA entity model. Entities are never serialized directly to clients.
3. **Concurrency safety**: `BoxRepository.findByTxrefForUpdate` uses `LOCK(PESSIMISTIC_WRITE)` to serialize concurrent loads on the same box. The `@Version` field on `Box` provides optimistic locking as a secondary safeguard.
4. **Transaction boundary**: `@Transactional` on `BoxService.loadItems` ensures all-or-nothing item persistence.
5. **Validation layering**: Bean validation (`@Valid`, `@NotNull`, `@Pattern`, `@Min`, `@Max`) runs on DTOs at the controller level. Additional service-level validation enforces cross-field rules (weight limit, battery, state transitions).
6. **Empty loading completion**: Completing loading on a `LOADING` box with no items returns 409 Conflict.
7. **Further lifecycle states**: `DELIVERING`, `DELIVERED`, `RETURNING` are defined but have no transitions, per the assessment instruction not to implement unrelated features.

## Verification

```
mvn clean package   # compiles, runs all tests, builds the jar
java -jar target/polaris-delivery-api-1.0.0.jar   # starts on http://localhost:8080
mvn test            # runs the test suite against an isolated in-memory H2 database
```
