import { useEffect, useState, type ReactNode } from 'react';

const API = (import.meta.env.VITE_API_URL as string | undefined) ?? 'http://localhost:8081/api/v1';
const HEALTH = API.replace(/\/api\/v1\/?$/, '') + '/actuator/health';

/** Pings the API on page load and holds the app back until it answers. */
export default function ServerGate({ children }: { children: ReactNode }) {
  const [up, setUp] = useState(false);
  const [seconds, setSeconds] = useState(0);

  useEffect(() => {
    let stopped = false;
    let retry: number | undefined;
    const clock = window.setInterval(() => setSeconds((s) => s + 1), 1000);

    async function ping() {
      const abort = new AbortController();
      const limit = window.setTimeout(() => abort.abort(), 30000);
      try {
        const res = await fetch(HEALTH, { cache: 'no-store', signal: abort.signal });
        if (res.ok && !stopped) {
          setUp(true);
          window.clearInterval(clock);
          return;
        }
      } catch {
        /* still waking up */
      } finally {
        window.clearTimeout(limit);
      }
      if (!stopped) retry = window.setTimeout(ping, 3000);
    }
    void ping();

    return () => {
      stopped = true;
      window.clearTimeout(retry);
      window.clearInterval(clock);
    };
  }, []);

  if (up) return <>{children}</>;
  if (seconds < 1) return null; // no flash when the API is already awake

  return (
    <div className="waking">
      <h1 className="auth-brand">Kharcha</h1>
      <div className="coins" aria-hidden="true">
        <span>₹</span>
        <span>₹</span>
        <span>₹</span>
      </div>
      <p role="status">{seconds < 180 ? 'Waking up the server…' : 'The server is taking longer than usual.'}</p>
      <p className="muted">
        {seconds < 180 ? `This can take a few minutes after a quiet spell. ${seconds}s so far.` : 'Try again in a little while.'}
      </p>
      {seconds >= 180 && (
        <button type="button" className="btn" onClick={() => window.location.reload()}>
          Try again
        </button>
      )}
    </div>
  );
}
