import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development, requests starting with /api are forwarded to the api-gateway.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
