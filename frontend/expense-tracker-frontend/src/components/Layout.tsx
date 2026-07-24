import { NavLink, useNavigate } from 'react-router-dom'
import type { ReactNode } from 'react'
import { useAuth } from '../context/AuthContext'

export function Layout({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `lift rounded-full px-4 py-1.5 text-sm font-medium transition-colors ${
      isActive ? 'bg-white/80 text-ink shadow-soft' : 'text-ink-soft hover:text-ink'
    }`

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-10 border-b border-white/50" style={{ backdropFilter: 'blur(20px)', background: 'rgba(250, 247, 245, 0.7)' }}>
        <div className="max-w-5xl mx-auto px-6 py-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="font-display italic text-2xl text-ink">splurge</span>
          </div>

          <nav className="flex items-center gap-1">
            <NavLink to="/dashboard" className={navLinkClass}>
              dashboard
            </NavLink>
            <NavLink to="/expenses" className={navLinkClass}>
              entries
            </NavLink>
          </nav>

          <div className="flex items-center gap-3">
            <span className="text-ink-soft text-sm hidden sm:inline">hey, {user?.name?.split(' ')[0]}</span>
            <button onClick={handleLogout} className="btn-elegant bg-white/70 text-ink">
              log out
            </button>
          </div>
        </div>
      </header>

      <main className="max-w-5xl mx-auto px-6 py-8">{children}</main>
    </div>
  )
}
