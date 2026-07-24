/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        canvas: '#FAF7F5', // soft blush-white base
        ink: '#2B2430', // deep plum-black text
        'ink-soft': '#948C99', // muted secondary text
        rose: '#D9A5AE',
        sage: '#9CAE93',
        butter: '#E3C88A',
        lavender: '#B9A9D6',
      },
      fontFamily: {
        display: ['"Instrument Serif"', 'serif'],
        sans: ['Inter', 'sans-serif'],
        mono: ['"IBM Plex Mono"', 'monospace'],
      },
      boxShadow: {
        soft: '0 4px 24px rgba(43, 36, 48, 0.06)',
        'soft-lg': '0 12px 48px rgba(43, 36, 48, 0.10)',
        glow: '0 0 0 1px rgba(255,255,255,0.6) inset',
      },
      backdropBlur: {
        xs: '2px',
      },
    },
  },
  plugins: [],
}
