const TOKEN_KEY = 'cms.accessToken';
// setTimeout cannot wait longer than this many milliseconds
const MAX_TIMER_MS = 2 ** 31 - 1;

/** Error thrown for every failed API call. fieldErrors comes from the backend's validation errors. */
export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

// ---------- Session ----------
// The token lives in memory. sessionStorage only persists it across page reloads, so a session
// keeps working (until reload) even when storage is unavailable.

function tokenExpiry(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    return typeof payload.exp === 'number' ? payload.exp * 1000 : null;
  } catch {
    return null;
  }
}

function isExpired(token) {
  const expiry = tokenExpiry(token);
  return expiry === null || expiry <= Date.now();
}

function readPersistedToken() {
  try {
    return sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

function writePersistedToken(token) {
  try {
    if (token) {
      sessionStorage.setItem(TOKEN_KEY, token);
    } else {
      sessionStorage.removeItem(TOKEN_KEY);
    }
  } catch {
    // Storage can be unavailable (for example in private mode). The session then lasts until reload.
  }
}

// Every session has an id, so work started in one session cannot end a newer one
let session = { id: 0, token: null };
let expiryTimer = null;
const listeners = new Set();

function notify() {
  listeners.forEach((listener) => listener());
}

function scheduleExpiry(sessionId, token) {
  clearTimeout(expiryTimer);
  const expiry = tokenExpiry(token);
  const delay = expiry === null ? 0 : Math.min(Math.max(expiry - Date.now(), 0), MAX_TIMER_MS);
  expiryTimer = setTimeout(() => {
    if (session.id !== sessionId) {
      return;
    }
    if (isExpired(token)) {
      endSession(sessionId);
    } else {
      scheduleExpiry(sessionId, token);
    }
  }, delay);
}

export function subscribe(listener) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export function getToken() {
  return session.token;
}

export function startSession(token) {
  session = { id: session.id + 1, token };
  writePersistedToken(token);
  scheduleExpiry(session.id, token);
  notify();
}

/** Ends the current session. When a session id is given, a different (newer) session is left alone. */
export function endSession(expectedSessionId) {
  if (!session.token) {
    return;
  }
  if (expectedSessionId !== undefined && expectedSessionId !== session.id) {
    return;
  }
  session = { id: session.id + 1, token: null };
  clearTimeout(expiryTimer);
  expiryTimer = null;
  writePersistedToken(null);
  notify();
}

function restoreSession() {
  const persisted = readPersistedToken();
  if (!persisted) {
    return;
  }
  if (isExpired(persisted)) {
    writePersistedToken(null);
    return;
  }
  session = { id: 1, token: persisted };
  scheduleExpiry(session.id, persisted);
}

restoreSession();

// ---------- Requests ----------

/**
 * Calls the backend. Resolves with the parsed JSON body (or null for 204) and
 * rejects with an ApiError for network problems and non-2xx responses.
 */
export async function apiRequest(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  // Remember which session this request belongs to
  const { id: sessionId, token } = session;
  const sendToken = Boolean(auth && token);
  if (sendToken) {
    if (isExpired(token)) {
      endSession(sessionId);
      throw new ApiError(401, 'Your session has expired. Please sign in again.');
    }
    headers.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Please check your connection and try again.');
  }

  if (response.status === 204) {
    return null;
  }

  let data = null;
  try {
    data = await response.json();
  } catch {
    // empty or non-JSON body
  }

  if (!response.ok) {
    if (response.status === 401 && sendToken) {
      // Only ends the session this request was made with, not a newer one
      endSession(sessionId);
    }
    const unavailable = [502, 503, 504].includes(response.status);
    const message =
      data?.message ||
      (unavailable ? 'The server is unavailable. Please try again later.' : `Request failed (${response.status})`);
    throw new ApiError(response.status, message, data?.fieldErrors || {});
  }

  return data;
}