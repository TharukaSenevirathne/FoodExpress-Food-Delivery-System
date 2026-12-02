import { useEffect, useState } from 'react'
import {
  restaurants as restaurantsApi,
  orders as ordersApi,
  deliveries as deliveriesApi,
  users as usersApi,
} from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import {
  ErrorBox,
  Spinner,
  EmptyState,
  Money,
  StatusBadge,
  Field,
  Notice,
  formatDateTime,
  humanise,
} from '../components/ui.jsx'

/**
 * The restaurant owner view: the order queue and the menu.
 *
 * Moving an order along uses PATCH /api/orders/{id}/status. order-service refuses
 * any transition that is not legal for the current state, so the buttons shown here
 * are built from the allowedNextStatuses the server itself returned.
 */
export default function OwnerDashboardPage() {
  const [tab, setTab] = useState('orders')
  const { data: mine, error, loading } = useAsync(() => restaurantsApi.mine(), [])
  const [selectedId, setSelectedId] = useState(null)

  useEffect(() => {
    if (mine?.restaurants?.length && selectedId === null) {
      setSelectedId(mine.restaurants[0].id)
    }
  }, [mine, selectedId])

  if (loading) return <Spinner label="Loading your restaurants" />
  if (error) return <ErrorBox error={error} />

  if (!mine || mine.count === 0) {
    return (
      <EmptyState title="No restaurant is linked to this account">
        Seeded owner accounts already have one. A new owner account would need a restaurant created
        through <code>POST /api/restaurants</code>.
      </EmptyState>
    )
  }

  const restaurant = mine.restaurants.find((r) => r.id === selectedId) ?? mine.restaurants[0]

  return (
    <>
      <div className="page-head">
        <div>
          <h1>{restaurant.name}</h1>
          <p>
            {restaurant.cuisine} &middot; {restaurant.city}
          </p>
        </div>

        {mine.count > 1 ? (
          <select value={restaurant.id} onChange={(event) => setSelectedId(Number(event.target.value))} style={{ maxWidth: 240 }}>
            {mine.restaurants.map((r) => (
              <option key={r.id} value={r.id}>
                {r.name}
              </option>
            ))}
          </select>
        ) : null}
      </div>

      <OpenClosedCard restaurant={restaurant} />

      <div className="tabs">
        <button type="button" className={tab === 'orders' ? 'active' : ''} onClick={() => setTab('orders')}>
          Order queue
        </button>
        <button type="button" className={tab === 'menu' ? 'active' : ''} onClick={() => setTab('menu')}>
          Menu
        </button>
      </div>

      {tab === 'orders' ? <OrderQueue restaurantId={restaurant.id} /> : <MenuManager restaurant={restaurant} />}
    </>
  )
}

function OpenClosedCard({ restaurant }) {
  const [open, setOpen] = useState(restaurant.open)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => setOpen(restaurant.open), [restaurant.open, restaurant.id])

  const toggle = async () => {
    setBusy(true)
    setError(null)
    try {
      const updated = await restaurantsApi.setOpen(restaurant.id, !open)
      setOpen(updated.open)
    } catch (caught) {
      setError(caught)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="card" style={{ marginBottom: 18 }}>
      <ErrorBox error={error} onDismiss={() => setError(null)} />
      <div className="card-head" style={{ marginBottom: 0 }}>
        <div>
          <h3 style={{ marginBottom: 2 }}>
            Currently {open ? <span className="badge badge-success">Open</span> : <span className="badge badge-neutral">Closed</span>}
          </h3>
          <p className="faint" style={{ margin: 0 }}>
            While closed, restaurant-service rejects every checkout for this restaurant.
          </p>
        </div>
        <button type="button" className="btn btn-secondary btn-sm" onClick={toggle} disabled={busy}>
          {open ? 'Close the kitchen' : 'Open the kitchen'}
        </button>
      </div>
    </div>
  )
}

