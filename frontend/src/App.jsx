import { useEffect, useState } from 'react';

const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:4000').replace(/\/$/, '');

export default function App() {
  const [leaderboard, setLeaderboard] = useState([]);
  const [apiStatus, setApiStatus] = useState('checking');

  useEffect(() => {
    let active = true;

    async function load() {
      try {
        const healthRes = await fetch(`${API_URL}/api/health`);
        if (!healthRes.ok) throw new Error('API offline');
        if (active) setApiStatus('online');

        const lbRes = await fetch(`${API_URL}/api/leaderboard`);
        if (lbRes.ok) {
          const data = await lbRes.json();
          if (active && Array.isArray(data)) setLeaderboard(data);
        }
      } catch {
        if (active) setApiStatus('offline');
      }
    }

    load();
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="page">
      <nav className="nav">
        <div className="logo">LEETLINGO</div>
        <div className="nav-links">
          <span>ANDROID</span>
          <span>EXTENSION</span>
          <span>API: {apiStatus.toUpperCase()}</span>
        </div>
      </nav>

      <section className="hero">
        <h1>MASTER ALGORITHMS LIKE A LANGUAGE.</h1>
        <p>
          Bite-sized pattern drills on Android, instant problem syncing from LeetCode via our
          Chrome Extension, and unified XP tracking backed by MongoDB Atlas.
        </p>
        <div className="hero-actions">
          <a className="btn btn-primary" href="#ecosystem">
            EXPLORE ECOSYSTEM
          </a>
          <a className="btn btn-secondary" href="#leaderboard">
            VIEW LEADERBOARD
          </a>
        </div>
      </section>

      <section id="ecosystem" className="grid">
        <div className="card">
          <h2>ANDROID APP</h2>
          <p className="muted">
            Interactive Reels, Pseudocode Reflect &amp; Ascend challenges, Streak tracking, and
            Pattern mastery.
          </p>
        </div>
        <div className="card">
          <h2>CHROME EXTENSION</h2>
          <p className="muted">
            Detects active LeetCode problems and syncs solved submissions (+25 XP) straight to your
            LeetLingo account.
          </p>
        </div>
        <div className="card">
          <h2>BACKEND &amp; ATLAS</h2>
          <p className="muted">
            Express + Mongoose REST API storing user progress, submissions, and global
            leaderboards in MongoDB Atlas.
          </p>
        </div>
      </section>

      <section id="leaderboard" className="grid">
        <div className="card">
          <h2>GLOBAL LEADERBOARD</h2>
          {leaderboard.length === 0 ? (
            <p className="muted">
              {apiStatus === 'online'
                ? 'No synced users yet. Sync a problem from the Chrome Extension to appear here.'
                : `Backend offline (${API_URL}). Start the backend server to load live rankings.`}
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
