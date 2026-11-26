import { Routes, Route, Navigate, NavLink, Outlet } from 'react-router-dom';
import { useAuth } from './context/AuthContext.jsx';
import Auth from './pages/Auth.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Resumes from './pages/Resumes.jsx';
import Interview from './pages/Interview.jsx';
import Report from './pages/Report.jsx';

function Shell() {
  const { user, logout } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return (
    <div className="shell">
      <header className="top">
        <span className="brand">NeuroTalk</span>
        <nav>
          <NavLink to="/">Dashboard</NavLink>
          <NavLink to="/resumes">Resumes</NavLink>
        </nav>
        <div className="who"><span>{user.name}</span><button className="btn ghost" onClick={logout}>Log out</button></div>
      </header>
      <main className="page"><Outlet /></main>
    </div>
  );
}

export default function App() {
  const { loading } = useAuth();
  if (loading) return <p className="center muted">Loading…</p>;
  return (
    <Routes>
      <Route path="/login" element={<Auth mode="login" />} />
      <Route path="/register" element={<Auth mode="register" />} />
      <Route element={<Shell />}>
        <Route index element={<Dashboard />} />
        <Route path="resumes" element={<Resumes />} />
        <Route path="session/:id" element={<Interview />} />
        <Route path="report/:id" element={<Report />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
