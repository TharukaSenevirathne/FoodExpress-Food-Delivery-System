/**
 * The single place where this client talks to the backend.
 *
 * Every call goes to the API gateway on port 8080. The gateway validates the JWT and
 * forwards the request to whichever microservice owns the resource, so nothing in the
 * React code knows that there are eight services behind it.
 */

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

const TOKEN_KEY = 'foodexpress.token'

export function getToken() {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

export function setToken(token) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    /* private browsing: the session simply does not survive a reload */
  }
}

/**
 * Carries the error shape that every backend service returns, so a component can
 * show the server's own message and, for a validation failure, each broken rule.
 */
export class ApiError extends Error {
  constructor(status, body, path) {
    const message =
      body?.message ||
      (typeof body === 'string' && body) ||
      `Request failed with status ${status}`
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.path = path
    this.violations = body?.violations ?? []
  }
}

/** True when the session has expired or was never established. */
export function isAuthError(error) {
  return error instanceof ApiError && (error.status === 401 || error.status === 403)
}

async function request(method, path, { body, accept = 'application/json', auth = true } = {}) {
  const headers = { Accept: accept }
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  const token = auth ? getToken() : null
  if (token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(API_BASE_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    // fetch only rejects when the network itself failed, not on a 4xx or 5xx.
    throw new ApiError(
      0,
      { message: `Cannot reach the API gateway at ${API_BASE_URL}. Is the backend running?` },
      path,
    )
  }

  if (response.status === 204) return null

  const isJson = (response.headers.get('content-type') ?? '').includes('json')
  const payload = isJson ? await response.json().catch(() => null) : await response.text()

  if (!response.ok) throw new ApiError(response.status, payload, path)
  return payload
}

export const api = {
  get: (path, options) => request('GET', path, options),
  post: (path, body, options) => request('POST', path, { ...options, body }),
  put: (path, body, options) => request('PUT', path, { ...options, body }),
  patch: (path, body, options) => request('PATCH', path, { ...options, body }),
  delete: (path, options) => request('DELETE', path, options),

  /**
   * Fetches a resource as XML instead of JSON, by sending a different Accept
   * header to the very same URL. Used by the Service Inspector page to show
   * content negotiation at work.
   */
  getXml: (path) => request('GET', path, { accept: 'application/xml' }),
}
