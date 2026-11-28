/* LifeFlow Blood Bank – front end logic
   Change API_BASE below (or set window.LIFEFLOW_API_BASE before this script) when you deploy the backend. */
(() => {
  'use strict';

  const API_BASE = (window.LIFEFLOW_API_BASE || 'http://localhost:8080/api').replace(/\/$/, '');
  const TOKEN_KEY = 'lf_admin_token';
  const reduced = matchMedia('(prefers-reduced-motion: reduce)').matches;
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];

  /* ---------------- helpers ---------------- */
  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const group = g => esc(g).replace('-', '\u2212');
  const parseDate = iso => { const [y, m, d] = String(iso).split('-').map(Number); return new Date(y, m - 1, d); };
  const fmtDate = iso => iso ? parseDate(iso).toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' }) : '\u2014';
  const isoDate = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  const tag = (cls, text) => `<span class="tag ${cls}">${esc(text)}</span>`;

  class ApiError extends Error {
    constructor(message, status, fields) { super(message); this.status = status; this.fields = fields; }
  }

  async function api(path, { method = 'GET', body, auth = false } = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (auth) headers.Authorization = 'Bearer ' + (sessionStorage.getItem(TOKEN_KEY) || '');
    let res;
    try {
      res = await fetch(API_BASE + path, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined });
    } catch {
      throw new ApiError('Cannot reach the server. Check your connection and try again.', 0);
    }
    let data = null;
    try { data = await res.json(); } catch { /* empty body */ }
    if (!res.ok) {
      if (res.status === 401 && auth) {
        sessionStorage.removeItem(TOKEN_KEY);
        location.replace('login.html');
      }
      throw new ApiError(data?.message || data?.detail || `Request failed (${res.status})`, res.status, data?.errors);
    }
    return data;
  }

  function toast(message, type = '') {
    let wrap = $('.toast-wrap');
    if (!wrap) {
      wrap = document.createElement('div');
      wrap.className = 'toast-wrap';
      wrap.setAttribute('role', 'status');
      wrap.setAttribute('aria-live', 'polite');
      document.body.appendChild(wrap);
    }
    const t = document.createElement('div');
    t.className = 'toast ' + type;
    t.textContent = message;
    wrap.appendChild(t);
    setTimeout(() => t.remove(), 4500);
  }

  function errorText(e) {
    if (e.fields && Object.keys(e.fields).length) {
      return e.message + ' ' + Object.entries(e.fields).map(([k, v]) => `${k}: ${v}`).join('; ');
    }
    return e.message;
  }

  /* ---------------- skeleton helpers ---------------- */
  const SK_W = [70, 55, 40, 65, 50, 60, 45];
  function skelRows(cols, n) {
    let out = '';
    for (let i = 0; i < n; i++) {
      out += '<tr aria-hidden="true">';
      for (let j = 0; j < cols; j++) out += `<td><span class="sk" style="width:${SK_W[(i + j) % SK_W.length]}%"></span></td>`;
      out += '</tr>';
    }
    return out;
  }

  // copies <th> text onto each <td> so rows can stack as cards on phones
  function labelCells(table) {
    if (!table) return;
    const heads = $$('thead th', table).map(th => th.textContent.trim());
    $$('tbody tr', table).forEach(tr => {
      $$('td', tr).forEach((td, i) => { if (!td.hasAttribute('colspan') && heads[i]) td.dataset.label = heads[i]; });
    });
  }

  async function loadTable(tbody, cols, load, render, emptyMsg) {
    tbody.innerHTML = skelRows(cols, Number(tbody.dataset.skel) || 5);
    labelCells(tbody.closest('table'));
    try {
      const items = await load();
      tbody.innerHTML = items.length
        ? items.map(render).join('')
        : `<tr><td colspan="${cols}" class="empty">${esc(emptyMsg)}</td></tr>`;
      requestAnimationFrame(() => $$('.bar-fill[data-w]', tbody).forEach(b => { b.style.width = b.dataset.w + '%'; }));
    } catch (e) {
      tbody.innerHTML = `<tr><td colspan="${cols}" class="empty">${esc(e.message)} <button type="button" class="btn small" data-retry>Retry</button></td></tr>`;
      $('[data-retry]', tbody).addEventListener('click', () => loadTable(tbody, cols, load, render, emptyMsg));
    }
    labelCells(tbody.closest('table'));
  }

  /* ---------------- nav ---------------- */
  function initNav() {
    const btn = $('.menu-btn'), nav = $('#site-nav');
    if (!btn || !nav) return;
    btn.addEventListener('click', () => {
      const open = nav.classList.toggle('open');
      btn.setAttribute('aria-expanded', String(open));
    });
    addEventListener('resize', () => { if (innerWidth > 860) { nav.classList.remove('open'); btn.setAttribute('aria-expanded', 'false'); } });
  }

  /* ---------------- text reveal ---------------- */
  function initSplit() {
    $$('[data-split]').forEach(el => {
      const text = el.textContent.trim();
      el.setAttribute('aria-label', text);
      el.innerHTML = text.split(/\s+/).map((w, i) =>
        `<span class="w" aria-hidden="true"><span style="--i:${i}">${esc(w)}</span></span>`).join(' ');
    });
  }

  /* ---------------- scroll reveal ---------------- */
  function initReveal() {
    const els = $$('.reveal, [data-split]');
    if (reduced || !('IntersectionObserver' in window)) { els.forEach(e => e.classList.add('in')); return; }
    const io = new IntersectionObserver(entries => {
      entries.forEach(en => { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); } });
    }, { threshold: 0.18, rootMargin: '0px 0px -40px 0px' });
    els.forEach(e => io.observe(e));
  }

  /* ---------------- roadmap: line fills as you scroll ---------------- */
  function initRoadmap() {
    $$('.roadmap').forEach(rm => {
      const items = $$('.rm-item', rm);
      const update = () => {
        const mid = innerHeight * 0.6;
        const r = rm.getBoundingClientRect();
        const p = Math.min(1, Math.max(0, (mid - r.top) / r.height));
        rm.style.setProperty('--p', (p * 100).toFixed(1));
        items.forEach(it => {
          const n = $('.rm-node', it).getBoundingClientRect();
          it.classList.toggle('active', n.top + n.height / 2 < mid);
        });
      };
      let ticking = false;
      addEventListener('scroll', () => {
        if (!ticking) { ticking = true; requestAnimationFrame(() => { update(); ticking = false; }); }
      }, { passive: true });
      addEventListener('resize', update);
      update();
    });
  }

  function countUp(el, to) {
    const n = Number(to) || 0;
    if (reduced || n < 1) { el.textContent = n.toLocaleString('en-IN'); return; }
    const t0 = performance.now(), dur = 900;
    const step = t => {
      const k = Math.min(1, (t - t0) / dur);
      el.textContent = Math.round(n * (1 - Math.pow(1 - k, 3))).toLocaleString('en-IN');
      if (k < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  }

  /* ---------------- shared renderers ---------------- */
  const STOCK_TAG = { AVAILABLE: ['ok', 'Available'], LIMITED: ['warn', 'Limited'], LOW: ['low', 'Low'] };
  const URGENCY = {
    WITHIN_24_HOURS: ['low', 'Within 24 hours'],
    WITHIN_3_DAYS: ['warn', 'Within 3 days'],
    PLANNED_SURGERY: ['ok', 'Planned surgery']
  };

  function stockRow(s, max) {
    const [cls, label] = STOCK_TAG[s.status] || ['warn', s.status];
    const pct = max ? Math.round((s.units / max) * 100) : 0;
    return `<tr><td><strong>${group(s.bloodGroup)}</strong></td><td>${s.units}</td>
      <td><div class="bar-track"><div class="bar-fill" style="width:0" data-w="${pct}"></div></div></td>
      <td>${tag(cls, label)}</td><td>${fmtDate(s.nearestExpiry)}</td></tr>`;
  }

  function eligibility(d) {
    if (d.eligible) return tag('ok', 'Eligible');
    const w = d.waitDays;
    const text = w < 30 ? `Wait ${w} day${w === 1 ? '' : 's'}` : `Wait ${Math.ceil(w / 30)} months`;
    return tag(w <= 30 ? 'warn' : 'low', text);
  }

  /* ---------------- generic form submit ---------------- */
  function bindForm(form, { endpoint, payload, success, after }) {
    form.addEventListener('submit', async e => {
      e.preventDefault();
      if (!form.reportValidity()) return;
      const btn = $('button[type=submit]', form), label = btn.textContent;
      btn.disabled = true; btn.textContent = 'Sending\u2026';
      try {
        const res = await api(endpoint, { method: 'POST', body: payload(new FormData(form)) });
        form.reset();
        after?.(form);
        const n = document.createElement('div');
        n.className = 'notice ok'; n.setAttribute('role', 'status');
        n.textContent = success(res);
        form.before(n); n.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth', block: 'center' });
        setTimeout(() => n.remove(), 12000);
      } catch (err) {
        toast(errorText(err), 'error');
      } finally {
        btn.disabled = false; btn.textContent = label;
      }
    });
  }
  const val = (fd, k) => { const v = (fd.get(k) ?? '').toString().trim(); return v === '' ? null : v; };

  /* ---------------- pages ---------------- */
  const pages = {
    async home() {
      const ids = ['donors', 'units', 'fulfilled', 'hospitals'];
      try {
        const s = await api('/stats');
        countUp($('#s-donors'), s.donors);
        countUp($('#s-units'), s.unitsAvailable);
        countUp($('#s-fulfilled'), s.fulfilledThisMonth);
        countUp($('#s-hospitals'), s.hospitalsServed);
      } catch (e) {
        ids.forEach(k => { $('#s-' + k).textContent = '\u2014'; });
        const n = document.createElement('div');
        n.className = 'notice'; n.textContent = 'Live numbers are unavailable right now. ' + e.message;
        $('#stats').before(n);
      }
    },

    stock() {
      const tbody = $('#rows');
      loadTable(tbody, 5, async () => {
        const list = await api('/stock');
        tbody._max = Math.max(...list.map(s => s.units), 1);
        return list;
      }, s => stockRow(s, tbody._max), 'No stock records yet.');
    },

    donors() {
      loadTable($('#rows'), 6, () => api('/donors'), d =>
        `<tr><td>${esc(d.code)}</td><td><strong>${esc(d.name)}</strong></td><td>${group(d.bloodGroup)}</td>
         <td>${esc(d.city)}</td><td>${d.lastDonated ? fmtDate(d.lastDonated) : 'Never'}</td><td>${eligibility(d)}</td></tr>`,
        'No screened donors yet.');
    },

    'donor-register'() {
      const form = $('#donor-form'), today = new Date();
      const yearsAgo = n => { const d = new Date(today); d.setFullYear(d.getFullYear() - n); return isoDate(d); };
      $('#dob').max = yearsAgo(18); $('#dob').min = yearsAgo(65);
      $('#lastDonated').max = isoDate(today);
      const wrap = $('#lastWrap');
      $$('input[name=recent]', form).forEach(r => r.addEventListener('change', () => {
        const yes = form.recent.value === 'yes';
        wrap.hidden = !yes; $('#lastDonated').required = yes;
      }));
      bindForm(form, {
        endpoint: '/donors',
        after: () => { wrap.hidden = true; },
        success: () => 'Thank you! You are registered. Our staff will call you to schedule screening.',
        payload: fd => ({
          name: val(fd, 'name'), dob: val(fd, 'dob'), gender: val(fd, 'gender'),
          bloodGroup: val(fd, 'group'), weight: Number(fd.get('weight')),
          phone: val(fd, 'phone'), email: val(fd, 'email'), city: val(fd, 'city'), address: val(fd, 'address'),
          donatedRecently: fd.get('recent') === 'yes', lastDonated: val(fd, 'lastDonated')
        })
      });
    },

    'blood-request'() {
      $('#date').min = isoDate(new Date());
      bindForm($('#request-form'), {
        endpoint: '/requests',
        success: r => `Request received (ref ${r.code}). Staff will contact you on the phone number provided.`,
        payload: fd => ({
          patient: val(fd, 'patient'), age: Number(fd.get('age')), bloodGroup: val(fd, 'group'),
          units: Number(fd.get('units')), hospital: val(fd, 'hospital'), contactPerson: val(fd, 'contact'),
          phone: val(fd, 'phone'), neededBy: val(fd, 'date'), urgency: val(fd, 'urgency'), reason: val(fd, 'reason')
        })
      });
    },

    login() {
      if (sessionStorage.getItem(TOKEN_KEY)) { location.replace('admin-dashboard.html'); return; }
      const form = $('#login-form');
      form.addEventListener('submit', async e => {
        e.preventDefault();
        const btn = $('button', form); btn.disabled = true;
        try {
          const r = await api('/auth/login', { method: 'POST', body: { username: form.user.value.trim(), password: form.pass.value } });
          sessionStorage.setItem(TOKEN_KEY, r.token);
          location.href = 'admin-dashboard.html';
        } catch (err) {
          toast(err.status === 401 ? 'Wrong username or password.' : err.message, 'error');
          btn.disabled = false;
        }
      });
    },

    admin() {
      if (!sessionStorage.getItem(TOKEN_KEY)) { location.replace('login.html'); return; }
      $('#logout').addEventListener('click', async e => {
        e.preventDefault();
        try { await api('/auth/logout', { method: 'POST', auth: true }); } catch { /* ignore */ }
        sessionStorage.removeItem(TOKEN_KEY);
        location.href = 'login.html';
      });

      let stockCache = [];
      const loadSummary = async () => {
        const keys = ['totalDonors', 'unitsInStock', 'pendingRequests', 'lowGroups', 'pendingDonors'];
        keys.forEach(k => { $('#a-' + k).innerHTML = '<span class="sk sk-num"></span>'; });
        try {
          const s = await api('/admin/summary', { auth: true });
          keys.forEach(k => countUp($('#a-' + k), s[k]));
        } catch (e) { keys.forEach(k => { $('#a-' + k).textContent = '\u2014'; }); toast(e.message, 'error'); }
      };

      const act = (btn, fn) => async () => {
        btn.disabled = true;
        try { await fn(); } catch (e) { toast(e.message, 'error'); btn.disabled = false; }
      };

      const loadRequests = () => loadTable($('#req-rows'), 7, () => api('/admin/requests', { auth: true }), r => {
        const [cls, label] = URGENCY[r.urgency] || ['warn', r.urgency];
        return `<tr><td>${esc(r.code)}</td><td>${esc(r.patient)}<br><small class="hint">${esc(r.contactPerson)} \u00b7 ${esc(r.phone)}</small></td>
          <td><strong>${group(r.bloodGroup)}</strong></td><td>${r.units}</td><td>${esc(r.hospital)}</td><td>${tag(cls, label)}</td>
          <td><div class="actions"><button class="btn small" data-approve="${esc(r.id)}">Approve</button>
          <button class="btn small ghost" data-reject="${esc(r.id)}">Reject</button></div></td></tr>`;
      }, 'No pending requests.').then(() => {
        $$('[data-approve]').forEach(b => b.addEventListener('click', act(b, async () => {
          await api(`/admin/requests/${b.dataset.approve}/approve`, { method: 'PATCH', auth: true });
          toast('Request approved and stock updated.', 'ok'); refresh();
        })));
        $$('[data-reject]').forEach(b => b.addEventListener('click', act(b, async () => {
          await api(`/admin/requests/${b.dataset.reject}/reject`, { method: 'PATCH', auth: true });
          toast('Request rejected.'); refresh();
        })));
      });

      const loadDonors = () => loadTable($('#donor-rows'), 5, () => api('/admin/donors/pending', { auth: true }), d =>
        `<tr><td>${esc(d.code)}</td><td><strong>${esc(d.name)}</strong></td><td>${group(d.bloodGroup)}</td>
         <td>${esc(d.city)}<br><small class="hint">${esc(d.phone)}</small></td>
         <td><div class="actions"><button class="btn small" data-screen="${esc(d.id)}">Mark screened</button></div></td></tr>`,
        'No donors waiting for screening.').then(() => {
          $$('[data-screen]').forEach(b => b.addEventListener('click', act(b, async () => {
            await api(`/admin/donors/${b.dataset.screen}/screen`, { method: 'PATCH', auth: true });
            toast('Donor marked as screened.', 'ok'); refresh();
          })));
        });

      const stockBody = $('#stock-rows');
      const loadStock = () => loadTable(stockBody, 5, async () => {
        stockCache = await api('/stock');
        stockBody._max = Math.max(...stockCache.map(s => s.units), 1);
        return stockCache;
      }, s => stockRow(s, stockBody._max), 'No stock records.');

      function refresh() { loadSummary(); loadRequests(); loadDonors(); loadStock(); }
      refresh();

      const form = $('#stock-form');
      form.group.addEventListener('change', () => {
        const s = stockCache.find(x => x.bloodGroup === form.group.value);
        if (s) { form.units.value = s.units; form.expiry.value = s.nearestExpiry || ''; }
      });
      form.addEventListener('submit', async e => {
        e.preventDefault();
        if (!form.reportValidity()) return;
        const btn = $('button', form); btn.disabled = true;
        try {
          await api('/admin/stock/' + encodeURIComponent(form.group.value), {
            method: 'PUT', auth: true, body: { units: Number(form.units.value), nearestExpiry: form.expiry.value || null }
          });
          toast('Stock updated.', 'ok'); loadStock(); loadSummary();
        } catch (err) { toast(errorText(err), 'error'); }
        btn.disabled = false;
      });
    }
  };

  document.addEventListener('DOMContentLoaded', () => {
    initNav(); initSplit(); initReveal(); initRoadmap();
    pages[document.body.dataset.page]?.();
  });
})();
