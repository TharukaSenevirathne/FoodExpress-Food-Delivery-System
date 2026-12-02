# Live demonstration script

IS 7108 – Web Service Technology · FoodExpress

Follows the seven stages in section 6 of the project guidelines. Target: **20–25 minutes**,
leaving room for questions.

The brief is explicit that *"a demonstration that only shows the user interface without
explaining the underlying web-service implementation is not sufficient"*. Stages 5 and 6 carry
the most marks — do not let the pretty screens eat their time.

---

## Before the room fills up

Twenty minutes before, not two:

```powershell
cd "path\to\web services"
.\scripts\start-all.ps1          # wait for all nine "UP" lines
cd frontend
npm run dev
```

Checklist:

- [ ] All nine services report **UP**.
- [ ] http://localhost:8761 lists eight registered applications.
- [ ] http://localhost:8084/ws/payments.wsdl renders XML.
- [ ] http://localhost:5173 shows three restaurants.
- [ ] Log in once as the customer to confirm the seed data loaded.
- [ ] **Delete `backend\data\` and restart** if you want a clean order history. Seed data
      reloads automatically.

Tabs to have open, in this order:

1. The web client — http://localhost:5173
2. Service Inspector — http://localhost:5173/inspector
3. Eureka — http://localhost:8761
4. The WSDL — http://localhost:8084/ws/payments.wsdl
5. Your IDE, with `OrderService.java` and `PaymentEndpoint.java` already open

Zoom the editor font. Nobody at the back can read 12pt.

---

## Stage 1 — Project introduction  (~2 min) · *Member 1*

> "FoodExpress is a food ordering and delivery platform. Customers browse restaurants and order;
> restaurant owners manage their menu and accept orders; riders deliver them; an administrator
> oversees the platform.
>
> We chose this domain because one realistic action — placing an order — naturally touches
> several independent systems: a catalogue, a payment network, a delivery operation and a
> notification channel. That gave us a genuine reason to use web services rather than bolting
> them on."

Name the four user types and the main functions. Keep it short.

---

## Stage 2 — System overview  (~3 min) · *Member 1, with Member 11 driving*

Open the **Service Inspector → Service discovery** tab.

> "There are nine Spring Boot processes. One is a Eureka registry, one is an API gateway, and
> seven are business services. Each has its own database; none of them share a schema."

Point at the live table.

> "This list is not hard-coded. It is what Eureka reports right now, fetched through the gateway.
> Each service registered itself on start-up."

Scroll to the routing table.

> "The gateway routes by **service name**, not by host and port. `lb://ORDER-SERVICE` means
> 'ask the registry where order-service is'. No port number of a business service appears
> anywhere in the client or in the gateway."

**The moment that lands:** have someone run `.\scripts\stop-all.ps1 -Force` on one service — or
prepare by stopping `review-service` beforehand — then press **Refresh**. The service disappears
from the registry. Start it again and it comes back.

---

## Stage 3 — Web service technology used  (~3 min) · *Member 6*

> "We use two styles deliberately, not accidentally.
>
> Everything in the platform is **RESTful and exchanges JSON** — resources addressed by URL,
> HTTP methods carrying the meaning of each operation.
>
> Payments are different. `payment-service` is a **SOAP web service with a WSDL contract**. We
> chose that on purpose: payment networks are the classic SOAP domain, where a formal, machine-
> readable contract, strongly typed messages and standardised faults matter more than
> convenience. It also lets us show both styles in one system and compare them honestly."

Switch to the **JSON and XML** tab of the inspector.

> "Before the SOAP part — data format is a separate question from architectural style. Both
> panels here request the *same URL*. The only difference is the HTTP `Accept` header.
> `restaurant-service` renders JSON or XML on demand. That is content negotiation, exactly as
> HTTP defines it."

Then open the **WSDL tab**.

> "This is the contract for the payment service. We did not write it by hand — we wrote the XSD
> schema, and Spring Web Services generates the WSDL from it at start-up, so the published
> description can never drift from what the service actually accepts."

Scroll to `wsdl:portType` and read out the three operations: `ProcessPayment`,
`GetPaymentStatus`, `RefundPayment`. Point out `wsdl:message` referring to the schema elements.

---

## Stage 4 — Working demonstration  (~5 min) · *Members 10 and 11*

Move quickly. The marks are in stages 5 and 6.

1. **Browse** — home page, filter by cuisine, open **Spice Hut**.
2. **Order** — add 2 × Chicken Kottu and 1 × Rice and Curry, open the basket, go to checkout.
3. **Pay** — leave the authorised test card, press **Place order**.
   - Land on the order page: `CONFIRMED`, `AUTHORIZED`, a transaction id.
   - **Stop here and say:** *"That single click just made four service calls, one of them SOAP.
     We will open it up in a moment."*
