# Global Supply Chain Management System

![Java](https://img.shields.io/badge/Java-17-orange)
![Jakarta EE](https://img.shields.io/badge/Jakarta%20EE-10-blue)
![Payara](https://img.shields.io/badge/Payara-6-1E90FF)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1)
![Maven](https://img.shields.io/badge/Build-Maven%20multi--module-C71A36)
![Tests](https://img.shields.io/badge/Tests-68%20passing-brightgreen)

A Jakarta EE prototype that modernises the supply chain platform of a fictional logistics company, "GlobalTrade Logistics". It automates shipment tracking, inventory monitoring, vendor performance scoring and customs-deadline handling with EJB timers. It also demonstrates interceptors, container-managed transactions, JWT security with row-level authorization, and custom exception handling, all deployed as an EAR to Payara Server.

This was built for the **Business Component Development II** unit (Graduate Diploma in Software Engineering, Java Institute for Advanced Technology, in association with Birmingham City University). It is a university project and a learning prototype, not a production system. See [Known limitations](#known-limitations).

## Table of contents

- [Features](#features)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Key design decisions](#key-design-decisions)
- [Getting started](#getting-started)
- [API overview](#api-overview)
- [Roles and security](#roles-and-security)
- [Testing](#testing)
- [Test and load-test results](#test-and-load-test-results)
- [Project structure](#project-structure)
- [Known limitations](#known-limitations)
- [Roadmap](#roadmap)
- [Author](#author)

## Features

- **Automated timers** (persistent EJB timers, so scheduled work survives a restart)
  - Low-stock scan every hour
  - Shipment-delay scan every 30 minutes
  - Vendor performance recalculation daily at 02:00
  - Audit-log retention purge weekly (Sunday 03:00)
  - A programmatic single-action timer per shipment that fires 24 hours before its customs deadline
- **Shipment management** with status transitions (`PENDING`, `IN_TRANSIT`, `DELAYED`, `CUSTOMS_CLEARED`, `CUSTOMS_HOLD`, `DELIVERED`) and customs-document validation before a shipment can be marked cleared
- **Inventory and orders**: stock adjustment, low-stock alerts that resolve on restock, and order placement that never leaves partial writes behind
- **Vendor management** with duplicate-name rejection and performance ratings
- **Audit trail** of business-method calls and timer executions, written through CDI interceptors
- **Performance monitoring**: any audited call over 500 ms raises a `SLOW_METHOD` alert
- **JWT authentication** with role-based access and row-level authorization (a vendor rep only sees their own vendor's shipments)
- **REST API** (JAX-RS) plus a minimal JSP login and dashboard page
- **Mock carrier gateway** standing in for external carrier integration

## Architecture

```mermaid
flowchart LR
    Client([REST client / browser]) --> F["JwtSecurityContextFilter<br/>(verifies JWT, builds SecurityContext)"]
    F --> R["JAX-RS resources<br/>(@RolesAllowed + row-level checks)"]
    R --> S["@Stateless session beans<br/>(local interfaces, container-managed transactions)"]
    S --> I["@Audited interceptors<br/>(audit, performance, timer logging)"]
    S --> DB[("MySQL<br/>via JPA / Hibernate")]
    T["EJB timers<br/>(@Schedule + TimerService)"] --> S
    S --> A["Alert records"]
    A --> R
```

The project is a three-module Maven reactor:

| Module | Packaging | Contents |
|---|---|---|
| `supplychain-ejb` | `ejb` | Entities, session beans, timers, interceptors, custom exceptions, utilities, unit and integration tests |
| `supplychain-web` | `war` | JAX-RS resources, JWT security (filter, support classes), JSP pages |
| `supplychain-ear` | `ear` | Bundles both modules under context root `/supplychain`, with runtime dependencies in `lib/` |

The REST layer never touches JPA or business rules directly. Every resource calls a `@Stateless` bean through a local business interface, so transactions and persistence stay inside the EJB tier.

## Tech stack

| Area | Technology |
|---|---|
| Platform | Jakarta EE 10 (EJB, CDI, JPA, JAX-RS, Interceptors, Security) |
| Language and build | Java 17, Maven multi-module |
| Application server | Payara Server 6 |
| Persistence | Hibernate (JPA provider), MySQL 8, `mysql-connector-j` |
| Security | JWT (`java-jwt`, HMAC256, 15-minute expiry), PBKDF2 password hashing |
| Testing | JUnit 5, Mockito, Arquillian (Payara remote), ShrinkWrap Resolver |
| Load testing and manual testing | Apache JMeter, Postman, Chrome DevTools |

## Key design decisions

| Concern | Decision | Why |
|---|---|---|
| Timers | `@Schedule` for fixed cadences, programmatic `TimerService` for customs deadlines | A per-shipment fire time cannot be expressed in a static annotation |
| Transactions | Every business method has an explicit `@TransactionAttribute` (`SUPPORTS` for reads, `REQUIRED` for writes) | Avoids relying on the implicit default |
| Audit writes | `AuditLogServiceBean.log` uses `REQUIRES_NEW` | The record of a failed attempt survives the caller's rollback |
| Interceptors | One `@Audited` binding with staggered priorities: performance monitoring wraps outside audit logging; `@AroundInvoke` for business calls, `@AroundTimeout` for timers | The performance timer measures the full call, audit write included |
| Authorization check | `ShipmentServiceBean.canModify` uses `NOT_SUPPORTED` | A pure guard with no persistence needs no transaction |
| Exceptions | Four `@ApplicationException` types with explicit `rollback` values: `InsufficientInventoryException`, `ShipmentNotFoundException`, `CustomsComplianceException` roll back; `DuplicateVendorException` does not | A validation rejection should not discard an otherwise valid transaction |
| Interfaces | Local only, no remote interfaces | All clients are in the same EAR, so RMI would add overhead for no benefit |
| Authentication | Stateless JWT, no HTTP session | Suits a multi-role system and horizontal scaling later |
| Authorization | `@RolesAllowed` for the coarse role gate, plus programmatic row-level checks | Declarative security cannot express data ownership |

## Getting started

### Prerequisites

- JDK 17
- Maven 3.9 or newer
- MySQL 8
- Payara Server 6 (Jakarta EE 10)

### 1. Clone and build

```bash
git clone https://github.com/RamlaHussain458/<repository-name>.git
cd <repository-name>
mvn clean package
```

This produces `supplychain-ear/target/supplychain-ear-1.0.ear`.

### 2. Create the database

```sql
CREATE DATABASE g_supply_chain
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Tables are created on first deploy (`hibernate.hbm2ddl.auto=update`).

### 3. Configure the Payara JDBC resources

In the Payara admin console, create a connection pool and a JDBC resource:

| Setting | Value |
|---|---|
| Pool name | `gsc_pool` |
| Datasource classname | `com.mysql.cj.jdbc.MysqlDataSource` |
| Resource type | `javax.sql.DataSource` |
| `serverName` | `localhost` |
| `portNumber` | `3306` |
| `databaseName` | `g_supply_chain` |
| `user` / `password` | your MySQL login |
| `useSSL` | `false` |
| `allowPublicKeyRetrieval` | `true` |
| JDBC resource JNDI name | `jdbc/SupplyChainDS` (must match `persistence.xml`) |

Click **Ping** on the pool to confirm the connection before deploying.

### 4. Deploy

```bash
asadmin deploy --contextroot supplychain supplychain-ear/target/supplychain-ear-1.0.ear
```

The API is then available at `http://localhost:8080/supplychain/api/...`.

### 5. Sign in

On first start `AdminSeeder` creates a `COORDINATOR` account so the system is usable straight away:

| Email | Password |
|---|---|
| `admin@globaltrade.lk` | `Admin@123` |

This is a development convenience. Change it before any real use.

Open `http://localhost:8080/supplychain/` in a browser to reach the sign-in page, or call the API directly:

```bash
curl -X POST http://localhost:8080/supplychain/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@globaltrade.lk","password":"Admin@123"}'
```

The response contains an `accessToken`. Send it as `Authorization: Bearer <token>` on later requests.

## API overview

Base path: `/supplychain/api`

| Method | Path | Roles | Purpose |
|---|---|---|---|
| POST | `/auth/register` | public | Register a user |
| POST | `/auth/login` | public | Log in, returns a JWT |
| GET | `/users` | COORDINATOR | List users |
| PUT | `/users/{id}/roles` | COORDINATOR | Assign roles and a vendor |
| POST, GET | `/vendors` | COORDINATOR (create), COORDINATOR / WAREHOUSE_MANAGER (list) | Vendor management |
| GET, POST | `/inventory` | COORDINATOR, WAREHOUSE_MANAGER | List and add inventory |
| GET | `/inventory/catalog` | COORDINATOR, WAREHOUSE_MANAGER, CUSTOMER | Browse the catalog |
| PUT | `/inventory/{sku}/adjust?delta=` | COORDINATOR, WAREHOUSE_MANAGER | Adjust stock (rejects going below zero) |
| PUT | `/inventory/{sku}/price?unitPrice=` | COORDINATOR, WAREHOUSE_MANAGER | Update price |
| GET, POST | `/orders` | see [roles](#roles-and-security) | List and place orders |
| POST | `/shipments` | COORDINATOR | Create a shipment (customs deadline required) |
| GET | `/shipments`, `/shipments/{id}` | all roles, filtered per caller | View shipments |
| PUT | `/shipments/{id}/status?status=` | COORDINATOR, CUSTOMS_AGENT | Change status |
| GET, POST | `/monitoring/alerts`, `/monitoring/alerts/{id}/resolve` | COORDINATOR, WAREHOUSE_MANAGER | View and resolve alerts |
| GET | `/audit-log` | COORDINATOR | View the audit trail |
| POST | `/admin/timers/inventory-scan`, `/shipment-delay-scan`, `/vendor-performance` | COORDINATOR | Trigger a timer's work on demand |

## Roles and security

| Role | Typical use |
|---|---|
| `COORDINATOR` | Full operational control, user and role management |
| `WAREHOUSE_MANAGER` | Inventory, alerts, vendor and order visibility |
| `CUSTOMS_AGENT` | Shipment status changes, including customs clearance |
| `VENDOR_REP` | Sees only shipments tied to their own vendor |
| `CUSTOMER` | Sees only their own orders |

How it works:

1. `JwtSecurityContextFilter` (a `ContainerRequestFilter` at the authentication priority) verifies the token on every request and builds a `SecurityContext` from the token's `roles` claim.
2. Jersey's `RolesAllowedDynamicFeature` then enforces `@RolesAllowed` on each resource method.
3. Beneath that coarse gate, programmatic checks enforce **row-level** access, for example `ShipmentResource.isVisibleToCaller` and `ShipmentServiceBean.canModify`.
4. Passwords are hashed with PBKDF2 (`Pbkdf2PasswordHash`), never stored in plaintext.

## Testing

| Layer | Tooling | Count |
|---|---|---|
| Unit tests | JUnit 5 and Mockito | 62 (56 in `supplychain-ejb`, 6 in `supplychain-web`) |
| Integration tests | Arquillian against a real Payara instance | 6 |

Run the unit tests:

```bash
mvn -pl supplychain-ejb,supplychain-web test
```

Run the integration tests. Payara must be running and the database and JDBC resource must exist:

```bash
mvn -pl supplychain-ejb verify -Parquillian-remote
```

The integration tests prove things mocks cannot:

- `SmokeTestIT`: EJB injection works in a real container
- `InterceptorChainIT`: the `@Audited` binding really fires and writes an `AuditLog` row
- `OrderTransactionIT`: a rejected order leaves stock unchanged
- `CustomsComplianceIT`: a `CustomsComplianceException` rolls back the whole transaction, and the shipment stays `PENDING`

## Test and load-test results

Manual and load testing used Postman and Apache JMeter on a single local Payara instance.

| Scenario | Result |
|---|---|
| Login with the seeded admin | 200 OK with a JWT |
| Protected endpoint with no token | 401 Unauthorized |
| `CUSTOMER` token on a `COORDINATOR`-only endpoint | 403 Forbidden |
| Vendor A's rep requests Vendor B's shipment | 403 Forbidden, no data leaked |
| Scheduled timer fires | Confirmed in the Payara log (`scanLowStock`, `scanForDelays`), and the same work runs on demand through the admin endpoint |
| Logins: 10, 100, 1000 concurrent users | 0% errors; average latency 21 ms, 13 ms and 485 ms (max 742 ms at 1000 users) |
| Audit-interceptor overhead (vendor registration, 20 requests) | 0% errors; average 49 ms, roughly 2.3x slower than the unaudited login call |
| 50 concurrent order placements | 0% errors, average 30 ms |
| 10 concurrent orders against stock of 5 | About half succeed, the rest are rejected with `InsufficientInventoryException`, and final stock is exactly 0, never negative |

Testing also found and fixed real defects, including a missing customs-deadline validation that caused a `NullPointerException` in the timer logic, and an order reference collision (`System.currentTimeMillis()` against a unique column) that appeared under concurrent load and was fixed by appending a UUID segment. The full defect log is in the test report.

## Project structure

```text
Global-Supply-Chain-Management/
  pom.xml                           Parent POM (modules: ejb, web, ear)
  supplychain-ejb/
    src/main/java/lk/global/supplychain/
      entity/                       JPA entities: User, Vendor, InventoryItem, Order, Shipment, Alert, AuditLog, ...
      ejb/                          Stateless beans, AdminSeeder (@Singleton @Startup), MockCarrierGateway
      timer/                        Five timer beans
      interceptor/                  @Audited binding and three interceptors
      exception/                    Four @ApplicationException types
      util/                         PasswordUtil, CustomsDocumentValidator
    src/test/java/                  Unit tests and Arquillian integration tests (*IT)
  supplychain-web/
    src/main/java/.../rest/         JAX-RS resources
    src/main/java/.../security/     JWT filter and support classes
    src/main/webapp/                login.jsp, dashboard.jsp, static assets
  supplychain-ear/                  EAR packaging (context root /supplychain)
```

## Known limitations

This is a coursework prototype, and these gaps are known and documented rather than hidden:

- **Single node.** Persistent timers are tied to one instance's timer store. On a cluster, the scan timers would run on every node and raise duplicate alerts unless singleton-timer clustering is added. The packaging would scale horizontally, but the clustering configuration is not done, so the 99.9% uptime goal is not met by this deployment.
- **Secrets in source.** The JWT signing secret is a hardcoded constant in `JwtSupport` (flagged in the code), and the seeded admin password is a default. Both should move to environment variables or Payara password aliases.
- **Schema auto-update.** `hibernate.hbm2ddl.auto=update` is convenient for development. Production would use migration scripts.
- **Dual authentication code paths.** `AppIdentityStore` and `JwtAuthMechanism` are still present alongside `JwtSecurityContextFilter`, which is what `@RolesAllowed` actually reads. The legacy mechanism rejects any invalid token, even on public endpoints. It should be removed.
- **Synchronous audit writes.** Each audited call pays an extra `REQUIRES_NEW` commit (about 2.3x latency in testing). Moving audit writes to `@Asynchronous` or a queue is the next optimisation.
- **Mock carrier integration.** `MockCarrierGateway` stands in for real carrier, customs and warehouse systems.
- **Limited scale testing.** Load tests covered up to 1000 concurrent logins on one machine, not a production-like environment.

## Roadmap

- [x] Three-module Maven build (EJB, WAR, EAR) deployed to Payara
- [x] Persistent EJB timers (declarative `@Schedule` and programmatic `TimerService`)
- [x] CDI interceptors for audit logging, performance monitoring and timer logging
- [x] Container-managed transactions with explicit attributes and custom exceptions with rollback semantics
- [x] JWT authentication, role-based access and row-level authorization
- [x] REST API with a JSP login and dashboard
- [x] Unit tests, Arquillian integration tests (68 in total) and JMeter load tests
- [ ] Singleton or clustered timers for multi-node deployment
- [ ] Move secrets out of source (environment variables or Payara password aliases)
- [ ] Remove the legacy authentication mechanism
- [ ] Asynchronous audit logging
- [ ] Database migrations with Flyway or Liquibase
- [ ] Real carrier and customs integrations

## Author

**Ramla Hussain**
Software Engineering undergraduate
GitHub: [@RamlaHussain458](https://github.com/RamlaHussain458)

## License

Released under the MIT License. See the `LICENSE` file.
