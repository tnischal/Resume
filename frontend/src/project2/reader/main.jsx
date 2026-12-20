import '@fontsource/noto-serif-devanagari/400.css';
import '@fontsource/noto-serif-devanagari/600.css';
import '@fontsource/noto-serif-devanagari/700.css';
import '@fontsource/noto-serif-gujarati/400.css';
import '@fontsource/noto-serif-gujarati/600.css';
import '@fontsource/noto-serif-gujarati/700.css';
import '@fontsource/noto-sans-devanagari/400.css';
import '@fontsource/noto-sans-devanagari/600.css';
import '@fontsource-variable/newsreader';
import '@fontsource-variable/figtree';
import './styles.css';

import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App.jsx';
import { installGuard } from './lib/guard.js';
import { Router } from './lib/router.jsx';
import { ThemeProvider } from './lib/theme.jsx';

installGuard();

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <ThemeProvider>
      <Router>
        <App />
      </Router>
    </ThemeProvider>
  </StrictMode>,
);