4. **Restaurant side** — sign in as `owner.spicehut@example.com`, show the order in the queue,
   press **Preparing**, then **Ready for pickup**.
5. **Rider side** — sign in as `rider.sunil@example.com`, accept the job, **Picked up**,
   **Delivered**.
6. **Back to the customer** — the order now shows `DELIVERED`, the bell has notifications, and
   a review form has appeared. Leave a 5-star review.
7. **Home page** — Spice Hut now shows the rating. *"review-service pushed that average to
   restaurant-service."*
8. **Admin** — sign in as `admin@foodexpress.lk`, show the platform totals.

### A failure worth showing (30 seconds, high value)

Place a second order with the **insufficient funds** card.

> "The order was still created, with status `PAYMENT_FAILED` and the reason the payment service
> gave. We kept it deliberately, so the customer can see what happened and so the failed SOAP
> exchange is still there to inspect."

---

## Stage 5 — Code explanation  (~5 min) · *Members 5, 6 and 7*

### 5a · Where the SOAP service is implemented — *Member 6*

Open **`payment-service/.../endpoint/PaymentEndpoint.java`**.

> "This is the server side of the WSDL. There is no URL per operation and no HTTP verb involved.
> Spring reads the name of the first element in the SOAP body — here
> `{http://foodexpress.sab.ac.lk/payments}ProcessPaymentRequest` — and matches it against these
> `@PayloadRoot` annotations. JAXB then unmarshals the XML into the parameter.
>
> That is the fundamental difference from REST: in REST the URL and the method identify the
> operation; in SOAP the *message* does."

Open **`WebServiceConfig.java`**.

> "Three beans matter. `MessageDispatcherServlet` is a second servlet at `/ws/*` that understands
> SOAP envelopes — which is how one process can speak SOAP while the other seven speak REST.
> `paymentsSchema` loads our XSD. `DefaultWsdl11Definition` generates the WSDL from it."

Open **`PaymentProcessingService.java`**, scroll to `validateContract` and `declineReasonFor`.

> "Two different failure kinds. A missing card number raises a `PaymentValidationException`,
> annotated `@SoapFault` — the client gets a real SOAP Fault, because the *message* was unusable.
> A card that fails the Luhn checksum is **not** a fault: the service did its job correctly and
> the answer is simply 'declined'. Confusing those two is the mistake we were most careful to
> avoid."

### 5b · Where the SOAP service is consumed — *Member 7*

Open **`order-service/.../soap/PaymentSoapClient.java`**.

> "`marshalSendAndReceive` does the whole exchange: marshal the object into the SOAP body, POST
> the envelope, read the reply, unmarshal it.
>
> Look at `resolveEndpoint`. The URL is not configured. We ask Eureka where `PAYMENT-SERVICE`
> is and append `/ws`. **Service discovery applies to our SOAP call as much as to the REST
> ones** — nothing in this file knows about port 8084."

Then `SoapTraceInterceptor.java`, briefly.

> "This interceptor sits on the wire and copies both envelopes, which is how we can show you the
> real XML in a moment rather than a screenshot."

### 5c · The orchestration — *Member 5*

Open **`order-service/.../service/OrderService.java`** at `placeOrder`.

Walk the five numbered steps in the comment:

> "Step 1 is a REST call to restaurant-service. Notice what we send: **menu item ids and
> quantities only**. No prices. The browser does not get to say what anything costs — we ask the
> service that owns the menu, and use the prices it returns.
>
> Step 3 is the SOAP call.
>
> Steps 4 and 5 are best effort. By then the customer has been charged and the kitchen has the
> order, so a notification that fails to store must not roll the order back. That is a decision,
> not an oversight."

If there is time, open `OrderStatus.java` and show `allowedNext()`.

> "The state machine lives here, on the server. The dashboard buttons are built from the
> `allowedNextStatuses` the API returns, so the rules exist in exactly one place."

---

## Stage 6 — Request / response demonstration  (~4 min) · *Member 11 driving, Member 7 explaining*

**This is the stage the brief singles out. Do not rush it.**

Go to the order page from stage 4 and press **Show the SOAP envelopes**.

> "This is not a mock-up. These are the exact bytes that travelled between order-service and
> payment-service for this order, captured by the interceptor and stored against the order."

Walk the **request**:

