# Architecture

IS 7108 – Web Service Technology · FoodExpress

This document explains **what the components are, how they talk to each other, and why each
choice was made**. It is the reference for stages 2 and 3 of the live demonstration.

---

## 1. Why microservices for this project

The brief asks for a system that demonstrates *web service technology*, not merely a working
website. A single application calling its own methods would show no web services at all.

Splitting the domain gives us genuine network boundaries, and those boundaries are what we are
being assessed on:

- **A real service registry.** Eight services really do register with Eureka and really are
  resolved by name.
- **A real SOAP integration.** `order-service` cannot call a method on `payment-service`; it has
  to build a SOAP envelope and POST it over HTTP.
- **Real failure modes.** A service can be down, refuse a request, or time out, and the system
  has to behave sensibly. Those cases are handled explicitly, not hidden.

The cost is that nine JVM processes have to be running. `scripts/start-all.ps1` manages that.

---

## 2. Components

| Service | Port | Owns | Talks to |
| --- | --- | --- | --- |
| `discovery-server` | 8761 | The registry itself | — |
| `api-gateway` | 8080 | Routing, JWT validation, CORS | Eureka; every service |
| `user-service` | 8081 | Accounts, passwords, JWT issuing | — |
| `restaurant-service` | 8082 | Restaurants, menus, cached ratings | — |
| `order-service` | 8083 | Orders, order lifecycle, SOAP traces | restaurant, payment (SOAP), delivery, notification, user |
| `payment-service` | 8084 | Payments (**SOAP only**) | — |
| `delivery-service` | 8085 | Delivery jobs, rider assignment | order, user |
| `notification-service` | 8086 | Customer notifications | — |
| `review-service` | 8087 | Reviews and ratings | order, restaurant |

Two shared Maven modules are libraries, not services:

- **`common`** – the single error shape (`ApiErrorResponse`), the exception types that map onto
  HTTP status codes, and `CallerContext`, the typed view of the identity the gateway forwards.
- **`payment-contract`** – `payments.xsd` plus the JAXB classes that mirror it. Both ends of the
  SOAP conversation depend on it, so the client and the server can never drift apart. In a
  cross-organisation setting the client would instead run `wsimport` against the published WSDL
  and generate exactly these classes.

---

## 3. How a request reaches a service

```
browser                gateway (8080)                      service
   |                        |                                 |
   |  GET /api/orders/mine  |                                 |
   |  Authorization: Bearer |                                 |
   |----------------------->|                                 |
   |                        | 1. is this route public?  no    |
   |                        | 2. verify the JWT signature     |
   |                        | 3. strip any client-supplied    |
   |                        |    X-User-* headers             |
   |                        | 4. add X-User-Id / Email / Role |
   |                        | 5. ask Eureka for ORDER-SERVICE |
   |                        |-------------------------------->|
   |                        |                                 | reads the headers
   |                        |                                 | into CallerContext
   |                        |<--------------------------------|
   |<-----------------------|                                 |
```

**The client never addresses a service directly.** It only knows `http://localhost:8080`.

**A service never parses a JWT.** It trusts the `X-User-*` headers, because the only way into the
network is through the gateway. Those headers are stripped from the incoming request before they
are set, so a caller cannot forge an identity by sending them itself.

Public routes use *optional* authentication: browsing restaurants needs no token, but if a valid
one is present the identity is still forwarded, which is how a signed-in owner can call
`GET /api/restaurants/mine` on an otherwise public path prefix.

---

## 4. The checkout — the flow worth demonstrating

One click in the browser becomes five service calls, including the SOAP one.

```
POST /api/orders  (React -> gateway -> order-service)
   |
   | 1. REST  ->  restaurant-service
   |             POST /api/restaurants/{id}/menu/validate
   |             "here are item ids and quantities, what do they really cost?"
   |             <- authoritative prices, delivery fee, or a list of problems
   |
   | 2. local     build the order, compute totals, save it as PENDING_PAYMENT
   |
   | 3. SOAP  ->  payment-service
   |             <ProcessPaymentRequest> ... </ProcessPaymentRequest>
   |             <- <ProcessPaymentResponse> AUTHORIZED | PENDING | DECLINED
   |             the raw XML of both envelopes is stored against the order
   |
   | 4. REST  ->  delivery-service      POST /api/deliveries      (best effort)
   | 5. REST  ->  notification-service  POST /api/notifications   (best effort)
   |
   <- 201 Created with the finished order
```

### Why prices are not sent from the browser

The checkout request contains **menu item ids and quantities only**. Every amount is recalculated
by `restaurant-service` from its own database. Editing the basket in `localStorage` therefore
changes nothing about what the customer is charged. This is demonstrable: tamper with the stored
basket and the order still comes back with the correct total.

### Mandatory calls versus best-effort calls

