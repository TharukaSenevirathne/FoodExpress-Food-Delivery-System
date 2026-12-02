# API reference

IS 7108 – Web Service Technology · FoodExpress

Everything below is reached through the **API gateway at `http://localhost:8080`**.
The port of the individual service is listed only so you know which one answers.

Authentication: send `Authorization: Bearer <token>` on every route marked 🔒.
The token comes from `POST /api/auth/login`.

Roles: `CUSTOMER`, `RESTAURANT_OWNER`, `RIDER`, `ADMIN`.

---

## Conventions

| HTTP method | Used for |
| --- | --- |
| `GET` | read, never changes anything |
| `POST` | create a resource, or submit an operation that is not idempotent (checkout, cancel) |
| `PUT` | replace a resource in full |
| `PATCH` | change one field (a status, a flag) |
| `DELETE` | remove a resource |

| Status | Meaning |
| --- | --- |
| `200` | success |
| `201` | created — carries a `Location` header |
| `204` | success, nothing to return |
| `400` | validation failed — the body lists each broken rule |
| `401` | no token, or the token is invalid/expired |
| `403` | authenticated, but not allowed to do this |
| `404` | no such resource |
| `409` | well-formed, but breaks a domain rule |
| `503` | a downstream service could not be reached |

### The error shape

Every service returns the same thing when something goes wrong:

```json
{
  "timestamp": "2026-12-01T16:04:11.482Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/auth/register",
  "violations": [
    { "field": "email", "message": "Email must be a valid address", "rejectedValue": "not-an-email" },
    { "field": "password", "message": "Password must be between 6 and 72 characters", "rejectedValue": "123" }
  ]
}
```

`violations` is present only for validation failures.

---

## user-service — `:8081`

### `POST /api/auth/register` — public

```json
{
  "fullName": "Amali Perera",
  "email": "amali@example.com",
  "password": "Pass@123",
  "phone": "0771234567",
  "address": "15 Temple Road, Kandy",
  "role": "CUSTOMER"
}
```

`201 Created` with `{ token, tokenType, expiresInSeconds, user }`.
`role` must be `CUSTOMER`, `RESTAURANT_OWNER` or `RIDER` — `ADMIN` is refused with 403.
`409` if the email is already registered.

### `POST /api/auth/login` — public

```json
{ "email": "kasun@example.com", "password": "Pass@123" }
```

`200 OK` with the same body as register. `403` for a wrong email *or* a wrong password — the
message is identical in both cases on purpose.

### `GET /api/auth/me` 🔒

The profile behind the presented token.

### `GET /api/users?role=RIDER` 🔒 `ADMIN`

Every account, optionally filtered by role.

### `GET /api/users/{id}` 🔒 — self or `ADMIN`
### `PUT /api/users/{id}` 🔒 — self or `ADMIN`

```json
{ "fullName": "Kasun Perera", "phone": "0771234567", "address": "42 Galle Road, Colombo 03" }
```

Email and role are deliberately not editable here.

### `PUT /api/users/{id}/password` 🔒 — self only

```json
{ "currentPassword": "Pass@123", "newPassword": "NewPass@456" }
```

`204 No Content`. Even an administrator must know the current password.

### `PATCH /api/users/{id}/status` 🔒 `ADMIN`

```json
{ "active": false }
```

An administrator cannot deactivate their own account.

### `GET /api/users/{id}/summary` — *service to service*

Minimal, non-sensitive profile. Called directly (not through the gateway) by `order-service` and
`delivery-service` so an order can show a customer name and a delivery can show a rider name.

---

## restaurant-service — `:8082`

Every read endpoint here answers **JSON or XML**, chosen with the `Accept` header or
`?format=xml`.

### `GET /api/restaurants` — public · JSON | XML

Query parameters, all optional and combined with AND: `city`, `cuisine`, `search`, `openOnly`.

```json
{
  "count": 3,
  "restaurants": [ { "id": 1, "name": "Spice Hut", "cuisine": "Sri Lankan", "deliveryFee": 150.00, "...": "..." } ]
}
```

As XML:

```xml
<restaurants>
  <count>3</count>
  <restaurant><id>1</id><name>Spice Hut</name>...</restaurant>
</restaurants>
```

### `GET /api/restaurants/cuisines` — public · JSON | XML

Distinct cuisine values, used to build the filter dropdown.

### `GET /api/restaurants/{id}` — public · JSON | XML
### `GET /api/restaurants/{id}/menu` — public · JSON | XML

