import { createContext, useContext, useEffect, useMemo, useState } from 'react'

const CartContext = createContext(null)
const STORAGE_KEY = 'payload_cart'

function readInitialCart() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]')
    return Array.isArray(saved) ? saved : []
  } catch {
    return []
  }
}

function getStock(product) {
  const value = Number(product?.quantidadeEmEstoque ?? product?.stock ?? 0)
  return Number.isFinite(value) ? Math.max(0, value) : 0
}

export function CartProvider({ children }) {
  const [items, setItems] = useState(readInitialCart)

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(items))
  }, [items])

  function add(product) {
    if (!product || product.ativo === false || product.active === false) return
    const available = getStock(product)
    if (available < 1) return

    setItems(current => {
      const existing = current.find(item => String(item.id) === String(product.id))
      if (existing) {
        return current.map(item => String(item.id) === String(product.id)
          ? { ...item, quantity: Math.min(Number(item.quantity || 0) + 1, available) }
          : item)
      }
      return [...current, { ...product, quantity: 1 }]
    })
  }

  function update(id, quantity) {
    setItems(current => current.map(item => {
      if (String(item.id) !== String(id)) return item
      const available = getStock(item)
      if (available < 1) return item
      const nextQuantity = Number(quantity)
      return { ...item, quantity: Math.max(1, Math.min(Number.isFinite(nextQuantity) ? nextQuantity : 1, available)) }
    }))
  }

  function remove(id) {
    setItems(current => current.filter(item => String(item.id) !== String(id)))
  }

  function clear() {
    setItems([])
  }

  const total = useMemo(
    () => items.reduce((sum, item) => sum + Number(item.preco ?? item.price ?? 0) * Number(item.quantity || 0), 0),
    [items]
  )
  const count = useMemo(
    () => items.reduce((sum, item) => sum + Number(item.quantity || 0), 0),
    [items]
  )

  const value = useMemo(() => ({ items, add, update, remove, clear, total, count }), [items, total, count])
  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useCart() {
  const context = useContext(CartContext)
  if (!context) throw new Error('useCart deve ser usado dentro de CartProvider')
  return context
}
