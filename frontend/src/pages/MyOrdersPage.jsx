import { Link } from 'react-router-dom'
import { orders as ordersApi } from '../api/endpoints.js'
import { useAsync } from '../hooks/useAsync.js'
import {
  ErrorBox,
  Spinner,
  EmptyState,
  Money,
  StatusBadge,
  formatDateTime,
} from '../components/ui.jsx'

/** Order history of the signed-in customer: GET /api/orders/mine. */
export default function MyOrdersPage() {
  const { data, error, loading } = useAsync(() => ordersApi.mine(), [])

  if (loading) return <Spinner label="Loading your orders" />
  if (error) return <ErrorBox error={error} />

  if (!data || data.length === 0) {
    return (
      <EmptyState title="You have not ordered yet">
        <Link to="/">Pick a restaurant</Link> to place your first order.
      </EmptyState>
    )
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>My orders</h1>
          <p>
            {data.length} order{data.length === 1 ? '' : 's'} &middot;{' '}
            <code>GET /api/orders/mine</code>
          </p>
        </div>
      </div>

      <div className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Reference</th>
                <th>Restaurant</th>
                <th>Placed</th>
                <th>Status</th>
                <th>Payment</th>
                <th style={{ textAlign: 'right' }}>Total</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.map((order) => (
                <tr key={order.id}>
                  <td className="mono">{order.orderReference}</td>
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
                    <Link to={`/orders/${order.id}`} className="btn btn-secondary btn-sm">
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
