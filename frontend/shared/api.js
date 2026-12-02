/**
 * Shared API Client, Session Store, QR SVG Generator & Utilities for MULA Platform.
 */
(function () {
  const API_BASE = (window.location.port === '8080' && window.location.protocol.startsWith('http'))
    ? '/api'
    : 'http://localhost:8080/api';

  const STORAGE_KEY = 'mula_active_user';
  const ADMIN_KEY = 'mula_active_admin';
  const NGO_KEY = 'mula_active_ngo';

  function getCurrentUser() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setCurrentUser(user) {
    if (user) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    } else {
      localStorage.removeItem(STORAGE_KEY);
    }
  }

  function getActiveAdmin() {
    try {
      const raw = localStorage.getItem(ADMIN_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setActiveAdmin(admin) {
    if (admin) localStorage.setItem(ADMIN_KEY, JSON.stringify(admin));
    else localStorage.removeItem(ADMIN_KEY);
  }

  function getActiveNgo() {
    try {
      const raw = localStorage.getItem(NGO_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setActiveNgo(ngo) {
    if (ngo) localStorage.setItem(NGO_KEY, JSON.stringify(ngo));
    else localStorage.removeItem(NGO_KEY);
  }

  async function request(endpoint, options = {}) {
    const url = API_BASE + endpoint;
    const config = {
      method: options.method || 'GET',
      headers: {
        'Content-Type': 'application/json',
        ...(options.headers || {})
      }
    };
    if (options.body !== undefined) {
      config.body = typeof options.body === 'string' ? options.body : JSON.stringify(options.body);
    }
    const res = await fetch(url, config);
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      const err = new Error(data.error || `Request failed (${res.status})`);
      err.status = res.status;
      throw err;
    }
    return data;
  }

  async function ensureDemoUser(defaultId = 'VOL-1001') {
    let user = getCurrentUser();
    if (!user) {
      try {
        user = await request(`/users/profile?userId=${encodeURIComponent(defaultId)}`);
        setCurrentUser(user);
      } catch {
        return null;
      }
    }
    return user;
  }

  async function refreshCurrentUser() {
    const cur = getCurrentUser();
    if (!cur || !cur.userId) return null;
    try {
      const fresh = await request(`/users/profile?userId=${encodeURIComponent(cur.userId)}`);
      setCurrentUser(fresh);
      return fresh;
    } catch {
      return cur;
    }
  }

  function showToast(message, type = 'info') {
    let container = document.querySelector('.mula-toast-container');
    if (!container) {
      container = document.createElement('div');
      container.className = 'mula-toast-container';
      document.body.appendChild(container);
    }
    const colors = {
      success: 'bg-[#25283B] text-white border-[#BCEBD8]',
      error: 'bg-[#ba1a1a] text-white border-red-300',
      warning: 'bg-amber-600 text-white border-amber-300',
      info: 'bg-[#25283B] text-white border-[#AFC8FF]'
    };
    const toast = document.createElement('div');
    toast.className = `mula-toast-item px-4 py-3 rounded-2xl border shadow-xl text-sm font-medium flex items-center gap-2 max-w-sm transition-all duration-300 ${colors[type] || colors.info}`;
    toast.innerHTML = `<span class="material-symbols-outlined text-lg">${type === 'success' ? 'check_circle' : type === 'error' ? 'error' : 'auto_awesome'}</span><span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);
    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transform = 'translateY(8px) scale(0.97)';
      setTimeout(() => toast.remove(), 300);
    }, 3600);
  }

  function prefersReducedMotion() {
    return window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  }

  function navigateTo(url) {
    if (!url) return;
    if (prefersReducedMotion()) {
      window.location.href = url;
      return;
    }
    document.body.classList.add('mula-page-leaving');
    setTimeout(() => {
      window.location.href = url;
    }, 165);
  }

  function openModal(modalOrId) {
    const el = typeof modalOrId === 'string' ? document.getElementById(modalOrId) : modalOrId;
    if (!el) return;
    el.classList.remove('hidden');
    requestAnimationFrame(() => {
      requestAnimationFrame(() => el.classList.add('is-open'));
    });
  }

  function closeModal(modalOrId) {
    const el = typeof modalOrId === 'string' ? document.getElementById(modalOrId) : modalOrId;
    if (!el) return;
    el.classList.remove('is-open');
    if (prefersReducedMotion()) {
      el.classList.add('hidden');
      return;
    }
    setTimeout(() => {
      if (!el.classList.contains('is-open')) {
        el.classList.add('hidden');
      }
    }, 260);
  }

  function observeReveals(scope = document) {
    const els = scope.querySelectorAll('.mula-reveal');
    if (!els.length) return;
    if (prefersReducedMotion() || !('IntersectionObserver' in window)) {
      els.forEach(el => el.classList.add('is-visible'));
      return;
    }
    const io = new IntersectionObserver((entries, observer) => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08, rootMargin: '0px 0px -24px 0px' });
    els.forEach(el => io.observe(el));
  }

  // Seamless page-to-page transitions + bfcache safety on back/forward navigation
  window.addEventListener('pageshow', () => {
    document.body.classList.remove('mula-page-leaving');
  });

  document.addEventListener('click', (e) => {
    const link = e.target.closest('a[href]');
    if (!link) return;
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    if (link.target === '_blank' || link.hasAttribute('download')) return;
    const rawHref = link.getAttribute('href') || '';
    if (!rawHref || rawHref.startsWith('#') || rawHref.startsWith('mailto:') || rawHref.startsWith('tel:') || rawHref.startsWith('javascript:')) return;
    let targetUrl;
    try {
      targetUrl = new URL(link.href, window.location.href);
    } catch {
      return;
    }
    if (targetUrl.origin !== window.location.origin) return;
    if (targetUrl.pathname === window.location.pathname && targetUrl.search === window.location.search && targetUrl.hash) return;
    e.preventDefault();
    navigateTo(targetUrl.href);
  });

  // Allow Escape key to close any open .mula-modal
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.mula-modal.is-open').forEach(m => closeModal(m));
    }
  });

  document.addEventListener('DOMContentLoaded', () => {
    observeReveals(document);
    // Click outside dialog closes .mula-modal
    document.querySelectorAll('.mula-modal').forEach(modal => {
      modal.addEventListener('click', (e) => {
        if (e.target === modal) closeModal(modal);
      });
    });
  });

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  /**
   * Generates a crisp deterministic SVG QR matrix for a given signed token.
   */
  function generateQrSvg(token, size = 200) {
    const n = 21;
    const cell = size / n;
    let seed = 0;
    const str = String(token || 'MULA-QR-PASS');
    for (let i = 0; i < str.length; i++) {
      seed = (seed * 31 + str.charCodeAt(i)) >>> 0;
    }
    const isFinder = (r, c) =>
      (r < 7 && c < 7) || (r < 7 && c >= n - 7) || (r >= n - 7 && c < 7);

    let rects = '';
    const drawFinder = (ox, oy) => {
      rects += `<rect x="${ox * cell}" y="${oy * cell}" width="${7 * cell}" height="${7 * cell}" rx="4" fill="#25283B"/>`;
      rects += `<rect x="${(ox + 1) * cell}" y="${(oy + 1) * cell}" width="${5 * cell}" height="${5 * cell}" rx="2" fill="#ffffff"/>`;
      rects += `<rect x="${(ox + 2) * cell}" y="${(oy + 2) * cell}" width="${3 * cell}" height="${3 * cell}" rx="2" fill="#455E8E"/>`;
    };
    drawFinder(0, 0);
    drawFinder(n - 7, 0);
    drawFinder(0, n - 7);

    for (let r = 0; r < n; r++) {
      for (let c = 0; c < n; c++) {
        if (isFinder(r, c)) continue;
        seed = (seed * 1664525 + 1013904223) >>> 0;
        if ((seed & 7) < 4) {
          rects += `<rect x="${(c * cell).toFixed(2)}" y="${(r * cell).toFixed(2)}" width="${cell.toFixed(2)}" height="${cell.toFixed(2)}" rx="1.2" fill="#25283B"/>`;
        }
      }
    }

    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${size} ${size}" width="${size}" height="${size}" class="rounded-2xl bg-white p-2">${rects}</svg>`;
  }

  function downloadQrSvg(token, filename) {
    const svg = generateQrSvg(token, 260);
    const blob = new Blob([svg], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename || `${token}.svg`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  }

  function buildGoogleCalendarUrl(title, dateStr, venue, details) {
    const cleanDate = (dateStr || '2026-12-06').replace(/-/g, '');
    const dates = `${cleanDate}T080000/${cleanDate}T130000`;
    const params = new URLSearchParams({
      action: 'TEMPLATE',
      text: `MULA: ${title || 'Volunteering Event'}`,
      dates,
      location: venue || 'Klang Valley, Malaysia',
      details: details || 'Verified MULA Volunteering Programme. Bring your Digital QR Pass.'
    });
    return `https://calendar.google.com/calendar/render?${params.toString()}`;
  }

  window.MulaAPI = {
    API_BASE,
    request,
    getCurrentUser,
    setCurrentUser,
    getActiveAdmin,
    setActiveAdmin,
    getActiveNgo,
    setActiveNgo,
    ensureDemoUser,
    refreshCurrentUser,
    showToast,
    escapeHtml,
    generateQrSvg,
    downloadQrSvg,
    buildGoogleCalendarUrl,
    navigateTo,
    openModal,
    closeModal,
    observeReveals
  };
})();
