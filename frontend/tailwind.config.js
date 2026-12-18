/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        mcloud: {
          navy: '#0f172a',
          blue: '#1d4ed8',
          emerald: '#059669',
          amber: '#d97706',
        },
      },
    },
  },
  plugins: [],
};
