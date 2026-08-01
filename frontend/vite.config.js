import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

/**
 * Vite Configuration
 * https://vitejs.dev/config/
 *
 * Vite is both a development server and a production build tool.
 *
 * During development (npm run dev):
 *   - Serves files using native browser ES modules (no bundling needed)
 *   - Hot Module Replacement (HMR): changes appear in browser < 100ms
 *
 * During production build (npm run build):
 *   - Bundles and minifies all code using Rollup
 *   - Outputs optimised static files to dist/ folder
 */
export default defineConfig({
  plugins: [
    /*
     * @vitejs/plugin-react
     * Enables React support in Vite:
     *   - Transforms JSX to JavaScript
     *   - Enables Fast Refresh (React's HMR — preserves component state on save)
     *   - Injects the React runtime automatically (no need to import React in every file)
     */
    react(),
  ],

  server: {
    // Development server port
    port: 5173,

    /*
     * Proxy Configuration (OPTIONAL — currently disabled)
     *
     * Option A — Use this proxy (uncomment below):
     *   All requests to /api/* are forwarded to Spring Boot at localhost:8080.
     *   Advantage: No CORS headers needed in Spring Boot during development.
     *   In .env.local, set: VITE_API_BASE_URL=/api
     *
     * Option B — Direct URL (current approach):
     *   Axios calls http://localhost:8080/api directly.
     *   Spring Boot must have CORS configured to allow localhost:5173.
     *   We configure this properly in Phase 4 (SecurityConfig.java).
     *   In .env.local, set: VITE_API_BASE_URL=http://localhost:8080/api
     *
     * We use Option B because it makes CORS configuration explicit and
     * matches how the app behaves in production.
     */
    // proxy: {
    //   '/api': {
    //     target: 'http://localhost:8080',
    //     changeOrigin: true,
    //   },
    // },
  },

  build: {
    // Output directory for production build
    outDir: 'dist',
    // Generate source maps for production debugging
    sourcemap: false,
  },
});
