import { useState } from 'react'
import { Link } from 'react-router-dom'
import { restaurants as restaurantsApi } from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import { ErrorBox, Spinner, EmptyState, Money, Stars, FoodThumb, Field } from '../components/ui.jsx'

/**
 * The landing page: search the catalogue.
 *
 * Calls GET /api/restaurants on the gateway, which routes to restaurant-service.
 * No token is sent, because browsing is one of the public routes.
 */
export default function RestaurantListPage() {
  const [filters, setFilters] = useState({ search: '', cuisine: '', city: '', openOnly: false })
  const [applied, setApplied] = useState(filters)

  const { data, error, loading } = useAsync(() => restaurantsApi.search(applied), [applied])
  const { data: cuisines } = useAsync(() => restaurantsApi.cuisines(), [])

  const submit = (event) => {
    event.preventDefault()
    setApplied(filters)
  }

  const update = (key) => (event) => {
    const value = event.target.type === 'checkbox' ? event.target.checked : event.target.value
    setFilters((current) => ({ ...current, [key]: value }))
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Order food in Sri Lanka</h1>
          <p>Browse restaurants, build a basket and pay at checkout.</p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <form className="filters" onSubmit={submit}>
          <Field label="Search">
            <input
              type="search"
              value={filters.search}
              onChange={update('search')}
              placeholder="kottu, seafood, grill..."
            />
          </Field>

          <Field label="Cuisine">
            <select value={filters.cuisine} onChange={update('cuisine')}>
              <option value="">Any cuisine</option>
              {(cuisines ?? []).map((cuisine) => (
                <option key={cuisine} value={cuisine}>
                  {cuisine}
                </option>
              ))}
            </select>
          </Field>

          <Field label="City">
            <input
              type="text"
              value={filters.city}
              onChange={update('city')}
              placeholder="Colombo, Ratnapura..."
            />
          </Field>

          <Field label="&nbsp;">
            <label className="muted" style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <input
                type="checkbox"
                checked={filters.openOnly}
                onChange={update('openOnly')}
                style={{ width: 'auto' }}
              />
              Open now only
            </label>
          </Field>

          <button type="submit" className="btn btn-primary">
            Search
          </button>
        </form>
      </div>

      <ErrorBox error={error} />
      {loading ? <Spinner label="Loading restaurants" /> : null}

      {!loading && data && data.count === 0 ? (
        <EmptyState title="No restaurants match those filters">
          Try clearing the search box or choosing a different cuisine.
        </EmptyState>
      ) : null}

      {!loading && data && data.count > 0 ? (
        <>
          <p className="faint" style={{ marginBottom: 12 }}>
            {data.count} restaurant{data.count === 1 ? '' : 's'} &middot; served by{' '}
            <code>GET /api/restaurants</code>
          </p>

          <div className="grid">
            {data.restaurants.map((restaurant) => (
              <RestaurantCard key={restaurant.id} restaurant={restaurant} />
            ))}
          </div>
        </>
      ) : null}
    </>
  )
}

function RestaurantCard({ restaurant }) {
  return (
    <article className="restaurant-card">
      <FoodThumb name={restaurant.name} imageUrl={restaurant.imageUrl} size="lg" />

      <div className="restaurant-card-body">
        <h3>
          <Link to={`/restaurants/${restaurant.id}`}>{restaurant.name}</Link>
          {restaurant.open ? null : <span className="badge badge-neutral" style={{ marginLeft: 8 }}>Closed</span>}
        </h3>

        <Stars value={restaurant.ratingAverage} count={restaurant.ratingCount} />

        <p className="menu-item-desc">{restaurant.description}</p>

        <div className="restaurant-meta">
          <span>{restaurant.cuisine}</span>
          <span>{restaurant.city}</span>
          <span>
            Delivery <Money value={restaurant.deliveryFee} />
          </span>
          <span>~{restaurant.preparationMinutes} min</span>
        </div>
      </div>
    </article>
  )
}
