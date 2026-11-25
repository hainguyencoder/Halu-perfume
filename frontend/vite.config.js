import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    // Gọi /api/... sẽ được chuyển sang backend Spring Boot
    proxy: {
      '/api': 'http://localhost:8080',
      // Ảnh sản phẩm, logo cũ đã tải lên
      '/uploads': 'http://localhost:8080',
    },
  },
})
