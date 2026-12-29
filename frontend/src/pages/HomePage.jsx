import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';

const CAPABILITIES = [
  {
    title: 'JWT Authentication & RBAC',
    description: 'Stateless Spring Security authentication with BCrypt hashing and STUDENT / ADMIN roles.',
    status: 'Live',
  },
  {
    title: 'AI Question Generator',
    description: 'Role-specific technical interview questions powered by OpenAI via Spring AI.',
    status: 'Next up',
  },
  {
    title: 'Mock Interview Simulator',
    description: 'Interactive practice sessions with structured feedback and answer evaluation.',
    status: 'Planned',
  },
  {
    title: 'Coding Practice & Quizzes',
    description: 'Hands-on problem sets, assessments, and personalized skill-gap recommendations.',
    status: 'Planned',
  },
  {
    title: 'AI Resume Analyzer',
    description: 'Actionable feedback aligning your resume with target engineering roles.',
    status: 'Planned',
  },
  {
    title: 'Progress Analytics',
    description: 'Track topic mastery, assessment scores, and interview readiness over time.',
    status: 'Planned',
  },
];

export default function HomePage() {
  const { isAuthenticated } = useAuth();
  const [health, setHealth] = useState({ state: 'checking', label: 'Checking backend connection…' });

  useEffect(() => {
    let active = true;
    api
      .health()
      .then((data) => {
        if (active) {
          setHealth({ state: 'up', label: `Backend API ${data.status}` });
        }
      })
      .catch(() => {
        if (active) {
          setHealth({ state: 'down', label: 'Backend API offline (start Spring Boot on :8080)' });
        }
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="container">
      <section className="hero">
        <div className={`status-pill status-${health.state}`}>
          <span className="status-dot" aria-hidden="true" />
          <span>{health.label}</span>
        </div>

        <h1>Prepare smarter for technical interviews with PrepPilot AI</h1>
        <p className="hero-subtitle">
          A modular learning and interview preparation platform combining Spring Boot, MongoDB, React, and Spring AI.
        </p>

        <div className="hero-actions">
          {isAuthenticated ? (
            <Link to="/dashboard" className="btn btn-primary btn-lg">
              Open dashboard
            </Link>
          ) : (
            <>
              <Link to="/register" className="btn btn-primary btn-lg">
                Create student account
              </Link>
              <Link to="/login" className="btn btn-secondary btn-lg">
                Sign in
              </Link>
            </>
          )}
        </div>
      </section>

      <section className="section">
        <div className="section-header">
          <h2>Platform roadmap</h2>
          <p className="muted">Core foundation and authentication are ready; AI modules plug in cleanly next.</p>
        </div>

        <div className="grid">
          {CAPABILITIES.map((item) => (
            <article key={item.title} className="card">
              <div className="card-top">
                <h3>{item.title}</h3>
                <span className={item.status === 'Live' ? 'badge badge-live' : 'badge'}>{item.status}</span>
              </div>
              <p className="muted">{item.description}</p>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}
