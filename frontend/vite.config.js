import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// In production the bundle is served by Spring Boot from the same origin, so
// relative /api calls just work. In dev, Vite proxies them to the backend.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
