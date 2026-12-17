import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// BASE_PATH задаётся в CI для GitHub Pages, например /stay-calendar/
export default defineConfig({
  base: process.env.BASE_PATH ?? '/',
  plugins: [react()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } },
});