- `<SOAP-ENV:Envelope>` — the envelope
- `<SOAP-ENV:Header/>` — empty here; headers would carry security or routing data
- `<SOAP-ENV:Body>` — the payload
- `<ns2:ProcessPaymentRequest>` — the element that selects the operation; the `ns2` prefix is our
  namespace `http://foodexpress.sab.ac.lk/payments`
- the typed fields: `amount` is `xs:decimal`, `method` is a restricted enumeration

> "And notice `cardNumber`: it is masked. The real number went over the wire, but we strip it
> before storing the trace — a full card number must never be persisted, and it certainly should
> not be on a projector."

Walk the **response**: `status`, `transactionId`, `authorizationCode`, `processedAt`.

> "`AUTHORIZED` is what told order-service to move the order to `CONFIRMED`."

Now switch to the **failed order** and show its trace.

> "Same operation, `DECLINED`, with the bank's reason. A normal SOAP response, not a fault."

### Then the live request, outside the application

Have this ready in a terminal — it proves the service is a real, independent web service:

```bash
curl -X POST http://localhost:8084/ws ^
  -H "Content-Type: text/xml; charset=utf-8" ^
  --data-binary "@docs/requests/soap-process-payment.xml"
```

> "Nothing of ours is involved here — just an HTTP POST with an XML body, the way any SOAP client
> in any language would call it."

Finish with REST for contrast, in the browser address bar:

```
http://localhost:8080/api/restaurants/1
http://localhost:8080/api/restaurants/1?format=xml
```

> "Same resource, same URL, two representations."

---

## Stage 7 — Questions  (~5 min) · *everyone*

Each member answers for their own area. See [TEAM-ROLES.md](TEAM-ROLES.md) for what each person
should be ready for.

### Questions to expect, and honest answers

**"Why SOAP for payments and REST for the rest?"**
Payment networks are the classic SOAP domain: a formal machine-readable contract, strongly typed
messages, standardised faults. It also let us demonstrate and compare both styles in one system.

**"Is the WSDL hand-written?"**
No. We wrote `payments.xsd`; Spring Web Services generates the WSDL from it at start-up. That is
why the description cannot drift from the implementation.

**"Did you generate the client classes from the WSDL?"**
The JAXB classes mirror the XSD and live in a shared `payment-contract` module, so both ends bind
to one definition. In a cross-organisation scenario the client would run `wsimport` or `xjc`
against the published WSDL and get exactly these classes.

**"What happens if payment-service is down?"**
`WebServiceIOException` becomes HTTP 503 with a clear message, and no order is confirmed. That is
deliberately different from a 409, which means the request itself was refused. *(You can
demonstrate this: stop payment-service and try to check out.)*

**"How do you stop someone tampering with prices?"**
The checkout carries no prices at all, only item ids and quantities. Every amount is recalculated
by restaurant-service from its own database. Editing the basket in `localStorage` changes nothing.

**"Why does a declined payment return 201?"**
Because the order resource really was created. Throwing would roll the transaction back and erase
the attempt along with its SOAP trace. The client checks `status`, not the HTTP code.

**"Is this secure enough for production?"**
No, and we can say exactly why: the JWT secret has a development default, the internal
service-to-service endpoints are not separately authenticated, and there is no token revocation.
See ARCHITECTURE.md §8.

**"Why not one application instead of nine?"**
A single application would demonstrate no web services at all. The network boundaries are the
thing being assessed.

**"What would you do differently?"**
Add a message broker so notifications are asynchronous, containerise the services, and write an
automated test suite — the system was verified end to end by hand.

---

## Timing

| Stage | Minutes | Who |
| --- | --- | --- |
| 1 Introduction | 2 | 1 |
| 2 System overview | 3 | 1, 11 |
| 3 Technology used | 3 | 6 |
| 4 Working demonstration | 5 | 10, 11 |
| **5 Code explanation** | **5** | 5, 6, 7 |
| **6 Request / response** | **4** | 7, 11 |
| 7 Questions | 5 | all |

If you are running late, cut stage 4, not stages 5 and 6.

---

## If something breaks on the day

| Symptom | Fix |
| --- | --- |
| A page shows "Cannot reach the API gateway" | The gateway is down. `.\scripts\start-all.ps1 -SkipBuild` |
| 503 on checkout | `restaurant-service` or `payment-service` is down — check `logs\` |
| A service is missing from the inspector | Give Eureka ten seconds and refresh; registry refresh is every 5 s |
| Login fails for every account | The user database never seeded. Stop everything, delete `backend\data\`, restart |
| Port already in use | `.\scripts\stop-all.ps1 -Force`, then start again |
| The frontend will not start | `cd frontend; npm install` |

Keep a terminal open on `logs\order-service.log` — it narrates every call it makes.
