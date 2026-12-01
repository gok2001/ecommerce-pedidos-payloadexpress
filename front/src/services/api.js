const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:3000'
const API_MODE = import.meta.env.VITE_API_MODE || 'json-server'
const PREFIX = API_MODE === 'spring' ? '/api' : ''

export async function request(path, options = {}) {
  const token = localStorage.getItem('payload_token')
  const headers = { 'Content-Type': 'application/json', ...options.headers }
  if (token) headers.Authorization = `Bearer ${token}`
  const response = await fetch(`${API_URL}${PREFIX}${path}`, { ...options, headers })
  if (!response.ok) {
    let message = `Erro ${response.status} na comunicação com o servidor.`
    try { const body = await response.json(); message = body.message || body.error || message } catch { /* resposta sem JSON */ }
    throw new Error(message)
  }
  if (response.status === 204) return null
  return response.json()
}
export const api = {
  get: path => request(path),
  post: (path, data) => request(path, { method: 'POST', body: JSON.stringify(data) }),
  put: (path, data) => request(path, { method: 'PUT', body: JSON.stringify(data) }),
  patch: (path, data) => request(path, { method: 'PATCH', body: JSON.stringify(data) }),
  delete: path => request(path, { method: 'DELETE' })
}
export const endpoints = {
  produtos: '/produtos', clientes: '/clientes', pedidos: '/pedidos', pagamentos: '/pagamentos', categorias: '/categorias'
}
