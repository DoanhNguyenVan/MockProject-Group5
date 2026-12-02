import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { initRefundOperationsWorkspace } from '../../src/main/resources/static/js/modules/refund-ops.js';

function createFakeElement(tag, id = '') {
  const listeners = {};
  let ownText = '';
  const el = {
    tagName: String(tag || 'DIV').toUpperCase(),
    id,
    value: '',
    className: '',
    disabled: false,
    checked: false,
    type: '',
    rows: 0,
    style: {},
    dataset: {},
    children: [],
    options: [],
    get textContent() {
      if (!el.children.length) return ownText;
      const childText = el.children.map(c => c.textContent || '').filter(Boolean).join(' ');
      return ownText && childText ? `${ownText} ${childText}` : (ownText || childText);
    },
    set textContent(v) {
      ownText = v === null || v === undefined ? '' : String(v);
      el.children = [];
      el.options = [];
    },
    classList: {
      add(...cls) {
        const cur = new Set(el.className.split(/\s+/).filter(Boolean));
        cls.forEach(c => cur.add(c));
        el.className = Array.from(cur).join(' ');
      },
      remove(...cls) {
        const cur = new Set(el.className.split(/\s+/).filter(Boolean));
        cls.forEach(c => cur.delete(c));
        el.className = Array.from(cur).join(' ');
      },
      contains(c) {
        return el.className.split(/\s+/).includes(c);
      }
    },
    append(...nodes) {
      for (const n of nodes) {
        if (!n) continue;
        el.children.push(n);
        if (n.tagName === 'OPTION') el.options.push(n);
      }
    },
    replaceChildren(...nodes) {
      ownText = '';
      el.children = [];
      el.options = [];
      el.append(...nodes);
    },
    addEventListener(type, fn) {
      listeners[type] = listeners[type] || [];
      listeners[type].push(fn);
    },
    dispatchEvent(ev) {
      for (const fn of listeners[ev.type] || []) fn(ev);
    },
    click() {
      if (typeof el.onclick === 'function') el.onclick({ type: 'click', target: el, preventDefault() {} });
      el.dispatchEvent({ type: 'click', target: el, preventDefault() {} });
    },
    querySelectorAll(sel) {
      const out = [];
      const walk = node => {
        for (const c of node.children || []) {
          if (sel === 'button' && c.tagName === 'BUTTON') out.push(c);
          walk(c);
        }
      };
      walk(el);
      return out;
    },
    querySelector(sel) {
      return el.querySelectorAll(sel)[0] || null;
    }
  };
  return el;
}

function createFakeDocument(ids) {
  const elements = {};
  for (const [id, tag] of Object.entries(ids)) {
    elements[id] = createFakeElement(tag, id);
  }
  return {
    elements,
    defaultView: { location: { search: '' } },
    getElementById(id) { return elements[id] || null; },
    createElement(tag) { return createFakeElement(tag); },
    querySelector() { return null; },
    querySelectorAll() { return []; }
  };
}

function jsonResponse(body, status = 200) {
  return { ok: status >= 200 && status < 300, status, async json() { return body; } };
}

test('Manager dashboard & Admin refunds templates reflect full Manager authority and Admin replacement policy', () => {
  const mgrHtml = fs.readFileSync('src/main/resources/templates/manager/dashboard.html', 'utf8');
  const admHtml = fs.readFileSync('src/main/resources/templates/admin/refunds.html', 'utf8');
  const opsJs = fs.readFileSync('src/main/resources/static/js/modules/refund-ops.js', 'utf8');

  assert.ok(mgrHtml.includes('id="btnMgrTabPayoutQueue"'));
  assert.ok(mgrHtml.includes('id="btnMgrTabPayoutHistory"'));
  assert.ok(mgrHtml.includes('id="opsPayoutQueueBody"'));
  assert.ok(mgrHtml.includes('id="opsPayoutTxBody"'));
  assert.ok(mgrHtml.includes('id="payoutConfirmModal"'));
  assert.ok(mgrHtml.includes('id="payoutRejectModal"'));
  assert.ok(mgrHtml.includes('id="confirmSourceBalanceNote"'));
  assert.ok(!mgrHtml.includes('Chờ Admin duyệt chi'));

  assert.ok(admHtml.includes('id="adminCinemaAuthorityBanner"'));
  assert.ok(admHtml.includes('id="adminCinemaAuthorityContent"'));
  assert.ok(admHtml.includes('id="opsLimitSummaryBanner"'));
  assert.ok(!admHtml.includes('LEGACY 500K/2M/5M/10M'));

  assert.ok(!opsJs.includes('Chuyển Admin chi'));
  assert.ok(!opsJs.includes('ESCALATE_TO_ADMIN'));
  assert.ok(!opsJs.includes('500k/2M/5M/10M'));
});

