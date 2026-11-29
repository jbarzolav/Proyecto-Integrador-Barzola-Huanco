import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3001,
    strictPort: true,
    // En desarrollo, canaliza las llamadas al backend para evitar bloqueos CORS
    // entre localhost:3001 y 127.0.0.1:9000 en el navegador.
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:9000',
        changeOrigin: true,
      },
      '/imagenes': {
        target: 'http://127.0.0.1:9000',
        changeOrigin: true,
      },
    },
  },
})
