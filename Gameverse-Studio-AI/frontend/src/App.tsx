import { useEffect } from 'react'
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import gsap from 'gsap'
import { Layout } from './components/Layout'
import { AuthProvider, useAuth } from './state/AuthContext'
import { LoginPage } from './pages/LoginPage'
import { DashboardPage } from './pages/DashboardPage'
import { ProjectsPage } from './pages/ProjectsPage'
import { ProjectOverviewPage } from './pages/ProjectOverviewPage'
import { DesignPage } from './pages/DesignPage'
import { ScenesPage } from './pages/ScenesPage'
import { AssetsPage } from './pages/AssetsPage'
import { LevelsPage } from './pages/LevelsPage'
import { TestingPage } from './pages/TestingPage'
import { ReleasesPage } from './pages/ReleasesPage'
import { MultiplayerPage } from './pages/MultiplayerPage'
import { AssistantPage } from './pages/AssistantPage'
import { AIPage } from './pages/AIPage'

function Protected() {
  const { user, ready } = useAuth()
  const location = useLocation()
  if (!ready) return <div className="spinner" />
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  return <Layout><PageTransition><Outlet /></PageTransition></Layout>
}

function PageTransition({ children }: { children: React.ReactNode }) {
  const location = useLocation()
  useEffect(() => {
    gsap.fromTo('.page', { opacity: 0, y: 14 }, { opacity: 1, y: 0, duration: 0.45, ease: 'power3.out' })
  }, [location.pathname])
  return <>{children}</>
}

export default function App() {
  return <BrowserRouter>
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginGate />} />
        <Route element={<Protected />}>
          <Route index element={<DashboardPage />} />
          <Route path="projects" element={<ProjectsPage />} />
          <Route path="ai" element={<AIPage />} />
          <Route path="projects/:projectId" element={<ProjectOverviewPage />} />
          <Route path="projects/:projectId/design" element={<DesignPage />} />
          <Route path="projects/:projectId/scenes" element={<ScenesPage />} />
          <Route path="projects/:projectId/assets" element={<AssetsPage />} />
          <Route path="projects/:projectId/levels" element={<LevelsPage />} />
          <Route path="projects/:projectId/testing" element={<TestingPage />} />
          <Route path="projects/:projectId/releases" element={<ReleasesPage />} />
          <Route path="projects/:projectId/multiplayer" element={<MultiplayerPage />} />
          <Route path="projects/:projectId/assistant" element={<AssistantPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  </BrowserRouter>
}

function LoginGate() {
  const { user, ready } = useAuth()
  if (!ready) return <div className="spinner" />
  return user ? <Navigate to="/" replace /> : <LoginPage />
}
