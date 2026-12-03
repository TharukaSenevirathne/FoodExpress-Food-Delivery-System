import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
  users as usersApi,
  orders as ordersApi,
  deliveries as deliveriesApi,
} from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import {
  ErrorBox,
  Spinner,
  Money,
  StatusBadge,
  formatDateTime,
} from '../components/ui.jsx'

/** Platform overview for an administrator. */
export default function AdminDashboardPage() {
  const [tab, setTab] = useState('orders')

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Administration</h1>
          <p>Every order, delivery and account across the platform.</p>
        </div>
        <Link to="/inspector" className="btn btn-secondary btn-sm">
          Service inspector
        </Link>
      </div>

      <div className="tabs">
        <button type="button" className={tab === 'orders' ? 'active' : ''} onClick={() => setTab('orders')}>
          Orders
        </button>
        <button type="button" className={tab === 'deliveries' ? 'active' : ''} onClick={() => setTab('deliveries')}>
          Deliveries
        </button>
        <button type="button" className={tab === 'users' ? 'active' : ''} onClick={() => setTab('users')}>
          Accounts
        </button>
      </div>

      {tab === 'orders' ? <OrdersTab /> : null}
      {tab === 'deliveries' ? <DeliveriesTab /> : null}
      {tab === 'users' ? <UsersTab /> : null}
    </>
  )
}

