import { useState } from 'react'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import { orders as ordersApi } from '../api/endpoints.js'
import { useCart } from '../context/CartContext.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { ErrorBox, Field, Money, Notice } from '../components/ui.jsx'

/** Test cards, so a successful and a declined payment can both be demonstrated. */
const TEST_CARDS = [
  { label: 'Authorised', number: '4539 5787 6362 1486', note: 'passes the Luhn check' },
  { label: 'Insufficient funds', number: '4539 0000 0002 0000', note: 'valid number, bank declines' },
  { label: 'Invalid number', number: '4539 5787 6362 1480', note: 'fails the Luhn check' },
]

/**
 * Checkout.
 *
 * Pressing "Place order" sends ONE request, POST /api/orders. Behind it,
 * order-service calls restaurant-service over REST, payment-service over SOAP, and
 * then delivery-service and notification-service. The order that comes back already
 * carries the payment result.
 */
export default function CheckoutPage() {
  const { groups, clearRestaurant } = useCart()
  const { user } = useAuth()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()

  const requestedRestaurantId = Number(searchParams.get('restaurantId'))
  const activeGroup =
    (requestedRestaurantId
      ? groups.find((g) => g.restaurant.id === requestedRestaurantId)
      : null) ?? groups[0]
  const activeCart = activeGroup ?? { restaurant: null, lines: [], itemsTotal: 0 }
  const isGroupEmpty = activeCart.lines.length === 0
  const itemsTotal = activeCart.itemsTotal ?? 0

  const [form, setForm] = useState({
    deliveryAddress: user?.address ?? '',
    deliveryNote: '',
    paymentMethod: 'CARD',
    cardHolderName: user?.fullName ?? '',
    cardNumber: TEST_CARDS[0].number,
    expiryMonth: 8,
    expiryYear: 2029,
    cvv: '123',
  })
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState(null)
  const [declined, setDeclined] = useState(null)
  const [placed, setPlaced] = useState(false)

  // Emptying the basket after a successful order would otherwise trip this guard and
  // bounce the customer to /cart before the redirect to their new order happens.
  if (isGroupEmpty && !declined && !placed) return <Navigate to="/cart" replace />

  const update = (key) => (event) => {
    setForm((current) => ({ ...current, [key]: event.target.value }))
  }

  const submit = async (event) => {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    setDeclined(null)

    const payload = {
      restaurantId: activeCart.restaurant.id,
      items: activeCart.lines.map((line) => ({ menuItemId: line.menuItemId, quantity: line.quantity })),
      deliveryAddress: form.deliveryAddress,
      deliveryNote: form.deliveryNote || null,
      paymentMethod: form.paymentMethod,
      ...(form.paymentMethod === 'CARD'
        ? {
            cardHolderName: form.cardHolderName,
            cardNumber: form.cardNumber,
            expiryMonth: Number(form.expiryMonth),
            expiryYear: Number(form.expiryYear),
            cvv: form.cvv,
          }
        : {}),
    }

    try {
      const order = await ordersApi.place(payload)

      if (order.status === 'PAYMENT_FAILED') {
        // The order exists, the payment did not go through. Keep the basket so the
        // customer can try again with another card.
        setDeclined(order)
        return
      }

      setPlaced(true)
      clearRestaurant(activeCart.restaurant.id)
      navigate(`/orders/${order.id}`, { replace: true })
    } catch (caught) {
      setError(caught)
    } finally {
      setSubmitting(false)
    }
  }

  const deliveryFee = Number(activeCart.restaurant?.deliveryFee ?? 0)
  const serviceCharge = Math.round(itemsTotal * 0.02 * 100) / 100

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Checkout</h1>
          <p>
            One request to <code>POST /api/orders</code> prices the basket, takes the payment over
            SOAP and books the delivery.
          </p>
        </div>
      </div>

      <ErrorBox error={error} onDismiss={() => setError(null)} />

      {declined ? (
        <div className="alert alert-danger">
          <strong>Payment declined &mdash; order {declined.orderReference}</strong>
          <p style={{ margin: '6px 0' }}>{declined.paymentMessage}</p>
          <p style={{ margin: 0, fontSize: '0.85rem' }}>
            The order was kept so you can see what happened.{' '}
            <Link to={`/orders/${declined.id}`}>Open it</Link> to read the SOAP response that the
            payment service returned, or change the card below and try again.
          </p>
        </div>
      ) : null}

      <form className="split" onSubmit={submit}>
        <div>
          <div className="card">
            <h2>Delivery</h2>

            <Field label="Delivery address" hint="Where the rider should bring the food">
              <input
                type="text"
                required
                maxLength={255}
                value={form.deliveryAddress}
                onChange={update('deliveryAddress')}
                placeholder="42 Galle Road, Colombo 03"
              />
            </Field>

            <Field label="Note for the rider (optional)">
              <input
                type="text"
                maxLength={255}
                value={form.deliveryNote}
                onChange={update('deliveryNote')}
                placeholder="Ring the bell twice"
              />
            </Field>
          </div>

          <div className="card">
            <h2>Payment</h2>

            <Field label="Payment method">
              <select value={form.paymentMethod} onChange={update('paymentMethod')}>
                <option value="CARD">Card</option>
                <option value="CASH_ON_DELIVERY">Cash on delivery</option>
                <option value="WALLET">FoodExpress wallet</option>
              </select>
            </Field>

            {form.paymentMethod === 'CARD' ? (
              <>
                <Field label="Name on card">
                  <input type="text" required value={form.cardHolderName} onChange={update('cardHolderName')} />
                </Field>

                <Field
                  label="Card number"
                  hint="No real card is charged. payment-service checks the Luhn checksum and simulates the bank."
                >
                  <input
                    type="text"
                    required
                    inputMode="numeric"
                    value={form.cardNumber}
                    onChange={update('cardNumber')}
                  />
                </Field>

                <div className="form-row">
                  <Field label="Expiry month">
                    <input type="number" min={1} max={12} required value={form.expiryMonth} onChange={update('expiryMonth')} />
                  </Field>
                  <Field label="Expiry year">
                    <input type="number" min={2024} max={2099} required value={form.expiryYear} onChange={update('expiryYear')} />
                  </Field>
                  <Field label="Security code">
                    <input type="text" required inputMode="numeric" maxLength={4} value={form.cvv} onChange={update('cvv')} />
                  </Field>
                </div>

                <div className="demo-accounts">
                  {TEST_CARDS.map((card) => (
                    <button
                      key={card.number}
                      type="button"
                      className="demo-account"
                      onClick={() => setForm((current) => ({ ...current, cardNumber: card.number }))}
                    >
                      <strong>{card.label}</strong>
                      <span>{card.number}</span>
                      <span>{card.note}</span>
                    </button>
                  ))}
                </div>
              </>
            ) : (
              <Notice tone="info">
                {form.paymentMethod === 'CASH_ON_DELIVERY'
                  ? 'The SOAP service will return status PENDING: the rider collects the money on delivery.'
                  : 'The SOAP service will authorise the amount against your wallet balance.'}
              </Notice>
            )}
          </div>
        </div>

        <aside>
          <div className="card">
            <h3>{activeCart.restaurant?.name}</h3>

            {activeCart.lines.map((line) => (
              <div className="totals-row" key={line.menuItemId}>
                <span>
                  {line.quantity} &times; {line.name}
                </span>
                <Money value={line.unitPrice * line.quantity} />
              </div>
            ))}

            <div className="totals">
              <div className="totals-row">
                <span>Items</span>
                <Money value={itemsTotal} />
              </div>
              <div className="totals-row">
                <span>Delivery</span>
                <Money value={deliveryFee} />
              </div>
              <div className="totals-row">
                <span>Service charge</span>
                <Money value={serviceCharge} />
              </div>
              <div className="totals-row grand">
                <span>Total</span>
                <Money value={itemsTotal + deliveryFee + serviceCharge} />
              </div>
            </div>

            <button type="submit" className="btn btn-primary btn-block" disabled={submitting} style={{ marginTop: 14 }}>
              {submitting ? 'Contacting the payment service...' : 'Place order'}
            </button>

            <p className="faint" style={{ marginTop: 10, marginBottom: 0 }}>
              Final amounts are recalculated server side before the payment is taken.
            </p>
          </div>
        </aside>
      </form>
    </>
  )
}
