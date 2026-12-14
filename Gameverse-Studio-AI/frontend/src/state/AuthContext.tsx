import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { clearToken, get, getToken, post, setToken } from '../api/client'

type User = { id: number; username: string; email: string; displayName: string; title: string; avatarColor: string; roles: string[] }
type AuthState = {
  user: User | null
  ready: boolean
  login: (usernameOrEmail: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthState>(null as any)

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [ready, setReady] = useState(false)

  useEffect(() => {
    if (!getToken()) { setReady(true); return }
    get<User>('/api/auth/me').then(setUser).catch(() => clearToken()).finally(() => setReady(true))
  }, [])

  const value = useMemo<AuthState>(() => ({
    user,
    ready,
    login: async (usernameOrEmail, password) => {
      const result = await post<{ token: string; user: User }>('/api/auth/login', { usernameOrEmail, password })
      setToken(result.token)
      setUser(result.user)
    },
    logout: () => { clearToken(); setUser(null) },
  }), [user, ready])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
