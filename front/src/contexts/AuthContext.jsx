import { createContext, useContext, useEffect, useState } from 'react'
import { api, IS_SPRING_API } from '../services/api'

const AuthContext = createContext(null)
const DEMO_USERS = [
  { email: 'admin@payloadexpress.com', password: 'admin123', name: 'Administrador', role: 'ADMIN' },
  { email: 'cliente@payloadexpress.com', password: '123456', name: 'Cliente Demonstração', role: 'CLIENTE' }
]

function normalizeUser(user = {}) {
  return {
    id: user.id ?? user.documento ?? user.email,
    clienteId: user.documento ?? user.id,
    cpf: user.documento ?? '',
    documento: user.documento ?? '',
    name: user.nome ?? user.name ?? user.email,
    nome: user.nome ?? user.name ?? user.email,
    email: user.email,
    telefone: user.telefone ?? '',
    endereco: user.endereco ?? '',
    role: String(user.role ?? user.perfil ?? 'CLIENTE').toUpperCase()
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('payload_user') || 'null') } catch { return null }
  })
  const [token, setToken] = useState(() => localStorage.getItem('payload_token') || '')

  function persist(session, accessToken = token) {
    setUser(session)
    setToken(accessToken || '')
    localStorage.setItem('payload_user', JSON.stringify(session))
    if (accessToken) localStorage.setItem('payload_token', accessToken)
    else localStorage.removeItem('payload_token')
  }

  function logout() {
    localStorage.removeItem('payload_user')
    localStorage.removeItem('payload_token')
    setUser(null)
    setToken('')
  }

  useEffect(() => {
    if (!IS_SPRING_API) return
    if (!token) {
      if (user) logout()
      return
    }
    let active = true
    api.get('/auth/me').then(profile => {
      if (active) persist(normalizeUser(profile), token)
    }).catch(() => {
      if (active) logout()
    })
    return () => { active = false }
    // Valida o token salvo ao abrir a aplicação; o efeito não deve reiniciar a cada alteração do perfil.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  async function login(email, password) {
    if (IS_SPRING_API) {
      const result = await api.post('/auth/login', { email, senha: password })
      const session = normalizeUser(result.usuario)
      persist(session, result.token)
      return session
    }

    const found = DEMO_USERS.find(item => item.email.toLowerCase() === email.toLowerCase() && item.password === password)
    if (!found) throw new Error('E-mail ou senha inválidos. Utilize uma conta de demonstração.')
    const session = normalizeUser({ nome: found.name, email: found.email, role: found.role })
    persist(session, 'demo-token-not-for-production')
    return session
  }

  async function register(data) {
    if (IS_SPRING_API) {
      const result = await api.post('/auth/register', {
        nome: data.nome,
        documento: String(data.documento || data.cpf || '').replace(/\D/g, ''),
        email: data.email,
        telefone: String(data.telefone || '').replace(/\D/g, ''),
        endereco: data.endereco,
        senha: data.senha
      })
      const session = normalizeUser(result.usuario)
      persist(session, result.token)
      return session
    }

    const session = normalizeUser({
      id: data.id || data.documento || data.cpf || data.email,
      documento: data.documento || data.cpf,
      nome: data.nome,
      email: data.email,
      telefone: data.telefone,
      endereco: data.endereco,
      role: 'CLIENTE'
    })
    persist(session, 'demo-token-not-for-production')
    return session
  }

  function updateUser(next) {
    const merged = { ...user, ...next }
    persist(merged, token)
  }

  const value = { user, token, login, register, logout, updateUser }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth deve ser usado dentro de AuthProvider')
  return context
}
