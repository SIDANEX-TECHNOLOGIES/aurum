/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        brand: {
          50: 'var(--brand-50, #fbf8eb)',
          100: 'var(--brand-100, #f5ecc8)',
          200: 'var(--brand-200, #ecd993)',
          300: 'var(--brand-300, #e2c159)',
          400: 'var(--brand-400, #daae31)',
          500: 'var(--brand-500, #c89617)',
          600: 'var(--brand-600, #a97410)',
          700: 'var(--brand-700, #875411)',
          800: 'var(--brand-800, #714314)',
          900: 'var(--brand-900, #613816)',
          primary: 'var(--brand-primary, #d4af37)',
          accent: 'var(--brand-accent, #b8860b)'
        }
      }
    },
  },
  plugins: [],
}
