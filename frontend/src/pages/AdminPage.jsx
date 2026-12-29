import { useEffect, useState } from 'react';
import { api } from '../api/client';

export default function AdminPage() {
  const [overview, setOverview] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    api
      .adminOverview()
      .then((data) => {
        if (active) setOverview(data);
      })
      .catch((err) => {
        if (active) setError(err.message || 'Unable to load admin overview.');
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="container">
      <section className="page-header">
        <div>
          <p className="eyebrow">Administration</p>
          <h1>Admin overview</h1>
          <p className="muted">Protected endpoint accessible only to accounts with the ADMIN role.</p>
        </div>
      </section>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {!overview && !error && <p className="muted">Loading platform metrics…</p>}

      {overview && (
        <section className="stats-grid">
          <article className="card stat-card">
            <span className="muted">Total users</span>
            <strong className="stat-number">{overview.totalUsers}</strong>
          </article>
          <article className="card stat-card">
            <span className="muted">Students</span>
            <strong className="stat-number">{overview.studentCount}</strong>
          </article>
          <article className="card stat-card">
            <span className="muted">Admins</span>
            <strong className="stat-number">{overview.adminCount}</strong>
          </article>
        </section>
      )}
    </div>
  );
}
