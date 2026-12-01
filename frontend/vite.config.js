import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// O front chama a API direto (CORS liberado no back-end para CORS_ORIGINS).
// Endereço da API: VITE_API_URL (veja .env.example).
export default defineConfig({
  plugins: [react()],
  server: { port: 5173 },
});
