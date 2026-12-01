import { useEffect, useState, useCallback, useRef } from 'react';

const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:4000').replace(/\/$/, '');
const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

function decodeJwtPayload(token) {
  const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(atob(base64));
}

export default function App() {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('leetlingo_google_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [apiStatus, setApiStatus] = useState('checking');
  const [progress, setProgress] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [loading, setLoading] = useState(false);
  const googleBtnRef = useRef(null);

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

      if (activeUser?.userId) {
        const [progRes, subRes] = await Promise.all([
          fetch(`${API_URL}/api/progress/${encodeURIComponent(activeUser.userId)}`),
          fetch(`${API_URL}/api/submissions/${encodeURIComponent(activeUser.userId)}`),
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
    loadData(user);
  }, [user, loadData]);

  useEffect(() => {
    if (user || !GOOGLE_CLIENT_ID) return;

    const initGoogle = () => {
      if (!window.google?.accounts?.id || !googleBtnRef.current) return;
      window.google.accounts.id.initialize({
        client_id: GOOGLE_CLIENT_ID,
        callback: (response) => {
          const payload = decodeJwtPayload(response.credential);
          const nextUser = {
            userId: payload.email,
            name: payload.name || payload.email,
            picture: payload.picture || '',
          };
          localStorage.setItem('leetlingo_google_user', JSON.stringify(nextUser));
          setUser(nextUser);
        },
      });
      window.google.accounts.id.renderButton(googleBtnRef.current, {
        theme: 'filled_black',
        size: 'large',
        shape: 'pill',
        text: 'signin_with',
      });
    };

    if (window.google?.accounts?.id) {
      initGoogle();
    } else {
      const timer = setInterval(() => {
        if (window.google?.accounts?.id) {
          clearInterval(timer);
          initGoogle();
        }
      }, 200);
      return () => clearInterval(timer);
    }
  }, [user]);

  function handleLogout() {
    localStorage.removeItem('leetlingo_google_user');
    setUser(null);
    setProgress(null);
    setSubmissions([]);
  }

  return (
    <div className="page">
      <nav className="nav">
        <div className="logo">LEETLINGO</div>
        <div className="nav-links">
          <span>API: {apiStatus.toUpperCase()}</span>
          {user ? (
            <button className="btn-link" onClick={handleLogout}>
              LOGOUT ({user.name.toUpperCase()})
            </button>
          ) : (
            <span>SIGN IN WITH GOOGLE</span>
          )}
        </div>
      </nav>

      <section className="hero">
        <h1>MASTER ALGORITHMS LIKE A LANGUAGE.</h1>
        <p>
          Sync your LeetCode solves from the Chrome Extension or Android app and inspect your
          Vault, XP, Streak, and Global Leaderboard in real time.
        </p>

        {!user && (
          <div className="login-bar">
            {GOOGLE_CLIENT_ID ? (
              <div ref={googleBtnRef} />
            ) : (
              <p className="muted">
                Set <code>VITE_GOOGLE_CLIENT_ID</code> in GitHub Repository Variables to enable
                Google Sign-In.
              </p>
            )}
          </div>
        )}
      </section>

      {user && (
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
            <span className="stat-label">VAULT SOLVES</span>
            <span className="stat-value">{submissions.length}</span>
          </div>
        </section>
      )}

      <section className="grid">
        <div className="card">
          <div className="card-header">
            <h2>VAULT — SYNCED PROBLEMS</h2>
            {user && (
              <button className="btn-link" onClick={() => loadData(user)} disabled={loading}>
                {loading ? 'SYNCING...' : 'REFRESH'}
              </button>
            )}
          </div>
          {!user ? (
            <p className="muted">Sign in with Google above to load your Vault.</p>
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
