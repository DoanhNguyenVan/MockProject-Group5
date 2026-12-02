import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { initAdminManagerGovernanceApp, initAdminManagerProfileApp } from '../../src/main/resources/static/js/modules/admin-managers.js';

function createFakeElement(tag, id = '') {
  const listeners = {};
  const attrs = {};
  let ownText = '';
  const el = {
    tagName: String(tag || 'DIV').toUpperCase(),
    id,
    value: '',
    href: '',
    colSpan: 1,
    disabled: false,
    checked: false,
    type: '',
    className: '',
    dataset: {},
    children: [],
    style: {},
    get firstChild() {
      return el.children[0] || null;
    },
    get textContent() {
      if (!el.children.length) return ownText;
      const childText = el.children.map((c) => c.textContent || '').filter(Boolean).join(' ');
      return ownText && childText ? `${ownText} ${childText}` : (ownText || childText);
    },
    set textContent(v) {
      ownText = v === null || v === undefined ? '' : String(v);
      el.children = [];
    },
    setAttribute(k, v) {
      attrs[k] = String(v);
    },
    getAttribute(k) {
      return Object.prototype.hasOwnProperty.call(attrs, k) ? attrs[k] : null;
    },
    appendChild(child) {
      el.children.push(child);
      return child;
    },
    removeChild(child) {
      el.children = el.children.filter((c) => c !== child);
      return child;
    },
    classList: {
      add(...cls) {
        const cur = new Set(el.className.split(/\s+/).filter(Boolean));
        cls.forEach((c) => cur.add(c));
        el.className = Array.from(cur).join(' ');
      },
      remove(...cls) {
        const cur = new Set(el.className.split(/\s+/).filter(Boolean));
        cls.forEach((c) => cur.delete(c));
        el.className = Array.from(cur).join(' ');
      },
      contains(c) {
        return el.className.split(/\s+/).includes(c);
      }
    },
    addEventListener(evt, fn) {
      listeners[evt] = listeners[evt] || [];
      listeners[evt].push(fn);
    },
    async trigger(evt, eventObj = {}) {
      for (const fn of listeners[evt] || []) {
        await fn({ target: el, preventDefault() {}, ...eventObj });
      }
    }
  };
  return el;
}

function createFakeDoc(ids = [], queryMap = {}) {
  const byIdMap = {};
  for (const id of ids) {
    byIdMap[id] = createFakeElement('div', id);
  }
  return {
    createElement(tag) {
      return createFakeElement(tag);
    },
    getElementById(id) {
      return byIdMap[id] || null;
    },
    querySelector(sel) {
      return (queryMap._single && queryMap._single[sel]) || null;
    },
    querySelectorAll(sel) {
      return queryMap[sel] || [];
    },
    map: byIdMap
  };
}

