import axios from 'axios';

/**
 * apiClient — Configured Axios Instance for CloudDrive
 * =====================================================
 *
 * WHY A CUSTOM INSTANCE?
 * ─────────────────────
 * Instead of using the global `axios` object, we create a custom instance with:
 *   1. A pre-configured base URL (write the path once, not in every API call)
 *   2. A default timeout (prevents hanging requests)
 *   3. Default Content-Type header
 *   4. Request interceptor — auto-attaches JWT to every request
 *   5. Response interceptor — handles 401 Unauthorized globally
 *
 * Without this, you would write:
 *   axios.get('http://localhost:8080/api/files', {
 *     headers: { Authorization: `Bearer ${token}` }
 *   })
 *
 * With this, you write:
 *   apiClient.get('/files')   ← token attached automatically
 *
 * HOW import.meta.env WORKS:
 * ──────────────────────────
 * Vite exposes environment variables from .env.local via import.meta.env.
 * Variables MUST be prefixed with VITE_ to be accessible in the browser.
 * (Non-VITE_ variables stay server-side only — a security feature.)
 *
 * Set VITE_API_BASE_URL in frontend/.env.local for local development.
 */
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 30000, // 30 seconds — reasonable for file operations
  headers: {
    'Content-Type': 'application/json',
  },
});

/**
 * Request Interceptor
 * ───────────────────
 * Runs BEFORE every HTTP request is sent.
 *
 * What it does:
 *   Reads the JWT access token from localStorage and attaches it
 *   to the Authorization header in the standard Bearer scheme.
 *
 * Bearer Token format:
 *   Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
 *
 * Spring Security's JwtAuthenticationFilter (Phase 4) reads this header.
 */
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

/**
 * Response Interceptor
 * ────────────────────
 * Runs AFTER every HTTP response is received.
 *
 * Success path (2xx responses):
 *   Pass through unchanged.
 *
 * Error path:
 *   401 Unauthorized — token expired or invalid.
 *     Action: Clear the stored token and redirect to /login.
 *             This prevents infinite loops of authenticated requests.
 *
 *   All other errors:
 *     Pass through to the calling component, which handles them locally
 *     (e.g., shows an error message to the user).
 *
 * NOTE: In Phase 4, when we add refresh tokens, the 401 handler
 * will attempt to refresh the access token before redirecting to login.
 * This is designed as a future extension point.
 */
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      // Token expired or invalid — clean up and redirect
      localStorage.removeItem('accessToken');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export default apiClient;
