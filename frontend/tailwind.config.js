/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{vue,js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        washi: '#F7F5F0',
        'washi-bar': '#FAF8F4',
        'washi-line': '#E6E2D8',
        sumi: '#2C2A27',
        stone: '#7A756D',
        'stone-light': '#A8A298',
        akacha: '#B84A39',
        'akacha-hover': '#9E3C2D',
        'akacha-soft': '#FBF1EE',
        matcha: '#5B7A5E',
        'matcha-soft': '#EEF3EE',
        asagi: '#4A6B82',
      },
      fontFamily: {
        sans: [
          '"Noto Sans SC"',
          '"Hiragino Sans"',
          '"PingFang SC"',
          '"Microsoft YaHei"',
          'system-ui',
          'sans-serif',
        ],
      },
    },
  },
  plugins: [],
}
