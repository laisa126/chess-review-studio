import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Chess Review Studio — Vite configuration.
// The Stockfish WASM engine is served from /public/engine so it can be
// loaded inside a Web Worker via importScripts() and fetched as a
// same-origin resource. Cross-origin isolation is NOT required for the
// single-threaded "lite" engine build.
export default defineConfig({
  // Relative asset URLs make the release ZIP deployable at any path.
  base: './',
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    allowedHosts: true,
  },
  preview: {
    host: '0.0.0.0',
    port: 4173,
    allowedHosts: true,
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 1500,
  },
  worker: {
    format: 'es',
  },
});
