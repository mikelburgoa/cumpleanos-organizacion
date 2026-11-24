import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    // En desarrollo, las llamadas a /api se redirigen al backend de Spring Boot
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})
