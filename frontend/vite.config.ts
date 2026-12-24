import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '')
  return {
    plugins: [react()],
    server: {
      proxy: {
        '/api/users': { target: env.VITE_USER_API_URL || 'http://localhost:8081', changeOrigin: true, rewrite: path => path.replace(/^\/api\/users/, '/users') },
        '/api/warehouses': { target: env.VITE_WAREHOUSE_API_URL || 'http://localhost:8083', changeOrigin: true, rewrite: path => path.replace(/^\/api\/warehouses/, '/warehouses') },
        '/api/shipments': { target: env.VITE_SHIPMENT_API_URL || 'http://localhost:8082', changeOrigin: true, rewrite: path => path.replace(/^\/api\/shipments/, '/shipments') },
        '/api/auth': { target: env.VITE_USER_API_URL || 'http://localhost:8081', changeOrigin: true, rewrite: path => path.replace(/^\/api\/auth/, '/auth') },
      },
    },
  }
})
