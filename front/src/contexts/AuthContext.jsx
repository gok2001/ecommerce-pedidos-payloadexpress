import { createContext, useContext, useMemo, useState } from 'react'
import { api } from '../services/api'

const AuthContext = createContext(null)
const DEMO_USERS = [
  { email: 'admin@payloadexpress.com', password: 'admin123', name: 'Administrador', role: 'ADMIN' },
  { email: 'cliente@payloadexpress.com', password: '123456', name: 'Cliente Demonstração', role: 'CLIENTE' }
]
const mode = import.meta.env.VITE_API_MODE || 'json-server'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('payload_user') || 'null') } catch { return null }
  })
  const [token, setToken] = useState(() => localStorage.getItem('payload_token') || '')

  function persist(session, accessToken) {
    setUser(session)
    setToken(accessToken || '')
    localStorage.setItem('payload_user', JSON.stringify(session))
    if (accessToken) localStorage.setItem('payload_token', accessToken)
  }

  async function login(email, password) {
    if (mode === 'spring') {
      const result = await api.post('/auth/login', { email, senha: password })
      const session = result.usuario || result.user
      if (!session || !result.token) throw new Error('A API não retornou usuário e token.')
      persist({ ...session, role: session.role || session.perfil }, result.token)
      return { ...session, role: session.role || session.perfil }
    }
    const found = DEMO_USERS.find(item => item.email.toLowerCase() === email.toLowerCase() && item.password === password)
    if (!found) throw new Error('E-mail ou senha inválidos. Utilize uma conta de demonstração.')
    const session = { id: found.email, name: found.name, email: found.email, role: found.role }
    persist(session, 'demo-token-not-for-production')
    return session
  }

  async function register(data) {
    if (mode === 'spring') {
      const result = await api.post('/auth/register', { nome: data.nome, email: data.email, cpf: data.cpf, telefone: data.telefone, senha: data.senha })
      if (result.token && (result.usuario || result.user)) {
        const session = result.usuario || result.user
        persist({ ...session, role: session.role || session.perfil || 'CLIENTE' }, result.token)
      }
      return result
    }
    const session = { id: data.id || data.email, name: data.nome, email: data.email, role: 'CLIENTE' }
    persist(session, 'demo-token-not-for-production')
    return session
  }

  function updateUser(next) {
    const merged = { ...user, ...next }
    persist(merged, token)
  }
  function logout() {
    localStorage.removeItem('payload_user')
    localStorage.removeItem('payload_token')
    setUser(null); setToken('')
  }
  const value = useMemo(() => ({ user, token, login, register, logout, updateUser }), [user, token])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth deve ser usado dentro de AuthProvider')
  return context
}