Steps 1 and 3 are mandatory — if either refuses, no confirmed order exists.

Steps 4 and 5 are best effort. By then the customer has been charged and the restaurant has the
order; failing the whole request because a notification could not be stored would be worse than
the notification being missing. Those failures are logged and swallowed, which is a deliberate
decision rather than an oversight.

### Why a declined payment still creates an order

`POST /api/orders` answers **201 Created** even when the card is declined, with
`status = PAYMENT_FAILED` and the message the payment service returned.

The alternative — throwing, and letting the transaction roll back — would erase the attempt
along with its SOAP trace. Keeping it means the customer can see *why* the payment failed, and
the failed exchange can still be inspected afterwards. The client checks `status` and shows the
decline rather than treating 201 as success.

---

## 5. The SOAP service

`payment-service` is the only service that is not REST. That is deliberate: payment networks are
the classic SOAP domain, where a formal contract, strongly typed messages and standardised faults
matter more than convenience.

### Contract first

```
payments.xsd  ──(read at start-up by DefaultWsdl11Definition)──>  /ws/payments.wsdl
      │
      └── mirrored by the JAXB classes in payment-contract
```

The WSDL is **generated from the schema**, so the published description can never drift away from
what the service actually accepts. Request and response elements are paired by the Spring WS
naming convention: `ProcessPaymentRequest` + `ProcessPaymentResponse` become the operation
`ProcessPayment`.

### Operations

| Operation | Purpose | Called from |
| --- | --- | --- |
| `ProcessPayment` | Authorise an amount for an order | `order-service` at checkout |
| `GetPaymentStatus` | Look a payment up by transaction id or order reference | available for support use |
| `RefundPayment` | Reverse an authorised payment | `order-service` when a paid order is cancelled |

### REST and SOAP side by side in one process

`payment-service` runs two servlets:

- the normal Spring MVC `DispatcherServlet` (used only for `/actuator`), and
- a `MessageDispatcherServlet` mapped at `/ws/*`, which understands SOAP envelopes.

This is the clearest way to show the difference between the two styles:

| | REST (the other services) | SOAP (`payment-service`) |
| --- | --- | --- |
| How the operation is chosen | URL path + HTTP method | the name of the first element in the SOAP body |
| Number of endpoints | one per resource | **one** — `/ws` — for every operation |
| HTTP methods used | GET, POST, PUT, PATCH, DELETE | POST, always |
| Payload | JSON (or XML on request) | XML inside a SOAP envelope |
| Description | this document + the code | a machine-readable WSDL |
| Errors | HTTP status + JSON error body | SOAP Fault inside a 500 response |

### Faults versus declines — a distinction worth stating

| Situation | Answer | Why |
| --- | --- | --- |
| A `CARD` payment with no card number | **SOAP Fault**, `faultcode = Client` | The *message* was unusable; the service could not do its job |
| A card that fails the Luhn checksum | normal response, `status = DECLINED` | The service did its job correctly; the answer is simply "no" |

Mixing these up is a common mistake. A fault means "your request was wrong"; a decline is a valid
business answer.

### Discovery applies to SOAP too

`PaymentSoapClient` does not have the payment endpoint in its configuration. It asks Eureka where
`PAYMENT-SERVICE` is and appends `/ws`. Nothing in `order-service` knows about port 8084. The
configured fallback exists only so a developer can run `order-service` alone.

### Why the raw XML is stored

`SoapTraceInterceptor` is a Spring WS `ClientInterceptor` on the wire of every SOAP call. It
copies the outgoing and incoming envelopes, and `order-service` saves them on the order.

This is what lets the Service Inspector show a **real** request and response during the
demonstration rather than a screenshot. Before storage, `SoapTraceSanitizer` replaces the card
number with its masked form and blanks the CVV — a full card number must never be persisted, and
it certainly must not be projected onto a screen.

---

## 6. Data exchange formats

`restaurant-service` has `jackson-dataformat-xml` on its classpath and declares
`produces = { application/json, application/xml }` on its read endpoints. The caller chooses:

```bash
curl http://localhost:8080/api/restaurants/1 -H "Accept: application/json"
curl http://localhost:8080/api/restaurants/1 -H "Accept: application/xml"
curl "http://localhost:8080/api/restaurants/1?format=xml"
```

The `?format=xml` parameter is enabled in `ContentNegotiationConfig` purely so the difference can
be typed into a browser address bar while presenting. The `Accept` header is the correct REST
mechanism and is what the client uses.

A bare JSON array has no natural XML equivalent, so list responses are wrapped in an object
(`RestaurantListResponse`). That gives the XML a proper document element and lets the response
carry a count.

---

## 7. Validation and error handling

Three layers, each with a different job:

1. **Bean Validation** on every request record — `@NotBlank`, `@Email`, `@Min`, `@DecimalMin`,
   `@Pattern`. A malformed request never reaches a service method.
