import { fileURLToPath, URL } from 'node:url'
import { defineConfig, type Plugin } from 'vite'
import vue from '@vitejs/plugin-vue'

const apiTarget = process.env.VITE_API_TARGET || 'http://127.0.0.1:8088'

function mpaRewritePlugin(): Plugin {
  return {
    name: 'mpa-rewrite-plugin',
    configureServer(server) {
      server.middlewares.use((req, _res, next) => {
        const rawUrl = req.url || '/'
        const [pathname, query] = rawUrl.split('?')
        const qs = query ? `?${query}` : ''
        if (pathname === '/' || pathname === '/consumer' || pathname === '/consumer/') {
          req.url = `/consumer.html${qs}`
        } else if (pathname === '/admin' || pathname === '/admin/') {
          req.url = `/admin.html${qs}`
        }
        next()
      })
    },
  }
}

export default defineConfig({
  plugins: [vue(), mpaRewritePlugin()],
  build: {
    rollupOptions: {
      input: {
        consumer: fileURLToPath(new URL('./consumer.html', import.meta.url)),
        admin: fileURLToPath(new URL('./admin.html', import.meta.url)),
      },
    },
  },
  server: {
    port: 5178,
    strictPort: false,
    proxy: {
      '/api': {
        target: apiTarget,
        changeOrigin: true,
      },
    },
  },
})
