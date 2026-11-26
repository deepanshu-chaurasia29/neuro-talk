/** In-browser mock backend (localStorage) so the UI works before the Java API exists. */
const KEY = 'nt_mock_db';
const load = () => JSON.parse(localStorage.getItem(KEY) || '{"resumes":[],"sessions":[],"answers":{}}');
const save = (d) => localStorage.setItem(KEY, JSON.stringify(d));
const wait = (ms = 400) => new Promise((r) => setTimeout(r, ms));
const uid = () => Math.random().toString(36).slice(2, 10);

const QUESTIONS = [
  'Walk me through the main project on your resume and your specific role in it.',
  'Which technical decision in that project would you change today, and why?',
  'Describe a bug or challenge you faced and how you worked through it.',
  'How did you use your listed skills in a real situation?',
  'What did you learn from your most recent experience that you would apply in this role?',
];

function buildAnswer(id, questionId, text, hasAudio) {
  const words = (text || '').split(/\s+/).filter(Boolean).length || 60;
  const n = (a, b) => Math.round(a + Math.random() * (b - a));
  const speech = hasAudio ? {
    durationSec: n(35, 90),
    metrics: [
      { key: 'pace', label: 'Speaking pace', value: n(110, 170), unit: 'words/min', quality: 'ok' },
      { key: 'fillers', label: 'Filler words', value: n(1, 9), unit: 'count', quality: 'ok' },
      { key: 'pauses', label: 'Pauses', value: n(2, 8), unit: 'pauses > 0.7 s', quality: 'ok' },
      { key: 'pitch', label: 'Pitch variation', value: n(15, 45), unit: 'Hz (std. dev.)', quality: 'ok' },
      { key: 'energy', label: 'Voice energy', value: null, unit: 'dB', quality: 'unavailable', note: 'Recording too noisy for a reliable reading.' },
    ],
    fillers: [{ t: 6.2, word: 'um' }, { t: 14.8, word: 'like' }, { t: 27.1, word: 'uh' }],
    pauses: [{ start: 10.1, end: 11.4 }, { start: 22.0, end: 23.2 }],
  } : null;
  return {
    id, questionId, inputType: hasAudio ? 'AUDIO' : 'TEXT', status: 'DONE',
    stages: { transcription: hasAudio ? 'DONE' : 'SKIPPED', evaluation: 'DONE', speech: hasAudio ? 'DONE' : 'SKIPPED' },
    transcript: text || 'Sample transcript from the mock service: I led the backend of the project and handled authentication and data modelling.',
    evaluation: {
      score: Math.min(10, Math.max(3, Math.round(words / 12))),
      criteria: { relevance: n(3, 5), clarity: n(3, 5), completeness: n(2, 5), evidence: n(2, 5) },
      strengths: ['Answer stays on the question asked.', 'Your role in the project is clear.'],
      improvements: ['Add a measurable result (numbers, users, time saved).', 'Explain why you chose that approach over alternatives.'],
      suggestions: ['Structure the answer as situation, action, result.'],
    },
    speech,
  };
}

export const mockApi = {
  async register({ name, email }) { await wait(); return { token: 'mock', user: { id: 'u1', name, email } }; },
  async login({ email }) { await wait(); return { token: 'mock', user: { id: 'u1', name: email.split('@')[0], email } }; },
  async me() { return { id: 'u1', name: 'Demo User', email: 'demo@neurotalk.dev' }; },

  async listResumes() { await wait(150); return load().resumes; },
  async uploadResume(file) {
    await wait(700);
    const d = load();
    const r = { id: uid(), fileName: file.name, sizeBytes: file.size, uploadedAt: new Date().toISOString(), extractionStatus: 'DONE',
      extractedText: 'Mock extracted text from ' + file.name + '.\nProjects, skills and experience would appear here.' };
    d.resumes.unshift(r); save(d); return r;
  },
  async getResume(id) { return load().resumes.find((r) => r.id === id); },
  async deleteResume(id) { const d = load(); d.resumes = d.resumes.filter((r) => r.id !== id); save(d); return null; },

  async createSession({ resumeId, questionCount = 5 }) {
    await wait(900);
    const d = load();
    const s = { id: uid(), resumeId, status: 'IN_PROGRESS', createdAt: new Date().toISOString(),
      resumeName: d.resumes.find((r) => r.id === resumeId)?.fileName,
      questions: QUESTIONS.slice(0, questionCount).map((text, i) => ({ id: uid(), order: i + 1, text, answerId: null })) };
    d.sessions.unshift(s); save(d); return s;
  },
  async listSessions() { return load().sessions.map(({ questions, ...s }) => ({ ...s, questionCount: questions.length, answeredCount: questions.filter((q) => q.answerId).length })); },
  async getSession(id) { return load().sessions.find((s) => s.id === id); },
  async completeSession(id) { const d = load(); const s = d.sessions.find((x) => x.id === id); s.status = 'COMPLETED'; save(d); return s; },
  async deleteSession(id) { const d = load(); d.sessions = d.sessions.filter((s) => s.id !== id); save(d); return null; },
  async getReport(id) {
    const d = load(); const s = d.sessions.find((x) => x.id === id);
    return { ...s, items: s.questions.map((q) => ({ question: q, answer: q.answerId ? d.answers[q.answerId] : null })) };
  },

  async submitAnswer(sessionId, { questionId, audioBlob, text }) {
    await wait(1500);
    const d = load(); const id = uid();
    d.answers[id] = buildAnswer(id, questionId, text, !!audioBlob);
    d.sessions.find((s) => s.id === sessionId).questions.find((q) => q.id === questionId).answerId = id;
    save(d); return d.answers[id];
  },
  async getAnswer(id) { return load().answers[id]; },
  audioUrl: () => null,

  async getSummary() {
    const d = load();
    const done = d.sessions.filter((s) => s.status === 'COMPLETED').reverse();
    const answers = (s) => s.questions.map((q) => d.answers[q.answerId]).filter(Boolean);
    const avg = (a) => (a.length ? a.reduce((x, y) => x + y, 0) / a.length : null);
    return {
      totalSessions: d.sessions.length, completedSessions: done.length,
      trend: done.map((s) => {
        const a = answers(s);
        const pace = a.map((x) => x.speech?.metrics.find((m) => m.key === 'pace')?.value).filter((v) => v != null);
        return { sessionId: s.id, date: s.createdAt, contentScore: avg(a.map((x) => x.evaluation.score)), pace: avg(pace) };
      }),
    };
  },
};
