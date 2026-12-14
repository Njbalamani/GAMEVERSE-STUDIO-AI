import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowRight, Fingerprint, Lock, Mail } from 'lucide-react'
import gsap from 'gsap'
import { HeroCanvas } from '../three/HeroCanvas'
import { useAuth } from '../state/AuthContext'
import { ErrorBox } from '../components/ui'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [usernameOrEmail, setUser] = useState('admin@gameverse.studio')
  const [password, setPassword] = useState('Admin@12345')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    gsap.fromTo('.login-copy > *', { opacity: 0, y: 26 }, { opacity: 1, y: 0, stagger: 0.12, duration: 0.8, ease: 'power3.out' })
  }, [])

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setBusy(true); setError('')
    try {
      await login(usernameOrEmail, password)
      navigate((location.state as any)?.from?.pathname || '/', { replace: true })
    } catch (err: any) {
      setError(err.message || 'Sign-in failed')
    } finally { setBusy(false) }
  }

  return <div className="login-wrap">
    <div className="login-canvas">
      <HeroCanvas interactive />
      <div className="login-copy">
        <div className="kicker">AI-assisté · Production intelligence</div>
        <h1>Build worlds.<br /><span className="gradient-text">Command the whole studio.</span></h1>
        <p>Design, scenes, assets, QA, releases and live telemetry in one cinematic command center. The AI never fakes a metric — it explains what the data actually says.</p>
        <div className="pill-group" style={{ marginTop: 22 }}>
          <span className="badge violet">3D SCENE STUDIO</span><span className="badge cyan">GLTF EXPORT</span><span className="badge pink">AI DIRECTOR</span>
        </div>
      </div>
    </div>
    <div className="login-panel">
      <motion.div className="panel login-card" initial={{ opacity: 0, scale: 0.97 }} animate={{ opacity: 1, scale: 1 }} transition={{ duration: 0.5 }}>
        <div className="login-logo"><div className="brand-mark">G</div><div><strong>GAMEVERSE STUDIO AI</strong><div className="eyebrow">SECURE ACCESS / V1.0</div></div></div>
        <div className="eyebrow" style={{ marginBottom: 8 }}>Welcome back</div>
        <h2 style={{ marginBottom: 22 }}>Sign in to your workspace</h2>
        <form onSubmit={submit}>
          <div className="field"><label>Email or username</label><div style={{ position: 'relative' }}>
            <Mail size={14} style={{ position: 'absolute', left: 12, top: 13, color: 'var(--dim)' }} />
            <input value={usernameOrEmail} onChange={e => setUser(e.target.value)} style={{ paddingLeft: 36 }} autoComplete="username" />
          </div></div>
          <div className="field"><label>Password</label><div style={{ position: 'relative' }}>
            <Lock size={14} style={{ position: 'absolute', left: 12, top: 13, color: 'var(--dim)' }} />
            <input type="password" value={password} onChange={e => setPassword(e.target.value)} style={{ paddingLeft: 36 }} autoComplete="current-password" />
          </div></div>
          <ErrorBox error={error} />
          <button className="btn btn-primary" style={{ width: '100%', marginTop: 10 }} disabled={busy}>
            <Fingerprint />{busy ? 'Authenticating…' : 'Enter command center'}<ArrowRight />
          </button>
        </form>
        <div style={{ marginTop: 24 }}>
          <div className="eyebrow" style={{ marginBottom: 10 }}>Demo accounts · click to fill</div>
          <div className="demo-chip" onClick={() => { setUser('admin@gameverse.studio'); setPassword('Admin@12345') }}>
            <span>Administrator</span><span className="mono">Admin@12345</span>
          </div>
          <div className="demo-chip" style={{ marginTop: 7 }} onClick={() => { setUser('lina.designer'); setPassword('Studio@12345') }}>
            <span>Lina · designer</span><span className="mono">Studio@12345</span>
          </div>
          <p style={{ color: 'var(--dim)', fontSize: 10, lineHeight: 1.6, marginTop: 14 }}>
            Demo dataset is labelled sample data. Synthetic telemetry is marked as such and never presented as live player information.
          </p>
        </div>
      </motion.div>
    </div>
  </div>
}