```json
{ "restaurantId": 1, "restaurantName": "Spice Hut", "open": true, "count": 6, "items": [ ... ] }
```

### `GET /api/restaurants/mine` 🔒 `RESTAURANT_OWNER`

The restaurants of the signed-in owner. This path sits under a public prefix, which is why the
gateway forwards the identity on public routes when a token happens to be present.

### `POST /api/restaurants` 🔒 `RESTAURANT_OWNER` | `ADMIN`
### `PUT /api/restaurants/{id}` 🔒 — owner of that restaurant, or `ADMIN`

```json
{
  "name": "Spice Hut", "description": "Home-style rice and curry", "cuisine": "Sri Lankan",
  "addressLine": "88 Main Street", "city": "Ratnapura", "phone": "0452234567",
  "imageUrl": null, "deliveryFee": 150.00, "minOrderAmount": 500.00, "preparationMinutes": 25
}
```

### `PATCH /api/restaurants/{id}/status` 🔒 — owner

```json
{ "open": false }
```

While closed, every checkout for this restaurant is refused.

### `POST /api/restaurants/{id}/menu` 🔒 — owner

```json
{ "name": "Chicken Kottu", "description": "...", "category": "Kottu", "price": 1200.00, "vegetarian": false }
```

`201 Created`, `Location: /api/menu-items/{id}`.

### `GET /api/menu-items/{id}` — public · JSON | XML
### `PUT /api/menu-items/{id}` 🔒 — owner
### `PATCH /api/menu-items/{id}/availability` 🔒 — owner

```json
{ "available": false }
```

### `DELETE /api/menu-items/{id}` 🔒 — owner → `204`
### `DELETE /api/restaurants/{id}/menu/{itemId}` 🔒 — owner → `204`

### `POST /api/restaurants/{id}/menu/validate` — *service to service*

**The most important inter-service call in the project.** `order-service` sends only ids and
quantities; this endpoint answers with the authoritative prices.

Request:

```json
{ "lines": [ { "menuItemId": 1, "quantity": 2 }, { "menuItemId": 2, "quantity": 1 } ] }
```

Response:

```json
{
  "restaurantId": 1, "restaurantName": "Spice Hut", "restaurantOpen": true,
  "deliveryFee": 150.00, "minOrderAmount": 500.00, "preparationMinutes": 25,
  "itemsTotal": 3350.00,
  "lines": [ { "menuItemId": 1, "name": "Chicken Kottu", "unitPrice": 1200.00, "quantity": 2, "lineTotal": 2400.00, "available": true } ],
  "problems": []
}
```

`problems` is non-empty when a dish is unknown, sold out, belongs to a different restaurant, the
restaurant is closed, or the total is below the minimum. `order-service` refuses the checkout
with `409` and passes those messages on.

### `PUT /api/restaurants/{id}/rating` — *service to service*

Called by `review-service` after a review is written: `{ "average": 4.50, "count": 2 }`.

---

## order-service — `:8083`

### `POST /api/orders` 🔒 `CUSTOMER` | `ADMIN`

The checkout. **No prices are sent.**

```json
{
  "restaurantId": 1,
  "items": [ { "menuItemId": 1, "quantity": 2 }, { "menuItemId": 2, "quantity": 1 } ],
  "deliveryAddress": "42 Galle Road, Colombo 03",
  "deliveryNote": "Ring the bell twice",
  "paymentMethod": "CARD",
  "cardHolderName": "Kasun Perera",
  "cardNumber": "4539 5787 6362 1486",
  "expiryMonth": 8,
  "expiryYear": 2029,
  "cvv": "123"
}
```

`paymentMethod` is `CARD`, `CASH_ON_DELIVERY` or `WALLET`; the card fields are required only for
`CARD`.

`201 Created`:

```json
{
  "id": 1, "orderReference": "FX-20261201-0001", "status": "CONFIRMED",
  "restaurantName": "Spice Hut",
  "itemsTotal": 3350.00, "deliveryFee": 150.00, "serviceCharge": 67.00, "totalAmount": 3567.00,
  "paymentMethod": "CARD", "paymentStatus": "AUTHORIZED",
  "paymentTransactionId": "FXPAY-8BRMHYGDZ3DG", "paymentMessage": "Card payment authorised",
  "soapTraceAvailable": true,
  "allowedNextStatuses": [ "PREPARING", "CANCELLED" ],
  "items": [ ... ]
}
```

