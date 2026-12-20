import { defineConfig, type Plugin } from 'vite'
import react from '@vitejs/plugin-react'

const READER = '/projects/tartam-sagar/reader'

/** Project 2's reader is a second page (reader.html) with its own routes. Spring does this in ReaderPageController. */
const readerPages: Plugin = {
  name: 'reader-pages',
  configureServer(server) {
    server.middlewares.use((req, _res, next) => {
      const path = (req.url ?? '').split('?')[0]
      if (path === READER || path.startsWith(READER + '/')) req.url = '/reader.html'
      next()
    })
  },
}

// Dev: the React apps run on :5173 and proxy /api to Spring Boot on :8080.
export default defineConfig({
  plugins: [react(), readerPages],
  server: {
    port: 5173,
    proxy: { '/api': 'http://localhost:8080' },
  },
  build: {
    // The reader's Content-Security-Policy only allows fonts from this site, so never inline them as data: URLs.
    assetsInlineLimit: 0,
    rollupOptions: { input: ['index.html', 'reader.html'] },
  },
})
