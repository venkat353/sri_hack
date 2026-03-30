# Distributed E-Commerce Order Engine
**Hackathon Challenge Submission**

This project simulates a robust, scalable backend engine for an e-commerce platform using a menu-driven CLI. It demonstrates handling of concurrency, inventory conflicts, failure simulation, rollbacks, and atomic order placement through a pseudo-microservice architecture.

## Features Implemented
* **Task 1: Product Management** (Add, View, validate stock)
* **Task 2: Multi-User Cart System** (Isolated carts syncing with inventory)
* **Task 3 & 15: Real-Time Stock Reservation / Expiry** (Using logical locks and hash maps before final checkout)
* **Task 4: Concurrency Simulation** (Multi-threaded CLI option to test race conditions on a single product)
* **Task 5 & 7: Order Placement Engine with Transaction Rollbacks** (Atomic checkout: validates -> locks stock -> pays -> creates order. Failures rollback stock automatically).
* **Task 6 & 18: Payment & Failure Simulation** (20% random failure rate, configurable via CLI)
* **Task 8: Order State Machine** (Validates transitions: CREATED -> PENDING_PAYMENT -> PAID)
* **Task 9: Discount & Coupon Engine** (SAVE10, FLAT200, volume discounts)
* **Task 10: Inventory Alert System** (Low stock CLI alert)
* **Task 11-13: Order Management, Cancellation, Return** (List orders, cancel if not shipped, return partial qty)
* **Task 14 & 16: Event-Driven System & Audit Logging** (Pub-Sub `EventBus` for decoupling components, immutable `AuditLogger`)
* **Task 17: Fraud Detection System** (Flags high-velocity and high-value orders)
* **Task 19: Idempotency Handling** (Deduplicates concurrent duplicate order submissions)
* **Task 20: Microservice Simulation** (Decoupled Services: `ProductService`, `CartService`, `InventoryService`, `PaymentService`, `OrderService`, Orchestrated by `CheckoutSaga`)

## Design Approach
* **Language**: Java 11+
* **Architecture**: Even though it runs in a single process to support the CLI, the logic is separated into strict Module borders (`com.ecommerce.services.*`) simulating microservices.
* **Orchestration vs Choreography**: The Order Placement is handled via the **Saga Pattern** (`CheckoutSaga`) that orchestrates the flow and manages compensating transactions (Rollbacks).
* **Concurrency**: We use `ReentrantLock` per product ID in the `InventoryService` to logically lock stock during reservations without blocking the entire catalog.
* **Events**: The `EventBus` provides a synchronous logical event pub/sub.

## Assumptions
* It's a single-JVM simulation, so database persistence is mocked using fast, thread-safe in-memory collections (`ConcurrentHashMap`, `CopyOnWriteArrayList`).
* No physical database or Message Broker (Kafka/Rabbit) is required to be running on the host system, maximizing portability for the Hackathon review.
* Payment failure is simulated to happen randomly in ~20% of cases unless forced via the CLI for testing.

## How to Run the Project
* **Using Maven**:
  ```bash
  mvn clean compile exec:java
  ```
* **Using IntelliJ / Eclipse**:
  Import the folder as a Maven project and run `com.ecommerce.Main`.
* **Using Raw Java (from the project root)**:
  ```bash
  javac -d bin src/main/java/com/ecommerce/**/*.java
  java -cp bin com.ecommerce.Main
  ```

## Simulation Guide
Once the CLI is running, try to:
1. View products (Option 2).
2. Add to cart (Option 3).
3. Place order (Option 7).
4. Simulate Concurrency (Option 12). It will spawn 10 threads trying to instantly buy a limited product. Only the allowed number will succeed, proving thread-safety and stock checking.
5. Trigger Failure Mode (Option 14). Force payments to fail, then try to place an order. You will see the stock rollback in the logs (Option 13).