> **A declined card also returns 201**, with `status: "PAYMENT_FAILED"` and the reason in
> `paymentMessage`. The order resource really was created; keeping it preserves the SOAP trace.
> Check `status`, not the HTTP code, to decide whether the payment succeeded.

`409` if the basket cannot be priced (unknown dish, sold out, restaurant closed, below minimum).
`503` if `restaurant-service` or `payment-service` cannot be reached.

### `GET /api/orders/mine` 🔒
### `GET /api/orders/{id}` 🔒 — the customer who placed it, or staff
### `GET /api/orders/reference/{reference}` 🔒
### `GET /api/orders?restaurantId={id}` 🔒 `RESTAURANT_OWNER` | `ADMIN`
### `GET /api/orders` 🔒 `ADMIN`

### `PATCH /api/orders/{id}/status` 🔒

```json
{ "status": "PREPARING" }
```

Who may set what: `RESTAURANT_OWNER` → `PREPARING`, `READY_FOR_PICKUP`, `CANCELLED`;
`RIDER` → `OUT_FOR_DELIVERY`, `DELIVERED`; `ADMIN` → anything legal.
`409` if the transition is not legal from the current state — the message lists what is.

### `POST /api/orders/{id}/cancel` 🔒

```json
{ "reason": "Ordered by mistake" }
```

If the payment was `AUTHORIZED`, this triggers the **`RefundPayment` SOAP call** and the order
comes back with `paymentStatus: "REFUNDED"`. `409` if the order is already finished.

### `GET /api/payments/orders/{orderId}/soap-trace` 🔒

The raw SOAP envelopes exchanged for that order.

```json
{
  "orderReference": "FX-20261201-0001",
  "endpointHint": "lb://PAYMENT-SERVICE/ws (resolved through Eureka)",
  "soapAction": "ProcessPayment",
  "requestXml": "<SOAP-ENV:Envelope ...>",
  "responseXml": "<SOAP-ENV:Envelope ...>",
  "paymentStatus": "AUTHORIZED",
  "paymentTransactionId": "FXPAY-8BRMHYGDZ3DG"
}
```

The card number inside `requestXml` is stored masked.

### `GET /api/payments/service-endpoint`

Where `PAYMENT-SERVICE` currently is according to Eureka, plus its WSDL URL and operation list.

### `GET /api/orders/internal/{reference}/summary` — *service to service*

Used by `review-service` to verify a reviewer actually received the order.

### `PUT /api/orders/internal/{reference}/status` — *service to service*

Used by `delivery-service` to keep the order in step with the delivery: `{ "status": "DELIVERED" }`.

---

## payment-service — `:8084` — **SOAP**

Not REST. One endpoint, three operations, chosen by the first element in the SOAP body.

| | |
| --- | --- |
| Endpoint | `http://localhost:8084/ws` (also `http://localhost:8080/ws`) |
| WSDL | `http://localhost:8084/ws/payments.wsdl` |
| Namespace | `http://foodexpress.sab.ac.lk/payments` |
| Transport | HTTP `POST`, `Content-Type: text/xml; charset=utf-8` |

### `ProcessPayment`

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:pay="http://foodexpress.sab.ac.lk/payments">
  <soapenv:Body>
    <pay:ProcessPaymentRequest>
      <pay:orderReference>FX-20261201-0001</pay:orderReference>
      <pay:customerId>2</pay:customerId>
      <pay:amount>3567.00</pay:amount>
      <pay:currency>LKR</pay:currency>
      <pay:method>CARD</pay:method>
      <pay:cardHolderName>Kasun Perera</pay:cardHolderName>
      <pay:cardNumber>4539578763621486</pay:cardNumber>
      <pay:expiryMonth>8</pay:expiryMonth>
      <pay:expiryYear>2029</pay:expiryYear>
      <pay:cvv>123</pay:cvv>
    </pay:ProcessPaymentRequest>
  </soapenv:Body>
</soapenv:Envelope>
```

Response body: `transactionId`, `orderReference`, `status`, `amount`, `currency`, `method`,
`authorizationCode`, `maskedCardNumber`, `message`, `processedAt`.

`status` is `AUTHORIZED`, `PENDING` (cash on delivery) or `DECLINED`.
Calling it twice for the same `orderReference` returns the original transaction rather than
charging again.

### `GetPaymentStatus`

Takes **exactly one** of `transactionId` or `orderReference`. Supplying both, or neither, is a
SOAP Fault.

### `RefundPayment`

Takes `transactionId` and `reason`. Refunding twice, or refunding a declined payment, is a fault.

### Faults

```xml
<SOAP-ENV:Fault>
  <faultcode>SOAP-ENV:Client</faultcode>
  <faultstring xml:lang="en">cardNumber is required for a CARD payment</faultstring>
