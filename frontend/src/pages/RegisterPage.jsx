import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { ErrorBox, Field } from '../components/ui.jsx'

/**
 * Registration.
 *
 * Nothing is validated twice here on purpose: the fields carry only the HTML
 * constraints a browser gives for free, and the authoritative rules live in the
 * Bean Validation annotations on RegisterRequest in user-service. A rejected form
 * comes back as HTTP 400 with one entry per broken rule, which ErrorBox lists.
 */
export default function RegisterPage() {
  const { register, isLoggedIn } = useAuth()
  const navigate = useNavigate()

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    address: '',
    role: 'CUSTOMER',
  })
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  if (isLoggedIn) return <Navigate to="/" replace />

  const update = (key) => (event) => setForm((c) => ({ ...c, [key]: event.target.value }))

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const user = await register({ ...form, phone: form.phone || null, address: form.address || null })
      navigate(user.role === 'RIDER' ? '/rider' : user.role === 'RESTAURANT_OWNER' ? '/owner' : '/', {
        replace: true,
      })
    } catch (caught) {
      setError(caught)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-page">
      <div className="card">
        <h1>Create an account</h1>
        <p className="muted">
          <code>POST /api/auth/register</code> &middot; the account is created in user-service and
          you are signed in straight away.
        </p>

        <ErrorBox error={error} onDismiss={() => setError(null)} />

        <form onSubmit={submit}>
          <Field label="Full name">
            <input type="text" required minLength={3} value={form.fullName} onChange={update('fullName')} />
          </Field>

          <Field label="Email">
            <input type="email" required autoComplete="username" value={form.email} onChange={update('email')} />
          </Field>

          <Field label="Password" hint="At least 6 characters">
            <input
              type="password"
              required
              minLength={6}
              autoComplete="new-password"
              value={form.password}
              onChange={update('password')}
            />
          </Field>

          <Field label="Phone (optional)" hint="Sri Lankan format, for example 0771234567">
            <input type="tel" value={form.phone} onChange={update('phone')} placeholder="0771234567" />
          </Field>

          <Field label="Address (optional)" hint="Used to prefill the delivery address at checkout">
            <input type="text" value={form.address} onChange={update('address')} />
          </Field>

          <Field label="I am signing up as">
            <select value={form.role} onChange={update('role')}>
              <option value="CUSTOMER">A customer ordering food</option>
              <option value="RESTAURANT_OWNER">A restaurant owner</option>
              <option value="RIDER">A delivery rider</option>
            </select>
          </Field>

          <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Creating your account...' : 'Create account'}
          </button>
        </form>

        <p className="faint" style={{ marginTop: 14, marginBottom: 0 }}>
          Already registered? <Link to="/login">Sign in</Link>.
        </p>
      </div>
    </div>
  )
}
