import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
const backend = { target: 'http://localhost:8080', changeOrigin: true }
export default defineConfig({
  plugins: [vue(), Components({ dts: false, resolvers: [ElementPlusResolver({ importStyle: false })] })],
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('/node_modules/zrender/')) return 'zrender'
          if (id.includes('/node_modules/@vue/') || id.includes('/node_modules/vue-router/'))
            return 'vue'
        },
      },
    },
  },
  server: { port: 5173, proxy: { '/api': backend, '/uploads': backend } },
  test: {
    environment: 'happy-dom',
    restoreMocks: true,
    // Keep Node's native storage from shadowing the browser environment.
    execArgv: process.allowedNodeEnvironmentFlags.has('--no-experimental-webstorage')
      ? ['--no-experimental-webstorage']
      : [],
  },
})
