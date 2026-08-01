/*
 * PostCSS Configuration
 *
 * PostCSS is a CSS post-processor — it transforms your CSS after you write it.
 * Vite automatically picks up this file and applies these plugins to all CSS.
 *
 * Plugins:
 *   tailwindcss  — Reads tailwind.config.js and generates utility classes
 *   autoprefixer — Automatically adds browser-specific vendor prefixes
 *                  e.g., -webkit-transform for older Safari, -ms-flex for IE
 *                  You write standard CSS; autoprefixer handles compatibility.
 */
export default {
  plugins: {
    tailwindcss: {},
    autoprefixer: {},
  },
};
