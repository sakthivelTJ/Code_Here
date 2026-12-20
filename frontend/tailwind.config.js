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
        // Brand primary palette: Deep Forest-Olive Green
        indigo: {
          50: '#f1f7e8',
          100: '#dfeccb',
          200: '#bfd79b',
          300: '#7da83e',
          400: '#61892F',
          500: '#4f7324',
          600: '#3f5e1c',
          700: '#324c16',
          800: '#273c11',
          900: '#1d2d0d',
          950: '#111c07',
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
