import { createContext, useContext, useEffect, useMemo, useState } from 'react'
const CartContext = createContext(null)
import { readCart, addItem, updateItem } from '../services/cartState.js'
export function CartProvider({ children }) {
  const [items, setItems] = useState(() => readCart(localStorage.getItem('payload_cart')))
  useEffect(() => localStorage.setItem('payload_cart', JSON.stringify(items)), [items])
  const add = product => setItems(old => addItem(old, product))
  const update = (id, quantity) => setItems(old => updateItem(old, id, quantity))
  const remove = id => setItems(old => old.filter(item => String(item.id) !== String(id)))
  const clear = () => setItems([])
  const total = useMemo(() => items.reduce((sum, item) => sum + Number(item.preco ?? item.price ?? 0) * item.quantity, 0), [items])
  const count = items.reduce((sum, item) => sum + item.quantity, 0)
  return <CartContext.Provider value={{ items, add, update, remove, clear, total, count }}>{children}</CartContext.Provider>
}
export const useCart = () => useContext(CartContext)
