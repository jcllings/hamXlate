import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

// In dev, /api is proxied to HamXlateService so the browser makes same-origin requests.
// Set VITE_API_BASE (e.g. https://api.example.com) to call the service directly instead.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    proxy: { '/api': process.env.HAMXLATE_SERVICE_URL ?? 'http://localhost:8080' },
  },
});
