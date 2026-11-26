import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client.js';
import Feedback from '../components/Feedback.jsx';

export default function Report() {
  const { id } = useParams();
  const [r, setR] = useState(null); const [err, setErr] = useState('');
  useEffect(() => { api.getReport(id).then(setR).catch((e) => setErr(e.message)); }, [id]);
  if (err) return <p className="error">{err}</p>;
  if (!r) return <p className="muted">Loading report…</p>;
  const scores = r.items.map((i) => i.answer?.evaluation?.score).filter((s) => s != null);
  const avg = scores.length ? (scores.reduce((a, b) => a + b, 0) / scores.length).toFixed(1) : '—';

  return (
    <>
      <p><Link to="/">← Dashboard</Link></p>
      <h1>Session report</h1>
      <p className="muted">{new Date(r.createdAt).toLocaleString()} · {r.resumeName} · average content score <b>{avg}/10</b></p>
      <p className="note">Scores are a practice aid. They don’t predict hiring outcomes or measure confidence or personality.</p>
      {r.items.map(({ question, answer }) => (
        <details key={question.id} className="card" open={r.items.length <= 2}>
          <summary><b>{question.order}. {question.text}</b></summary>
          <Feedback answer={answer} />
        </details>
      ))}
    </>
  );
}
