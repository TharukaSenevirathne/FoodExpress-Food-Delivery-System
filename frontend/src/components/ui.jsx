/** Small presentational building blocks shared by every page. */

const CURRENCY = new Intl.NumberFormat('en-LK', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

export function Money({ value, className = '' }) {
  const amount = Number(value ?? 0)
  return <span className={`money ${className}`}>LKR {CURRENCY.format(amount)}</span>
}

/** Colour-coded label for an order or delivery status. */
export function StatusBadge({ status }) {
  if (!status) return null
  const tone = STATUS_TONES[status] ?? 'neutral'
  return <span className={`badge badge-${tone}`}>{humanise(status)}</span>
}

const STATUS_TONES = {
  PENDING_PAYMENT: 'warning',
  PAYMENT_FAILED: 'danger',
  CONFIRMED: 'info',
  PREPARING: 'info',
  READY_FOR_PICKUP: 'accent',
  OUT_FOR_DELIVERY: 'accent',
  DELIVERED: 'success',
  CANCELLED: 'neutral',
  PENDING_ASSIGNMENT: 'warning',
  ASSIGNED: 'info',
  PICKED_UP: 'accent',
  AUTHORIZED: 'success',
  REFUNDED: 'neutral',
  DECLINED: 'danger',
  FAULT: 'danger',
}

export function humanise(value) {
  if (!value) return ''
  return value.charAt(0) + value.slice(1).toLowerCase().replaceAll('_', ' ')
}

export function Stars({ value = 0, count }) {
  const rounded = Math.round(Number(value))
  return (
    <span className="stars" title={`${Number(value).toFixed(1)} out of 5`}>
      <span className="stars-glyphs" aria-hidden="true">
        {'★★★★★'.slice(0, rounded)}
        <span className="stars-empty">{'★★★★★'.slice(rounded)}</span>
      </span>
      {count === undefined ? null : (
        <span className="stars-count">
          {count === 0 ? 'no reviews yet' : `${Number(value).toFixed(1)} (${count})`}
        </span>
      )}
    </span>
  )
}

export function Spinner({ label = 'Loading' }) {
  return (
    <div className="spinner" role="status">
      <span className="spinner-dot" />
      <span>{label}...</span>
    </div>
  )
}

/**
 * Shows an error from the backend, including each broken validation rule when the
 * service returned a list of violations.
 */
export function ErrorBox({ error, onDismiss }) {
  if (!error) return null
  const violations = error.violations ?? []

  return (
    <div className="alert alert-danger" role="alert">
      <div className="alert-head">
        <strong>{error.message}</strong>
        {onDismiss ? (
          <button type="button" className="alert-close" onClick={onDismiss} aria-label="Dismiss">
            ×
          </button>
        ) : null}
      </div>
      {violations.length > 0 ? (
        <ul className="alert-list">
          {violations.map((violation) => (
            <li key={`${violation.field}-${violation.message}`}>
              <code>{violation.field}</code> {violation.message}
            </li>
          ))}
        </ul>
      ) : null}
      {error.status ? <p className="alert-meta">HTTP {error.status} from {error.path}</p> : null}
    </div>
  )
}

export function Notice({ tone = 'info', children }) {
  return <div className={`alert alert-${tone}`}>{children}</div>
}

export function EmptyState({ title, children }) {
  return (
    <div className="empty">
      <p className="empty-title">{title}</p>
      {children ? <p className="empty-body">{children}</p> : null}
    </div>
  )
}

export function Field({ label, hint, error, children }) {
  return (
    <label className="field">
      <span className="field-label">{label}</span>
      {children}
      {hint ? <span className="field-hint">{hint}</span> : null}
      {error ? <span className="field-error">{error}</span> : null}
    </label>
  )
}

const RESTAURANT_IMAGES = {
  'spice hut': '/images/restaurants/spice-hut.jpg',
  'colombo grill': '/images/restaurants/colombo-grill.jpg',
  'ocean basket': '/images/restaurants/ocean-basket.svg',
}

export function resolveRestaurantImage(name, imageUrl) {
  if (imageUrl && !imageUrl.endsWith('.png')) return imageUrl
  const key = String(name ?? '').trim().toLowerCase()
  return RESTAURANT_IMAGES[key] ?? imageUrl ?? null
}

const SOLID_THUMB_COLORS = ['#b64522', '#26694a', '#245b87', '#7b4628', '#5b427c', '#98591c']

/** Restaurant photo or clean solid monogram tile (no gradient backgrounds). */
export function FoodThumb({ name, imageUrl, size = 'md' }) {
  const src = resolveRestaurantImage(name, imageUrl)
  if (src) {
    return (
      <div className={`thumb thumb-${size} thumb-photo`}>
        <img src={src} alt={name ?? 'Food'} loading="lazy" />
      </div>
    )
  }

  const index =
    [...String(name ?? '')].reduce((acc, char) => acc + char.charCodeAt(0), 0) %
    SOLID_THUMB_COLORS.length

  return (
    <div
      className={`thumb thumb-${size}`}
      style={{ backgroundColor: SOLID_THUMB_COLORS[index] }}
      aria-hidden="true"
    >
      {String(name ?? '?').charAt(0).toUpperCase()}
    </div>
  )
}

export function formatDateTime(value) {
  if (!value) return ''
  return new Date(value).toLocaleString('en-GB', {
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  })
}
