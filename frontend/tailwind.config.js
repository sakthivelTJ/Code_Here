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
        // Modern Dark UI: Midnight Blue (#0F172A), Charcoal Blue (#3B4D61), Slate (#6B7B8C), Gold/Amber (#F3CA20 / #FFC13B)
        indigo: {
          50: '#fefce8',
          100: '#fef9c3',
          200: '#fef08a',
          300: '#FFC13B',
          400: '#F3CA20',
          500: '#eab308',
          600: '#F3CA20',
          700: '#ca8a04',
          800: '#a16207',
          900: '#3B4D61',
          950: '#0F172A',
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
