import { createContext, useContext, useState } from 'react'
const AuthContext = createContext(null)
const DEMO_USERS = [
  { email: 'admin@payloadexpress.com', password: 'admin123', name: 'Administrador', role: 'ADMIN' },
  { email: 'cliente@payloadexpress.com', password: '123456', name: 'Cliente Demonstração', role: 'CLIENTE' }
]
export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => JSON.parse(localStorage.getItem('payload_user') || 'null'))
  function login(email, password) {
    const found = DEMO_USERS.find(item => item.email.toLowerCase() === email.toLowerCase() && item.password === password)
    if (!found) throw new Error('E-mail ou senha inválidos. Utilize uma das contas de demonstração informadas no README.')
    const session = { name: found.name, email: found.email, role: found.role }
    localStorage.setItem('payload_user', JSON.stringify(session))
    localStorage.setItem('payload_token', 'demo-token-not-for-production')
    setUser(session)
    return session
  }
  function register(data) {
    const session = { name: data.nome, email: data.email, role: 'CLIENTE' }
    localStorage.setItem('payload_user', JSON.stringify(session))
    localStorage.setItem('payload_token', 'demo-token-not-for-production')
    setUser(session)
    return session
  }
  function logout() { localStorage.removeItem('payload_user'); localStorage.removeItem('payload_token'); setUser(null) }
  return <AuthContext.Provider value={{ user, login, register, logout }}>{children}</AuthContext.Provider>
}
export const useAuth = () => useContext(AuthContext)
