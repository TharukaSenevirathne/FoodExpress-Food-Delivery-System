# FoodExpress

**IS 7108 – Web Service Technology · Group Project**
Faculty of Computing, Sabaragamuwa University of Sri Lanka

A food ordering and delivery platform built as a set of Spring Boot microservices behind a
Spring Cloud Gateway, with a React (Vite) web client. Ordering food exercises **REST/JSON**,
**SOAP/XML with a WSDL contract**, **service discovery**, and **service-to-service integration**
in a single user action.

---

## 1. What this project demonstrates

| Requirement from the brief | Where it lives |
| --- | --- |
| RESTful web services and HTTP methods | All seven business services; see [docs/API-REFERENCE.md](docs/API-REFERENCE.md) |
| SOAP web services and SOAP messages | `payment-service` — endpoint `/ws`, three operations |
| WSDL / service description | Generated from `payments.xsd` at `http://localhost:8084/ws/payments.wsdl` |
| JSON **and** XML for data exchange | `restaurant-service` serves the same resource as either, by `Accept` header |
| Service discovery | Netflix Eureka — every service registers; the gateway resolves `lb://SERVICE-NAME` |
| Web service integration between components | Placing one order fans out into four downstream calls (one of them SOAP) |
| Input validation and error handling | Bean Validation on every request DTO + one shared error shape; SOAP Faults on the SOAP side |

The **Service Inspector** page in the web client (`http://localhost:5173/inspector`) shows all of
this live: the Eureka registry, the gateway routing table, the same resource rendered as JSON and
as XML side by side, and the **real SOAP envelopes** exchanged for a given order.

---

## 2. Architecture at a glance

```
                     React client (Vite)  :5173
                               |
                               |  REST / JSON  (one origin, CORS handled by the gateway)
                               v
                   +---------------------------+              +--------------------+
                   |   api-gateway      :8080  | --registers--> |  discovery-server |
                   |   - routes by service name|  <--resolves-- |  (Eureka)   :8761 |
                   |   - validates the JWT     |              +--------------------+
                   +---------------------------+
                               |
     +----------+----------+---+------+-------------+--------------+
     |          |          |          |             |              |
     v          v          v          v             v              v
 user-      restaurant-  order-    delivery-   notification-   review-
 service    service      service   service     service         service
  :8081      :8082        :8083     :8085        :8086          :8087
                             |
                             |  SOAP / XML over HTTP POST  (contract: payments.xsd -> WSDL)
                             v
                      payment-service  :8084
```

Each service owns its own H2 database file under `backend/data/`. Nothing shares a schema.

Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the full picture, including the
step-by-step flow of a checkout and the reasoning behind each design decision.

---

## 3. Prerequisites

| Tool | Version used | Notes |
| --- | --- | --- |
| JDK | 21 or newer (verified on Temurin 25) | `java -version` |
| Node.js | 20 or newer (verified on 24) | `node -v` |
| Maven | **not required** | `backend/mvnw` downloads it automatically |

No database to install: H2 runs inside each service and seeds itself on first start.

---

## 4. Running it

### Windows (PowerShell) — the whole backend at once

```powershell
cd "path\to\web services"
.\scripts\start-all.ps1          # builds, then starts all 9 services in order
```

