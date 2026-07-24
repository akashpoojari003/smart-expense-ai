import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await login(email, password)
      navigate('/dashboard')
    } catch (err: any) {
      setError(err?.response?.data?.error ?? "that didn't work, check your details and try again")
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center px-6">
      <div className="w-full max-w-sm">
        <div className="text-center mb-8">
          <h1 className="font-display italic text-5xl text-ink">splurge</h1>
          <p className="text-ink-soft text-sm mt-2">welcome back</p>
        </div>

        <form onSubmit={handleSubmit} className="glass-card p-7 space-y-4">
          {error && (
            <p className="text-sm font-medium text-rose bg-rose/10 border border-rose/20 rounded-2xl px-4 py-2.5">
              {error}
            </p>
          )}

          <div>
            <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
              Email
            </label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="input-elegant"
            />
          </div>

          <div>
            <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
              Password
            </label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="input-elegant"
            />
          </div>

          <button type="submit" disabled={submitting} className="btn-elegant bg-ink text-canvas w-full disabled:opacity-50">
            {submitting ? 'signing in…' : 'sign in'}
          </button>
        </form>

        <p className="text-center text-sm text-ink-soft mt-5">
          new here?{' '}
          <Link to="/register" className="text-ink font-medium underline decoration-rose/40 underline-offset-4">
            make an account
          </Link>
        </p>
      </div>
    </div>
  )
}
