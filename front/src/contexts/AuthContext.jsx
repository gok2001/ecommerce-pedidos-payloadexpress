import { createContext, useContext, useEffect, useState } from 'react'
import { authService } from '../services/authService.js'
const AuthContext = createContext(null)
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    localStorage.removeItem('payload_user')
    localStorage.removeItem('payload_token')
    authService.me().then(value => { if (active) setUser(value) })
      .catch(e => { if (active && e.status !== 401) setError(e.message) })
      .finally(() => { if (active) setLoading(false) })
    const unauthorized = () => { setUser(null); setError('Sua sessão expirou. Entre novamente.') }
    window.addEventListener('payload:unauthorized', unauthorized)
    return () => { active = false; window.removeEventListener('payload:unauthorized', unauthorized) }
  }, [])
  async function login(email, password) {
    const session = await authService.login(email, password)
    setUser(session); setError(''); return session
  }
  async function register(data) {
    const session = await authService.register(data)
    setUser(session); setError(''); return session
  }
  async function logout() {
    try { await authService.logout(); setUser(null); setError('') }
    catch (e) { if (e.status === 401) setUser(null); else setError(`Não foi possível sair: ${e.message}`) }
  }
  return <AuthContext.Provider value={{ user, loading, error, login, register, logout }}>{children}</AuthContext.Provider>
}
export const useAuth = () => useContext(AuthContext)
