import { useEffect, useRef, useState } from 'react';

/** Browser microphone recorder. States: idle → requesting → recording → recorded | denied */
export default function Recorder({ onChange, disabled }) {
  const [state, setState] = useState('idle');
  const [secs, setSecs] = useState(0);
  const [url, setUrl] = useState(null);
  const rec = useRef(null), chunks = useRef([]), timer = useRef(null);

  useEffect(() => () => { clearInterval(timer.current); rec.current?.stream?.getTracks().forEach((t) => t.stop()); }, []);

  const start = async () => {
    setState('requesting');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const r = new MediaRecorder(stream);
      chunks.current = [];
      r.ondataavailable = (e) => e.data.size && chunks.current.push(e.data);
      r.onstop = () => {
        const blob = new Blob(chunks.current, { type: r.mimeType || 'audio/webm' });
        stream.getTracks().forEach((t) => t.stop());
        setUrl(URL.createObjectURL(blob)); setState('recorded'); onChange(blob);
      };
      rec.current = r; r.start(); setSecs(0); setState('recording');
      timer.current = setInterval(() => setSecs((s) => s + 1), 1000);
    } catch { setState('denied'); }
  };
  const stop = () => { clearInterval(timer.current); rec.current?.stop(); };
  const reset = () => { setUrl(null); setState('idle'); onChange(null); };
  const fmt = `${String(Math.floor(secs / 60)).padStart(2, '0')}:${String(secs % 60).padStart(2, '0')}`;

  return (
    <div className="recorder" aria-live="polite">
      {state === 'denied' && <p className="error">Microphone access was blocked. Allow it in your browser settings, or switch to typing.</p>}
      {(state === 'idle' || state === 'denied') && <button className="btn rec" disabled={disabled} onClick={start}><span className="dot" />Start recording</button>}
      {state === 'requesting' && <p className="muted">Waiting for microphone permission…</p>}
      {state === 'recording' && (
        <div className="row">
          <span className="live"><span className="dot pulse" />Recording {fmt}</span>
          <button className="btn" onClick={stop}>Stop</button>
        </div>
      )}
      {state === 'recorded' && (
        <div className="row">
          <audio controls src={url} />
          <button className="btn ghost" disabled={disabled} onClick={reset}>Record again</button>
        </div>
      )}
    </div>
  );
}
