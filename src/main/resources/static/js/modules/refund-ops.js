import { getCsrfHeaders } from '../core/http-client.js';
import {
  openCustomerProfileModal,
  openBookingDetailsModal,
  openFinancialBreakdownModal,
  openEvidenceViewerModal,
  openActivityHistoryModal
} from './refund-modals.js';

export function formatPayoutStage(stage, fallbackStatus = '') {
  const s = String(stage || fallbackStatus || '').toUpperCase();
  switch (s) {
    case 'REQUESTED': return { label: 'Requested', cls: 'bg-info text-dark' };
    case 'UNDER_REVIEW': return { label: 'Under Review', cls: 'bg-warning text-dark' };
    case 'APPROVED': return { label: 'Approved', cls: 'bg-info text-dark' };
    case 'PAYOUT_PENDING':
    case 'AWAITING_PAYOUT_APPROVAL': return { label: 'Awaiting Payout Approval', cls: 'bg-warning text-dark' };
    case 'PAYOUT_APPROVED': return { label: 'Payout Approved', cls: 'bg-info text-dark' };
    case 'DISPATCHED':
    case 'PENDING': return { label: 'Submitted', cls: 'bg-primary' };
    case 'PROCESSING':
    case 'PAYOUT_PROCESSING': return { label: 'Processing', cls: 'bg-warning text-dark' };
    case 'UNKNOWN':
    case 'UNKNOWN_OUTCOME': return { label: 'Unknown Outcome', cls: 'bg-secondary' };
    case 'MANUAL_RECONCILE_REQUIRED': return { label: 'Manual Reconcile Required (my.payos.vn)', cls: 'bg-warning text-dark' };
    case 'PAYOUT_BLOCKED': return { label: 'Blocked (PAYOUT_BLOCKED)', cls: 'bg-danger' };
    case 'SUCCESS':
    case 'SUCCEEDED':
    case 'PAYOUT_SUCCEEDED':
    case 'COMPLETED': return { label: 'Succeeded', cls: 'bg-success' };
    case 'FAILED':
    case 'PAYOUT_FAILED': return { label: 'Failed', cls: 'bg-danger' };
    case 'PAYOUT_REJECTED': return { label: 'Payout Rejected', cls: 'bg-danger' };
    case 'REJECTED': return { label: 'Rejected', cls: 'bg-danger' };
    case 'APPEAL_SUBMITTED': return { label: 'Appeal Submitted', cls: 'bg-warning text-dark' };
    case 'APPEAL_UNDER_REVIEW': return { label: 'Appeal Under Review', cls: 'bg-info text-dark' };
    case 'APPEAL_ACCEPTED': return { label: 'Appeal Accepted', cls: 'bg-success' };
    case 'APPEAL_REJECTED': return { label: 'Appeal Rejected', cls: 'bg-danger' };
    case 'INELIGIBLE': return { label: 'Ineligible', cls: 'bg-secondary' };
    case 'CANCELLED': return { label: 'Cancelled', cls: 'bg-secondary' };
    default: return { label: s || '-', cls: 'bg-secondary' };
  }
}

function normalizeAuthenticatedEvidenceUrl(rawUrl) {
  if (!rawUrl) return '';
  const trimmed = String(rawUrl).trim();
  if (!trimmed) return '';
  if (trimmed.startsWith('/api/refunds/evidence/')) return trimmed;
  if (trimmed.startsWith('/api/refunds/public/evidence/')) {
    return '/api/refunds/evidence/' + trimmed.slice('/api/refunds/public/evidence/'.length);
  }
  if (trimmed.startsWith('/uploads/refund-evidence/')) {
    return '/api/refunds/evidence/' + trimmed.slice('/uploads/refund-evidence/'.length);
  }
  if (/^[A-Za-z0-9._-]+$/.test(trimmed)) {
    return '/api/refunds/evidence/' + encodeURIComponent(trimmed);
  }
  return trimmed;
}

