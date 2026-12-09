import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// En la EC2 el front vive en /prestalab/ (VITE_BASE lo pone el Dockerfile).
// En la laptop vive en la raíz y /api se redirige al back local.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    base: env.VITE_BASE || process.env.VITE_BASE || '/',
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: env.VITE_BACK_LOCAL || 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
  }
})
