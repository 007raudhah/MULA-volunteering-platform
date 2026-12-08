/**
 * Shared Stitch-aligned Navigation Shells (Public, Volunteer Sliding Drawer, Admin Command Suite).
 */
(function () {
  // ===== MULA Brand Logo Suite (mula_brand_logo_suite_admin_volunteer_ngo_portals) =====
  // "Confluence M" mark. LIGHT MODE = Volunteer & NGO portals; DARK MODE = Admin console.
  // No standalone asset files exist in the export, so the suite's vector mark is
  // rendered as inline SVG (gradient M + dot, squircle container) per the suite sheets.
  const MULA_LOGO_LIGHT = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" class="w-9 h-9 shrink-0" role="img" aria-label="MULA">
      <defs>
        <linearGradient id="mulaGradLight" x1="20%" y1="0%" x2="80%" y2="100%">
          <stop offset="0%" stop-color="#AFC8FF"/>
          <stop offset="55%" stop-color="#CBB8F2"/>
          <stop offset="100%" stop-color="#DCE8FF"/>
        </linearGradient>
      </defs>
      <path d="M14 50 V26 C14 18 22 14 28 20 L32 24 L36 20 C42 14 50 18 50 26 V50"
            fill="none" stroke="url(#mulaGradLight)" stroke-width="11" stroke-linecap="round"/>
      <circle cx="32" cy="27" r="5" fill="#25283B"/>
    </svg>`;

  const MULA_LOGO_DARK = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" class="w-9 h-9 shrink-0" role="img" aria-label="MULA">
      <defs>
        <linearGradient id="mulaGradDark" x1="20%" y1="0%" x2="80%" y2="100%">
          <stop offset="0%" stop-color="#DCE8FF"/>
          <stop offset="55%" stop-color="#D0BDF8"/>
          <stop offset="100%" stop-color="#F3C5DB"/>
        </linearGradient>
      </defs>
      <path d="M14 50 V26 C14 18 22 14 28 20 L32 24 L36 20 C42 14 50 18 50 26 V50"
            fill="none" stroke="url(#mulaGradDark)" stroke-width="11" stroke-linecap="round"/>
      <circle cx="32" cy="27" r="5" fill="#FAFAFD"/>
    </svg>`;

  // Light-mode lockup used across volunteer/public interfaces (logo mark + wordmark)
  const MULA_LOGO_LIGHT_LOCKUP = (sublabel) => `
    <span class="flex items-center gap-2.5">
      ${MULA_LOGO_LIGHT}
      <span class="leading-tight">
        <span class="font-display font-extrabold text-lg tracking-tight text-[#25283B]">MULA</span>
        ${sublabel ? `<span class="block text-[10px] font-semibold uppercase tracking-wider text-[#777B8C]">${sublabel}</span>` : ''}
      </span>
    </span>`;

  function getBasePath() {
    const path = window.location.pathname;
    if (path.includes('/member1-discovery/') || path.includes('/member2-account/') || path.includes('/member3-admin-ngo/')) {
      return '..';
    }
    return '.';
  }

  // ===== Universal Slide-Out Drawer (shared by public header + admin pages) =====
  function buildDrawer(activeKey, items, footerUser) {
    const overlay = document.createElement('div');
    overlay.id = 'mula-drawer-overlay';
    overlay.className = 'fixed inset-0 z-[70] drawer-overlay';
    overlay.setAttribute('aria-hidden', 'true');
    overlay.innerHTML = `
      <div id="mula-drawer-backdrop" class="absolute inset-0 bg-[#25283B]/40 backdrop-blur-sm drawer-backdrop"></div>
      <aside id="mula-drawer-panel" class="relative w-80 max-w-[85vw] h-full bg-white shadow-2xl flex flex-col justify-between p-5 overflow-y-auto drawer-panel" role="dialog" aria-label="MULA navigation menu">
        <div class="flex-1 flex flex-col min-h-0">
          <div class="flex items-center justify-between pb-4 border-b border-slate-100">
            <div class="flex items-center gap-2.5">${MULA_LOGO_LIGHT}<span class="font-display font-extrabold text-xl tracking-tight text-[#25283B]">MULA</span></div>
            <button id="mula-drawer-close" class="w-9 h-9 rounded-xl bg-slate-100 hover:bg-slate-200 flex items-center justify-center cursor-pointer" aria-label="Close menu"><span class="material-symbols-outlined">close</span></button>
          </div>
          <nav class="mt-4 space-y-1 flex-1 overflow-y-auto">
            ${items.map(it => it.divider
              ? '<div class="my-3 border-t border-slate-200/80"></div>'
              : (() => {
                  const isActive = it.key === activeKey;
                  return `<a href="${it.href}" class="flex items-center justify-between px-3.5 py-2.5 rounded-xl text-sm font-semibold transition ${isActive ? 'bg-[#25283B] text-white' : 'text-[#25283B]/80 hover:bg-[#AFC8FF]/20'}">
                    <span class="flex items-center gap-3"><span class="material-symbols-outlined text-lg">${it.icon}</span>${it.label}</span>
                    ${it.pill ? `<span class="px-2 py-0.5 rounded-full text-[10px] font-bold ${isActive ? 'bg-[#BCEBD8] text-[#25283B]' : 'bg-[#CBB8F2]/50 text-[#25283B]'}">${it.pill}</span>` : ''}
                  </a>`;
                })())}
          </nav>
        </div>
        ${footerUser ? `
          <div class="pt-4 border-t border-slate-100 mt-4 space-y-3">
            <div class="flex items-center gap-3">
              <div class="w-10 h-10 rounded-full bg-[#AFC8FF] text-[#25283B] flex items-center justify-center font-display font-extrabold">${window.MulaAPI.escapeHtml((footerUser.fullName || 'V')[0])}</div>
              <div class="min-w-0">
                <div class="text-sm font-bold text-[#25283B] truncate">${window.MulaAPI.escapeHtml(footerUser.fullName)}</div>
                <div class="text-xs text-[#777B8C] truncate">${window.MulaAPI.escapeHtml(footerUser.email)}</div>
              </div>
            </div>
            <button id="mula-logout-btn" class="w-full flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-red-50 text-red-700 font-semibold text-sm hover:bg-red-100 transition cursor-pointer">
              <span class="material-symbols-outlined text-lg">logout</span>Log Out
            </button>
          </div>` : ''}
      </aside>`;
    document.body.appendChild(overlay);

    const closeBtn = document.getElementById('mula-drawer-close');
    const backdrop = document.getElementById('mula-drawer-backdrop');
    const open = () => { overlay.classList.add('is-open'); overlay.setAttribute('aria-hidden', 'false'); };
    const close = () => { overlay.classList.remove('is-open'); overlay.setAttribute('aria-hidden', 'true'); };
    document.getElementById('mula-drawer-open')?.addEventListener('click', open);
    closeBtn?.addEventListener('click', close);
    backdrop?.addEventListener('click', close);
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && overlay.classList.contains('is-open')) close();
    });
    document.getElementById('mula-logout-btn')?.addEventListener('click', () => {
      window.MulaAPI.setCurrentUser(null);
      // Logout returns to the public Home page with public navigation
      window.MulaAPI.navigateTo(`${getBasePath()}/member1-discovery/index.html`);
    });
    return overlay;
  }

  // Public (guest) drawer — supplementary links; Home/Explore/Partner/Login/Sign Up live in the top bar
  const GUEST_DRAWER_ITEMS = (base) => [
    { key: 'rafiq', icon: 'neurology', label: 'RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'Demo' },
    { divider: true },
    { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Console', href: `${base}/member3-admin-ngo/admin-login.html` }
  ];

  // Volunteers use the dedicated Stitch drawer built inside renderVolunteerShell.
  const ADMIN_DRAWER_ITEMS = null; // Admin pages use a fixed sidebar only — no drawer per navigation spec


  function renderPublicHeader(activeKey = 'home') {
    const base = getBasePath();
    const user = window.MulaAPI ? window.MulaAPI.getCurrentUser() : null;
    const header = document.getElementById('mula-nav-root');
    if (!header) return;

    const navLink = (key, label, href) => {
      const active = activeKey === key ? 'bg-[#25283B] text-white' : 'text-[#25283B]/80 hover:bg-[#AFC8FF]/20';
      return `<a href="${href}" class="px-4 py-2 rounded-full text-sm font-semibold transition ${active}">${label}</a>`;
    };

    header.innerHTML = `
      <header class="sticky top-0 z-40 glass-card border-b border-white/70">
        <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-18 py-3 flex items-center justify-between gap-4">
          <div class="flex items-center gap-3">
            <button id="mula-drawer-open" type="button" class="w-10 h-10 rounded-xl bg-white/80 hover:bg-[#AFC8FF]/30 border border-slate-200/70 flex items-center justify-center text-[#25283B] transition cursor-pointer" aria-label="Open navigation menu">
              <span class="material-symbols-outlined">menu</span>
            </button>
            <a href="${base}/member1-discovery/index.html" class="flex items-center gap-3 group">
              ${MULA_LOGO_LIGHT}
              <div class="flex items-center gap-2">
                <span class="font-display font-extrabold text-xl tracking-tight text-[#25283B]">MULA</span>
                <span class="hidden sm:inline-block px-2.5 py-0.5 rounded-full text-[10px] font-bold tracking-wider bg-[#AFC8FF]/30 text-[#25283B]">AI + IMPACT</span>
              </div>
            </a>
          </div>
          <nav class="hidden md:flex items-center gap-1">
            ${navLink('home', 'Home', `${base}/member1-discovery/index.html`)}
            ${navLink('explore', 'Explore Programmes', `${base}/member1-discovery/explore.html`)}
            ${navLink('partner', 'Partner with MULA', `${base}/member3-admin-ngo/partner.html`)}
          </nav>
          <div class="flex items-center gap-2">
            ${user ? `
              <div class="relative" id="mula-notif-anchor">
                <button type="button" id="mula-notif-btn" class="relative w-10 h-10 rounded-full bg-white/80 hover:bg-[#AFC8FF]/30 border border-slate-200/70 flex items-center justify-center text-[#25283B] transition cursor-pointer" aria-label="Notifications">
                  <span class="material-symbols-outlined text-base">notifications</span>
                  <span id="mula-notif-badge" class="hidden absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-[#F3C5DB] text-[#7a2e4e] text-[10px] font-extrabold flex items-center justify-center ring-2 ring-white">0</span>
                </button>
                <div id="mula-notif-popout" class="absolute right-0 top-12 w-[380px] max-w-[92vw] bg-white rounded-3xl shadow-2xl border border-slate-100 z-[60] overflow-hidden notif-popout transition-all duration-300 origin-top-right">
                  <div class="p-5 pb-3 space-y-3">
                    <div class="flex items-center justify-between">
                      <div class="flex items-center gap-2">
                        <span class="font-display font-extrabold text-lg text-[#25283B]">Notifications</span>
                        <span id="notif-new-pill" class="hidden px-2.5 py-0.5 rounded-full bg-[#25283B] text-white text-[10px] font-extrabold">0 New</span>
                      </div>
                      <button type="button" id="notif-close-btn" class="w-8 h-8 rounded-full bg-slate-100 hover:bg-slate-200 flex items-center justify-center cursor-pointer"><span class="material-symbols-outlined text-sm">close</span></button>
                    </div>
                    <div class="flex items-center justify-between">
                      <div class="flex gap-1.5">
                        <button type="button" id="notif-tab-all" class="notif-tab px-3.5 py-1.5 rounded-full bg-[#F4F2FF] text-[#25283B] text-[11px] font-bold cursor-pointer">All (0)</button>
                        <button type="button" id="notif-tab-unread" class="notif-tab px-3.5 py-1.5 rounded-full text-[#777B8C] text-[11px] font-bold cursor-pointer hover:bg-slate-50">Unread (0)</button>
                      </div>
                      <button type="button" id="notif-mark-read" class="text-[11px] font-bold text-[#455E8E] hover:underline cursor-pointer">Mark all as read</button>
                    </div>
                  </div>
                  <div id="mula-notif-list" class="max-h-[420px] overflow-y-auto px-3 pb-3 space-y-2.5"></div>
                  <div class="px-5 py-3 border-t border-slate-100 flex items-center justify-between text-[10px] font-semibold text-[#777B8C] bg-[#FAFAFD]">
                    <span>Notifications synced in real time</span>
                    
                  </div>
              <a href="${base}/member1-discovery/registrations.html" class="hidden sm:inline-flex items-center gap-1.5 px-4 py-2 rounded-full bg-[#BCEBD8]/50 text-[#234e41] text-sm font-semibold hover:bg-[#BCEBD8] transition">
                <span class="material-symbols-outlined text-base">event_available</span>My Registrations
              </a>
              <a href="${base}/member2-account/profile.html" class="inline-flex items-center gap-2 px-4 py-2 rounded-full bg-[#25283B] text-white text-sm font-semibold shadow-sm hover:opacity-90 transition">
                <span class="material-symbols-outlined text-base">person</span>${window.MulaAPI.escapeHtml(user.fullName.split(' ')[0])}
              </a>
            ` : `
              <a href="${base}/member2-account/auth.html" class="px-4 py-2 rounded-full text-sm font-semibold text-[#25283B] hover:bg-[#AFC8FF]/20 transition">Log In</a>
              <a href="${base}/member2-account/auth.html?mode=signup" class="px-5 py-2.5 rounded-full bg-[#25283B] text-white text-sm font-semibold shadow-md hover:opacity-95 transition">Get Started</a>
            `}
          </div>
        </div>
      </header>`;

    const drawerUser = user ? {
      fullName: user.fullName,
      email: user.email
    } : null;
    // Guest drawer: supplementary links (the top bar carries the primary public nav)
    const drawerItems = GUEST_DRAWER_ITEMS(base);
    buildDrawer(activeKey, drawerItems, drawerUser);
    if (user) initNotificationPopout(user, base);
  }

  function renderVolunteerShell(activeKey = 'explore') {
    const base = getBasePath();
    const root = document.getElementById('mula-nav-root');
    if (!root) return;

    const user = (window.MulaAPI && window.MulaAPI.getCurrentUser()) || {
      userId: 'VOL-1001',
      fullName: 'Nicole Tan',
      email: 'nicole.tan@student.um.edu.my',
      badgeTitle: 'First Aid Certified',
      accountStatus: 'ACTIVE'
    };
    const active = (user.accountStatus || 'ACTIVE').toUpperCase() === 'ACTIVE';
    const suspended = (user.accountStatus || '').toUpperCase() === 'SUSPENDED';
    const totalHours = Number(user.totalHours) || 0;

    function impactTierLevel(hours) {
      if (hours >= 40) return 4;
      if (hours >= 24) return 3;
      if (hours >= 10) return 2;
      return 1;
    }
    function impactTierTitle(hours) {
      const lvl = impactTierLevel(hours);
      return lvl >= 4 ? 'Impact Tier: Impact Champion'
        : lvl === 3 ? 'Impact Tier: Youth Ambassador'
        : lvl === 2 ? 'Impact Tier: Community Contributor'
        : 'Impact Tier: Rising Volunteer';
    }

    root.innerHTML = `
      <header class="sticky top-0 z-40 glass-card border-b border-white/70 no-print">
        <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <div class="flex items-center gap-3">
            <button id="mula-drawer-open" type="button" class="w-10 h-10 rounded-xl bg-white/80 hover:bg-[#AFC8FF]/30 border border-slate-200/70 flex items-center justify-center text-[#25283B] transition cursor-pointer" aria-label="Open navigation menu">
              <span class="material-symbols-outlined">menu</span>
            </button>
            <a href="${base}/member1-discovery/index.html" class="flex items-center gap-2.5">
              ${MULA_LOGO_LIGHT}
              <div class="leading-tight">
                <span class="font-display font-extrabold text-lg text-[#25283B]">MULA</span>
                <span class="block text-[10px] font-semibold uppercase tracking-wider text-[#777B8C]">Volunteer Portal</span>
              </div>
            </a>
          </div>

          <div class="flex items-center gap-3">
            ${activeKey !== 'rafiq' ? `
            <a href="${base}/member1-discovery/rafiq.html" class="hidden sm:inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full bg-[#CBB8F2]/40 text-[#25283B] text-xs font-bold hover:bg-[#CBB8F2]/70 transition" title="Open RAFIQ AI assistant">
              <span class="material-symbols-outlined text-base">auto_awesome</span>
            </a>` : ''}
            <div class="relative" id="mula-notif-anchor">
              <button type="button" id="mula-notif-btn" class="relative w-10 h-10 rounded-full bg-white/80 hover:bg-[#AFC8FF]/30 border border-slate-200/70 flex items-center justify-center text-[#25283B] transition cursor-pointer" aria-label="Notifications">
                <span class="material-symbols-outlined text-base">notifications</span>
                <span id="mula-notif-badge" class="hidden absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-[#F3C5DB] text-[#7a2e4e] text-[10px] font-extrabold flex items-center justify-center ring-2 ring-white">0</span>
              </button>
              <div id="mula-notif-popout" class="absolute right-0 top-12 w-[380px] max-w-[92vw] bg-white rounded-3xl shadow-2xl border border-slate-100 z-[60] overflow-hidden notif-popout transition-all duration-300 origin-top-right">
                <div class="p-5 pb-3 space-y-3">
                  <div class="flex items-center justify-between">
                    <div class="flex items-center gap-2">
                      <span class="font-display font-extrabold text-lg text-[#25283B]">Notifications</span>
                      <span id="notif-new-pill" class="hidden px-2.5 py-0.5 rounded-full bg-[#25283B] text-white text-[10px] font-extrabold">0 New</span>
                    </div>
                    <button type="button" id="notif-close-btn" class="w-8 h-8 rounded-full bg-slate-100 hover:bg-slate-200 flex items-center justify-center cursor-pointer"><span class="material-symbols-outlined text-sm">close</span></button>
                  </div>
                  <div class="flex items-center justify-between">
                    <div class="flex gap-1.5">
                      <button type="button" id="notif-tab-all" class="notif-tab px-3.5 py-1.5 rounded-full bg-[#F4F2FF] text-[#25283B] text-[11px] font-bold cursor-pointer">All (0)</button>
                      <button type="button" id="notif-tab-unread" class="notif-tab px-3.5 py-1.5 rounded-full text-[#777B8C] text-[11px] font-bold cursor-pointer hover:bg-slate-50">Unread (0)</button>
                    </div>
                    <button type="button" id="notif-mark-read" class="text-[11px] font-bold text-[#455E8E] hover:underline cursor-pointer">Mark all as read</button>
                  </div>
                </div>
                <div id="mula-notif-list" class="max-h-[420px] overflow-y-auto px-3 pb-3 space-y-2.5"></div>
                <div class="px-5 py-3 border-t border-slate-100 flex items-center justify-between text-[10px] font-semibold text-[#777B8C] bg-[#FAFAFD]">
                  <span>Notifications synced in real time</span>
                  
                </div>
              </div>
            </div>
            ${active && activeKey !== 'registrations' ? `
            <a href="${base}/member1-discovery/registrations.html" class="hidden sm:inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full bg-[#BCEBD8]/60 text-[#234e41] text-xs font-bold hover:bg-[#BCEBD8] transition">
              <span class="material-symbols-outlined text-base">event_available</span>My Registrations
            </a>` : ''}
            <a href="${base}/member2-account/profile.html" class="flex items-center gap-2 pl-2 pr-3.5 py-1.5 rounded-full bg-[#25283B] text-white text-xs font-semibold">
              <span class="w-7 h-7 rounded-full bg-[#AFC8FF] text-[#25283B] flex items-center justify-center font-bold">${window.MulaAPI.escapeHtml((user.fullName || 'N')[0])}</span>
              <span class="hidden sm:inline">${window.MulaAPI.escapeHtml(user.fullName)}</span>
            </a>
          </div>
        </div>
      </header>

      <div id="mula-drawer-overlay" class="fixed inset-0 z-50 drawer-overlay no-print" aria-hidden="true">
        <div id="mula-drawer-backdrop" class="absolute inset-0 bg-[#25283B]/40 backdrop-blur-sm drawer-backdrop"></div>
        <aside id="mula-drawer-panel" class="relative w-72 max-w-[85vw] h-full bg-white shadow-[0_24px_48px_-8px_rgba(37,40,59,0.12)] flex flex-col drawer-panel">
          <div class="flex-1 flex flex-col min-h-0 p-4 overflow-y-auto">
            <div class="flex items-center justify-between pb-4 border-b border-slate-100">
              <span class="flex items-center gap-2.5">${MULA_LOGO_LIGHT}<span class="font-display font-extrabold text-lg tracking-tight text-[#25283B]">MULA Portal</span></span>
              <button id="mula-drawer-close" class="w-9 h-9 rounded-xl bg-slate-100 hover:bg-slate-200 flex items-center justify-center cursor-pointer" aria-label="Close navigation drawer"><span class="material-symbols-outlined">close</span></button>
            </div>

            <div class="text-[10px] font-bold text-[#777B8C] uppercase tracking-wider px-2 pt-5 pb-1">Main Navigation</div>
            <nav class="flex flex-col gap-0.5 mt-1">
              <a href="${base}/member2-account/dashboard.html" class="drawer-link flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'dashboard' || activeKey === 'home' || activeKey === 'overview' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="material-symbols-outlined text-[20px]">dashboard</span><span>Dashboard</span>
              </a>
              <a href="${base}/member1-discovery/rafiq.html" class="drawer-link flex items-center justify-between px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'rafiq' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="flex items-center gap-3"><span class="material-symbols-outlined text-[20px] text-[#665689]">auto_awesome</span><span>RAFIQ</span></span>
                <span class="px-2 py-0.5 rounded-full bg-[#CBB8F2]/40 text-[#4e3e70] text-[11px] font-bold">AI</span>
              </a>
              <a href="${base}/member1-discovery/explore.html" class="drawer-link flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'explore' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="material-symbols-outlined text-[20px]">explore</span><span>Explore Programmes</span>
              </a>
              <a href="${base}/member1-discovery/registrations.html" class="drawer-link flex items-center justify-between px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'registrations' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="flex items-center gap-3"><span class="material-symbols-outlined text-[20px]">event_available</span><span>My Registrations</span></span>
                <span id="mula-drawer-regcount" class="px-2 py-0.5 rounded-full bg-[#3B6758] text-white text-[11px] font-bold">0</span>
              </a>
              <a href="${base}/member2-account/notifications.html" class="drawer-link flex items-center justify-between px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'notifications' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="flex items-center gap-3 relative"><span class="material-symbols-outlined text-[20px]">notifications</span><span>Notifications</span><span class="absolute -top-0.5 left-5 w-2 h-2 rounded-full bg-red-500"></span></span>
              </a>
            </nav>

            <div class="text-[10px] font-bold text-[#777B8C] uppercase tracking-wider px-2 pt-5 pb-1">Account</div>
            <nav class="flex flex-col gap-0.5 mt-1">
              <a href="${base}/member2-account/profile.html" class="drawer-link flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'profile' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="material-symbols-outlined text-[20px]">account_circle</span><span>My Profile</span>
              </a>
              <a href="${base}/member2-account/settings.html" class="drawer-link flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-semibold transition ${activeKey === 'settings' ? 'bg-[#d8e2ff] text-[#2d4675] font-bold' : 'text-[#25283B] hover:bg-slate-100'}">
                <span class="material-symbols-outlined text-[20px]">settings</span><span>Settings</span>
              </a>
              ${suspended && !active ? `
              <a href="${base}/member2-account/suspended.html" class="drawer-link flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-semibold transition bg-red-50 text-red-700 font-bold">
                <span class="material-symbols-outlined text-[20px]">gavel</span><span>Suspension &amp; Appeal</span>
              </a>` : ''}
              <a href="${base}/member3-admin-ngo/admin-login.html" class="drawer-link flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-semibold transition text-[#25283B] hover:bg-slate-100">
                <span class="material-symbols-outlined text-[20px]">admin_panel_settings</span><span>Admin Console</span>
              </a>
            </nav>

            <div class="mt-5 p-3.5 rounded-2xl bg-[#BCEBD8]/60 border border-[#3B6758]/20 flex items-start gap-3">
              <span class="w-8 h-8 rounded-full bg-[#3B6758] text-white flex items-center justify-center shrink-0"><span class="material-symbols-outlined text-[16px]">volunteer_activism</span></span>
              <div class="leading-tight">
                <div class="text-[12px] font-bold text-[#234e41]">${suspended ? 'Impact Tier: On Hold' : impactTierTitle(totalHours)}</div>
                <div class="text-[11px] text-[#3B6758] font-medium mt-0.5">${suspended ? 'Hours pending reinstatement' : `Level ${impactTierLevel(totalHours)} · ${totalHours} Verified Hours`}</div>
              </div>
            </div>
          </div>

          <div class="border-t border-slate-100 p-4 flex items-center justify-between gap-2">
            <a href="${base}/member2-account/profile.html" class="flex items-center gap-3 min-w-0">
              <div class="w-8 h-8 rounded-full bg-[#455E8E] text-white flex items-center justify-center text-sm font-bold shrink-0">${window.MulaAPI.escapeHtml((user.fullName || 'V')[0])}</div>
              <div class="min-w-0">
                <div class="text-sm font-bold text-[#25283B] truncate">${window.MulaAPI.escapeHtml(user.fullName)}</div>
                <div class="text-[11px] text-[#777B8C] truncate">${window.MulaAPI.escapeHtml(user.email)}</div>
              </div>
            </a>
            <button id="mula-logout-btn" class="p-2.5 rounded-full hover:bg-red-50 hover:text-red-700 text-[#777B8C] transition cursor-pointer shrink-0" aria-label="Log Out" title="Log Out">
              <span class="material-symbols-outlined text-[20px]">logout</span>
            </button>
          </div>
        </aside>
      </div>`;

    const openBtn = document.getElementById('mula-drawer-open');
    const closeBtn = document.getElementById('mula-drawer-close');
    const backdrop = document.getElementById('mula-drawer-backdrop');
    const overlay = document.getElementById('mula-drawer-overlay');
    const logoutBtn = document.getElementById('mula-logout-btn');

    const openDrawer = () => {
      overlay.classList.add('is-open');
      overlay.setAttribute('aria-hidden', 'false');
    };
    const closeDrawer = () => {
      overlay.classList.remove('is-open');
      overlay.setAttribute('aria-hidden', 'true');
    };
    openBtn?.addEventListener('click', openDrawer);
    closeBtn?.addEventListener('click', closeDrawer);
    backdrop?.addEventListener('click', closeDrawer);
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && overlay.classList.contains('is-open')) closeDrawer();
    });

    logoutBtn?.addEventListener('click', () => {
      window.MulaAPI.setCurrentUser(null);
      // Logout returns to the public Home page with public navigation
      window.MulaAPI.navigateTo(`${base}/member1-discovery/index.html`);
    });

    // Live "My Registrations" count for the drawer badge (Stitch shows the enrolment count)
    if (window.MulaAPI && user.userId) {
      window.MulaAPI.request(`/registrations?userId=${encodeURIComponent(user.userId)}`)
        .then(regs => {
          const n = Array.isArray(regs)
            ? regs.filter(r => ['CONFIRMED', 'WAITLISTED'].includes(((r.registration || {}).status) || '')).length
            : 0;
          const badge = document.getElementById('mula-drawer-regcount');
          if (badge) badge.textContent = String(n);
        })
        .catch(() => { /* badge keeps 0 */ });
    }


    initNotificationPopout(user, base);
  }
