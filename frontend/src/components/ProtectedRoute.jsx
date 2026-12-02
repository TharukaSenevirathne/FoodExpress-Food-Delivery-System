import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { Spinner, EmptyState } from './ui.jsx'

/**
 * Guards a route in the browser.
 *
 * This is convenience, not security: it stops a rider being shown an admin screen
 * they cannot use. The real check is on the server, where the gateway validates the
 * JWT and each service checks the role before touching any data.
 */
export default function ProtectedRoute({ roles, children }) {
  const { isLoggedIn, loading, user } = useAuth()
  const location = useLocation()

  if (loading) return <Spinner label="Checking your session" />

  if (!isLoggedIn) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }

  if (roles && !roles.includes(user.role)) {
    return (
      <EmptyState title="This page is not available for your account">
        You are signed in as {user.role.replaceAll('_', ' ').toLowerCase()}. This screen is for{' '}
        {roles.map((role) => role.replaceAll('_', ' ').toLowerCase()).join(' or ')} accounts.
      </EmptyState>
    )
  }

  return children
}
