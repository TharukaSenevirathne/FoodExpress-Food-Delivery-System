# Team roles and responsibilities

IS 7108 – Web Service Technology · FoodExpress · 11 members

The brief asks that every student make a meaningful contribution and be able to explain both
their own part **and** the overall web-service implementation. The split below gives each member
one clear area of ownership, plus a named topic they are the group's expert on.

> Fill in the names and registration numbers before submitting.

| # | Member | Owns | Main files |
| --- | --- | --- | --- |
| 1 | | Architecture, gateway and discovery | `api-gateway/`, `discovery-server/` |
| 2 | | Authentication and user service | `user-service/` |
| 3 | | Restaurants and search | `restaurant-service/` (restaurant side) |
| 4 | | Menus and content negotiation | `restaurant-service/` (menu + JSON/XML) |
| 5 | | Order lifecycle | `order-service/` (domain + controller) |
| 6 | | **SOAP payment service** | `payment-service/`, `payment-contract/` |
| 7 | | **SOAP client integration** | `order-service/soap/`, `order-service/client/` |
| 8 | | Delivery service | `delivery-service/` |
| 9 | | Notifications and reviews | `notification-service/`, `review-service/` |
| 10 | | Web client — customer journey | `frontend/` customer pages |
| 11 | | Web client — dashboards and Service Inspector | `frontend/` staff pages, `ServiceInspectorPage` |

---

## What each member should be able to explain

### 1 · Architecture, gateway and discovery

**Code:** `GatewayRoutesConfig.java`, `JwtAuthenticationFilter.java`, `CorsConfig.java`,
`ServiceRegistryController.java`, `DiscoveryServerApplication.java`

- Why there is a gateway at all, and what the client would have to know without one.
- How `lb://ORDER-SERVICE` becomes a real host and port, and who performs that lookup.
- Why the gateway validates the JWT instead of each service doing it.
- Why `X-User-*` headers are stripped from the incoming request before being set.
- What "optional authentication" on public routes means and why it was needed.
- What happens when a service is stopped: lease expiry, and the registry emptying out.

### 2 · Authentication and user service

**Code:** `AuthController.java`, `AuthService.java`, `JwtService.java`, `User.java`,
`PasswordConfig.java`, `UserDataSeeder.java`

- What is inside a JWT, which parts are signed, and why the gateway can trust the claims.
- Why HMAC-SHA256 with a shared secret, and where the secret comes from in deployment.
- Why BCrypt and what salting prevents.
- Why login returns the same message for a wrong email and a wrong password.
- Why `POST` is used for login even though it only reads data.
- Why `ADMIN` cannot be created through registration.

### 3 · Restaurants and search

**Code:** `RestaurantController.java`, `RestaurantService.java`, `Restaurant.java`,
`RestaurantRepository.search(...)`

- How one JPQL query serves four optional filters.
- How ownership is enforced: why an owner cannot edit someone else's restaurant.
- Why `ratingAverage` is stored on the restaurant rather than computed from `review-service`.
- Which HTTP method each operation uses and why (`PUT` for a full replace, `PATCH` for the
  open/closed flag).

### 4 · Menus and content negotiation

**Code:** `MenuItemController.java`, `ContentNegotiationConfig.java`, `MenuResponse.java`,
`RestaurantListResponse.java`, `MenuValidationService.java`

- **The JSON/XML demonstration is this member's to run.** Same URL, different `Accept` header.
- Why list responses are wrapped in an object instead of being a bare array.
- What `@JacksonXmlRootElement` and `@JacksonXmlElementWrapper` do to the output.
- Why `?format=xml` exists alongside the `Accept` header.
- The `menu/validate` endpoint: why the server re-prices the basket and what it rejects.

### 5 · Order lifecycle

**Code:** `OrderService.java`, `OrderStatus.java`, `CustomerOrder.java`, `OrderController.java`

- Walk through `placeOrder` step by step — this is the centrepiece of the demonstration.
- The state machine: which transitions are legal and how 409 is produced.
- Why the client builds its buttons from `allowedNextStatuses` instead of hard-coding them.
- Why a declined payment still produces `201 Created`.
- Which calls are mandatory and which are best effort, and the reasoning.
- How order references (`FX-20261201-0001`) are allocated.

### 6 · SOAP payment service

**Code:** `payments.xsd`, `WebServiceConfig.java`, `PaymentEndpoint.java`,
`PaymentProcessingService.java`, `CardValidator.java`, `PaymentValidationException.java`

- **Open the WSDL during the demonstration and read it.** Show `types`, `message`, `portType`,
  `binding`, `service`, and point out that it was generated from the XSD.
