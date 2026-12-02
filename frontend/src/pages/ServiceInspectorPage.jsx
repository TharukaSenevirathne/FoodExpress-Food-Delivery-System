import { useState } from 'react'
import { Link } from 'react-router-dom'
import { registry, restaurants as restaurantsApi, orders as ordersApi } from '../api/endpoints.js'
import { API_BASE_URL } from '../api/client.js'
import { useAsync } from '../hooks/useAsync.js'
import { useAuth } from '../context/AuthContext.jsx'
import { ErrorBox, Spinner, EmptyState, Notice, Field, StatusBadge } from '../components/ui.jsx'

/**
 * The page built for the live demonstration.
 *
 * It shows the three web-service mechanisms the project uses, with live data rather
 * than screenshots:
 *
 *   Discovery  - what is registered in Eureka right now and how the gateway routes
 *   JSON / XML - the same REST resource fetched twice, with different Accept headers
 *   SOAP       - the WSDL, and the real envelopes exchanged for a given order
 */
export default function ServiceInspectorPage() {
  const [tab, setTab] = useState('discovery')

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Service inspector</h1>
          <p>
            A live window onto the web-service layer. Everything below is fetched from the running
            system at <code>{API_BASE_URL}</code>.
          </p>
        </div>
      </div>

      <div className="tabs">
        <button type="button" className={tab === 'discovery' ? 'active' : ''} onClick={() => setTab('discovery')}>
          Service discovery
        </button>
        <button type="button" className={tab === 'formats' ? 'active' : ''} onClick={() => setTab('formats')}>
          JSON and XML
        </button>
        <button type="button" className={tab === 'soap' ? 'active' : ''} onClick={() => setTab('soap')}>
          SOAP contract
        </button>
      </div>

      {tab === 'discovery' ? <DiscoveryTab /> : null}
      {tab === 'formats' ? <FormatsTab /> : null}
      {tab === 'soap' ? <SoapTab /> : null}
    </>
  )
}

/* ------------------------------------------------------------- discovery -- */

