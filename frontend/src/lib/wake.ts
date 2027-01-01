const API = (import.meta.env.VITE_API_URL as string | undefined) ?? 'http://localhost:8081/api/v1';
const HEALTH = API.replace(/\/api\/v1\/?$/, '') + '/actuator/health';

async function ping(): Promise<void> {
  const deadline = Date.now() + 180_000;
  while (Date.now() < deadline) {
    try {
      const res = await fetch(HEALTH, { cache: 'no-store', signal: AbortSignal.timeout(30_000) });
      if (res.ok) return;
    } catch {
      /* not reachable yet */
    }
    await new Promise((done) => setTimeout(done, 3000));
  }
}

/** Starts as soon as the site opens. Resolves when the API answers, or after about three minutes. */
export const serverReady = ping();
