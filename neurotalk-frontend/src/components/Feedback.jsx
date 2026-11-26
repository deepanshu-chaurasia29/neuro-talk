/** Shows answer-content feedback and speech measurements as two separate blocks. */
export default function Feedback({ answer }) {
  if (!answer) return <p className="muted">No answer was submitted for this question.</p>;
  const { evaluation: ev, speech, transcript, stages } = answer;
  return (
    <div className="feedback">
      <section>
        <h4>Transcript</h4>
        <p className="transcript">{transcript || 'Transcript unavailable.'}</p>
      </section>

      <section className="panel">
        <h4>Answer content {ev && <span className="score">{ev.score}/10</span>}</h4>
        {stages.evaluation === 'FAILED' || !ev ? <p className="error">Evaluation failed. Retry from the session page.</p> : (<>
          <div className="criteria">
            {Object.entries(ev.criteria).map(([k, v]) => (
              <div key={k}><span className="cap">{k}</span>
                <div className="bar"><i style={{ width: `${v * 20}%` }} /></div><b>{v}/5</b></div>
            ))}
          </div>
          <div className="cols">
            <div><h5>What worked</h5><ul>{ev.strengths.map((s) => <li key={s}>{s}</li>)}</ul></div>
            <div><h5>To improve</h5><ul>{ev.improvements.map((s) => <li key={s}>{s}</li>)}</ul></div>
          </div>
          {ev.suggestions?.length > 0 && <p className="muted">Try: {ev.suggestions.join(' ')}</p>}
        </>)}
      </section>

      <section className="panel">
        <h4>Speech delivery</h4>
        {!speech ? <p className="muted">Speech measurements need a recorded answer. This answer was typed.</p> : (<>
          <div className="metrics">
            {speech.metrics.map((m) => (
              <div key={m.key} className={`metric ${m.quality}`}>
                <span className="cap">{m.label}</span>
                <b>{m.value ?? '—'}</b><small>{m.unit}</small>
                {m.quality !== 'ok' && <em>{m.note || 'Not reliable for this recording.'}</em>}
              </div>
            ))}
          </div>
          <p className="muted small">These are measurements of this recording, not a judgement of your confidence or personality. Noise and microphone distance affect them.</p>
        </>)}
      </section>
    </div>
  );
}
