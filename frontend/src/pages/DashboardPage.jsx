import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';

const MODULES = [
  { name: 'Learning Paths (LMS)', detail: 'Structured tracks for DSA, System Design, and Core CS.' },
  { name: 'AI Question Generator', detail: 'Powered by OpenAI via Spring AI on the backend.' },
  { name: 'AI Mock Interviewer', detail: 'Simulated technical interviews with rubric-based evaluation.' },
  { name: 'Coding Practice', detail: 'Curated interview problems and timed assessments.' },
  { name: 'AI Resume Analyzer', detail: 'Role-fit checks and targeted improvement tips.' },
  { name: 'Progress Analytics', detail: 'Weekly streaks, strengths, and skill-gap tracking.' },
];

export default function DashboardPage() {
  const { user, isAdmin } = useAuth();
  const [apiStatus, setApiStatus] = useState('checking');

  useEffect(() => {
    let active = true;
    api
      .health()
      .then(() => {
        if (active) setApiStatus('connected');
      })
      .catch(() => {
        if (active) setApiStatus('offline');
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="container">
      <section className="page-header">
        <div>
          <p className="eyebrow">Dashboard</p>
          <h1>Welcome, {user.fullName}</h1>
          <p className="muted">Your authenticated session is active and verified with Spring Security JWT.</p>
        </div>
        {isAdmin && (
          <Link to="/admin" className="btn btn-secondary">
            Open Admin Overview
          </Link>
        )}
      </section>

      <section className="stats-grid">
        <article className="card stat-card">
          <span className="muted">Account email</span>
          <strong>{user.email}</strong>
        </article>
        <article className="card stat-card">
          <span className="muted">Assigned role</span>
          <strong>{user.role}</strong>
        </article>
        <article className="card stat-card">
          <span className="muted">Backend API</span>
          <strong className={apiStatus === 'connected' ? 'text-success' : ''}>
            {apiStatus === 'connected' ? 'Connected' : apiStatus === 'offline' ? 'Offline' : 'Checking…'}
          </strong>
        </article>
        <article className="card stat-card">
          <span className="muted">AI provider</span>
          <strong>OpenAI (ready to wire)</strong>
        </article>
      </section>

      <section className="section">
        <div className="section-header">
          <h2>Upcoming workspace modules</h2>
          <p className="muted">Next milestones plug directly into your authenticated API client and MongoDB layer.</p>
        </div>
        <div className="grid">
          {MODULES.map((mod) => (
            <article key={mod.name} className="card">
              <div className="card-top">
                <h3>{mod.name}</h3>
                <span className="badge">Coming soon</span>
              </div>
              <p className="muted">{mod.detail}</p>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}
