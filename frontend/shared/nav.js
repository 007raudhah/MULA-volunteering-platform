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
    { key: 'home', icon: 'dashboard', label: 'Dashboard', href: `${base}/member1-discovery/index.html` },
    { key: 'explore', icon: 'explore', label: 'Explore Programmes', href: `${base}/member1-discovery/explore.html` },
    { key: 'rafiq', icon: 'neurology', label: 'BUDI / RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'Guest' },
    { key: 'partner', icon: 'handshake', label: 'Partner with MULA', href: `${base}/member3-admin-ngo/partner.html` },
    { divider: true },
    { key: 'auth', icon: 'login', label: 'Log In', href: `${base}/member2-account/auth.html` },
    { key: 'signup', icon: 'person_add', label: 'Create Volunteer Account', href: `${base}/member2-account/auth.html?mode=signup` },
    { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Console', href: `${base}/member3-admin-ngo/admin-login.html` }
  ];

  const PUBLIC_DRAWER_ITEMS = (base) => [
    { key: 'home', icon: 'dashboard', label: 'Dashboard', href: `${base}/member1-discovery/index.html` },
    { key: 'rafiq', icon: 'neurology', label: 'BUDI / RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'AI Active' },
    { key: 'explore', icon: 'explore', label: 'Explore Programmes', href: `${base}/member1-discovery/explore.html` },
    { key: 'registrations', icon: 'event_available', label: 'My Registrations', href: `${base}/member1-discovery/registrations.html` },
    { key: 'notifications', icon: 'notifications', label: 'Notifications', href: `${base}/member2-account/notifications.html` },
    { divider: true },
    { key: 'profile', icon: 'person', label: 'My Profile', href: `${base}/member2-account/profile.html` },
    { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` },
    { key: 'partner', icon: 'handshake', label: 'NGO Partner Portal', href: `${base}/member3-admin-ngo/partner.html` },
    { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Console', href: `${base}/member3-admin-ngo/admin-login.html` }
  ];

  const ADMIN_DRAWER_ITEMS = (base) => [
    { key: 'overview', icon: 'grid_view', label: 'Admin Overview', href: `${base}/member3-admin-ngo/admin-dashboard.html` },
    { key: 'proposals', icon: 'campaign', label: 'Programme Management', href: `${base}/member3-admin-ngo/admin-proposals.html` },
    { key: 'logistics', icon: 'inventory_2', label: 'Registration Management', href: `${base}/member3-admin-ngo/admin-logistics.html` },
    { key: 'organisations', icon: 'corporate_fare', label: 'Organisation Management', href: `${base}/member3-admin-ngo/admin-organisations.html` },
    { key: 'governance', icon: 'diversity_3', label: 'Volunteer Management', href: `${base}/member2-account/governance.html` },
    { key: 'reports', icon: 'monitoring', label: 'Reports & Analytics', href: `${base}/member3-admin-ngo/admin-dashboard.html#reports` },
    { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` }
  ];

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
            ${navLink('rafiq', 'RAFIQ AI', `${base}/member1-discovery/rafiq.html`)}
            ${navLink('partner', 'Partner with MULA', `${base}/member3-admin-ngo/partner.html`)}
            ${navLink('admin', 'Admin Console', `${base}/member3-admin-ngo/admin-login.html`)}
          </nav>
          <div class="flex items-center gap-2">
            ${user ? `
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
      { key: 'home', icon: 'dashboard', label: 'Dashboard', href: `${base}/member1-discovery/index.html` },
      { key: 'rafiq', icon: 'neurology', label: 'BUDI / RAFIQ AI', href: `${base}/member1-discovery/rafiq.html`, pill: 'AI Active' },
      { key: 'explore', icon: 'explore', label: 'Explore Programmes', href: `${base}/member1-discovery/explore.html` },
      { key: 'registrations', icon: 'event_available', label: 'My Registrations', href: `${base}/member1-discovery/registrations.html` },
      { key: 'notifications', icon: 'notifications', label: 'Notifications', href: `${base}/member2-account/notifications.html` },
      { divider: true },
      { key: 'profile', icon: 'person', label: 'My Profile', href: `${base}/member2-account/profile.html` },
      { key: 'settings', icon: 'settings', label: 'Settings', href: `${base}/member2-account/settings.html` },
      { key: 'scanner', icon: 'qr_code_scanner', label: 'Event-Day QR Scanner', href: `${base}/member1-discovery/qr-scanner.html` },
      { key: 'onboarding', icon: 'checklist', label: '5-Step Onboarding', href: `${base}/member2-account/onboarding.html` },
      { key: 'suspended', icon: 'gavel', label: 'Discipline & Appeal Portal', href: `${base}/member2-account/suspended.html` },
      { key: 'partner', icon: 'handshake', label: 'NGO Partner Portal', href: `${base}/member3-admin-ngo/partner.html` },
      { key: 'admin', icon: 'admin_panel_settings', label: 'Admin Command Suite', href: `${base}/member3-admin-ngo/admin-login.html` }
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
            <div class="hidden md:flex items-center gap-2 px-3 py-1.5 rounded-full bg-white/80 border border-slate-200/80 text-xs">
              <span class="text-[#777B8C] font-medium">Demo Persona:</span>
              <select id="mula-persona-switch" class="bg-transparent font-semibold text-[#25283B] focus:outline-none cursor-pointer">
                <option value="VOL-1001" ${user.userId === 'VOL-1001' ? 'selected' : ''}>Nicole Tan (Active)</option>
                <option value="VOL-1002" ${user.userId === 'VOL-1002' ? 'selected' : ''}>Danial Hakim (Flagged)</option>
                <option value="VOL-1003" ${user.userId === 'VOL-1003' ? 'selected' : ''}>Aina Sofea (Suspended)</option>
                <option value="VOL-1004" ${user.userId === 'VOL-1004' ? 'selected' : ''}>Marcus Lim (Vegan/XL)</option>
              </select>
            </div>

            ${activeKey !== 'rafiq' ? `
            <a href="${base}/member1-discovery/rafiq.html" class="hidden sm:inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full bg-[#CBB8F2]/40 text-[#25283B] text-xs font-bold hover:bg-[#CBB8F2]/70 transition">
              <span class="material-symbols-outlined text-base">auto_awesome</span>Ask RAFIQ
            </a>` : ''}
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
    const switcher = document.getElementById('mula-persona-switch');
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

    switcher?.addEventListener('change', async (e) => {
      try {
        const fresh = await window.MulaAPI.request(`/users/profile?userId=${encodeURIComponent(e.target.value)}`);
        window.MulaAPI.setCurrentUser(fresh);
        window.MulaAPI.showToast(`Switched demo profile to ${fresh.fullName}`, 'success');
        setTimeout(() => window.location.reload(), 350);
      } catch (err) {
        window.MulaAPI.showToast(err.message, 'error');
      }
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
      { key: 'overview', icon: 'grid_view', label: 'Overview Dashboard', href: `${base}/member3-admin-ngo/admin-dashboard.html` },
      { key: 'proposals', icon: 'campaign', label: 'Programme Proposals', href: `${base}/member3-admin-ngo/admin-proposals.html` },
      { key: 'logistics', icon: 'inventory_2', label: 'Logistics & Prep Dispatch', href: `${base}/member3-admin-ngo/admin-logistics.html` },
      { key: 'organisations', icon: 'corporate_fare', label: 'All Organisations', href: `${base}/member3-admin-ngo/admin-organisations.html` },
      { key: 'governance', icon: 'diversity_3', label: 'Flagged Volunteers', href: `${base}/member2-account/governance.html` },
      { key: 'scanner', icon: 'qr_code_scanner', label: 'Event-Day QR Scanner', href: `${base}/member1-discovery/qr-scanner.html` }
    ];

    root.innerHTML = `
      <div class="sticky top-0 z-40 glass-card border-b border-white/70 no-print">
        <div class="flex items-center justify-between px-4 h-14">
          <div class="flex items-center gap-3">
            <button id="mula-drawer-open" type="button" class="w-10 h-10 rounded-xl bg-white/80 hover:bg-[#AFC8FF]/30 border border-slate-200/70 flex items-center justify-center text-[#25283B] transition cursor-pointer" aria-label="Open admin navigation menu">
              <span class="material-symbols-outlined">menu</span>
            </button>
            <a href="${base}/member3-admin-ngo/admin-dashboard.html" class="flex items-center gap-2.5">
              ${MULA_LOGO_MARK}
              <span class="font-display font-extrabold text-lg text-[#25283B]">MULA ADMIN</span>
            </a>
          </div>
          <div class="w-9 h-9 rounded-full bg-[#CBB8F2] text-[#25283B] flex items-center justify-center font-extrabold text-xs">${window.MulaAPI.escapeHtml((admin.fullName || 'A').split(' ').map(w => w[0]).slice(0, 2).join(''))}</div>
        </div>
      </div>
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
        <div class="mt-6 pt-4 border-t border-white/10 flex items-center justify-between gap-2">
          <div class="flex items-center gap-2.5">
            <div class="w-9 h-9 rounded-full bg-[#CBB8F2] text-[#25283B] flex items-center justify-center font-extrabold text-xs">SC</div>
            <div>
              <div class="text-xs font-bold">${window.MulaAPI.escapeHtml(admin.fullName)}</div>
              <div class="text-[10px] text-[#BCEBD8] font-semibold flex items-center gap-1">
                <span class="material-symbols-outlined text-[12px]">verified_user</span>${window.MulaAPI.escapeHtml(admin.adminTitle || 'Super Admin')}
              </div>
            </div>
          </div>
          <a href="${base}/member3-admin-ngo/admin-login.html" class="p-2 rounded-lg hover:bg-white/10 text-white/70" title="Admin Login">
            <span class="material-symbols-outlined text-lg">logout</span>
          </a>
        </div>
      </aside>`;

    // Universal admin drawer: hamburger available on every admin sub-page
    const adminActiveKey = activeKey === 'governance' ? 'governance' : activeKey;
    buildDrawer(adminActiveKey, ADMIN_DRAWER_ITEMS(base), {
      fullName: admin.fullName || 'Sarah Chen',
      email: admin.adminTitle || 'Super Admin'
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
