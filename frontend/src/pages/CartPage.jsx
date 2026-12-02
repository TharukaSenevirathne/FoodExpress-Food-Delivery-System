import { Link, useNavigate } from 'react-router-dom'
import { useCart } from '../context/CartContext.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { EmptyState, Money, Notice } from '../components/ui.jsx'

/**
 * The basket.
 *
 * Everything here is local to the browser. The totals shown are an estimate: the
 * binding figures are the ones order-service calculates at checkout from prices it
 * reads out of restaurant-service.
 */
export default function CartPage() {
  const { cart, itemsTotal, isEmpty, setQuantity, removeItem, clear } = useCart()
  const { isLoggedIn, hasRole } = useAuth()
  const navigate = useNavigate()

  if (isEmpty) {
    return (
      <EmptyState title="Your basket is empty">
        <Link to="/">Browse restaurants</Link> to add something.
      </EmptyState>
    )
  }

  const deliveryFee = Number(cart.restaurant?.deliveryFee ?? 0)
  const serviceCharge = Math.round(itemsTotal * 0.02 * 100) / 100
  const estimatedTotal = itemsTotal + deliveryFee + serviceCharge

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Your basket</h1>
          <p>From {cart.restaurant?.name}</p>
        </div>
        <button type="button" className="btn btn-ghost btn-sm" onClick={clear}>
          Empty basket
        </button>
      </div>

      <div className="split">
        <div className="card">
          {cart.lines.map((line) => (
            <div className="cart-line" key={line.menuItemId}>
              <div className="cart-line-body">
                <div className="cart-line-name">{line.name}</div>
                <div className="faint">
                  <Money value={line.unitPrice} /> each
                </div>
              </div>

              <div className="qty">
                <button type="button" onClick={() => setQuantity(line.menuItemId, line.quantity - 1)} aria-label="Decrease">
                  &minus;
                </button>
                <span>{line.quantity}</span>
                <button type="button" onClick={() => setQuantity(line.menuItemId, line.quantity + 1)} aria-label="Increase">
                  +
                </button>
              </div>

              <Money value={line.unitPrice * line.quantity} />

              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => removeItem(line.menuItemId)}
                aria-label={`Remove ${line.name}`}
              >
                Remove
              </button>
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
              <span>Service charge (2%)</span>
              <Money value={serviceCharge} />
            </div>
            <div className="totals-row grand">
              <span>Estimated total</span>
              <Money value={estimatedTotal} />
            </div>
          </div>
        </div>

        <aside>
          <div className="card">
            <h3>Checkout</h3>
            <p className="muted" style={{ fontSize: '0.86rem' }}>
              The final price is calculated by order-service, which asks
              restaurant-service for the current price of every dish. Only item ids and
              quantities are sent from this page.
            </p>

            {!isLoggedIn ? (
              <>
                <Notice tone="info">You need an account to place an order.</Notice>
                <Link to="/login" className="btn btn-primary btn-block">
                  Sign in to continue
                </Link>
              </>
            ) : !hasRole('CUSTOMER', 'ADMIN') ? (
              <Notice tone="warning">
                Orders can only be placed from a customer account.
              </Notice>
            ) : (
              <button type="button" className="btn btn-primary btn-block" onClick={() => navigate('/checkout')}>
                Continue to checkout
              </button>
            )}
          </div>
        </aside>
      </div>
    </>
  )
}
