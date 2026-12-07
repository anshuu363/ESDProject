import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The React dev server (5173) forwards /api calls to Spring Boot (8080).
// Same origin for the browser => session cookie + XSRF-TOKEN cookie just work, no CORS needed.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: false },
    },
  },
});
