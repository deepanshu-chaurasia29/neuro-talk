import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/client.js';

function Trend({ data, field, label, unit }) {
  const pts = data.filter((d) => d[field] != null);
  if (pts.length < 2) return <div className="card"><h4>{label}</h4><p className="muted small">Complete two sessions with this measurement to see a trend.</p></div>;
  const max = Math.max(...pts.map((p) => p[field])), min = Math.min(...pts.map((p) => p[field]));
  const x = (i) => 10 + (i * 280) / (pts.length - 1), y = (v) => 70 - ((v - min) / (max - min || 1)) * 55;
  return (
    <div className="card">
      <h4>{label}</h4>
      <svg viewBox="0 0 300 80" role="img" aria-label={`${label} across sessions`}>
        <polyline fill="none" stroke="var(--teal)" strokeWidth="2" points={pts.map((p, i) => `${x(i)},${y(p[field])}`).join(' ')} />
        {pts.map((p, i) => <circle key={i} cx={x(i)} cy={y(p[field])} r="3.5" fill="var(--teal)" />)}
      </svg>
      <p className="muted small">First {pts[0][field].toFixed(1)} → latest {pts.at(-1)[field].toFixed(1)} {unit}. Higher or lower isn’t automatically better.</p>
    </div>
  );
}

export default function Dashboard() {
  const nav = useNavigate();
  const [sessions, setSessions] = useState(null); const [sum, setSum] = useState(null);
  const [resumes, setResumes] = useState([]); const [pick, setPick] = useState(''); const [count, setCount] = useState(5);
  const [busy, setBusy] = useState(false); const [err, setErr] = useState('');

  const load = () => Promise.all([api.listSessions(), api.getSummary(), api.listResumes()])
    .then(([s, m, r]) => { setSessions(s); setSum(m); setResumes(r); setPick((p) => p || r[0]?.id || ''); }).catch((e) => setErr(e.message));
  useEffect(() => { load(); }, []);

  const start = async () => {
    setBusy(true); setErr('');
    try { const s = await api.createSession({ resumeId: pick, questionCount: Number(count) }); nav(`/session/${s.id}`); }
    catch (e) { setErr(e.message); setBusy(false); }
  };
  const del = async (id) => { if (confirm('Delete this session and its recordings?')) { await api.deleteSession(id); load(); } };

  return (
    <>
      <h1>Ready for your next practice round?</h1>
      <div className="card start">
        {resumes.length === 0 ? <p>You need a resume first. <Link to="/resumes">Upload one</Link>.</p> : (
          <div className="row wrap">
            <label>Resume<select value={pick} onChange={(e) => setPick(e.target.value)}>{resumes.map((r) => <option key={r.id} value={r.id}>{r.fileName}</option>)}</select></label>
            <label>Questions<select value={count} onChange={(e) => setCount(e.target.value)}>{[3, 5].map((n) => <option key={n}>{n}</option>)}</select></label>
            <button className="btn primary" disabled={busy || !pick} onClick={start}>{busy ? 'Writing questions from your resume…' : 'Start interview'}</button>
          </div>
        )}
        {err && <p className="error">{err}</p>}
      </div>

      <h2>Your progress</h2>
      <div className="grid2">
        <Trend data={sum?.trend || []} field="contentScore" label="Answer content score" unit="/10" />
        <Trend data={sum?.trend || []} field="pace" label="Speaking pace" unit="words/min" />
      </div>

      <h2>Past sessions</h2>
      {sessions?.length === 0 && <p className="muted">No sessions yet. Your completed interviews will appear here.</p>}
      <ul className="list">
        {sessions?.map((s) => (
          <li key={s.id} className="row between">
            <div><b>{new Date(s.createdAt).toLocaleString()}</b><div className="muted small">{s.resumeName} · {s.answeredCount}/{s.questionCount} answered · {s.status === 'COMPLETED' ? 'completed' : 'in progress'}</div></div>
            <div className="row">
              <Link className="btn ghost" to={s.status === 'COMPLETED' ? `/report/${s.id}` : `/session/${s.id}`}>{s.status === 'COMPLETED' ? 'View report' : 'Continue'}</Link>
              <button className="btn ghost danger" onClick={() => del(s.id)}>Delete</button>
            </div>
          </li>
        ))}
      </ul>
    </>
  );
}
