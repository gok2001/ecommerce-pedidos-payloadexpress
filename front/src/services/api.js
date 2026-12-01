const API_URL = import.meta.env?.VITE_API_URL || 'http://localhost:8080'
const API_MODE = import.meta.env?.VITE_API_MODE || 'spring'
const PREFIX = API_MODE === 'spring' ? '/api/v1' : ''
let csrfPromise
export const resetCsrf = () => { csrfPromise = undefined }
async function csrfToken() {
  if (!csrfPromise) csrfPromise = request('/auth/csrf').catch(error => { resetCsrf(); throw error })
  return csrfPromise
}
export class ApiError extends Error {
  constructor(message, status) { super(message); this.name = 'ApiError'; this.status = status }
}
export async function request(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...options.headers }
  if (API_MODE === 'spring' && options.method && !['GET', 'HEAD'].includes(options.method)) {
    const csrf = await csrfToken()
    headers[csrf.headerName] = csrf.token
  }
  let response
  try { response = await fetch(`${API_URL}${PREFIX}${path}`, { ...options, headers, credentials: 'include' }) }
  catch { throw new ApiError('Não foi possível conectar à API. Verifique sua conexão e tente novamente.', 0) }
  if (!response.ok) {
    let message = `Erro ${response.status} na comunicação com o servidor.`
    try { const body = await response.json(); message = body.message || body.error || message } catch { /* resposta sem JSON */ }
    if (response.status === 403) resetCsrf()
    if (response.status === 401) {
      resetCsrf()
      if (!path.startsWith('/auth/')) window.dispatchEvent(new Event('payload:unauthorized'))
    }
    throw new ApiError(message, response.status)
  }
  if (response.status === 204) return null
  return response.json()
}
export const api = {
  get: path => request(path),
  post: (path, data, headers) => request(path, { method: 'POST', body: JSON.stringify(data), headers }),
  put: (path, data) => request(path, { method: 'PUT', body: JSON.stringify(data) }),
  patch: (path, data) => request(path, { method: 'PATCH', body: JSON.stringify(data) }),
  delete: path => request(path, { method: 'DELETE' })
}
export const endpoints = {
  produtos: '/produtos', clientes: '/clientes', pedidos: '/pedidos', pagamentos: '/pagamentos', categorias: '/categorias'
}
