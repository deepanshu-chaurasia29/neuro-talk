/**
 * NeuroTalk API client – the single place that defines the backend contract.
 * Full endpoint list with request/response shapes: see API.md.
 * Set VITE_USE_MOCK=false in .env to call the real Spring Boot backend.
 */
import { mockApi } from './mock.js';

const BASE = import.meta.env.VITE_API_BASE || '/api';
const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false';

export const tokenStore = {
  get: () => localStorage.getItem('nt_token'),
  set: (t) => localStorage.setItem('nt_token', t),
  clear: () => localStorage.removeItem('nt_token'),
};

async function request(path, { method = 'GET', body, form } = {}) {
  const headers = {};
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${BASE}${path}`, { method, headers, body: form || (body && JSON.stringify(body)) });
  if (res.status === 204) return null;
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    if (res.status === 401) tokenStore.clear();
    // Backend error shape: { code, message }
    throw Object.assign(new Error(data.message || `Request failed (${res.status})`), { code: data.code, status: res.status });
  }
  return data;
}

const real = {
  // Auth
  register: (p) => request('/auth/register', { method: 'POST', body: p }),   // {name,email,password} -> {token,user}
  login: (p) => request('/auth/login', { method: 'POST', body: p }),         // {email,password} -> {token,user}
  me: () => request('/auth/me'),                                             // -> user
  // Resumes
  listResumes: () => request('/resumes'),
  uploadResume: (file) => { const f = new FormData(); f.append('file', file); return request('/resumes', { method: 'POST', form: f }); },
  getResume: (id) => request(`/resumes/${id}`),                              // includes extractedText
  deleteResume: (id) => request(`/resumes/${id}`, { method: 'DELETE' }),
  // Sessions
  createSession: (p) => request('/sessions', { method: 'POST', body: p }),   // {resumeId,questionCount} -> session with questions
  listSessions: () => request('/sessions'),
  getSession: (id) => request(`/sessions/${id}`),
  completeSession: (id) => request(`/sessions/${id}/complete`, { method: 'POST' }),
  deleteSession: (id) => request(`/sessions/${id}`, { method: 'DELETE' }),
  getReport: (id) => request(`/sessions/${id}/report`),
  // Answers (audio OR text)
  submitAnswer: (sessionId, { questionId, audioBlob, text }) => {
    const f = new FormData();
    f.append('questionId', questionId);
    if (audioBlob) f.append('audio', audioBlob, 'answer.webm');
    if (text) f.append('text', text);
    return request(`/sessions/${sessionId}/answers`, { method: 'POST', form: f }); // -> answer (status PROCESSING)
  },
  getAnswer: (id) => request(`/answers/${id}`),                              // poll until statuses are final
  audioUrl: (id) => `${BASE}/answers/${id}/audio?access_token=${tokenStore.get()}`,
  // Dashboard
  getSummary: () => request('/dashboard/summary'),
};

export const api = USE_MOCK ? mockApi : real;
export const isMock = USE_MOCK;
