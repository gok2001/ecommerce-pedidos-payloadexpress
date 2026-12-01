import { api, resetCsrf } from './api.js'
export const authService = {
  async login(email, senha) { const user = await api.post('/auth/login', { email, senha }); resetCsrf(); return user },
  async register(data) { const user = await api.post('/auth/register', data); resetCsrf(); return user },
  me: () => api.get('/auth/me'),
  async logout() { await api.post('/auth/logout'); resetCsrf() }
}
