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
        // Brand primary palette: #005500 Deep Forest Green
        indigo: {
          50: '#eef7ee',
          100: '#d5ecd5',
          200: '#a8d8a8',
          300: '#58b058',
          400: '#268826',
          500: '#006e00',
          600: '#005500',
          700: '#004400',
          800: '#003300',
          900: '#002400',
          950: '#001500',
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
