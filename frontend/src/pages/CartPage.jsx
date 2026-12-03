import { Link, useNavigate } from 'react-router-dom'
import { useCart } from '../context/CartContext.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { EmptyState, Money, Notice } from '../components/ui.jsx'

/**
 * The basket.
 *
 * Items are grouped by restaurant so dishes from multiple restaurants stay in
 * your basket without overwriting each other. Each restaurant group checks out
 * into its own order via POST /api/orders.
 */
export default function CartPage() {
  const { groups, isEmpty, setQuantity, removeItem, clearRestaurant, clear } = useCart()
  const { isLoggedIn, hasRole, user } = useAuth()
  const navigate = useNavigate()

  if (isLoggedIn && !hasRole('CUSTOMER')) {
    return (
      <EmptyState title="Customer account required">
        Signed in as <strong>{user.role.replaceAll('_', ' ').toLowerCase()}</strong>. Only customer
        accounts can hold a basket and place orders.{' '}
        <Link to="/">Browse restaurants</Link>
      </EmptyState>
    )
  }

  if (isEmpty) {
    return (
      <EmptyState title="Your basket is empty">
        <Link to="/">Browse restaurants</Link> to add something.
      </EmptyState>
    )
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Your basket</h1>
          <p>
            {groups.length === 1
              ? `From ${groups[0].restaurant.name}`
              : `${groups.length} restaurants in your basket — check out each restaurant separately`}
          </p>
        </div>
        <button type="button" className="btn btn-ghost btn-sm" onClick={clear}>
          Empty all
        </button>
      </div>

      {groups.length > 1 ? (
        <Notice tone="info">
          Each restaurant prepares and delivers its own order. Use{' '}
          <strong>Continue to checkout</strong> on a restaurant below to place its order.
        </Notice>
      ) : null}

      {groups.map((group) => {
        const deliveryFee = Number(group.restaurant?.deliveryFee ?? 0)
        const serviceCharge = Math.round(group.itemsTotal * 0.02 * 100) / 100
        const estimatedTotal = group.itemsTotal + deliveryFee + serviceCharge

        return (
          <div className="split" key={group.restaurant.id} style={{ marginBottom: 22 }}>
            <div className="card">
              <div className="card-head">
                <h2>{group.restaurant.name}</h2>
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={() => clearRestaurant(group.restaurant.id)}
                >
                  Clear restaurant
                </button>
              </div>

              {group.lines.map((line) => (
                <div className="cart-line" key={line.menuItemId}>
                  <div className="cart-line-body">
                    <div className="cart-line-name">{line.name}</div>
                    <div className="faint">
                      <Money value={line.unitPrice} /> each
                    </div>
                  </div>

                  <div className="qty">
                    <button
                      type="button"
                      onClick={() =>
                        setQuantity(line.menuItemId, line.quantity - 1, group.restaurant.id)
                      }
                      aria-label="Decrease"
                    >
                      &minus;
                    </button>
                    <span>{line.quantity}</span>
                    <button
                      type="button"
                      onClick={() =>
                        setQuantity(line.menuItemId, line.quantity + 1, group.restaurant.id)
                      }
                      aria-label="Increase"
                    >
                      +
                    </button>
                  </div>

                  <Money value={line.unitPrice * line.quantity} />

                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    onClick={() => removeItem(line.menuItemId, group.restaurant.id)}
                    aria-label={`Remove ${line.name}`}
                  >
                    Remove
                  </button>
                </div>
              ))}

              <div className="totals">
                <div className="totals-row">
                  <span>Items</span>
                  <Money value={group.itemsTotal} />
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
                <h3>Checkout &middot; {group.restaurant.name}</h3>
                <p className="muted" style={{ fontSize: '0.86rem' }}>
                  The final price is calculated by order-service, which asks
                  restaurant-service for the current price of every dish. Only item ids and
                  quantities are sent from this page.
                </p>

                {!isLoggedIn ? (
                  <>
                    <Notice tone="info">You need a customer account to place an order.</Notice>
                    <Link to="/login" className="btn btn-primary btn-block">
                      Sign in to continue
                    </Link>
                  </>
                ) : !hasRole('CUSTOMER') ? (
                  <Notice tone="warning">
                    Orders can only be placed from a customer account.
                  </Notice>
                ) : (
                  <button
                    type="button"
                    className="btn btn-primary btn-block"
                    onClick={() => navigate(`/checkout?restaurantId=${group.restaurant.id}`)}
                  >
                    Continue to checkout
                  </button>
                )}
              </div>
            </aside>
          </div>
        )
      })}
    </>
  )
}
