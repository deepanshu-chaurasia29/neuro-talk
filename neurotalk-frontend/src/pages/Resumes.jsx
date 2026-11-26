import { useEffect, useRef, useState } from 'react';
import { api } from '../api/client.js';

const MAX_MB = 5, OK = ['.pdf', '.docx'];

export default function Resumes() {
  const [list, setList] = useState(null); const [err, setErr] = useState(''); const [busy, setBusy] = useState(false);
  const [open, setOpen] = useState(null); const input = useRef();
  const load = () => api.listResumes().then(setList).catch((e) => setErr(e.message));
  useEffect(() => { load(); }, []);

  const upload = async (file) => {
    setErr('');
    if (!file) return;
    if (!OK.some((x) => file.name.toLowerCase().endsWith(x))) return setErr('Unsupported file. Upload a PDF or DOCX resume.');
    if (file.size > MAX_MB * 1024 * 1024) return setErr(`File is larger than ${MAX_MB} MB. Upload a smaller file.`);
    setBusy(true);
    try { await api.uploadResume(file); await load(); } catch (e) { setErr(e.message); } finally { setBusy(false); input.current.value = ''; }
  };
  const toggle = async (r) => setOpen(open?.id === r.id ? null : await api.getResume(r.id));
  const del = async (id) => { if (confirm('Delete this resume and its sessions’ resume link?')) { await api.deleteResume(id); load(); } };

  return (
    <>
      <h1>Your resumes</h1>
      <div className="drop" onDragOver={(e) => e.preventDefault()} onDrop={(e) => { e.preventDefault(); upload(e.dataTransfer.files[0]); }}>
        <p><b>Drop a resume here</b> or</p>
        <button className="btn primary" disabled={busy} onClick={() => input.current.click()}>{busy ? 'Reading your resume…' : 'Choose a file'}</button>
        <input ref={input} type="file" accept=".pdf,.docx" hidden onChange={(e) => upload(e.target.files[0])} />
        <p className="muted small">PDF or DOCX, up to {MAX_MB} MB. Check the extracted text before you start a session.</p>
      </div>
      {err && <p className="error">{err}</p>}
      {list?.length === 0 && <p className="muted">No resumes yet. Upload one to start practising.</p>}
      <ul className="list">
        {list?.map((r) => (
          <li key={r.id}>
            <div className="row between">
              <div><b>{r.fileName}</b><div className="muted small">{new Date(r.uploadedAt).toLocaleDateString()} · text {r.extractionStatus === 'DONE' ? 'extracted' : r.extractionStatus.toLowerCase()}</div></div>
              <div className="row"><button className="btn ghost" onClick={() => toggle(r)}>{open?.id === r.id ? 'Hide text' : 'Review text'}</button><button className="btn ghost danger" onClick={() => del(r.id)}>Delete</button></div>
            </div>
            {open?.id === r.id && <pre className="extract">{open.extractedText}</pre>}
          </li>
        ))}
      </ul>
    </>
  );
}
