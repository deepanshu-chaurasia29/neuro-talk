import { useEffect, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/client.js';
import Recorder from '../components/Recorder.jsx';
import Feedback from '../components/Feedback.jsx';

export default function Interview() {
  const { id } = useParams(); const nav = useNavigate();
  const [session, setSession] = useState(null);
  const [idx, setIdx] = useState(0);
  const [mode, setMode] = useState('voice');
  const [blob, setBlob] = useState(null); const [text, setText] = useState('');
  const [answer, setAnswer] = useState(null); const [phase, setPhase] = useState('answering'); // answering | processing | reviewed
  const [err, setErr] = useState('');
  const alive = useRef(true);

  useEffect(() => { alive.current = true; return () => { alive.current = false; }; }, []);
  useEffect(() => {
    api.getSession(id).then((s) => { setSession(s); const first = s.questions.findIndex((q) => !q.answerId); setIdx(first === -1 ? 0 : first); }).catch((e) => setErr(e.message));
  }, [id]);

  if (err && !session) return <p className="error">{err}</p>;
  if (!session) return <p className="muted">Loading session…</p>;
  const q = session.questions[idx];
  const last = idx === session.questions.length - 1;
  const ready = mode === 'voice' ? !!blob : text.trim().length > 10;

  const submit = async () => {
    setErr(''); setPhase('processing');
    try {
      let a = await api.submitAnswer(id, { questionId: q.id, audioBlob: mode === 'voice' ? blob : null, text: mode === 'text' ? text : null });
      // Poll while the backend is still transcribing/evaluating.
      while (alive.current && a.status === 'PROCESSING') { await new Promise((r) => setTimeout(r, 1500)); a = await api.getAnswer(a.id); }
      setAnswer(a); setPhase('reviewed');
    } catch (e) { setErr(e.message + ' Your answer was not lost – try submitting again.'); setPhase('answering'); }
  };
  const next = async () => {
    if (last) { await api.completeSession(id); return nav(`/report/${id}`); }
    setIdx(idx + 1); setAnswer(null); setBlob(null); setText(''); setPhase('answering');
  };

  return (
    <div className="interview">
      <div className="progress" aria-label={`Question ${idx + 1} of ${session.questions.length}`}>
        {session.questions.map((x, i) => <i key={x.id} className={i < idx ? 'done' : i === idx ? 'now' : ''} />)}
      </div>
      <p className="muted small">Question {idx + 1} of {session.questions.length} · based on {session.resumeName}</p>
      <h1 className="question">{q.text}</h1>

      {phase === 'answering' && (<>
        <div className="tabs" role="tablist">
          <button role="tab" aria-selected={mode === 'voice'} className={mode === 'voice' ? 'on' : ''} onClick={() => setMode('voice')}>Speak your answer</button>
          <button role="tab" aria-selected={mode === 'text'} className={mode === 'text' ? 'on' : ''} onClick={() => setMode('text')}>Type instead</button>
        </div>
        {mode === 'voice' ? <Recorder onChange={setBlob} /> : <textarea rows={7} placeholder="Type your answer…" value={text} onChange={(e) => setText(e.target.value)} />}
        {mode === 'text' && <p className="muted small">Typed answers get content feedback only. Speech measurements need a recording.</p>}
        {err && <p className="error">{err}</p>}
        <button className="btn primary" disabled={!ready} onClick={submit}>Submit answer</button>
      </>)}

      {phase === 'processing' && (
        <div className="card"><p><b>Analysing your answer…</b></p>
          <p className="muted">Transcribing, evaluating content, and measuring speech. This can take up to a minute.</p></div>
      )}

      {phase === 'reviewed' && (<>
        <Feedback answer={answer} />
        <button className="btn primary" onClick={next}>{last ? 'Finish and see report' : 'Next question'}</button>
      </>)}
    </div>
  );
}
