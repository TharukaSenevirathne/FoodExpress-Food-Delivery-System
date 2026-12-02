import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { ErrorBox, Field } from '../components/ui.jsx'

/** The seeded accounts, so the demonstration does not depend on remembering passwords. */
const DEMO_ACCOUNTS = [
  { role: 'Customer', email: 'kasun@example.com', password: 'Pass@123' },
  { role: 'Restaurant owner', email: 'owner.spicehut@example.com', password: 'Pass@123' },
  { role: 'Delivery rider', email: 'rider.sunil@example.com', password: 'Pass@123' },
  { role: 'Administrator', email: 'admin@foodexpress.lk', password: 'Admin@123' },
]

export default function LoginPage() {
  const { login, isLoggedIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  if (isLoggedIn) return <Navigate to={location.state?.from ?? '/'} replace />

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const user = await login(form.email, form.password)
      navigate(destinationFor(user.role, location.state?.from), { replace: true })
    } catch (caught) {
      setError(caught)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-page">
      <div className="card">
        <h1>Sign in</h1>
        <p className="muted">
          <code>POST /api/auth/login</code> returns a JWT that the gateway checks on every later
          request.
        </p>

        <ErrorBox error={error} onDismiss={() => setError(null)} />

        <form onSubmit={submit}>
          <Field label="Email">
            <input
              type="email"
              required
              autoComplete="username"
              value={form.email}
              onChange={(event) => setForm((c) => ({ ...c, email: event.target.value }))}
            />
          </Field>

          <Field label="Password">
            <input
              type="password"
              required
              autoComplete="current-password"
              value={form.password}
              onChange={(event) => setForm((c) => ({ ...c, password: event.target.value }))}
            />
          </Field>

          <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Signing in...' : 'Sign in'}
          </button>
        </form>

        <p className="faint" style={{ marginTop: 14, marginBottom: 0 }}>
          No account yet? <Link to="/register">Create one</Link>.
        </p>
      </div>

      <div className="card">
        <h3>Demonstration accounts</h3>
        <p className="muted" style={{ fontSize: '0.86rem' }}>
          Click one to fill the form.
        </p>

        <div className="demo-accounts">
          {DEMO_ACCOUNTS.map((account) => (
            <button
              key={account.email}
              type="button"
              className="demo-account"
              onClick={() => setForm({ email: account.email, password: account.password })}
            >
              <strong>{account.role}</strong>
              <span>{account.email}</span>
              <span>{account.password}</span>
            </button>
          ))}
        </div>
      </div>
    </div>
  )
}

function destinationFor(role, requested) {
  if (requested) return requested
  if (role === 'RESTAURANT_OWNER') return '/owner'
  if (role === 'RIDER') return '/rider'
  if (role === 'ADMIN') return '/admin'
  return '/'
}
