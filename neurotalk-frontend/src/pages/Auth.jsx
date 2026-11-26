import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { isMock } from '../api/client.js';

export default function Auth({ mode }) {
  const { user, login, register } = useAuth();
  const nav = useNavigate();
  const [f, setF] = useState({ name: '', email: '', password: '' });
  const [err, setErr] = useState(''); const [busy, setBusy] = useState(false);
  if (user) return <Navigate to="/" replace />;
  const isReg = mode === 'register';
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault(); setErr(''); setBusy(true);
    try {
      const payload = isReg
        ? { name: f.name.trim(), email: f.email.trim().toLowerCase(), password: f.password }
        : { email: f.email.trim().toLowerCase(), password: f.password };
      await (isReg ? register(payload) : login(payload));
      nav('/', { replace: true });
    }
    catch (x) { setErr(x.message); } finally { setBusy(false); }
  };

  return (
    <div className="auth">
      <div className="auth-intro">
        <h1>Practice the interview your resume will actually lead to.</h1>
        <p>Upload your resume, answer questions about your own projects out loud, and get separate feedback on what you said and how you said it.</p>
      </div>
      <form className="card" onSubmit={submit}>
        <h2>{isReg ? 'Create your account' : 'Log in'}</h2>
        {isReg && <label>Full name<input required value={f.name} onChange={set('name')} autoComplete="name" /></label>}
        <label>Email<input type="email" required value={f.email} onChange={set('email')} autoComplete="email" /></label>
        <label>Password<input type="password" required minLength={8} value={f.password} onChange={set('password')} autoComplete={isReg ? 'new-password' : 'current-password'} /></label>
        {err && <p className="error">{err}</p>}
        <button className="btn primary" disabled={busy}>{busy ? 'Please wait…' : isReg ? 'Create account' : 'Log in'}</button>
        <p className="muted small">{isReg ? <>Already registered? <Link to="/login">Log in</Link></> : <>New here? <Link to="/register">Create an account</Link></>}</p>
        {isMock && <p className="muted small">Mock mode: any email and password works.</p>}
      </form>
    </div>
  );
}