- How `@PayloadRoot` matches the qualified name of the first element in the SOAP body.
- Why every operation is a `POST` to the same URL, unlike REST.
- The Luhn algorithm, in your own words, and what it catches.
- **SOAP Fault versus a declined payment** — the single most likely question.
- Why `elementFormDefault="qualified"` matters and what `@XmlSchema` in `package-info.java` does.
- Why `ProcessPayment` is idempotent per order reference.

### 7 · SOAP client integration

**Code:** `SoapClientConfig.java`, `PaymentSoapClient.java`, `SoapTraceInterceptor.java`,
`SoapTraceSanitizer.java`, `RestaurantClient.java`, `DeliveryClient.java`, `NotificationClient.java`

- What `Jaxb2Marshaller` and `WebServiceTemplate` each do, and how they relate to `RestTemplate`.
- How `marshalSendAndReceive` turns an object into an envelope and back.
- **How the SOAP endpoint is discovered through Eureka rather than configured.**
- How `ClientInterceptor` captures the raw XML, and why a `ThreadLocal` is the right carrier.
- Why the card number is masked before the trace is stored.
- How a `SoapFaultClientException` is told apart from a `WebServiceIOException`, and why they
  map to different outcomes.
- Why `@LoadBalanced` makes `http://RESTAURANT-SERVICE/...` resolvable.

### 8 · Delivery service

**Code:** `DeliveryService.java`, `DeliveryController.java`, `OrderStatusClient.java`,
`Delivery.java`

- How a delivery job comes into existence (it is not created by a user).
- Why creating the same delivery twice is treated as success.
- How two riders pressing "Accept" at the same moment is handled.
- **The consistency decision:** `order-service` is told *before* the local record changes, a
  refusal propagates, an unreachable service does not. Be ready to defend this.
- How `PICKED_UP` and `DELIVERED` map onto order statuses.

### 9 · Notifications and reviews

**Code:** `NotificationService.java`, `ReviewService.java`, `OrderVerificationClient.java`,
`RestaurantRatingClient.java`

- How a notification is raised and why sending is simulated — and exactly what would change to
  make it real.
- Why `readFlag` is not called `read`.
- **Review verification:** three checks against `order-service` before a rating is accepted.
- Why `orderReference` is unique in the database and not only checked in code.
- Why the new average is pushed to `restaurant-service` instead of being read on demand.

### 10 · Web client — customer journey

**Code:** `RestaurantListPage`, `RestaurantDetailPage`, `CartPage`, `CheckoutPage`,
`MyOrdersPage`, `OrderDetailPage`, `CartContext`, `AuthContext`

- Why the basket lives in `localStorage` and why its prices are not trusted by the server.
- What the `api/client.js` wrapper does: base URL, bearer token, error translation.
- How a validation failure from the backend becomes the list under the error box.
- How the checkout handles a decline differently from a transport failure.
- Why the order detail page reads `allowedNextStatuses` from the server.

### 11 · Web client — dashboards and Service Inspector

**Code:** `OwnerDashboardPage`, `RiderDashboardPage`, `AdminDashboardPage`,
`ServiceInspectorPage`, `ProtectedRoute`

- **Drive the Service Inspector during the demonstration** — this page exists for stages 2, 3
  and 6.
- Why route guards in React are convenience and not security.
- How the inspector proves discovery is live (stop a service, refresh, watch it disappear).
- How the JSON and XML panels differ only by one header.
- How to pull up the stored SOAP envelopes for any order.

---

## Shared responsibilities

Every member must be able to answer, regardless of their area:

1. **Which web service technologies does this project use, and where?**
   REST/JSON everywhere, SOAP/XML for payments, WSDL as the payment contract, Eureka for
   discovery, XML as an alternative representation in `restaurant-service`.

2. **Why SOAP for payments and REST for everything else?**
   See [ARCHITECTURE.md §5](ARCHITECTURE.md). Have the comparison table in your head.

3. **Trace one order end to end.** Browser → gateway → order-service → restaurant-service (REST)
   → payment-service (SOAP) → delivery-service → notification-service.

4. **Where is input validated, and what happens when it fails?**

---

## Suggested non-code split

| Task | Suggested owner |
| --- | --- |
| Final report / documentation | Members 1, 5, 6 |
| Slide deck | Members 10, 11 |
| Testing pass before the demo | Members 3, 8, 9 |
| Running the live demonstration | Members 5, 6, 7, 11 |
| Rehearsing likely questions with the group | Member 1 |