test('Static template & JS security verification for Stage 10 Admin Manager Governance UI', () => {
  const shellHtml = fs.readFileSync('src/main/resources/templates/admin/fragments/admin-shell.html', 'utf8');
  const managersHtml = fs.readFileSync('src/main/resources/templates/admin/managers.html', 'utf8');
  const profileHtml = fs.readFileSync('src/main/resources/templates/admin/manager-profile.html', 'utf8');
  const jsSource = fs.readFileSync('src/main/resources/static/js/modules/admin-managers.js', 'utf8');

  // Strict DOM safety: zero HTML injection sinks
  assert.equal(/\binnerHTML\b|\bouterHTML\b|\binsertAdjacentHTML\b/.test(jsSource), false, 'admin-managers.js must not contain innerHTML/outerHTML/insertAdjacentHTML');

  // Sidebar navigation preserves admin-shell and exposes all 5 governance links
  for (const href of ['/admin/managers', '/admin/manager-assignments', '/admin/replacement-operations', '/admin/manager-monitoring', '/admin/anomaly-alerts']) {
    assert.ok(shellHtml.includes(href), `Sidebar missing link ${href}`);
  }

  // 8 summary cards in managers.html
  const cardMatches = managersHtml.match(/data-summary-card="/g) || [];
  assert.equal(cardMatches.length, 8, 'Must render 8 summary KPI cards');

  // 11 columns in Manager Directory table
  const dirTableSection = managersHtml.slice(managersHtml.indexOf('id="managerDirectoryTable"'), managersHtml.indexOf('id="managerDirectoryTableBody"'));
  const thCount = (dirTableSection.match(/<th>/g) || []).length;
  assert.equal(thCount, 11, 'Manager Directory table must have 11 columns');

  // 5 sections A-E in manager-profile.html
  for (const sec of ['account', 'assignments', 'performance', 'financial', 'audit-alerts']) {
    assert.ok(profileHtml.includes(`data-profile-section="${sec}"`), `Profile missing section ${sec}`);
  }
});

test('Interactive Admin Manager Governance UI renders KPIs, 11-col directory, handover preview, takeover, monitoring drill-down & alert resolution', async () => {
  const allIds = [
    'adminManagerGovApp', 'govGlobalFlash',
    'sumTotalManagers', 'sumActiveManagers', 'sumSuspendedManagers', 'sumUnassignedManagers',
    'sumCinemasWithoutManager', 'sumManagersPendingRefunds', 'sumManagersPayoutIssues', 'sumManagersOpenAlerts',
    'dirSearchInput', 'dirCinemaFilter', 'dirAccountStatusFilter', 'dirAssignmentStatusFilter', 'dirPendingIssuesOnly',
    'btnDirFilter', 'btnDirReset', 'managerDirectoryTableBody', 'dirPaginationInfo', 'btnDirPrev', 'btnDirNext',
    'btnOpenGlobalAssign', 'cinemaAssignmentsTableBody', 'handoversTableBody',
    'replacementCinemasTableBody',
    'monManagerFilter', 'monCinemaFilter', 'monFromDate', 'monToDate', 'monPayoutState', 'btnMonFilter', 'btnMonReset',
    'monMetricRefunds', 'monMetricPayouts', 'monMetricAppeals', 'monMetricIncidentsHandovers',
    'monDrilldownTitle', 'monDrilldownTableHead', 'monDrilldownTableBody',
    'alertStatusFilter', 'alertSeverityFilter', 'alertTypeFilter', 'alertCinemaFilter', 'btnAlertFilter', 'btnAlertScanNow', 'alertsTableBody',
    'createManagerModal', 'createMgrFullName', 'createMgrEmail', 'createMgrPhone', 'createMgrPassword', 'createMgrCinemaId', 'createMgrReason', 'createMgrError', 'btnCreateMgrCancel', 'btnCreateMgrSubmit',
    'assignManagerModal', 'assignModalTitle', 'assignCinemaSelect', 'assignManagerSelect',
    'handoverPreviewOutgoing', 'handoverPreviewWorkloadGrid', 'handoverPreviewRefs', 'handoverPreviewSafetyNote',
    'assignReplaceCheckbox', 'assignReasonInput', 'assignModalError', 'btnAssignCancel', 'btnAssignConfirm',
    'revokeAssignmentModal', 'revokeSummaryText', 'revokeReasonInput', 'revokeModalError', 'btnRevokeCancel', 'btnRevokeConfirm',
    'suspendReactivateModal', 'suspendModalTitle', 'suspendTargetSummary', 'suspendReasonInput', 'suspendModalError', 'btnSuspendCancel', 'btnSuspendConfirm',
    'cinemaTakeoverModal', 'cinemaTakeoverSummary', 'cinemaTakeoverReason', 'cinemaTakeoverError', 'btnCinemaTakeoverCancel', 'btnCinemaTakeoverConfirm',
    'resolveAlertModal', 'resolveAlertSummary', 'resolveAlertStatus', 'resolveAlertNote', 'resolveAlertError', 'btnResolveAlertCancel', 'btnResolveAlertConfirm'
  ];

  const tabBtns = ['directory', 'assignments', 'replacements', 'monitoring', 'alerts'].map((t) => {
    const b = createFakeElement('button');
    b.setAttribute('data-tab-btn', t);
    return b;
  });
  const tabPanels = ['directory', 'assignments', 'replacements', 'monitoring', 'alerts'].map((t) => {
    const p = createFakeElement('div');
    p.setAttribute('data-tab-panel', t);
    return p;
  });

  const csrfToken = createFakeElement('meta');
  csrfToken.setAttribute('content', 'csrf-gov-test');
  const csrfHeader = createFakeElement('meta');
  csrfHeader.setAttribute('content', 'X-CSRF-TOKEN');

  const doc = createFakeDoc(allIds, {
    '[data-tab-btn]': tabBtns,
    '[data-tab-panel]': tabPanels,
    '[data-drill-target], [data-drill-btn]': [],
    '[data-drill-btn]': [],
    _single: { 'meta[name="_csrf"]': csrfToken, 'meta[name="_csrf_header"]': csrfHeader }
  });
  doc.map.adminManagerGovApp.setAttribute('data-active-tab', 'directory');

  const apiCalls = [];
  const mockFetch = async (url, opts = {}) => {
    apiCalls.push({ url, method: opts.method || 'GET', body: opts.body || null, headers: opts.headers || {} });
    const respond = (payload) => ({ ok: true, status: 200, async json() { return payload; } });

    if (url.startsWith('/api/admin/managers/summary')) {
      return respond({
        totalManagers: 5, activeManagers: 3, suspendedManagers: 1, unassignedManagers: 1,
        cinemasWithoutActiveManager: 1, managersWithPendingRefunds: 2,
        managersWithUnresolvedPayoutIssues: 1, managersWithOpenAlerts: 1
      });
    }
    if (url.startsWith('/api/admin/managers/cinemas')) {
      return respond({
        cinemas: [
          { cinemaId: 10, cinemaName: 'BOX My Dinh', city: 'Ha Noi', hasActiveManager: true, activeManagers: [{ userId: 2, fullName: 'Tran A', email: 'a@box.vn' }], operationalOwner: 'Quản lý rạp (Tran A)', assignmentStatus: 'ACTIVE', activeAssignmentId: 91, workload: { pendingRefunds: 2, processingPayouts: 1, unknownPayouts: 0, failedPayouts: 0, pendingAppeals: 1, activeIncidents: 0 } },
          { cinemaId: 20, cinemaName: 'BOX Cau Giay', city: 'Ha Noi', hasActiveManager: false, activeManagers: [], operationalOwner: 'Chờ Admin tiếp quản', assignmentStatus: 'SUSPENDED', workload: {} }
        ],
        eligibleManagers: [{ userId: 2, fullName: 'Tran A', email: 'a@box.vn', currentCinemaName: 'BOX My Dinh' }]
      });
    }
    if (url.startsWith('/api/admin/managers/handovers')) {
      return respond([{ handoverCode: 'HO-2026-001', effectiveAt: '2026-12-01T10:00:00', cinemaName: 'BOX My Dinh', handoverType: 'MANAGER_ASSIGNED', incomingManagerName: 'Tran A', performedByAdminName: 'Admin', pendingRefundsCount: 1, underVerificationCount: 0, waitingInfoCount: 0, awaitingPayoutCount: 0, pendingAppealsCount: 0, activeIncidentsCount: 0, processingPayoutsCount: 1, unknownPayoutsCount: 0, failedPayoutsCount: 0, reason: 'Initial assign' }]);
    }
    if (url.startsWith('/api/admin/managers/replacement-cinemas/20/take-over')) {
      return respond({ takeover: { active: true }, handoverCode: 'HO-TAKEOVER-20' });
    }
    if (url.startsWith('/api/admin/managers/replacement-cinemas')) {
      return respond([{ cinemaId: 20, cinemaName: 'BOX Cau Giay', formerManagerName: 'Le B', assignmentStatus: 'SUSPENDED', unassignedAt: '2026-12-01T09:00:00', pendingRefundsCount: 3, pendingAppealsCount: 1, activeIncidentsCount: 1, reconciliationPayoutsCount: 1, preservedPayoutReferences: ['PAYOUT-REF-999'], adminTakeoverActive: false }]);
    }
    if (url.startsWith('/api/admin/managers/monitoring')) {
      return respond({
        summary: { refundWorkload: 2, refundActivityTotal: 4, successfulPayouts: 3, failedPayouts: 1, processingPayouts: 1, unknownPayouts: 0, appealWorkload: 1, incidentActivity: 2, handoverEvents: 1 },
        refunds: [{ id: 501, requestCode: 'RFD-501', cinemaName: 'BOX My Dinh', customerName: 'Khach A', requestStatus: 'PENDING_REVIEW', payoutStatus: 'NONE', amountVnd: 12000000, createdAt: '2026-12-01T11:00:00', targetUrl: '/admin/refunds?refundId=501' }],
        payouts: [{ id: 801, referenceId: 'PAYOUT-REF-801', refundRequestCode: 'RFD-501', amountVnd: 12000000, status: 'SUCCEEDED', transactionState: 'SUCCEEDED', initiatedAt: '2026-12-01T11:05:00', targetUrl: '/admin/refunds?refundId=501' }],
        appeals: [], incidents: [], handovers: []
      });
    }
    if (url.startsWith('/api/admin/managers/alerts/scan')) {
      return respond({ count: 1, alerts: [] });
    }
    if (url.startsWith('/api/admin/managers/alerts/77/resolve')) {
      return respond({ id: 77, status: 'RESOLVED' });
    }
    if (url.startsWith('/api/admin/managers/alerts')) {
      return respond([{ id: 77, alertCode: 'ANM-77', alertType: 'UNAUTHORIZED_ACCESS_ATTEMPT', severity: 'HIGH', cinemaName: 'BOX My Dinh', managerName: 'Tran A', title: 'Truy cap trai phep', description: 'Blocked 403', detectedAt: '2026-12-01T12:00:00', status: 'OPEN', targetUrl: '/admin/managers/2' }]);
    }
    if (url.startsWith('/api/admin/managers/handover-preview')) {
      return respond({ outgoingManagers: [{ fullName: 'Tran A', email: 'a@box.vn' }], workload: { pendingRefunds: 2, processingPayouts: 1 }, preservedPayoutReferences: ['PAYOUT-REF-801'], safetyNote: 'Preserved original PayOS referenceId' });
    }
    if (url.startsWith('/api/admin/managers?')) {
      return respond({
        number: 0, totalPages: 1, totalElements: 1,
        content: [{
          userId: 2, fullName: 'Tran A', email: 'a@box.vn', phone: '0901',
          assignedCinemaId: 10, assignedCinemaName: 'BOX My Dinh', assignmentStatus: 'ACTIVE',
          accountStatus: 'ACTIVE', pendingRefundsCount: 2, pendingAppealsCount: 1,
          payoutIssuesCount: 1, openAlertsCount: 1, lastLoginAt: '2026-12-01T08:00:00'
        }]
      });
    }
    return respond({});
  };

  const app = initAdminManagerGovernanceApp(doc, {}, mockFetch);
  await app.ready;

  // Verify 8 summary counters populated
  assert.equal(doc.map.sumTotalManagers.textContent, '5');
  assert.equal(doc.map.sumCinemasWithoutManager.textContent, '1');
  assert.equal(doc.map.sumManagersOpenAlerts.textContent, '1');

  // Verify 11 columns rendered in Directory row
  assert.equal(doc.map.managerDirectoryTableBody.children.length, 1);
  assert.equal(doc.map.managerDirectoryTableBody.children[0].children.length, 11);

  // Verify Handover preview modal loads live impact + preserved PayOS references
  await app.openAssignModal(10, true, 2);
  assert.ok(doc.map.handoverPreviewRefs.textContent.includes('PAYOUT-REF-801'));

  // Verify Replacement Cinema Takeover POST sends CSRF & reason
  app.openTakeoverModal({ cinemaId: 20, cinemaName: 'BOX Cau Giay', pendingRefundsCount: 3, pendingAppealsCount: 1, activeIncidentsCount: 1 });
  doc.map.cinemaTakeoverReason.value = 'Admin tiep quan rap thieu quan ly';
  await doc.map.btnCinemaTakeoverConfirm.trigger('click');
  const takeoverCall = apiCalls.find((c) => c.url.includes('/replacement-cinemas/20/take-over'));
  assert.ok(takeoverCall);
  assert.equal(takeoverCall.headers['X-CSRF-TOKEN'], 'csrf-gov-test');

  // Verify Monitoring clickable drill-down switches between refunds & payouts
  app.renderMonitoringDrilldown('payouts');
  assert.ok(doc.map.monDrilldownTableBody.textContent.includes('PAYOUT-REF-801'));

  // Verify Alert Scan & Alert Resolution
  await doc.map.btnAlertScanNow.trigger('click');
  assert.ok(apiCalls.some((c) => c.url === '/api/admin/managers/alerts/scan' && c.method === 'POST'));
  app.openResolveAlertModal({ id: 77, alertCode: 'ANM-77', title: 'Truy cap trai phep' });
  doc.map.resolveAlertNote.value = 'Da kiem tra xong';
  await doc.map.btnResolveAlertConfirm.trigger('click');
  assert.ok(apiCalls.some((c) => c.url === '/api/admin/managers/alerts/77/resolve' && c.method === 'POST'));
});

test('Manager Profile UI renders all 5 Sections A-E cleanly', async () => {
  const ids = [
    'managerProfileApp', 'btnProfileMonitoringLink', 'btnProfileAssignChange', 'btnProfileSuspendReactivate',
    'profileFlash', 'profileAccountDetails', 'profileAssignmentsBody', 'profilePerformanceGrid',
    'profileFinancialSummary', 'profilePayoutRefsBody', 'profileAlertsBody', 'profileHandoversBody', 'profileAuditLogsBody',
    'profileActionModal', 'profileModalTitle', 'profileModalDesc', 'profileModalCinemaWrap', 'profileModalCinemaSelect',
    'profileModalReplaceCheck', 'profileModalReason', 'profileModalError', 'btnProfileModalCancel', 'btnProfileModalConfirm'
  ];
  const doc = createFakeDoc(ids, { _single: {} });
  doc.map.managerProfileApp.setAttribute('data-manager-id', '2');

  const mockFetch = async (url) => ({
    ok: true, status: 200,
    async json() {
      if (url === '/api/admin/managers/2') {
        return {
          account: { userId: 2, fullName: 'Tran A', email: 'a@box.vn', phone: '0901', role: 'MANAGER', accountStatus: 'ACTIVE', assignedCinemaName: 'BOX My Dinh', createdAt: '2026-11-01T10:00:00', lastLoginAt: '2026-12-01T08:00:00' },
          assignments: [{ id: 12, cinemaName: 'BOX My Dinh', status: 'ACTIVE', effectiveStartAt: '2026-11-01T10:00:00', assignedByAdminName: 'Admin', assignmentReason: 'Primary assignment' }],
          performance: { refundRequestsReceived: 4, refundRequestsProcessed: 4, approvedRefunds: 3, rejectedRefunds: 1, successfulPayouts: 3, failedPayouts: 0, processingPayouts: 0, unknownPayouts: 0, appealsSubmitted: 1, appealsResolved: 1, incidentsCreated: 1, incidentsResolved: 1 },
          financial: { totalApprovedRefundVnd: 12000000, totalPaidVnd: 12000000, outstandingPayoutVnd: 0, failedOrUnresolvedTransactionsCount: 0, providerFeesVnd: 0, payoutReferences: [{ referenceId: 'PAYOUT-12M', refundRequestCode: 'RFD-12M', amountVnd: 12000000, status: 'SUCCEEDED', transactionState: 'SUCCEEDED', initiatedAt: '2026-12-01T09:00:00' }] },
          auditAndAlerts: { alerts: [{ alertCode: 'ANM-1', alertType: 'HIGH_VALUE', severity: 'MEDIUM', title: '12M payout', status: 'RESOLVED', detectedAt: '2026-12-01T09:00:00' }], handovers: [], auditLogs: [{ id: 50, entityType: 'MANAGER_CINEMA_ASSIGNMENT', eventType: 'MANAGER_ASSIGNED', actorRole: 'ADMIN', createdAt: '2026-11-01T10:00:00', detailsJson: '{}' }] }
        };
      }
      return { cinemas: [{ cinemaId: 10, cinemaName: 'BOX My Dinh', hasActiveManager: true }] };
    }
  });

  const profileApp = initAdminManagerProfileApp(doc, {}, mockFetch);
  await profileApp.ready;

  assert.ok(doc.map.profileAccountDetails.textContent.includes('Tran A'));
  assert.ok(doc.map.profileAssignmentsBody.textContent.includes('BOX My Dinh'));
  assert.ok(doc.map.profilePerformanceGrid.textContent.includes('4'));
  assert.ok(doc.map.profilePayoutRefsBody.textContent.includes('PAYOUT-12M'));
  assert.ok(doc.map.profileAlertsBody.textContent.includes('ANM-1'));
  assert.ok(doc.map.profileAuditLogsBody.textContent.includes('MANAGER_ASSIGNED'));
});