test('Manager workspace loads /api/manager payout queue, checks balance, and approves payout via /api/manager endpoint', async () => {
  const origFetch = globalThis.fetch;
  const calls = [];
  const doc = createFakeDocument({
    refundOpsRoot: 'main',
    opsPayoutPreflightBadge: 'span',
    opsLimitSummaryContent: 'div',
    opsPayoutQueueBody: 'tbody',
    opsRefundTableBody: 'tbody',
    opsPayoutTxBody: 'tbody',
    opsAppealTableBody: 'tbody',
    opsRefundDetailPanel: 'div',
    payoutConfirmModal: 'div',
    confirmModalTitle: 'h5',
    confirmSelectedCount: 'strong',
    confirmSelectedTotal: 'strong',
    confirmPreflightBanner: 'div',
    confirmSourceBalanceNote: 'div',
    confirmFeeBlockedBanner: 'div',
    confirmIneligibleWarning: 'div',
    confirmItemTableBody: 'tbody',
    confirmNoteInput: 'textarea',
    confirmModalError: 'div',
    btnConfirmExecute: 'button',
    btnConfirmCancel: 'button'
  });
  doc.elements.refundOpsRoot.dataset = { roleScope: 'manager', opsMode: 'all' };

  const queueRow = {
    id: 901,
    requestCode: 'RFD-901',
    bookingCode: 'BOX-901',
    cinemaId: 1,
    cinemaName: 'BOX Royal City',
    customerName: 'Nguyen Van A',
    purchaseEmail: 'a@box.test',
    requestedCashTotal: 12000000,
    approvedCashTotal: 12000000,
    toBankName: 'Vietcombank',
    toBin: '970436',
    toAccountNumberMasked: '******3118',
    accountHolderName: 'NGUYEN VAN A',
    requestStatus: 'AWAITING_PAYOUT_APPROVAL',
    workflowStatus: 'APPROVED',
    payoutStatus: 'AWAITING_APPROVAL',
    payoutEligible: true
  };

  globalThis.fetch = async (url, opts = {}) => {
    const u = String(url);
    const method = opts.method || 'GET';
    calls.push({ u, method });
    if (u === '/api/manager/authority-status') {
      return jsonResponse({ role: 'MANAGER', assignedCinemaId: 1, assignedCinemaName: 'BOX Royal City', fullOperationalAuthority: true });
    }
    if (u === '/api/manager/payouts/preflight-status') {
      return jsonResponse({ livePayoutEnabled: true, payoutMode: 'LIVE', configuredFeePolicy: 'SENDER_PAYS' });
    }
    if (u.startsWith('/api/manager/refunds/limits/summary')) {
      return jsonResponse({ internalLimitsEnabled: false, cinemaId: 1 });
    }
    if (u.startsWith('/api/manager/refunds/payout-queue')) {
      return jsonResponse({ content: [queueRow], totalPages: 1, totalElements: 1 });
    }
    if (u.startsWith('/api/manager/refunds/901/payout/preview')) {
      return jsonResponse({
        requestedCount: 1, eligibleCount: 1, ineligibleCount: 0, blockedCount: 0, totalAmountVnd: 12000000,
        livePayoutEnabled: true, payoutMode: 'LIVE', configuredFeePolicy: 'SENDER_PAYS',
        eligibleItems: [{
          refundRequestId: 901, requestCode: 'RFD-901', bookingCode: 'BOX-901', cinemaName: 'BOX Royal City',
          customerName: 'Nguyen Van A', accountHolderName: 'NGUYEN VAN A', toBankName: 'Vietcombank',
          toBin: '970436', toAccountNumberMasked: '******3118', feeClassification: 'SENDER_PAYS',
          estimatedFeeVnd: 0, netRecipientVnd: 12000000, amountVnd: 12000000, guaranteedFullReceipt: true, feeBlocked: false
        }],
        ineligibleItems: []
      });
    }
    if (u === '/api/manager/payouts/account-balance') {
      return jsonResponse({ mode: 'LIVE', liveVerified: true, accountNumberMasked: '******9999', balance: '25000000' });
    }
    if (u === '/api/manager/refunds/901/payout/approve' && method === 'POST') {
      return jsonResponse({ ...queueRow, requestStatus: 'COMPLETED', payoutStatus: 'SUCCEEDED' });
    }
    if (u.startsWith('/api/manager/refunds/901')) return jsonResponse(queueRow);
    if (u.startsWith('/api/manager/refunds?')) return jsonResponse({ content: [queueRow], totalPages: 1, totalElements: 1 });
    if (u.startsWith('/api/manager/payouts?')) return jsonResponse({ content: [], totalPages: 1, totalElements: 0 });
    return jsonResponse([]);
  };

  try {
    initRefundOperationsWorkspace(doc);
    await new Promise(r => setTimeout(r, 25));

    assert.match(doc.elements.opsLimitSummaryContent.textContent, /Legacy 4 internal approval thresholds.*removed/);
    assert.equal(doc.elements.opsPayoutQueueBody.children.length, 1);

    const approveBtn = doc.elements.opsPayoutQueueBody.children[0].querySelectorAll('button')
      .find(b => b.textContent.includes('Approve Payout'));
    assert.ok(approveBtn, 'Manager must see Approve Payout button directly in payout queue');
    approveBtn.click();
    await new Promise(r => setTimeout(r, 25));

    assert.match(doc.elements.confirmSourceBalanceNote.textContent, /25,000,000 VND/);
    doc.elements.confirmNoteInput.value = 'Manager executes PayOS payout directly';
    doc.elements.btnConfirmExecute.click();
    await new Promise(r => setTimeout(r, 25));

    assert.ok(calls.some(c => c.u === '/api/manager/refunds/901/payout/approve' && c.method === 'POST'));
  } finally {
    globalThis.fetch = origFetch;
  }
});

