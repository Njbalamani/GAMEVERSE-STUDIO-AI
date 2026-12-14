import { NavLink, useLocation } from 'react-router-dom'
import {
  Activity, Boxes, ChevronRight, Cpu, FlaskConical, FolderKanban, Home, Layers,
  Package, Rocket, ScrollText, Settings2, Sparkles, Wifi,
} from 'lucide-react'
import { useAuth } from '../state/AuthContext'

const globalNav = [
  { to: '/', label: 'Command Center', icon: Home },
  { to: '/projects', label: 'Productions', icon: FolderKanban },
  { to: '/ai', label: 'AI Studio', icon: Sparkles },
]

export function Layout({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth()
  const location = useLocation()
  const match = location.pathname.match(/\/projects\/(\d+)/)
  const projectId = match?.[1]
  const projectNav = projectId ? [
    { to: `/projects/${projectId}`, label: 'Overview', icon: Activity },
    { to: `/projects/${projectId}/design`, label: 'Design Bible', icon: ScrollText },
    { to: `/projects/${projectId}/scenes`, label: 'Scene Studio', icon: Boxes },
    { to: `/projects/${projectId}/assets`, label: 'Asset Vault', icon: Package },
    { to: `/projects/${projectId}/levels`, label: 'Levels', icon: Layers },
    { to: `/projects/${projectId}/testing`, label: 'QA & Crash Lab', icon: FlaskConical },
    { to: `/projects/${projectId}/releases`, label: 'Releases', icon: Rocket },
    { to: `/projects/${projectId}/multiplayer`, label: 'Live Telemetry', icon: Wifi },
    { to: `/projects/${projectId}/assistant`, label: 'AI Director', icon: Cpu },
  ] : []

  const current = [...globalNav, ...projectNav].find(item =>
    item.to === location.pathname || (item.to !== '/' && item.to !== '/projects' && location.pathname.startsWith(item.to + '/')))?.label || 'Workspace'

  return <div className="app-shell">
    <aside className="sidebar">
      <NavLink to="/" className="brand">
        <div className="brand-mark">G</div>
        <div className="brand-name">GAMEVERSE<span>STUDIO AI / v1.0</span></div>
      </NavLink>
      <div className="nav-group">
        <div className="nav-label">Workspace</div>
        {globalNav.map(item => <NavLink key={item.to} to={item.to} end={item.to === '/'} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
          <item.icon />{item.label}
        </NavLink>)}
      </div>
      {projectNav.length > 0 && <div className="nav-group">
        <div className="nav-label">Active production</div>
        {projectNav.map(item => <NavLink key={item.to} to={item.to} end={item.to === `/projects/${projectId}`} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
          <item.icon />{item.label}
        </NavLink>)}
      </div>}
      <div className="sidebar-footer">
        <div className="user-chip">
          <div className="avatar" style={{ background: user?.avatarColor || '#7c5cff' }}>
            {(user?.displayName || '?').split(' ').map(part => part[0]).join('').slice(0, 2)}
          </div>
          <div style={{ minWidth: 0, flex: 1 }}>
            <div className="user-name">{user?.displayName}</div>
            <div className="user-role">{user?.roles?.[0]?.replace('ROLE_', '')}</div>
          </div>
          <button className="btn btn-ghost btn-xs" title="Sign out" onClick={logout}><Settings2 /></button>
        </div>
      </div>
    </aside>
    <main className="main">
      <header className="topbar">
        <div>
          <div className="crumb">GAMEVERSE / {current.toUpperCase()} <ChevronRight size={10} style={{ verticalAlign: -2 }} /></div>
          <div className="topbar-title">{current}</div>
        </div>
        <div className="topbar-actions">
          <span className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}><span className="status-dot" />SYSTEM ONLINE</span>
          <span className="badge violet">H2 DEV</span>
        </div>
      </header>
      <div className="page">{children}</div>
    </main>
  </div>
}