</SOAP-ENV:Fault>
```

A fault means the *message* was unusable. A declined card is **not** a fault — it is a normal
response with `status = DECLINED`.

Ready-made envelopes for all three operations, including the fault and decline cases:
[`requests/`](requests/README.md).

---

## delivery-service — `:8085`

### `POST /api/deliveries` — *service to service*

Created by `order-service` once an order is paid for. Creating the same `orderReference` twice
returns the existing job rather than failing, so a retry cannot produce two deliveries.

### `GET /api/deliveries/available` 🔒 `RIDER` | `ADMIN`

The open job board — everything still `PENDING_ASSIGNMENT`.

### `GET /api/deliveries/mine` 🔒 `RIDER` | `ADMIN`
### `POST /api/deliveries/{id}/accept` 🔒 `RIDER`

Claims an unassigned job. `409` if another rider already took it, or if the rider already holds
three active jobs.

### `PATCH /api/deliveries/{id}/status` 🔒 — the assigned rider, or `ADMIN`

```json
{ "status": "PICKED_UP" }
```

`PICKED_UP` and `DELIVERED` also push the matching status to `order-service`.
A pickup is refused with `409` while the kitchen has not marked the order `READY_FOR_PICKUP` —
and when that happens the delivery is left untouched, so the two services stay in step.

### `GET /api/deliveries/order/{reference}` 🔒 — customer tracking
### `GET /api/deliveries/{id}` 🔒
### `GET /api/deliveries` 🔒 `ADMIN`

---

## notification-service — `:8086`

### `POST /api/notifications` — *service to service*

```json
{
  "recipientId": 2, "recipientEmail": "kasun@example.com", "channel": "EMAIL",
  "subject": "Order confirmed", "message": "Your order FX-20261201-0001 is confirmed.",
  "orderReference": "FX-20261201-0001"
}
```

`channel` is `EMAIL`, `SMS`, `PUSH` or `IN_APP` (the default). Actual sending is simulated: the
service writes the message to its log.

### `GET /api/notifications/mine` 🔒
### `GET /api/notifications/unread-count` 🔒 → `{ "unread": 3 }`
### `PATCH /api/notifications/{id}/read` 🔒
### `PATCH /api/notifications/read-all` 🔒 → `{ "updated": 3 }`
### `GET /api/notifications/order/{reference}` 🔒
### `GET /api/notifications` 🔒 `ADMIN`

---

## review-service — `:8087`

### `POST /api/reviews` 🔒 `CUSTOMER` | `ADMIN`

```json
{ "orderReference": "FX-20261201-0001", "rating": 5, "comment": "Excellent kottu, very fast." }
```

Before storing anything, this service calls `order-service` and checks that the order exists,
belongs to the reviewer, and has reached `DELIVERED`. It then pushes the new average to
`restaurant-service`.

`404` unknown order · `403` not your order · `409` not delivered yet, or already reviewed.

### `GET /api/reviews/restaurant/{restaurantId}` — public

```json
{ "restaurantId": 1, "average": 4.50, "count": 2, "reviews": [ ... ] }
```

### `GET /api/reviews/mine` 🔒
### `GET /api/reviews` — all reviews
### `PUT /api/reviews/{id}` 🔒 — your own review
### `DELETE /api/reviews/{id}` 🔒 — your own review → `204`

---

## api-gateway — `:8080`

### `GET /api/registry/services` — public

What is registered in Eureka right now, with the instances behind each name.

### `GET /api/registry/routes` — public

The gateway routing table: which path prefix goes to which `lb://SERVICE-NAME`.

### `GET /api/registry/public-routes` — public

Which routes can be called without a token.

---

## Routes that need no token

| Method | Pattern |
| --- | --- |
| `POST` | `/api/auth/register` |
| `POST` | `/api/auth/login` |
| `GET` | `/api/restaurants/**` |
| `GET` | `/api/reviews/**` |
| any | `/ws/**` (the SOAP endpoint and the WSDL) |
| any | `/api/registry/**` |
| any | `/actuator/**` |
| `OPTIONS` | `/**` (CORS pre-flight) |

Everything else is rejected with `401` unless a valid JWT is presented.
