import { useEffect, useState, useCallback } from 'react';

const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:4000').replace(/\/$/, '');

export default function App() {
  const [userId, setUserId] = useState(() => localStorage.getItem('leetlingo_user') || '');
  const [handleInput, setHandleInput] = useState(
    () => localStorage.getItem('leetlingo_user') || ''
  );
  const [apiStatus, setApiStatus] = useState('checking');
  const [progress, setProgress] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [loading, setLoading] = useState(false);

  const loadData = useCallback(async (activeUser) => {
    setLoading(true);
    try {
      const healthRes = await fetch(`${API_URL}/api/health`);
      if (!healthRes.ok) throw new Error('API offline');
      setApiStatus('online');

      const lbRes = await fetch(`${API_URL}/api/leaderboard`);
      if (lbRes.ok) {
        const lbData = await lbRes.json();
        if (Array.isArray(lbData)) setLeaderboard(lbData);
      }

      if (activeUser) {
        const [progRes, subRes] = await Promise.all([
          fetch(`${API_URL}/api/progress/${encodeURIComponent(activeUser)}`),
          fetch(`${API_URL}/api/submissions/${encodeURIComponent(activeUser)}`),
        ]);
        if (progRes.ok) setProgress(await progRes.json());
        if (subRes.ok) {
          const subData = await subRes.json();
          if (Array.isArray(subData)) setSubmissions(subData);
        }
      } else {
        setProgress(null);
        setSubmissions([]);
      }
    } catch {
      setApiStatus('offline');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData(userId);
  }, [userId, loadData]);

  function handleLogin(e) {
    e.preventDefault();
    const cleaned = handleInput.trim();
    if (!cleaned) return;
    localStorage.setItem('leetlingo_user', cleaned);
    setUserId(cleaned);
  }

  function handleLogout() {
    localStorage.removeItem('leetlingo_user');
    setUserId('');
    setHandleInput('');
    setProgress(null);
    setSubmissions([]);
  }

  return (
    <div className="page">
      <nav className="nav">
        <div className="logo">LEETLINGO</div>
        <div className="nav-links">
          <span>API: {apiStatus.toUpperCase()}</span>
          {userId ? (
            <button className="btn-link" onClick={handleLogout}>
              LOGOUT ({userId.toUpperCase()})
            </button>
          ) : (
            <span>NOT SIGNED IN</span>
          )}
        </div>
      </nav>

      <section className="hero">
        <h1>MASTER ALGORITHMS LIKE A LANGUAGE.</h1>
        <p>
          Sync your LeetCode solves from the Chrome Extension or Android app and inspect your
          Vault, XP, Streak, and Global Leaderboard in real time.
        </p>

        <form className="login-bar" onSubmit={handleLogin}>
          <input
            type="text"
            placeholder="Enter your LeetLingo handle (e.g. karthik)"
            value={handleInput}
            onChange={(e) => setHandleInput(e.target.value)}
          />
          <button type="submit" className="btn btn-primary">
            {userId ? 'SWITCH / SYNC' : 'LOGIN & SYNC'}
          </button>
        </form>
      </section>

      {userId && (
        <section className="stats-grid">
          <div className="stat-card">
            <span className="stat-label">TOTAL XP</span>
            <span className="stat-value">{progress?.xp ?? 0}</span>
          </div>
          <div className="stat-card">
            <span className="stat-label">STREAK</span>
            <span className="stat-value">{progress?.streak ?? 0} DAYS</span>
          </div>
          <div className="stat-card">
            <span className="stat-label">HEARTS</span>
            <span className="stat-value">{progress?.hearts ?? 5}</span>
          </div>
          <div className="stat-card">
            <span className="stat-label">VAULT SOLVES</span>
            <span className="stat-value">{submissions.length}</span>
          </div>
        </section>
      )}

      <section className="grid">
        <div className="card">
          <div className="card-header">
            <h2>VAULT — SYNCED PROBLEMS</h2>
            {userId && (
              <button className="btn-link" onClick={() => loadData(userId)} disabled={loading}>
                {loading ? 'SYNCING...' : 'REFRESH'}
              </button>
            )}
          </div>
          {!userId ? (
            <p className="muted">Sign in with your handle above to load your Vault.</p>
          ) : submissions.length === 0 ? (
            <p className="muted">
              No problems in your Vault yet. Open any LeetCode problem and click SYNC TO LEETLINGO
              in the Chrome Extension.
            </p>
          ) : (
            <div className="list">
              {submissions.map((item) => (
                <div className="row" key={item._id || `${item.problemSlug}-${item.createdAt}`}>
                  <div>
                    <div className="row-title">{item.problemTitle}</div>
                    <div className="muted">
                      {item.pattern || 'General'} · {item.source?.toUpperCase() || 'EXTENSION'}
                    </div>
                  </div>
                  <span className="pill">{(item.difficulty || 'Unknown').toUpperCase()}</span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card">
          <h2>GLOBAL LEADERBOARD</h2>
          {leaderboard.length === 0 ? (
            <p className="muted">
              {apiStatus === 'online'
                ? 'No synced users yet. Sync a problem from the Chrome Extension to appear here.'
                : `Backend offline (${API_URL}).`}
            </p>
          ) : (
            <div className="list">
              {leaderboard.map((entry, idx) => (
                <div className="row" key={entry.userId}>
                  <span>
                    #{idx + 1} {entry.displayName || entry.userId}
                  </span>
                  <span className="pill">{entry.xp} XP</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
