import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await register(name, email, password)
      navigate('/dashboard')
    } catch (err: any) {
      setError(err?.response?.data?.error ?? 'could not create your account, try again')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center px-6">
      <div className="w-full max-w-sm">
        <div className="text-center mb-8">
          <h1 className="font-display italic text-5xl text-ink">splurge</h1>
          <p className="text-ink-soft text-sm mt-2">start your money journal</p>
        </div>

        <form onSubmit={handleSubmit} className="glass-card p-7 space-y-4">
          {error && (
            <p className="text-sm font-medium text-rose bg-rose/10 border border-rose/20 rounded-2xl px-4 py-2.5">
              {error}
            </p>
          )}

          <div>
            <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
              Name
            </label>
            <input
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="input-elegant"
            />
          </div>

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
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="input-elegant"
            />
            <p className="text-xs text-ink-soft mt-1.5">at least 8 characters</p>
          </div>

          <button type="submit" disabled={submitting} className="btn-elegant bg-ink text-canvas w-full disabled:opacity-50">
            {submitting ? 'creating account…' : 'create account'}
          </button>
        </form>

        <p className="text-center text-sm text-ink-soft mt-5">
          already have an account?{' '}
          <Link to="/login" className="text-ink font-medium underline decoration-rose/40 underline-offset-4">
            sign in
          </Link>
        </p>
      </div>
    </div>
  )
}