function DiscoveryTab() {
  const services = useAsync(() => registry.services(), [])
  const routes = useAsync(() => registry.routes(), [])
  const publicRoutes = useAsync(() => registry.publicRoutes(), [])

  return (
    <>
      <Notice tone="info">
        Each service registers itself with Eureka at start-up. The gateway resolves a logical name
        such as <code>lb://ORDER-SERVICE</code> to a real host and port at request time, so no port
        number is hard coded anywhere in the client or the gateway.
      </Notice>

      <div className="card">
        <div className="card-head">
          <h2>Registered services</h2>
          <button type="button" className="btn btn-secondary btn-sm" onClick={services.reload}>
            Refresh
          </button>
        </div>

        {services.loading ? <Spinner label="Asking Eureka" /> : null}
        <ErrorBox error={services.error} />

        {services.data ? (
          <>
            <p className="faint">
              {services.data.length} services registered &middot; try stopping one with{' '}
              <code>stop-all.ps1</code> and refreshing.
            </p>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Service</th>
                    <th>Instances</th>
                    <th>Address</th>
                  </tr>
                </thead>
                <tbody>
                  {services.data
                    .slice()
                    .sort((a, b) => a.serviceId.localeCompare(b.serviceId))
                    .map((service) => (
                      <tr key={service.serviceId}>
                        <td>
                          <span className="service-dot" />
                          {service.serviceId}
                        </td>
                        <td>{service.instanceCount}</td>
                        <td className="mono faint">
                          {service.instances.map((instance) => instance.uri).join(', ')}
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          </>
        ) : null}
      </div>

      <div className="card">
        <h2>Gateway routing table</h2>
        <p className="faint">
          Defined in <code>GatewayRoutesConfig.java</code> &middot; served by{' '}
          <code>GET /api/registry/routes</code>
        </p>

        {routes.loading ? <Spinner /> : null}
        <ErrorBox error={routes.error} />

        {(routes.data ?? []).map((route) => (
          <div className="endpoint-row" key={route.id}>
            <span className="method method-ANY">{route.id}</span>
            <span className="endpoint-path">{route.predicates.join(' ')}</span>
            <span className="endpoint-note">&rarr; {route.target}</span>
          </div>
        ))}
      </div>

      <div className="card">
        <h2>Routes that need no token</h2>
        <p className="faint">
          Everything else is rejected by the gateway with HTTP 401 unless a valid JWT is presented.
        </p>

        {(publicRoutes.data ?? []).map((route) => (
          <div className="endpoint-row" key={`${route.method}-${route.pattern}`}>
            <span className={`method method-${route.method}`}>{route.method}</span>
            <span className="endpoint-path">{route.pattern}</span>
          </div>
        ))}
      </div>
    </>
  )
}

/* --------------------------------------------------------------- formats -- */

function FormatsTab() {
  const [restaurantId, setRestaurantId] = useState(1)
  const { data: list } = useAsync(() => restaurantsApi.search(), [])

  const json = useAsync(() => restaurantsApi.byId(restaurantId), [restaurantId])
  const xml = useAsync(() => restaurantsApi.byIdAsXml(restaurantId), [restaurantId])

  return (
    <>
      <Notice tone="info">
        Both panels below request the <strong>same URL</strong>,{' '}
        <code>GET /api/restaurants/{restaurantId}</code>. The only difference is the HTTP{' '}
        <code>Accept</code> header. restaurant-service renders whichever representation was asked
        for, which is content negotiation working exactly as HTTP defines it.
      </Notice>

      <div className="card">
        <Field label="Restaurant">
          <select value={restaurantId} onChange={(event) => setRestaurantId(Number(event.target.value))}>
            {(list?.restaurants ?? []).map((restaurant) => (
              <option key={restaurant.id} value={restaurant.id}>
                {restaurant.name}
              </option>
            ))}
          </select>
        </Field>
      </div>

      <div className="split" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))' }}>
        <div className="card">
          <div className="card-head">
            <h3>Accept: application/json</h3>
            <span className="badge badge-info">JSON</span>
          </div>
          {json.loading ? <Spinner /> : null}
          <ErrorBox error={json.error} />
          {json.data ? <pre className="xml-block">{JSON.stringify(json.data, null, 2)}</pre> : null}
        </div>

        <div className="card">
          <div className="card-head">
            <h3>Accept: application/xml</h3>
            <span className="badge badge-accent">XML</span>
          </div>
          {xml.loading ? <Spinner /> : null}
          <ErrorBox error={xml.error} />
          {xml.data ? <pre className="xml-block">{indentXml(xml.data)}</pre> : null}
        </div>
      </div>

      <div className="card">
        <h3>Try it outside the application</h3>
        <p className="faint">These work in a terminal or straight in the browser address bar.</p>
        <pre className="xml-block">{`curl ${API_BASE_URL}/api/restaurants/${restaurantId} -H "Accept: application/json"
curl ${API_BASE_URL}/api/restaurants/${restaurantId} -H "Accept: application/xml"

${API_BASE_URL}/api/restaurants/${restaurantId}?format=xml`}</pre>
      </div>
    </>
  )
}

/* ------------------------------------------------------------------ soap -- */

function SoapTab() {
  const { isLoggedIn } = useAuth()
  const endpoint = useAsync(() => ordersApi.paymentEndpoint(), [])

  return (
    <>
      <Notice tone="info">
        Payments are the one part of this platform that is <strong>not</strong> REST. The payment
        service is contract first: <code>payments.xsd</code> defines the messages, Spring Web
        Services generates the WSDL from that schema, and order-service calls it with a SOAP
        envelope over HTTP POST.
      </Notice>

      <div className="card">
        <div className="card-head">
          <h2>Where the service is</h2>
          <span className="faint">resolved through Eureka</span>
        </div>

        {endpoint.loading ? <Spinner /> : null}
        <ErrorBox error={endpoint.error} />

        {endpoint.data?.registered === false ? (
          <Notice tone="warning">{endpoint.data.message}</Notice>
        ) : null}

        {endpoint.data?.registered ? (
          <>
            <div className="endpoint-row">
              <span className="method method-SOAP">SOAP</span>
              <span className="endpoint-path">{endpoint.data.endpoint}</span>
              <span className="endpoint-note">every operation is an HTTP POST to this one URL</span>
            </div>
            <div className="endpoint-row">
              <span className="method method-GET">WSDL</span>
              <span className="endpoint-path">
                <a href={endpoint.data.wsdl} target="_blank" rel="noreferrer">
                  {endpoint.data.wsdl}
                </a>
              </span>
              <span className="endpoint-note">open it to show the generated contract</span>
            </div>
            <div className="endpoint-row">
              <span className="method method-ANY">NS</span>
              <span className="endpoint-path">{endpoint.data.namespace}</span>
            </div>

            <h3 style={{ marginTop: 16 }}>Operations</h3>
            {endpoint.data.operations.map((operation) => (
              <div className="endpoint-row" key={operation}>
                <span className="method method-SOAP">op</span>
                <span className="endpoint-path">{operation}</span>
                <span className="endpoint-note">{OPERATION_NOTES[operation]}</span>
              </div>
            ))}
          </>
        ) : null}
      </div>

      {isLoggedIn ? <SoapTraceBrowser /> : (
        <div className="card">
          <EmptyState title="Sign in to inspect a real exchange">
            <Link to="/login">Sign in</Link> as a customer to see the exact SOAP envelopes that were
            exchanged when an order was paid for.
          </EmptyState>
        </div>
      )}
    </>
  )
}

const OPERATION_NOTES = {
  ProcessPayment: 'called at checkout to authorise the amount',
  GetPaymentStatus: 'look a payment up by transaction id or order reference',
  RefundPayment: 'called when a paid order is cancelled',
}

/** Pick one of your own orders and read the envelopes stored against it. */
function SoapTraceBrowser() {
  const { data: orders, error, loading } = useAsync(() => ordersApi.mine(), [])
  const [selectedId, setSelectedId] = useState(null)

  const trace = useAsync(
    () => (selectedId ? ordersApi.soapTrace(selectedId) : Promise.resolve(null)),
    [selectedId],
  )

  if (loading) return <Spinner label="Loading your orders" />
  if (error) return <ErrorBox error={error} />

  const traceable = (orders ?? []).filter((order) => order.soapTraceAvailable)

  if (traceable.length === 0) {
    return (
      <div className="card">
        <EmptyState title="No payment has been made from this account yet">
          Place an order and come back: the envelopes are stored against it.
        </EmptyState>
      </div>
    )
  }

  return (
    <div className="card">
      <div className="card-head">
        <h2>A real exchange</h2>
        <span className="faint">
          <code>GET /api/payments/orders/{selectedId ?? '{id}'}/soap-trace</code>
        </span>
      </div>

      <Field label="Order">
        <select value={selectedId ?? ''} onChange={(event) => setSelectedId(Number(event.target.value))}>
          <option value="" disabled>
            Choose an order
          </option>
          {traceable.map((order) => (
            <option key={order.id} value={order.id}>
              {order.orderReference} - {order.restaurantName} - {order.paymentStatus}
            </option>
          ))}
        </select>
      </Field>

      {trace.loading ? <Spinner label="Loading the envelopes" /> : null}
      <ErrorBox error={trace.error} />

      {trace.data ? (
        <>
          <p className="faint">
            Operation <strong>{trace.data.soapAction}</strong> &middot; result{' '}
            <StatusBadge status={trace.data.paymentStatus} /> &middot; transaction{' '}
            <code>{trace.data.paymentTransactionId ?? 'none'}</code>. The card number is stored in
            masked form only.
          </p>

          <h3 style={{ marginTop: 14 }}>Request</h3>
          <pre className="xml-block">{indentXml(trace.data.requestXml)}</pre>

          <h3 style={{ marginTop: 14 }}>Response</h3>
          <pre className="xml-block">{indentXml(trace.data.responseXml)}</pre>
        </>
      ) : null}
    </div>
  )
}

/** Breaks a single-line XML document onto indented lines so it can be read. */
function indentXml(xml) {
  if (!xml) return ''

  let depth = 0
  return xml
    .replace(/></g, '>\n<')
    .split('\n')
    .map((line) => {
      const trimmed = line.trim()
      if (trimmed.startsWith('</')) depth = Math.max(0, depth - 1)

      const indented = '  '.repeat(depth) + trimmed

      const hasInlineClose = /^<[^/!?][^>]*>.*<\/[^>]+>$/.test(trimmed)
      const selfClosing = trimmed.endsWith('/>') || trimmed.startsWith('<?')
      if (trimmed.startsWith('<') && !trimmed.startsWith('</') && !selfClosing && !hasInlineClose) {
        depth += 1
      }

      return indented
    })
    .join('\n')
}
