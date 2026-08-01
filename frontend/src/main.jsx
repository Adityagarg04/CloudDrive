import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import './index.css';
import App from './App.jsx';

/*
 * main.jsx — React Application Bootstrap
 *
 * This file is the bridge between index.html and your React components.
 *
 * createRoot(document.getElementById('root'))
 *   → Finds the <div id="root"> in index.html
 *   → Creates a React root (React 18's concurrent-mode renderer)
 *
 * .render(<StrictMode><App /></StrictMode>)
 *   → Mounts the App component inside that div
 *   → StrictMode activates additional runtime checks in development only:
 *       • Detects unexpected side effects
 *       • Warns about deprecated lifecycle methods
 *       • Double-invokes renders to catch bugs early
 *     StrictMode has ZERO impact on the production build.
 */
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>
);
