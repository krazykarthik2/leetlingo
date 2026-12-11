import { useEffect, useState, useCallback } from 'react';
import { initializeApp } from 'firebase/app';
import { getAuth, GoogleAuthProvider, signInWithPopup, signOut, onAuthStateChanged } from 'firebase/auth';

const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:4000').replace(/\/$/, '');

const firebaseApp = initializeApp({
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || 'AIzaSyBqFUOgE-kn3lDAGUCd68G_I7vcMbCOzSE',
  authDomain: 'leetlingo-5d54e.firebaseapp.com',
  projectId: 'leetlingo-5d54e',
});

const auth = getAuth(firebaseApp);
const googleProvider = new GoogleAuthProvider();

export default function App() {
  const [user, setUser] = useState(null);
  const [authError, setAuthError] = useState('');
  const [apiStatus, setApiStatus] = useState('checking');
  const [progress, setProgress] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, (fbUser) => {
      if (fbUser) {
        setUser({
          userId: fbUser.email || fbUser.uid,
          name: fbUser.displayName || fbUser.email || 'User',
          picture: fbUser.photoURL || '',
        });
        window.postMessage(
          {
            type: 'LEETLINGO_EXT_AUTH',
            userId: fbUser.uid,
            userEmail: fbUser.email || fbUser.uid,
          },
          '*'
        );
      } else {
        setUser(null);
      }
    });
    return () => unsub();
  }, []);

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
    if (!user?.userId) return;
    const interval = setInterval(async () => {
      try {
        const res = await fetch(`${API_URL}/api/open-on-laptop/${encodeURIComponent(user.userId)}`);
        if (!res.ok) return;
        const item = await res.json();
        if (item?.leetCodeSlug) {
          window.open(`https://leetcode.com/problems/${item.leetCodeSlug}/`, '_blank', 'noopener');
        }
      } catch {
        // ignore polling errors
      }
    }, 5000);
    return () => clearInterval(interval);
  }, [user]);

  async function handleGoogleLogin() {
    setAuthError('');
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err) {
      setAuthError(err.message);
    }
  }

  async function handleLogout() {
    await signOut(auth);
    setProgress(null);
    setSubmissions([]);
  }

  return (
    <div className="page">
      <nav className="nav">
        <div className="logo">LeetLingo</div>
        <div className="nav-links">
          {user ? (
            <button type="button" className="btn-link" onClick={handleLogout}>
              Log Out ({user.name})
            </button>
          ) : (
            <button type="button" className="btn-link" onClick={handleGoogleLogin}>
              Sign In
            </button>
          )}
        </div>
      </nav>

      <section className="hero">
        <h1>Master algorithms like a language.</h1>
        <p>
          Sync your LeetCode solves from the Chrome Extension or Android app and inspect your
          Vault, XP, Streak, and Global Leaderboard in real time.
        </p>

        {!user && (
          <div className="login-bar">
            <button type="button" className="btn btn-primary" onClick={handleGoogleLogin}>
              Continue with Google
            </button>
            {authError && <p className="muted" role="alert">{authError}</p>}
          </div>
        )}
      </section>

      {user && (
        <section className="stats-grid" aria-label="Account summary">
          <div className="stat-card">
            <span className="stat-label">Total XP</span>
            <span className="stat-value">{progress?.xp ?? 0}</span>
          </div>
          <div className="stat-card">
            <span className="stat-label">Streak</span>
            <span className="stat-value">{progress?.streak ?? 0} Days</span>
          </div>
          <div className="stat-card">
            <span className="stat-label">Vault Solves</span>
            <span className="stat-value">{submissions.length}</span>
          </div>
        </section>
      )}

      <section className="grid">
        <div className="card">
          <div className="card-header">
            <h2>Vault — Synced Problems</h2>
            {user && (
              <button type="button" className="btn-link" onClick={() => loadData(user)} disabled={loading}>
                {loading ? 'Syncing...' : 'Refresh'}
              </button>
            )}
          </div>
          {!user ? (
            <p className="muted">Sign in with Google above to load your Vault.</p>
          ) : submissions.length === 0 ? (
            <p className="muted">
              No problems in your Vault yet. Open any LeetCode problem and click Sync to LeetLingo
              in the Chrome Extension.
            </p>
          ) : (
            <div className="list">
              {submissions.map((item) => (
                <div className="row" key={item._id || `${item.problemSlug}-${item.createdAt}`}>
                  <div>
                    <div className="row-title">{item.problemTitle}</div>
                    <div className="muted">
                      {item.pattern || 'General'} · {item.source || 'Extension'}
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
                    {item.problemSlug && (
                      <a
                        className="btn-link"
                        href={`https://leetcode.com/problems/${item.problemSlug}/`}
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        Open
                      </a>
                    )}
                    <span className="meta-tag">{item.difficulty || 'Unknown'}</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card">
          <h2>Global Leaderboard</h2>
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
                  <span className="meta-tag">{entry.xp} XP</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
