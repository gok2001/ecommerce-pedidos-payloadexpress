export const API_MODE = import.meta.env.VITE_API_MODE || 'json-server'
export const IS_SPRING_API = API_MODE === 'spring'
const DEFAULT_API_URL = IS_SPRING_API ? 'http://localhost:8080' : 'http://localhost:3000'
const API_URL = (import.meta.env.VITE_API_URL || DEFAULT_API_URL).replace(/\/$/, '')
const PREFIX = IS_SPRING_API ? '/api/v1' : ''

export async function request(path, options = {}) {
  const token = localStorage.getItem('payload_token')
  const headers = { Accept: 'application/json', ...options.headers }
  if (options.body && !headers['Content-Type']) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(`${API_URL}${PREFIX}${path}`, { ...options, headers })
  } catch {
    throw new Error(`Não foi possível conectar à API em ${API_URL}. Verifique se o Back-End está iniciado e se a URL está correta.`)
  }

  if (!response.ok) {
    let message = `Erro ${response.status} na comunicação com o servidor.`
    try {
      const body = await response.json()
      message = body.mensagem || body.message || body.error || message
    } catch { /* resposta sem JSON */ }
    throw new Error(message)
  }
  if (response.status === 204) return null
  const contentType = response.headers.get('content-type') || ''
  return contentType.includes('application/json') ? response.json() : null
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
