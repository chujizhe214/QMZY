import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

const outDir = fileURLToPath(new URL('../server/src/main/resources/static', import.meta.url))

export default defineConfig({
  // 构建产物由 Spring Boot 作为静态资源直接对外提供，因此使用相对路径，避免部署路径不同导致 404
  base: './',
  plugins: [vue()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
  },
  build: {
    outDir,
    emptyOutDir: true,
    assetsDir: 'assets'
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: false }
    }
  }
})
