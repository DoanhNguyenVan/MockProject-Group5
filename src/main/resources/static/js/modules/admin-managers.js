import { getCsrfHeaders } from '../core/http-client.js';

function byId(doc, id) {
  return doc ? doc.getElementById(id) : null;
}

function clearNode(node) {
  if (!node) return;
  while (node.firstChild) {
    node.removeChild(node.firstChild);
  }
  if ('textContent' in node) {
    node.textContent = '';
  }
}

function el(doc, tag, className = '', text = null) {
  const node = doc.createElement(tag);
  if (className) node.className = className;
  if (text !== null && text !== undefined) node.textContent = String(text);
  return node;
}

function fmtDate(val) {
  if (!val) return '-';
  const s = String(val);
  return s.replace('T', ' ').slice(0, 19);
}

function fmtVnd(val) {
  const num = Number(val || 0);
  if (Number.isNaN(num)) return '0 VND';
  return num.toLocaleString('en-US') + ' VND';
}

function badgeClassForStatus(status) {
  const s = String(status || '').toUpperCase();
  if (['ACTIVE', 'SUCCEEDED', 'RESOLVED', 'APPROVED', 'APPEAL_ACCEPTED', 'MANAGER_RETURNED', 'MANAGER_ASSIGNED'].includes(s)) {
    return 'bg-success';
  }
  if (['SUSPENDED', 'LOCKED', 'FAILED', 'REJECTED', 'CRITICAL', 'HIGH', 'APPEAL_REJECTED', 'OPEN'].includes(s)) {
    return 'bg-danger';
  }
  if (['PROCESSING', 'PENDING', 'UNKNOWN', 'UNKNOWN_OUTCOME', 'MEDIUM', 'ACKNOWLEDGED', 'ASSIGNMENT_REVOKED', 'MANAGER_CHANGE', 'ADMIN_TAKEOVER'].includes(s)) {
    return 'bg-warning text-dark';
  }
  return 'bg-secondary';
}

function buildCsrfHeaders(doc, base = {}) {
  const headers = { 'Content-Type': 'application/json', ...base, ...getCsrfHeaders() };
  if (doc && typeof doc.querySelector === 'function') {
    const tokenMeta = doc.querySelector('meta[name="_csrf"]');
    const headerMeta = doc.querySelector('meta[name="_csrf_header"]');
    if (tokenMeta && headerMeta) {
      const h = headerMeta.getAttribute('content') || 'X-CSRF-TOKEN';
      const t = tokenMeta.getAttribute('content') || '';
      if (t) headers[h] = t;
    }
  }
  return headers;
}

