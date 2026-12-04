import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    // Gọi /api/... sẽ được chuyển sang backend Spring Boot
    proxy: {
      // xfwd: báo backend IP thật của trình duyệt (X-Forwarded-For) để giới hạn số lần thử đăng nhập theo máy
      '/api': { target: 'http://localhost:8080', xfwd: true },
      // Ảnh sản phẩm, logo cũ đã tải lên
      '/uploads': 'http://localhost:8080',
    },
  },
})
