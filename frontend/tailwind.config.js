/** @type {import('tailwindcss').Config} */
export default {
  /*
   * content: The list of files Tailwind scans to find class names.
   *
   * WHY THIS MATTERS:
   * Tailwind generates CSS for EVERY possible utility class during development,
   * but in production (npm run build), it scans these files and removes any
   * class that is NOT used. This is called "tree-shaking" or "purging".
   *
   * Result: A production CSS bundle of ~5-15 KB instead of ~3 MB.
   *
   * Rule: Any file that uses Tailwind classes must be listed here.
   * The glob pattern **\/*.{js,ts,jsx,tsx} covers all JS/JSX files recursively.
   */
  content: [
    './index.html',
    './src/**/*.{js,ts,jsx,tsx}',
  ],

  theme: {
    extend: {
      /*
       * Custom Color Palette
       * We EXTEND (not replace) Tailwind's default colors.
       * This means all default colors (gray, blue, red, etc.) still work.
       * We add our brand colors here for consistent use across components.
       *
       * Usage: className="bg-primary-600 text-primary-50"
       */
      colors: {
        primary: {
          50:  '#eff6ff',
          100: '#dbeafe',
          200: '#bfdbfe',
          300: '#93c5fd',
          400: '#60a5fa',
          500: '#3b82f6',
          600: '#2563eb',  // Main brand blue — buttons, links
          700: '#1d4ed8',
          800: '#1e40af',
          900: '#1e3a5f',  // Dark background panels
          950: '#172554',
        },
        surface: {
          /*
           * Dark theme surface colors.
           * These replace the standard dark gray shades with warmer,
           * more professional dark UI tones.
           */
          50:  '#f8fafc',
          100: '#f1f5f9',
          800: '#1e293b',  // Card backgrounds
          850: '#172033',  // Panel backgrounds
          900: '#0f172a',  // Page background
          950: '#070d1a',  // Deepest background
        },
      },

      /*
       * Custom Font Family
       * Inter is loaded from Google Fonts in index.html.
       * By declaring it here, className="font-sans" uses Inter automatically.
       */
      fontFamily: {
        sans: ['Inter', 'system-ui', 'ui-sans-serif', 'sans-serif'],
      },

      /*
       * Custom Border Radius
       * Consistent rounding throughout the app.
       */
      borderRadius: {
        'xl':  '0.75rem',
        '2xl': '1rem',
        '3xl': '1.5rem',
      },
    },
  },

  plugins: [],
};