function OrdersTab() {
  const { data, error, loading } = useAsync(() => ordersApi.all(), [])

  if (loading) return <Spinner label="Loading orders" />
  if (error) return <ErrorBox error={error} />

  const orders = data ?? []
  const revenue = orders
    .filter((order) => ['CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(order.status))
    .reduce((sum, order) => sum + Number(order.totalAmount), 0)

  const failed = orders.filter((order) => order.status === 'PAYMENT_FAILED').length
  const delivered = orders.filter((order) => order.status === 'DELIVERED').length

  return (
    <>
      <div className="card">
        <div className="stat-grid">
          <Stat value={orders.length} label="Orders placed" />
          <Stat value={delivered} label="Delivered" />
          <Stat value={failed} label="Payments failed" />
          <Stat value={<Money value={revenue} />} label="Revenue (not cancelled)" />
        </div>
      </div>

      <div className="card">
        <div className="card-head">
          <h2>All orders</h2>
          <span className="faint">
            <code>GET /api/orders</code>
          </span>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Reference</th>
                <th>Customer</th>
                <th>Restaurant</th>
                <th>Placed</th>
                <th>Status</th>
                <th>Payment</th>
                <th style={{ textAlign: 'right' }}>Total</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {orders.map((order) => (
                <tr key={order.id}>
                  <td className="mono">{order.orderReference}</td>
                  <td>{order.customerName}</td>
                  <td>{order.restaurantName}</td>
                  <td className="faint">{formatDateTime(order.placedAt)}</td>
                  <td>
                    <StatusBadge status={order.status} />
                  </td>
                  <td>
                    <StatusBadge status={order.paymentStatus} />
                  </td>
                  <td style={{ textAlign: 'right' }}>
                    <Money value={order.totalAmount} />
                  </td>
                  <td style={{ textAlign: 'right' }}>
                    <Link to={`/orders/${order.id}`} className="btn btn-ghost btn-sm">
                      Open
                    </Link>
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

function DeliveriesTab() {
  const { data, error, loading, reload } = useAsync(() => deliveriesApi.all(), [])
  const { data: allRiders } = useAsync(() => usersApi.list('RIDER'), [])
  const [selectedRiders, setSelectedRiders] = useState({})
  const [actionError, setActionError] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const activeRiders = (allRiders ?? []).filter((rider) => rider.active)

  const assignRider = async (job) => {
    const riderId = Number(selectedRiders[job.id] ?? job.riderId ?? activeRiders[0]?.id)
    if (!riderId) return
    setBusyId(job.id)
    setActionError(null)
    try {
      await deliveriesApi.assign(job.id, riderId)
      await reload()
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusyId(null)
    }
  }

  if (loading) return <Spinner label="Loading deliveries" />
  if (error) return <ErrorBox error={error} />

  return (
    <>
      <ErrorBox error={actionError} onDismiss={() => setActionError(null)} />

      <div className="card">
        <div className="card-head">
          <h2>All deliveries</h2>
          <span className="faint">
            <code>GET /api/deliveries</code>
          </span>
        </div>

        {(data ?? []).length === 0 ? (
          <p className="muted" style={{ marginBottom: 0 }}>
            No delivery jobs yet. A delivery job appears here automatically as soon as a customer
            places and pays for an order, and you can assign a rider to it right here.
          </p>
        ) : (
          <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Order</th>
                <th>Restaurant</th>
                <th>Customer</th>
                <th>Rider</th>
                <th>Status</th>
                <th>Created</th>
                <th>Assign rider</th>
              </tr>
            </thead>
            <tbody>
              {(data ?? []).map((job) => {
                const canAssign =
                  ['PENDING_ASSIGNMENT', 'ASSIGNED'].includes(job.status) && activeRiders.length > 0
                const chosenRiderId =
                  selectedRiders[job.id] ?? job.riderId ?? activeRiders[0]?.id ?? ''

                return (
                  <tr key={job.id}>
                    <td className="mono">{job.orderReference}</td>
                    <td>{job.restaurantName}</td>
                    <td>{job.customerName}</td>
                    <td>{job.riderName ?? <span className="faint">unassigned</span>}</td>
                    <td>
                      <StatusBadge status={job.status} />
                    </td>
                    <td className="faint">{formatDateTime(job.createdAt)}</td>
                    <td>
                      {canAssign ? (
                        <div className="assign-inline">
                          <select
                            aria-label={`Assign rider for ${job.orderReference}`}
                            value={chosenRiderId}
                            onChange={(e) =>
                              setSelectedRiders((prev) => ({
                                ...prev,
                                [job.id]: Number(e.target.value),
                              }))
                            }
                          >
                            {activeRiders.map((rider) => (
                              <option key={rider.id} value={rider.id}>
                                {rider.fullName}
                              </option>
                            ))}
                          </select>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            disabled={busyId === job.id}
                            onClick={() => assignRider(job)}
                          >
                            {job.riderId ? 'Reassign' : 'Assign'}
                          </button>
                        </div>
                      ) : (
                        <span className="faint">
                          {activeRiders.length === 0 && ['PENDING_ASSIGNMENT', 'ASSIGNED'].includes(job.status)
                            ? 'No active riders'
                            : '—'}
                        </span>
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
          </div>
        )}
      </div>
    </>
  )
}

function UsersTab() {
  const { data, error, loading, reload } = useAsync(() => usersApi.list(), [])
  const [actionError, setActionError] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const toggle = async (user) => {
    setBusyId(user.id)
    setActionError(null)
    try {
      await usersApi.setActive(user.id, !user.active)
      await reload()
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusyId(null)
    }
  }

  if (loading) return <Spinner label="Loading accounts" />
  if (error) return <ErrorBox error={error} />

  return (
    <>
      <ErrorBox error={actionError} onDismiss={() => setActionError(null)} />

      <div className="card">
        <div className="card-head">
          <h2>Accounts</h2>
          <span className="faint">
            <code>GET /api/users</code> &middot; admin only
          </span>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Phone</th>
                <th>Registered</th>
                <th>Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {(data ?? []).map((user) => (
                <tr key={user.id}>
                  <td>{user.fullName}</td>
                  <td className="faint">{user.email}</td>
                  <td>
                    <span className="badge badge-neutral">{user.role.replaceAll('_', ' ')}</span>
                  </td>
                  <td className="faint">{user.phone ?? '-'}</td>
                  <td className="faint">{formatDateTime(user.createdAt)}</td>
                  <td>
                    {user.active ? (
                      <span className="badge badge-success">Active</span>
                    ) : (
                      <span className="badge badge-danger">Disabled</span>
                    )}
                  </td>
                  <td style={{ textAlign: 'right' }}>
                    <button
                      type="button"
                      className="btn btn-ghost btn-sm"
                      disabled={busyId === user.id}
                      onClick={() => toggle(user)}
                    >
                      {user.active ? 'Disable' : 'Enable'}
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

function Stat({ value, label }) {
  return (
    <div className="stat">
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  )
}
