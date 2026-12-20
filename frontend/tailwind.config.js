/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        canvas: 'rgb(var(--color-canvas) / <alpha-value>)',
        surface: 'rgb(var(--color-surface) / <alpha-value>)',
        elevated: 'rgb(var(--color-elevated) / <alpha-value>)',
        borderSubtle: 'rgb(var(--color-border) / <alpha-value>)',
        ink: 'rgb(var(--color-ink) / <alpha-value>)',
        inkMuted: 'rgb(var(--color-ink-muted) / <alpha-value>)',
        // Brand primary palette from reference: #61892F & #86C232
        indigo: {
          50: '#f5fae8',
          100: '#e7f4cc',
          200: '#cfe99d',
          300: '#aee061',
          400: '#86C232',
          500: '#76ad2b',
          600: '#61892F',
          700: '#4e6f25',
          800: '#3f5920',
          900: '#354b1d',
          950: '#1b280b',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
    },
  },
  plugins: [],
};
