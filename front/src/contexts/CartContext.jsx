import { createContext, useContext, useEffect, useMemo, useState } from 'react'
const CartContext = createContext(null)
export function CartProvider({ children }) {
  const [items, setItems] = useState(() => JSON.parse(localStorage.getItem('payload_cart') || '[]'))
  useEffect(() => localStorage.setItem('payload_cart', JSON.stringify(items)), [items])
  const add = product => setItems(old => {
    const found = old.find(item => String(item.id) === String(product.id))
    if (found) return old.map(item => String(item.id) === String(product.id) ? { ...item, quantity: Math.min(item.quantity + 1, Number(product.quantidadeEmEstoque ?? product.stock ?? 99)) } : item)
    return [...old, { ...product, quantity: 1 }]
  })
  const update = (id, quantity) => setItems(old => old.map(item => String(item.id) === String(id) ? { ...item, quantity: Math.max(1, Math.min(Number(quantity) || 1, Number(item.quantidadeEmEstoque ?? item.stock ?? 99))) } : item))
  const remove = id => setItems(old => old.filter(item => String(item.id) !== String(id)))
  const clear = () => setItems([])
  const total = useMemo(() => items.reduce((sum, item) => sum + Number(item.preco ?? item.price ?? 0) * item.quantity, 0), [items])
  const count = items.reduce((sum, item) => sum + item.quantity, 0)
  return <CartContext.Provider value={{ items, add, update, remove, clear, total, count }}>{children}</CartContext.Provider>
}
export const useCart = () => useContext(CartContext)
