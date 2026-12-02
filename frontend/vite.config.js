import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

/**
 * The client talks to the API gateway on port 8080, never to a microservice
 * directly. The base URL is kept in one place so it can be pointed at another host
 * with an environment variable:
 *
 *     VITE_API_BASE_URL=http://192.168.1.50:8080 npm run dev
 *
 * Requests are sent straight to the gateway rather than through a Vite proxy, so
 * the browser network tab shows the real cross-origin calls during the demo.
 */
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    open: false,
  },
})