function OrderQueue({ restaurantId }) {
  const { data, error, loading, reload } = useAsync(
    () => ordersApi.forRestaurant(restaurantId),
    [restaurantId],
  )
  const { data: deliveryList, reload: reloadDeliveries } = useAsync(
    () => deliveriesApi.forRestaurant(restaurantId),
    [restaurantId],
  )
  const { data: riders } = useAsync(() => usersApi.list('RIDER'), [])
  const [selectedRiders, setSelectedRiders] = useState({})
  const [actionError, setActionError] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const deliveriesByOrderRef = new Map(
    (deliveryList ?? []).map((d) => [d.orderReference, d]),
  )

  const move = async (order, status) => {
    setBusyId(order.id)
    setActionError(null)
    try {
      await ordersApi.changeStatus(order.id, status)
      await Promise.all([reload(), reloadDeliveries()])
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusyId(null)
    }
  }

  const assignRider = async (delivery) => {
    const riderId = Number(selectedRiders[delivery.id] ?? delivery.riderId ?? riders?.[0]?.id)
    if (!riderId) return
    setBusyId(`assign-${delivery.id}`)
    setActionError(null)
    try {
      await deliveriesApi.assign(delivery.id, riderId)
      await reloadDeliveries()
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusyId(null)
    }
  }

  if (loading) return <Spinner label="Loading the queue" />
  if (error) return <ErrorBox error={error} />
  if (!data || data.length === 0) {
    return (
      <EmptyState title="No orders yet">
        Orders appear here as soon as a customer completes checkout (Place order) for your menu.
      </EmptyState>
    )
  }

  // The kitchen cares about live orders; finished ones go underneath.
  const live = data.filter((order) => !['DELIVERED', 'CANCELLED', 'PAYMENT_FAILED'].includes(order.status))
  const past = data.filter((order) => ['DELIVERED', 'CANCELLED', 'PAYMENT_FAILED'].includes(order.status))

  return (
    <>
      <ErrorBox error={actionError} onDismiss={() => setActionError(null)} />

      <div className="card">
        <div className="card-head">
          <h2>Live orders</h2>
          <span className="faint">
            <code>GET /api/orders?restaurantId={restaurantId}</code>
          </span>
        </div>

        {live.length === 0 ? (
          <p className="muted">Nothing cooking right now.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Customer</th>
                  <th>Items</th>
                  <th>Placed</th>
                  <th>Status</th>
                  <th>Delivery / Rider</th>
                  <th style={{ textAlign: 'right' }}>Total</th>
                  <th>Move to</th>
                </tr>
              </thead>
              <tbody>
                {live.map((order) => {
                  const delivery = deliveriesByOrderRef.get(order.orderReference)
                  const canAssign =
                    delivery &&
                    ['PENDING_ASSIGNMENT', 'ASSIGNED'].includes(delivery.status) &&
                    (riders?.length ?? 0) > 0
                  const chosenRiderId =
                    selectedRiders[delivery?.id] ?? delivery?.riderId ?? riders?.[0]?.id ?? ''

                  return (
                    <tr key={order.id}>
                      <td className="mono">{order.orderReference}</td>
                      <td>{order.customerName}</td>
                      <td className="faint">
                        {order.items.map((item) => `${item.quantity}x ${item.name}`).join(', ')}
                      </td>
                      <td className="faint">{formatDateTime(order.placedAt)}</td>
                      <td>
                        <StatusBadge status={order.status} />
                      </td>
                      <td>
                        {!delivery ? (
                          <span className="faint">No job</span>
                        ) : (
                          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                            <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                              <StatusBadge status={delivery.status} />
                              {delivery.riderName ? (
                                <span className="faint">{delivery.riderName}</span>
                              ) : (
                                <span className="faint">unassigned</span>
                              )}
                            </div>
                            {canAssign ? (
                              <div className="assign-inline">
                                <select
                                  aria-label={`Select rider for ${order.orderReference}`}
                                  value={chosenRiderId}
                                  onChange={(e) =>
                                    setSelectedRiders((prev) => ({
                                      ...prev,
                                      [delivery.id]: Number(e.target.value),
                                    }))
                                  }
                                >
                                  {riders.map((rider) => (
                                    <option key={rider.id} value={rider.id}>
                                      {rider.fullName}
                                    </option>
                                  ))}
                                </select>
                                <button
                                  type="button"
                                  className="btn btn-secondary btn-sm"
                                  disabled={busyId === `assign-${delivery.id}`}
                                  onClick={() => assignRider(delivery)}
                                >
                                  {delivery.riderId ? 'Reassign' : 'Assign'}
                                </button>
                              </div>
                            ) : null}
                          </div>
                        )}
                      </td>
                      <td style={{ textAlign: 'right' }}>
                        <Money value={order.totalAmount} />
                      </td>
                      <td>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {(order.allowedNextStatuses ?? [])
                            .filter((status) => status !== 'OUT_FOR_DELIVERY' && status !== 'DELIVERED')
                            .map((status) => (
                              <button
                                key={status}
                                type="button"
                                className={status === 'CANCELLED' ? 'btn btn-ghost btn-sm' : 'btn btn-secondary btn-sm'}
                                disabled={busyId === order.id}
                                onClick={() => move(order, status)}
                              >
                                {humanise(status)}
                              </button>
                            ))}
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {past.length > 0 ? (
        <div className="card">
          <h2>Finished</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Customer</th>
                  <th>Status</th>
                  <th>Payment</th>
                  <th style={{ textAlign: 'right' }}>Total</th>
                </tr>
              </thead>
              <tbody>
                {past.map((order) => (
                  <tr key={order.id}>
                    <td className="mono">{order.orderReference}</td>
                    <td>{order.customerName}</td>
                    <td>
                      <StatusBadge status={order.status} />
                    </td>
                    <td>
                      <StatusBadge status={order.paymentStatus} />
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <Money value={order.totalAmount} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : null}
    </>
  )
}

function MenuManager({ restaurant }) {
  const { data, error, loading, reload } = useAsync(() => restaurantsApi.menu(restaurant.id), [restaurant.id])
  const [actionError, setActionError] = useState(null)
  const [adding, setAdding] = useState(false)
  const [form, setForm] = useState({ name: '', description: '', category: '', price: '', vegetarian: false })

  const toggleAvailable = async (item) => {
    setActionError(null)
    try {
      await restaurantsApi.setItemAvailable(item.id, !item.available)
      await reload()
    } catch (caught) {
      setActionError(caught)
    }
  }

  const remove = async (item) => {
    if (!window.confirm(`Remove ${item.name} from the menu?`)) return
    setActionError(null)
    try {
      await restaurantsApi.deleteMenuItem(item.id)
      await reload()
    } catch (caught) {
      setActionError(caught)
    }
  }

  const add = async (event) => {
    event.preventDefault()
    setActionError(null)
    try {
      await restaurantsApi.addMenuItem(restaurant.id, {
        ...form,
        price: Number(form.price),
        description: form.description || null,
      })
      setForm({ name: '', description: '', category: '', price: '', vegetarian: false })
      setAdding(false)
      await reload()
    } catch (caught) {
      setActionError(caught)
    }
  }

  if (loading) return <Spinner label="Loading the menu" />
  if (error) return <ErrorBox error={error} />

  return (
    <>
      <ErrorBox error={actionError} onDismiss={() => setActionError(null)} />

      <div className="card">
        <div className="card-head">
          <h2>Menu ({data?.count ?? 0} items)</h2>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setAdding((c) => !c)}>
            {adding ? 'Cancel' : 'Add a dish'}
          </button>
        </div>

        {adding ? (
          <form onSubmit={add} style={{ paddingBottom: 18, marginBottom: 14, borderBottom: '1px solid var(--border)' }}>
            <Notice tone="info">
              <code>POST /api/restaurants/{restaurant.id}/menu</code> &middot; the price is validated
              server side and must be greater than zero.
            </Notice>

            <div className="form-row">
              <Field label="Name">
                <input type="text" required value={form.name} onChange={(e) => setForm((c) => ({ ...c, name: e.target.value }))} />
              </Field>
              <Field label="Category">
                <input
                  type="text"
                  required
                  list="existing-categories"
                  value={form.category}
                  onChange={(e) => setForm((c) => ({ ...c, category: e.target.value }))}
                />
                <datalist id="existing-categories">
                  {[...new Set((data?.items ?? []).map((item) => item.category))].map((category) => (
                    <option key={category} value={category} />
                  ))}
                </datalist>
              </Field>
              <Field label="Price (LKR)">
                <input
                  type="number"
                  required
                  min="0.01"
                  step="0.01"
                  value={form.price}
                  onChange={(e) => setForm((c) => ({ ...c, price: e.target.value }))}
                />
              </Field>
            </div>

            <Field label="Description">
              <input
                type="text"
                value={form.description}
                onChange={(e) => setForm((c) => ({ ...c, description: e.target.value }))}
              />
            </Field>

            <label className="muted" style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
              <input
                type="checkbox"
                checked={form.vegetarian}
                onChange={(e) => setForm((c) => ({ ...c, vegetarian: e.target.checked }))}
                style={{ width: 'auto' }}
              />
              Vegetarian
            </label>

            <button type="submit" className="btn btn-primary">
              Add to menu
            </button>
          </form>
        ) : null}

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Dish</th>
                <th>Category</th>
                <th style={{ textAlign: 'right' }}>Price</th>
                <th>Availability</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {(data?.items ?? []).map((item) => (
                <tr key={item.id}>
                  <td>
                    {item.vegetarian ? <span className="veg-dot" title="Vegetarian" /> : null}
                    {item.name}
                  </td>
                  <td className="faint">{item.category}</td>
                  <td style={{ textAlign: 'right' }}>
                    <Money value={item.price} />
                  </td>
                  <td>
                    {item.available ? (
                      <span className="badge badge-success">Available</span>
                    ) : (
                      <span className="badge badge-neutral">Sold out</span>
                    )}
                  </td>
                  <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                    <button type="button" className="btn btn-secondary btn-sm" onClick={() => toggleAvailable(item)}>
                      {item.available ? 'Mark sold out' : 'Back in stock'}
                    </button>{' '}
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => remove(item)}>
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  )
}
