/*
 * QuickQ frontend helper.
 * There is NO sample data in this project. Every list, count and status shown on the
 * pages is loaded from the Spring Boot REST API (see API.md in the project root).
 */
const QQ = (() => {
    const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    const fmtDate = iso => { if (!iso) return ''; const [y, m, d] = iso.split('-'); return `${d}/${m}/${y}`; };
    const today = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`; };

    /** Spring Security CSRF: the server sets an XSRF-TOKEN cookie; every changing request must send it back. */
    const csrfHeader = method => {
        if (method === 'GET' || method === 'HEAD') return {};
        const m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
        return m ? { 'X-XSRF-TOKEN': decodeURIComponent(m[1]) } : {};
    };

    /** Calls the backend. Throws {status, message, errors}. */
    async function api(path, method = 'GET', body) {
        let res;
        try {
            res = await fetch('/api' + path, {
                method, credentials: 'same-origin',
                headers: { ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}), ...csrfHeader(method) },
                body: body !== undefined ? JSON.stringify(body) : undefined
            });
        } catch (e) {
            throw { status: 0, message: 'Cannot reach the server. Check your connection and try again.' };
        }
        const text = await res.text();
        let data = null;
        if (text) { try { data = JSON.parse(text); } catch (e) { /* not json */ } }
        if (!res.ok) throw { status: res.status, message: (data && data.message) || `Request failed (${res.status})`, errors: (data && data.errors) || {} };
        return data;
    }
    const get = p => api(p);
    const post = (p, b) => api(p, 'POST', b ?? {});
    const put = (p, b) => api(p, 'PUT', b);
    const del = p => api(p, 'DELETE');

    /* ---------- icons ---------- */
    const ICONS = {
        home: 'M3 11l9-8 9 8M5 10v10h14V10',
        ticket: 'M4 6h16v4a2 2 0 0 0 0 4v4H4v-4a2 2 0 0 0 0-4zM14 6v12',
        list: 'M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01',
        plus: 'M12 5v14M5 12h14',
        grid: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z',
        users: 'M16 20v-1a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v1M9.5 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM21 20v-1a4 4 0 0 0-3-3.9M16 4.1a3.5 3.5 0 0 1 0 6.8',
        sliders: 'M4 7h10M18 7h2M4 17h2M10 17h10M14 4v6M6 14v6',
        megaphone: 'M3 11v2a1 1 0 0 0 1 1h3l8 4V6L7 10H4a1 1 0 0 0-1 1zM19 9a4 4 0 0 1 0 6',
        check: 'M5 12.5l4.5 4.5L19 7.5',
        x: 'M6 6l12 12M18 6L6 18',
        logout: 'M9 4H5v16h4M16 8l4 4-4 4M20 12H9',
        menu: 'M4 7h16M4 12h16M4 17h16',
        table: 'M4 5h16v14H4zM4 10h16M10 10v9',
        pulse: 'M3 12h4l3-8 4 16 3-8h4',
        back: 'M19 12H5M11 6l-6 6 6 6'
    };
    const icon = n => `<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="${ICONS[n] || ''}"/></svg>`;

    /* ---------- small UI pieces ---------- */
    const LABEL = { WAITING: 'Waiting', CALLED: 'Called', COMPLETED: 'Completed', ABSENT: 'Absent', ACTIVE: 'Active', INACTIVE: 'Inactive' };
    const statusChip = s => `<span class="chip chip-${esc(s)}">${esc(LABEL[s] || s)}</span>`;
    const riskChip = r => r ? `<span class="chip chip-${esc(r)}">${esc(r)} risk</span>` : '';
    /** Segment-display text. Dim "ghost" segments are drawn behind the lit ones. */
    const ledHTML = (text, extra = '') => { const t = String(text ?? ''); return `<span class="led ${extra}" data-g="${'~'.repeat(t.length)}">${esc(t)}</span>`; };
    function led(el, text) {
        const t = String(text ?? '');
        if (el.textContent !== t) {
            const had = el.textContent !== '';
            el.textContent = t; el.dataset.g = '~'.repeat(t.length);
            if (had) { el.classList.remove('tick'); void el.offsetWidth; el.classList.add('tick'); }
        }
    }
    /** Row of dots: one per customer ahead, then "You". */
    function lane(position) {
        const ahead = Math.max(0, position - 1), shown = Math.min(ahead, 18);
        const dots = '<i></i>'.repeat(shown) + (ahead > shown ? `<i class="more">+${ahead - shown}</i>` : '');
        const text = ahead === 0 ? 'You are next in line.' : `${ahead} ${ahead === 1 ? 'person' : 'people'} ahead of you`;
        return `<div class="lane" aria-hidden="true">${dots}<i class="you">You</i></div><div class="text-muted small">${text}</div>`;
    }
    /** The customer's token, drawn as a ticket with a stub. t = Token object from the API. */
    function ticket(t) {
        const called = t.status === 'CALLED', pad = String(t.queuePosition).padStart(2, '0');
        return `<div class="ticket ${called ? 'called' : ''}">
      <div class="ticket-main"><div class="svc">${esc(t.serviceName)}</div><div class="ticket-no">${esc(t.tokenNumber)}</div><div class="mt-2">${statusChip(t.status)}</div>
        ${called ? '<div class="notice notice-success mt-3 mb-0">It is your turn. Please go to the counter now.</div>' : `
        <div class="ticket-facts"><div><b>${t.waitingMinutes} min</b><span>Estimated wait</span></div><div><b>${riskChip(t.risk)}</b><span>Waiting-time risk</span></div><div><b>${esc(t.bookingTime)}</b><span>Booked at</span></div></div>
        ${t.estimateNote ? `<div class="small text-muted mt-2">How we calculated it: ${esc(t.estimateNote)}</div>` : ''}
        <div class="lane-wrap">${lane(t.queuePosition)}</div>`}
      </div>
      <div class="ticket-stub"><small>${called ? 'Your turn' : 'Position'}</small>${ledHTML(called ? 'GO' : pad)}</div></div>`;
    }
    const skeletonRows = (cols, n = 3) => Array.from({ length: n }, () => `<tr>${Array.from({ length: cols }, () => '<td><span class="skel"></span></td>').join('')}</tr>`).join('');
    const stateRow = (cols, text, err = false) => `<tr><td colspan="${cols}" class="state ${err ? 'err' : ''}">${esc(text)}</td></tr>`;
    const failed = (el, e, cols = 1) => { el.innerHTML = stateRow(cols, e.message || 'Could not load data.', true); };
    const emptyRow = stateRow;
    const empty = (title, text, href, label) => `<div class="empty"><h3>${esc(title)}</h3><p>${esc(text)}</p>${href ? `<a class="btn btn-primary" href="${href}">${esc(label)}</a>` : ''}</div>`;

    function message(el, text, type = 'danger') { el.innerHTML = text ? `<div class="notice notice-${type}" role="alert">${esc(text)}</div>` : ''; }
    function toast(text, type = 'success') {
        let box = document.getElementById('toasts');
        if (!box) { box = document.createElement('div'); box.id = 'toasts'; box.setAttribute('aria-live', 'polite'); document.body.appendChild(box); }
        const el = document.createElement('div');
        el.className = 'qtoast' + (type === 'danger' || type === 'warning' ? ' bad' : ''); el.textContent = text;
        box.appendChild(el); setTimeout(() => el.remove(), 3800);
    }

    /* ---------- layout ---------- */
    const HOME = { CUSTOMER: 'customer-dashboard.html', STAFF: 'staff-dashboard.html', ADMIN: 'admin-dashboard.html' };
    const MENU = {
        CUSTOMER: [['customer-dashboard.html', 'home', 'Dashboard'], ['book-token.html', 'plus', 'Book new token'], ['my-token.html', 'ticket', 'My token']],
        STAFF: [['staff-dashboard.html', 'megaphone', 'Counter'], ['staff-records.html', 'table', 'Token records']],
        ADMIN: [['admin-dashboard.html', 'grid', 'Dashboard'], ['admin-services.html', 'list', 'Services'], ['admin-add-service.html', 'plus', 'Add service'], ['admin-add-staff.html', 'users', 'Staff'], ['admin-users.html', 'users', 'All users'], ['admin-settings.html', 'list', 'Organization']]
    };
    const ROLE_NAME = { CUSTOMER: 'Customer', STAFF: 'Staff', ADMIN: 'Admin' };
    const here = () => location.pathname.split('/').pop() || 'index.html';
    const initials = n => (String(n || 'Q').trim().split(/\s+/).slice(0, 2).map(w => w[0]).join('') || 'Q').toUpperCase();
    const logout = async () => { try { await post('/auth/logout'); } catch (e) { /* ignore */ } location.href = 'login.html'; };

    function publicNav(user, org) {
        const a = (h, t, keep) => `<a href="${h}" class="${here() === h ? 'active' : ''} ${keep ? 'keep' : ''}">${t}</a>`;
        document.getElementById('nav').innerHTML = `<div class="site-nav"><div class="inner">
      <a class="brand" href="index.html"><span class="brand-mark">${esc(initials(org.name))}</span>${esc(org.name)}</a>
      <nav class="site-links" aria-label="Main">${a('index.html', 'Home')}${a('services.html', 'Available Services')}${a('check-queue.html', 'Check Queue')}
        ${user ? `<a class="btn btn-primary btn-sm" href="${HOME[user.role]}">Open ${ROLE_NAME[user.role].toLowerCase()} panel</a>`
            : `${a('login.html', 'Login', true)}${a('register.html', 'Register', true)}<a class="btn btn-primary btn-sm" href="login.html?next=book-token.html">Book Your Token</a>`}
      </nav></div></div>`;
    }
    function shell(user, org, role) {
        document.getElementById('side').innerHTML = `
      <a class="brand" href="index.html"><span class="brand-mark">${esc(initials(org.name))}</span><span class="t">${esc(org.name)}</span></a>
      <nav class="rail-nav" aria-label="Panel">${MENU[role].map(([h, i, t]) => `<a href="${h}" class="${here() === h ? 'active' : ''}" ${here() === h ? 'aria-current="page"' : ''}>${icon(i)}${t}</a>`).join('')}</nav>
      <div class="rail-foot"><span class="avatar">${esc(initials(user.name))}</span><div class="who"><b>${esc(user.name)}</b><small>${ROLE_NAME[role]}</small></div>
        <button id="logoutBtn" title="Log out" aria-label="Log out">${icon('logout')}</button></div>`;
        document.getElementById('nav').innerHTML = `<button class="burger" id="burger" aria-label="Open menu">${icon('menu')}</button><span class="org">${esc(org.name)}</span><span class="role">${ROLE_NAME[role]} panel</span>`;
        const rail = document.getElementById('side'), scrim = document.createElement('div'); scrim.className = 'scrim'; document.body.appendChild(scrim);
        const toggle = open => { rail.classList.toggle('open', open); scrim.classList.toggle('on', open); };
        document.getElementById('burger').onclick = () => toggle(true); scrim.onclick = () => toggle(false);
        document.getElementById('logoutBtn').onclick = logout;
    }

    /**
     * Call first on every page.  init()            -> public page
     *                            init('CUSTOMER')  -> page that needs that role
     * Returns the logged-in user ({id,name,email,role}) or null.
     */
    async function init(role) {
        let user = null; let org = { name: 'QuickQ', type: 'General' };
        try { org = await get('/public/org'); } catch (e) { /* keep default name */ }
        try { user = await get('/auth/me'); } catch (e) { /* not logged in or server down */ }
        if (role && (!user || user.role !== role)) { location.replace('login.html'); return null; }
        if (role) shell(user, org, role); else if (document.getElementById('nav')) publicNav(user, org);
        document.querySelectorAll('[data-org]').forEach(el => { el.textContent = org.name; });
        document.querySelectorAll('[data-mark]').forEach(el => { el.textContent = initials(org.name); });
        document.title = `${document.title.split(' - ')[0]} - ${org.name}`;
        backButton();
        return user;
    }

    /* ---------- back button (every page except Home) ---------- */
    const FALLBACK = {
        'services.html': 'index.html', 'check-queue.html': 'index.html', 'login.html': 'index.html', 'register.html': 'login.html',
        'book-token.html': 'customer-dashboard.html', 'my-token.html': 'customer-dashboard.html',
        'customer-dashboard.html': 'index.html', 'staff-dashboard.html': 'index.html', 'admin-dashboard.html': 'index.html',
        'staff-records.html': 'staff-dashboard.html',
        'admin-services.html': 'admin-dashboard.html', 'admin-add-service.html': 'admin-services.html', 'admin-add-staff.html': 'admin-dashboard.html', 'admin-settings.html': 'admin-dashboard.html'
    };
    /** Goes to the previous page of this site; falls back to the logical parent page. */
    function goBack() {
        let ref = ''; try { ref = new URL(document.referrer).pathname.split('/').pop(); } catch (e) { /* no referrer */ }
        const sameSite = document.referrer && new URL(document.referrer).origin === location.origin;
        const loopy = ['login.html', 'register.html', ''].includes(ref) && here() !== 'register.html';
        if (sameSite && history.length > 1 && !loopy && ref !== here()) history.back(); else location.href = FALLBACK[here()] || 'index.html';
    }
    function backButton() {
        if (here() === 'index.html' || document.getElementById('qqBack')) return;
        const b = document.createElement('button');
        b.type = 'button'; b.id = 'qqBack'; b.className = 'btn btn-ghost btn-sm qq-back';
        b.innerHTML = `${icon('back')}Back`; b.onclick = goBack;
        const host = document.querySelector('main.page') || document.querySelector('.auth-form .inner') || document.querySelector('.wrap.section');
        if (host) host.insertBefore(b, host.firstChild);
    }
    /** Re-runs fn every few seconds so queue numbers stay current. */
    const poll = (fn, ms = 5000) => setInterval(() => { if (!document.hidden) fn(); }, ms);
    const validate = (form, extra) => { form.classList.add('was-validated'); let ok = form.checkValidity(); if (extra && !extra()) ok = false; return ok; };
    /** Puts server-side field errors (400 response) onto the matching inputs. */
    function fieldErrors(form, errors) {
        Object.entries(errors || {}).forEach(([name, msg]) => {
            const input = form.querySelector(`[name="${name}"]`); if (!input) return;
            input.setCustomValidity('server'); const fb = input.parentElement.querySelector('.invalid-feedback'); if (fb) fb.textContent = msg;
            input.addEventListener('input', () => input.setCustomValidity(''), { once: true });
        });
        form.classList.add('was-validated');
    }

    return { esc, fmtDate, today, api, get, post, put, del, icon, ticket, statusChip, riskChip, ledHTML, led, lane, skeletonRows, stateRow, emptyRow, failed, empty, message, toast, init, poll, validate, fieldErrors, HOME };
})();