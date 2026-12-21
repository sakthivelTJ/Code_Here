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
        // Trustworthy Tech & SaaS: Deep Navy (#1E3D59), Warm Almond (#F5F0E1), Fiery Red-Orange (#FF6E40), Mango (#FFC13B)
        indigo: {
          50: '#fff8ec',
          100: '#ffedd1',
          200: '#ffd89e',
          300: '#FFC13B',
          400: '#ff8a63',
          500: '#FF6E40',
          600: '#e85a2d',
          700: '#c7451d',
          800: '#9e3617',
          900: '#1E3D59',
          950: '#112233',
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
