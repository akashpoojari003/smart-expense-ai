import axios from 'axios'

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
})

// Attach the JWT to every outgoing request, if we have one
apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('ledger_token')
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// If a request comes back unauthorized, the token is stale/expired — clear it
// and bounce to login rather than leaving the UI in a broken half-authed state.
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('ledger_token')
      localStorage.removeItem('ledger_user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)