async function apiJson(fetchImpl, doc, url, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = ['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)
    ? buildCsrfHeaders(doc, options.headers || {})
    : { ...(options.headers || {}) };
  const res = await fetchImpl(url, {
    ...options,
    method,
    headers,
    credentials: 'same-origin'
  });
  let data = null;
  try {
    data = await res.json();
  } catch {
    data = null;
  }
  if (!res.ok) {
    const msg = (data && (data.message || data.error)) || `HTTP ${res.status}`;
    const err = new Error(msg);
    err.status = res.status;
    err.payload = data;
    throw err;
  }
  return data;
}

function showFlash(node, message, kind = 'success') {
  if (!node) return;
  node.className = `alert alert-${kind} py-2 small mt-2 mb-0`;
  node.textContent = message;
  node.classList.remove('d-none');
}

function hideBox(node) {
  if (!node) return;
  node.classList.add('d-none');
  node.textContent = '';
}

function showErrorBox(node, message) {
  if (!node) return;
  node.textContent = message;
  node.classList.remove('d-none');
}

export function initAdminManagerGovernanceApp(doc = globalThis.document, win = globalThis.window, fetchImpl = globalThis.fetch) {
  const root = byId(doc, 'adminManagerGovApp');
  if (!root || typeof fetchImpl !== 'function') return null;

  const state = {
    activeTab: (root.getAttribute && root.getAttribute('data-active-tab')) || (root.dataset && root.dataset.activeTab) || 'directory',
    page: 0,
    size: 20,
    totalPages: 1,
    cinemasOverview: { cinemas: [], assignmentHistory: [], eligibleManagers: [] },
    monitoringData: null,
    drillTarget: 'refunds',
    pendingSuspendTarget: null,
    pendingRevokeTarget: null,
    pendingTakeoverTarget: null,
    pendingResolveAlert: null
  };

  const preMgr = (root.getAttribute && root.getAttribute('data-preselect-manager')) || (root.dataset && root.dataset.preselectManager) || '';
  const preCin = (root.getAttribute && root.getAttribute('data-preselect-cinema')) || (root.dataset && root.dataset.preselectCinema) || '';

  const globalFlash = byId(doc, 'govGlobalFlash');

  function setActiveTab(tabName) {
    state.activeTab = tabName || 'directory';
    const tabBtns = doc.querySelectorAll('[data-tab-btn]');
    tabBtns.forEach((btn) => {
      const target = btn.getAttribute('data-tab-btn');
      if (target === state.activeTab) {
        btn.classList.add('active');
      } else {
        btn.classList.remove('active');
      }
    });
    const panels = doc.querySelectorAll('[data-tab-panel]');
    panels.forEach((panel) => {
      const target = panel.getAttribute('data-tab-panel');
      if (target === state.activeTab) {
        panel.classList.remove('d-none');
      } else {
        panel.classList.add('d-none');
      }
    });
  }

  function populateSelectOptions(selectEl, items, valueKey, labelFn, emptyLabel) {
    if (!selectEl) return;
    const prev = selectEl.value;
    clearNode(selectEl);
    if (emptyLabel !== null && emptyLabel !== undefined) {
      const opt = el(doc, 'option', '', emptyLabel);
      opt.value = '';
      selectEl.appendChild(opt);
    }
    for (const item of items) {
      const opt = el(doc, 'option', '', labelFn(item));
      opt.value = String(item[valueKey]);
      selectEl.appendChild(opt);
    }
    if (prev) selectEl.value = prev;
  }

  async function loadSummary() {
    const data = await apiJson(fetchImpl, doc, '/api/admin/managers/summary');
    const mapping = [
      ['sumTotalManagers', data.totalManagers],
      ['sumActiveManagers', data.activeManagers],
      ['sumSuspendedManagers', data.suspendedManagers],
      ['sumUnassignedManagers', data.unassignedManagers],
      ['sumCinemasWithoutManager', data.cinemasWithoutActiveManager],
      ['sumManagersPendingRefunds', data.managersWithPendingRefunds],
      ['sumManagersPayoutIssues', data.managersWithUnresolvedPayoutIssues],
      ['sumManagersOpenAlerts', data.managersWithOpenAlerts]
    ];
    for (const [id, val] of mapping) {
      const node = byId(doc, id);
      if (node) node.textContent = String(val ?? 0);
    }
    return data;
  }

  async function loadCinemasAndFilters() {
    const data = await apiJson(fetchImpl, doc, '/api/admin/managers/cinemas');
    state.cinemasOverview = data || { cinemas: [], assignmentHistory: [], eligibleManagers: [] };
    const cinemas = state.cinemasOverview.cinemas || [];
    const managers = state.cinemasOverview.eligibleManagers || [];

    populateSelectOptions(byId(doc, 'dirCinemaFilter'), cinemas, 'cinemaId', (c) => c.cinemaName, 'All Cinemas');
    populateSelectOptions(byId(doc, 'monCinemaFilter'), cinemas, 'cinemaId', (c) => c.cinemaName, 'All Cinemas');
    populateSelectOptions(byId(doc, 'alertCinemaFilter'), cinemas, 'cinemaId', (c) => c.cinemaName, 'All Cinemas');
    populateSelectOptions(byId(doc, 'assignCinemaSelect'), cinemas, 'cinemaId', (c) => c.cinemaName, null);
    populateSelectOptions(
      byId(doc, 'createMgrCinemaId'),
      cinemas.filter((c) => !c.hasActiveManager),
      'cinemaId',
      (c) => `${c.cinemaName} (No Manager)`,
      '-- Create Unassigned Manager --'
    );
    populateSelectOptions(
      byId(doc, 'assignManagerSelect'),
      managers,
      'userId',
      (m) => `${m.fullName} (${m.currentCinemaName || 'Unassigned'})`,
      null
    );
    populateSelectOptions(
      byId(doc, 'monManagerFilter'),
      managers,
      'userId',
      (m) => `${m.fullName} — ${m.email}`,
      'All Managers'
    );

    if (preMgr && byId(doc, 'monManagerFilter')) {
      byId(doc, 'monManagerFilter').value = String(preMgr);
    }
    if (preCin && byId(doc, 'monCinemaFilter')) {
      byId(doc, 'monCinemaFilter').value = String(preCin);
    }

    renderCinemaAssignmentsMatrix();
    return data;
  }

  function renderCinemaAssignmentsMatrix() {
    const tbody = byId(doc, 'cinemaAssignmentsTableBody');
    if (!tbody) return;
    clearNode(tbody);
    const cinemas = state.cinemasOverview.cinemas || [];
    if (!cinemas.length) {
      const tr = el(doc, 'tr');
      const td = el(doc, 'td', 'text-center text-secondary py-3', 'No cinema data available.');
      td.colSpan = 7;
      tr.appendChild(td);
      tbody.appendChild(tr);
      return;
    }
    for (const c of cinemas) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'fw-semibold text-white', `${c.cinemaName} (${c.city || '-'})`));

      const mgrText = (c.activeManagers && c.activeManagers.length)
        ? c.activeManagers.map((m) => `${m.fullName} (${m.email})`).join(', ')
        : 'No Active Manager';
      tr.appendChild(el(doc, 'td', (c.activeManagers && c.activeManagers.length) ? 'text-info' : 'text-warning', mgrText));
      tr.appendChild(el(doc, 'td', 'small', c.operationalOwner || '-'));

      const tdStatus = el(doc, 'td');
      tdStatus.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(c.assignmentStatus)}`, c.assignmentStatus || '-'));
      tr.appendChild(tdStatus);

      const wl = c.workload || {};
      const pendingWork = (wl.pendingRefunds || 0) + (wl.underVerification || 0) + (wl.waitingCustomerInfo || 0) + (wl.awaitingPayout || 0);
      tr.appendChild(el(doc, 'td', 'small', `Refunds: ${pendingWork} | Appeals: ${wl.pendingAppeals || 0} | Incidents: ${wl.activeIncidents || 0}`));

      const payoutReconcile = (wl.processingPayouts || 0) + (wl.unknownPayouts || 0) + (wl.failedPayouts || 0);
      tr.appendChild(el(doc, 'td', payoutReconcile > 0 ? 'text-warning fw-semibold small' : 'small text-secondary',
        `PROC:${wl.processingPayouts || 0} UNK:${wl.unknownPayouts || 0} FAIL:${wl.failedPayouts || 0}`));

      const tdAct = el(doc, 'td');
      const wrap = el(doc, 'div', 'd-flex gap-1 flex-wrap');
      const btnAssign = el(doc, 'button', 'btn btn-xs btn-sm btn-outline-info', c.hasActiveManager ? 'Replace Manager' : 'Assign Manager');
      btnAssign.type = 'button';
      btnAssign.addEventListener('click', () => openAssignModal(c.cinemaId, Boolean(c.hasActiveManager)));
      wrap.appendChild(btnAssign);

      if (c.activeAssignmentId) {
        const btnRevoke = el(doc, 'button', 'btn btn-xs btn-sm btn-outline-danger', 'Revoke');
        btnRevoke.type = 'button';
        btnRevoke.addEventListener('click', () => openRevokeModal(c.activeAssignmentId, c.cinemaName, mgrText));
        wrap.appendChild(btnRevoke);
      }
      tdAct.appendChild(wrap);
      tr.appendChild(tdAct);
      tbody.appendChild(tr);
    }
  }

  async function loadHandovers() {
    const rows = await apiJson(fetchImpl, doc, '/api/admin/managers/handovers');
    const tbody = byId(doc, 'handoversTableBody');
    if (!tbody) return rows;
    clearNode(tbody);
    if (!rows || !rows.length) {
      const tr = el(doc, 'tr');
      const td = el(doc, 'td', 'text-center text-secondary py-3', 'No handover events found.');
      td.colSpan = 8;
      tr.appendChild(td);
      tbody.appendChild(tr);
      return rows;
    }
    for (const h of rows) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'font-monospace small text-info', h.handoverCode));
      tr.appendChild(el(doc, 'td', 'small', fmtDate(h.effectiveAt)));
      tr.appendChild(el(doc, 'td', 'fw-semibold', h.cinemaName));
      const tdType = el(doc, 'td');
      tdType.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(h.handoverType)}`, h.handoverType));
      tr.appendChild(tdType);
      const fromName = h.outgoingManagerName || 'Vacant / No Manager';
      const toName = h.incomingManagerName || (h.incomingAdminName ? `Admin: ${h.incomingAdminName}` : 'Pending Takeover');
      tr.appendChild(el(doc, 'td', 'small', `${fromName} → ${toName}`));
      tr.appendChild(el(doc, 'td', 'small', h.performedByAdminName || '-'));
      const wlText = `PR:${h.pendingRefundsCount} UV:${h.underVerificationCount} WI:${h.waitingInfoCount} AP:${h.awaitingPayoutCount} | APP:${h.pendingAppealsCount} INC:${h.activeIncidentsCount} | PAY(P/U/F):${h.processingPayoutsCount}/${h.unknownPayoutsCount}/${h.failedPayoutsCount}`;
      tr.appendChild(el(doc, 'td', 'small font-monospace', wlText));
      tr.appendChild(el(doc, 'td', 'small text-secondary', h.reason));
      tbody.appendChild(tr);
    }
    return rows;
  }

  async function loadDirectory() {
    const params = new URLSearchParams();
    const search = byId(doc, 'dirSearchInput')?.value?.trim();
    const cinemaId = byId(doc, 'dirCinemaFilter')?.value;
    const acc = byId(doc, 'dirAccountStatusFilter')?.value;
    const assign = byId(doc, 'dirAssignmentStatusFilter')?.value;
    const pendingOnly = Boolean(byId(doc, 'dirPendingIssuesOnly')?.checked);
    if (search) params.set('search', search);
    if (cinemaId) params.set('cinemaId', cinemaId);
    if (acc) params.set('accountStatus', acc);
    if (assign) params.set('assignmentStatus', assign);
    if (pendingOnly) params.set('pendingIssuesOnly', 'true');
    params.set('page', String(state.page));
    params.set('size', String(state.size));

    const data = await apiJson(fetchImpl, doc, `/api/admin/managers?${params.toString()}`);
    const tbody = byId(doc, 'managerDirectoryTableBody');
    if (!tbody) return data;
    clearNode(tbody);

    const rows = data.content || [];
    state.totalPages = Math.max(1, data.totalPages || 1);
    const pgInfo = byId(doc, 'dirPaginationInfo');
    if (pgInfo) {
      pgInfo.textContent = `Page ${(data.number || 0) + 1} / ${state.totalPages} (Total ${data.totalElements ?? rows.length} Managers)`;
    }

    if (!rows.length) {
      const tr = el(doc, 'tr');
      const td = el(doc, 'td', 'text-center text-secondary py-3', 'No managers match the selected filters.');
      td.colSpan = 11;
      tr.appendChild(td);
      tbody.appendChild(tr);
      return data;
    }

    for (const r of rows) {
      const tr = el(doc, 'tr');
      // 1. Name & ID
      const tdName = el(doc, 'td');
      const link = el(doc, 'a', 'fw-semibold text-info text-decoration-none', r.fullName);
      link.href = `/admin/managers/${r.userId}`;
      tdName.appendChild(link);
      tdName.appendChild(el(doc, 'div', 'small text-secondary', `#${r.userId}`));
      tr.appendChild(tdName);
      // 2. Contact
      const tdContact = el(doc, 'td', 'small');
      tdContact.appendChild(el(doc, 'div', '', r.email));
      tdContact.appendChild(el(doc, 'div', 'text-secondary', r.phone || '-'));
      tr.appendChild(tdContact);
      // 3. Assigned Cinema
      tr.appendChild(el(doc, 'td', r.assignedCinemaName ? 'fw-semibold text-light' : 'text-warning small', r.assignedCinemaName || 'Unassigned'));
      // 4. Assignment Status
      const tdAssign = el(doc, 'td');
      tdAssign.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(r.assignmentStatus)}`, r.assignmentStatus));
      tr.appendChild(tdAssign);
      // 5. Account Status
      const tdAcc = el(doc, 'td');
      tdAcc.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(r.accountStatus)}`, r.accountStatus));
      tr.appendChild(tdAcc);
      // 6. Pending Refunds
      tr.appendChild(el(doc, 'td', 'text-center', String(r.pendingRefundsCount ?? 0)));
      // 7. Pending Appeals
      tr.appendChild(el(doc, 'td', 'text-center', String(r.pendingAppealsCount ?? 0)));
      // 8. Payout Issues
      tr.appendChild(el(doc, 'td', (r.payoutIssuesCount || 0) > 0 ? 'text-center text-warning fw-bold' : 'text-center', String(r.payoutIssuesCount ?? 0)));
      // 9. Open Alerts
      tr.appendChild(el(doc, 'td', (r.openAlertsCount || 0) > 0 ? 'text-center text-danger fw-bold' : 'text-center', String(r.openAlertsCount ?? 0)));
      // 10. Last Login
      tr.appendChild(el(doc, 'td', 'small text-secondary', fmtDate(r.lastLoginAt)));
      // 11. Actions
      const tdActions = el(doc, 'td');
      const wrap = el(doc, 'div', 'd-flex gap-1 flex-wrap');
      const btnView = el(doc, 'a', 'btn btn-sm btn-outline-light', 'Profile');
      btnView.href = `/admin/managers/${r.userId}`;
      wrap.appendChild(btnView);

      const isActive = String(r.accountStatus).toUpperCase() === 'ACTIVE';
      if (isActive) {
        const btnAssign = el(doc, 'button', 'btn btn-sm btn-outline-info', r.assignedCinemaId ? 'Reassign' : 'Assign');
        btnAssign.type = 'button';
        btnAssign.addEventListener('click', () => openAssignModal(r.assignedCinemaId || '', false, r.userId));
        wrap.appendChild(btnAssign);

        const btnSusp = el(doc, 'button', 'btn btn-sm btn-outline-danger', 'Suspend');
        btnSusp.type = 'button';
        btnSusp.addEventListener('click', () => openSuspendModal(r, 'SUSPEND'));
        wrap.appendChild(btnSusp);
      } else {
        const btnReact = el(doc, 'button', 'btn btn-sm btn-outline-success', 'Reactivate');
        btnReact.type = 'button';
        btnReact.addEventListener('click', () => openSuspendModal(r, 'REACTIVATE'));
        wrap.appendChild(btnReact);
      }
      tdActions.appendChild(wrap);
      tr.appendChild(tdActions);

      tbody.appendChild(tr);
    }
    return data;
  }

  async function loadReplacementCinemas() {
    const rows = await apiJson(fetchImpl, doc, '/api/admin/managers/replacement-cinemas');
    const tbody = byId(doc, 'replacementCinemasTableBody');
    if (!tbody) return rows;
    clearNode(tbody);
    if (!rows || !rows.length) {
      const tr = el(doc, 'tr');
      const td = el(doc, 'td', 'text-center text-success py-3', 'All cinemas currently have active managers assigned.');
      td.colSpan = 9;
      tr.appendChild(td);
      tbody.appendChild(tr);
      return rows;
    }
    for (const c of rows) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'fw-semibold text-white', `${c.cinemaName} (#${c.cinemaId})`));
      tr.appendChild(el(doc, 'td', 'small', c.formerManagerName || '-'));
      const tdUn = el(doc, 'td', 'small');
      tdUn.appendChild(el(doc, 'div', '', c.assignmentStatus || 'UNASSIGNED'));
      tdUn.appendChild(el(doc, 'div', 'text-secondary', fmtDate(c.unassignedAt)));
      tr.appendChild(tdUn);
      tr.appendChild(el(doc, 'td', 'text-center fw-semibold text-warning', String(c.pendingRefundsCount ?? 0)));
      tr.appendChild(el(doc, 'td', 'text-center', String(c.pendingAppealsCount ?? 0)));
      tr.appendChild(el(doc, 'td', 'text-center', String(c.activeIncidentsCount ?? 0)));
      const refs = (c.preservedPayoutReferences || []).join(', ');
      tr.appendChild(el(doc, 'td', 'small font-monospace', `${c.reconciliationPayoutsCount ?? 0}${refs ? ' [' + refs + ']' : ''}`));
      const tdTake = el(doc, 'td', 'small');
      if (c.adminTakeoverActive) {
        tdTake.appendChild(el(doc, 'span', 'badge bg-success mb-1', 'ADMIN TAKEOVER ACTIVE'));
        tdTake.appendChild(el(doc, 'div', 'text-light', `${c.adminTakeoverByName || 'Admin'} • ${fmtDate(c.adminTakeoverAt)}`));
      } else {
        tdTake.appendChild(el(doc, 'span', 'badge bg-warning text-dark', 'AWAITING ADMIN TAKEOVER'));
      }
      tr.appendChild(tdTake);

      const tdAct = el(doc, 'td');
      const wrap = el(doc, 'div', 'd-flex gap-1 flex-wrap');
      if (!c.adminTakeoverActive) {
        const btnTake = el(doc, 'button', 'btn btn-sm btn-warning text-dark fw-semibold', 'Take Over Operations');
        btnTake.type = 'button';
        btnTake.addEventListener('click', () => openTakeoverModal(c));
        wrap.appendChild(btnTake);
      } else {
        const linkQueue = el(doc, 'a', 'btn btn-sm btn-success', 'Open Refund Queue');
        linkQueue.href = `/admin/refunds?cinemaId=${c.cinemaId}`;
        wrap.appendChild(linkQueue);
      }
      const btnAssign = el(doc, 'button', 'btn btn-sm btn-outline-info', 'Assign Manager');
      btnAssign.type = 'button';
      btnAssign.addEventListener('click', () => openAssignModal(c.cinemaId, false));
      wrap.appendChild(btnAssign);
      tdAct.appendChild(wrap);
      tr.appendChild(tdAct);
      tbody.appendChild(tr);
    }
    return rows;
  }

  function renderMonitoringDrilldown(target) {
    state.drillTarget = target || 'refunds';
    doc.querySelectorAll('[data-drill-btn]').forEach((btn) => {
      if (btn.getAttribute('data-drill-btn') === state.drillTarget) btn.classList.add('active');
      else btn.classList.remove('active');
    });

    const data = state.monitoringData || {};
    const thead = byId(doc, 'monDrilldownTableHead');
    const tbody = byId(doc, 'monDrilldownTableBody');
    const title = byId(doc, 'monDrilldownTitle');
    if (!thead || !tbody) return;
    clearNode(thead);
    clearNode(tbody);

    const rowHeaders = (cols) => {
      const tr = el(doc, 'tr');
      cols.forEach((c) => tr.appendChild(el(doc, 'th', '', c)));
      thead.appendChild(tr);
    };

    if (state.drillTarget === 'refunds') {
      if (title) title.textContent = 'Refund Requests Detail (Monitoring Drill-down)';
      rowHeaders(['Request Code', 'Cinema', 'Customer', 'Status', 'Payout', 'Amount', 'Created At', 'Link']);
      const list = data.refunds || [];
      if (!list.length) {
        const tr = el(doc, 'tr');
        const td = el(doc, 'td', 'text-center text-secondary py-2', 'No matching refund requests.');
        td.colSpan = 8;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      for (const r of list) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small', r.requestCode));
        tr.appendChild(el(doc, 'td', 'small', r.cinemaName));
        tr.appendChild(el(doc, 'td', 'small', r.customerName));
        tr.appendChild(el(doc, 'td', 'small', r.requestStatus));
        tr.appendChild(el(doc, 'td', 'small', r.payoutStatus || '-'));
        tr.appendChild(el(doc, 'td', 'small', fmtVnd(r.amountVnd)));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(r.createdAt)));
        const tdL = el(doc, 'td');
        const a = el(doc, 'a', 'btn btn-sm btn-outline-info', 'Details');
        a.href = r.targetUrl || `/admin/refunds?refundId=${r.id}`;
        tdL.appendChild(a);
        tr.appendChild(tdL);
        tbody.appendChild(tr);
      }
    } else if (state.drillTarget === 'payouts') {
      if (title) title.textContent = 'PayOS Payout Transactions (Monitoring Drill-down)';
      rowHeaders(['Reference ID', 'Refund Code', 'Amount', 'Status', 'Transaction State', 'Initiated At', 'Link']);
      const list = data.payouts || [];
      if (!list.length) {
        const tr = el(doc, 'tr');
        const td = el(doc, 'td', 'text-center text-secondary py-2', 'No PayOS Payout transactions.');
        td.colSpan = 7;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      for (const p of list) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small text-warning', p.referenceId));
        tr.appendChild(el(doc, 'td', 'font-monospace small', p.refundRequestCode || '-'));
        tr.appendChild(el(doc, 'td', 'small', fmtVnd(p.amountVnd)));
        tr.appendChild(el(doc, 'td', 'small', p.status));
        tr.appendChild(el(doc, 'td', 'small', p.transactionState || '-'));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(p.initiatedAt)));
        const tdL = el(doc, 'td');
        const a = el(doc, 'a', 'btn btn-sm btn-outline-info', 'View Refund');
        a.href = p.targetUrl || '/admin/refunds';
        tdL.appendChild(a);
        tr.appendChild(tdL);
        tbody.appendChild(tr);
      }
    } else if (state.drillTarget === 'appeals') {
      if (title) title.textContent = 'Appeals Detail (Monitoring Drill-down)';
      rowHeaders(['Appeal Code', 'Refund Code', 'Status', 'Submitted At', 'Link']);
      const list = data.appeals || [];
      if (!list.length) {
        const tr = el(doc, 'tr');
        const td = el(doc, 'td', 'text-center text-secondary py-2', 'No appeals found.');
        td.colSpan = 5;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      for (const ap of list) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small', ap.appealCode));
        tr.appendChild(el(doc, 'td', 'font-monospace small', ap.refundRequestCode || '-'));
        tr.appendChild(el(doc, 'td', 'small', ap.status));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(ap.submittedAt)));
        const tdL = el(doc, 'td');
        const a = el(doc, 'a', 'btn btn-sm btn-outline-info', 'Open Appeal');
        a.href = ap.targetUrl || '/admin/appeals';
        tdL.appendChild(a);
        tr.appendChild(tdL);
        tbody.appendChild(tr);
      }
    } else if (state.drillTarget === 'incidents') {
      if (title) title.textContent = 'Cinema Incidents Detail (Monitoring Drill-down)';
      rowHeaders(['Incident Code', 'Title', 'Status', 'Created At', 'Link']);
      const list = data.incidents || [];
      if (!list.length) {
        const tr = el(doc, 'tr');
        const td = el(doc, 'td', 'text-center text-secondary py-2', 'No incidents found.');
        td.colSpan = 5;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      for (const inc of list) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small', inc.incidentCode));
        tr.appendChild(el(doc, 'td', 'small', inc.title));
        tr.appendChild(el(doc, 'td', 'small', inc.status));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(inc.createdAt)));
        const tdL = el(doc, 'td');
        const a = el(doc, 'a', 'btn btn-sm btn-outline-info', 'Incident');
        a.href = inc.targetUrl || '/admin/incidents';
        tdL.appendChild(a);
        tr.appendChild(tdL);
        tbody.appendChild(tr);
      }
    } else {
      if (title) title.textContent = 'Manager Handover History';
      rowHeaders(['Handover Code', 'Cinema', 'Type', 'From -> To', 'Timestamp', 'Reason']);
      const list = data.handovers || [];
      for (const h of list) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small', h.handoverCode));
        tr.appendChild(el(doc, 'td', 'small', h.cinemaName));
        tr.appendChild(el(doc, 'td', 'small', h.handoverType));
        tr.appendChild(el(doc, 'td', 'small', `${h.outgoingManagerName || '-'} → ${h.incomingManagerName || h.incomingAdminName || '-'}`));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(h.effectiveAt)));
        tr.appendChild(el(doc, 'td', 'small', h.reason));
        tbody.appendChild(tr);
      }
    }
  }

  async function loadMonitoring() {
    const params = new URLSearchParams();
    const mgrId = byId(doc, 'monManagerFilter')?.value;
    const cinId = byId(doc, 'monCinemaFilter')?.value;
    const fromD = byId(doc, 'monFromDate')?.value;
    const toD = byId(doc, 'monToDate')?.value;
    const payState = byId(doc, 'monPayoutState')?.value;
    if (mgrId) params.set('managerId', mgrId);
    if (cinId) params.set('cinemaId', cinId);
    if (fromD) params.set('fromDate', fromD);
    if (toD) params.set('toDate', toD);
    if (payState) params.set('payoutState', payState);

    const data = await apiJson(fetchImpl, doc, `/api/admin/managers/monitoring?${params.toString()}`);
    state.monitoringData = data;
    const sum = data.summary || {};
    if (byId(doc, 'monMetricRefunds')) {
      byId(doc, 'monMetricRefunds').textContent = `${sum.refundWorkload ?? 0} / ${sum.refundActivityTotal ?? 0}`;
    }
    if (byId(doc, 'monMetricPayouts')) {
      byId(doc, 'monMetricPayouts').textContent = `${sum.successfulPayouts ?? 0} / ${sum.failedPayouts ?? 0} / ${(sum.processingPayouts || 0) + (sum.unknownPayouts || 0)}`;
    }
    if (byId(doc, 'monMetricAppeals')) {
      byId(doc, 'monMetricAppeals').textContent = String(sum.appealWorkload ?? 0);
    }
    if (byId(doc, 'monMetricIncidentsHandovers')) {
      byId(doc, 'monMetricIncidentsHandovers').textContent = `${sum.incidentActivity ?? 0} / ${sum.handoverEvents ?? 0}`;
    }
    renderMonitoringDrilldown(state.drillTarget);
    return data;
  }

  async function loadAlerts() {
    const params = new URLSearchParams();
    const status = byId(doc, 'alertStatusFilter')?.value;
    const severity = byId(doc, 'alertSeverityFilter')?.value;
    const alertType = byId(doc, 'alertTypeFilter')?.value;
    const cinemaId = byId(doc, 'alertCinemaFilter')?.value;
    if (status) params.set('status', status);
    if (severity) params.set('severity', severity);
    if (alertType) params.set('alertType', alertType);
    if (cinemaId) params.set('cinemaId', cinemaId);

    const rows = await apiJson(fetchImpl, doc, `/api/admin/managers/alerts?${params.toString()}`);
    const tbody = byId(doc, 'alertsTableBody');
    if (!tbody) return rows;
    clearNode(tbody);

    if (!rows || !rows.length) {
      const tr = el(doc, 'tr');
      const td = el(doc, 'td', 'text-center text-secondary py-3', 'No matching anomaly alerts.');
      td.colSpan = 7;
      tr.appendChild(td);
      tbody.appendChild(tr);
      return rows;
    }

    for (const a of rows) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'font-monospace small text-warning', a.alertCode));
      const tdType = el(doc, 'td', 'small');
      tdType.appendChild(el(doc, 'div', 'fw-semibold', a.alertType));
      tdType.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(a.severity)}`, a.severity));
      tr.appendChild(tdType);
      tr.appendChild(el(doc, 'td', 'small', `${a.cinemaName || '-'} / ${a.managerName || '-'}`));
      const tdDesc = el(doc, 'td', 'small');
      tdDesc.appendChild(el(doc, 'div', 'fw-semibold text-white', a.title));
      tdDesc.appendChild(el(doc, 'div', 'text-secondary', a.description));
      tr.appendChild(tdDesc);
      tr.appendChild(el(doc, 'td', 'small', fmtDate(a.detectedAt)));
      const tdSt = el(doc, 'td');
      tdSt.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(a.status)}`, a.status));
      tr.appendChild(tdSt);

      const tdAct = el(doc, 'td');
      const wrap = el(doc, 'div', 'd-flex gap-1 flex-wrap');
      if (a.targetUrl) {
        const link = el(doc, 'a', 'btn btn-sm btn-outline-light', 'Inspect');
        link.href = a.targetUrl;
        wrap.appendChild(link);
      }
      if (a.status === 'OPEN' || a.status === 'ACKNOWLEDGED') {
        const btnRes = el(doc, 'button', 'btn btn-sm btn-outline-info', 'Resolve');
        btnRes.type = 'button';
        btnRes.addEventListener('click', () => openResolveAlertModal(a));
        wrap.appendChild(btnRes);
      }
      tdAct.appendChild(wrap);
      tr.appendChild(tdAct);
      tbody.appendChild(tr);
    }
    return rows;
  }

  async function loadHandoverPreview(cinemaId) {
    if (!cinemaId) return null;
    const preview = await apiJson(fetchImpl, doc, `/api/admin/managers/handover-preview?cinemaId=${cinemaId}`);
    const outEl = byId(doc, 'handoverPreviewOutgoing');
    const gridEl = byId(doc, 'handoverPreviewWorkloadGrid');
    const refsEl = byId(doc, 'handoverPreviewRefs');
    const noteEl = byId(doc, 'handoverPreviewSafetyNote');
    const outMgrs = (preview.outgoingManagers || []).map((m) => `${m.fullName} (${m.email})`).join(', ');
    if (outEl) outEl.textContent = `Current Manager: ${outMgrs || 'No Active Manager'}`;
    const wl = preview.workload || {};
    if (gridEl) {
      gridEl.textContent = `Pending Refunds: ${wl.pendingRefunds || 0} | Under Verification: ${wl.underVerification || 0} | Waiting Info: ${wl.waitingCustomerInfo || 0} | Awaiting Payout: ${wl.awaitingPayout || 0} | Appeals: ${wl.pendingAppeals || 0} | Incidents: ${wl.activeIncidents || 0} | PROCESSING: ${wl.processingPayouts || 0} | UNKNOWN: ${wl.unknownPayouts || 0} | FAILED: ${wl.failedPayouts || 0}`;
    }
    const refs = preview.preservedPayoutReferences || [];
    if (refsEl) refsEl.textContent = refs.length ? `Preserved PayOS Reference IDs: ${refs.join(', ')}` : 'No in-flight PayOS Payouts.';
    if (noteEl) noteEl.textContent = preview.safetyNote || '';
    return preview;
  }

  function openCreateManagerModal() {
    hideBox(byId(doc, 'createMgrError'));
    if (byId(doc, 'createMgrFullName')) byId(doc, 'createMgrFullName').value = '';
    if (byId(doc, 'createMgrEmail')) byId(doc, 'createMgrEmail').value = '';
    if (byId(doc, 'createMgrPhone')) byId(doc, 'createMgrPhone').value = '';
    if (byId(doc, 'createMgrPassword')) byId(doc, 'createMgrPassword').value = '';
    if (byId(doc, 'createMgrReason')) byId(doc, 'createMgrReason').value = '';
    byId(doc, 'createManagerModal')?.classList.remove('d-none');
  }

  async function openAssignModal(cinemaId = '', replaceExisting = false, managerId = '') {
    hideBox(byId(doc, 'assignModalError'));
    const cSel = byId(doc, 'assignCinemaSelect');
    const mSel = byId(doc, 'assignManagerSelect');
    const rChk = byId(doc, 'assignReplaceCheckbox');
    if (cSel && cinemaId) cSel.value = String(cinemaId);
    if (mSel && managerId) mSel.value = String(managerId);
    if (rChk) rChk.checked = Boolean(replaceExisting);
    if (byId(doc, 'assignReasonInput')) byId(doc, 'assignReasonInput').value = '';
    byId(doc, 'assignManagerModal')?.classList.remove('d-none');
    const targetCin = (cSel && cSel.value) || cinemaId;
    if (targetCin) await loadHandoverPreview(targetCin);
  }

  function openRevokeModal(assignmentId, cinemaName, mgrLabel) {
    state.pendingRevokeTarget = assignmentId;
    hideBox(byId(doc, 'revokeModalError'));
    if (byId(doc, 'revokeSummaryText')) {
      byId(doc, 'revokeSummaryText').textContent = `Revoke assignment #${assignmentId} at ${cinemaName} (${mgrLabel}). The cinema will await Admin takeover or a new Manager assignment.`;
    }
    if (byId(doc, 'revokeReasonInput')) byId(doc, 'revokeReasonInput').value = '';
    byId(doc, 'revokeAssignmentModal')?.classList.remove('d-none');
  }

  function openSuspendModal(managerRow, action) {
    state.pendingSuspendTarget = { userId: managerRow.userId, action };
    hideBox(byId(doc, 'suspendModalError'));
    if (byId(doc, 'suspendModalTitle')) {
      byId(doc, 'suspendModalTitle').textContent = action === 'SUSPEND'
        ? `Suspend Manager ${managerRow.fullName}`
        : `Reactivate Manager ${managerRow.fullName}`;
    }
    if (byId(doc, 'suspendTargetSummary')) {
      byId(doc, 'suspendTargetSummary').textContent = action === 'SUSPEND'
        ? 'On suspension: Login session is immediately disabled, all ACTIVE assignments end, and in-flight PayOS references are preserved.'
        : 'Restores ACTIVE status. Note: If the previous cinema already has a new Manager, stale assignments are cleared automatically (clearedStaleAssignment).';
    }
    if (byId(doc, 'suspendReasonInput')) byId(doc, 'suspendReasonInput').value = '';
    byId(doc, 'suspendReactivateModal')?.classList.remove('d-none');
  }

  function openTakeoverModal(cinemaRow) {
    state.pendingTakeoverTarget = cinemaRow;
    hideBox(byId(doc, 'cinemaTakeoverError'));
    if (byId(doc, 'cinemaTakeoverSummary')) {
      byId(doc, 'cinemaTakeoverSummary').textContent = `Cinema: ${cinemaRow.cinemaName} • Pending Refunds: ${cinemaRow.pendingRefundsCount} • Appeals: ${cinemaRow.pendingAppealsCount} • Incidents: ${cinemaRow.activeIncidentsCount}`;
    }
    if (byId(doc, 'cinemaTakeoverReason')) byId(doc, 'cinemaTakeoverReason').value = '';
    byId(doc, 'cinemaTakeoverModal')?.classList.remove('d-none');
  }

  function openResolveAlertModal(alertRow) {
    state.pendingResolveAlert = alertRow;
    hideBox(byId(doc, 'resolveAlertError'));
    if (byId(doc, 'resolveAlertSummary')) {
      byId(doc, 'resolveAlertSummary').textContent = `${alertRow.alertCode} — ${alertRow.title}`;
    }
    if (byId(doc, 'resolveAlertStatus')) byId(doc, 'resolveAlertStatus').value = 'RESOLVED';
    if (byId(doc, 'resolveAlertNote')) byId(doc, 'resolveAlertNote').value = '';
    byId(doc, 'resolveAlertModal')?.classList.remove('d-none');
  }

  async function reloadAll() {
    await Promise.all([
      loadSummary(),
      loadCinemasAndFilters(),
      loadDirectory(),
      loadHandovers(),
      loadReplacementCinemas(),
      loadMonitoring(),
      loadAlerts()
    ]);
  }

  // Wire tab buttons & drill-down buttons
  doc.querySelectorAll('[data-tab-btn]').forEach((btn) => {
    btn.addEventListener('click', () => setActiveTab(btn.getAttribute('data-tab-btn')));
  });
  doc.querySelectorAll('[data-drill-target], [data-drill-btn]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const target = btn.getAttribute('data-drill-target') || btn.getAttribute('data-drill-btn');
      renderMonitoringDrilldown(target);
    });
  });

  byId(doc, 'btnRefreshGovernance')?.addEventListener('click', () => reloadAll().catch((e) => showFlash(globalFlash, e.message, 'danger')));
  byId(doc, 'btnOpenCreateManager')?.addEventListener('click', openCreateManagerModal);
  byId(doc, 'btnOpenGlobalAssign')?.addEventListener('click', () => openAssignModal('', false, ''));
  byId(doc, 'assignCinemaSelect')?.addEventListener('change', (e) => loadHandoverPreview(e.target.value).catch(() => {}));

  byId(doc, 'btnDirFilter')?.addEventListener('click', () => { state.page = 0; loadDirectory().catch((e) => showFlash(globalFlash, e.message, 'danger')); });
  byId(doc, 'btnDirReset')?.addEventListener('click', () => {
    if (byId(doc, 'dirSearchInput')) byId(doc, 'dirSearchInput').value = '';
    if (byId(doc, 'dirCinemaFilter')) byId(doc, 'dirCinemaFilter').value = '';
    if (byId(doc, 'dirAccountStatusFilter')) byId(doc, 'dirAccountStatusFilter').value = '';
    if (byId(doc, 'dirAssignmentStatusFilter')) byId(doc, 'dirAssignmentStatusFilter').value = '';
    if (byId(doc, 'dirPendingIssuesOnly')) byId(doc, 'dirPendingIssuesOnly').checked = false;
    state.page = 0;
    loadDirectory().catch(() => {});
  });
  byId(doc, 'btnDirPrev')?.addEventListener('click', () => { if (state.page > 0) { state.page -= 1; loadDirectory().catch(() => {}); } });
  byId(doc, 'btnDirNext')?.addEventListener('click', () => { if (state.page + 1 < state.totalPages) { state.page += 1; loadDirectory().catch(() => {}); } });

  byId(doc, 'btnMonFilter')?.addEventListener('click', () => loadMonitoring().catch((e) => showFlash(globalFlash, e.message, 'danger')));
  byId(doc, 'btnMonReset')?.addEventListener('click', () => {
    if (byId(doc, 'monManagerFilter')) byId(doc, 'monManagerFilter').value = '';
    if (byId(doc, 'monCinemaFilter')) byId(doc, 'monCinemaFilter').value = '';
    if (byId(doc, 'monFromDate')) byId(doc, 'monFromDate').value = '';
    if (byId(doc, 'monToDate')) byId(doc, 'monToDate').value = '';
    if (byId(doc, 'monPayoutState')) byId(doc, 'monPayoutState').value = '';
    loadMonitoring().catch(() => {});
  });

  byId(doc, 'btnAlertFilter')?.addEventListener('click', () => loadAlerts().catch((e) => showFlash(globalFlash, e.message, 'danger')));
  byId(doc, 'btnAlertScanNow')?.addEventListener('click', async () => {
    try {
      const res = await apiJson(fetchImpl, doc, '/api/admin/managers/alerts/scan', { method: 'POST' });
      await reloadAll();
      showFlash(globalFlash, `Anomaly scan completed (${res.count ?? 0} alert(s) listed).`, 'info');
    } catch (e) {
      showFlash(globalFlash, e.message, 'danger');
    }
  });

  // Modal Cancel / Submit bindings
  byId(doc, 'btnCreateMgrCancel')?.addEventListener('click', () => byId(doc, 'createManagerModal')?.classList.add('d-none'));
  byId(doc, 'btnCreateMgrSubmit')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'createMgrError'));
      await apiJson(fetchImpl, doc, '/api/admin/managers', {
        method: 'POST',
        body: JSON.stringify({
          fullName: byId(doc, 'createMgrFullName')?.value || '',
          email: byId(doc, 'createMgrEmail')?.value || '',
          phone: byId(doc, 'createMgrPhone')?.value || '',
          password: byId(doc, 'createMgrPassword')?.value || '',
          cinemaId: byId(doc, 'createMgrCinemaId')?.value || null,
          reason: byId(doc, 'createMgrReason')?.value || ''
        })
      });
      byId(doc, 'createManagerModal')?.classList.add('d-none');
      await reloadAll();
      showFlash(globalFlash, 'Manager account created successfully.', 'success');
    } catch (e) {
      showErrorBox(byId(doc, 'createMgrError'), e.message);
    }
  });

  byId(doc, 'btnAssignCancel')?.addEventListener('click', () => byId(doc, 'assignManagerModal')?.classList.add('d-none'));
  byId(doc, 'btnAssignConfirm')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'assignModalError'));
      const replaceExisting = Boolean(byId(doc, 'assignReplaceCheckbox')?.checked);
      const endpoint = replaceExisting ? '/api/admin/managers/change' : '/api/admin/managers/assign';
      const res = await apiJson(fetchImpl, doc, endpoint, {
        method: 'POST',
        body: JSON.stringify({
          cinemaId: byId(doc, 'assignCinemaSelect')?.value,
          managerId: byId(doc, 'assignManagerSelect')?.value,
          replaceExisting,
          reason: byId(doc, 'assignReasonInput')?.value || ''
        })
      });
      byId(doc, 'assignManagerModal')?.classList.add('d-none');
      await reloadAll();
      showFlash(globalFlash, `Assignment / Handover succeeded (${res.handoverCode || res.handoverType}).`, 'success');
    } catch (e) {
      showErrorBox(byId(doc, 'assignModalError'), e.message);
    }
  });

  byId(doc, 'btnRevokeCancel')?.addEventListener('click', () => byId(doc, 'revokeAssignmentModal')?.classList.add('d-none'));
  byId(doc, 'btnRevokeConfirm')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'revokeModalError'));
      const res = await apiJson(fetchImpl, doc, `/api/admin/managers/assignments/${state.pendingRevokeTarget}/revoke`, {
        method: 'POST',
        body: JSON.stringify({ reason: byId(doc, 'revokeReasonInput')?.value || '' })
      });
      byId(doc, 'revokeAssignmentModal')?.classList.add('d-none');
      await reloadAll();
      showFlash(globalFlash, `Assignment revoked (${res.handoverCode}).`, 'warning');
    } catch (e) {
      showErrorBox(byId(doc, 'revokeModalError'), e.message);
    }
  });

  byId(doc, 'btnSuspendCancel')?.addEventListener('click', () => byId(doc, 'suspendReactivateModal')?.classList.add('d-none'));
  byId(doc, 'btnSuspendConfirm')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'suspendModalError'));
      const tgt = state.pendingSuspendTarget;
      if (!tgt) return;
      const endpoint = tgt.action === 'SUSPEND'
        ? `/api/admin/managers/${tgt.userId}/suspend`
        : `/api/admin/managers/${tgt.userId}/reactivate`;
      await apiJson(fetchImpl, doc, endpoint, {
        method: 'POST',
        body: JSON.stringify({ reason: byId(doc, 'suspendReasonInput')?.value || '' })
      });
      byId(doc, 'suspendReactivateModal')?.classList.add('d-none');
      await reloadAll();
      showFlash(globalFlash, tgt.action === 'SUSPEND' ? 'Manager suspended and active cinema assignments revoked.' : 'Manager account reactivated.', 'success');
    } catch (e) {
      showErrorBox(byId(doc, 'suspendModalError'), e.message);
    }
  });

  byId(doc, 'btnCinemaTakeoverCancel')?.addEventListener('click', () => byId(doc, 'cinemaTakeoverModal')?.classList.add('d-none'));
  byId(doc, 'btnCinemaTakeoverConfirm')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'cinemaTakeoverError'));
      const c = state.pendingTakeoverTarget;
      if (!c) return;
      const res = await apiJson(fetchImpl, doc, `/api/admin/managers/replacement-cinemas/${c.cinemaId}/take-over`, {
        method: 'POST',
        body: JSON.stringify({ reason: byId(doc, 'cinemaTakeoverReason')?.value || '' })
      });
      byId(doc, 'cinemaTakeoverModal')?.classList.add('d-none');
      await reloadAll();
      showFlash(globalFlash, `Admin took over operations for ${c.cinemaName} (${res.handoverCode}).`, 'success');
    } catch (e) {
      showErrorBox(byId(doc, 'cinemaTakeoverError'), e.message);
    }
  });

  byId(doc, 'btnResolveAlertCancel')?.addEventListener('click', () => byId(doc, 'resolveAlertModal')?.classList.add('d-none'));
  byId(doc, 'btnResolveAlertConfirm')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'resolveAlertError'));
      const a = state.pendingResolveAlert;
      if (!a) return;
      await apiJson(fetchImpl, doc, `/api/admin/managers/alerts/${a.id}/resolve`, {
        method: 'POST',
        body: JSON.stringify({
          status: byId(doc, 'resolveAlertStatus')?.value || 'RESOLVED',
          resolutionNote: byId(doc, 'resolveAlertNote')?.value || ''
        })
      });
      byId(doc, 'resolveAlertModal')?.classList.add('d-none');
      await reloadAll();
      showFlash(globalFlash, `Updated anomaly alert status ${a.alertCode}.`, 'success');
    } catch (e) {
      showErrorBox(byId(doc, 'resolveAlertError'), e.message);
    }
  });

  setActiveTab(state.activeTab);
  const ready = reloadAll().catch((e) => showFlash(globalFlash, e.message, 'danger'));

  return {
    ready,
    reloadAll,
    setActiveTab,
    openCreateManagerModal,
    openAssignModal,
    openRevokeModal,
    openSuspendModal,
    openTakeoverModal,
    openResolveAlertModal,
    renderMonitoringDrilldown
  };
}

