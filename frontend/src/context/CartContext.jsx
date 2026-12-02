import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'

const CartContext = createContext(null)
const STORAGE_KEY = 'foodexpress.cart'

function readStoredCart() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

/**
 * The basket, kept in the browser until checkout.
 *
 * Prices are held here only to render the running total. They are never sent to the
 * server: POST /api/orders carries menu item ids and quantities, and order-service
 * asks restaurant-service for the real prices. If someone edited localStorage, the
 * order would still be priced correctly.
 *
 * One basket holds dishes from one restaurant, because an order belongs to a single
 * kitchen. Adding a dish from another restaurant asks to start a new basket.
 */
export function CartProvider({ children }) {
  const [cart, setCart] = useState(() => readStoredCart() ?? { restaurant: null, lines: [] })

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(cart))
    } catch {
      /* storage unavailable: the basket just will not survive a reload */
    }
  }, [cart])

  const clear = useCallback(() => setCart({ restaurant: null, lines: [] }), [])

  const addItem = useCallback((restaurant, item, quantity = 1) => {
    let switched = false

    setCart((current) => {
      const differentRestaurant = current.restaurant && current.restaurant.id !== restaurant.id
      const base = differentRestaurant ? [] : current.lines
      switched = Boolean(differentRestaurant)

      const existing = base.find((line) => line.menuItemId === item.id)
      const lines = existing
        ? base.map((line) =>
            line.menuItemId === item.id
              ? { ...line, quantity: line.quantity + quantity }
              : line,
          )
        : [
            ...base,
            {
              menuItemId: item.id,
              name: item.name,
              unitPrice: Number(item.price),
              quantity,
            },
          ]

      return {
        restaurant: { id: restaurant.id, name: restaurant.name, deliveryFee: Number(restaurant.deliveryFee) },
        lines,
      }
    })

    return switched
  }, [])

  const setQuantity = useCallback((menuItemId, quantity) => {
    setCart((current) => {
      const lines =
        quantity <= 0
          ? current.lines.filter((line) => line.menuItemId !== menuItemId)
          : current.lines.map((line) =>
              line.menuItemId === menuItemId ? { ...line, quantity } : line,
            )

      return lines.length === 0 ? { restaurant: null, lines: [] } : { ...current, lines }
    })
  }, [])

  const removeItem = useCallback((menuItemId) => setQuantity(menuItemId, 0), [setQuantity])

  const value = useMemo(() => {
    const itemCount = cart.lines.reduce((sum, line) => sum + line.quantity, 0)
    const itemsTotal = cart.lines.reduce((sum, line) => sum + line.unitPrice * line.quantity, 0)

    return {
      cart,
      itemCount,
      itemsTotal,
      isEmpty: cart.lines.length === 0,
      addItem,
      setQuantity,
      removeItem,
      clear,
    }
  }, [cart, addItem, setQuantity, removeItem, clear])

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}

export function useCart() {
  const context = useContext(CartContext)
  if (!context) throw new Error('useCart must be used inside a CartProvider')
  return context
}
