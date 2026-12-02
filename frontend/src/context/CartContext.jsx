import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useAuth } from './AuthContext.jsx'

const CartContext = createContext(null)
const LEGACY_STORAGE_KEY = 'foodexpress.cart'
const EMPTY_STORE = { groups: [] }

function storageKeyFor(user) {
  if (!user) return 'foodexpress.cart.guest'
  if (user.role !== 'CUSTOMER') return null
  return `foodexpress.cart.user.${user.id}`
}

function normalizeStore(parsed) {
  if (!parsed || typeof parsed !== 'object') return EMPTY_STORE
  if (Array.isArray(parsed.groups)) {
    const groups = parsed.groups.filter(
      (g) => g && g.restaurant && Array.isArray(g.lines) && g.lines.length > 0,
    )
    return { groups }
  }
  // Migrate single-restaurant format `{ restaurant, lines }` if present.
  if (parsed.restaurant && Array.isArray(parsed.lines) && parsed.lines.length > 0) {
    return { groups: [{ restaurant: parsed.restaurant, lines: parsed.lines }] }
  }
  return EMPTY_STORE
}

function readStoredCart(key) {
  if (!key) return EMPTY_STORE
  try {
    const raw = localStorage.getItem(key)
    return raw ? normalizeStore(JSON.parse(raw)) : EMPTY_STORE
  } catch {
    return EMPTY_STORE
  }
}

/**
 * The basket, kept in the browser per user until checkout.
 *
 * - Scoped by user id (`foodexpress.cart.user.<id>`) so different accounts never
 *   see each other's baskets.
 * - Groups items by restaurant so adding dishes from a second restaurant never
 *   erases dishes you already added from the first one.
 * - Non-customer roles (owners, riders, admins) cannot hold a basket or check out.
 */
export function CartProvider({ children }) {
  const { user, loading } = useAuth()
  const storageKey = loading ? null : storageKeyFor(user)
  const canUseCart = !user || user.role === 'CUSTOMER'

  const [store, setStore] = useState(() => EMPTY_STORE)

  useEffect(() => {
    try {
      localStorage.removeItem(LEGACY_STORAGE_KEY)
    } catch {
      /* ignore */
    }
  }, [])

  useEffect(() => {
    if (loading) return
    setStore(readStoredCart(storageKey))
  }, [loading, storageKey])

  useEffect(() => {
    if (loading || !storageKey) return
    try {
      localStorage.setItem(storageKey, JSON.stringify(store))
    } catch {
      /* storage unavailable: the basket just will not survive a reload */
    }
  }, [store, loading, storageKey])

  const clear = useCallback(() => setStore(EMPTY_STORE), [])

  const clearRestaurant = useCallback((restaurantId) => {
    setStore((current) => ({
      groups: current.groups.filter((g) => g.restaurant.id !== restaurantId),
    }))
  }, [])

  const addItem = useCallback(
    (restaurant, item, quantity = 1) => {
      if (!canUseCart) return false

      setStore((current) => {
        const restaurantSummary = {
          id: restaurant.id,
          name: restaurant.name,
          deliveryFee: Number(restaurant.deliveryFee),
        }

        const existingGroupIndex = current.groups.findIndex(
          (g) => g.restaurant.id === restaurant.id,
        )

        if (existingGroupIndex === -1) {
          return {
            groups: [
              ...current.groups,
              {
                restaurant: restaurantSummary,
                lines: [
                  {
                    menuItemId: item.id,
                    name: item.name,
                    unitPrice: Number(item.price),
                    quantity,
                  },
                ],
              },
            ],
          }
        }

        const groups = current.groups.map((group, index) => {
          if (index !== existingGroupIndex) return group
          const existingLine = group.lines.find((line) => line.menuItemId === item.id)
          const lines = existingLine
            ? group.lines.map((line) =>
                line.menuItemId === item.id
                  ? { ...line, quantity: line.quantity + quantity }
                  : line,
              )
            : [
                ...group.lines,
                {
                  menuItemId: item.id,
                  name: item.name,
                  unitPrice: Number(item.price),
                  quantity,
                },
              ]
          return { restaurant: restaurantSummary, lines }
        })

        return { groups }
      })

      return false
    },
    [canUseCart],
  )

  const setQuantity = useCallback(
    (menuItemId, quantity, restaurantId) => {
      if (!canUseCart) return
      setStore((current) => {
        const groups = current.groups
          .map((group) => {
            if (restaurantId !== undefined && group.restaurant.id !== restaurantId) {
              return group
            }
            const containsItem = group.lines.some((line) => line.menuItemId === menuItemId)
            if (!containsItem) return group

            const lines =
              quantity <= 0
                ? group.lines.filter((line) => line.menuItemId !== menuItemId)
                : group.lines.map((line) =>
                    line.menuItemId === menuItemId ? { ...line, quantity } : line,
                  )
            return { ...group, lines }
          })
          .filter((group) => group.lines.length > 0)

        return { groups }
      })
    },
    [canUseCart],
  )

  const removeItem = useCallback(
    (menuItemId, restaurantId) => setQuantity(menuItemId, 0, restaurantId),
    [setQuantity],
  )

  const value = useMemo(() => {
    const rawGroups = canUseCart ? store.groups : []
    const groups = rawGroups.map((group) => {
      const itemCount = group.lines.reduce((sum, line) => sum + line.quantity, 0)
      const itemsTotal = group.lines.reduce(
        (sum, line) => sum + line.unitPrice * line.quantity,
        0,
      )
      return { ...group, itemCount, itemsTotal }
    })

    const itemCount = groups.reduce((sum, g) => sum + g.itemCount, 0)
    const itemsTotal = groups.reduce((sum, g) => sum + g.itemsTotal, 0)
    const primary = groups[0] ?? { restaurant: null, lines: [] }

    return {
      groups,
      cart: { restaurant: primary.restaurant, lines: primary.lines },
      itemCount,
      itemsTotal,
      isEmpty: groups.length === 0,
      canUseCart,
      addItem,
      setQuantity,
      removeItem,
      clearRestaurant,
      clear,
    }
  }, [store, canUseCart, addItem, setQuantity, removeItem, clearRestaurant, clear])

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}

export function useCart() {
  const context = useContext(CartContext)
  if (!context) throw new Error('useCart must be used inside a CartProvider')
  return context
}
