# Ready-made requests

Everything here runs against the system started by `scripts/start-all.ps1`.

| File | What it is |
| --- | --- |
| [`foodexpress.http`](foodexpress.http) | The full REST collection — open in VS Code (REST Client extension) or IntelliJ and click *Send Request*. Includes the SOAP calls too. |
| [`soap-process-payment.xml`](soap-process-payment.xml) | `ProcessPayment` with a card that is **authorised** |
| [`soap-process-payment-declined.xml`](soap-process-payment-declined.xml) | `ProcessPayment` that the bank **declines** (normal response, not a fault) |
| [`soap-process-payment-fault.xml`](soap-process-payment-fault.xml) | `ProcessPayment` that produces a **SOAP Fault** (contract broken) |
| [`soap-get-payment-status.xml`](soap-get-payment-status.xml) | `GetPaymentStatus` by order reference |
| [`soap-refund-payment.xml`](soap-refund-payment.xml) | `RefundPayment` — edit the transaction id first |

---

## Sending a SOAP envelope with curl

From the project root:

```bash
curl -X POST http://localhost:8084/ws \
     -H "Content-Type: text/xml; charset=utf-8" \
     --data-binary "@docs/requests/soap-process-payment.xml"
```

PowerShell needs backticks instead of backslashes for line continuation:

```powershell
curl.exe -X POST http://localhost:8084/ws `
     -H "Content-Type: text/xml; charset=utf-8" `
     --data-binary "@docs/requests/soap-process-payment.xml"
```

> Use `curl.exe`, not `curl`, in PowerShell — `curl` is an alias for
> `Invoke-WebRequest`, which does not understand these flags.

The same envelopes also work against the gateway on `http://localhost:8080/ws`, which proves the
SOAP service is reachable through the same host and port as the REST API.

### Expected results

| File | Result |
| --- | --- |
| `soap-process-payment.xml` | `<status>AUTHORIZED</status>` with a transaction id |
| `soap-process-payment-declined.xml` | `<status>DECLINED</status>`, "insufficient funds" |
| `soap-process-payment-fault.xml` | `<SOAP-ENV:Fault>`, "cardNumber is required for a CARD payment" |
| `soap-get-payment-status.xml` | the payment made by the first file |
| `soap-refund-payment.xml` | `<status>REFUNDED</status>` once a real transaction id is in it |

The difference between the second and third rows is the one to be ready to explain: a **decline**
is a valid business answer, a **fault** means the message itself was unusable.

---

## Reading the WSDL

```
http://localhost:8084/ws/payments.wsdl
```

It is generated at start-up from `backend/payment-contract/src/main/resources/payments.xsd`, so
it always matches what the service accepts. Worth pointing out while it is on screen:

- `wsdl:types` — the schema, inlined
- `wsdl:message` — one per request and response element
- `wsdl:portType` — the three operations
- `wsdl:binding` — document/literal over HTTP
- `wsdl:service` — the address, rewritten to whichever host you fetched it from

---

## Importing into Postman or SoapUI

**Postman** — `File → Import → Raw text`, paste a block from `foodexpress.http`, or simply point
Postman at the URLs in [`../API-REFERENCE.md`](../API-REFERENCE.md). For the SOAP calls choose
`POST`, body type `raw` with `XML`, and set `Content-Type: text/xml; charset=utf-8`.

**SoapUI** — create a new SOAP project and give it the WSDL URL above. SoapUI reads the contract
and generates a sample request for each of the three operations, which is itself a good thing to
show: it proves the WSDL is a real, machine-readable description and not documentation we wrote
by hand.
