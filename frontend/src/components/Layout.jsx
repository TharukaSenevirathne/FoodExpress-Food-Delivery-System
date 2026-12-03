import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { useCart } from '../context/CartContext.jsx'
import { notifications as notificationsApi } from '../api/endpoints.js'
import { formatDateTime } from './ui.jsx'

/** The shell every page is rendered inside: header, navigation and footer. */
export default function Layout() {
  const { user, logout, isLoggedIn, hasRole } = useAuth()
  const { itemCount } = useCart()
  const navigate = useNavigate()

  return (
    <div className="app">
      <header className="header">
        <div className="header-inner">
          <Link to="/" className="brand">
            <img src="/images/logo.jpg" alt="FoodExpress logo" className="brand-logo" />
            <span className="brand-text">
              Food<strong>Express</strong>
            </span>
          </Link>

          <nav className="nav">
            <NavLink to="/" end>
              Restaurants
            </NavLink>
            {hasRole('CUSTOMER') ? <NavLink to="/orders">My orders</NavLink> : null}
            {hasRole('RESTAURANT_OWNER') ? <NavLink to="/owner">Restaurant</NavLink> : null}
            {hasRole('RIDER') ? <NavLink to="/rider">Deliveries</NavLink> : null}
            {hasRole('ADMIN') ? <NavLink to="/admin">Admin</NavLink> : null}
            <NavLink to="/inspector">Service inspector</NavLink>
          </nav>

          <div className="header-actions">
            {isLoggedIn ? <NotificationBell /> : null}

            {!isLoggedIn || hasRole('CUSTOMER') ? (
              <Link to="/cart" className="cart-link" aria-label={`Basket, ${itemCount} items`}>
                Basket
                {itemCount > 0 ? <span className="cart-count">{itemCount}</span> : null}
              </Link>
            ) : null}

            {isLoggedIn ? (
              <div className="user-chip">
                <span className="user-name">{user.fullName}</span>
                <span className="user-role">{user.role.replaceAll('_', ' ').toLowerCase()}</span>
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={() => {
                    logout()
                    navigate('/')
                  }}
                >
                  Sign out
                </button>
              </div>
            ) : (
              <Link to="/login" className="btn btn-primary btn-sm">
                Sign in
              </Link>
            )}
          </div>
        </div>
      </header>

      <main className="main">
        <Outlet />
      </main>

      <footer className="footer">
        <p>
          FoodExpress &middot; IS 7108 Web Service Technology &middot; Faculty of Computing,
          Sabaragamuwa University of Sri Lanka
        </p>
        <p className="footer-tech">
          React client &rarr; Spring Cloud Gateway &rarr; REST microservices &middot; payments over
          SOAP
        </p>
      </footer>
    </div>
  )
}

/** Bell menu backed by notification-service. */
function NotificationBell() {
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState([])
  const [unread, setUnread] = useState(0)

  useEffect(() => {
    let cancelled = false

    const refresh = () => {
      notificationsApi
        .unreadCount()
        .then((result) => {
          if (!cancelled) setUnread(result.unread)
        })
        .catch(() => {
          /* the bell is not important enough to show an error for */
        })
    }

    refresh()
    // Polling keeps this simple. A production system would use server-sent events.
    const timer = setInterval(refresh, 15000)
    return () => {
      cancelled = true
      clearInterval(timer)
    }
  }, [])

  const toggle = async () => {
    const next = !open
    setOpen(next)
    if (!next) return

    try {
      setItems(await notificationsApi.mine())
      await notificationsApi.markAllRead()
      setUnread(0)
    } catch {
      /* ignore */
    }
  }

  return (
    <div className="bell-wrap">
      <button type="button" className="bell" onClick={toggle} aria-label="Notifications">
        Alerts
        {unread > 0 ? <span className="bell-count">{unread}</span> : null}
      </button>

      {open ? (
        <div className="bell-menu">
          <div className="bell-menu-head">
            <strong>Notifications</strong>
            <span className="muted">from notification-service</span>
          </div>
          {items.length === 0 ? (
            <p className="bell-empty">Nothing yet.</p>
          ) : (
            <ul className="bell-list">
              {items.slice(0, 12).map((item) => (
                <li key={item.id}>
                  <span className="bell-subject">{item.subject}</span>
                  <span className="bell-message">{item.message}</span>
                  <span className="bell-time">
                    {item.channel} &middot; {formatDateTime(item.createdAt)}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>
      ) : null}
    </div>
  )
}