The script waits until every service reports healthy and prints the URLs. Logs go to `logs\`.

```powershell
.\scripts\start-all.ps1 -SkipBuild   # faster, when nothing changed
.\scripts\stop-all.ps1               # stop everything
.\scripts\stop-all.ps1 -Force        # also kill anything left on the ports
```

### Then the web client

```powershell
cd frontend
npm install        # first time only
npm run dev
```

Open **http://localhost:5173**.

### Starting services by hand

Order matters only for `discovery-server`, which must come first.

```powershell
cd backend
.\mvnw.cmd install -DskipTests
java -jar discovery-server\target\discovery-server-1.0.0.jar
java -jar user-service\target\user-service-1.0.0.jar
# ...and so on for the rest
```

> Run the jars from the `backend` directory so every service writes its H2 file into
> `backend\data\`.

---

## 5. Demonstration accounts

Seeded automatically the first time `user-service` starts against an empty database.

| Role | Email | Password |
| --- | --- | --- |
| Customer | `kasun@example.com` | `Pass@123` |
| Customer | `nimali@example.com` | `Pass@123` |
| Restaurant owner (Spice Hut) | `owner.spicehut@example.com` | `Pass@123` |
| Restaurant owner (Colombo Grill) | `owner.colombogrill@example.com` | `Pass@123` |
| Restaurant owner (Ocean Basket) | `owner.oceanbasket@example.com` | `Pass@123` |
| Delivery rider | `rider.sunil@example.com` | `Pass@123` |
| Delivery rider | `rider.dilan@example.com` | `Pass@123` |
| Administrator | `admin@foodexpress.lk` | `Admin@123` |

The login page lists these and fills the form when one is clicked.

### Test cards

No real card is ever charged. `payment-service` validates the number with the Luhn algorithm and
then simulates the bank.

| Card number | Outcome |
| --- | --- |
| `4539 5787 6362 1486` | **AUTHORIZED** |
| `4539 0000 0002 0000` | **DECLINED** – valid number, bank reports insufficient funds |
| `4539 5787 6362 1480` | **DECLINED** – fails the Luhn checksum |
| leave the card number empty | **SOAP Fault** – the message breaks the contract |

Cash on delivery returns `PENDING`; wallet returns `AUTHORIZED`.

---

## 6. Useful URLs while it is running

| What | URL |
| --- | --- |
| Web client | http://localhost:5173 |
| Service Inspector (demo page) | http://localhost:5173/inspector |
| API gateway | http://localhost:8080 |
| Eureka dashboard | http://localhost:8761 |
| **Payment WSDL** | http://localhost:8084/ws/payments.wsdl |
| Payment SOAP endpoint | http://localhost:8084/ws |
| Same, through the gateway | http://localhost:8080/ws/payments.wsdl |
| H2 console (per service) | http://localhost:8081/h2-console … :8087 |

H2 console settings: JDBC URL `jdbc:h2:file:./data/userdb`, user `sa`, empty password
(swap `userdb` for `restaurantdb`, `orderdb`, `paymentdb`, `deliverydb`, `notificationdb`,
`reviewdb`).

Quick proof that one resource speaks two languages:

```bash
curl http://localhost:8080/api/restaurants/1 -H "Accept: application/json"
curl http://localhost:8080/api/restaurants/1 -H "Accept: application/xml"
```

---

## 7. Project layout

```
web services/
├── backend/
│   ├── pom.xml                  parent POM, dependency management
│   ├── mvnw / mvnw.cmd          Maven wrapper (no Maven install needed)
│   ├── common/                  shared error model, caller identity, role checks
│   ├── payment-contract/        payments.xsd + the JAXB classes that mirror it
│   ├── discovery-server/        Eureka registry                        :8761
│   ├── api-gateway/             routing + JWT validation + CORS        :8080
│   ├── user-service/            registration, login, JWT issuing       :8081
│   ├── restaurant-service/      restaurants, menus, JSON and XML       :8082
│   ├── order-service/           checkout, order lifecycle, SOAP client :8083
│   ├── payment-service/         SOAP web service (WSDL + XSD)          :8084
│   ├── delivery-service/        rider assignment and tracking          :8085
│   ├── notification-service/    customer notifications                 :8086
│   └── review-service/          ratings, verified against orders       :8087
├── frontend/                    React 19 + Vite 6 client               :5173
├── scripts/                     start-all.ps1, stop-all.ps1
└── docs/
    ├── ARCHITECTURE.md          components, flows, design decisions
    ├── API-REFERENCE.md         every REST endpoint + the SOAP operations
    ├── TEAM-ROLES.md            who owns what, for all 11 members
    ├── DEMO-SCRIPT.md           the live demonstration, stage by stage
    └── requests/                ready-made REST and SOAP requests
```

---

## 8. Technology and acknowledgements

| Layer | Technology |
| --- | --- |
| Services | Java 21, Spring Boot 3.5.16 |
| Discovery and gateway | Spring Cloud 2025.0.3 (Netflix Eureka, Spring Cloud Gateway) |
| SOAP | Spring Web Services 4 (server) + JAXB 4 (contract binding) |
| Persistence | Spring Data JPA, Hibernate, H2 (file mode) |
| Authentication | JSON Web Tokens (`io.jsonwebtoken` jjwt 0.12.6), BCrypt password hashing |
| Web client | React 19, React Router 7, Vite 6 — no UI component library, the CSS is ours |

All third-party libraries are open-source and declared in the POM files and `package.json`.
No external or paid API is called: the payment service is a simulation we wrote, so the project
runs with no internet connection and charges nobody.

The restaurants, menus, prices and users are invented for the demonstration.
