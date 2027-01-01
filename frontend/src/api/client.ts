import type { TokenResponse } from './types';

const BASE =
  (import.meta.env.VITE_API_URL as string | undefined) ?? 'http://localhost:8081/api/v1';
const REFRESH_KEY = 'kharcha.refreshToken';

// The access token lives only in memory (gone on reload; short-lived anyway).
// The refresh token is kept in localStorage so a reload can restore the session.
// Trade-off: any XSS bug could read localStorage. Production setups often move the
// refresh token to an HttpOnly cookie instead.
let accessToken: string | null = null;
let refreshInFlight: Promise<boolean> | null = null;
let onSessionLost: () => void = () => {};

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export function setSessionLostHandler(fn: () => void) {
  onSessionLost = fn;
}

function readStored(): string | null {
  try {
    return localStorage.getItem(REFRESH_KEY);
  } catch {
    return null;
  }
}

export function getRefreshToken(): string | null {
  return readStored();
}

export function hasStoredSession(): boolean {
  return readStored() !== null;
}

export function storeTokens(t: TokenResponse) {
  accessToken = t.accessToken;
  try {
    localStorage.setItem(REFRESH_KEY, t.refreshToken);
  } catch {
    /* storage unavailable: session lasts until reload */
  }
}

export function clearTokens() {
  accessToken = null;
  try {
    localStorage.removeItem(REFRESH_KEY);
  } catch {
    /* ignore */
  }
}

/**
 * Exchanges the stored refresh token for a new pair. Single-flight: concurrent callers share one
 * request. This matters because the server ROTATES refresh tokens, so sending the same token twice
 * would look like token theft and revoke the whole session.
 */
export function refreshSession(): Promise<boolean> {
  if (refreshInFlight) return refreshInFlight;
  const stored = readStored();
  if (!stored) return Promise.resolve(false);

  refreshInFlight = (async () => {
    try {
      const res = await fetch(`${BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: stored }),
      });
      if (!res.ok) {
        if (res.status < 500) clearTokens();
        return false;
      }
      storeTokens((await res.json()) as TokenResponse);
      return true;
    } finally {
      refreshInFlight = null;
    }
  })();
  return refreshInFlight;
}

interface Options {
  method?: string;
  body?: unknown;
  /** false for public endpoints (login, register, logout) */
  auth?: boolean;
}

export async function request<T>(path: string, opts: Options = {}, retried = false): Promise<T> {
  const useAuth = opts.auth !== false;
  const headers: Record<string, string> = {};
  if (opts.body !== undefined) headers['Content-Type'] = 'application/json';
  if (useAuth && accessToken) headers.Authorization = `Bearer ${accessToken}`;

  const res = await fetch(BASE + path, {
    method: opts.method ?? 'GET',
    headers,
    body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined,
  });

  if (res.status === 401 && useAuth) {
    if (!retried && (await refreshSession())) {
      return request<T>(path, opts, true);
    }
    onSessionLost();
    throw new ApiError(401, 'Your session has expired. Sign in again.');
  }

  if (!res.ok) {
    let message = res.statusText || 'Request failed';
    try {
      const data = (await res.json()) as { message?: string };
      if (data.message) message = data.message;
    } catch {
      /* body was not JSON */
    }
    throw new ApiError(res.status, message);
  }

  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}
