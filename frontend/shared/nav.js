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
      { key: 'profile', icon: 'person', label: 'My Profile', href: `${base}/member2-account/profile.html` },
      { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` },
      { key: 'suspended', icon: 'gavel', label: 'Discipline & Appeal Portal', href: `${base}/member2-account/suspended.html` },
      { key: 'partner', icon: 'handshake', label: 'NGO Partner Portal', href: `${base}/member3-admin-ngo/partner.html` },
      { divider: true },
      { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Console', href: `${base}/member3-admin-ngo/admin-login.html` }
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
const isVolGroupActive = activeKey === 'governance' || activeKey === 'logistics';

    root.innerHTML = `
      <!-- Top Admin Bar (matching Programme Proposals design) -->
      <header class="sticky top-0 z-40 w-full bg-white/95 backdrop-blur-md border-b border-slate-200/80 px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-3">
        <div class="flex items-center gap-3">
          <button id="mula-admin-menu-btn" type="button" class="w-9 h-9 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 flex items-center justify-center text-[#25283B] cursor-pointer" aria-label="Open admin navigation">
            <span class="material-symbols-outlined text-[20px]">menu</span>
          </button>
          <a href="${base}/member3-admin-ngo/admin-proposals.html" class="flex items-center gap-2.5">
            ${MULA_LOGO_MARK}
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
            <div id="mula-admin-notif-menu" class="hidden absolute right-0 mt-2 w-[400px] max-w-[92vw] bg-[#F6F5FB] rounded-3xl border border-slate-200 shadow-2xl z-50 overflow-hidden">
              <!-- Header -->
              <div class="flex items-center justify-between px-5 pt-5 pb-3">
                <div class="flex items-center gap-2.5">
                  <span class="font-display font-extrabold text-xl text-[#25283B]">Notifications</span>
                  <span id="ma-notif-pending-pill" class="hidden items-center gap-1.5 text-xs font-bold text-[#DC2626]"><span class="w-1.5 h-1.5 rounded-full bg-[#DC2626]"></span><span id="ma-notif-pending-count">0</span> Pending</span>
                </div>
                <div class="flex items-center gap-3">
                  <button id="ma-notif-mark-read" type="button" class="text-xs font-bold text-[#4A4E62] hover:text-[#25283B] cursor-pointer">Mark All as Read</button>
                  <button id="ma-notif-close" type="button" class="w-7 h-7 rounded-full bg-white border border-slate-200 flex items-center justify-center text-[#4A4E62] hover:bg-slate-100 cursor-pointer"><span class="material-symbols-outlined text-sm">close</span></button>
                </div>
              </div>
              <!-- SLA banner -->
              <div class="mx-4 mb-3 p-3.5 rounded-2xl bg-[#EEF2FF] border border-[#C7D4F5] flex gap-2.5">
                <span class="material-symbols-outlined text-base text-[#4A5C99] shrink-0 mt-0.5">info</span>
                <p class="text-[11px] leading-relaxed text-[#3A3E52]"><strong>Only reminding tasks pending without action for &gt;3 days.</strong> Platform SLA automatically triggers escalations after 72 hours of inaction.</p>
              </div>
              <!-- Empty-state preview toggle -->
              <button id="ma-notif-preview-empty" type="button" class="flex items-center gap-1.5 px-5 py-1.5 text-[11px] font-semibold text-[#777B8C] hover:text-[#25283B] cursor-pointer">
                <span class="material-symbols-outlined text-sm">tune</span>Preview empty state
              </button>
              <!-- Alert cards -->
              <div id="mula-admin-notif-list" class="px-4 pb-3 space-y-2.5 max-h-[420px] overflow-y-auto">
                <div class="px-2 py-6 text-center text-xs text-[#777B8C]">Loading alerts...</div>
              </div>
              <div class="px-5 py-3 border-t border-slate-200 text-[10px] font-semibold text-[#777B8C]">
                Updated: <span id="ma-notif-updated">Just Now</span>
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
                <div class="shrink-0">${MULA_LOGO_MARK}</div>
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
                  <a href="${base}/member3-admin-ngo/admin-programme-directory.html" class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl text-[14px] transition ${activeKey === 'progdir' ? 'bg-[#F3EEFF] text-[#25283B] font-semibold' : 'text-[#4A4E62] hover:bg-slate-50 font-medium'}">
                    <span class="flex items-center gap-2.5">
                      <span class="w-1.5 h-1.5 rounded-full bg-[#665689] shrink-0"></span>
                      <span>Programme Directory</span>
                    </span>
                    <span id="admin-nav-progdir-count" class="px-2.5 py-0.5 rounded-full bg-[#FEF3C7] text-amber-700 text-xs font-bold leading-tight">–</span>
                  </a>
                </div>
              </div>

              <a href="${base}/member3-admin-ngo/admin-organisations.html" class="flex items-center gap-3 px-3.5 py-2.5 rounded-2xl text-[15px] transition ${activeKey === 'organisations' ? 'bg-[#BCEBD8]/70 text-[#234e41] font-semibold' : 'text-[#3A3E52] hover:bg-slate-50 font-semibold'}">
                <span class="material-symbols-outlined text-[20px] ${activeKey === 'organisations' ? 'text-[#234e41]' : 'text-[#4A4E62]'}">apartment</span>
                <span>Organisation Management</span>
              </a>

              <!-- Volunteer Management Accordion -->
              <div>
                <button id="mula-admin-vol-toggle" type="button" aria-expanded="true" class="w-full flex items-center justify-between px-3.5 py-2.5 rounded-2xl text-[15px] font-semibold transition cursor-pointer ${isVolGroupActive ? 'text-[#25283B] bg-slate-50/90' : 'text-[#3A3E52] hover:bg-slate-50'}">
                  <span class="flex items-center gap-3">
                    <span class="material-symbols-outlined text-[20px] text-[#4A4E62]">groups</span>
                    <span>Volunteer Management</span>
                  </span>
                  <span id="mula-admin-vol-chevron" class="material-symbols-outlined text-[18px] text-[#777B8C] transition-transform">expand_less</span>
                </button>
                <div id="mula-admin-vol-submenu" class="mt-1.5 ml-5 pl-4 border-l border-slate-200 space-y-1">
                  <a href="${base}/member3-admin-ngo/admin-volunteer-management.html" class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl text-[14px] transition ${activeKey === 'governance' ? 'bg-[#EEF4FF] text-[#25283B] font-semibold' : 'text-[#4A4E62] hover:bg-slate-50 font-medium'}">
                    <span class="flex items-center gap-2.5">
                      <span class="w-1.5 h-1.5 rounded-full bg-[#455E8E] shrink-0"></span>
                      <span>Volunteer Directory</span>
                    </span>
                    <span id="admin-nav-voldir-count" class="px-2.5 py-0.5 rounded-full bg-[#FDECEC] text-[#A8384B] text-xs font-bold leading-tight">–</span>
                  </a>
                </div>
              </div>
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

    const volToggle = document.getElementById('mula-admin-vol-toggle');
    const volSub = document.getElementById('mula-admin-vol-submenu');
    const volChev = document.getElementById('mula-admin-vol-chevron');
    volToggle?.addEventListener('click', () => {
      if (!volSub) return;
      const hidden = volSub.classList.toggle('hidden');
      volToggle.setAttribute('aria-expanded', hidden ? 'false' : 'true');
      if (volChev) volChev.style.transform = hidden ? 'rotate(180deg)' : 'rotate(0deg)';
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

    document.getElementById('mula-admin-logout')?.addEventListener('click', () => {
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
        window.MulaAPI.request('/admin/volunteers').then((vols) => {
          const volEl = document.getElementById('admin-nav-voldir-count');
          const needsAttention = (Array.isArray(vols) ? vols : [])
            .filter(v => v.accountStatus !== 'ACTIVE' || v.strikeCount > 0).length;
          if (volEl && needsAttention >= 0) {
            volEl.textContent = needsAttention;
            volEl.classList.toggle('bg-[#FDECEC]', needsAttention > 0);
            volEl.classList.toggle('text-[#A8384B]', needsAttention > 0);
            volEl.classList.toggle('bg-slate-100', needsAttention === 0);
            volEl.classList.toggle('text-[#777B8C]', needsAttention === 0);
          }
        }).catch(() => {});
        window.MulaAPI.request('/admin/programme-directory').then((dir) => {
          const dirEl = document.getElementById('admin-nav-progdir-count');
          const pendingPrep = (Array.isArray(dir) ? dir : []).filter(p => p.prepStatus === 'NOT_SENT').length;
          if (dirEl && pendingPrep >= 0) {
            dirEl.textContent = pendingPrep;
            dirEl.classList.toggle('bg-[#FEF3C7]', pendingPrep > 0);
            dirEl.classList.toggle('text-amber-700', pendingPrep > 0);
            dirEl.classList.toggle('bg-slate-100', pendingPrep === 0);
            dirEl.classList.toggle('text-[#777B8C]', pendingPrep === 0);
          }
        }).catch(() => {});
        // Note: the notification badge is owned by the alerts builder below (single writer),
        // so it is NOT set here — avoids a race where /admin/overview overwrites the true count.
        if (!badgeEl) { /* badge element absent on this shell */ }
      }).catch(() => {});

      window.MulaAPI.request('/admin/proposals').then(async (props) => {
        const listEl = document.getElementById('mula-admin-notif-list');
        if (!listEl || !Array.isArray(props)) return;

        // Gather all alert types: proposals, org registrations, flagged volunteers
        const alerts = [];
        const now = Date.now();
        const daysBetween = (iso) => {
          if (!iso) return 0;
          const t = new Date(iso.replace(' ', 'T')).getTime();
          return isNaN(t) ? 0 : Math.floor((now - t) / 86400000);
        };
        const fmtWhen = (iso) => {
          if (!iso) return '';
          const d = new Date(iso.replace(' ', 'T'));
          if (isNaN(d.getTime())) return iso;
          const months = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
          return `${d.getDate()} ${months[d.getMonth()]} ${d.getFullYear()}, ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')} AM`.replace(/(\d\d):(\d\d) AM/, (m, h, mi) => `${h}:${mi} ${Number(h) < 12 ? 'AM' : 'PM'}`);
        };

        (Array.isArray(props) ? props : []).filter(p => p.status === 'PENDING' || p.status === 'REVISION_REQUESTED').forEach(p => {
          const days = daysBetween(p.submittedAt);
          alerts.push({
            type: 'PROGRAMME PROPOSAL', typeTone: 'bg-[#E5F7EF] text-[#236B4E]', icon: 'event_available',
            iconTone: 'bg-white border border-slate-200 text-[#4A4E62]',
            title: p.title, subtitle: p.ngoName,
            when: fmtWhen(p.submittedAt), days,
            href: `${base}/member3-admin-ngo/admin-proposal-review.html?id=${encodeURIComponent(p.proposalId)}`
          });
        });

        try {
          const ngos = await window.MulaAPI.request('/admin/ngos?status=PENDING');
          (Array.isArray(ngos) ? ngos : []).forEach(n => {
            const days = daysBetween(n.createdAt);
            alerts.push({
              type: 'ORGANISATION REGISTRATION', typeTone: 'bg-[#DCE8FF] text-[#455E8E]', icon: 'domain',
              iconTone: 'bg-[#AFC8FF]/50 text-[#25283B]',
              title: `${n.name} (ROS: ${n.rosNumber || '—'})`, subtitle: n.location || n.category || '',
              when: fmtWhen(n.createdAt), days,
              href: `${base}/member3-admin-ngo/admin-organisations.html`
            });
          });
        } catch (e) { /* org alerts unavailable */ }

        // Programme preparation sync: pending prep emails + recently dispatched confirmations
        try {
          const dir = await window.MulaAPI.request('/admin/programme-directory');
          (Array.isArray(dir) ? dir : []).forEach(p => {
            if (p.prepStatus === 'NOT_SENT') {
              const days = daysBetween(p.date);
              alerts.push({
                type: 'PREP EMAIL PENDING', typeTone: 'bg-amber-100 text-amber-800', icon: 'outgoing_mail',
                iconTone: 'bg-[#FEF3C7] text-[#92400E]',
                title: `${p.title} (#${p.programmeId})`, subtitle: `${p.ngoName} • ${p.registeredCount}/${p.quota} volunteers • event ${p.date}`,
                when: fmtWhen(p.date), days,
                href: `${base}/member3-admin-ngo/admin-logistics.html?programmeId=${encodeURIComponent(p.programmeId)}`
              });
            } else if (p.lastEmailSentAt) {
              const sentAgo = Math.floor((now - new Date(p.lastEmailSentAt.replace(' ', 'T')).getTime()) / 86400000);
              if (sentAgo <= 1) {
                alerts.push({
                  type: 'PREP EMAIL SENT', typeTone: 'bg-[#E5F7EF] text-[#236B4E]', icon: 'mark_email_read',
                  iconTone: 'bg-[#D1F0E0] text-[#236B4E]',
                  title: `${p.title} (#${p.programmeId})`, subtitle: `Dispatched to ${p.liaisonEmail || 'NGO liaison'} • ${p.registeredCount}/${p.quota} volunteers`,
                  when: fmtWhen(p.lastEmailSentAt), days: 0,
                  href: `${base}/member3-admin-ngo/admin-logistics.html?programmeId=${encodeURIComponent(p.programmeId)}`
                });
              }
            }
          });
        } catch (e) { /* prep alerts unavailable */ }

        try {
          const flagged = await window.MulaAPI.request('/governance/flagged');
          (Array.isArray(flagged) ? flagged : []).forEach(f => {
            const v = f.volunteer || {};
            const days = daysBetween(v.joinedAt || v.createdAt);
            alerts.push({
              type: 'FLAGGED VOLUNTEER', typeTone: 'bg-[#FDECEC] text-[#A8384B]', icon: 'gavel',
              iconTone: 'bg-[#F3C5DB]/50 text-[#7a2e4e]',
              title: `${v.fullName || 'Volunteer'} (#${v.userId || '—'})`, subtitle: v.accountStatus || 'Under review',
              when: fmtWhen(v.joinedAt || v.createdAt), days,
              href: `${base}/member3-admin-ngo/admin-volunteer-management.html`
            });
          });
        } catch (e) { /* governance alerts unavailable */ }

        // Oldest pending first
        alerts.sort((a, b) => b.days - a.days);

        const pendingPill = document.getElementById('ma-notif-pending-pill');
        const pendingCount = document.getElementById('ma-notif-pending-count');
        const badgeEl = document.getElementById('mula-admin-notif-badge');
        if (pendingPill && pendingCount) {
          pendingCount.textContent = alerts.length;
          pendingPill.classList.toggle('hidden', alerts.length === 0);
          pendingPill.classList.toggle('flex', alerts.length > 0);
        }
        if (badgeEl) {
          badgeEl.textContent = alerts.length;
          badgeEl.classList.toggle('hidden', alerts.length === 0);
        }

        const cardHtml = (a) => {
          const sla = a.days > 5 ? { label: `${a.days} days overdue`, tone: 'text-[#DC2626]' }
            : a.days >= 3 ? { label: `${a.days} days pending`, tone: 'text-[#DC2626]' }
            : { label: a.days <= 0 ? 'New' : `${a.days} day${a.days === 1 ? '' : 's'} pending`, tone: 'text-[#4A4E62]' };
          const trunc = (s, n) => s && s.length > n ? s.slice(0, n) + '…' : (s || '');
          return `
          <div class="bg-white rounded-2xl border border-slate-200/80 p-4 space-y-3 shadow-sm">
            <div class="flex items-start gap-3">
              <span class="w-9 h-9 rounded-xl ${a.iconTone} flex items-center justify-center shrink-0"><span class="material-symbols-outlined text-base">${a.icon}</span></span>
              <div class="flex-1 min-w-0">
                <span class="inline-block px-3 py-1 rounded-full ${a.typeTone} text-[10px] font-extrabold tracking-wide">${a.type}</span>
                <div class="font-bold text-[13px] text-[#25283B] mt-1.5 truncate">${window.MulaAPI.escapeHtml(trunc(a.title, 34))}</div>
              </div>
              <div class="flex items-center gap-2 shrink-0">
                <span class="w-1.5 h-1.5 rounded-full bg-[#4A4E62]"></span>
                <span class="text-[11px] font-bold ${sla.tone}">${sla.label}</span>
                <span class="material-symbols-outlined text-base text-[#777B8C]">check</span>
              </div>
            </div>
            <div class="flex items-center justify-between pl-12">
              <span class="inline-flex items-center gap-1 text-[11px] text-[#777B8C]"><span class="material-symbols-outlined text-sm">schedule</span>${window.MulaAPI.escapeHtml(a.when)}</span>
              <a href="${a.href}" class="text-xs font-bold text-[#455E8E] hover:underline">Review Now →</a>
            </div>
          </div>`;
        };

        listEl.innerHTML = alerts.length
          ? alerts.map(cardHtml).join('')
          : '<div class="bg-white rounded-2xl border border-slate-200/80 p-8 text-center text-xs text-[#777B8C]">🎉 All clear — no pending tasks need your attention.</div>';

        // Empty-state preview toggle
        const previewBtn = document.getElementById('ma-notif-preview-empty');
        if (previewBtn) {
          previewBtn.onclick = () => {
            const clearing = listEl.dataset.previewEmpty !== '1';
            listEl.dataset.previewEmpty = clearing ? '1' : '0';
            listEl.innerHTML = clearing
              ? '<div class="bg-white rounded-2xl border border-slate-200/80 p-8 text-center text-xs text-[#777B8C]">🎉 All clear — no pending tasks need your attention.</div>'
              : alerts.slice(0, 8).map(cardHtml).join('');
            previewBtn.firstChild?.textContent && 0;
          };
        }

        // Mark all as read: dismiss unread dots (visual only) + refresh timestamp
        const markBtn = document.getElementById('ma-notif-mark-read');
        if (markBtn) {
          markBtn.onclick = () => {
            listEl.querySelectorAll('.bg-\\[\\#4A4E62\\].w-1\\.5').forEach(dot => dot.remove());
            const upd = document.getElementById('ma-notif-updated');
            if (upd) upd.textContent = 'Just Now';
            window.MulaAPI.showToast('All notifications marked as read', 'success');
          };
        }
        const closeBtn = document.getElementById('ma-notif-close');
        if (closeBtn) closeBtn.onclick = () => document.getElementById('mula-admin-notif-menu')?.classList.add('hidden');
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
