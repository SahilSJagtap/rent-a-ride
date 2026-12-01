import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The backend allows http://localhost:5173 and http://localhost:3000 by default (cors.allowed-origins).
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true },
});