test('Admin workspace shows MONITORING_ONLY mode and disables operational buttons for Cinemas with active Manager', async () => {
  const origFetch = globalThis.fetch;
  const doc = createFakeDocument({
    refundOpsRoot: 'div',
    opsCinemaFilter: 'select',
    adminCinemaAuthorityContent: 'div',
    opsPayoutQueueBody: 'tbody',
    opsRefundTableBody: 'tbody',
    opsRefundDetailPanel: 'div',
    opsPayoutTxBody: 'tbody',
    opsAppealTableBody: 'tbody'
  });
  doc.elements.refundOpsRoot.dataset = { roleScope: 'admin', opsMode: 'refunds' };

  const detailRow = {
    id: 501, requestCode: 'RFD-501', bookingCode: 'BOX-501', cinemaId: 1, cinemaName: 'BOX Royal City',
    customerName: 'Guest', purchaseEmail: 'g@box.test', reasonCategory: 'CINEMA_INCIDENT',
    description: 'Projector down', requestStatus: 'PENDING_REVIEW', workflowStatus: 'UNDER_REVIEW',
    payoutStatus: 'NOT_REQUIRED', voucherStatus: 'NOT_REQUIRED', requestedCashTotal: 100000,
    items: [{ id: 1, itemLabel: 'Seat A1', itemKind: 'TICKET', requestedQuantity: 1, itemStatus: 'PENDING' }]
  };

  globalThis.fetch = async (url) => {
    const u = String(url);
    if (u === '/api/admin/cinemas') return jsonResponse([{ cinemaId: 1, cinemaName: 'BOX Royal City' }]);
    if (u === '/api/admin/refunds/cinema-authority-overview') {
      return jsonResponse([{ cinemaId: 1, cinemaName: 'BOX Royal City', hasActiveManager: true, activeManagerNames: ['Manager Royal'], adminOperationalMode: 'MONITORING_ONLY' }]);
    }
    if (u.startsWith('/api/admin/refunds/payout-queue')) return jsonResponse({ content: [] });
    if (u.startsWith('/api/admin/refunds/501')) return jsonResponse(detailRow);
    if (u.startsWith('/api/admin/refunds?')) return jsonResponse({ content: [detailRow], totalPages: 1, totalElements: 1 });
    if (u.startsWith('/api/admin/payouts?')) return jsonResponse({ content: [] });
    return jsonResponse([]);
  };

  try {
    initRefundOperationsWorkspace(doc);
    await new Promise(r => setTimeout(r, 25));

    assert.match(doc.elements.adminCinemaAuthorityContent.textContent, /MONITORING ONLY.*Manager Royal/);
    const detailBtn = doc.elements.opsRefundTableBody.children[0].querySelector('button');
    detailBtn.click();
    await new Promise(r => setTimeout(r, 25));

    assert.match(doc.elements.opsRefundDetailPanel.textContent, /Admin is in monitoring & audit mode/);
    const operationalBtns = doc.elements.opsRefundDetailPanel.querySelectorAll('button')
      .filter(b => /Approve|Reject|Execute PayOS Payout|Start Verification|Mark Verified|Request More/.test(b.textContent));
    assert.equal(operationalBtns.length, 0, 'Monitoring-Only Admin must see ZERO approve/reject/verify/payout buttons');
  } finally {
    globalThis.fetch = origFetch;
  }
});