export function initAdminManagerProfileApp(doc = globalThis.document, win = globalThis.window, fetchImpl = globalThis.fetch) {
  const root = byId(doc, 'managerProfileApp');
  if (!root || typeof fetchImpl !== 'function') return null;

  const managerId = (root.getAttribute && root.getAttribute('data-manager-id')) || (root.dataset && root.dataset.managerId);
  const flash = byId(doc, 'profileFlash');
  let profileData = null;
  let cinemas = [];
  let modalMode = null;

  function renderKvTile(parent, label, value, highlightCls = 'text-white') {
    const col = el(doc, 'div', 'col-6 col-md-3');
    const card = el(doc, 'div', 'p-2 rounded border border-secondary bg-black bg-opacity-25 h-100');
    card.appendChild(el(doc, 'div', 'text-secondary small', label));
    card.appendChild(el(doc, 'div', `fw-semibold ${highlightCls}`, value ?? '-'));
    col.appendChild(card);
    parent.appendChild(col);
  }

  async function loadProfile() {
    const [profile, cinOverview] = await Promise.all([
      apiJson(fetchImpl, doc, `/api/admin/managers/${managerId}`),
      apiJson(fetchImpl, doc, '/api/admin/managers/cinemas')
    ]);
    profileData = profile;
    cinemas = cinOverview.cinemas || [];

    const acc = profile.account || {};
    const linkMon = byId(doc, 'btnProfileMonitoringLink');
    if (linkMon) linkMon.href = `/admin/manager-monitoring?managerId=${acc.userId}`;
    const btnSusp = byId(doc, 'btnProfileSuspendReactivate');
    if (btnSusp) {
      btnSusp.textContent = String(acc.accountStatus).toUpperCase() === 'ACTIVE' ? 'Suspend Manager' : 'Reactivate Manager';
    }

    // Section A
    const secA = byId(doc, 'profileAccountDetails');
    if (secA) {
      clearNode(secA);
      renderKvTile(secA, 'User ID', `#${acc.userId}`);
      renderKvTile(secA, 'Full Name', acc.fullName, 'text-info');
      renderKvTile(secA, 'Email', acc.email);
      renderKvTile(secA, 'Phone Number', acc.phone || '-');
      renderKvTile(secA, 'Role', acc.role);
      renderKvTile(secA, 'Account Status', acc.accountStatus, acc.accountStatus === 'ACTIVE' ? 'text-success' : 'text-danger');
      renderKvTile(secA, 'Assigned Cinema', acc.assignedCinemaName || 'Unassigned', 'text-warning');
      renderKvTile(secA, 'Last Login / Created At', `${fmtDate(acc.lastLoginAt)} | ${fmtDate(acc.createdAt)}`);
    }

    // Section B
    const secB = byId(doc, 'profileAssignmentsBody');
    if (secB) {
      clearNode(secB);
      const assigns = profile.assignments || [];
      if (!assigns.length) {
        const tr = el(doc, 'tr');
        const td = el(doc, 'td', 'text-center text-secondary py-2', 'No cinema assignment history.');
        td.colSpan = 8;
        tr.appendChild(td);
        secB.appendChild(tr);
      } else {
        for (const a of assigns) {
          const tr = el(doc, 'tr');
          tr.appendChild(el(doc, 'td', 'small', `#${a.id}`));
          tr.appendChild(el(doc, 'td', 'fw-semibold', a.cinemaName));
          const tdS = el(doc, 'td');
          tdS.appendChild(el(doc, 'span', `badge ${badgeClassForStatus(a.status)}`, a.status));
          tr.appendChild(tdS);
          tr.appendChild(el(doc, 'td', 'small', fmtDate(a.effectiveStartAt)));
          tr.appendChild(el(doc, 'td', 'small', fmtDate(a.effectiveEndAt)));
          tr.appendChild(el(doc, 'td', 'small', `${a.assignedByAdminName || '-'} / ${a.endedByAdminName || '-'}`));
          tr.appendChild(el(doc, 'td', 'small', a.endReason || a.assignmentReason || '-'));
          const tdAct = el(doc, 'td');
          if (a.status === 'ACTIVE') {
            const btnRev = el(doc, 'button', 'btn btn-sm btn-outline-danger', 'Revoke');
            btnRev.type = 'button';
            btnRev.addEventListener('click', () => openModal('REVOKE', a));
            tdAct.appendChild(btnRev);
          } else {
            tdAct.textContent = '-';
          }
          tr.appendChild(tdAct);
          secB.appendChild(tr);
        }
      }
    }

    // Section C
    const secC = byId(doc, 'profilePerformanceGrid');
    if (secC) {
      clearNode(secC);
      const perf = profile.performance || {};
      renderKvTile(secC, 'Refund Requests Received', perf.refundRequestsReceived ?? 0);
      renderKvTile(secC, 'Verified / Processed', perf.refundRequestsProcessed ?? 0);
      renderKvTile(secC, 'Approved', perf.approvedRefunds ?? 0, 'text-success');
      renderKvTile(secC, 'Rejected', perf.rejectedRefunds ?? 0, 'text-danger');
      renderKvTile(secC, 'Payouts Succeeded', perf.successfulPayouts ?? 0, 'text-success');
      renderKvTile(secC, 'Payouts Failed', perf.failedPayouts ?? 0, 'text-danger');
      renderKvTile(secC, 'Payout PROCESSING / UNKNOWN', `${perf.processingPayouts ?? 0} / ${perf.unknownPayouts ?? 0}`, 'text-warning');
      renderKvTile(secC, 'Appeals / Incidents Resolved', `${perf.appealsResolved ?? 0}/${perf.appealsSubmitted ?? 0} | ${perf.incidentsResolved ?? 0}/${perf.incidentsCreated ?? 0}`);
    }

    // Section D
    const secDSum = byId(doc, 'profileFinancialSummary');
    const secDRefs = byId(doc, 'profilePayoutRefsBody');
    const fin = profile.financial || {};
    if (secDSum) {
      clearNode(secDSum);
      renderKvTile(secDSum, 'Total Approved Refunds', fmtVnd(fin.totalApprovedRefundVnd), 'text-info');
      renderKvTile(secDSum, 'Total PayOS Paid', fmtVnd(fin.totalPaidVnd), 'text-success');
      renderKvTile(secDSum, 'Outstanding Payout', fmtVnd(fin.outstandingPayoutVnd), 'text-warning');
      renderKvTile(secDSum, 'Failed / Unresolved TX & PayOS Fees', `${fin.failedOrUnresolvedTransactionsCount ?? 0} TX | Fee ${fmtVnd(fin.providerFeesVnd)}`);
    }
    if (secDRefs) {
      clearNode(secDRefs);
      for (const p of fin.payoutReferences || []) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small text-warning', p.referenceId));
        tr.appendChild(el(doc, 'td', 'font-monospace small', p.refundRequestCode || '-'));
        tr.appendChild(el(doc, 'td', 'small', fmtVnd(p.amountVnd)));
        tr.appendChild(el(doc, 'td', 'small', p.status));
        tr.appendChild(el(doc, 'td', 'small', p.transactionState || '-'));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(p.initiatedAt)));
        secDRefs.appendChild(tr);
      }
    }

    // Section E
    const auditAlerts = profile.auditAndAlerts || {};
    const alertsBody = byId(doc, 'profileAlertsBody');
    if (alertsBody) {
      clearNode(alertsBody);
      for (const al of auditAlerts.alerts || []) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small text-warning', al.alertCode));
        tr.appendChild(el(doc, 'td', 'small', `${al.alertType || ''} (${al.severity || ''})`));
        tr.appendChild(el(doc, 'td', 'small', al.title));
        tr.appendChild(el(doc, 'td', 'small', al.status));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(al.detectedAt)));
        alertsBody.appendChild(tr);
      }
    }
    const hoBody = byId(doc, 'profileHandoversBody');
    if (hoBody) {
      clearNode(hoBody);
      for (const h of auditAlerts.handovers || []) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'font-monospace small', h.handoverCode));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(h.effectiveAt)));
        tr.appendChild(el(doc, 'td', 'small', h.cinemaName));
        tr.appendChild(el(doc, 'td', 'small', h.handoverType));
        tr.appendChild(el(doc, 'td', 'small', h.reason));
        hoBody.appendChild(tr);
      }
    }
    const logBody = byId(doc, 'profileAuditLogsBody');
    if (logBody) {
      clearNode(logBody);
      for (const l of auditAlerts.auditLogs || []) {
        const tr = el(doc, 'tr');
        tr.appendChild(el(doc, 'td', 'small', `#${l.id}`));
        tr.appendChild(el(doc, 'td', 'small', `${l.entityType} / ${l.eventType}`));
        tr.appendChild(el(doc, 'td', 'small', l.actorRole || '-'));
        tr.appendChild(el(doc, 'td', 'small', fmtDate(l.createdAt)));
        tr.appendChild(el(doc, 'td', 'small font-monospace', l.detailsJson || '{}'));
        logBody.appendChild(tr);
      }
    }
    return profile;
  }

  let revokePayload = null;
  function openModal(mode, extra = null) {
    modalMode = mode;
    revokePayload = extra;
    hideBox(byId(doc, 'profileModalError'));
    if (byId(doc, 'profileModalReason')) byId(doc, 'profileModalReason').value = '';
    const cinWrap = byId(doc, 'profileModalCinemaWrap');
    const acc = profileData?.account || {};

    if (mode === 'ASSIGN') {
      if (byId(doc, 'profileModalTitle')) byId(doc, 'profileModalTitle').textContent = `Assign / Reassign Cinema for ${acc.fullName || ''}`;
      if (byId(doc, 'profileModalDesc')) byId(doc, 'profileModalDesc').textContent = 'If the target cinema already has another manager, select "Replace current cinema manager" to record a safe handover.';
      cinWrap?.classList.remove('d-none');
      const sel = byId(doc, 'profileModalCinemaSelect');
      if (sel) {
        clearNode(sel);
        cinemas.forEach((c) => {
          const opt = el(doc, 'option', '', `${c.cinemaName}${c.hasActiveManager ? ' (Has Active Manager)' : ''}`);
          opt.value = String(c.cinemaId);
          sel.appendChild(opt);
        });
      }
    } else if (mode === 'REVOKE') {
      cinWrap?.classList.add('d-none');
      if (byId(doc, 'profileModalTitle')) byId(doc, 'profileModalTitle').textContent = `Revoke Assignment #${extra?.id}`;
      if (byId(doc, 'profileModalDesc')) byId(doc, 'profileModalDesc').textContent = `Revoke cinema authority at ${extra?.cinemaName || ''}.`;
    } else {
      cinWrap?.classList.add('d-none');
      const isActive = String(acc.accountStatus).toUpperCase() === 'ACTIVE';
      modalMode = isActive ? 'SUSPEND' : 'REACTIVATE';
      if (byId(doc, 'profileModalTitle')) byId(doc, 'profileModalTitle').textContent = isActive ? `Suspend ${acc.fullName}` : `Reactivate ${acc.fullName}`;
      if (byId(doc, 'profileModalDesc')) byId(doc, 'profileModalDesc').textContent = isActive
        ? 'Disables login access, revokes ACTIVE assignments, and preserves in-flight PayOS payout transactions.'
        : 'Restores ACTIVE status and clears stale assignments if the former cinema already has a new Manager.';
    }
    byId(doc, 'profileActionModal')?.classList.remove('d-none');
  }

  byId(doc, 'btnProfileAssignChange')?.addEventListener('click', () => openModal('ASSIGN'));
  byId(doc, 'btnProfileSuspendReactivate')?.addEventListener('click', () => openModal('TOGGLE_STATUS'));
  byId(doc, 'btnProfileModalCancel')?.addEventListener('click', () => byId(doc, 'profileActionModal')?.classList.add('d-none'));
  byId(doc, 'btnProfileModalConfirm')?.addEventListener('click', async () => {
    try {
      hideBox(byId(doc, 'profileModalError'));
      const reason = byId(doc, 'profileModalReason')?.value || '';
      if (modalMode === 'ASSIGN') {
        const replaceExisting = Boolean(byId(doc, 'profileModalReplaceCheck')?.checked);
        await apiJson(fetchImpl, doc, replaceExisting ? '/api/admin/managers/change' : '/api/admin/managers/assign', {
          method: 'POST',
          body: JSON.stringify({
            managerId: Number(managerId),
            cinemaId: Number(byId(doc, 'profileModalCinemaSelect')?.value),
            replaceExisting,
            reason
          })
        });
      } else if (modalMode === 'REVOKE' && revokePayload) {
        await apiJson(fetchImpl, doc, `/api/admin/managers/assignments/${revokePayload.id}/revoke`, {
          method: 'POST',
          body: JSON.stringify({ reason })
        });
      } else if (modalMode === 'SUSPEND') {
        await apiJson(fetchImpl, doc, `/api/admin/managers/${managerId}/suspend`, {
          method: 'POST',
          body: JSON.stringify({ reason })
        });
      } else if (modalMode === 'REACTIVATE') {
        await apiJson(fetchImpl, doc, `/api/admin/managers/${managerId}/reactivate`, {
          method: 'POST',
          body: JSON.stringify({ reason })
        });
      }
      byId(doc, 'profileActionModal')?.classList.add('d-none');
      await loadProfile();
      showFlash(flash, 'Administrative action completed successfully.', 'success');
    } catch (e) {
      showErrorBox(byId(doc, 'profileModalError'), e.message);
    }
  });

  const ready = loadProfile().catch((e) => showFlash(flash, e.message, 'danger'));
  return { ready, loadProfile, openModal };
}

if (typeof document !== 'undefined') {
  const boot = () => {
    initAdminManagerGovernanceApp(document, window, fetch);
    initAdminManagerProfileApp(document, window, fetch);
  };
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
}
