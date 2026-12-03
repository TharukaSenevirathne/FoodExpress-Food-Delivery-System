import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import {
  orders as ordersApi,
  deliveries as deliveriesApi,
  reviews as reviewsApi,
  users as usersApi,
} from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import { useAuth } from '../context/AuthContext.jsx'
import {
  ErrorBox,
  Spinner,
  Money,
  StatusBadge,
  Notice,
  Field,
  formatDateTime,
  humanise,
} from '../components/ui.jsx'

const ORDER_STEPS = ['CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'OUT_FOR_DELIVERY', 'DELIVERED']

/**
 * One order: what was bought, where it is, how it was paid for.
 *
 * The payment panel can reveal the exact SOAP envelopes that order-service
 * exchanged with payment-service for this order. That is the screen to use for the
 * request/response stage of the live demonstration.
 */
export default function OrderDetailPage() {
  const { id } = useParams()
  const { user, hasRole } = useAuth()
  const canAssignDelivery = hasRole('ADMIN', 'RESTAURANT_OWNER')

  const { data: order, error, loading, reload } = useAsync(() => ordersApi.byId(id), [id])
  const { data: delivery, reload: reloadDelivery } = useAsync(
    () => (order ? deliveriesApi.byOrderReference(order.orderReference).catch(() => null) : Promise.resolve(null)),
    [order?.orderReference],
  )
  const { data: riderList } = useAsync(
    () => (canAssignDelivery ? usersApi.list('RIDER') : Promise.resolve([])),
    [canAssignDelivery],
  )
  const activeRiders = (riderList ?? []).filter((rider) => rider.active)

  const [selectedRiderId, setSelectedRiderId] = useState('')
  const [actionError, setActionError] = useState(null)
  const [busy, setBusy] = useState(false)

  if (loading) return <Spinner label="Loading order" />
  if (error) return <ErrorBox error={error} />
  if (!order) return null

  const cancel = async () => {
    const reason = window.prompt('Why are you cancelling this order?')
    if (!reason) return

    setBusy(true)
    setActionError(null)
    try {
      await ordersApi.cancel(order.id, reason)
      await reload()
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusy(false)
    }
  }

  const canCancel = order.allowedNextStatuses?.includes('CANCELLED')
  const currentStep = ORDER_STEPS.indexOf(order.status)

  const assignRider = async () => {
    if (!delivery) return
    const riderId = Number(selectedRiderId || delivery.riderId || activeRiders[0]?.id)
    if (!riderId) return
    setBusy(true)
    setActionError(null)
    try {
      await deliveriesApi.assign(delivery.id, riderId)
      await reloadDelivery()
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <p className="faint" style={{ marginBottom: 10 }}>
        <Link to="/orders">My orders</Link> / {order.orderReference}
      </p>

      <div className="page-head">
        <div>
          <h1>
            {order.orderReference} <StatusBadge status={order.status} />
          </h1>
          <p>
            {order.restaurantName} &middot; placed {formatDateTime(order.placedAt)}
          </p>
        </div>

        {canCancel ? (
          <button type="button" className="btn btn-danger btn-sm" onClick={cancel} disabled={busy}>
            {busy ? 'Cancelling...' : 'Cancel order'}
          </button>
        ) : null}
      </div>

      <ErrorBox error={actionError} onDismiss={() => setActionError(null)} />

      {order.status === 'CANCELLED' ? (
        <Notice tone="warning">
          Cancelled: {order.cancellationReason}
          {order.paymentStatus === 'REFUNDED'
            ? ' The payment was refunded through the RefundPayment SOAP operation.'
            : ''}
        </Notice>
      ) : null}

      {order.status === 'PAYMENT_FAILED' ? (
        <Notice tone="danger">Payment failed: {order.paymentMessage}</Notice>
      ) : null}

      <div className="split">
        <div>
          <div className="card">
            <h2>Items</h2>
            {order.items.map((item) => (
              <div className="totals-row" key={item.menuItemId}>
                <span>
                  {item.quantity} &times; {item.name}{' '}
                  <span className="faint">
                    (<Money value={item.unitPrice} /> each)
                  </span>
                </span>
                <Money value={item.lineTotal} />
              </div>
            ))}

            <div className="totals">
              <div className="totals-row">
                <span>Items</span>
                <Money value={order.itemsTotal} />
              </div>
              <div className="totals-row">
                <span>Delivery</span>
                <Money value={order.deliveryFee} />
              </div>
              <div className="totals-row">
                <span>Service charge</span>
                <Money value={order.serviceCharge} />
              </div>
              <div className="totals-row grand">
                <span>Total paid</span>
                <Money value={order.totalAmount} />
              </div>
            </div>
          </div>

          <PaymentPanel order={order} />

          {order.status === 'DELIVERED' && user?.id === order.customerId ? (
            <ReviewPanel order={order} />
          ) : null}
        </div>

        <aside>
          <div className="card">
            <h3>Progress</h3>
            {order.status === 'CANCELLED' || order.status === 'PAYMENT_FAILED' ? (
              <p className="muted" style={{ fontSize: '0.88rem' }}>
                This order did not continue past <StatusBadge status={order.status} />.
              </p>
            ) : (
              <ul className="timeline">
                {ORDER_STEPS.map((step, index) => (
                  <li
                    key={step}
                    className={index < currentStep ? 'done' : index === currentStep ? 'current' : ''}
                  >
                    <div className="timeline-label">{humanise(step)}</div>
                    {index === currentStep ? (
                      <div className="timeline-time">{formatDateTime(order.updatedAt)}</div>
                    ) : null}
                  </li>
                ))}
              </ul>
            )}
            <p className="faint" style={{ margin: '10px 0 0' }}>
              Estimated {order.estimatedMinutes} minutes from confirmation.
            </p>
          </div>

          <div className="card">
            <h3>Delivery</h3>
            <dl className="kv">
              <dt>Address</dt>
              <dd>{order.deliveryAddress}</dd>
              {order.deliveryNote ? (
                <>
                  <dt>Note</dt>
                  <dd>{order.deliveryNote}</dd>
                </>
              ) : null}
              <dt>Job status</dt>
              <dd>
                {delivery ? <StatusBadge status={delivery.status} /> : <span className="faint">not created</span>}
              </dd>
              {delivery?.riderName ? (
                <>
                  <dt>Rider</dt>
                  <dd>{delivery.riderName}</dd>
                </>
              ) : null}
            </dl>
            {canAssignDelivery &&
            delivery &&
            ['PENDING_ASSIGNMENT', 'ASSIGNED'].includes(delivery.status) &&
            activeRiders.length > 0 ? (
              <div className="assign-inline" style={{ marginTop: 12 }}>
                <select
                  aria-label="Assign delivery rider"
                  value={selectedRiderId || delivery.riderId || activeRiders[0].id}
                  onChange={(e) => setSelectedRiderId(e.target.value)}
                >
                  {activeRiders.map((rider) => (
                    <option key={rider.id} value={rider.id}>
                      {rider.fullName}
                    </option>
                  ))}
                </select>
                <button type="button" className="btn btn-primary btn-sm" disabled={busy} onClick={assignRider}>
                  {delivery.riderId ? 'Reassign rider' : 'Assign rider'}
                </button>
              </div>
            ) : null}
            <p className="faint" style={{ margin: '10px 0 0' }}>
              From delivery-service &middot; <code>GET /api/deliveries/order/{order.orderReference}</code>
            </p>
          </div>
        </aside>
      </div>
    </>
  )
}

/** Payment summary with the raw SOAP envelopes behind a toggle. */
function PaymentPanel({ order }) {
  const [showTrace, setShowTrace] = useState(false)
  const { data: trace, error, loading } = useAsync(
    () => (showTrace ? ordersApi.soapTrace(order.id) : Promise.resolve(null)),
    [showTrace, order.id],
  )

  return (
    <div className="card">
      <div className="card-head">
        <h2>Payment</h2>
        <span className="faint">payment-service &middot; SOAP</span>
      </div>

      <dl className="kv">
        <dt>Method</dt>
        <dd>{humanise(order.paymentMethod ?? '')}</dd>
        <dt>Status</dt>
        <dd>
          <StatusBadge status={order.paymentStatus} />
        </dd>
        <dt>Transaction</dt>
        <dd className="mono">{order.paymentTransactionId ?? '-'}</dd>
        <dt>Message</dt>
        <dd>{order.paymentMessage}</dd>
      </dl>

      {order.soapTraceAvailable ? (
        <>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            style={{ marginTop: 12 }}
            onClick={() => setShowTrace((current) => !current)}
          >
            {showTrace ? 'Hide the SOAP envelopes' : 'Show the SOAP envelopes'}
          </button>

          {showTrace ? (
            <div style={{ marginTop: 14 }}>
              {loading ? <Spinner label="Loading the trace" /> : null}
              <ErrorBox error={error} />

              {trace ? (
                <>
                  <p className="faint">
                    Operation <strong>{trace.soapAction}</strong> sent to {trace.endpointHint}. The
                    card number is stored masked.
                  </p>

                  <h4 style={{ marginTop: 14 }}>Request envelope</h4>
                  <pre className="xml-block">{formatXml(trace.requestXml)}</pre>

                  <h4 style={{ marginTop: 14 }}>Response envelope</h4>
                  <pre className="xml-block">{formatXml(trace.responseXml)}</pre>
                </>
              ) : null}
            </div>
          ) : null}
        </>
      ) : (
        <p className="faint" style={{ marginTop: 10, marginBottom: 0 }}>
          No SOAP trace was recorded for this order.
        </p>
      )}
    </div>
  )
}

/** Writing a review, which review-service verifies against this order. */
function ReviewPanel({ order }) {
  const [rating, setRating] = useState(5)
  const [comment, setComment] = useState('')
  const [done, setDone] = useState(false)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await reviewsApi.create({ orderReference: order.orderReference, rating: Number(rating), comment })
      setDone(true)
    } catch (caught) {
      setError(caught)
    } finally {
      setBusy(false)
    }
  }

  if (done) {
    return (
      <div className="card">
        <Notice tone="success">
          Thank you. review-service stored your rating and pushed the new average to
          restaurant-service.
        </Notice>
      </div>
    )
  }

  return (
    <div className="card">
      <div className="card-head">
        <h2>Rate {order.restaurantName}</h2>
        <span className="faint">review-service</span>
      </div>

      <ErrorBox error={error} onDismiss={() => setError(null)} />

      <form onSubmit={submit}>
        <Field label="Rating">
          <select value={rating} onChange={(event) => setRating(event.target.value)}>
            {[5, 4, 3, 2, 1].map((value) => (
              <option key={value} value={value}>
                {'★'.repeat(value)} ({value})
              </option>
            ))}
          </select>
        </Field>

        <Field label="Comment" hint="Optional, up to 1000 characters">
          <textarea
            value={comment}
            maxLength={1000}
            onChange={(event) => setComment(event.target.value)}
            placeholder="How was the food and the delivery?"
          />
        </Field>

        <button type="submit" className="btn btn-primary" disabled={busy}>
          {busy ? 'Sending...' : 'Submit review'}
        </button>
      </form>
    </div>
  )
}

/**
 * Puts each XML element on its own indented line.
 *
 * Spring Web Services sends the envelope as one long line, which is correct but
 * unreadable on a projector.
 */
function formatXml(xml) {
  if (!xml) return ''

  const withBreaks = xml.replace(/></g, '>\n<')
  let depth = 0

  return withBreaks
    .split('\n')
    .map((line) => {
      const trimmed = line.trim()
      if (trimmed.startsWith('</')) depth = Math.max(0, depth - 1)

      const indented = '  '.repeat(depth) + trimmed

      const isSelfContained = /^<[^/!?][^>]*>.*<\/[^>]+>$/.test(trimmed)
      const isSelfClosing = trimmed.endsWith('/>') || trimmed.startsWith('<?')
      if (trimmed.startsWith('<') && !trimmed.startsWith('</') && !isSelfClosing && !isSelfContained) {
        depth += 1
      }

      return indented
    })
    .join('\n')
}
