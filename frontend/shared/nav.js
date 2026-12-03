/**
 * Shared Stitch-aligned Navigation Shells (Public, Volunteer Sliding Drawer, Admin Command Suite).
 */
(function () {
  const MULA_LOGO_MARK = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 60 60" class="w-9 h-9 shrink-0">
      <defs>
        <linearGradient id="mulaLogoGrad" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#AFC8FF"/>
          <stop offset="50%" stop-color="#CBB8F2"/>
          <stop offset="100%" stop-color="#BCEBD8"/>
        </linearGradient>
      </defs>
      <rect width="60" height="60" rx="16" fill="#25283B"/>
      <path d="M18 42V24L30 35L42 24V42" stroke="url(#mulaLogoGrad)" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
      <circle cx="30" cy="20" r="3" fill="#BCEBD8"/>
      <circle cx="18" cy="42" r="2.5" fill="#AFC8FF"/>
      <circle cx="42" cy="42" r="2.5" fill="#F3C5DB"/>
    </svg>`;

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
            <div class="flex items-center gap-2.5">${MULA_LOGO_MARK}<span class="font-display font-extrabold text-xl text-[#25283B]">MULA</span></div>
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
      window.MulaAPI.navigateTo(`${getBasePath()}/member2-account/auth.html`);
    });
    return overlay;
  }

  const GUEST_DRAWER_ITEMS = (base) => [
    // De-duplication rule: Home / Explore / Partner / Log In / Get Started live in the top bar only
    { key: 'rafiq', icon: 'neurology', label: 'RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'Demo' },
    { divider: true },
    { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Console', href: `${base}/member3-admin-ngo/admin-login.html` }
  ];

  const PUBLIC_DRAWER_ITEMS = (base) => [
    // Logged-in volunteer sidebar — de-duplicated against the top bar
    // (Home / Explore / Partner live in the top bar; My Passes pill covers quick access)
    { key: 'home', icon: 'home', label: 'Home', href: `${base}/member1-discovery/index.html` },
    { key: 'rafiq', icon: 'neurology', label: 'RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'AI Active' },
    { key: 'registrations', icon: 'event_available', label: 'My Registrations', href: `${base}/member1-discovery/registrations.html` },
    { key: 'notifications', icon: 'notifications', label: 'Notifications', href: `${base}/member2-account/notifications.html` },
    { divider: true },
    { key: 'profile', icon: 'person', label: 'My Profile', href: `${base}/member2-account/profile.html` },
    { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` },
    { key: 'suspended', icon: 'gavel', label: 'Discipline & Appeal Portal', href: `${base}/member2-account/suspended.html` },
    { key: 'partner', icon: 'handshake', label: 'NGO Partner Portal', href: `${base}/member3-admin-ngo/partner.html` },
    { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Console', href: `${base}/member3-admin-ngo/admin-login.html` }
  ];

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
              ${MULA_LOGO_MARK}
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
                <div id="mula-notif-popout" class="hidden absolute right-0 top-12 w-[380px] max-w-[92vw] bg-white rounded-3xl shadow-2xl border border-slate-100 z-[60] overflow-hidden">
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
                    <a href="${base}/member2-account/notifications.html" class="font-bold text-[#455E8E] hover:underline">Notification Settings</a>
                  </div>
                </div>
              </div>
              <a href="${base}/member1-discovery/registrations.html" class="hidden sm:inline-flex items-center gap-1.5 px-4 py-2 rounded-full bg-[#BCEBD8]/50 text-[#234e41] text-sm font-semibold hover:bg-[#BCEBD8] transition">
                <span class="material-symbols-outlined text-base">qr_code_2</span>My Passes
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
    // Guest vs Volunteer drawer links (role-adaptive)
    const drawerItems = user ? PUBLIC_DRAWER_ITEMS(base) : GUEST_DRAWER_ITEMS(base);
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

    const items = [
      { key: 'home', icon: 'home', label: 'Home', href: `${base}/member1-discovery/index.html` },
      { key: 'rafiq', icon: 'neurology', label: 'RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'AI Active' },
      { key: 'registrations', icon: 'event_available', label: 'My Registrations', href: `${base}/member1-discovery/registrations.html` },
      { key: 'notifications', icon: 'notifications', label: 'Notifications', href: `${base}/member2-account/notifications.html` },
      { divider: true },
      { key: 'profile', icon: 'person', label: 'My Profile', href: `${base}/member2-account/profile.html` },
      { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` },
      { key: 'suspended', icon: 'gavel', label: 'Discipline & Appeal Portal', href: `${base}/member2-account/suspended.html` },
      { key: 'partner', icon: 'handshake', label: 'NGO Partner Portal', href: `${base}/member3-admin-ngo/partner.html` }
    ];

    root.innerHTML = `
      <header class="sticky top-0 z-40 glass-card border-b border-white/70 no-print">
        <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <div class="flex items-center gap-3">
            <button id="mula-drawer-open" type="button" class="w-10 h-10 rounded-xl bg-white/80 hover:bg-[#AFC8FF]/30 border border-slate-200/70 flex items-center justify-center text-[#25283B] transition cursor-pointer" aria-label="Open navigation menu">
              <span class="material-symbols-outlined">menu</span>
            </button>
            <a href="${base}/member1-discovery/index.html" class="flex items-center gap-2.5">
              ${MULA_LOGO_MARK}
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
              <div id="mula-notif-popout" class="hidden absolute right-0 top-12 w-[380px] max-w-[92vw] bg-white rounded-3xl shadow-2xl border border-slate-100 z-[60] overflow-hidden">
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
                  <a href="${base}/member2-account/notifications.html" class="font-bold text-[#455E8E] hover:underline">Notification Settings</a>
                </div>
              </div>
            </div>
            ${activeKey !== 'registrations' ? `
            <a href="${base}/member1-discovery/registrations.html" class="hidden sm:inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full bg-[#BCEBD8]/60 text-[#234e41] text-xs font-bold hover:bg-[#BCEBD8] transition">
              <span class="material-symbols-outlined text-base">qr_code_2</span>My Passes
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
        <aside id="mula-drawer-panel" class="relative w-80 max-w-[85vw] h-full bg-white shadow-2xl flex flex-col justify-between p-5 overflow-y-auto drawer-panel">
          <div>
            <div class="flex items-center justify-between pb-4 border-b border-slate-100">
              <div class="flex items-center gap-2.5">${MULA_LOGO_MARK}<span class="font-display font-extrabold text-xl text-[#25283B]">MULA</span></div>
              <button id="mula-drawer-close" class="w-9 h-9 rounded-xl bg-slate-100 hover:bg-slate-200 flex items-center justify-center cursor-pointer"><span class="material-symbols-outlined">close</span></button>
            </div>
            <div class="mt-4 p-3.5 rounded-2xl bg-[#F4F2FF] border border-[#AFC8FF]/30">
              <div class="text-sm font-bold text-[#25283B]">${window.MulaAPI.escapeHtml(user.fullName)}</div>
              <div class="text-xs text-[#777B8C] truncate">${window.MulaAPI.escapeHtml(user.email)}</div>
              <span class="inline-block mt-2 px-2.5 py-0.5 rounded-full text-[11px] font-bold ${user.accountStatus === 'SUSPENDED' ? 'bg-red-100 text-red-700' : user.accountStatus === 'FLAGGED' ? 'bg-amber-100 text-amber-800' : 'bg-[#BCEBD8] text-[#234e41]'}">${window.MulaAPI.escapeHtml(user.accountStatus)} • ${window.MulaAPI.escapeHtml(user.badgeTitle || 'Volunteer')}</span>
            </div>
            <nav class="mt-4 space-y-1">
              ${items.map(it => {
                if (it.divider) return '<div class="my-3 border-t border-slate-200/80"></div>';
                const isActive = it.key === activeKey;
                return `<a href="${it.href}" class="flex items-center justify-between px-3.5 py-2.5 rounded-xl text-sm font-semibold transition ${isActive ? 'bg-[#25283B] text-white' : 'text-[#25283B]/80 hover:bg-[#AFC8FF]/20'}">
                  <span class="flex items-center gap-3"><span class="material-symbols-outlined text-lg">${it.icon}</span>${it.label}</span>
                  ${it.pill ? `<span class="px-2 py-0.5 rounded-full text-[10px] font-bold ${isActive ? 'bg-[#BCEBD8] text-[#25283B]' : 'bg-[#CBB8F2]/50 text-[#25283B]'}">${it.pill}</span>` : ''}
                </a>`;
              }).join('')}
            </nav>
          </div>
          <div class="pt-4 border-t border-slate-100 mt-4">
            <div class="flex items-center gap-3 mb-3">
              <div class="w-10 h-10 rounded-full bg-[#AFC8FF] text-[#25283B] flex items-center justify-center font-display font-extrabold">${window.MulaAPI.escapeHtml((user.fullName || 'V')[0])}</div>
              <div class="min-w-0">
                <div class="text-sm font-bold text-[#25283B] truncate">${window.MulaAPI.escapeHtml(user.fullName)}</div>
                <div class="text-xs text-[#777B8C] truncate">${window.MulaAPI.escapeHtml(user.email)}</div>
              </div>
            </div>
            <button id="mula-logout-btn" class="w-full flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-red-50 text-red-700 font-semibold text-sm hover:bg-red-100 transition cursor-pointer">
              <span class="material-symbols-outlined text-lg">logout</span>Log Out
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
      window.MulaAPI.navigateTo(`${base}/member2-account/auth.html`);
    });


  }
  function renderAdminShell(activeKey = 'overview', pageTitle = 'Admin Command Suite') {
    const base = getBasePath();
    const root = document.getElementById('mula-admin-nav');
    if (!root) return;
    const admin = (window.MulaAPI && window.MulaAPI.getActiveAdmin()) || {
      fullName: 'Sarah Chen',
      adminTitle: 'Super Admin'
    };

    const links = [
      { key: 'overview', icon: 'grid_view', label: 'Admin Overview', href: `${base}/member3-admin-ngo/admin-dashboard.html` },
      { key: 'proposals', icon: 'campaign', label: 'Programme Management', href: `${base}/member3-admin-ngo/admin-proposals.html` },
      { key: 'logistics', icon: 'inventory_2', label: 'Registration Management', href: `${base}/member3-admin-ngo/admin-logistics.html` },
      { key: 'organisations', icon: 'corporate_fare', label: 'Organisation Management', href: `${base}/member3-admin-ngo/admin-organisations.html` },
      { key: 'governance', icon: 'diversity_3', label: 'Volunteer Management', href: `${base}/member2-account/governance.html` },
      { key: 'reports', icon: 'monitoring', label: 'Reports & Analytics', href: `${base}/member3-admin-ngo/admin-dashboard.html#reports` },
      { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` }
    ];

    root.innerHTML = `
      <aside class="w-full lg:w-72 shrink-0 bg-[#25283B] text-white p-5 lg:min-h-screen flex flex-col justify-between">
        <div>
          <a href="${base}/member3-admin-ngo/admin-dashboard.html" class="flex items-center gap-3 pb-5 border-b border-white/10">
            ${MULA_LOGO_MARK}
            <div>
              <div class="font-display font-extrabold text-lg tracking-tight">MULA ADMIN</div>
              <div class="text-[11px] text-[#AFC8FF] font-semibold">AI Diagnostic Copilot</div>
            </div>
          </a>
          <nav class="mt-5 space-y-1.5">
            ${links.map(l => {
              const active = l.key === activeKey;
              return `<a href="${l.href}" class="flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-semibold transition ${active ? 'bg-[#AFC8FF] text-[#25283B]' : 'text-white/80 hover:bg-white/10'}">
                <span class="material-symbols-outlined text-lg">${l.icon}</span>
                <span>${l.label}</span>
              </a>`;
            }).join('')}
          </nav>
          <div class="mt-6 pt-5 border-t border-white/10 space-y-1.5">
            <a href="${base}/member3-admin-ngo/partner.html" class="flex items-center gap-3 px-3.5 py-2 rounded-xl text-xs font-medium text-white/70 hover:bg-white/10">
              <span class="material-symbols-outlined text-base">handshake</span>NGO Partner Portal
            </a>
            <a href="${base}/member1-discovery/index.html" class="flex items-center gap-3 px-3.5 py-2 rounded-xl text-xs font-medium text-white/70 hover:bg-white/10">
              <span class="material-symbols-outlined text-base">public</span>Public Volunteer Site
            </a>
          </div>
        </div>
        <div class="mt-6 pt-4 border-t border-white/10">
          <div class="flex items-center gap-2.5 mb-3">
            <div class="w-9 h-9 rounded-full bg-[#CBB8F2] text-[#25283B] flex items-center justify-center font-extrabold text-xs">${window.MulaAPI.escapeHtml((admin.fullName || 'A').split(' ').map(w => w[0]).slice(0, 2).join(''))}</div>
            <div>
              <div class="text-xs font-bold">${window.MulaAPI.escapeHtml(admin.fullName)}</div>
              <div class="text-[10px] text-[#BCEBD8] font-semibold flex items-center gap-1">
                <span class="material-symbols-outlined text-[12px]">verified_user</span>${window.MulaAPI.escapeHtml(admin.adminTitle || 'Super Admin')}
              </div>
            </div>
          </div>
          <button id="mula-admin-logout" class="w-full flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-red-500/20 text-red-200 font-semibold text-sm hover:bg-red-500/30 transition cursor-pointer">
            <span class="material-symbols-outlined text-lg">logout</span>Log Out
          </button>
        </div>
      </aside>`;

    // Admin POV: fixed sidebar only — no hamburger, no drawer (per navigation spec)
    document.getElementById('mula-admin-logout')?.addEventListener('click', () => {
      window.MulaAPI.setActiveAdmin(null);
      window.MulaAPI.navigateTo(`${base}/member3-admin-ngo/admin-login.html`);
    });
    const titleEl = document.getElementById('mula-admin-page-title');
    if (titleEl) titleEl.textContent = pageTitle;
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
        return `
          <a href="${n.href}" data-notif-id="${n.id}" class="notif-item flex items-start gap-3 p-3.5 rounded-2xl bg-[#FAFAFD] border border-slate-100 hover:bg-white hover:shadow-sm transition space-y-0.5">
            <span class="w-9 h-9 rounded-full ${tone} flex items-center justify-center shrink-0"><span class="material-symbols-outlined text-base">${n.icon}</span></span>
            <div class="min-w-0 flex-1">
              <div class="text-[10px] font-extrabold ${unread ? 'text-[#455E8E]' : 'text-[#777B8C]'}">${n.tag}</div>
              <div class="text-xs font-extrabold text-[#25283B] leading-snug">${window.MulaAPI.escapeHtml(n.title)}</div>
              <div class="text-[11px] text-[#777B8C] leading-snug">${window.MulaAPI.escapeHtml(n.body)}</div>
              ${n.time ? `<div class="text-[10px] text-[#777B8C] pt-1">${window.MulaAPI.escapeHtml(n.time)}</div>` : ''}
            </div>
            ${unread ? '<span class="w-2 h-2 rounded-full bg-[#455E8E] mt-1.5 shrink-0"></span>' : ''}
          </a>`;
      }).join('');
      list.querySelectorAll('.notif-item').forEach(a => {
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
      const opening = pop.classList.contains('hidden');
      document.querySelectorAll('#mula-notif-popout').forEach(p => { if (p !== pop) p.classList.add('hidden'); });
      if (opening) {
        pop.classList.toggle('hidden');
        notifItems = await buildNotifications(user);
        renderNotifList();
      } else {
        pop.classList.add('hidden');
      }
    });
    document.getElementById('notif-close-btn').addEventListener('click', () => {
      document.getElementById('mula-notif-popout').classList.add('hidden');
    });
    document.getElementById('notif-tab-all').addEventListener('click', () => {
      notifFilter = 'ALL';
      document.getElementById('notif-tab-all').className = 'notif-tab px-3.5 py-1.5 rounded-full bg-[#F4F2FF] text-[#25283B] text-[11px] font-bold cursor-pointer';
      document.getElementById('notif-tab-unread').className = 'notif-tab px-3.5 py-1.5 rounded-full text-[#777B8C] text-[11px] font-bold cursor-pointer hover:bg-slate-50';
      renderNotifList();
    });
    document.getElementById('notif-tab-unread').addEventListener('click', () => {
      notifFilter = 'UNREAD';
      document.getElementById('notif-tab-unread').className = 'notif-tab px-3.5 py-1.5 rounded-full bg-[#F4F2FF] text-[#25283B] text-[11px] font-bold cursor-pointer';
      document.getElementById('notif-tab-all').className = 'notif-tab px-3.5 py-1.5 rounded-full text-[#777B8C] text-[11px] font-bold cursor-pointer hover:bg-slate-50';
      renderNotifList();
    });
    document.getElementById('notif-mark-read').addEventListener('click', () => {
      saveReadIds(notifItems.map(n => n.id));
      renderNotifList();
    });
    document.addEventListener('click', (e) => {
      const anchor = document.getElementById('mula-notif-anchor');
      if (anchor && !anchor.contains(e.target)) {
        document.getElementById('mula-notif-popout')?.classList.add('hidden');
      }
    });
    // Preload unread badge count on page load
    (async () => {
      notifItems = await buildNotifications(user);
      const readIds = getReadIds();
      const unread = notifItems.filter(n => !readIds.includes(n.id)).length;
      const badge = document.getElementById('mula-notif-badge');
      badge.classList.toggle('hidden', unread === 0);
      badge.textContent = unread;
    })();
    }
  window.MulaNav = {
    MULA_LOGO_MARK,
    renderPublicHeader,
    renderVolunteerShell,
    renderAdminShell,
    setPendingProgramme,
    getPendingProgramme,
    clearPendingProgramme
  };
})();
