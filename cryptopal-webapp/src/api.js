// Lightweight API client for the CryptoPal Core backend.
// All requests go through the Vite dev proxy ("/api" -> http://localhost:8080),
// so no absolute backend URL is ever hardcoded in the frontend.

const TOKEN_KEY = 'cryptopal_token';
const USERNAME_KEY = 'cryptopal_username';

// --- Session token helpers (persisted so a page refresh keeps the user logged in) ---

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function saveSession(token, username) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USERNAME_KEY, username);
}

export function getSavedUsername() {
  return localStorage.getItem(USERNAME_KEY);
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USERNAME_KEY);
}

/**
 * Core fetch wrapper: attaches the Bearer token, serializes JSON, and
 * converts backend error payloads ({ error, status }) into JS errors with
 * a human-readable message the UI can display directly.
 */
async function request(path, { method = 'GET', body } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  const token = getToken();
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    // Network-level failure (backend down, no connection, ...)
    throw new Error('Cannot reach the server. Please check that the backend is running.');
  }

  // Some endpoints could theoretically return no body; guard the JSON parse.
  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    // Expired/invalid session: drop the stale token so the app returns to login.
    if (response.status === 401) {
      clearSession();
    }
    throw new Error(data.error || `Request failed with status ${response.status}`);
  }

  return data;
}

// --- Auth endpoints ---

export const api = {
  register: (username, email, password) =>
    request('/auth/register', { method: 'POST', body: { username, email, password } }),

  login: (username, password) =>
    request('/auth/login', { method: 'POST', body: { username, password } }),

  logout: () => request('/auth/logout', { method: 'POST' }),

  // --- Market data (public) ---

  getPrices: () => request('/market/prices'),

  // --- Trading (requires session) ---

  buy: (symbol, amount) => request('/trading/buy', { method: 'POST', body: { symbol, amount } }),

  sell: (symbol, amount) => request('/trading/sell', { method: 'POST', body: { symbol, amount } }),

  getPortfolio: () => request('/trading/portfolio'),

  getHistory: () => request('/trading/history'),

  // --- AI chat (requires session) ---

  chat: (message) => request('/ai/chat', { method: 'POST', body: { message } }),
};
