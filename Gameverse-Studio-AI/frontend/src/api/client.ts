const BASE = (import.meta.env.VITE_API_BASE_URL as string) || ''
const TOKEN_KEY = 'gameverse.token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token: string) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

export type ApiError = { message: string; status: number }

export async function api<T = any>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  const token = getToken()
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  const response = await fetch(`${BASE}${path}`, { ...init, headers })
  const text = await response.text()
  const body = text ? safeJson(text) : null
  if (!response.ok) {
    if (response.status === 401 && !path.includes('/auth/login')) clearToken()
    const error: ApiError = {
      status: response.status,
      message: body?.message || body?.detail || body?.error || `Request failed (${response.status})`,
    }
    throw error
  }
  return body as T
}

function safeJson(text: string) {
  try { return JSON.parse(text) } catch { return { message: text } }
}

export const get = <T = any>(path: string) => api<T>(path)
export const post = <T = any>(path: string, body?: any) =>
  api<T>(path, { method: 'POST', body: body instanceof FormData ? body : JSON.stringify(body ?? {}) })
export const put = <T = any>(path: string, body: any) =>
  api<T>(path, { method: 'PUT', body: JSON.stringify(body) })
export const patch = <T = any>(path: string, body: any) =>
  api<T>(path, { method: 'PATCH', body: JSON.stringify(body) })
export const del = <T = any>(path: string) => api<T>(path, { method: 'DELETE' })
export const apiBase = BASE
