const TOKEN_KEY = 'cms.accessToken';

/** Error thrown for every failed API call. fieldErrors comes from the backend's validation errors. */
export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

function isExpired(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    return typeof payload.exp === 'number' && payload.exp * 1000 <= Date.now();
  } catch {
    return true;
  }
}

export function getStoredToken() {
  try {
    const token = sessionStorage.getItem(TOKEN_KEY);
    if (token && isExpired(token)) {
      sessionStorage.removeItem(TOKEN_KEY);
      return null;
    }
    return token;
  } catch {
    return null;
  }
}

export function storeToken(token) {
  try {
    sessionStorage.setItem(TOKEN_KEY, token);
  } catch {
    // Storage can be unavailable (for example in private mode); the session then lasts until reload
  }
}

export function clearToken() {
  try {
    sessionStorage.removeItem(TOKEN_KEY);
  } catch {
    // nothing to clear
  }
}

let unauthorizedHandler = null;

/** Registers a function that is called when the server rejects a request that carried a token. */
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

/**
 * Calls the backend. Resolves with the parsed JSON body (or null for 204) and
 * rejects with an ApiError for network problems and non-2xx responses.
 */
export async function apiRequest(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const token = auth ? getStoredToken() : null;
  if (token) {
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
    if (response.status === 401 && token && unauthorizedHandler) {
      unauthorizedHandler();
    }
    const unavailable = [502, 503, 504].includes(response.status);
    const message =
      data?.message ||
      (unavailable ? 'The server is unavailable. Please try again later.' : `Request failed (${response.status})`);
    throw new ApiError(response.status, message, data?.fieldErrors || {});
  }

  return data;
}