function initNotificationPopout(user, base) {
// ===== Notification pop-out engine (live from volunteer registrations) =====
const NOTIF_READ_KEY = 'mula_notif_read_ids';
function getReadIds() {
  try { return JSON.parse(localStorage.getItem(NOTIF_READ_KEY) || '[]'); } catch { return []; }
}
function saveReadIds(ids) {
  localStorage.setItem(NOTIF_READ_KEY, JSON.stringify(ids));
}
function fmtDate(dstr) {
  const d = new Date((dstr || '') + 'T00:00:00');
  return isNaN(d) ? '' : d.toLocaleDateString('en-MY', { day: 'numeric', month: 'short', year: 'numeric' });
}
function daysUntil(dstr) {
  const t = new Date((dstr || '') + 'T07:30:00');
  return Math.ceil((t - new Date()) / 86400000);
}
async function buildNotifications(user) {
  const items = [];
  try {
    const regs = await window.MulaAPI.request(`/registrations?userId=${encodeURIComponent(user.userId)}`);
    for (const item of regs || []) {
      const r = item.registration;
      const p = item.programme;
      const days = p ? daysUntil(p.date) : 99;
      if (r.status === 'CONFIRMED') {
        const urgency = days <= 3 ? 'mint' : 'lavender';
        const tag = days <= 3 ? `Upcoming in ${Math.max(0, days)} Day${days === 1 ? '' : 's'}` : 'Registration Confirmed';
        items.push({
          id: `upcoming-${r.regId}`, icon: 'event_available', tone: urgency, tag,
          title: `${p?.title || r.programmeTitle}`,
          body: `You're confirmed for ${fmtDate(p?.date)} (${p?.timeRange || ''}). Open your Digital QR Pass before roll-call.`,
          href: `${base}/member1-discovery/registrations.html`,
          highlightProgramme: r.programmeId,
          time: p?.date || ''
        });
      } else if (r.status === 'CHECKED_IN') {
        items.push({
          id: `checkedin-${r.regId}`, icon: 'verified', tone: 'blue', tag: 'Checked In',
          title: `Checked in at ${r.programmeTitle}`,
          body: 'Attendance recorded. Submit your 2-hour post-event vibe check-in to update the NGO Trust Score.',
          href: `${base}/member1-discovery/registrations.html`,
          time: p?.date || ''
        });
      } else if (r.status === 'CANCELLED') {
        items.push({
          id: `cancelled-${r.regId}`, icon: 'event_busy', tone: 'pink', tag: 'Notice of Cancellation',
          title: `Registration cancelled: ${r.programmeTitle}`,
          body: 'Your slot was released cleanly with 0 strikes.',
          href: `${base}/member1-discovery/explore.html`,
          time: r.registeredAt?.slice(0, 10) || ''
        });
      } else if (r.status === 'NOT_CHECKED_IN') {
        items.push({
          id: `absent-${r.regId}`, icon: 'warning', tone: 'pink', tag: 'Absence Recorded',
          title: `Absence recorded: ${r.programmeTitle}`,
          body: 'You were marked absent after the event closed. Submit an appeal if this was an excused absence.',
          href: `${base}/member2-account/suspended.html`,
          time: p?.date || ''
        });
      }
    }
    // Rate reminder for attended programmes the user hasn't rated yet
    for (const item of regs || []) {
      const r = item.registration;
      if (r.status !== 'CHECKED_IN') continue;
      items.push({
        id: `rate-${r.regId}`, icon: 'star', tone: 'lavender', tag: 'Reminder to Rate',
        title: `Rate your experience: ${r.programmeTitle}`,
        body: 'Your 2-hour vibe check-in window is open — rate the programme to update the NGO Trust Score.',
        href: `${base}/member1-discovery/registrations.html`,
        time: ''
      });
    }
    if (user.accountStatus === 'FLAGGED' || user.accountStatus === 'SUSPENDED') {
      items.unshift({
        id: `gov-${user.userId}`, icon: 'gavel', tone: 'pink', tag: 'Governance Alert',
        title: `Account ${user.accountStatus} — action required`,
        body: 'Your account reached the 3-strike governance threshold. Submit an appeal to the Admin desk.',
        href: `${base}/member2-account/suspended.html`,
        time: ''
      });
    }
  } catch (e) {
    items.push({ id: 'offline', icon: 'cloud_off', tone: 'grey', tag: 'Offline',
      title: 'Backend unreachable', body: 'Notifications will sync when the server is back.', href: '#', time: '' });
  }
  return items;
}
    let notifOpen = false;
    function openNotifPopout() {
      notifOpen = true;
      document.getElementById('mula-notif-popout').classList.add('is-open');
      renderNotifList();
      buildNotifications(user)
        .then(items => { notifItems = items; renderNotifList(); })
        .catch(err => window.MulaAPI.showToast('Could not load notifications: ' + err.message, 'error'));
    }
    function closeNotifPopout() {
      notifOpen = false;
      document.getElementById('mula-notif-popout').classList.remove('is-open');
    }
    window.openNotifPopout = openNotifPopout;
    window.closeNotifPopout = closeNotifPopout;
const TONE_STYLES = {
  mint: 'bg-[#BCEBD8]/50 text-[#234e41]', blue: 'bg-[#AFC8FF]/60 text-[#25283B]',
  lavender: 'bg-[#CBB8F2]/50 text-[#25283B]', pink: 'bg-[#F3C5DB]/60 text-[#7a2e4e]',
  grey: 'bg-slate-100 text-slate-500'
};
let notifItems = [];
let notifFilter = 'ALL';
function renderNotifList() {
  const list = document.getElementById('mula-notif-list');
  const readIds = getReadIds();
  const rows = notifFilter === 'UNREAD' ? notifItems.filter(n => !readIds.includes(n.id)) : notifItems;
  document.getElementById('notif-tab-all').textContent = `All (${notifItems.length})`;
  const unreadCount = notifItems.filter(n => !readIds.includes(n.id)).length;
  document.getElementById('notif-tab-unread').textContent = `Unread (${unreadCount})`;
  const newPill = document.getElementById('notif-new-pill');
  newPill.classList.toggle('hidden', unreadCount === 0);
  newPill.textContent = `${unreadCount} New`;
  const badge = document.getElementById('mula-notif-badge');
  badge.classList.toggle('hidden', unreadCount === 0);
  badge.textContent = unreadCount;
  if (rows.length === 0) {
    list.innerHTML = '<div class="p-6 text-center text-xs text-[#777B8C]">No notifications here.</div>';
    return;
  }
  list.innerHTML = rows.map(n => {
    const unread = !readIds.includes(n.id);
    const tone = TONE_STYLES[n.tone] || TONE_STYLES.grey;
    const unclickable = n.tone === 'blue' || n.tone === 'pink';
    const highlight = n.highlightProgramme ? '?highlight=' + encodeURIComponent(n.highlightProgramme) : '';
    const href = n.href + highlight;
    const open = unclickable
      ? `<div data-notif-id="${n.id}" class="notif-item notif-static flex items-start gap-3 p-3.5 rounded-2xl bg-[#FAFAFD] border border-slate-100 space-y-0.5 cursor-default">`
      : `<a href="${href}" data-notif-id="${n.id}" class="notif-item flex items-start gap-3 p-3.5 rounded-2xl bg-[#FAFAFD] border border-slate-100 hover:bg-white hover:shadow-sm transition space-y-0.5 cursor-pointer">`;
    return `
      ${open}
        <span class="w-9 h-9 rounded-full ${tone} flex items-center justify-center shrink-0"><span class="material-symbols-outlined text-base">${n.icon}</span></span>
        <div class="min-w-0 flex-1">
          <div class="text-[10px] font-extrabold ${unread ? 'text-[#455E8E]' : 'text-[#777B8C]'}">${n.tag}</div>
          <div class="text-xs font-extrabold text-[#25283B] leading-snug">${window.MulaAPI.escapeHtml(n.title)}</div>
          <div class="text-[11px] text-[#777B8C] leading-snug">${window.MulaAPI.escapeHtml(n.body)}</div>
          ${n.time ? `<div class="text-[10px] text-[#777B8C] pt-1">${window.MulaAPI.escapeHtml(n.time)}</div>` : ''}
        </div>
        ${unread ? '<span class="w-2 h-2 rounded-full bg-[#455E8E] mt-1.5 shrink-0"></span>' : ''}
      ${unclickable ? '</div>' : '</a>'}`;
  }).join('');
  list.querySelectorAll('.notif-item:not(.notif-static)').forEach(a => {
    a.addEventListener('click', () => {
      const ids = getReadIds();
      if (!ids.includes(a.dataset.notifId)) { ids.push(a.dataset.notifId); saveReadIds(ids); }
      renderNotifList();
    });
  });
}
  document.getElementById('mula-notif-btn').addEventListener('click', async (e) => {
    e.stopPropagation();
    const pop = document.getElementById('mula-notif-popout');
    if (pop.classList.contains('is-open')) { closeNotifPopout(); return; }
    openNotifPopout();
  });
  document.getElementById('notif-close-btn').addEventListener('click', closeNotifPopout);
  document.addEventListener('click', (e) => {
    const anchor = document.getElementById('mula-notif-anchor');
    if (anchor && !anchor.contains(e.target)) closeNotifPopout();
  });
}
  function renderAdminShell(activeKey = 'proposals', pageTitle = 'Programme Proposals') {
    const base = getBasePath();
    const root = document.getElementById('mula-admin-nav');
    if (!root) return;
    const admin = (window.MulaAPI && window.MulaAPI.getActiveAdmin()) || {
      fullName: 'Sarah Chen',
      adminTitle: 'Super Admin'
    };

    const initials = (admin.fullName || 'SC')
      .split(' ')
      .filter(Boolean)
      .map(w => w[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();

    // Ensure parent flex container stacks topbar above page content cleanly
    if (root.parentElement && root.parentElement.classList.contains('lg:flex-row')) {
      root.parentElement.classList.remove('lg:flex-row');
    }
    root.className = 'w-full shrink-0';

    const todayLabel = new Date().toLocaleDateString('en-GB', {
      weekday: 'long',
      day: 'numeric',
      month: 'short',
      year: 'numeric'
    });

    const isProgGroupActive = activeKey === 'proposals' || activeKey === 'published';

    root.innerHTML = `
      <!-- Top Admin Bar (matching Programme Proposals design) -->
      <header class="sticky top-0 z-40 w-full bg-white/95 backdrop-blur-md border-b border-slate-200/80 px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-3">
        <div class="flex items-center gap-3">
          <button id="mula-admin-menu-btn" type="button" class="w-9 h-9 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 flex items-center justify-center text-[#25283B] cursor-pointer" aria-label="Open admin navigation">
            <span class="material-symbols-outlined text-[20px]">menu</span>
          </button>
          <a href="${base}/member3-admin-ngo/admin-proposals.html" class="flex items-center gap-2.5">
            ${MULA_LOGO_DARK}
            <span class="font-display font-extrabold text-base tracking-tight text-[#25283B]">MULA</span>
            <span class="px-2 py-0.5 rounded-full bg-[#E3D8FD] text-[#665689] text-[10px] font-extrabold tracking-wider uppercase">ADMIN</span>
          </a>
        </div>

        <div class="hidden md:flex items-center gap-2.5">
          <div class="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border border-slate-200 bg-slate-50/70 text-xs font-medium text-[#4A4E62]">
            <span class="material-symbols-outlined text-[15px] text-[#777B8C]">calendar_today</span>
            <span>${todayLabel}</span>
          </div>
          <div class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-[#E5F7EF] border border-[#BCEBD8] text-xs font-semibold text-[#236B4E]">
            <span class="w-2 h-2 rounded-full bg-[#22A06B]"></span>
            <span id="mula-admin-engine-pill">Live System • Java Engine</span>
          </div>
        </div>

        <div class="flex items-center gap-2.5">
          <div class="relative" id="mula-admin-notif-wrap">
            <button id="mula-admin-notif-btn" type="button" class="relative w-9 h-9 rounded-full border border-slate-200 bg-white hover:bg-slate-50 flex items-center justify-center text-[#4A4E62] cursor-pointer" aria-label="Pending review notifications">
              <span class="material-symbols-outlined text-[19px]">notifications</span>
              <span id="mula-admin-notif-badge" class="hidden absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-[#DC2626] text-white text-[10px] font-bold flex items-center justify-center">0</span>
            </button>
            <div id="mula-admin-notif-menu" class="hidden absolute right-0 mt-2 w-80 bg-white rounded-2xl border border-slate-200 shadow-xl p-3 z-50">
              <div class="flex items-center justify-between px-2 py-1.5 border-b border-slate-100">
                <span class="font-display font-bold text-xs text-[#25283B]">Pending Vetting Alerts</span>
                <a href="${base}/member3-admin-ngo/admin-proposals.html?status=PENDING" class="text-[11px] font-semibold text-[#455E8E] hover:underline">View Pending</a>
              </div>
              <div id="mula-admin-notif-list" class="mt-2 space-y-1.5 max-h-60 overflow-y-auto text-xs text-[#777B8C]">
                <div class="px-2 py-3 text-center">Loading alerts...</div>
              </div>
            </div>
          </div>

          <div class="relative" id="mula-admin-profile-wrap">
            <button id="mula-admin-profile-btn" type="button" class="w-9 h-9 rounded-full bg-[#25283B] text-white font-display font-bold text-xs flex items-center justify-center cursor-pointer hover:opacity-90" aria-label="Admin account menu">
              ${window.MulaAPI ? window.MulaAPI.escapeHtml(initials) : 'SC'}
            </button>
            <div id="mula-admin-profile-menu" class="hidden absolute right-0 mt-2 w-60 bg-white rounded-2xl border border-slate-200 shadow-xl p-2 z-50">
              <div class="px-3 py-2 border-b border-slate-100">
                <div class="text-xs font-bold text-[#25283B]">${window.MulaAPI ? window.MulaAPI.escapeHtml(admin.fullName) : 'Sarah Chen'}</div>
                <div class="text-[11px] text-[#777B8C] flex items-center gap-1 mt-0.5">
                  <span class="material-symbols-outlined text-[13px] text-[#3B6758]">verified_user</span>
                  <span>${window.MulaAPI ? window.MulaAPI.escapeHtml(admin.adminTitle || 'Super Admin') : 'Super Admin'}</span>
                </div>
              </div>
              <div class="py-1 space-y-0.5 text-xs">
                <a href="${base}/member3-admin-ngo/partner.html" class="flex items-center gap-2.5 px-3 py-2 rounded-xl text-[#4A4E62] hover:bg-slate-50 font-medium">
                  <span class="material-symbols-outlined text-[16px]">handshake</span>NGO Partner Portal
                </a>
                <a href="${base}/member1-discovery/index.html" class="flex items-center gap-2.5 px-3 py-2 rounded-xl text-[#4A4E62] hover:bg-slate-50 font-medium">
                  <span class="material-symbols-outlined text-[16px]">public</span>Public Volunteer Site
                </a>
              </div>
              <div class="pt-1 border-t border-slate-100">
                <button id="mula-admin-logout" type="button" class="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold text-red-600 hover:bg-red-50 cursor-pointer">
                  <span class="material-symbols-outlined text-[16px]">logout</span>Log Out
                </button>
              </div>
            </div>
          </div>
        </div>
      </header>

      <!-- Admin Slide-Out Navigation Drawer (Picture 1 layout, without Overview) -->
      <div id="mula-admin-drawer-overlay" class="fixed inset-0 z-[70] drawer-overlay" aria-hidden="true">
        <div id="mula-admin-drawer-backdrop" class="absolute inset-0 bg-[#25283B]/30 backdrop-blur-[2px] drawer-backdrop"></div>
        <aside id="mula-admin-drawer-panel" class="relative w-[310px] max-w-[88vw] h-full bg-white shadow-2xl border-r border-slate-100 flex flex-col justify-between p-5 overflow-y-auto drawer-panel" role="dialog" aria-label="Admin navigation">
          <div>
            <!-- Drawer Brand Header -->
            <div class="flex items-center justify-between pb-4 border-b border-slate-100">
              <div class="flex items-center gap-3">
                <div class="shrink-0">${MULA_LOGO_DARK}</div>
                <div>
                  <div class="flex items-center gap-2">
                    <span class="font-display font-extrabold text-lg leading-none text-[#25283B]">MULA</span>
                    <span class="px-2.5 py-0.5 rounded-full bg-[#DED2FB] text-[#665689] text-[10px] font-extrabold tracking-wider uppercase">ADMIN</span>
                  </div>
                  <div class="text-xs text-[#777B8C] font-medium mt-0.5">AI Volunteer Suite</div>
                </div>
              </div>
              <button id="mula-admin-drawer-close" type="button" class="w-8 h-8 rounded-lg text-[#777B8C] hover:text-[#25283B] hover:bg-slate-100 flex items-center justify-center cursor-pointer" aria-label="Close navigation">
                <span class="material-symbols-outlined text-[20px]">close</span>
              </button>
            </div>

            <!-- Navigation Links (NO Overview button; Programme Management + sub-items) -->
            <nav class="mt-5 space-y-1.5">
              <!-- Programme Management Accordion -->
              <div>
                <button id="mula-admin-prog-toggle" type="button" aria-expanded="true" class="w-full flex items-center justify-between px-3.5 py-2.5 rounded-2xl text-[15px] font-semibold transition cursor-pointer ${isProgGroupActive ? 'text-[#25283B] bg-slate-50/90' : 'text-[#3A3E52] hover:bg-slate-50'}">
                  <span class="flex items-center gap-3">
                    <span class="material-symbols-outlined text-[20px] text-[#4A4E62]">campaign</span>
                    <span>Programme Management</span>
                  </span>
                  <span id="mula-admin-prog-chevron" class="material-symbols-outlined text-[18px] text-[#777B8C] transition-transform">expand_less</span>
                </button>
                <div id="mula-admin-prog-submenu" class="mt-1.5 ml-5 pl-4 border-l border-slate-200 space-y-1">
                  <a href="${base}/member3-admin-ngo/admin-proposals.html" class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl text-[14px] transition ${activeKey === 'proposals' ? 'bg-[#F3EEFF] text-[#25283B] font-semibold' : 'text-[#4A4E62] hover:bg-slate-50 font-medium'}">
                    <span class="flex items-center gap-2.5">
                      <span class="w-1.5 h-1.5 rounded-full bg-[#665689] shrink-0"></span>
                      <span>Programme Proposals</span>
                    </span>
                    <span id="admin-nav-proposals-count" class="px-2.5 py-0.5 rounded-full bg-[#E8DDFD] text-[#665689] text-xs font-bold leading-tight">–</span>
                  </a>
                  <a href="${base}/member3-admin-ngo/admin-proposals.html?view=published" class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl text-[14px] transition ${activeKey === 'published' ? 'bg-[#EEF4FF] text-[#25283B] font-semibold' : 'text-[#4A4E62] hover:bg-slate-50 font-medium'}">
                    <span class="flex items-center gap-2.5">
                      <span class="w-1.5 h-1.5 rounded-full bg-[#455E8E] shrink-0"></span>
                      <span>Published Programmes</span>
                    </span>
                    <span id="admin-nav-published-count" class="px-2.5 py-0.5 rounded-full bg-[#DCE8FF] text-[#455E8E] text-xs font-bold leading-tight">–</span>
                  </a>
                </div>
              </div>

              <a href="${base}/member3-admin-ngo/admin-logistics.html" class="flex items-center gap-3 px-3.5 py-2.5 rounded-2xl text-[15px] transition ${activeKey === 'logistics' ? 'bg-[#BCEBD8]/70 text-[#234e41] font-semibold' : 'text-[#3A3E52] hover:bg-slate-50 font-semibold'}">
                <span class="material-symbols-outlined text-[20px] ${activeKey === 'logistics' ? 'text-[#234e41]' : 'text-[#4A4E62]'}">how_to_reg</span>
                <span>Registration Management</span>
              </a>

              <a href="${base}/member3-admin-ngo/admin-organisations.html" class="flex items-center gap-3 px-3.5 py-2.5 rounded-2xl text-[15px] transition ${activeKey === 'organisations' ? 'bg-[#BCEBD8]/70 text-[#234e41] font-semibold' : 'text-[#3A3E52] hover:bg-slate-50 font-semibold'}">
                <span class="material-symbols-outlined text-[20px] ${activeKey === 'organisations' ? 'text-[#234e41]' : 'text-[#4A4E62]'}">apartment</span>
                <span>Organisation Management</span>
              </a>

              <a href="${base}/member3-admin-ngo/admin-volunteer-management.html" class="flex items-center gap-3 px-3.5 py-2.5 rounded-2xl text-[15px] transition ${activeKey === 'governance' ? 'bg-[#BCEBD8]/70 text-[#234e41] font-semibold' : 'text-[#3A3E52] hover:bg-slate-50 font-semibold'}">
                <span class="material-symbols-outlined text-[20px] ${activeKey === 'governance' ? 'text-[#234e41]' : 'text-[#4A4E62]'}">groups</span>
                <span>Volunteer Management</span>
              </a>
            </nav>
          </div>
        </aside>
      </div>`;

    const drawerOverlay = document.getElementById('mula-admin-drawer-overlay');
    const openAdminDrawer = () => {
      if (!drawerOverlay) return;
      drawerOverlay.classList.add('is-open');
      drawerOverlay.setAttribute('aria-hidden', 'false');
    };
    const closeAdminDrawer = () => {
      if (!drawerOverlay) return;
      drawerOverlay.classList.remove('is-open');
      drawerOverlay.setAttribute('aria-hidden', 'true');
    };

    document.getElementById('mula-admin-menu-btn')?.addEventListener('click', openAdminDrawer);
    document.getElementById('mula-admin-drawer-close')?.addEventListener('click', closeAdminDrawer);
    document.getElementById('mula-admin-drawer-backdrop')?.addEventListener('click', closeAdminDrawer);

    const progToggle = document.getElementById('mula-admin-prog-toggle');
    const progSub = document.getElementById('mula-admin-prog-submenu');
    const progChev = document.getElementById('mula-admin-prog-chevron');
    progToggle?.addEventListener('click', () => {
      if (!progSub) return;
      const hidden = progSub.classList.toggle('hidden');
      progToggle.setAttribute('aria-expanded', hidden ? 'false' : 'true');
      if (progChev) progChev.style.transform = hidden ? 'rotate(180deg)' : 'rotate(0deg)';
    });

    const notifBtn = document.getElementById('mula-admin-notif-btn');
    const notifMenu = document.getElementById('mula-admin-notif-menu');
    const profileBtn = document.getElementById('mula-admin-profile-btn');
    const profileMenu = document.getElementById('mula-admin-profile-menu');

    notifBtn?.addEventListener('click', (e) => {
      e.stopPropagation();
      profileMenu?.classList.add('hidden');
      notifMenu?.classList.toggle('hidden');
    });
    profileBtn?.addEventListener('click', (e) => {
      e.stopPropagation();
      notifMenu?.classList.add('hidden');
      profileMenu?.classList.toggle('hidden');
    });
    document.addEventListener('click', (e) => {
      const nw = document.getElementById('mula-admin-notif-wrap');
      const pw = document.getElementById('mula-admin-profile-wrap');
      if (nw && !nw.contains(e.target)) notifMenu?.classList.add('hidden');
      if (pw && !pw.contains(e.target)) profileMenu?.classList.add('hidden');
    });
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        closeAdminDrawer();
        notifMenu?.classList.add('hidden');
        profileMenu?.classList.add('hidden');
      }
    });

    document.getElementById('mula-admin-logout')?.addEventListener('click', async () => {
      // Invalidate the server-side session (cookie cleared by the backend), then local state
      try { await window.MulaAPI.request('/admin/logout', { method: 'POST', body: '{}' }); } catch { /* already invalid */ }
      window.MulaAPI.setActiveAdmin(null);
      window.MulaAPI.navigateTo(`${base}/member3-admin-ngo/admin-login.html`);
    });

    const titleEl = document.getElementById('mula-admin-page-title');
    if (titleEl && pageTitle) titleEl.textContent = pageTitle;

    // Populate live sidebar counts & alert popover from Java backend
    if (window.MulaAPI) {
      window.MulaAPI.request('/admin/overview').then((ov) => {
        const propEl = document.getElementById('admin-nav-proposals-count');
        const pubEl = document.getElementById('admin-nav-published-count');
        const badgeEl = document.getElementById('mula-admin-notif-badge');
        if (propEl && ov.pendingProposals !== undefined) propEl.textContent = ov.pendingProposals;
        if (pubEl && ov.publishedProgrammes !== undefined) pubEl.textContent = ov.publishedProgrammes;
        if (badgeEl && ov.pendingProposals > 0) {
          badgeEl.textContent = ov.pendingProposals;
          badgeEl.classList.remove('hidden');
        }
      }).catch(() => {});

      window.MulaAPI.request('/admin/proposals').then((props) => {
        const listEl = document.getElementById('mula-admin-notif-list');
        if (!listEl || !Array.isArray(props)) return;
        const pending = props.filter(p => p.status === 'PENDING' || p.status === 'REVISION_REQUESTED');
        if (!pending.length) {
          listEl.innerHTML = '<div class="px-2 py-3 text-center text-[#777B8C]">All proposals reviewed.</div>';
          return;
        }
        listEl.innerHTML = pending.slice(0, 5).map(p => `
          <a href="${base}/member3-admin-ngo/admin-proposal-review.html?id=${encodeURIComponent(p.proposalId)}" class="block p-2 rounded-xl hover:bg-slate-50 transition">
            <div class="font-semibold text-[#25283B] truncate">${window.MulaAPI.escapeHtml(p.title)}</div>
            <div class="text-[11px] text-[#777B8C]">${window.MulaAPI.escapeHtml(p.ngoName)} • ${p.status === 'PENDING' ? 'Pending Review' : 'Revision Requested'}</div>
          </a>`).join('');
      }).catch(() => {});
    }
  }

  // ===== Pending booking intent: preserve guest's selected programme across login/signup =====
  function setPendingProgramme(programmeId) {
    try { localStorage.setItem('mula_pending_programme', programmeId || ''); } catch {}
  }
  function getPendingProgramme() {
    try { return localStorage.getItem('mula_pending_programme') || ''; } catch { return ''; }
  }
  function clearPendingProgramme() {
    try { localStorage.removeItem('mula_pending_programme'); } catch {}
  }

  /**
   * Status-aware redirect for authenticated-only pages (e.g. the login page).
   * Resolves the destination from the backend-provided dashboardRoute, which is
   * computed server-side from account status (suspended → suspended.html,
   * onboarding incomplete → onboarding.html, active → dashboard.html).
   * Returns true when a redirect was issued, false when the user is a guest.
   */
  function redirectIfAuthenticated() {
    const user = window.MulaAPI ? window.MulaAPI.getCurrentUser() : null;
    if (!user || !user.userId) return false;
    window.MulaAPI.refreshCurrentUser().then(fresh => {
      if (!fresh) return false;
      const route = fresh.dashboardRoute || '/member2-account/dashboard.html';
      window.MulaAPI.navigateTo('..' + route);
      return true;
    }).catch(() => false);
    return true;
  }

  /**
   * Admin session pre-check for protected admin pages. Calls GET /api/admin/session
   * (authoritative server-side session via HttpOnly cookie) and redirects to
   * admin-login.html when no valid session exists — before protected content renders.
   * Returns the verified Admin object, or null after triggering the redirect.
   */
  async function requireAdminSession() {
    try {
      const admin = await window.MulaAPI.request('/admin/session');
      if (admin && admin.userId) {
        // Keep the display cache in sync with the trusted server session
        window.MulaAPI.setActiveAdmin(admin);
        return admin;
      }
    } catch (err) {
      if (err && typeof err.message === 'string' && err.message.indexOf('redirect') === -1) {
        // fallthrough to redirect below
      }
    }
    window.MulaAPI.setActiveAdmin(null);
    const base = getBasePath();
    window.MulaAPI.navigateTo(`${base}/member3-admin-ngo/admin-login.html`);
    return null;
  }

  window.MulaNav = {
    MULA_LOGO_LIGHT,
    MULA_LOGO_DARK,
    renderPublicHeader,
    renderVolunteerShell,
    renderAdminShell,
    redirectIfAuthenticated,
    requireAdminSession,
    setPendingProgramme,
    getPendingProgramme,
    clearPendingProgramme
  };
})();
