/**
 * PSYRA shared frontend utilities:
 * - Centralized API base URL + cross-origin Fetch client with credentials & CSRF
 * - Light/Dark theme persistence and server sync
 * - Shared navigation shell & mobile menu
 * - Safe HTML escaping & toast notifications
 */
(function () {
  const THEME_STORAGE_KEY = 'psyra_theme';
  let cachedCsrfToken = null;

  function buildApiUrl(path) {
    if (/^https?:\/\//i.test(path)) {
      return path;
    }
    const base = (window.PSYRA_CONFIG && window.PSYRA_CONFIG.API_BASE_URL) || 'http://localhost:8080';
    const cleanBase = base.replace(/\/+$/, '');
    const cleanPath = path.startsWith('/') ? path : `/${path}`;
    return `${cleanBase}${cleanPath}`;
  }

  function getCookie(name) {
    const prefix = name + '=';
    const parts = document.cookie ? document.cookie.split('; ') : [];
    for (const part of parts) {
      if (part.startsWith(prefix)) {
        return decodeURIComponent(part.substring(prefix.length));
      }
    }
    return null;
  }

  async function ensureCsrfToken(forceRefresh = false) {
    if (!forceRefresh) {
      const cookieToken = getCookie('XSRF-TOKEN');
      if (cookieToken) {
        return cookieToken;
      }
      if (cachedCsrfToken) {
        return cachedCsrfToken;
      }
    }
    try {
      const res = await fetch(buildApiUrl('/api/auth/csrf'), {
        credentials: 'include'
      });
      if (res.ok) {
        const data = await res.json();
        cachedCsrfToken = getCookie('XSRF-TOKEN') || data.token || null;
        return cachedCsrfToken;
      }
    } catch (_) {
      // Ignore; actual request will surface connectivity error
    }
    return null;
  }

  function clearCsrfCache() {
    cachedCsrfToken = null;
  }

  async function apiFetch(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = new Headers(options.headers || {});
    if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }

    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
      const csrf = await ensureCsrfToken();
      if (csrf) {
        headers.set('X-XSRF-TOKEN', csrf);
      }
    }

    const response = await fetch(buildApiUrl(url), {
      ...options,
      method,
      headers,
      credentials: 'include'
    });

    // Clear CSRF cache on auth state transitions so the next request obtains a fresh session token
    if (url.includes('/api/auth/login') || url.includes('/api/auth/register') || url.includes('/api/auth/logout')) {
      clearCsrfCache();
    }

    if (response.status === 204) {
      return null;
    }

    const contentType = response.headers.get('content-type') || '';
    const payload = contentType.includes('application/json') ? await response.json() : await response.text();

    if (!response.ok) {
      const message =
        (payload && typeof payload === 'object' && payload.message) ||
        (typeof payload === 'string' && payload) ||
        `Request failed (${response.status})`;
      const err = new Error(message);
      err.status = response.status;
      err.fieldErrors = (payload && typeof payload === 'object' && payload.fieldErrors) || {};
      throw err;
    }

    return payload;
  }

  function applyTheme(theme) {
    const normalized = theme === 'dark' ? 'dark' : 'light';
    document.documentElement.setAttribute('data-theme', normalized);
    localStorage.setItem(THEME_STORAGE_KEY, normalized);
    document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
      btn.textContent = normalized === 'dark' ? '☀️' : '🌙';
      btn.setAttribute('aria-label', normalized === 'dark' ? 'Switch to light mode' : 'Switch to dark mode');
      btn.title = normalized === 'dark' ? 'Switch to light mode' : 'Switch to dark mode';
    });
    return normalized;
  }

  function initTheme() {
    const saved = localStorage.getItem(THEME_STORAGE_KEY) || 'light';
    applyTheme(saved);
  }

  async function toggleTheme(persistRemote = true) {
    const current = document.documentElement.getAttribute('data-theme') || 'light';
    const next = applyTheme(current === 'dark' ? 'light' : 'dark');
    if (persistRemote) {
      try {
        const status = await apiFetch('/api/auth/me');
        if (status && status.authenticated) {
          await apiFetch('/api/preferences', {
            method: 'PUT',
            body: JSON.stringify({ theme: next })
          });
        }
      } catch (_) {
        // Local storage still preserves theme across sessions
      }
    }
    return next;
  }

  function escapeHtml(text) {
    if (text === null || text === undefined) return '';
    return String(text)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatDateTime(isoString) {
    if (!isoString) return '';
    try {
      return new Intl.DateTimeFormat(undefined, {
        dateStyle: 'medium',
        timeStyle: 'short'
      }).format(new Date(isoString));
    } catch (_) {
      return isoString;
    }
  }

  function showToast(message, type = 'info') {
    let container = document.getElementById('toastContainer');
    if (!container) {
      container = document.createElement('div');
      container.id = 'toastContainer';
      container.className = 'toast-container';
      document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    toast.className = 'toast';
    if (type === 'error') {
      toast.style.borderColor = 'var(--danger-border)';
      toast.style.color = 'var(--danger-ink)';
    }
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => {
      toast.remove();
    }, 3600);
  }

  async function requireAuth(syncTheme = true) {
    try {
      const status = await apiFetch('/api/auth/me');
      if (!status || !status.authenticated) {
        const currentPage = window.location.pathname.split('/').pop() || 'dashboard.html';
        const target = encodeURIComponent(currentPage + window.location.search);
        window.location.href = `login.html?redirect=${target}`;
        return null;
      }
      if (syncTheme && status.user && status.user.theme) {
        applyTheme(status.user.theme);
      }
      return status;
    } catch (_) {
      window.location.href = 'login.html';
      return null;
    }
  }

  function renderAppNavbar(activePage) {
    const header = document.getElementById('appNavbar');
    if (!header) return;

    const links = [
      { href: 'dashboard.html', id: 'dashboard', label: 'Dashboard' },
      { href: 'assessment.html', id: 'assessment', label: 'Check-In' },
      { href: 'chat.html', id: 'chat', label: 'AI Companion' },
      { href: 'music.html', id: 'music', label: 'Music' },
      { href: 'doodle.html', id: 'doodle', label: 'Doodle' },
      { href: 'journal.html', id: 'journal', label: 'Journal' },
      { href: 'history.html', id: 'history', label: 'History' },
      { href: 'profile.html', id: 'profile', label: 'Profile' }
    ];

    header.className = 'navbar';
    header.innerHTML = `
      <div class="container navbar-inner">
        <a href="dashboard.html" class="brand">
          <span class="brand-badge">${window.PsyraMascot ? window.PsyraMascot.svg({ size: 28 }) : '🤖'}</span>
          <span>PSYRA</span>
        </a>
        <nav class="nav-links" id="navLinks">
          ${links
            .map(
              (l) =>
                `<a href="${l.href}" class="nav-link ${l.id === activePage ? 'active' : ''}">${l.label}</a>`
            )
            .join('')}
        </nav>
        <div class="nav-actions">
          <button type="button" class="theme-toggle" data-theme-toggle></button>
          <button type="button" class="btn btn-ghost btn-sm" id="navLogoutBtn">Logout</button>
          <button type="button" class="mobile-menu-btn" id="mobileMenuBtn" aria-label="Toggle menu">☰</button>
        </div>
      </div>
    `;

    applyTheme(localStorage.getItem(THEME_STORAGE_KEY) || 'light');

    header.querySelector('[data-theme-toggle]')?.addEventListener('click', () => toggleTheme(true));
    header.querySelector('#mobileMenuBtn')?.addEventListener('click', () => {
      header.querySelector('#navLinks')?.classList.toggle('open');
    });
    header.querySelector('#navLogoutBtn')?.addEventListener('click', async () => {
      try {
        await apiFetch('/api/auth/logout', { method: 'POST' });
        window.location.href = 'login.html';
      } catch (err) {
        showToast(err.message, 'error');
      }
    });
  }

  function renderFooter() {
    const footer = document.getElementById('appFooter');
    if (!footer) return;
    footer.className = 'footer';
    footer.innerHTML = `
      <div class="container footer-inner">
        <div>
          <strong>PSYRA — Psychological Relief Assistant</strong>
          <p class="disclaimer-note" style="margin-top:0.35rem;">
            "The Chatbot That Holds Space for Every Emotion." PSYRA is an emotional wellness and self-reflection tool,
            not a medical diagnostic system, therapist, or replacement for professional mental health care.
          </p>
        </div>
        <div style="display:flex; gap:1rem; flex-wrap:wrap; font-size:0.9rem;">
          <a href="index.html">Home</a>
          <a href="dashboard.html">Dashboard</a>
          <a href="chat.html">AI Companion</a>
          <a href="journal.html">Journal</a>
          <a href="profile.html">Settings</a>
        </div>
      </div>
    `;
  }

  function emotionMeta(category) {
    switch (category) {
      case 'HAPPY':
        return { pillClass: 'pill-happy', icon: '☀️', label: 'Happy & Uplifted' };
      case 'STRESSED':
        return { pillClass: 'pill-stressed', icon: '🌊', label: 'Stressed & Overloaded' };
      case 'LOW':
        return { pillClass: 'pill-low', icon: '🌙', label: 'Low & Seeking Comfort' };
      default:
        return { pillClass: 'pill-neutral', icon: '🌿', label: 'Neutral & Steady' };
    }
  }

  initTheme();

  window.Psyra = {
    apiFetch,
    buildApiUrl,
    applyTheme,
    toggleTheme,
    escapeHtml,
    formatDateTime,
    showToast,
    requireAuth,
    renderAppNavbar,
    renderFooter,
    emotionMeta
  };
})();
