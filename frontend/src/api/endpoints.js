import { api } from './client.js'

/**
 * Every backend call the application makes, grouped by the service that answers it.
 *
 * Keeping them together makes the web-service surface of the project easy to read:
 * each function below is one HTTP request, and the comment says which microservice
 * the gateway routes it to and which HTTP method it uses.
 */

// ------------------------------------------------------- USER-SERVICE (8081)

export const auth = {
  /** POST /api/auth/register - public */
  register: (payload) => api.post('/api/auth/register', payload, { auth: false }),

  /** POST /api/auth/login - public */
  login: (email, password) => api.post('/api/auth/login', { email, password }, { auth: false }),

  /** GET /api/auth/me - resolves the token back into a profile */
  me: () => api.get('/api/auth/me'),
}

export const users = {
  /** GET /api/users?role=RIDER - admin only */
  list: (role) => api.get(`/api/users${role ? `?role=${role}` : ''}`),

  /** PUT /api/users/{id} */
  updateProfile: (id, payload) => api.put(`/api/users/${id}`, payload),

  /** PATCH /api/users/{id}/status - admin only */
  setActive: (id, active) => api.patch(`/api/users/${id}/status`, { active }),
}

// ------------------------------------------------- RESTAURANT-SERVICE (8082)

export const restaurants = {
  /** GET /api/restaurants - public, all filters optional */
  search: ({ city, cuisine, search, openOnly } = {}) => {
    const params = new URLSearchParams()
    if (city) params.set('city', city)
    if (cuisine) params.set('cuisine', cuisine)
    if (search) params.set('search', search)
    if (openOnly) params.set('openOnly', 'true')
    const query = params.toString()
    return api.get(`/api/restaurants${query ? `?${query}` : ''}`)
  },

  /** GET /api/restaurants/{id} - public */
  byId: (id) => api.get(`/api/restaurants/${id}`),

  /** The same resource, asked for as XML instead of JSON */
  byIdAsXml: (id) => api.getXml(`/api/restaurants/${id}`),

  /** GET /api/restaurants/{id}/menu - public */
  menu: (id) => api.get(`/api/restaurants/${id}/menu`),

  /** GET /api/restaurants/cuisines - public */
  cuisines: () => api.get('/api/restaurants/cuisines'),

  /** GET /api/restaurants/mine - the restaurants of the signed-in owner */
  mine: () => api.get('/api/restaurants/mine'),

  /** PATCH /api/restaurants/{id}/status */
  setOpen: (id, open) => api.patch(`/api/restaurants/${id}/status`, { open }),

  /** POST /api/restaurants/{id}/menu */
  addMenuItem: (id, payload) => api.post(`/api/restaurants/${id}/menu`, payload),

  /** PUT /api/menu-items/{id} */
  updateMenuItem: (itemId, payload) => api.put(`/api/menu-items/${itemId}`, payload),

  /** PATCH /api/menu-items/{id}/availability */
  setItemAvailable: (itemId, available) =>
    api.patch(`/api/menu-items/${itemId}/availability`, { available }),

  /** DELETE /api/menu-items/{id} */
  deleteMenuItem: (itemId) => api.delete(`/api/menu-items/${itemId}`),
}

// ------------------------------------------------------ ORDER-SERVICE (8083)

export const orders = {
  /** POST /api/orders - the checkout; triggers the SOAP payment call */
  place: (payload) => api.post('/api/orders', payload),

  /** GET /api/orders/mine */
  mine: () => api.get('/api/orders/mine'),

  /** GET /api/orders/{id} */
  byId: (id) => api.get(`/api/orders/${id}`),

  /** GET /api/orders?restaurantId={id} - the queue of one restaurant */
  forRestaurant: (restaurantId) => api.get(`/api/orders?restaurantId=${restaurantId}`),

  /** GET /api/orders - every order, admin only */
  all: () => api.get('/api/orders'),

  /** PATCH /api/orders/{id}/status */
  changeStatus: (id, status) => api.patch(`/api/orders/${id}/status`, { status }),

  /** POST /api/orders/{id}/cancel - refunds over SOAP when money was taken */
  cancel: (id, reason) => api.post(`/api/orders/${id}/cancel`, { reason }),

  /** GET /api/payments/orders/{id}/soap-trace - the raw SOAP envelopes */
  soapTrace: (id) => api.get(`/api/payments/orders/${id}/soap-trace`),

  /** GET /api/payments/service-endpoint - where the SOAP service and its WSDL are */
  paymentEndpoint: () => api.get('/api/payments/service-endpoint'),
}

// --------------------------------------------------- DELIVERY-SERVICE (8085)

export const deliveries = {
  /** GET /api/deliveries/available - the open job board */
  available: () => api.get('/api/deliveries/available'),

  /** GET /api/deliveries/mine */
  mine: () => api.get('/api/deliveries/mine'),

  /** POST /api/deliveries/{id}/accept */
  accept: (id) => api.post(`/api/deliveries/${id}/accept`),

  /** POST /api/deliveries/{id}/assign - admin or restaurant owner assigns a rider */
  assign: (id, riderId) => api.post(`/api/deliveries/${id}/assign`, { riderId }),

  /** GET /api/deliveries/restaurant/{restaurantId} - restaurant owner or admin */
  forRestaurant: (restaurantId) => api.get(`/api/deliveries/restaurant/${restaurantId}`),

  /** PATCH /api/deliveries/{id}/status */
  changeStatus: (id, status, reason) =>
    api.patch(`/api/deliveries/${id}/status`, { status, reason }),

  /** GET /api/deliveries/order/{reference} - customer tracking */
  byOrderReference: (reference) => api.get(`/api/deliveries/order/${reference}`),

  /** GET /api/deliveries - admin only */
  all: () => api.get('/api/deliveries'),
}

// ----------------------------------------------- NOTIFICATION-SERVICE (8086)

export const notifications = {
  /** GET /api/notifications/mine */
  mine: () => api.get('/api/notifications/mine'),

  /** GET /api/notifications/unread-count */
  unreadCount: () => api.get('/api/notifications/unread-count'),

  /** PATCH /api/notifications/{id}/read */
  markRead: (id) => api.patch(`/api/notifications/${id}/read`),

  /** PATCH /api/notifications/read-all */
  markAllRead: () => api.patch('/api/notifications/read-all'),
}

// ----------------------------------------------------- REVIEW-SERVICE (8087)

export const reviews = {
  /** POST /api/reviews - verified against the order before it is stored */
  create: (payload) => api.post('/api/reviews', payload),

  /** GET /api/reviews/restaurant/{id} - public */
  forRestaurant: (restaurantId) => api.get(`/api/reviews/restaurant/${restaurantId}`),

  /** GET /api/reviews/mine */
  mine: () => api.get('/api/reviews/mine'),

  /** DELETE /api/reviews/{id} */
  remove: (id) => api.delete(`/api/reviews/${id}`),
}

// --------------------------------------------------------- API GATEWAY (8080)

export const registry = {
  /** GET /api/registry/services - what is currently registered in Eureka */
  services: () => api.get('/api/registry/services', { auth: false }),

  /** GET /api/registry/routes - the gateway routing table */
  routes: () => api.get('/api/registry/routes', { auth: false }),

  /** GET /api/registry/public-routes - which routes need no token */
  publicRoutes: () => api.get('/api/registry/public-routes', { auth: false }),
}
