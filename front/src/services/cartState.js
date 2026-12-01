// Stored cart data is an estimate; checkout always validates the current products on the server.
const available = product => Math.max(0, Math.floor(Number(product.quantidadeEmEstoque ?? product.stock ?? 0) || 0))
export function readCart(value) {
  try {
    const parsed = JSON.parse(value || '[]')
    if (!Array.isArray(parsed)) return []
    return parsed.filter(item => item && typeof item === 'object' && ['string', 'number'].includes(typeof item.id)
      && Number.isFinite(Number(item.preco ?? item.price)) && Number(item.preco ?? item.price) > 0
      && Number.isInteger(item.quantity) && item.quantity > 0)
  } catch { return [] }
}
export function addItem(items, product) {
  if (product.ativo === false || available(product) === 0) return items
  const found = items.find(item => String(item.id) === String(product.id))
  if (!found) return [...items, { ...product, quantity: 1 }]
  return items.map(item => String(item.id) === String(product.id)
    ? { ...product, quantity: Math.min(item.quantity + 1, available(product)) } : item)
}
export function updateItem(items, id, quantity) {
  return items.map(item => String(item.id) === String(id)
    ? { ...item, quantity: Math.max(1, Math.min(Math.floor(Number(quantity)) || 1, available(item))) } : item)
}
