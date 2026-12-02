import { useState } from 'react'
import { deliveries as deliveriesApi } from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import {
  ErrorBox,
  Spinner,
  EmptyState,
  StatusBadge,
  formatDateTime,
} from '../components/ui.jsx'

/**
 * The rider view.
 *
 * Accepting and completing a job talks only to delivery-service. delivery-service
 * then calls order-service so the customer sees the order move too. If the kitchen
 * has not marked the food ready yet, order-service refuses and the error shown here
 * is the reason it gave.
 */
export default function RiderDashboardPage() {
  const available = useAsync(() => deliveriesApi.available(), [])
  const mine = useAsync(() => deliveriesApi.mine(), [])

  const [actionError, setActionError] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const refresh = async () => {
    await Promise.all([available.reload(), mine.reload()])
  }

  const run = async (id, work) => {
    setBusyId(id)
    setActionError(null)
    try {
      await work()
      await refresh()
    } catch (caught) {
      setActionError(caught)
    } finally {
      setBusyId(null)
    }
  }

  const activeJobs = (mine.data ?? []).filter((job) => ['ASSIGNED', 'PICKED_UP'].includes(job.status))
  const finishedJobs = (mine.data ?? []).filter((job) => ['DELIVERED', 'CANCELLED'].includes(job.status))

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Deliveries</h1>
          <p>Accept a job, collect it from the restaurant and hand it to the customer.</p>
        </div>
        <button type="button" className="btn btn-secondary btn-sm" onClick={refresh}>
          Refresh
        </button>
      </div>

      <ErrorBox error={actionError} onDismiss={() => setActionError(null)} />
      <ErrorBox error={available.error ?? mine.error} />

      <div className="card">
        <div className="card-head">
          <h2>My active jobs</h2>
          <span className="faint">
            <code>GET /api/deliveries/mine</code>
          </span>
        </div>

        {mine.loading ? <Spinner label="Loading your jobs" /> : null}

        {!mine.loading && activeJobs.length === 0 ? (
          <p className="muted">Nothing in progress. Take one from the job board below.</p>
        ) : (
          activeJobs.map((job) => (
            <div className="cart-line" key={job.id}>
              <div className="cart-line-body">
                <div className="cart-line-name">
                  {job.orderReference} &middot; {job.restaurantName}
                </div>
                <div className="faint">
                  To {job.customerName}, {job.dropoffAddress}
                  {job.customerPhone ? ` (${job.customerPhone})` : ''}
                </div>
              </div>

              <StatusBadge status={job.status} />

              {job.status === 'ASSIGNED' ? (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  disabled={busyId === job.id}
                  onClick={() => run(job.id, () => deliveriesApi.changeStatus(job.id, 'PICKED_UP'))}
                >
                  Picked up
                </button>
              ) : (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  disabled={busyId === job.id}
                  onClick={() => run(job.id, () => deliveriesApi.changeStatus(job.id, 'DELIVERED'))}
                >
                  Delivered
                </button>
              )}
            </div>
          ))
        )}
      </div>

      <div className="card">
        <div className="card-head">
          <h2>Job board</h2>
          <span className="faint">
            <code>GET /api/deliveries/available</code>
          </span>
        </div>

        {available.loading ? <Spinner label="Loading the job board" /> : null}

        {!available.loading && (available.data ?? []).length === 0 ? (
          <EmptyState title="No unassigned deliveries">
            A job appears here as soon as a customer pays for an order.
          </EmptyState>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order</th>
                  <th>Collect from</th>
                  <th>Deliver to</th>
                  <th>Created</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {(available.data ?? []).map((job) => (
                  <tr key={job.id}>
                    <td className="mono">{job.orderReference}</td>
                    <td>{job.restaurantName}</td>
                    <td>
                      {job.customerName}
                      <div className="faint">{job.dropoffAddress}</div>
                    </td>
                    <td className="faint">{formatDateTime(job.createdAt)}</td>
                    <td style={{ textAlign: 'right' }}>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={busyId === job.id}
                        onClick={() => run(job.id, () => deliveriesApi.accept(job.id))}
                      >
                        Accept
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {finishedJobs.length > 0 ? (
        <div className="card">
          <h2>Completed</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order</th>
                  <th>Restaurant</th>
                  <th>Status</th>
                  <th>Delivered</th>
                </tr>
              </thead>
              <tbody>
                {finishedJobs.map((job) => (
                  <tr key={job.id}>
                    <td className="mono">{job.orderReference}</td>
                    <td>{job.restaurantName}</td>
                    <td>
                      <StatusBadge status={job.status} />
                    </td>
                    <td className="faint">{formatDateTime(job.deliveredAt)}</td>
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
