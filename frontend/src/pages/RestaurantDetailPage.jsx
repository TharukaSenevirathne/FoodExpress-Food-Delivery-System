import { useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { restaurants as restaurantsApi, reviews as reviewsApi } from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import { useCart } from '../context/CartContext.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import {
  ErrorBox,
  Spinner,
  EmptyState,
  Money,
  Stars,
  FoodThumb,
  Notice,
  formatDateTime,
} from '../components/ui.jsx'

/** One restaurant: its menu, its reviews, and the basket builder. */
export default function RestaurantDetailPage() {
  const { id } = useParams()
  const { addItem, groups, itemCount, canUseCart } = useCart()
  const { user } = useAuth()
  const [flash, setFlash] = useState(null)

  const { data: restaurant, error, loading } = useAsync(() => restaurantsApi.byId(id), [id])
  const { data: menu, loading: menuLoading } = useAsync(() => restaurantsApi.menu(id), [id])
  const { data: ratings } = useAsync(() => reviewsApi.forRestaurant(id), [id])

  const currentRestaurantGroup = groups.find((g) => g.restaurant.id === Number(id))

  const grouped = useMemo(() => {
    const byCategory = new Map()
    for (const item of menu?.items ?? []) {
      if (!byCategory.has(item.category)) byCategory.set(item.category, [])
      byCategory.get(item.category).push(item)
    }
    return [...byCategory.entries()]
  }, [menu])

  if (loading) return <Spinner label="Loading restaurant" />
  if (error) return <ErrorBox error={error} />
  if (!restaurant) return null

  const add = (item) => {
    addItem(restaurant, item, 1)
    setFlash(`Added ${item.name} to your basket.`)
  }

  return (
    <>
      <p className="faint" style={{ marginBottom: 10 }}>
        <Link to="/">Restaurants</Link> / {restaurant.name}
      </p>

      <div className="card" style={{ marginBottom: 18 }}>
        <div style={{ display: 'flex', gap: 16, alignItems: 'flex-start', flexWrap: 'wrap' }}>
          <FoodThumb name={restaurant.name} imageUrl={restaurant.imageUrl} size="md" />
          <div style={{ flex: 1, minWidth: 220 }}>
            <h1 style={{ marginBottom: 4 }}>
              {restaurant.name}{' '}
              {restaurant.open ? (
                <span className="badge badge-success">Open</span>
              ) : (
                <span className="badge badge-neutral">Closed</span>
              )}
            </h1>
            <Stars value={restaurant.ratingAverage} count={restaurant.ratingCount} />
            <p className="muted" style={{ margin: '8px 0 0' }}>
              {restaurant.description}
            </p>
            <div className="restaurant-meta">
              <span>{restaurant.cuisine}</span>
              <span>
                {restaurant.addressLine}, {restaurant.city}
              </span>
              <span>
                Delivery <Money value={restaurant.deliveryFee} />
              </span>
              <span>
                Minimum <Money value={restaurant.minOrderAmount} />
              </span>
            </div>
          </div>
        </div>
      </div>

      {flash ? (
        <Notice tone="success">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <span>{flash}</span>
            <Link to="/cart" className="btn btn-primary btn-sm">
              Go to basket &amp; checkout
            </Link>
          </div>
        </Notice>
      ) : null}

      {!restaurant.open ? (
        <Notice tone="warning">
          This restaurant is closed right now. You can still look at the menu, but checkout will be
          refused by restaurant-service until it opens.
        </Notice>
      ) : null}

      <div className="split">
        <div className="card">
          <div className="card-head">
            <h2>Menu</h2>
            <span className="faint">
              <code>GET /api/restaurants/{id}/menu</code>
            </span>
          </div>

          {menuLoading ? <Spinner label="Loading menu" /> : null}

          {grouped.map(([category, items]) => (
            <section className="menu-category" key={category}>
              <h3>{category}</h3>
              {items.map((item) => (
                <div className="menu-item" key={item.id}>
                  <FoodThumb name={item.name} size="sm" />

                  <div className="menu-item-body">
                    <h4>
                      {item.vegetarian ? <span className="veg-dot" title="Vegetarian" /> : null}
                      {item.name}
                    </h4>
                    <p className="menu-item-desc">{item.description}</p>
                  </div>

                  <div className="menu-item-side">
                    <Money value={item.price} />
                    {!item.available ? (
                      <span className="badge badge-neutral">Sold out</span>
                    ) : canUseCart ? (
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => add(item)}>
                        Add
                      </button>
                    ) : null}
                  </div>
                </div>
              ))}
            </section>
          ))}
        </div>

        <aside>
          <div className="card">
            <h3>Your basket</h3>
            {!canUseCart ? (
              <p className="muted" style={{ fontSize: '0.88rem', marginBottom: 0 }}>
                Signed in as <strong>{user?.role?.replaceAll('_', ' ').toLowerCase()}</strong>. Only
                customer accounts can add items and check out.
              </p>
            ) : itemCount === 0 ? (
              <p className="muted" style={{ fontSize: '0.88rem', marginBottom: 0 }}>
                Nothing added yet. Click <strong>Add</strong> on any dish, then open your basket to
                place the order.
              </p>
            ) : (
              <>
                {currentRestaurantGroup ? (
                  <p className="muted" style={{ fontSize: '0.88rem' }}>
                    {currentRestaurantGroup.itemCount} item
                    {currentRestaurantGroup.itemCount === 1 ? '' : 's'} from {restaurant.name}
                    {groups.length > 1 ? ` (${itemCount} total across ${groups.length} restaurants)` : ''}
                  </p>
                ) : (
                  <p className="muted" style={{ fontSize: '0.88rem' }}>
                    {itemCount} item{itemCount === 1 ? '' : 's'} in basket from{' '}
                    {groups.map((g) => g.restaurant.name).join(', ')}.
                  </p>
                )}
                <Link to="/cart" className="btn btn-primary btn-block">
                  Review basket &amp; checkout
                </Link>
              </>
            )}
          </div>

          <div className="card">
            <div className="card-head">
              <h3>Reviews</h3>
              <span className="faint">review-service</span>
            </div>

            {!ratings || ratings.count === 0 ? (
              <EmptyState title="No reviews yet">
                Reviews can only be written by customers whose order was delivered.
              </EmptyState>
            ) : (
              <>
                <Stars value={ratings.average} count={ratings.count} />
                <ul style={{ listStyle: 'none', padding: 0, margin: '12px 0 0' }}>
                  {ratings.reviews.slice(0, 6).map((review) => (
                    <li key={review.id} style={{ paddingBottom: 12, marginBottom: 12, borderBottom: '1px solid var(--border)' }}>
                      <Stars value={review.rating} />
                      <p style={{ margin: '4px 0 2px', fontSize: '0.88rem' }}>{review.comment}</p>
                      <span className="faint">
                        {review.customerName} &middot; {formatDateTime(review.createdAt)}
                      </span>
                    </li>
                  ))}
                </ul>
              </>
            )}
          </div>
        </aside>
      </div>
    </>
  )
}
