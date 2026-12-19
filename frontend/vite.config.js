import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// `npm run dev`   -> http://localhost:5173, API calls are forwarded to Spring Boot on :8080
// `npm run build` -> writes the finished app into Spring's static folder, so `mvn spring-boot:run` serves it
const spring = 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  build: {
    outDir: '../src/main/resources/static',
    emptyOutDir: true,
  },
  server: {
    proxy: {
      '/api': spring,
      '/login': { target: spring, bypass: (req) => (req.method === 'GET' ? '/index.html' : undefined) },
      '/logout': spring,
    },
  },
});