2. **Domain rules** in the service classes — order state transitions, "a rider may not hold more
   than three jobs", "one review per order", "a closed restaurant cannot take orders".
3. **`GlobalExceptionHandler`** turns everything into one JSON shape.

| Exception | HTTP | Meaning |
| --- | --- | --- |
| `MethodArgumentNotValidException` | 400 | with one entry per broken rule |
| `AccessDeniedException` | 403 | authenticated, but not allowed |
| `ResourceNotFoundException` | 404 | no such entity |
| `BusinessRuleException` | 409 | well-formed, but breaks a domain rule |
| `ServiceUnavailableException` | 503 | a downstream service could not be reached |
| anything else | 500 | logged in full, never returned to the client |

The 503 case matters: it lets the client tell a genuine business failure apart from an
integration failure, which is exactly the distinction a web-service project should make.

### Order state machine

`OrderStatus` knows which states it may move to, so an illegal transition is rejected with 409
instead of corrupting the order.

```
PENDING_PAYMENT ──> CONFIRMED ──> PREPARING ──> READY_FOR_PICKUP ──> OUT_FOR_DELIVERY ──> DELIVERED
       │                 │             │                 │
       └──> PAYMENT_FAILED└─────────────┴─────────────────┴──> CANCELLED
```

The client does not hard-code these rules: every order response carries
`allowedNextStatuses`, and the restaurant dashboard builds its buttons from that list. The server
remains the single source of truth.

### A consistency decision worth explaining

When a rider marks a job as picked up, `delivery-service` tells `order-service` **before** it
changes its own record. Two failure modes are treated differently:

- `order-service` **refuses** (HTTP 409 — the kitchen has not marked the food ready): the
  exception propagates, the delivery is left untouched, and the rider is told why. The two
  services stay consistent.
- `order-service` **cannot be reached**: the delivery really did happen, so refusing the rider
  would be worse than being briefly out of step. This is logged and the update proceeds.

Strict where the domain says no; tolerant where only the infrastructure failed.

---

## 8. Security

- Passwords are stored as **BCrypt** hashes. BCrypt salts every hash, so two users with the same
  password get different stored values.
- The JWT is signed with **HMAC-SHA256** using a secret shared by `user-service` (which signs)
  and the gateway (which verifies). Because the signature covers the claims, the gateway can
  trust the user id and role without calling back on every request.
- Login returns the same message for an unknown email and a wrong password, so the endpoint
  cannot be used to discover which addresses are registered.
- `ADMIN` accounts cannot be created through registration; they are seeded.
- Card numbers are never stored: only the masked form reaches the database.
- Authorisation is enforced **server side**. The route guards in React stop a rider being shown
  an admin screen; they are convenience, not security.

Known limitations, stated honestly rather than hidden:

- The JWT secret has a development default in `application.yml`. In deployment it would come from
  an environment variable (`FOODEXPRESS_JWT_SECRET`, already supported).
- The internal endpoints under `/api/orders/internal/**` are not routed by the gateway, but they
  are not separately authenticated either. A production system would put mutual TLS or a service
  mesh on that traffic.
- There is no token refresh or revocation; a token is valid for 12 hours.

---

## 9. Data

Each service has its own H2 file database under `backend/data/`. They are never joined; when one
service needs another's data it makes a web-service call. That is the point of the exercise.

Two pieces of data are deliberately duplicated:

- **Order items copy the dish name and unit price** at the time of ordering, so an order keeps
  what the customer actually paid even if the restaurant later renames the dish or changes the
  price.
- **`restaurant.ratingAverage` is a cached aggregate** pushed by `review-service` whenever a
  review is written. Recomputing it across services on every page load would be far more
  expensive than updating it once per new review.

Seed data is loaded only when a table is empty, so restarting a service during the demonstration
never duplicates or resets anything. To start completely fresh, stop everything and delete
`backend/data/`.

---

## 10. Known limitations

Worth being able to state during questions:

- **Nine processes** is heavy for a laptop. A production deployment would containerise them.
- **No message broker.** Notifications are synchronous HTTP calls; a real system would publish
  events to Kafka or RabbitMQ so a slow consumer could not affect checkout.
- **Notifications are simulated.** `notification-service` logs the message instead of contacting
  an SMTP or SMS provider. Wiring a real one in means replacing one method.
- **The payment bank is simulated.** The Luhn validation is genuine; the authorisation decision
  is rule-based so the demonstration is repeatable.
- **Polling, not push.** The notification bell polls every 15 seconds. Server-sent events or a
  WebSocket would be better.
- **No automated test suite.** The system was verified end to end by hand against the running
  services: every endpoint in `docs/requests/foodexpress.http` was exercised, including the
  failure paths. Unit and integration tests would be the first addition.