export function initRefundOperationsWorkspace(doc = document) {
  const root = doc.getElementById('refundOpsRoot');
  if (!root || root.dataset.initialized) return;
  root.dataset.initialized = 'true';

  const roleScope = root.dataset.roleScope || 'manager'; // 'manager' or 'admin'
  const apiBase = roleScope === 'admin' ? '/api/admin' : '/api/manager';
  const mode = root.dataset.opsMode || 'all'; // 'all', 'refunds', 'incidents'

  const get = id => doc.getElementById(id);
  const el = (tag, text = '', className = '') => {
    const node = doc.createElement(tag);
    if (text !== null && text !== undefined) node.textContent = String(text);
    if (className) node.className = className;
    return node;
  };
  const fmtVnd = v => new Intl.NumberFormat('en-US').format(Math.round(Number(v || 0))) + ' VND';

  let currentPage = 0;
  let currentQueuePage = 0;
  let currentPayoutTxPage = 0;
  let currentQueueRows = [];
  const selectedQueueItems = new Map(); // id -> RefundRequestDetailDto
  const cinemaAuthorityMap = new Map(); // cinemaId -> { hasActiveManager, adminOperationalMode, ... }
  let managerAuthorityInfo = null;
  let pendingConfirmAction = null; // { type: 'SINGLE'|'BATCH', refundRequestId?, ids: [], expectedTotalVnd: 0 }
  let pendingRejectRequestId = null;
  let pendingTakeoverRequest = null;

  function isMonitoringOnlyForCinema(cinemaId, detail = null) {
    if (roleScope !== 'admin') return false;
    if (detail && detail.hasActiveManager === true) return true;
    if (cinemaId === null || cinemaId === undefined) return false;
    const entry = cinemaAuthorityMap.get(Number(cinemaId));
    return Boolean(entry && entry.hasActiveManager);
  }

  function requiresExplicitAdminTakeover(detail) {
    if (roleScope !== 'admin' || !detail) return false;
    if (isMonitoringOnlyForCinema(detail.cinemaId, detail)) return false;
    const entry = (detail.cinemaId !== null && detail.cinemaId !== undefined)
      ? cinemaAuthorityMap.get(Number(detail.cinemaId))
      : null;
    const knownManagerless = detail.hasActiveManager === false || (entry && entry.hasActiveManager === false);
    if (!knownManagerless) return false;
    return !(detail.adminTakeoverActive === true || (entry && entry.takeoverActive === true));
  }

  function openTakeoverModal(r) {
    if (!r) return;
    pendingTakeoverRequest = r;
    const modal = get('adminTakeoverModal');
    if (!modal) {
      let reason = '';
      if (typeof window !== 'undefined' && typeof window.prompt === 'function') {
        const entered = window.prompt(`Enter Admin takeover reason for ${r.requestCode} (${r.cinemaName || ''}):`);
        if (entered === null) return;
        reason = entered.trim();
      }
      if (reason) executeAdminTakeover(r.id, reason);
      return;
    }
    if (get('takeoverRequestSummary')) {
      get('takeoverRequestSummary').textContent = `Request: ${r.requestCode} • Cinema: ${r.cinemaName || '-'} • Current Status: ${r.requestStatus || '-'}`;
    }
    if (get('takeoverReasonInput')) get('takeoverReasonInput').value = '';
    if (get('takeoverModalError')) {
      get('takeoverModalError').className = 'alert alert-danger py-2 small d-none';
      get('takeoverModalError').textContent = '';
    }
    modal.classList.remove('d-none');
  }

  async function executeAdminTakeover(refundId, reasonArg = null) {
    const reason = (reasonArg !== null ? reasonArg : (get('takeoverReasonInput')?.value || '')).trim();
    const errBox = get('takeoverModalError');
    if (reason.length < 5) {
      if (errBox) {
        errBox.className = 'alert alert-danger py-2 small';
        errBox.textContent = 'Please enter a takeover reason (minimum 5 characters).';
      }
      return;
    }
    const btn = get('btnTakeoverConfirm');
    if (btn) btn.disabled = true;
    try {
      const res = await fetch(`/api/admin/refunds/${refundId}/take-over`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify({ reason })
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (errBox) {
          errBox.className = 'alert alert-danger py-2 small';
          errBox.textContent = data.message || `Takeover failed (HTTP ${res.status}).`;
        }
        return;
      }
      get('adminTakeoverModal')?.classList.add('d-none');
      pendingTakeoverRequest = null;
      await loadAuthorityOverview();
      await loadOverviewCounters();
      await loadReplacementQueue();
      await loadRefunds();
      await openRefundDetail(refundId);
    } finally {
      if (btn) btn.disabled = false;
    }
  }

  function buildSharedFilterParams(pageVal, includeStatusFilters = true) {
    const params = new URLSearchParams({ page: String(pageVal), size: '15' });
    const cinemaId = get('opsCinemaFilter')?.value;
    const search = get('opsRefundSearch')?.value?.trim();
    const reason = get('opsReasonFilter')?.value;
    const itemCategory = get('opsItemCategoryFilter')?.value;
    const hasIncident = get('opsHasIncidentFilter')?.value;
    const verifier = get('opsVerifierFilter')?.value?.trim();
    const minAmt = get('opsMinAmount')?.value?.trim();
    const maxAmt = get('opsMaxAmount')?.value?.trim();
    const fromDate = get('opsFromDate')?.value?.trim();
    const toDate = get('opsToDate')?.value?.trim();
    const refundMethod = get('opsRefundMethodFilter')?.value;
    const appealStatus = get('opsRefundAppealFilter')?.value;
    const sortVal = get('opsSortSelect')?.value;

    if (cinemaId) params.set('cinemaId', cinemaId);
    if (search) params.set('search', search);
    if (reason) params.set('reasonCategory', reason);
    if (itemCategory) params.set('itemCategory', itemCategory);
    if (hasIncident === 'true' || hasIncident === 'false') params.set('hasIncident', hasIncident);
    if (verifier) params.set('verifier', verifier);
    if (minAmt) params.set('minAmount', minAmt);
    if (maxAmt) params.set('maxAmount', maxAmt);
    if (fromDate) params.set('fromDate', fromDate);
    if (toDate) params.set('toDate', toDate);
    if (refundMethod) params.set('refundMethod', refundMethod);
    if (appealStatus) params.set('appealStatus', appealStatus);
    if (sortVal && sortVal.includes(':')) {
      const [sBy, sDir] = sortVal.split(':');
      if (sBy) params.set('sortBy', sBy);
      if (sDir) params.set('sortDir', sDir);
    }

    if (includeStatusFilters) {
      const status = get('opsRefundStatusFilter')?.value;
      const payoutStatus = get('opsPayoutStatusFilter')?.value;
      if (status) params.set('status', status);
      if (payoutStatus) params.set('payoutStatus', payoutStatus);
    }
    return params;
  }

  function updateBatchActionBar() {
    const countEl = get('batchSelectedCount');
    const totalEl = get('batchSelectedTotal');
    const openBtn = get('btnOpenBatchConfirm');
    let sum = 0;
    for (const item of selectedQueueItems.values()) {
      sum += Math.round(Number(item.approvedCashTotal > 0 ? item.approvedCashTotal : item.requestedCashTotal) || 0);
    }
    if (countEl) countEl.textContent = String(selectedQueueItems.size);
    if (totalEl) totalEl.textContent = fmtVnd(sum);
    if (openBtn) openBtn.disabled = selectedQueueItems.size === 0;

    const headerCb = get('payoutQueueSelectAll');
    if (headerCb) {
      const eligibleIds = currentQueueRows.filter(r => r.payoutEligible).map(r => r.id);
      headerCb.checked = eligibleIds.length > 0 && eligibleIds.every(id => selectedQueueItems.has(id));
    }
  }

  async function loadPreflightStatus() {
    const badge = get('opsPayoutPreflightBadge');
    if (!badge) return;
    try {
      const res = await fetch(`${apiBase}/payouts/preflight-status`, { credentials: 'same-origin' });
      if (!res.ok) return;
      const pf = await res.json();
      const liveEnabled = Boolean(pf.livePayoutEnabled);
      const modeLabel = pf.payoutMode || 'LIVE';
      const feePolicy = pf.liveFeePolicy || pf.configuredFeePolicy || 'SENDER_PAYS';
      badge.textContent = `LIVE_PAYOUT_ENABLED: ${liveEnabled ? 'TRUE' : 'FALSE'} • Mode: ${modeLabel} • Fee Policy: ${feePolicy}`;
      badge.className = liveEnabled ? 'badge bg-danger py-2 px-3' : 'badge bg-info text-dark py-2 px-3';
    } catch (_) {}
  }

  async function loadLimitsSummary() {
    const bannerContent = get('opsLimitSummaryContent');
    const adminBox = get('adminLimitSummaryBox');
    if (!bannerContent && !adminBox) return;
    const params = new URLSearchParams();
    const cinemaId = get('opsCinemaFilter')?.value;
    const mgrId = get('limitSummaryManagerId')?.value?.trim();
    const incId = get('limitSummaryIncidentId')?.value?.trim();
    const dateVal = get('limitSummaryDate')?.value?.trim();
    if (cinemaId) params.set('cinemaId', cinemaId);
    if (mgrId && roleScope === 'admin') params.set('managerUserId', mgrId);
    if (incId) params.set('incidentId', incId);
    if (dateVal) params.set('date', dateVal);

    try {
      const qs = params.toString();
      const res = await fetch(`${apiBase}/refunds/limits/summary${qs ? '?' + qs : ''}`, { credentials: 'same-origin' });
      if (!res.ok) return;
      const s = await res.json();
      const renderInto = container => {
        container.replaceChildren();
        if (s.internalLimitsEnabled === false) {
          const cinemaLabel = managerAuthorityInfo?.assignedCinemaName
            ? `Assigned Cinema: ${managerAuthorityInfo.assignedCinemaName}`
            : (s.cinemaId ? `Cinema #${s.cinemaId}` : 'Assigned Cinemas');
          container.append(
            el('div',
              'Current Policy: Legacy 4 internal approval thresholds (500,000 / 2,000,000 / 5,000,000 / 10,000,000 VND) have been removed.',
              'fw-semibold text-success mb-1'),
            el('div',
              `${cinemaLabel} • Cinema Managers hold full authority to verify refunds, resolve appeals, and execute direct PayOS payouts. Admin acts directly only when a cinema has no active Manager.`,
              'text-info mb-1'),
            el('div',
              'Mandatory financial safeguards remain enforced: settled payment cap, PayOS wallet balance check, SENDER_PAYS fee policy (customer receives 100%), and duplicate payout locks.',
              'text-secondary')
          );
          return;
        }
        const line1 = el('div',
          `Reference Date: ${s.quotaDate || 'Today'} • Daily financial usage record`,
          'fw-semibold text-white mb-1');
        const line2 = el('div',
          `Manager: Committed: ${fmtVnd(s.managerCommittedVnd)} | Reserved: ${fmtVnd(s.managerReservedVnd)} | Released: ${fmtVnd(s.managerReleasedVnd)}`,
          'text-info mb-1');
        const line3 = el('div',
          `Cinema #${s.cinemaId || 'All'}: Committed: ${fmtVnd(s.cinemaCommittedVnd)} | Reserved: ${fmtVnd(s.cinemaReservedVnd)} | Released: ${fmtVnd(s.cinemaReleasedVnd)}`,
          'text-warning mb-1');
        const line4 = el('div',
          `Incident${s.incidentId ? ' #' + s.incidentId : ''}: Committed: ${fmtVnd(s.incidentCommittedVnd)} | Reserved: ${fmtVnd(s.incidentReservedVnd)} | Released: ${fmtVnd(s.incidentReleasedVnd)}`,
          'text-secondary');
        container.append(line1, line2, line3, line4);
      };
      if (bannerContent) renderInto(bannerContent);
      if (adminBox) renderInto(adminBox);
    } catch (_) {}
  }

  async function loadAuthorityOverview() {
    if (roleScope === 'admin') {
      const box = get('adminCinemaAuthorityContent');
      try {
        const res = await fetch('/api/admin/refunds/cinema-authority-overview', { credentials: 'same-origin' });
        if (!res.ok) return;
        const list = await res.json();
        cinemaAuthorityMap.clear();
        if (box) box.replaceChildren();
        if (!Array.isArray(list) || !list.length) {
          if (box) box.textContent = 'No cinema authority data available.';
          return;
        }
        for (const item of list) {
          cinemaAuthorityMap.set(Number(item.cinemaId), item);
          if (box) {
            const hasMgr = Boolean(item.hasActiveManager);
            const mgrList = Array.isArray(item.activeManagerNames) && item.activeManagerNames.length
              ? item.activeManagerNames.join(', ')
              : 'None';
            const modeText = hasMgr
              ? `MONITORING ONLY (Assigned Manager: ${mgrList})`
              : 'REPLACEMENT OPERATOR (No Active Manager — Admin Takeover Available)';
            box.append(el('div',
              `${item.cinemaName || 'Cinema #' + item.cinemaId}: ${modeText}`,
              hasMgr ? 'small text-info mb-1' : 'small text-warning fw-semibold mb-1'));
          }
        }
      } catch (_) {}
    } else if (roleScope === 'manager') {
      try {
        const res = await fetch('/api/manager/authority-status', { credentials: 'same-origin' });
        if (!res.ok) return;
        managerAuthorityInfo = await res.json();
        loadLimitsSummary();
      } catch (_) {}
    }
  }

  async function loadOverviewCounters() {
    if (roleScope === 'manager' && !get('mgrOvNewRequests')) return;
    if (roleScope === 'admin' && !get('admKpiTotalRequests') && !get('admCinemaReportBody')) return;
    try {
      const res = await fetch(`${apiBase}/refunds/overview`, { credentials: 'same-origin' });
      if (!res.ok) return;
      const ov = await res.json();
      if (roleScope === 'manager') {
        if (get('mgrOvTotalRequests')) get('mgrOvTotalRequests').textContent = String(ov.totalRequests ?? 0);
        if (get('mgrOvNewRequests')) get('mgrOvNewRequests').textContent = String(ov.newRequests ?? 0);
        if (get('mgrOvUnderVerification')) get('mgrOvUnderVerification').textContent = String(ov.underVerification ?? 0);
        if (get('mgrOvWaitingCustomerInfo')) get('mgrOvWaitingCustomerInfo').textContent = String(ov.waitingCustomerInfo ?? 0);
        if (get('mgrOvApprovedPendingPayout')) get('mgrOvApprovedPendingPayout').textContent = String(ov.approvedPendingPayout ?? 0);
        if (get('mgrOvPayoutProcessing')) get('mgrOvPayoutProcessing').textContent = String(ov.payoutProcessing ?? 0);
        if (get('mgrOvNewAppeals')) get('mgrOvNewAppeals').textContent = String(ov.newAppeals ?? 0);
        if (get('mgrOvCompletedRefunds')) get('mgrOvCompletedRefunds').textContent = String(ov.completedRefunds ?? 0);
        if (get('mgrOvFailedUnknown')) get('mgrOvFailedUnknown').textContent = String(ov.failedOrUnknownPayouts ?? 0);
      } else if (roleScope === 'admin') {
        if (get('admKpiTotalRequests')) get('admKpiTotalRequests').textContent = String(ov.totalRequests ?? 0);
        if (get('admKpiTotalRequested')) get('admKpiTotalRequested').textContent = fmtVnd(ov.totalRequestedAmountVnd ?? 0);
        if (get('admKpiTotalApproved')) get('admKpiTotalApproved').textContent = fmtVnd(ov.totalApprovedAmountVnd ?? 0);
        if (get('admKpiPendingPayout')) get('admKpiPendingPayout').textContent = fmtVnd(ov.pendingPayoutAmountVnd ?? 0);
        if (get('admKpiProcessingPayout')) get('admKpiProcessingPayout').textContent = String(ov.processingPayoutCount ?? 0);
        if (get('admKpiCompletedRefund')) get('admKpiCompletedRefund').textContent = String(ov.completedRefundCount ?? 0);
        if (get('admKpiFailedUnknown')) get('admKpiFailedUnknown').textContent = String(ov.failedOrUnknownPayoutCount ?? 0);
        if (get('admKpiNewAppeals')) get('admKpiNewAppeals').textContent = String(ov.newAppealCount ?? 0);
        if (get('admKpiManagerlessCinemas')) get('admKpiManagerlessCinemas').textContent = String(ov.cinemasWithoutActiveManagerCount ?? 0);
        const repBody = get('admCinemaReportBody');
        if (repBody) {
          repBody.replaceChildren();
          for (const cr of ov.cinemaReports || []) {
            const tr = el('tr');
            const mgrText = Array.isArray(cr.activeManagerNames) && cr.activeManagerNames.length
              ? cr.activeManagerNames.join(', ')
              : 'No Active Manager';
            tr.append(
              el('td', cr.cinemaName || `Cinema #${cr.cinemaId}`, 'fw-semibold text-white'),
              el('td', mgrText, 'small'),
              el('td', cr.adminOperationalMode || (cr.hasActiveManager ? 'MONITORING_ONLY' : 'REPLACEMENT_OPERATOR'), 'small'),
              el('td', cr.currentOperationalOwner || '-', 'small'),
              el('td', String(cr.totalRequests ?? 0)),
              el('td', String(cr.pendingCount ?? 0), 'text-warning'),
              el('td', fmtVnd(cr.approvedAmountVnd ?? 0), 'text-info'),
              el('td', String(cr.completedCount ?? 0), 'text-success')
            );
            repBody.append(tr);
          }
        }
      }
    } catch (_) {}
  }

  async function loadReplacementQueue() {
    if (roleScope !== 'admin') return;
    const tbody = get('opsReplacementQueueBody');
    if (!tbody) return;
    try {
      const res = await fetch('/api/admin/refunds/replacement-queue?page=0&size=30', { credentials: 'same-origin' });
      tbody.replaceChildren();
      if (!res.ok) return;
      const page = await res.json();
      const rows = page.content || [];
      if (!rows.length) {
        const tr = el('tr');
        const td = el('td', 'No refund requests currently at managerless cinemas.', 'text-secondary text-center py-3');
        td.colSpan = 9;
        tr.append(td);
        tbody.append(tr);
        return;
      }
      for (const r of rows) {
        const tr = el('tr');
        const actTd = el('td', '', 'text-end');
        if (!r.adminTakeoverActive) {
          const takeBtn = el('button', 'Take Over Operations', 'btn btn-sm btn-warning text-dark fw-semibold me-1');
          takeBtn.onclick = () => openTakeoverModal(r);
          actTd.append(takeBtn);
        }
        const detBtn = el('button', 'View Details', 'btn btn-sm btn-outline-light');
        detBtn.onclick = () => openRefundDetail(r.id);
        actTd.append(detBtn);
        tr.append(
          el('td', r.requestCode, 'fw-bold font-monospace'),
          el('td', r.customerName ? `${r.customerName} (${r.purchaseEmail})` : (r.purchaseEmail || '-')),
          el('td', r.cinemaName || '-'),
          el('td', r.assignedManagerNames || 'No Active Manager'),
          el('td', fmtVnd(r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal), 'text-warning fw-semibold'),
          el('td', r.requestStatus || '-'),
          el('td', r.payoutStatus || '-'),
          el('td', r.currentOperationalOwner || 'Awaiting Admin Takeover', 'small text-warning'),
          actTd
        );
        tbody.append(tr);
      }
    } catch (_) {}
  }

  async function loadLimitConfigs() {
    const tbody = get('opsLimitConfigTableBody');
    if (!tbody || roleScope !== 'admin') return;
    try {
      const res = await fetch('/api/admin/refunds/limits', { credentials: 'same-origin' });
      tbody.replaceChildren();
      if (!res.ok) return;
      const list = await res.json();
      for (const cfg of list || []) {
        const tr = el('tr');
        const actTd = el('td');
        const pickBtn = el('button', 'Edit', 'btn btn-sm btn-outline-warning');
        pickBtn.onclick = () => {
          if (get('limitConfigKeySelect')) get('limitConfigKeySelect').value = cfg.configKey;
          if (get('limitAmountVndInput')) get('limitAmountVndInput').value = String(cfg.limitAmountVnd ?? '');
          get('limitChangeReasonInput')?.focus?.();
        };
        actTd.append(pickBtn);
        tr.append(
          el('td', cfg.configKey, 'font-monospace fw-bold text-info'),
          el('td', fmtVnd(cfg.limitAmountVnd), 'fw-bold text-warning'),
          el('td', cfg.description || '-', 'small text-light'),
          el('td', cfg.updatedAt ? String(cfg.updatedAt).slice(0, 19).replace('T', ' ') : '-', 'small text-secondary'),
          actTd
        );
        tbody.append(tr);
      }
    } catch (_) {}
  }

  async function saveLimitConfig() {
    if (roleScope !== 'admin') return;
    const keySel = get('limitConfigKeySelect');
    const amtInp = get('limitAmountVndInput');
    const reasonInp = get('limitChangeReasonInput');
    const msgBox = get('limitConfigStatusMsg');
    const btn = get('btnSaveLimitConfig');
    const configKey = keySel?.value?.trim() || '';
    const limitAmountVnd = Number(amtInp?.value || 0);
    const reason = reasonInp?.value?.trim() || '';

    if (!configKey || !(limitAmountVnd > 0) || !reason) {
      if (msgBox) {
        msgBox.className = 'alert alert-danger py-2 small mt-2';
        msgBox.textContent = 'Please enter a valid limit amount (> 0) and a change reason.';
      }
      return;
    }
    if (btn) btn.disabled = true;
    try {
      const res = await fetch('/api/admin/refunds/limits', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify({ configKey, limitAmountVnd, reason })
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (msgBox) {
          msgBox.className = 'alert alert-danger py-2 small mt-2';
          msgBox.textContent = data.message || `Failed to update limit (HTTP ${res.status}).`;
        }
        return;
      }
      if (msgBox) {
        msgBox.className = 'alert alert-success py-2 small mt-2';
        msgBox.textContent = `Updated ${data.configKey || configKey} -> ${fmtVnd(data.limitAmountVnd ?? limitAmountVnd)} and recorded audit entry.`;
      }
      if (reasonInp) reasonInp.value = '';
      await loadLimitConfigs();
      await loadLimitsSummary();
    } catch (err) {
      if (msgBox) {
        msgBox.className = 'alert alert-danger py-2 small mt-2';
        msgBox.textContent = err?.message || 'Connection error while updating limit.';
      }
    } finally {
      if (btn) btn.disabled = false;
    }
  }

  async function loadCinemasIfAdmin() {
    const sel = get('opsCinemaFilter');
    if (!sel || roleScope !== 'admin') return;
    try {
      const res = await fetch('/api/admin/cinemas', { credentials: 'same-origin' });
      if (!res.ok) return;
      const cinemas = await res.json();
      sel.replaceChildren();
      const allOpt = el('option', 'All Cinemas');
      allOpt.value = '';
      sel.append(allOpt);
      for (const c of cinemas) {
        const opt = el('option', c.cinemaName);
        opt.value = String(c.cinemaId);
        sel.append(opt);
      }
    } catch (_) {}
  }

  async function loadPayoutQueue() {
    const tbody = get('opsPayoutQueueBody') || get('payoutQueueTableBody');
    if (!tbody) return;
    const params = buildSharedFilterParams(currentQueuePage, false);
    const res = await fetch(`${apiBase}/refunds/payout-queue?${params.toString()}`, { credentials: 'same-origin' });
    tbody.replaceChildren();
    if (!res.ok) {
      const tr = el('tr');
      const td = el('td', 'Unable to load payout approval queue.', 'text-danger py-3');
      td.colSpan = 8;
      tr.append(td);
      tbody.append(tr);
      return;
    }
    const page = await res.json();
    const rows = page.content || [];
    currentQueueRows = rows;
    const totalPages = Math.max(1, Number(page.totalPages || 1));
    if (get('opsQueuePageInfo')) {
      get('opsQueuePageInfo').textContent = `Page ${currentQueuePage + 1} of ${totalPages} (${page.totalElements ?? rows.length} total)`;
    }
    if (get('opsQueuePrev')) get('opsQueuePrev').disabled = currentQueuePage <= 0;
    if (get('opsQueueNext')) get('opsQueueNext').disabled = currentQueuePage + 1 >= totalPages;

    if (!rows.length) {
      const tr = el('tr');
      const td = el('td', 'No refund requests awaiting PayOS payout approval.', 'text-secondary py-3 text-center');
      td.colSpan = 8;
      tr.append(td);
      tbody.append(tr);
      updateBatchActionBar();
      return;
    }

    for (const r of rows) {
      const tr = el('tr');
      const monitoringOnly = isMonitoringOnlyForCinema(r.cinemaId);
      const cbTd = el('td');
      const cb = doc.createElement('input');
      cb.type = 'checkbox';
      cb.className = 'form-check-input payout-queue-check';
      cb.dataset.refundId = String(r.id);
      cb.disabled = !r.payoutEligible || monitoringOnly;
      cb.checked = r.payoutEligible && !monitoringOnly && selectedQueueItems.has(r.id);
      cb.addEventListener('change', () => {
        if (cb.checked && r.payoutEligible && !monitoringOnly) selectedQueueItems.set(r.id, r);
        else selectedQueueItems.delete(r.id);
        updateBatchActionBar();
      });
      cbTd.append(cb);

      const codeTd = el('td');
      codeTd.append(
        el('div', r.requestCode, 'fw-bold font-monospace text-white'),
        el('div', r.createdAt ? String(r.createdAt).slice(0, 16).replace('T', ' ') : '', 'small text-secondary')
      );

      const orderTd = el('td');
      orderTd.append(
        el('div', r.bookingCode, 'fw-semibold text-white'),
        el('div', r.cinemaName || '', 'small text-secondary')
      );

      const custTd = el('td');
      custTd.append(
        el('div', r.customerName || r.accountHolderName || '-', 'text-white small fw-semibold'),
        el('div', r.purchaseEmail || '', 'small text-secondary')
      );

      const verifyTd = el('td');
      verifyTd.append(
        el('div', r.reasonCategory || '', 'small text-warning'),
        el('div', `Verified by: ${r.reviewedByName || 'N/A'}`, 'small text-secondary')
      );

      const amtTd = el('td');
      const amtVal = r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal;
      amtTd.append(
        el('div', fmtVnd(amtVal), 'fw-bold text-info'),
        el('div', `${r.toBankName || ''} • ${r.toAccountNumberMasked || ''}`, 'small text-secondary')
      );

      const eligTd = el('td');
      if (r.payoutEligible) {
        eligTd.append(el('span', 'Eligible for Payout', 'badge bg-success'));
      } else {
        eligTd.append(el('span', 'Ineligible', 'badge bg-danger'));
        if (r.payoutEligibilityErrors && r.payoutEligibilityErrors.length) {
          eligTd.append(el('div', r.payoutEligibilityErrors[0], 'small text-danger mt-1'));
        }
      }

      const actTd = el('td');
      const actWrap = el('div', '', 'd-flex gap-1 flex-wrap');
      const detailBtn = el('button', 'Details', 'btn btn-sm btn-outline-light');
      detailBtn.onclick = () => openRefundDetail(r.id);
      actWrap.append(detailBtn);

      if (monitoringOnly) {
        actWrap.append(el('span', 'Cinema Manager Assigned (Monitoring)', 'badge bg-secondary'));
      } else {
        if (r.payoutEligible) {
          const appBtn = el('button', 'Approve Payout', 'btn btn-sm btn-success');
          appBtn.onclick = () => openSingleConfirmModal(r);
          actWrap.append(appBtn);
        }
        const rejBtn = el('button', 'Reject', 'btn btn-sm btn-outline-danger');
        rejBtn.onclick = () => openRejectModal(r);
        actWrap.append(rejBtn);

        const holdBtn = el('button', 'Hold for Bank Re-verification', 'btn btn-sm btn-outline-warning');
        holdBtn.onclick = () => holdForBankReverify(r.id);
        actWrap.append(holdBtn);
      }
      actTd.append(actWrap);

      tr.append(cbTd, codeTd, orderTd, custTd, verifyTd, amtTd, eligTd, actTd);
      tbody.append(tr);
    }
    updateBatchActionBar();
  }

  async function loadRefunds() {
    const tbody = get('opsRefundTableBody');
    if (!tbody) return;
    const loadTr = el('tr');
    const loadTd = el('td', 'Loading refund requests...', 'text-secondary py-3 text-center');
    loadTd.colSpan = 12;
    loadTr.append(loadTd);
    tbody.replaceChildren(loadTr);

    const params = buildSharedFilterParams(currentPage, true);
    let res;
    try {
      res = await fetch(`${apiBase}/refunds?${params.toString()}`, { credentials: 'same-origin' });
    } catch (_) {
      res = { ok: false };
    }
    tbody.replaceChildren();
    if (!res.ok) {
      const tr = el('tr');
      const td = el('td', 'Unable to load refund requests.', 'text-danger py-3 text-center');
      td.colSpan = 12;
      tr.append(td);
      tbody.append(tr);
      return;
    }
    const page = await res.json();
    const rows = page.content || [];
    const totalPages = Math.max(1, Number(page.totalPages || 1));
    if (get('opsRefundPageInfo')) {
      get('opsRefundPageInfo').textContent = `Page ${currentPage + 1} of ${totalPages} (${page.totalElements ?? rows.length} total)`;
    }
    if (get('opsRefundPrev')) get('opsRefundPrev').disabled = currentPage <= 0;
    if (get('opsRefundNext')) get('opsRefundNext').disabled = currentPage + 1 >= totalPages;
    if (!rows.length) {
      const tr = el('tr');
      const td = el('td', 'No refund requests match current filters.', 'text-secondary py-3 text-center');
      td.colSpan = 12;
      tr.append(td);
      tbody.append(tr);
      return;
    }

    const detailRoutePrefix = roleScope === 'admin' ? '/admin/refunds/' : '/manager/refunds/';
    for (const r of rows) {
      const tr = el('tr');
      const stage = formatPayoutStage(r.payoutDisplayStage, r.requestStatus);
      const custDisplay = r.customerName ? `${r.customerName} (${r.purchaseEmail || ''})` : (r.purchaseEmail || '-');
      const actionTd = el('td', '', 'text-end text-nowrap');
      const openLink = el('a', 'Open', 'btn btn-sm btn-outline-light me-1');
      openLink.href = `${detailRoutePrefix}${r.id}`;
      const btn = el('button', 'View Details', 'btn btn-sm btn-outline-danger');
      btn.onclick = () => openRefundDetail(r.id);
      actionTd.append(btn, ' ', openLink);

      const codeTd = el('td', '', 'fw-bold font-monospace');
      const codeLink = el('a', r.requestCode, 'text-white text-decoration-none');
      codeLink.href = `${detailRoutePrefix}${r.id}`;
      codeTd.append(codeLink);

      const reasonSummary = `${r.reasonCategory || '-'}${r.description ? ': ' + String(r.description).slice(0, 36) : ''}`;
      const cinemaOrMovie = roleScope === 'admin' ? (r.cinemaName || '-') : `${r.cinemaName || '-'}${r.movieTitle ? ' / ' + r.movieTitle : ''}`;
      const ownerText = r.currentOperationalOwner || r.assignedManagerNames || (r.hasActiveManager === false ? 'Awaiting Takeover' : '-');

      tr.append(
        codeTd,
        el('td', custDisplay, 'small'),
        el('td', r.bookingCode || '-', 'small'),
        el('td', cinemaOrMovie, 'small'),
        el('td', reasonSummary, 'small'),
        el('td', fmtVnd(r.requestedCashTotal), 'small'),
        el('td', fmtVnd(r.approvedCashTotal), 'text-warning fw-semibold small'),
        el('td', `${r.requestStatus || '-'} [${stage.label}]`, 'small'),
        el('td', r.payoutStatus || '-', 'small'),
        el('td', r.createdAt ? String(r.createdAt).replace('T', ' ').slice(0, 16) : '-', 'small text-secondary'),
        el('td', ownerText, 'small'),
        actionTd
      );
      tbody.append(tr);
    }
  }

  async function loadPayoutTransactions() {
    const tbody = get('opsPayoutTxBody') || get('payoutTxTableBody');
    if (!tbody) return;
    const params = new URLSearchParams({ page: String(currentPayoutTxPage), size: '15' });
    const status = get('payoutTxStatusFilter')?.value || get('opsPayoutStatusFilter')?.value;
    const batch = get('payoutTxBatchFilter')?.value?.trim();
    const search = get('payoutTxSearch')?.value?.trim() || get('opsRefundSearch')?.value?.trim();
    const fromDate = get('opsFromDate')?.value?.trim();
    const toDate = get('opsToDate')?.value?.trim();
    if (status) params.set('status', status);
    if (batch) params.set('batchCode', batch);
    if (search) params.set('search', search);
    if (fromDate) params.set('fromDate', fromDate);
    if (toDate) params.set('toDate', toDate);

    const res = await fetch(`${apiBase}/payouts?${params.toString()}`, { credentials: 'same-origin' });
    tbody.replaceChildren();
    if (!res.ok) return;
    const page = await res.json();
    const rows = page.content || [];
    const totalPages = Math.max(1, Number(page.totalPages || 1));
    if (get('opsPayoutTxPageInfo')) {
      get('opsPayoutTxPageInfo').textContent = `Page ${currentPayoutTxPage + 1} of ${totalPages} (${page.totalElements ?? rows.length} total)`;
    }
    if (get('opsPayoutTxPrev')) get('opsPayoutTxPrev').disabled = currentPayoutTxPage <= 0;
    if (get('opsPayoutTxNext')) get('opsPayoutTxNext').disabled = currentPayoutTxPage + 1 >= totalPages;

    if (!rows.length) {
      const tr = el('tr');
      const td = el('td', 'No PayOS Payout transactions match the selected filters.', 'text-secondary py-3 text-center');
      td.colSpan = 7;
      tr.append(td);
      tbody.append(tr);
      return;
    }

    for (const tx of rows) {
      const tr = el('tr');
      const stage = formatPayoutStage(tx.displayStage || tx.status, tx.status);

      const refTd = el('td');
      refTd.append(
        el('div', tx.referenceId, 'fw-bold font-monospace text-white'),
        el('div', tx.batchCode ? `Batch: ${tx.batchCode}` : 'Single', 'small text-info')
      );

      const reqTd = el('td');
      reqTd.append(
        el('div', `${tx.requestCode || '-'} • ${tx.bookingCode || ''}`, 'small text-white'),
        el('div', tx.cinemaName || '', 'small text-secondary')
      );

      const bankTd = el('td');
      bankTd.append(
        el('div', tx.toAccountHolderName || tx.customerName || '-', 'small text-white'),
        el('div', `BIN ${tx.toBin} • ${tx.toAccountNumberMasked}`, 'small text-secondary')
      );

      const amtTd = el('td', fmtVnd(tx.amount), 'fw-bold text-info');

      const stTd = el('td');
      stTd.append(el('span', `${stage.label} (${tx.status})`, `badge ${stage.cls}`));
      if (tx.unknownOutcome) {
        stTd.append(el('div', 'Unknown Outcome — Reconciliation Required', 'small text-warning mt-1'));
      }

      const idTd = el('td');
      idTd.append(
        el('div', `PayOS: ${tx.payosPayoutId || 'N/A'} [${tx.payoutMode}]`, 'small text-light'),
        el('div', tx.initiatedAt ? String(tx.initiatedAt).slice(0, 19).replace('T', ' ') : '', 'small text-secondary')
      );

      const actTd = el('td');
      const wrap = el('div', '', 'd-flex gap-1');
      const detailBtn = el('button', 'Details', 'btn btn-sm btn-outline-light');
      detailBtn.onclick = () => openPayoutTxDetail(tx.id);
      wrap.append(detailBtn);
      if (tx.status === 'PROCESSING' || tx.status === 'PENDING') {
        const recBtn = el('button', 'Reconcile', 'btn btn-sm btn-warning');
        recBtn.onclick = async () => {
          recBtn.disabled = true;
          try {
            await fetch(`${apiBase}/payouts/${tx.id}/reconcile`, {
              method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
            });
            await loadPayoutTransactions();
            await loadPayoutQueue();
          } finally {
            recBtn.disabled = false;
          }
        };
        wrap.append(recBtn);
      }
      if (tx.status === 'PROCESSING' || tx.transactionState === 'MANUAL_RECONCILE_REQUIRED' || tx.unknownOutcome || tx.displayStage === 'UNKNOWN_OUTCOME' || tx.displayStage === 'MANUAL_RECONCILE_REQUIRED') {
        const failBtn = el('button', 'Confirm Failed', 'btn btn-sm btn-outline-danger');
        failBtn.onclick = () => confirmPayoutFailed(tx.id);
        wrap.append(failBtn);
      }
      actTd.append(wrap);

      tr.append(refTd, reqTd, bankTd, amtTd, stTd, idTd, actTd);
      tbody.append(tr);
    }
  }

  async function confirmPayoutFailed(txId) {
    let reason = '';
    if (typeof window !== 'undefined' && typeof window.prompt === 'function') {
      const entered = window.prompt('WARNING: Verify the transaction status on my.payos.vn carefully before confirming failure!\nEnter mandatory reason for confirming payout failure:');
      if (entered === null) return;
      reason = entered.trim();
    }
    if (!reason) {
      if (typeof window !== 'undefined' && typeof window.alert === 'function') {
        window.alert('Please enter a failure confirmation reason.');
      }
      return;
    }
    try {
      const res = await fetch(`${apiBase}/payouts/${txId}/confirm-failed`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify({ reason, note: reason })
      });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        if (typeof window !== 'undefined' && typeof window.alert === 'function') {
          window.alert(err.message || `Failed to confirm payout failure (HTTP ${res.status}).`);
        }
        return;
      }
      await loadPayoutTransactions();
      await loadPayoutQueue();
      await loadRefunds();
      const panel = get('opsPayoutTxDetailPanel');
      if (panel && !panel.classList.contains('d-none')) {
        await openPayoutTxDetail(txId);
      }
    } catch (_) {
      if (typeof window !== 'undefined' && typeof window.alert === 'function') {
        window.alert('Connection error while confirming payout failure.');
      }
    }
  }

  async function openPayoutTxDetail(txId) {
    const res = await fetch(`${apiBase}/payouts/${txId}`, { credentials: 'same-origin' });
    if (!res.ok) return;
    const tx = await res.json();
    const panel = get('opsPayoutTxDetailPanel') || get('payoutTxDetailPanel');
    if (!panel) return;
    panel.classList.remove('d-none');
    panel.replaceChildren();
    const stage = formatPayoutStage(tx.displayStage || tx.transactionState || tx.status, tx.status);
    panel.append(
      el('h5', `Payout Transaction ${tx.referenceId} — ${stage.label}`, 'text-white mb-2'),
      el('div', `Batch: ${tx.batchCode || 'Single'} • Idempotency Key: ${tx.idempotencyKey || '-'}`, 'small text-info mb-1'),
      el('div', `Refund: ${tx.requestCode || '-'} • Booking: ${tx.bookingCode || '-'} • Cinema: ${tx.cinemaName || '-'}`, 'small text-secondary mb-1'),
      el('div', `Amount: ${fmtVnd(tx.amount)} • Bank BIN ${tx.toBin} • Account ${tx.toAccountNumberMasked} • Holder ${tx.toAccountHolderName || '-'}`, 'small text-light mb-1'),
      el('div', `PayOS Payout ID: ${tx.payosPayoutId || 'N/A'} | Txn ID: ${tx.payosTransactionId || 'N/A'} | Code: ${tx.payosResponseCode || '-'} | State: ${tx.transactionState || '-'}`, 'small text-warning mb-1'),
      el('div', `Error / Desc: ${tx.errorMessage || tx.payosResponseDesc || 'None'}`, 'small text-secondary')
    );
    const txActionWrap = el('div', '', 'd-flex gap-2 flex-wrap mt-2');
    if (tx.status === 'PROCESSING' || tx.status === 'PENDING' || tx.status === 'UNKNOWN' || tx.unknownOutcome || tx.transactionState === 'MANUAL_RECONCILE_REQUIRED') {
      const recNowBtn = el('button', 'Reconcile Now (Manual Reconcile)', 'btn btn-sm btn-warning');
      recNowBtn.onclick = async () => {
        recNowBtn.disabled = true;
        try {
          await fetch(`${apiBase}/payouts/${tx.id}/reconcile`, {
            method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
          });
          await openPayoutTxDetail(tx.id);
          await loadPayoutTransactions();
          await loadPayoutQueue();
          await loadLimitsSummary();
        } finally {
          recNowBtn.disabled = false;
        }
      };
      txActionWrap.append(recNowBtn);
    }
    if (tx.status === 'PROCESSING' || tx.status === 'UNKNOWN' || tx.transactionState === 'MANUAL_RECONCILE_REQUIRED' || tx.unknownOutcome || tx.displayStage === 'UNKNOWN_OUTCOME' || tx.displayStage === 'MANUAL_RECONCILE_REQUIRED') {
      const failBtn = el('button', 'Confirm Failed (verified on my.payos.vn)', 'btn btn-sm btn-outline-danger');
      failBtn.onclick = () => confirmPayoutFailed(tx.id);
      txActionWrap.append(failBtn);
    }
    panel.append(txActionWrap);

    try {
      const logRes = await fetch(`${apiBase}/payouts/${txId}/reconciliation-logs`, { credentials: 'same-origin' });
      if (logRes && logRes.ok) {
        const logs = await logRes.json();
        if (Array.isArray(logs) && logs.length) {
          panel.append(el('h6', 'Payout Reconciliation Logs', 'text-info mt-3 mb-1'));
          for (const lg of logs) {
            panel.append(el('div',
              `[${lg.createdAt ? String(lg.createdAt).slice(0, 19).replace('T', ' ') : ''}] ${lg.triggerSource}: ${lg.previousState || '-'} -> ${lg.newState} (Code: ${lg.providerCode || '-'} | ${lg.providerDesc || ''})`,
              'small text-secondary py-1 border-bottom border-secondary border-opacity-25'));
          }
        }
      }
    } catch (_) {}
  }

  async function checkPayoutBalance() {
    const out = get('payoutBalanceInfo');
    if (!out) return;
    out.textContent = 'Checking PayOS payout channel...';
    try {
      const res = await fetch(`${apiBase}/payouts/account-balance`, { credentials: 'same-origin' });
      const b = await res.json();
      out.textContent = `[${b.mode}] ${b.liveVerified ? 'LIVE VERIFIED' : 'NOT VERIFIED'} • Account: ${b.accountNumberMasked || 'N/A'} (${b.accountName || '-'}) • Balance: ${b.balance ? fmtVnd(b.balance) : 'N/A'} • ${b.message || ''}`;
    } catch (_) {
      out.textContent = 'Unable to query PayOS payout balance.';
    }
  }

  function openSingleConfirmModal(r) {
    const cashVal = Math.round(Number(r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal) || 0);
    pendingConfirmAction = { type: 'SINGLE', refundRequestId: r.id, ids: [r.id], expectedTotalVnd: cashVal, detailSnapshot: r };
    const initialRow = buildPreviewRowFromDetail(r);
    renderConfirmModalContent(
      `Confirm Single Payout Approval: ${r.requestCode}`,
      [initialRow],
      [],
      { livePayoutEnabled: Boolean(r.livePayoutEnabled), payoutMode: r.payoutMode || 'LIVE', blockedCount: initialRow.feeBlocked ? 1 : 0 }
    );
    const balNote = get('confirmSourceBalanceNote');
    if (balNote) {
      balNote.textContent = 'Checking PayOS payout wallet balance...';
      fetch(`${apiBase}/payouts/account-balance`, { credentials: 'same-origin' })
        .then(res => (res && res.ok ? res.json() : null))
        .then(b => {
          if (!b || !balNote) return;
          const balTxt = `PayOS Source Wallet (${b.mode || 'LIVE'}): ${b.accountNumberMasked || 'N/A'} • Available Balance: ${b.balance ? fmtVnd(b.balance) : 'Unknown'} (${b.liveVerified ? 'Verified' : 'Not Verified'})`;
          balNote.textContent = balTxt;
          if (get('confirmElevenBalance')) get('confirmElevenBalance').textContent = balTxt;
        })
        .catch(() => {});
    }
    if (r.id) {
      fetch(`${apiBase}/refunds/${r.id}/payout/preview`, { credentials: 'same-origin' })
        .then(res => (res && res.ok ? res.json() : null))
        .then(preview => {
          if (!preview || !pendingConfirmAction || pendingConfirmAction.type !== 'SINGLE' || pendingConfirmAction.refundRequestId !== r.id) return;
          if (!Array.isArray(preview.eligibleItems) && !Array.isArray(preview.ineligibleItems)) return;
          const allItems = [...(preview.eligibleItems || []), ...(preview.ineligibleItems || [])];
          if (!allItems.length) return;
          renderConfirmModalContent(
            `Confirm Single Payout Approval: ${r.requestCode}`,
            preview.eligibleItems && preview.eligibleItems.length ? preview.eligibleItems : allItems,
            preview.ineligibleItems || [],
            preview
          );
        })
        .catch(() => {});
    }
  }

  function buildPreviewRowFromDetail(r) {
    const amt = Math.round(Number(r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal) || 0);
    const feeCls = r.feeAssessmentStatus || 'SENDER_PAYS';
    const isBlocked = r.workflowStatus === 'PAYOUT_BLOCKED' || r.payoutStatus === 'PAYOUT_BLOCKED' || Boolean(r.payoutBlockedReason)
      || ['RECIPIENT_DEDUCTED', 'UNKNOWN', 'UNVERIFIED'].includes(String(feeCls).toUpperCase());
    return {
      refundRequestId: r.id,
      requestCode: r.requestCode,
      bookingCode: r.bookingCode,
      cinemaName: r.cinemaName,
      customerName: r.customerName || r.accountHolderName || r.purchaseEmail,
      accountHolderName: r.accountHolderName,
      toBankName: r.toBankName,
      toBin: r.toBin,
      toAccountNumberMasked: r.toAccountNumberMasked,
      transferDescription: r.transferDescription,
      refundMethod: r.refundMethod || 'BANK_PAYOUT_FALLBACK',
      feeClassification: feeCls,
      estimatedFeeVnd: Number(r.feeAmountVnd || 0),
      netRecipientVnd: Number(r.netRecipientVnd || amt),
      guaranteedFullReceipt: r.guaranteedFullReceipt !== false && !isBlocked,
      feeBlocked: isBlocked,
      feeBlockReason: r.payoutBlockedReason || '',
      amountVnd: amt
    };
  }

  async function openBatchConfirmModal() {
    const ids = Array.from(selectedQueueItems.keys());
    if (!ids.length) return;
    const res = await fetch('/api/admin/refunds/payout/batch-preview', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
      credentials: 'same-origin',
      body: JSON.stringify({ refundRequestIds: ids })
    });
    if (!res.ok) return;
    const preview = await res.json();
    const eligibleIds = (preview.eligibleItems || []).map(i => i.refundRequestId);
    pendingConfirmAction = {
      type: 'BATCH',
      ids: eligibleIds,
      expectedTotalVnd: Number(preview.totalAmountVnd || 0)
    };
    renderConfirmModalContent(
      `Confirm Batch Payout Approval (${preview.eligibleCount} request(s))`,
      preview.eligibleItems || [],
      preview.ineligibleItems || [],
      preview
    );
  }

  function renderConfirmModalContent(titleText, eligibleItems, ineligibleItems, previewMeta = null) {
    const modal = get('payoutConfirmModal');
    if (!modal) {
      // Fallback for headless environments without modal DOM
      if (typeof window !== 'undefined' && typeof window.confirm === 'function') {
        const sum = eligibleItems.reduce((a, b) => a + Number(b.amountVnd || 0), 0);
        if (window.confirm(`${titleText}\nTotal: ${fmtVnd(sum)}`)) executePendingConfirm();
      }
      return;
    }
    if (get('confirmModalTitle')) get('confirmModalTitle').textContent = titleText;
    const sum = eligibleItems.reduce((a, b) => a + Number(b.amountVnd || 0), 0);
    if (get('confirmSelectedCount')) get('confirmSelectedCount').textContent = String(eligibleItems.length);
    if (get('confirmSelectedTotal')) get('confirmSelectedTotal').textContent = fmtVnd(sum);

    const pfBanner = get('confirmPreflightBanner');
    if (pfBanner && previewMeta) {
      const liveFlag = Boolean(previewMeta.livePayoutEnabled);
      const modeStr = previewMeta.payoutMode || 'LIVE';
      const policyStr = previewMeta.configuredFeePolicy || 'SENDER_PAYS';
      pfBanner.textContent = `Mode: LIVE_PAYOUT_ENABLED=${liveFlag ? 'TRUE' : 'FALSE'} (${modeStr}) • Fee Policy: ${policyStr} • Customer receives 100% of approved refund amount.`;
      pfBanner.className = liveFlag ? 'alert alert-danger py-2 small mb-2' : 'alert alert-info py-2 small mb-2';
    }

    const blockedItems = [...eligibleItems, ...ineligibleItems].filter(i => i && (i.feeBlocked || i.workflowStatus === 'PAYOUT_BLOCKED' || i.payoutStatus === 'PAYOUT_BLOCKED'));
    const feeBlockedBanner = get('confirmFeeBlockedBanner');
    if (feeBlockedBanner) {
      if (blockedItems.length) {
        feeBlockedBanner.classList.remove('d-none');
        feeBlockedBanner.textContent = `PAYOUT BLOCKED (PAYOUT_BLOCKED): ${blockedItems.map(i => `${i.requestCode} (${i.feeBlockReason || i.feeClassification || 'Transfer fee policy does not guarantee 100% receipt'})`).join(' | ')}`;
      } else {
        feeBlockedBanner.classList.add('d-none');
        feeBlockedBanner.textContent = '';
      }
    }

    const warn = get('confirmIneligibleWarning');
    if (warn) {
      if (ineligibleItems.length) {
        warn.classList.remove('d-none');
        warn.textContent = `${ineligibleItems.length} ineligible request(s) will be skipped: `
          + ineligibleItems.map(i => `${i.requestCode} (${(i.ineligibleReasons || [i.feeBlockReason || 'Ineligible']).join(', ')})`).join(' | ');
      } else {
        warn.classList.add('d-none');
        warn.textContent = '';
      }
    }

    const grid11 = get('confirmElevenFieldsGrid');
    if (grid11) {
      grid11.replaceChildren();
      const primary = eligibleItems[0] || ineligibleItems[0] || null;
      const metaDetail = pendingConfirmAction?.detailSnapshot || null;
      const refId = metaDetail?.nextPayoutReference || (primary ? `RF${primary.refundRequestId}A1` : 'AUTO');
      const prevRefunded = Number(metaDetail?.previouslyRefundedCashVnd || 0);
      const fields = [
        ['1. Refund Request Code(s)', eligibleItems.length > 1 ? `${eligibleItems.length} requests (${eligibleItems.map(i => i.requestCode).join(', ')})` : (primary?.requestCode || '-')],
        ['2. Approved Refund Amount', fmtVnd(sum)],
        ['3. Previously Refunded on Booking', fmtVnd(prevRefunded)],
        ['4. Recipient Bank', primary ? `${primary.toBankName || '-'} (${primary.toBin || ''})` : '-'],
        ['5. Recipient Account (Masked)', primary?.toAccountNumberMasked || '-'],
        ['6. Account Holder Name', primary?.accountHolderName || primary?.customerName || '-'],
        ['7. PayOS Transfer Fee', primary ? `${fmtVnd(primary.estimatedFeeVnd || 0)} (${primary.feeClassification || 'SENDER_PAYS'})` : '0 VND'],
        ['8. Net Customer Receipt (100%)', primary ? fmtVnd(eligibleItems.reduce((a, b) => a + Number(b.netRecipientVnd ?? b.amountVnd ?? 0), 0)) : '0 VND'],
        ['9. PayOS Source Wallet Balance', get('confirmSourceBalanceNote')?.textContent || 'Checking PayOS payout wallet balance...'],
        ['10. Unique Payout Reference ID', refId],
        ['11. Payout Confirmation', 'This PayOS transfer cannot be undone once dispatched.']
      ];
      for (const [k, v] of fields) {
        const row = el('div', '', 'd-flex justify-content-between gap-2 py-1 border-bottom border-secondary border-opacity-25');
        const valEl = el('span', v, 'fw-semibold text-end text-warning');
        if (k.startsWith('9.')) valEl.id = 'confirmElevenBalance';
        row.append(el('span', k, 'text-secondary'), valEl);
        grid11.append(row);
      }
    }

    const tbody = get('confirmItemTableBody');
    if (tbody) {
      tbody.replaceChildren();
      for (const it of eligibleItems) {
        const tr = el('tr');
        const feeTag = it.feeClassification ? ` • Fee: ${it.feeClassification} (${fmtVnd(it.estimatedFeeVnd || 0)})` : '';
        const methodTag = it.refundMethod ? ` [${it.refundMethod}]` : '';
        const descTag = it.transferDescription ? ` • Desc: ${it.transferDescription}` : '';
        tr.append(
          el('td', it.requestCode, 'font-monospace fw-bold'),
          el('td', `${it.bookingCode || ''}${it.cinemaName ? ' (' + it.cinemaName + ')' : ''}`),
          el('td', `${it.customerName || '-'}${it.accountHolderName && it.accountHolderName !== it.customerName ? ' / ' + it.accountHolderName : ''}`),
          el('td', `${it.toBankName || ''} (${it.toBin || ''}) • ${it.toAccountNumberMasked || ''}${methodTag}${feeTag}${descTag}`),
          el('td', `${fmtVnd(it.amountVnd)}${it.netRecipientVnd ? ' (Receives: ' + fmtVnd(it.netRecipientVnd) + ')' : ''}`, 'text-warning fw-bold')
        );
        tbody.append(tr);
      }
    }
    if (get('confirmModalError')) {
      get('confirmModalError').className = 'alert alert-danger py-2 small d-none';
      get('confirmModalError').textContent = '';
    }
    if (get('confirmNoteInput')) get('confirmNoteInput').value = '';
    if (get('confirmExplicitHumanCheck')) get('confirmExplicitHumanCheck').checked = false;
    if (get('confirmLimitOverrideApproved')) get('confirmLimitOverrideApproved').checked = false;
    if (get('confirmLimitOverrideReason')) get('confirmLimitOverrideReason').value = '';
    const hasBlockedEligible = eligibleItems.some(i => i.feeBlocked || i.workflowStatus === 'PAYOUT_BLOCKED');
    if (get('btnConfirmExecute')) get('btnConfirmExecute').disabled = eligibleItems.length === 0 || hasBlockedEligible;
    modal.classList.remove('d-none');
  }

  async function executePendingConfirm() {
    if (!pendingConfirmAction) return;
    const execBtn = get('btnConfirmExecute');
    const cancelBtn = get('btnConfirmCancel');
    const errBox = get('confirmModalError');
    const humanCb = get('confirmExplicitHumanCheck');
    if (humanCb && !humanCb.checked) {
      if (errBox) {
        errBox.className = 'alert alert-danger py-2 small';
        errBox.textContent = 'Please check the confirmation box after verifying all 11 details and authorizing real-money payout.';
      }
      return;
    }
    const noteVal = get('confirmNoteInput')?.value?.trim() || '';

    if (execBtn) execBtn.disabled = true;
    if (cancelBtn) cancelBtn.disabled = true;
    if (errBox) errBox.classList.add('d-none');

    try {
      if (pendingConfirmAction.type === 'SINGLE') {
        const id = pendingConfirmAction.refundRequestId;
        const singlePayload = { note: noteVal };
        const res = await fetch(`${apiBase}/refunds/${id}/payout/approve`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
          credentials: 'same-origin',
          body: JSON.stringify(singlePayload)
        });
        const body = await res.json().catch(() => ({}));
        if (!res.ok) {
          if (errBox) {
            errBox.textContent = body.message || `Payout approval failed (HTTP ${res.status}).`;
            errBox.classList.remove('d-none');
          }
          return;
        }
        selectedQueueItems.delete(id);
        get('payoutConfirmModal')?.classList.add('d-none');
        await openRefundDetail(id);
      } else {
        const res = await fetch('/api/admin/refunds/payout/batch-approve', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
          credentials: 'same-origin',
          body: JSON.stringify({
            refundRequestIds: pendingConfirmAction.ids,
            expectedTotalVnd: pendingConfirmAction.expectedTotalVnd,
            strictTotalMatch: true,
            note: noteVal
          })
        });
        const batchRes = await res.json().catch(() => ({}));
        if (!res.ok) {
          if (errBox) {
            errBox.textContent = batchRes.message || `Batch approval failed (HTTP ${res.status}).`;
            errBox.classList.remove('d-none');
          }
          return;
        }
        for (const id of pendingConfirmAction.ids) selectedQueueItems.delete(id);
        get('payoutConfirmModal')?.classList.add('d-none');
        renderBatchResultPanel(batchRes);
      }
      await loadPayoutQueue();
      await loadRefunds();
      await loadPayoutTransactions();
      await loadLimitsSummary();
    } catch (err) {
      if (errBox) {
        errBox.textContent = err?.message || 'Server connection error during payout approval.';
        errBox.classList.remove('d-none');
      }
    } finally {
      if (execBtn) execBtn.disabled = false;
      if (cancelBtn) cancelBtn.disabled = false;
      pendingConfirmAction = null;
      updateBatchActionBar();
    }
  }

  function renderBatchResultPanel(batchRes) {
    const panel = get('batchPayoutResultPanel');
    const summary = get('batchResultSummary');
    const tbody = get('batchResultTableBody');
    if (!panel || !summary || !tbody) return;
    panel.classList.remove('d-none');
    summary.replaceChildren(
      el('div', `Batch ${batchRes.batchCode} • Overall Status: ${batchRes.overallStatus} • Mode: ${batchRes.payoutMode || 'LIVE'} (LIVE=${batchRes.livePayoutEnabled ? 'TRUE' : 'FALSE'})`, 'fw-bold text-white mb-1'),
      el('div', `Eligible: ${batchRes.eligibleCount}/${batchRes.requestedCount} | Succeeded: ${batchRes.succeededCount} | Processing: ${batchRes.processingCount} | Unknown (UNKNOWN): ${batchRes.unknownOutcomeCount} | Blocked (PAYOUT_BLOCKED): ${batchRes.blockedCount ?? 0} | Failed: ${batchRes.failedCount} | Skipped: ${batchRes.skippedCount} • Succeeded Total: ${fmtVnd(batchRes.succeededTotalAmount)}`, 'small text-info')
    );
    tbody.replaceChildren();
    for (const r of batchRes.results || []) {
      const stage = formatPayoutStage(r.resultStatus, r.workflowStatus || r.payoutStatus);
      const tr = el('tr');
      const badgeTd = el('td');
      badgeTd.append(el('span', `${stage.label} (${r.resultStatus})`, `badge ${stage.cls}`));
      const feeNote = r.feeClassification ? ` [${r.feeClassification}${r.netRecipientVnd ? ' • Receives ' + fmtVnd(r.netRecipientVnd) : ''}]` : '';
      tr.append(
        el('td', r.requestCode || `#${r.refundRequestId}`, 'font-monospace fw-bold'),
        el('td', r.bookingCode || '-'),
        el('td', `${r.customerName || '-'} • ${r.recipientBank || ''} ${r.maskedAccount || ''}`),
        el('td', `${fmtVnd(r.amount)}${feeNote}`, 'text-warning'),
        badgeTd,
        el('td', `${r.referenceId || '-'} / ${r.payosPayoutId || '-'}`),
        el('td', r.message || '', 'small')
      );
      tbody.append(tr);
    }
  }

  function openRejectModal(r) {
    pendingRejectRequestId = r.id;
    const modal = get('payoutRejectModal');
    if (!modal) return;
    if (get('rejectRequestSummary')) {
      const cashVal = r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal;
      get('rejectRequestSummary').textContent = `${r.requestCode} • ${r.bookingCode} • ${fmtVnd(cashVal)} • ${r.toBankName || ''} ${r.toAccountNumberMasked || ''}`;
    }
    if (get('rejectReasonInput')) get('rejectReasonInput').value = '';
    if (get('rejectModalError')) {
      get('rejectModalError').className = 'alert alert-danger py-2 small d-none';
      get('rejectModalError').textContent = '';
    }
    modal.classList.remove('d-none');
  }

  async function executeRejectPayout() {
    if (!pendingRejectRequestId) return;
    const reason = get('rejectReasonInput')?.value?.trim() || '';
    const errBox = get('rejectModalError');
    if (!reason) {
      if (errBox) {
        errBox.textContent = 'Please enter a payout rejection reason.';
        errBox.classList.remove('d-none');
      }
      return;
    }
    const execBtn = get('btnRejectExecute');
    if (execBtn) execBtn.disabled = true;
    try {
      const res = await fetch(`${apiBase}/refunds/${pendingRejectRequestId}/payout/reject`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify({ reason })
      });
      const body = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (errBox) {
          errBox.textContent = body.message || `Payout rejection failed (HTTP ${res.status}).`;
          errBox.classList.remove('d-none');
        }
        return;
      }
      selectedQueueItems.delete(pendingRejectRequestId);
      get('payoutRejectModal')?.classList.add('d-none');
      const rejectedId = pendingRejectRequestId;
      pendingRejectRequestId = null;
      await openRefundDetail(rejectedId);
      await loadPayoutQueue();
      await loadRefunds();
    } finally {
      if (execBtn) execBtn.disabled = false;
    }
  }

  async function holdForBankReverify(refundId) {
    let reason = '';
    if (typeof window !== 'undefined' && typeof window.prompt === 'function') {
      const entered = window.prompt('Enter reason to hold and request customer bank account re-verification (required):');
      if (entered === null) return;
      reason = entered.trim();
    }
    if (!reason) {
      if (typeof window !== 'undefined' && typeof window.alert === 'function') {
        window.alert('Please enter a reason to hold and request bank re-verification.');
      }
      return;
    }
    try {
      const res = await fetch(`${apiBase}/refunds/${refundId}/payout/hold-for-reverify`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify({ reason })
      });
      const body = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (typeof window !== 'undefined' && typeof window.alert === 'function') {
          window.alert(body.message || `Unable to hold request (HTTP ${res.status}).`);
        }
        return;
      }
      selectedQueueItems.delete(refundId);
      await loadPayoutQueue();
      await loadRefunds();
      const detailBox = get('opsRefundDetailPanel');
      if (detailBox && !detailBox.classList.contains('d-none')) {
        await openRefundDetail(refundId);
      }
    } catch (_) {
      if (typeof window !== 'undefined' && typeof window.alert === 'function') {
        window.alert('Connection error while holding refund request.');
      }
    }
  }

  function resolveDetailVisibilityState(r) {
    const reqSt = String(r.requestStatus || '').toUpperCase();
    const wfSt = String(r.workflowStatus || '').toUpperCase();
    const ps = String(r.payoutStatus || '').toUpperCase();
    const isTerminal = ['COMPLETED', 'PAYOUT_SUCCEEDED', 'SUCCESS', 'REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE', 'CANCELLED'].includes(reqSt)
      || ['SUCCESS', 'REJECTED', 'CANCELLED'].includes(wfSt);
    const isAwaitingPayout = !isTerminal && (
      ['AWAITING_PAYOUT_APPROVAL', 'BUSINESS_APPROVED'].includes(reqSt)
      || ['AWAITING_APPROVAL', 'PENDING_ADMIN'].includes(ps)
      || ['APPROVED', 'PAYOUT_PENDING', 'PAYOUT_BLOCKED'].includes(wfSt)
    );
    const isProcessingOrUnknown = !isTerminal && !isAwaitingPayout && (reqSt === 'PAYOUT_PROCESSING' || reqSt === 'PAYOUT_APPROVED' || ['PROCESSING', 'PENDING', 'UNKNOWN'].includes(ps) || ['PROCESSING', 'UNKNOWN'].includes(wfSt));
    const isUnknownManual = !isTerminal && (wfSt === 'UNKNOWN' || ps === 'UNKNOWN' || Boolean(r.latestPayout && r.latestPayout.unknownOutcome));
    const isPayoutFailed = !isTerminal && (reqSt === 'PAYOUT_FAILED' || ps === 'FAILED' || wfSt === 'FAILED');
    const isNewPending = !isTerminal && !isAwaitingPayout && !isProcessingOrUnknown && !isPayoutFailed
      && ['PENDING_REVIEW', 'REQUESTED'].includes(reqSt);
    const isUnderVerification = !isTerminal && !isAwaitingPayout && !isProcessingOrUnknown && !isPayoutFailed
      && reqSt === 'UNDER_VERIFICATION';
    const isMoreInfo = !isTerminal && !isAwaitingPayout && !isProcessingOrUnknown && !isPayoutFailed
      && reqSt === 'MORE_INFO_REQUIRED';
    const isReadyToApprove = !isTerminal && !isAwaitingPayout && !isProcessingOrUnknown && !isPayoutFailed && !isNewPending && !isUnderVerification && !isMoreInfo
      && (['VERIFIED', 'PENDING_APPROVAL'].includes(reqSt) || reqSt.endsWith('_TO_ADMIN') || wfSt === 'UNDER_REVIEW');
    return {
      reqSt, wfSt, ps,
      isTerminal, isAwaitingPayout, isProcessingOrUnknown, isUnknownManual, isPayoutFailed,
      isNewPending, isUnderVerification, isMoreInfo, isReadyToApprove
    };
  }

  async function openRefundDetail(id) {
    const res = await fetch(`${apiBase}/refunds/${id}`, { credentials: 'same-origin' });
    if (!res.ok) return;
    const r = await res.json();
    const box = get('opsRefundDetailPanel');
    if (!box) return;
    box.classList.remove('d-none');
    box.replaceChildren();

    const stage = formatPayoutStage(r.payoutDisplayStage || r.workflowStatus, r.requestStatus);
    const vis = resolveDetailVisibilityState(r);
    const monitoringOnly = isMonitoringOnlyForCinema(r.cinemaId, r);
    const needsTakeover = requiresExplicitAdminTakeover(r);
    const canMutate = !monitoringOnly && !needsTakeover;

    const sectionCard = (secId, titleText, extraCls = '') => {
      const sec = el('section', '', `rfd-subcard mb-3${extraCls ? ' ' + extraCls : ''}`);
      sec.id = secId;
      sec.append(el('h6', titleText, 'text-white mb-2'));
      return sec;
    };

    const header = el('div', '', 'd-flex justify-content-between align-items-start flex-wrap gap-2 mb-3 pb-2 border-bottom border-secondary border-opacity-25');
    const titleBox = el('div');
    const h5 = el('h5', `${r.requestCode} — ${r.requestStatus}${r.workflowStatus ? ' (' + r.workflowStatus + ')' : ''} `, 'mb-1 text-white');
    h5.append(el('span', stage.label, `badge ${stage.cls} ms-2`));
    const ownerInfo = r.currentOperationalOwner ? ` • Operator: ${r.currentOperationalOwner}` : '';
    const emailInfo = r.emailDeliveryStatus ? ` • Email: ${r.emailDeliveryStatus}` : '';
    titleBox.append(h5, el('div', `Cinema: ${r.cinemaName || '-'}${ownerInfo}${emailInfo}`, 'small text-info'));

    const actionGroup = el('div', '', 'd-flex gap-2 flex-wrap');
    actionGroup.id = 'opsRefSec8Actions';
    const openFullLink = el('a', 'Open Full Detail Page', 'btn btn-sm btn-outline-light');
    openFullLink.href = `${roleScope === 'admin' ? '/admin' : '/manager'}/refunds/${r.id}`;
    const btnCustModal = el('button', 'Customer Profile', 'btn btn-sm btn-outline-light');
    btnCustModal.onclick = () => openCustomerProfileModal({ doc, apiBase, refundId: r.id, fetchImpl: fetch });
    const btnBookModal = el('button', 'Booking Details', 'btn btn-sm btn-outline-light');
    btnBookModal.onclick = () => openBookingDetailsModal({ doc, apiBase, refundId: r.id, fetchImpl: fetch });
    const btnFinModal = el('button', 'Financial Breakdown', 'btn btn-sm btn-outline-info');
    btnFinModal.onclick = () => openFinancialBreakdownModal({ doc, detail: r });
    const btnActModal = el('button', 'Activity History', 'btn btn-sm btn-outline-light');
    btnActModal.onclick = () => openActivityHistoryModal({ doc, apiBase, refundId: r.id, fetchImpl: fetch });
    actionGroup.append(openFullLink, btnCustModal, btnBookModal, btnFinModal, btnActModal);
    const retryStatusOut = el('div', '', 'd-none');

    if (monitoringOnly) {
      box.append(el('div',
        `This cinema has an active assigned Manager (${r.assignedManagerNames || 'Cinema Manager'}) — Admin is in monitoring & audit mode.`,
        'alert alert-warning py-2 small fw-semibold mb-3'));
    } else if (needsTakeover) {
      const tkBanner = el('div', '', 'alert alert-warning py-2 small fw-semibold mb-3 d-flex justify-content-between align-items-center flex-wrap gap-2');
      tkBanner.append(el('span', 'This cinema has no active Manager. Confirm Take Over Refund Operations before taking actions.'));
      const tkBtn = el('button', 'Take Over Refund Operations', 'btn btn-sm btn-warning text-dark fw-semibold');
      tkBtn.id = 'btnAdminOpenTakeover';
      tkBtn.onclick = () => openTakeoverModal(r);
      tkBanner.append(tkBtn);
      box.append(tkBanner);
    } else if (roleScope === 'admin' && r.adminTakeoverActive) {
      box.append(el('div',
        `Admin takeover active (${r.adminTakeoverByName || 'Admin'} • Reason: ${r.adminTakeoverReason || '-'})`,
        'alert alert-info py-2 small fw-semibold mb-3'));
    }

    // Customer & Request Summary
    const sec1 = sectionCard('opsRefSec1Summary', 'Request & Customer Information', 'mb-0');
    sec1.append(
      el('div', `Customer: ${r.customerName || 'N/A'} • Email: ${r.purchaseEmail || '-'}${r.customerPhone ? ' • Phone: ' + r.customerPhone : ''}`, 'small text-light mb-1'),
      el('div', `Reason Group: ${r.reasonCategory || '-'} • Description: ${r.description || '-'}`, 'small text-light mb-1'),
      el('div', `Reviewer: ${r.reviewedByName || 'Unassigned'} (${r.reviewedByRole || '-'})${r.reviewedAt ? ' at ' + String(r.reviewedAt).slice(0, 19).replace('T', ' ') : ''}`, 'small text-secondary mb-1')
    );
    if (r.refundDeadlineAt || r.deadlineBasis || r.deadlineExceeded) {
      sec1.append(el('div', `Deadline: ${r.refundDeadlineAt ? String(r.refundDeadlineAt).slice(0, 19).replace('T', ' ') : 'N/A'} • ${r.deadlineExceeded ? 'OVERDUE' : 'ON TIME'}${r.deadlineExceptionReason ? ' • Exception: ' + r.deadlineExceptionReason : ''}`,
        `small ${r.deadlineExceeded && !r.deadlineExceptionReason ? 'text-danger fw-semibold' : 'text-secondary'}`));
    }

    // Ticket / Showtime / Seats Details
    const sec2 = sectionCard('opsRefSec2Booking', 'Booking, Showtime & Seats', 'mb-0');
    const seatTxt = Array.isArray(r.seatLabels) && r.seatLabels.length ? r.seatLabels.join(', ') : '-';
    sec2.append(
      el('div', `Booking Code: ${r.bookingCode || '-'} (${r.orderType || '-'}) • Cinema: ${r.cinemaName || '-'}`, 'small text-light mb-1'),
      el('div', `Movie: ${r.movieTitle || '-'} • Showtime: ${r.showtimeStartAt ? String(r.showtimeStartAt).replace('T', ' ').slice(0, 16) : '-'} • Room: ${r.roomName || '-'}`, 'small text-light mb-1'),
      el('div', `Seats: ${seatTxt}`, 'small text-secondary')
    );

    // Payment & Voucher Breakdown + Payout Info
    const sec3 = sectionCard('opsRefSec3Payment', 'Payment Breakdown & Beneficiary', 'mb-0');
    if (r.originalPayment) {
      sec3.append(el('div', `Original Payment: Order ${r.originalPayment.orderCode || '-'} • ${fmtVnd(r.originalPayment.amount)} • ${r.originalPayment.paymentMethod || ''} (${r.originalPayment.paymentStatus || ''})`, 'small text-success mb-1'));
    }
    const remCap = r.remainingRefundableAfterCurrentVnd ?? r.maxRefundableCashVnd;
    sec3.append(
      el('div', `Voucher: ${r.bookingVoucherCode || 'None'} • Discount: ${fmtVnd(r.bookingDiscountAmount || 0)} • Previously Refunded: ${fmtVnd(r.previouslyRefundedCashVnd || 0)} • Active Reservations: ${fmtVnd(r.activeReservationsCashVnd || 0)}${remCap !== undefined && remCap !== null ? ' • Remaining Cap: ' + fmtVnd(remCap) : ''}`, 'small text-light mb-1'),
      el('div', `Requested Cash: ${fmtVnd(r.requestedCashTotal)} • Approved Cash: ${fmtVnd(r.approvedCashTotal)} • Approved Voucher: ${fmtVnd(r.approvedVoucherTotal)}`, 'small text-warning mb-1'),
      el('div', `Recipient Bank: ${r.toBankName || '-'} (${r.toBin || ''}) • Account: ${r.toAccountNumberMasked || 'N/A'} • Holder: ${r.accountHolderName || '-'}${r.savedBankAccountId ? ' • Source: Saved Account #' + r.savedBankAccountId : ''}${r.bankNote ? ' • Bank Note: ' + r.bankNote : ''} • Payout: ${r.payoutStatus || '-'}`, 'small text-info mb-1')
    );
    if (r.feeAssessmentStatus || r.netRecipientVnd || r.feeAmountVnd !== undefined) {
      sec3.append(el('div', `Fee: ${fmtVnd(r.feeAmountVnd || 0)} (${r.feeAssessmentStatus || 'SENDER_PAYS'}) • Net Received: ${fmtVnd(r.netRecipientVnd ?? (r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal))}`,
        `small ${r.guaranteedFullReceipt === false ? 'text-danger fw-bold' : 'text-success'}`));
    }
    if (r.payoutEligibilityErrors && r.payoutEligibilityErrors.length && vis.isAwaitingPayout) {
      sec3.append(el('div', `Payout Eligibility Warnings: ${r.payoutEligibilityErrors.join('; ')}`, 'small text-danger mt-1'));
    }

    // Original Refund Items & Evidence
    const sec4 = sectionCard('opsRefSec4ItemsEvidence', 'Refunded Items & Evidence', 'mb-0');
    const evList = Array.isArray(r.evidenceFiles) && r.evidenceFiles.length
      ? r.evidenceFiles
      : (r.evidenceUrl ? [{ url: normalizeAuthenticatedEvidenceUrl(r.evidenceUrl), fileName: 'Evidence', category: 'INITIAL_EVIDENCE' }] : []);
    if (evList.length) {
      const btnEv = el('button', 'Preview Evidence', 'btn btn-sm btn-outline-info mb-2 me-2');
      btnEv.onclick = () => openEvidenceViewerModal({ doc, evidenceList: evList, initialIndex: 0 });
      sec4.append(btnEv);
    }
    if (r.evidenceUrl) {
      const link = doc.createElement('a');
      link.href = normalizeAuthenticatedEvidenceUrl(r.evidenceUrl);
      link.target = '_blank';
      link.rel = 'noopener noreferrer';
      link.className = 'btn btn-sm btn-outline-light mb-2';
      link.textContent = 'Open Evidence File';
      sec4.append(link);
    }

    // Incident Information
    const sec5 = sectionCard('opsRefSec5Incidents', 'Linked Incidents');
    if (r.relatedIncidents && r.relatedIncidents.length) {
      for (const inc of r.relatedIncidents) {
        sec5.append(el('div', `• ${inc.incidentCode} [${inc.incidentGroup}] — ${inc.title || ''} (${inc.managerVerifiedByName || inc.status || 'VERIFIED'})`, 'small text-info mb-1'));
      }
    } else {
      sec5.append(el('div', 'No cinema incident linked to this booking.', 'small text-secondary'));
    }

    // Processing Timeline & Communications
    const sec6 = sectionCard('opsRefSec6Timeline', 'Timeline & Communications');
    if (r.payoutTransactions && r.payoutTransactions.length) {
      for (const tx of r.payoutTransactions) {
        const txStage = formatPayoutStage(tx.unknownOutcome ? 'UNKNOWN_OUTCOME' : tx.status, tx.status);
        sec6.append(el('div',
          `[Payout #${tx.attemptCount}] ${tx.referenceId}${tx.batchCode ? ' (' + tx.batchCode + ')' : ''} • ${fmtVnd(tx.amount)} • ${txStage.label} (${tx.status}) • PayOS ID: ${tx.payosPayoutId || 'N/A'}`,
          'small text-info py-1 border-bottom border-secondary border-opacity-25'));
      }
    }
    for (const h of r.history || []) {
      sec6.append(el('div',
        `[${h.createdAt ? String(h.createdAt).slice(0, 19).replace('T', ' ') : ''}] ${h.action} (${h.actorName || h.actorRole}) : ${h.previousStatus || '-'} -> ${h.newStatus}${h.note ? ' — ' + h.note : ''}`,
        'small text-secondary py-1'));
    }
    for (const c of r.communications || []) {
      sec6.append(el('div', `[${c.senderType}] ${c.senderName || ''}: ${c.message}`, 'small text-light py-1'));
    }

    // Notes & Decision
    const sec7 = sectionCard('opsRefSec7InternalNotes', 'Notes & Decision');
    sec7.append(
      el('div', `Decision Note: ${r.decisionNote || '-'}`, 'small text-light mb-1'),
      el('div', `Internal Note: ${r.internalNote || 'None'}`, 'small text-warning')
    );

    // State-contextual operational actions (NEVER shown for Monitoring-Only Admin or unconfirmed Takeover)
    const confirmPayoutAction = (verb, cashAmount) => {
      if (typeof window !== 'undefined' && typeof window.confirm === 'function') {
        const msg = `${verb} for ${r.requestCode}\nCash Amount: ${fmtVnd(cashAmount)}\nBank: ${r.toBankName || ''} (${r.toBin || ''})\nAccount: ${r.toAccountNumberMasked || 'N/A'}`;
        return window.confirm(msg);
      }
      return true;
    };

    if (canMutate && vis.isAwaitingPayout) {
      const btnApprovePayout = el('button', 'Execute PayOS Payout', 'btn btn-sm btn-success fw-semibold');
      btnApprovePayout.disabled = !r.payoutEligible || r.workflowStatus === 'PAYOUT_BLOCKED' || r.payoutStatus === 'PAYOUT_BLOCKED';
      btnApprovePayout.onclick = () => openSingleConfirmModal(r);
      const btnHoldReverify = el('button', 'Hold for Bank Re-verification', 'btn btn-sm btn-outline-warning');
      btnHoldReverify.onclick = () => holdForBankReverify(r.id);
      const btnRejectPayout = el('button', 'Reject Payout', 'btn btn-sm btn-danger');
      btnRejectPayout.onclick = () => openRejectModal(r);
      const btnAssessFee = el('button', 'Assess Transfer Fee', 'btn btn-sm btn-outline-info');
      btnAssessFee.onclick = async () => {
        retryStatusOut.className = 'd-none';
        const resp = await fetch(`${apiBase}/refunds/${r.id}/payout/assess-fee`, {
          method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
        });
        const feeRes = await resp.json().catch(() => ({}));
        if (!resp.ok) {
          retryStatusOut.className = 'alert alert-danger mt-2 small';
          retryStatusOut.textContent = (feeRes.errorCode ? `[${feeRes.errorCode}] ` : '') + (feeRes.message || `Fee assessment failed (HTTP ${resp.status}).`);
          return;
        }
        const cls = feeRes.classification || feeRes.feeClassification || 'UNKNOWN';
        const reason = feeRes.reason || feeRes.blockReason || '';
        const alertMsg = `Fee Assessment Result: ${cls} • Fee: ${fmtVnd(feeRes.estimatedFeeVnd || 0)} • Customer Receives: ${fmtVnd(feeRes.netRecipientVnd || 0)} • ${feeRes.blocked ? 'PAYOUT BLOCKED: ' + reason : 'Eligible for 100% receipt'}`;
        const alertCls = feeRes.blocked ? 'alert alert-danger mt-2 small' : 'alert alert-success mt-2 small';
        await openRefundDetail(r.id);
        await loadPayoutQueue();
        const refreshedBox = get('opsRefundDetailPanel');
        if (refreshedBox) refreshedBox.append(el('div', alertMsg, alertCls));
      };
      actionGroup.append(btnApprovePayout, btnHoldReverify, btnAssessFee, btnRejectPayout);
    }

    if (canMutate && vis.isProcessingOrUnknown) {
      const btnReconcile = el('button', 'Reconcile PayOS Transaction', 'btn btn-sm btn-warning fw-semibold');
      btnReconcile.onclick = async () => {
        const cashVal = Number(r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal) || 0;
        if (!confirmPayoutAction('Reconcile PayOS payout', cashVal)) return;
        const resp = await fetch(`${apiBase}/refunds/${r.id}/retry-payout`, {
          method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
        });
        if (!resp.ok) {
          const errBody = await resp.json().catch(() => ({}));
          retryStatusOut.className = 'alert alert-danger mt-2 small';
          retryStatusOut.textContent = errBody.message || `Reconciliation failed (HTTP ${resp.status}).`;
          return;
        }
        await openRefundDetail(r.id);
        await loadPayoutQueue();
        await loadRefunds();
        await loadPayoutTransactions();
        await loadOverviewCounters();
      };
      actionGroup.append(btnReconcile);

      if (vis.isUnknownManual && r.latestPayout?.id) {
        const btnConfirmFailed = el('button', 'Confirm Payout Failed', 'btn btn-sm btn-outline-danger');
        btnConfirmFailed.onclick = () => confirmPayoutFailed(r.latestPayout.id);
        actionGroup.append(btnConfirmFailed);
      }
    }

    if (canMutate && vis.isPayoutFailed) {
      const btnRetryPayout = el('button', 'Retry PayOS Payout', 'btn btn-sm btn-warning fw-semibold');
      btnRetryPayout.onclick = async () => {
        const cashVal = Number(r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal) || 0;
        if (!confirmPayoutAction('Retry cash payout', cashVal)) return;
        const resp = await fetch(`${apiBase}/refunds/${r.id}/retry-payout`, {
          method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
        });
        if (!resp.ok) {
          const errBody = await resp.json().catch(() => ({}));
          retryStatusOut.className = 'alert alert-danger mt-2 small';
          retryStatusOut.textContent = errBody.message || `Payout retry failed (HTTP ${resp.status}).`;
          return;
        }
        await openRefundDetail(r.id);
        await loadPayoutQueue();
        await loadRefunds();
        await loadPayoutTransactions();
      };
      const btnHoldReverify = el('button', 'Hold for Bank Re-verification', 'btn btn-sm btn-outline-warning');
      btnHoldReverify.onclick = () => holdForBankReverify(r.id);
      const btnRejectPayout = el('button', 'Reject Payout', 'btn btn-sm btn-outline-danger');
      btnRejectPayout.onclick = () => openRejectModal(r);
      actionGroup.append(btnRetryPayout, btnHoldReverify, btnRejectPayout);
    }

    if (canMutate && r.voucherStatus === 'FAILED') {
      const btnRetryVoucher = el('button', 'Retry Voucher Only', 'btn btn-sm btn-info');
      btnRetryVoucher.onclick = async () => {
        const resp = await fetch(`${apiBase}/refunds/${r.id}/retry-voucher`, {
          method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
        });
        if (resp.ok) {
          await openRefundDetail(r.id);
          await loadRefunds();
        }
      };
      actionGroup.append(btnRetryVoucher);
    }

    const canReviewStage = canMutate && (vis.isNewPending || vis.isUnderVerification || vis.isMoreInfo || vis.isReadyToApprove);
    const decisionInputs = [];
    for (const item of r.items || []) {
      const row = el('div', '', 'p-2 mb-2 rounded border border-secondary border-opacity-25');
      row.append(
        el('div', `${item.itemLabel} [${item.itemKind}] — Requested Qty: ${item.requestedQuantity} — Status: ${item.itemStatus}`, 'fw-semibold small text-white'),
        el('div', `Gross Price: ${fmtVnd(item.grossUnitPrice ?? (Number(item.netPaidAmount || 0) + Number(item.discountAllocatedAmount || 0)))} | Voucher Allocated: ${fmtVnd(item.discountAllocatedAmount)} | Net Paid (Cap): ${fmtVnd(item.netPaidAmount)} | Approved Cash: ${fmtVnd(item.approvedCashAmount)} | Approved Voucher: ${fmtVnd(item.approvedVoucherAmount)}`, 'small text-secondary')
      );
      if (canReviewStage && vis.isReadyToApprove) {
        const ctrlRow = el('div', '', 'row g-2 mt-1');
        const sel = doc.createElement('select');
        sel.className = 'form-select form-select-sm form-select-dark col-md-3';
        sel.style.maxWidth = '150px';
        for (const optVal of ['APPROVED', 'REJECTED']) {
          const o = el('option', optVal);
          o.value = optVal;
          sel.append(o);
        }
        const qtyInp = doc.createElement('input');
        qtyInp.type = 'number';
        qtyInp.min = '1';
        qtyInp.max = String(item.requestedQuantity);
        qtyInp.value = String(item.requestedQuantity);
        qtyInp.className = 'form-control form-control-sm form-control-dark';
        qtyInp.style.maxWidth = '85px';
        const reasonInp = doc.createElement('input');
        reasonInp.type = 'text';
        reasonInp.placeholder = 'Reason (required if REJECTED)';
        reasonInp.className = 'form-control form-control-sm form-control-dark col';
        ctrlRow.append(sel, qtyInp, reasonInp);
        row.append(ctrlRow);
        decisionInputs.push({ itemId: item.id, sel, qtyInp, reasonInp });
      }
      sec4.append(row);
    }

    header.append(titleBox, actionGroup);
    const topGrid = el('div', '', 'rfd-detail-grid mb-3');
    topGrid.append(sec1, sec2, sec3, sec4);
    box.append(header, retryStatusOut, topGrid, sec5, sec6, sec7);

    if (canReviewStage) {
      let deadlineExcCb = null;
      let deadlineExcReasonInp = null;
      if (r.deadlineExceeded || roleScope === 'admin') {
        const deadlinePanel = el('div', '', 'p-2 mb-2 rounded border border-info small');
        const dlRow = el('div', '', 'row g-2 align-items-center');
        const dlCheckCol = el('div', '', 'col-md-5');
        deadlineExcCb = doc.createElement('input');
        deadlineExcCb.type = 'checkbox';
        deadlineExcCb.className = 'form-check-input me-2';
        deadlineExcCb.id = 'adminDeadlineExceptionApproved';
        const dlLabel = el('label', 'Approve Deadline Exception', 'form-check-label text-info fw-semibold');
        dlCheckCol.append(deadlineExcCb, dlLabel);
        const dlReasonCol = el('div', '', 'col-md-7');
        deadlineExcReasonInp = doc.createElement('input');
        deadlineExcReasonInp.type = 'text';
        deadlineExcReasonInp.id = 'adminDeadlineExceptionReason';
        deadlineExcReasonInp.className = 'form-control form-control-sm form-control-dark';
        deadlineExcReasonInp.placeholder = 'Deadline exception reason (required when checked)...';
        dlReasonCol.append(deadlineExcReasonInp);
        dlRow.append(dlCheckCol, dlReasonCol);
        deadlinePanel.append(dlRow);
        box.append(deadlinePanel);
      }

      const noteInp = doc.createElement('textarea');
      noteInp.className = 'form-control form-control-dark mb-2';
      noteInp.rows = 2;
      noteInp.placeholder = 'Customer-facing explanation (required for More Info or Rejection)...';

      const internalNoteInp = doc.createElement('textarea');
      internalNoteInp.className = 'form-control form-control-dark mb-2';
      internalNoteInp.rows = 2;
      internalNoteInp.placeholder = 'Internal staff note (optional — hidden from customer)...';

      const statusOut = el('div', '', 'd-none');
      const btns = el('div', '', 'd-flex gap-2 flex-wrap');
      const allReviewBtns = [];
      const setReviewButtonsDisabled = disabled => {
        for (const b of allReviewBtns) b.disabled = disabled;
      };
      const sendReviewAction = async (payload) => {
        if (deadlineExcCb?.checked) {
          payload.deadlineExceptionApproved = true;
          payload.deadlineExceptionReason = deadlineExcReasonInp?.value?.trim() || '';
        }
        setReviewButtonsDisabled(true);
        statusOut.className = 'd-none';
        try {
          const resp = await fetch(`${apiBase}/refunds/${r.id}/review`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
            credentials: 'same-origin',
            body: JSON.stringify(payload)
          });
          const d = await resp.json().catch(() => ({}));
          if (!resp.ok) {
            statusOut.className = 'alert alert-danger mt-2 small';
            statusOut.textContent = (d.errorCode || d.code ? `[${d.errorCode || d.code}] ` : '') + (d.message || 'Action failed');
            return;
          }
          await openRefundDetail(r.id);
          await loadRefunds();
          await loadPayoutQueue();
          await loadOverviewCounters();
        } finally {
          setReviewButtonsDisabled(false);
        }
      };

      const makeBtn = (label, cls, onClickFn) => {
        const b = el('button', label, cls);
        b.onclick = onClickFn;
        allReviewBtns.push(b);
        btns.append(b);
        return b;
      };

      if (vis.isNewPending) {
        makeBtn('Start Verification', 'btn btn-sm btn-outline-info', () =>
          sendReviewAction({ action: 'START_VERIFICATION', note: noteInp.value.trim(), internalNote: internalNoteInp.value.trim() || null }));
      }
      if (vis.isUnderVerification || vis.isMoreInfo) {
        makeBtn('Mark Verified', 'btn btn-sm btn-info text-dark fw-semibold', () =>
          sendReviewAction({ action: 'MARK_VERIFIED', note: noteInp.value.trim(), internalNote: internalNoteInp.value.trim() || null }));
      }
      if (vis.isReadyToApprove) {
        makeBtn('Approve Refund (Move to Payout Queue)', 'btn btn-sm btn-success fw-semibold', async () => {
          const itemDecisions = decisionInputs.map(d => ({
            itemId: d.itemId,
            decision: d.sel.value,
            approvedQuantity: Number(d.qtyInp.value || 1),
            reason: d.reasonInp.value.trim()
          }));
          await sendReviewAction({
            action: 'DECIDE_ITEMS',
            note: noteInp.value.trim(),
            internalNote: internalNoteInp.value.trim() || null,
            itemDecisions
          });
        });
      }
      if (vis.isUnderVerification || vis.isReadyToApprove) {
        const incBtn = el('button', 'Create / View Incident', 'btn btn-sm btn-outline-warning');
        incBtn.onclick = () => {
          const tabTrigger = doc.querySelector('[data-bs-target="#mgr-incidents"]');
          if (tabTrigger) tabTrigger.click();
          if (get('opsIncidentFormCard')) get('opsIncidentFormCard').classList.remove('d-none');
          if (get('incFormBookingCode')) get('incFormBookingCode').value = r.bookingCode || '';
        };
        allReviewBtns.push(incBtn);
        btns.append(incBtn);
      }
      if (vis.isNewPending || vis.isUnderVerification || vis.isMoreInfo || vis.isReadyToApprove) {
        makeBtn('Request More Information', 'btn btn-sm btn-warning text-dark', () =>
          sendReviewAction({ action: 'REQUEST_MORE_INFO', note: noteInp.value.trim(), internalNote: internalNoteInp.value.trim() || null }));
        makeBtn('Reject Request', 'btn btn-sm btn-outline-danger', () =>
          sendReviewAction({ action: 'MARK_INELIGIBLE', note: noteInp.value.trim(), internalNote: internalNoteInp.value.trim() || null }));
      }

      box.append(noteInp, internalNoteInp, btns, statusOut);
    }
  }

  async function loadAppeals() {
    const tbody = get('opsAppealTableBody');
    if (!tbody) return;
    const params = new URLSearchParams();
    const cinemaId = get('opsCinemaFilter')?.value;
    const status = get('opsAppealStatusFilter')?.value;
    const search = get('opsAppealSearchInput')?.value?.trim();
    if (cinemaId && roleScope === 'admin') params.set('cinemaId', cinemaId);
    if (status) params.set('status', status);
    if (search) params.set('search', search);

    try {
      const qs = params.toString();
      const res = await fetch(`${apiBase}/refunds/appeals${qs ? '?' + qs : ''}`, { credentials: 'same-origin' });
      tbody.replaceChildren();
      if (!res.ok) return;
      const list = await res.json();
      const rows = Array.isArray(list) ? list : (list.content || []);
      if (!rows.length) {
        const tr = el('tr');
        const td = el('td', 'No refund appeals match current filters.', 'text-secondary py-3 text-center');
        td.colSpan = 6;
        tr.append(td);
        tbody.append(tr);
        return;
      }

      for (const a of rows) {
        const tr = el('tr');
        const stBadge = formatPayoutStage(a.status, a.status);

        const statusTd = el('td');
        statusTd.append(el('span', `${stBadge.label} (${a.status})`, `badge ${stBadge.cls}`));

        const custDisplay = a.customerName ? `${a.customerName} (${a.purchaseEmail || ''})` : (a.purchaseEmail || '-');
        const subDate = a.submittedAt ? String(a.submittedAt).slice(0, 16).replace('T', ' ') : '-';

        const actTd = el('td', '', 'text-end');
        const actWrap = el('div', '', 'd-flex gap-1 justify-content-end flex-wrap');
        const inspectBtn = el('button', 'Details / Review', 'btn btn-sm btn-outline-info');
        inspectBtn.onclick = () => openAppealDetail(a.id);
        actWrap.append(inspectBtn);
        if (a.refundRequestId) {
          const refBtn = el('button', 'Original Request', 'btn btn-sm btn-outline-light');
          refBtn.onclick = () => openRefundDetail(a.refundRequestId);
          actWrap.append(refBtn);
        }
        actTd.append(actWrap);

        tr.append(
          el('td', a.appealCode || `#${a.id}`, 'fw-bold font-monospace text-white'),
          el('td', `${a.refundRequestCode || '#' + a.refundRequestId}${a.cinemaName ? ' (' + a.cinemaName + ')' : ''}`, 'small'),
          el('td', custDisplay, 'small'),
          el('td', subDate, 'small text-secondary'),
          statusTd,
          actTd
        );
        tbody.append(tr);
      }
    } catch (_) {}
  }

  async function openAppealDetail(appealId) {
    const box = get('opsAppealDetailPanel');
    if (!box) return;
    const res = await fetch(`${apiBase}/refunds/appeals/${appealId}`, { credentials: 'same-origin' });
    if (!res.ok) return;
    const a = await res.json();
    box.classList.remove('d-none');
    box.replaceChildren();

    const stBadge = formatPayoutStage(a.status, a.status);
    const title = el('h5', `Appeal ${a.appealCode} (Request ${a.refundRequestCode}) `, 'text-white mb-2');
    title.append(el('span', `${stBadge.label} (${a.status})`, `badge ${stBadge.cls} ms-2`));
    box.append(title);

    const apSec = (id, heading) => {
      const s = el('section', '', 'rfd-subcard mb-2');
      s.id = id;
      s.append(el('div', heading, 'fw-semibold text-white small mb-1'));
      return s;
    };

    const s1 = apSec('opsAppealSec1OrigRefund', 'Original Refund Request');
    s1.append(el('div', `Request Code: ${a.refundRequestCode || '-'} • Movie: ${a.movieTitle || '-'} • Requested Cash: ${fmtVnd(a.requestedCashAmount || 0)} • Original Status: ${a.refundWorkflowStatus || a.refundRequestStatus || '-'}`, 'small text-light'));

    const s2 = apSec('opsAppealSec2Customer', 'Customer & Cinema');
    s2.append(el('div', `Customer: ${a.customerName || '-'} (${a.purchaseEmail || '-'}) • Cinema: ${a.cinemaName || '-'}`, 'small text-light'));

    const s3 = apSec('opsAppealSec3OrigRejection', 'Original Rejection Decision');
    s3.append(
      el('div', `Rejection Reason: ${a.originalRejectionReason || '-'}`, 'small text-danger'),
      el('div', `Rejected At: ${a.rejectedAt ? String(a.rejectedAt).replace('T', ' ').slice(0, 16) : '-'} • Appeal Deadline: ${a.appealDeadlineAt ? String(a.appealDeadlineAt).replace('T', ' ').slice(0, 16) : '-'}`, 'small text-secondary')
    );

    const s4 = apSec('opsAppealSec4ReasonEvidence', 'Appeal Details & Evidence');
    s4.append(el('div', a.appealReason || '-', 'small text-light mb-1'));
    if (a.evidenceUrl) {
      const evLink = doc.createElement('a');
      evLink.href = normalizeAuthenticatedEvidenceUrl(a.evidenceUrl);
      evLink.target = '_blank';
      evLink.rel = 'noopener noreferrer';
      evLink.className = 'small text-info d-inline-block';
      evLink.textContent = `View Evidence (${a.evidenceUrl})`;
      s4.append(evLink);
    }

    const s5 = apSec('opsAppealSec5Decision', 'Appeal Resolution');
    s5.append(el('div', a.decisionNote
      ? `${a.reviewedByName || '-'} (${a.reviewedAt ? String(a.reviewedAt).slice(0, 19).replace('T', ' ') : '-'}) — ${a.decisionNote}`
      : 'No resolution decision yet.', 'small text-warning'));

    const s6 = apSec('opsAppealSec6Internal', 'Internal Notes');
    s6.append(el('div', a.internalNote || 'No internal notes.', 'small text-secondary'));

    const s7 = apSec('opsAppealSec7History', 'Appeal History');
    for (const h of a.history || []) {
      s7.append(el('div',
        `[${h.createdAt ? String(h.createdAt).slice(0, 19).replace('T', ' ') : ''}] ${h.action} (${h.actorRole || '-'}): ${h.previousStatus || '-'} -> ${h.newStatus}${h.note ? ' — ' + h.note : ''}`,
        'small text-secondary py-1 border-bottom border-secondary border-opacity-25'));
    }

    box.append(s1, s2, s3, s4, s5, s6, s7);

    const msgOut = el('div', '', 'd-none');
    const appealMonitoringOnly = isMonitoringOnlyForCinema(a.cinemaId, a);
    const appealNeedsTakeover = requiresExplicitAdminTakeover(a);
    if (appealMonitoringOnly) {
      box.append(el('div',
        'This cinema has an active assigned Manager — Admin is in appeal monitoring mode (resolution buttons are hidden).',
        'alert alert-warning py-2 small fw-semibold mb-2'));
    } else if (appealNeedsTakeover) {
      const tkBtn = el('button', 'Take Over Refund Operations to Handle Appeal', 'btn btn-sm btn-warning text-dark fw-semibold mb-2');
      tkBtn.onclick = () => openTakeoverModal({ id: a.refundRequestId, requestCode: a.refundRequestCode, cinemaName: a.cinemaName, requestStatus: a.refundRequestStatus });
      box.append(tkBtn);
    }
    if (!appealMonitoringOnly && !appealNeedsTakeover && (a.status === 'APPEAL_SUBMITTED' || a.status === 'APPEAL_UNDER_REVIEW')) {
      const noteInp = doc.createElement('textarea');
      noteInp.className = 'form-control form-control-dark mb-2';
      noteInp.rows = 2;
      noteInp.placeholder = 'Customer-facing resolution note (required for both Accept and Reject)...';

      const internalNoteInp = doc.createElement('textarea');
      internalNoteInp.className = 'form-control form-control-dark mb-2';
      internalNoteInp.rows = 2;
      internalNoteInp.placeholder = 'Internal note (optional — hidden from customer)...';

      const btnRow = el('div', '', 'd-flex gap-2 flex-wrap');
      if (a.status === 'APPEAL_SUBMITTED') {
        const startBtn = el('button', 'Start Review (APPEAL_UNDER_REVIEW)', 'btn btn-sm btn-outline-info');
        startBtn.onclick = async () => {
          startBtn.disabled = true;
          try {
            const resp = await fetch(`${apiBase}/refunds/appeals/${a.id}/start-review`, {
              method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin'
            });
            if (!resp.ok) {
              const err = await resp.json().catch(() => ({}));
              msgOut.className = 'alert alert-danger py-2 small mt-2';
              msgOut.textContent = err.message || 'Unable to update appeal status.';
              return;
            }
            await openAppealDetail(a.id);
            await loadAppeals();
          } finally {
            startBtn.disabled = false;
          }
        };
        btnRow.append(startBtn);
      }

      const sendAppealDecision = async (decision) => {
        const decisionNote = noteInp.value.trim();
        const internalNote = internalNoteInp.value.trim() || null;
        if (!decisionNote) {
          msgOut.className = 'alert alert-danger py-2 small mt-2';
          msgOut.textContent = 'Please enter a customer-facing resolution explanation (decisionNote is required).';
          return;
        }
        const payload = { decision, decisionNote };
        if (internalNote) payload.internalNote = internalNote;
        const resp = await fetch(`${apiBase}/refunds/appeals/${a.id}/decide`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
          credentials: 'same-origin',
          body: JSON.stringify(payload)
        });
        const d = await resp.json().catch(() => ({}));
        if (!resp.ok) {
          msgOut.className = 'alert alert-danger py-2 small mt-2';
          msgOut.textContent = d.message || `Appeal decision failed (HTTP ${resp.status}).`;
          return;
        }
        await openAppealDetail(a.id);
        await loadAppeals();
        await loadRefunds();
        await loadOverviewCounters();
      };

      const accBtn = el('button', 'Accept Appeal (APPEAL_ACCEPTED -> Return Request to UNDER_REVIEW)', 'btn btn-sm btn-success');
      accBtn.onclick = () => sendAppealDecision('APPEAL_ACCEPTED');
      const rejBtn = el('button', 'Reject Appeal (APPEAL_REJECTED -> Keep REJECTED)', 'btn btn-sm btn-danger');
      rejBtn.onclick = () => sendAppealDecision('APPEAL_REJECTED');
      btnRow.append(accBtn, rejBtn);
      box.append(noteInp, internalNoteInp, btnRow, msgOut);
    }
  }

  function resetIncidentForm() {
    if (get('incFormId')) get('incFormId').value = '';
    if (get('incFormHeading')) get('incFormHeading').textContent = 'Create New Cinema Incident (Does not auto-refund)';
    if (get('incFormTitle')) get('incFormTitle').value = '';
    if (get('incFormType')) get('incFormType').value = '';
    if (get('incFormShowtimeId')) get('incFormShowtimeId').value = '';
    if (get('incFormBookingCode')) get('incFormBookingCode').value = '';
    if (get('incFormAffectedQty')) get('incFormAffectedQty').value = '1';
    if (get('incFormCustomerNotifiedAt')) get('incFormCustomerNotifiedAt').value = '';
    if (get('incFormDescription')) get('incFormDescription').value = '';
    if (get('incFormEvidenceUrl')) get('incFormEvidenceUrl').value = '';
    if (get('opsIncidentFormStatus')) get('opsIncidentFormStatus').className = 'd-none';
  }

  function populateIncidentFormForEdit(ir) {
    const card = get('opsIncidentFormCard');
    if (!card) return;
    card.classList.remove('d-none');
    if (get('incFormId')) get('incFormId').value = String(ir.id || '');
    if (get('incFormHeading')) get('incFormHeading').textContent = `Update Incident ${ir.incidentCode} (#${ir.id})`;
    if (get('incFormCinemaId') && ir.cinemaId) get('incFormCinemaId').value = String(ir.cinemaId);
    if (get('incFormGroup') && ir.incidentGroup) get('incFormGroup').value = ir.incidentGroup;
    if (get('incFormType')) get('incFormType').value = ir.incidentType || '';
    if (get('incFormSeverity') && ir.severity) get('incFormSeverity').value = ir.severity;
    if (get('incFormTitle')) get('incFormTitle').value = ir.title || '';
    if (get('incFormShowtimeId')) get('incFormShowtimeId').value = ir.showtimeId ? String(ir.showtimeId) : '';
    if (get('incFormBookingCode')) get('incFormBookingCode').value = ir.bookingCode || '';
    if (get('incFormAffectedQty')) get('incFormAffectedQty').value = String(ir.affectedQuantity || 1);
    if (get('incFormCustomerNotifiedAt')) {
      get('incFormCustomerNotifiedAt').value = ir.customerNotifiedAt ? String(ir.customerNotifiedAt).slice(0, 16) : '';
    }
    if (get('incFormDescription')) get('incFormDescription').value = ir.description || '';
    if (get('incFormEvidenceUrl')) get('incFormEvidenceUrl').value = ir.evidenceUrl || '';
  }

  async function saveIncidentForm() {
    const statusBox = get('opsIncidentFormStatus');
    const saveBtn = get('btnSaveIncident');
    const editId = get('incFormId')?.value?.trim() || '';
    const title = get('incFormTitle')?.value?.trim() || '';
    const description = get('incFormDescription')?.value?.trim() || '';
    const incidentGroup = get('incFormGroup')?.value || 'CINEMA_INCIDENT';
    const incidentType = get('incFormType')?.value?.trim() || 'GENERAL_INCIDENT';
    const severity = get('incFormSeverity')?.value || 'MEDIUM';
    const affectedQuantity = Number(get('incFormAffectedQty')?.value || 1);
    const evidenceUrl = get('incFormEvidenceUrl')?.value?.trim() || null;
    const rawNotified = get('incFormCustomerNotifiedAt')?.value?.trim() || '';
    const customerNotifiedAt = rawNotified ? (rawNotified.length === 16 ? rawNotified + ':00' : rawNotified) : null;

    if (!title || !description) {
      if (statusBox) {
        statusBox.className = 'alert alert-danger py-2 small mt-2';
        statusBox.textContent = 'Please enter both the incident title and description.';
      }
      return;
    }

    const payload = {
      incidentGroup,
      incidentType,
      severity,
      title,
      description,
      affectedQuantity,
      evidenceUrl,
      customerNotifiedAt
    };
    const showtimeVal = get('incFormShowtimeId')?.value?.trim();
    const bookingVal = get('incFormBookingCode')?.value?.trim();
    const cinemaVal = get('incFormCinemaId')?.value?.trim() || get('opsCinemaFilter')?.value?.trim();
    if (showtimeVal) payload.showtimeId = Number(showtimeVal);
    if (bookingVal) payload.bookingCode = bookingVal;
    if (cinemaVal && roleScope === 'admin') payload.cinemaId = Number(cinemaVal);

    if (saveBtn) saveBtn.disabled = true;
    try {
      const url = editId ? `${apiBase}/incidents/${editId}` : `${apiBase}/incidents`;
      const method = editId ? 'PUT' : 'POST';
      const res = await fetch(url, {
        method,
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify(payload)
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (statusBox) {
          const errCode = data.errorCode || data.code;
          statusBox.className = 'alert alert-danger py-2 small mt-2';
          statusBox.textContent = (errCode ? `[${errCode}] ` : '') + (data.message || `Failed to save incident (HTTP ${res.status}).`);
        }
        return;
      }
      if (statusBox) {
        statusBox.className = 'alert alert-success py-2 small mt-2';
        statusBox.textContent = `Saved incident ${data.incidentCode || ''} successfully (Does not auto-refund).`;
      }
      await loadIncidents();
      if (data.id) await openIncidentDetail(data.id);
    } catch (err) {
      if (statusBox) {
        statusBox.className = 'alert alert-danger py-2 small mt-2';
        statusBox.textContent = err?.message || 'Connection error while saving incident.';
      }
    } finally {
      if (saveBtn) saveBtn.disabled = false;
    }
  }

  async function deleteIncidentById(id, incidentCode, statusTargetEl = null) {
    const outBox = statusTargetEl || get('opsIncidentFormStatus');
    try {
      const res = await fetch(`${apiBase}/incidents/${id}`, {
        method: 'DELETE',
        headers: { ...getCsrfHeaders() },
        credentials: 'same-origin'
      });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        const errCode = err.errorCode || err.code;
        const msg = (errCode ? `[${errCode}] ` : '') + (err.message || `Unable to delete incident ${incidentCode} (HTTP ${res.status}).`);
        if (outBox) {
          outBox.className = 'alert alert-danger py-2 small mt-2';
          outBox.textContent = msg;
        }
        return;
      }
      if (outBox) {
        outBox.className = 'alert alert-success py-2 small mt-2';
        outBox.textContent = `Deleted unlinked incident ${incidentCode}.`;
      }
      get('opsIncidentDetailPanel')?.classList.add('d-none');
      await loadIncidents();
    } catch (err) {
      if (outBox) {
        outBox.className = 'alert alert-danger py-2 small mt-2';
        outBox.textContent = err?.message || 'Network error while deleting incident.';
      }
    }
  }

  async function loadIncidents() {
    const tbody = get('opsIncidentTableBody');
    if (!tbody) return;
    const params = new URLSearchParams({ page: '0', size: '30' });
    const cinemaId = get('opsCinemaFilter')?.value;
    const status = get('opsIncidentStatusFilter')?.value;
    const group = get('opsIncidentGroupFilter')?.value;
    if (cinemaId) params.set('cinemaId', cinemaId);
    if (status) params.set('status', status);
    if (group) params.set('group', group);

    const res = await fetch(`${apiBase}/incidents?${params.toString()}`, { credentials: 'same-origin' });
    tbody.replaceChildren();
    if (!res.ok) return;
    const page = await res.json();
    const rows = page.content || [];
    if (!rows.length) {
      const tr = el('tr');
      const td = el('td', 'No incidents found.', 'text-secondary py-3 text-center');
      td.colSpan = 6;
      tr.append(td);
      tbody.append(tr);
      return;
    }

    for (const ir of rows) {
      const tr = el('tr');
      const notifiedStr = ir.customerNotifiedAt ? ` • Notified: ${String(ir.customerNotifiedAt).slice(0, 16).replace('T', ' ')}` : '';
      tr.append(
        el('td', ir.incidentCode, 'fw-bold font-monospace'),
        el('td', `${ir.cinemaName || ''} • ${ir.incidentGroup}`),
        el('td', `${ir.title}${notifiedStr}`),
        el('td', ir.status),
        el('td', `Mgr: ${ir.managerDecision || '-'} | Adm: ${ir.adminDecision || '-'}`)
      );
      const td = el('td');
      const wrap = el('div', '', 'd-flex gap-1 flex-wrap');
      const btn = el('button', roleScope === 'admin' ? 'Inspect / Resolve Appeal' : 'Verify', 'btn btn-sm btn-outline-warning');
      btn.onclick = () => openIncidentDetail(ir.id);
      const editBtn = el('button', 'Edit', 'btn btn-sm btn-outline-info');
      editBtn.onclick = () => populateIncidentFormForEdit(ir);
      const delBtn = el('button', 'Delete', 'btn btn-sm btn-outline-danger');
      delBtn.onclick = () => deleteIncidentById(ir.id, ir.incidentCode);
      wrap.append(btn, editBtn, delBtn);
      td.append(wrap);
      tr.append(td);
      tbody.append(tr);
    }
  }

  async function openIncidentDetail(id) {
    const res = await fetch(`${apiBase}/incidents/${id}`, { credentials: 'same-origin' });
    if (!res.ok) return;
    const ir = await res.json();
    const box = get('opsIncidentDetailPanel');
    if (!box) return;
    box.classList.remove('d-none');
    box.replaceChildren();

    const detailMsg = el('div', '', 'd-none');
    const topBar = el('div', '', 'd-flex justify-content-between align-items-start flex-wrap gap-2 mb-2');
    topBar.append(
      el('h5', `${ir.incidentCode} — ${ir.title} [${ir.status}]`, 'text-white mb-0')
    );
    const crudBtns = el('div', '', 'd-flex gap-2');
    const editBtn = el('button', 'Edit Incident', 'btn btn-sm btn-outline-info');
    editBtn.onclick = () => populateIncidentFormForEdit(ir);
    const delBtn = el('button', 'Delete Incident', 'btn btn-sm btn-outline-danger');
    delBtn.onclick = () => deleteIncidentById(ir.id, ir.incidentCode, detailMsg);
    crudBtns.append(editBtn, delBtn);
    topBar.append(crudBtns);

    box.append(
      topBar,
      el('div', `${ir.cinemaName} • ${ir.incidentGroup} / ${ir.incidentType} • Severity: ${ir.severity || 'MEDIUM'} • Reporter: ${ir.reportedByName || '-'}`, 'small text-secondary mb-1'),
      el('div', `Occurred At: ${ir.occurredAt ? String(ir.occurredAt).slice(0, 19).replace('T', ' ') : '-'} • Customer Notified At (customerNotifiedAt): ${ir.customerNotifiedAt ? String(ir.customerNotifiedAt).slice(0, 19).replace('T', ' ') : 'Not recorded'}`, 'small text-info mb-2'),
      el('div', ir.description, 'small text-light mb-2'),
      el('div', `Manager Conclusion: ${ir.managerDecision || 'PENDING'} ${ir.managerNote ? '— ' + ir.managerNote : ''}`, 'small text-warning mb-1'),
      el('div', `Admin Resolution: ${ir.adminDecision || 'NONE'} ${ir.adminNote ? '— ' + ir.adminNote : ''}`, 'small text-info mb-2'),
      detailMsg
    );

    if (ir.evidenceUrl) {
      const evLink = doc.createElement('a');
      evLink.href = normalizeAuthenticatedEvidenceUrl(ir.evidenceUrl);
      evLink.target = '_blank';
      evLink.rel = 'noopener noreferrer';
      evLink.className = 'small text-info d-inline-block mb-2';
      evLink.textContent = `View Incident Evidence (${ir.evidenceUrl})`;
      box.append(evLink);
    }

    // Inline customerNotifiedAt update control (for late incident deadline formula)
    const notifyRow = el('div', '', 'd-flex align-items-center gap-2 flex-wrap mb-3 p-2 rounded border border-secondary border-opacity-25');
    notifyRow.append(el('span', 'Update customer_notified_at (Late incident refund deadline):', 'small text-secondary'));
    const notifyInp = doc.createElement('input');
    notifyInp.type = 'datetime-local';
    notifyInp.className = 'form-control form-control-sm form-control-dark';
    notifyInp.style.maxWidth = '220px';
    notifyInp.value = ir.customerNotifiedAt ? String(ir.customerNotifiedAt).slice(0, 16) : '';
    const notifyBtn = el('button', 'Save Customer Notified Time', 'btn btn-sm btn-outline-info');
    notifyBtn.onclick = async () => {
      notifyBtn.disabled = true;
      try {
        const raw = notifyInp.value?.trim() || '';
        const formatted = raw ? (raw.length === 16 ? raw + ':00' : raw) : '';
        const patchRes = await fetch(`${apiBase}/incidents/${ir.id}/customer-notified`, {
          method: 'PATCH',
          headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
          credentials: 'same-origin',
          body: JSON.stringify({ customerNotifiedAt: formatted })
        });
        if (!patchRes.ok) {
          const err = await patchRes.json().catch(() => ({}));
          detailMsg.className = 'alert alert-danger py-2 small mb-2';
          detailMsg.textContent = err.message || 'Unable to update customerNotifiedAt.';
          return;
        }
        await openIncidentDetail(ir.id);
        await loadIncidents();
      } finally {
        notifyBtn.disabled = false;
      }
    };
    notifyRow.append(notifyInp, notifyBtn);
    box.append(notifyRow);

    if (['PENDING_VERIFICATION', 'MORE_EVIDENCE_REQUIRED'].includes(ir.status)) {
      const note = doc.createElement('textarea');
      note.className = 'form-control form-control-dark mb-2';
      note.rows = 2;
      note.placeholder = 'Verification note (mandatory for Request More Evidence or Reject)...';
      const btns = el('div', '', 'd-flex gap-2 mb-2');
      for (const dec of ['VERIFIED', 'REQUEST_MORE_EVIDENCE', 'REJECTED']) {
        const b = el('button', dec, `btn btn-sm ${dec === 'VERIFIED' ? 'btn-success' : (dec === 'REJECTED' ? 'btn-danger' : 'btn-warning')}`);
        b.onclick = async () => {
          b.disabled = true;
          try {
            const r = await fetch(`${apiBase}/incidents/${ir.id}/verify`, {
              method: 'POST', headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
              credentials: 'same-origin', body: JSON.stringify({ decision: dec, note: note.value.trim() })
            });
            if (!r.ok) {
              const d = await r.json().catch(() => ({}));
              detailMsg.className = 'alert alert-danger py-2 small mb-2';
              detailMsg.textContent = d.message || 'Failed';
              return;
            }
            openIncidentDetail(ir.id);
            loadIncidents();
          } finally {
            b.disabled = false;
          }
        };
        btns.append(b);
      }
      box.append(note, btns);
    }

    if (roleScope === 'admin') {
      const note = doc.createElement('textarea');
      note.className = 'form-control form-control-dark mb-2';
      note.rows = 2;
      note.placeholder = 'Admin appeal resolution note (preserves Manager original conclusion)...';
      const btns = el('div', '', 'd-flex gap-2 flex-wrap');
      for (const dec of ['UPHELD_MANAGER', 'OVERRIDDEN_VERIFIED', 'OVERRIDDEN_REJECTED']) {
        const b = el('button', dec, 'btn btn-sm btn-outline-info');
        b.onclick = async () => {
          b.disabled = true;
          try {
            const r = await fetch(`/api/admin/incidents/${ir.id}/resolve-appeal`, {
              method: 'POST', headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
              credentials: 'same-origin', body: JSON.stringify({ decision: dec, note: note.value.trim() })
            });
            if (!r.ok) {
              const d = await r.json().catch(() => ({}));
              detailMsg.className = 'alert alert-danger py-2 small mb-2';
              detailMsg.textContent = d.message || 'Failed';
              return;
            }
            openIncidentDetail(ir.id);
            loadIncidents();
          } finally {
            b.disabled = false;
          }
        };
        btns.append(b);
      }
      box.append(note, btns);
    }
  }

  async function loadStaffErrors() {
    const tbody = get('opsStaffErrorTableBody');
    if (!tbody) return;
    const cinemaId = get('opsCinemaFilter')?.value;
    const params = new URLSearchParams({ page: '0', size: '30' });
    if (cinemaId) params.set('cinemaId', cinemaId);
    const res = await fetch(`${apiBase}/staff-errors?${params.toString()}`, { credentials: 'same-origin' });
    tbody.replaceChildren();
    if (!res.ok) return;
    const page = await res.json();
    for (const s of page.content || []) {
      const tr = el('tr');
      tr.append(
        el('td', s.cinemaName || ''),
        el('td', s.staffName || ''),
        el('td', s.errorCategory),
        el('td', s.bookingCode || s.incidentCode || '-'),
        el('td', s.description),
        el('td', s.status)
      );
      tbody.append(tr);
    }
  }

  // Event bindings
  const adminTabButtons = doc.querySelectorAll('.admin-refund-tab');
  function activateAdminTab(targetId, triggerLoad = true) {
    if (!adminTabButtons || !adminTabButtons.length || !targetId) return;
    adminTabButtons.forEach(b => {
      const isTarget = b.dataset?.targetPane === targetId;
      b.classList.toggle('active', isTarget);
    });
    doc.querySelectorAll('.admin-refund-pane').forEach(p => {
      if (p.id === targetId) p.classList.remove('d-none');
      else p.classList.add('d-none');
    });
    if (!triggerLoad) return;
    if (targetId === 'admin-tab-overview') loadOverviewCounters();
    else if (targetId === 'admin-tab-replacement-queue') loadReplacementQueue();
    else if (targetId === 'admin-tab-payout-queue') loadPayoutQueue();
    else if (targetId === 'admin-tab-all-refunds') loadRefunds();
    else if (targetId === 'admin-tab-payout-history') loadPayoutTransactions();
    else if (targetId === 'admin-tab-appeals') loadAppeals();
    else if (targetId === 'admin-tab-limits') { loadLimitsSummary(); loadLimitConfigs(); }
  }
  if (adminTabButtons && adminTabButtons.length) {
    adminTabButtons.forEach(btn => {
      btn.addEventListener('click', () => activateAdminTab(btn.dataset?.targetPane, true));
    });
  }

  get('btnReloadReplacementQueue')?.addEventListener('click', loadReplacementQueue);
  get('btnTakeoverCancel')?.addEventListener('click', () => {
    pendingTakeoverRequest = null;
    get('adminTakeoverModal')?.classList.add('d-none');
  });
  get('btnTakeoverConfirm')?.addEventListener('click', () => {
    if (pendingTakeoverRequest?.id) executeAdminTakeover(pendingTakeoverRequest.id);
  });

  get('payoutQueueSelectAll')?.addEventListener('change', ev => {
    const checked = Boolean(ev?.target?.checked);
    for (const r of currentQueueRows) {
      if (!r.payoutEligible) continue;
      if (checked) selectedQueueItems.set(r.id, r);
      else selectedQueueItems.delete(r.id);
    }
    loadPayoutQueue();
  });

  get('btnBatchSelectAllEligible')?.addEventListener('click', () => {
    for (const r of currentQueueRows) {
      if (r.payoutEligible) selectedQueueItems.set(r.id, r);
    }
    doc.querySelectorAll('.payout-queue-check').forEach(cb => {
      if (!cb.disabled) cb.checked = true;
    });
    updateBatchActionBar();
  });

  get('btnBatchClearSelection')?.addEventListener('click', () => {
    selectedQueueItems.clear();
    doc.querySelectorAll('.payout-queue-check').forEach(cb => { cb.checked = false; });
    if (get('payoutQueueSelectAll')) get('payoutQueueSelectAll').checked = false;
    updateBatchActionBar();
  });

  get('btnOpenBatchConfirm')?.addEventListener('click', openBatchConfirmModal);
  get('btnConfirmCancel')?.addEventListener('click', () => {
    pendingConfirmAction = null;
    get('payoutConfirmModal')?.classList.add('d-none');
  });
  get('btnConfirmExecute')?.addEventListener('click', executePendingConfirm);

  get('btnRejectCancel')?.addEventListener('click', () => {
    pendingRejectRequestId = null;
    get('payoutRejectModal')?.classList.add('d-none');
  });
  get('btnRejectExecute')?.addEventListener('click', executeRejectPayout);
  get('btnCloseBatchResult')?.addEventListener('click', () => get('batchPayoutResultPanel')?.classList.add('d-none'));

  function applySharedFilters(autoSwitchForStatus = false) {
    currentQueuePage = 0;
    currentPage = 0;
    currentPayoutTxPage = 0;
    const hasStatusFilter = Boolean(get('opsRefundStatusFilter')?.value || get('opsPayoutStatusFilter')?.value);
    if (autoSwitchForStatus && roleScope === 'admin' && hasStatusFilter) {
      const queuePane = get('admin-tab-payout-queue');
      if (queuePane && !queuePane.classList.contains('d-none')) {
        activateAdminTab('admin-tab-all-refunds', false);
      }
    }
    loadPayoutQueue();
    loadRefunds();
    loadPayoutTransactions();
    loadAppeals();
    loadLimitsSummary();
  }

  const wireFilterDrawer = (btnId, drawerId) => {
    const btn = get(btnId);
    const drawer = get(drawerId);
    if (!btn || !drawer) return;
    btn.addEventListener('click', () => {
      const hidden = drawer.classList.toggle('d-none');
      btn.textContent = hidden ? 'More Filters' : 'Hide Filters';
    });
  };
  wireFilterDrawer('btnToggleAdvFilters', 'adminAdvancedFilters');
  wireFilterDrawer('btnMgrToggleAdvFilters', 'mgrAdvancedFilters');

  get('btnOpsReloadQueue')?.addEventListener('click', () => applySharedFilters(true));
  get('btnOpsReloadRefunds')?.addEventListener('click', () => { currentPage = 0; loadRefunds(); });
  get('btnOpsClearFilters')?.addEventListener('click', () => {
    ['opsCinemaFilter', 'opsRefundSearch', 'opsRefundStatusFilter', 'opsReasonFilter', 'opsItemCategoryFilter',
      'opsHasIncidentFilter', 'opsPayoutStatusFilter', 'opsVerifierFilter', 'opsMinAmount', 'opsMaxAmount',
      'opsFromDate', 'opsToDate', 'opsRefundMethodFilter', 'opsRefundAppealFilter'].forEach(id => {
      if (get(id)) get(id).value = '';
    });
    if (get('opsSortSelect')) get('opsSortSelect').value = 'createdAt:DESC';
    applySharedFilters(false);
  });
  get('btnOpsExportCsv')?.addEventListener('click', () => {
    const params = buildSharedFilterParams(0, true);
    if (typeof window !== 'undefined' && window.location) {
      window.location.href = `${apiBase}/refunds/export.csv?${params.toString()}`;
    }
  });
  ['opsRefundStatusFilter', 'opsPayoutStatusFilter'].forEach(id => {
    get(id)?.addEventListener('change', () => applySharedFilters(true));
  });
  ['opsReasonFilter', 'opsItemCategoryFilter', 'opsHasIncidentFilter', 'opsFromDate', 'opsToDate', 'opsRefundMethodFilter', 'opsRefundAppealFilter', 'opsSortSelect'].forEach(id => {
    get(id)?.addEventListener('change', () => applySharedFilters(false));
  });
  ['opsRefundSearch', 'opsVerifierFilter', 'opsMinAmount', 'opsMaxAmount'].forEach(id => {
    get(id)?.addEventListener('keydown', ev => {
      if (ev && ev.key === 'Enter') {
        ev.preventDefault?.();
        applySharedFilters(false);
      }
    });
  });
  get('opsRefundPrev')?.addEventListener('click', () => { if (currentPage > 0) { currentPage--; loadRefunds(); } });
  get('opsRefundNext')?.addEventListener('click', () => { currentPage++; loadRefunds(); });
  get('opsQueuePrev')?.addEventListener('click', () => { if (currentQueuePage > 0) { currentQueuePage--; loadPayoutQueue(); } });
  get('opsQueueNext')?.addEventListener('click', () => { currentQueuePage++; loadPayoutQueue(); });

  get('btnReloadPayoutTx')?.addEventListener('click', () => { currentPayoutTxPage = 0; loadPayoutTransactions(); });
  get('opsPayoutTxPrev')?.addEventListener('click', () => { if (currentPayoutTxPage > 0) { currentPayoutTxPage--; loadPayoutTransactions(); } });
  get('opsPayoutTxNext')?.addEventListener('click', () => { currentPayoutTxPage++; loadPayoutTransactions(); });
  get('btnCheckPayoutBalance')?.addEventListener('click', checkPayoutBalance);

  get('btnOpsReloadIncidents')?.addEventListener('click', loadIncidents);
  get('btnOpsReloadErrors')?.addEventListener('click', loadStaffErrors);
  get('btnOpsReloadLimits')?.addEventListener('click', () => { loadAuthorityOverview(); loadLimitsSummary(); });
  get('btnAdminReloadAuthority')?.addEventListener('click', loadAuthorityOverview);
  get('btnMgrTabPayoutQueue')?.addEventListener('click', loadPayoutQueue);
  get('btnMgrTabPayoutHistory')?.addEventListener('click', loadPayoutTransactions);
  get('btnReloadLimitSummary')?.addEventListener('click', loadLimitsSummary);
  get('btnSaveLimitConfig')?.addEventListener('click', saveLimitConfig);
  get('btnOpsReloadAppeals')?.addEventListener('click', loadAppeals);
  get('opsAppealStatusFilter')?.addEventListener('change', loadAppeals);
  get('opsAppealSearchInput')?.addEventListener('keydown', ev => {
    if (ev && ev.key === 'Enter') {
      ev.preventDefault?.();
      loadAppeals();
    }
  });
  get('btnToggleIncidentForm')?.addEventListener('click', () => {
    const card = get('opsIncidentFormCard');
    if (!card) return;
    if (card.classList.contains('d-none')) {
      resetIncidentForm();
      card.classList.remove('d-none');
    } else {
      card.classList.add('d-none');
    }
  });
  get('btnCancelIncidentEdit')?.addEventListener('click', () => {
    resetIncidentForm();
    get('opsIncidentFormCard')?.classList.add('d-none');
  });
  get('btnSaveIncident')?.addEventListener('click', saveIncidentForm);

  get('opsCinemaFilter')?.addEventListener('change', () => {
    currentQueuePage = 0;
    currentPage = 0;
    loadPayoutQueue();
    loadRefunds();
    loadIncidents();
    loadStaffErrors();
    loadAppeals();
    loadLimitsSummary();
  });

  const rawSearch = doc.defaultView?.location?.search
    ?? (typeof window !== 'undefined' && window.location ? window.location.search : '');
  const urlParams = new URLSearchParams(rawSearch || '');
  const queryTab = (urlParams.get('tab') || '').trim().toLowerCase();
  const queryAppealId = Number(urlParams.get('appealId'));
  const queryRefundId = Number(urlParams.get('refundId'));
  const initialTab = queryTab || root.dataset.activeTab;

  if (initialTab && doc.querySelector(`[data-bs-target="#mgr-${initialTab}"]`)) {
    const tabBtn = doc.querySelector(`[data-bs-target="#mgr-${initialTab}"]`);
    doc.querySelectorAll('.mgr-tab-btn').forEach(b => b.classList.remove('active'));
    tabBtn.classList.add('active');
    doc.querySelectorAll('.tab-pane').forEach(p => p.classList.remove('show', 'active'));
    doc.getElementById(`mgr-${initialTab}`)?.classList.add('show', 'active');
  } else if (roleScope === 'admin' && initialTab === 'appeals') {
    activateAdminTab('admin-tab-appeals', false);
  } else if (roleScope === 'admin' && initialTab === 'all-refunds') {
    activateAdminTab('admin-tab-all-refunds', false);
  }

  loadCinemasIfAdmin().then(() => loadAuthorityOverview()).then(() => {
    loadOverviewCounters();
    loadPreflightStatus();
    loadLimitsSummary();
    if (roleScope === 'admin') {
      loadLimitConfigs();
      loadReplacementQueue();
    }
    loadAppeals();
    if (mode === 'all' || mode === 'refunds') {
      loadPayoutQueue();
      loadRefunds();
      loadPayoutTransactions();
    }
    if (mode === 'all' || mode === 'incidents') { loadIncidents(); loadStaffErrors(); }
    if (Number.isInteger(queryAppealId) && queryAppealId > 0) {
      openAppealDetail(queryAppealId);
    } else if (Number.isInteger(queryRefundId) && queryRefundId > 0) {
      if (roleScope === 'admin') activateAdminTab('admin-tab-all-refunds', false);
      openRefundDetail(queryRefundId);
    }
  });
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', () => initRefundOperationsWorkspace(document));
}
