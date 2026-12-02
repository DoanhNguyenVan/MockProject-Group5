import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { getCustomerDetailActions, initCustomerRefundsApp } from '../../src/main/resources/static/js/modules/customer-refunds.js';
import { initRefundOperationsWorkspace } from '../../src/main/resources/static/js/modules/refund-ops.js';

function createFakeElement(tag, id = '') {
  const listeners = {};
  let ownText = '';
  const el = {
    tagName: String(tag || 'DIV').toUpperCase(),
    id,
    value: '',
    href: '',
    className: '',
    disabled: false,
    checked: false,
    type: '',
    rows: 0,
    style: {},
    dataset: {},
    attrs: {},
    children: [],
    options: [],
    setAttribute(k, v) { el.attrs[k] = String(v); },
    getAttribute(k) { return el.attrs[k] ?? null; },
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
      toggle(c, force) {
        if (force === true) el.classList.add(c);
        else if (force === false) el.classList.remove(c);
        else if (el.classList.contains(c)) el.classList.remove(c);
        else el.classList.add(c);
      },
      contains(c) { return el.className.split(/\s+/).includes(c); }
    },
    append(...nodes) {
      for (const n of nodes) {
        if (!n) continue;
        el.children.push(n);
        if (n.tagName === 'OPTION') el.options.push(n);
      }
    },
    appendChild(n) {
      if (n) el.children.push(n);
      return n;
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
          else if (sel === 'section' && c.tagName === 'SECTION') out.push(c);
          walk(c);
        }
      };
      walk(el);
      return out;
    },
    querySelector(sel) { return el.querySelectorAll(sel)[0] || null; }
  };
  return el;
}

function createFakeDoc(idMap, mainAttr = null) {
  const elements = {};
  for (const [id, tag] of Object.entries(idMap)) {
    elements[id] = createFakeElement(tag, id);
  }
  return {
    elements,
    defaultView: { location: { search: '' } },
    getElementById(id) { return elements[id] || null; },
    createElement(tag) { return createFakeElement(tag); },
    querySelector(sel) {
      if (sel === '[data-customer-refund-page]' && mainAttr) {
        const m = createFakeElement('main', 'main-content');
        Object.entries(mainAttr).forEach(([k, v]) => m.setAttribute(k, v));
        return m;
      }
      return null;
    },
    querySelectorAll() { return []; }
  };
}

const jsonResp = (body, status = 200) => ({ ok: status >= 200 && status < 300, status, async json() { return body; } });

test('Templates satisfy Final Spec structure: Customer (8 cols, 9 detail sections, appeal-detail), Manager (7 counters, 9+6 cols, 11-field modal), Admin (9 KPIs, replacement queue, takeover modal)', () => {
  const custListHtml = fs.readFileSync('src/main/resources/templates/customer/refunds.html', 'utf8');
  assert.ok(custListHtml.includes('id="custRefundFromDate"'));
  assert.ok(custListHtml.includes('id="custRefundToDate"'));
  assert.ok(custListHtml.includes('Last Updated'));
  assert.ok(custListHtml.includes('Movie'));

  const custDetailHtml = fs.readFileSync('src/main/resources/templates/customer/refund-detail.html', 'utf8');
  for (let i = 1; i <= 9; i++) {
    assert.ok(custDetailHtml.includes(`id="custSec${i}`), `Missing section custSec${i}*`);
  }
  assert.ok(custDetailHtml.includes('id="custReplyEvidenceFile"'));

  const custAppealDetailHtml = fs.readFileSync('src/main/resources/templates/customer/appeal-detail.html', 'utf8');
  assert.ok(custAppealDetailHtml.includes('data-customer-refund-page="appeal-detail"'));

  const mgrHtml = fs.readFileSync('src/main/resources/templates/manager/dashboard.html', 'utf8');
  ['mgrOvNewRequests', 'mgrOvUnderVerification', 'mgrOvWaitingCustomerInfo', 'mgrOvApprovedPendingPayout',
    'mgrOvPayoutProcessing', 'mgrOvNewAppeals', 'mgrOvCompletedRefunds'].forEach(id => {
    assert.ok(mgrHtml.includes(`id="${id}"`), `Missing Manager counter ${id}`);
  });
  assert.ok(mgrHtml.includes('id="opsItemCategoryFilter"'));
  assert.ok(mgrHtml.includes('id="opsHasIncidentFilter"'));
  assert.ok(mgrHtml.includes('id="confirmElevenFieldsGrid"'));
  assert.ok(mgrHtml.includes('id="confirmExplicitHumanCheck"'));

  const admHtml = fs.readFileSync('src/main/resources/templates/admin/refunds.html', 'utf8');
  ['admKpiTotalRequests', 'admKpiTotalRequested', 'admKpiTotalApproved', 'admKpiPendingPayout',
    'admKpiProcessingPayout', 'admKpiCompletedRefund', 'admKpiFailedUnknown', 'admKpiNewAppeals',
    'admKpiManagerlessCinemas'].forEach(id => {
    assert.ok(admHtml.includes(`id="${id}"`), `Missing Admin KPI ${id}`);
  });
  assert.ok(admHtml.includes('id="admin-tab-replacement-queue"'));
  assert.ok(admHtml.includes('id="adminTakeoverModal"'));
  assert.ok(admHtml.includes('id="confirmElevenFieldsGrid"'));
  assert.ok(admHtml.includes('id="confirmExplicitHumanCheck"'));
});

test('Customer action visibility rules & appeal detail navigation isolate internal notes and allow Withdraw only when withdrawable', async () => {
  assert.deepEqual(
    getCustomerDetailActions({ requestStatus: 'MORE_INFO_REQUIRED', withdrawable: true }, []),
    ['PROVIDE_MORE_INFO', 'WITHDRAW_REQUEST', 'VIEW_BOOKING']
  );
  assert.deepEqual(
    getCustomerDetailActions({ requestStatus: 'REJECTED', workflowStatus: 'REJECTED', appealWindowExpired: false, withdrawable: false }, []),
    ['SUBMIT_APPEAL', 'VIEW_BOOKING']
  );
  assert.deepEqual(
    getCustomerDetailActions({ requestStatus: 'REJECTED', workflowStatus: 'REJECTED', appealWindowExpired: true, withdrawable: false }, [{ appealCode: 'APL-1', status: 'APPEAL_REJECTED' }]),
    ['VIEW_APPEAL', 'VIEW_BOOKING']
  );

  const doc = createFakeDoc({
    custAppealDetailTitle: 'h1',
    custAppealDetailSubtitle: 'div',
    custAppealStatusBadge: 'span',
    custAppealOrigSummary: 'div',
    custAppealOrigRejection: 'div',
    custAppealReasonBox: 'div',
    custAppealEvidenceBox: 'div',
    custAppealDecisionBox: 'div',
    custAppealTimeline: 'div',
    btnCustBackToRefund: 'a'
  }, { 'data-customer-refund-page': 'appeal-detail', 'data-appeal-code': 'APL-99' });

  const mockFetch = async () => jsonResp({
    appealCode: 'APL-99',
    refundRequestCode: 'RFD-99',
    movieTitle: 'Box Movie',
    cinemaName: 'BOX Royal City',
    requestedCashAmount: 195000,
    originalRejectionReason: 'Ghế đã quét cổng',
    appealReason: 'Quét nhầm lúc thử cổng',
    status: 'APPEAL_UNDER_REVIEW',
    submittedAt: '2026-12-01T10:00:00',
    history: [{ action: 'APPEAL_SUBMITTED', newStatus: 'APPEAL_SUBMITTED', createdAt: '2026-12-01T10:00:00' }]
  });

  initCustomerRefundsApp(doc, mockFetch);
  await new Promise(r => setTimeout(r, 20));
  assert.equal(doc.elements.btnCustBackToRefund.href, '/my-refunds/RFD-99');
  assert.match(doc.elements.custAppealOrigSummary.textContent, /Box Movie/);
  assert.match(doc.elements.custAppealOrigRejection.textContent, /Ghế đã quét cổng/);
});

test('Manager strict state-contextual buttons & 11-field Payout Confirmation modal with human check', async () => {
  const origFetch = globalThis.fetch;
  let currentDetail = null;
  const calls = [];
  const doc = createFakeDoc({
    refundOpsRoot: 'main',
    mgrOvNewRequests: 'div',
    mgrOvUnderVerification: 'div',
    mgrOvWaitingCustomerInfo: 'div',
    mgrOvApprovedPendingPayout: 'div',
    mgrOvPayoutProcessing: 'div',
    mgrOvNewAppeals: 'div',
    mgrOvCompletedRefunds: 'div',
    opsRefundTableBody: 'tbody',
    opsRefundDetailPanel: 'div',
    payoutConfirmModal: 'div',
    confirmElevenFieldsGrid: 'div',
    confirmItemTableBody: 'tbody',
    confirmNoteInput: 'textarea',
    confirmExplicitHumanCheck: 'input',
    confirmModalError: 'div',
    confirmSourceBalanceNote: 'div',
    btnConfirmExecute: 'button',
    btnConfirmCancel: 'button'
  });
  doc.elements.refundOpsRoot.dataset = { roleScope: 'manager', opsMode: 'all' };

  globalThis.fetch = async (url, opts = {}) => {
    const u = String(url);
    const method = opts.method || 'GET';
    calls.push({ u, method, body: opts.body });
    if (u === '/api/manager/authority-status') return jsonResp({ role: 'MANAGER', assignedCinemaId: 1 });
    if (u === '/api/manager/refunds/overview') {
      return jsonResp({ newRequests: 2, underVerification: 1, waitingCustomerInfo: 0, approvedPendingPayout: 1, payoutProcessing: 0, newAppeals: 1, completedRefunds: 3 });
    }
    if (u === '/api/manager/payouts/account-balance') return jsonResp({ mode: 'LIVE', liveVerified: true, accountNumberMasked: '****888', balance: '10000000' });
    if (u.startsWith('/api/manager/refunds/77/payout/preview')) {
      return jsonResp({
        eligibleCount: 1, ineligibleCount: 0, totalAmountVnd: 150000, livePayoutEnabled: true,
        eligibleItems: [{ refundRequestId: 77, requestCode: 'RFD-77', bookingCode: 'BOX-77', cinemaName: 'BOX Royal', customerName: 'Khach A', accountHolderName: 'KHACH A', toBankName: 'VCB', toBin: '970436', toAccountNumberMasked: '****1234', feeClassification: 'SENDER_PAYS', estimatedFeeVnd: 0, netRecipientVnd: 150000, amountVnd: 150000, guaranteedFullReceipt: true, feeBlocked: false }],
        ineligibleItems: []
      });
    }
    if (u.startsWith('/api/manager/refunds/77/payout/approve') && method === 'POST') return jsonResp({ ...currentDetail, requestStatus: 'COMPLETED', payoutStatus: 'SUCCEEDED' });
    if (u.startsWith('/api/manager/refunds/77')) return jsonResp(currentDetail);
    if (u.startsWith('/api/manager/refunds?')) return jsonResp({ content: [currentDetail], totalPages: 1, totalElements: 1 });
    return jsonResp({ content: [] });
  };

  try {
    currentDetail = {
      id: 77, requestCode: 'RFD-77', bookingCode: 'BOX-77', cinemaId: 1, cinemaName: 'BOX Royal',
      movieTitle: 'Conan Movie', customerName: 'Khach A', purchaseEmail: 'ka@box.test',
      reasonCategory: 'CINEMA_INCIDENT', description: 'Mất điện', requestedCashTotal: 150000, approvedCashTotal: 0,
      requestStatus: 'PENDING_REVIEW', workflowStatus: 'REQUESTED', payoutStatus: 'NOT_REQUIRED',
      items: [{ id: 1, itemLabel: 'Ghế B1', itemKind: 'TICKET', requestedQuantity: 1, netPaidAmount: 150000, itemStatus: 'PENDING' }]
    };

    initRefundOperationsWorkspace(doc);
    await new Promise(r => setTimeout(r, 25));

    assert.equal(doc.elements.mgrOvNewRequests.textContent, '2');
    assert.equal(doc.elements.mgrOvCompletedRefunds.textContent, '3');

    const rowBtn = doc.elements.opsRefundTableBody.children[0].querySelector('button');
    rowBtn.click();
    await new Promise(r => setTimeout(r, 25));

    // In PENDING_REVIEW: Start Verification visible, NOT Approve Refund or Execute Payout!
    let labels = doc.elements.opsRefundDetailPanel.querySelectorAll('button').map(b => b.textContent);
    assert.ok(labels.some(t => t.includes('Start Verification')));
    assert.equal(labels.some(t => t.includes('Approve Refund')), false);
    assert.equal(labels.some(t => t.includes('Execute PayOS Payout')), false);

    // Move to AWAITING_PAYOUT_APPROVAL -> Execute Payout visible -> 11-field modal requires checkbox
    currentDetail = {
      ...currentDetail, requestStatus: 'AWAITING_PAYOUT_APPROVAL', workflowStatus: 'APPROVED', payoutStatus: 'AWAITING_APPROVAL',
      approvedCashTotal: 150000, previouslyRefundedCashVnd: 0, nextPayoutReference: 'RF77A1', payoutEligible: true,
      toBankName: 'VCB', toBin: '970436', toAccountNumberMasked: '****1234', accountHolderName: 'KHACH A'
    };
    rowBtn.click();
    await new Promise(r => setTimeout(r, 25));
    labels = doc.elements.opsRefundDetailPanel.querySelectorAll('button').map(b => b.textContent);
    assert.ok(labels.some(t => t.includes('Execute PayOS Payout')));
    assert.equal(labels.some(t => t.includes('Start Verification')), false);

    const execBtn = doc.elements.opsRefundDetailPanel.querySelectorAll('button').find(b => b.textContent.includes('Execute PayOS Payout'));
    execBtn.click();
    await new Promise(r => setTimeout(r, 25));

    const elevenText = doc.elements.confirmElevenFieldsGrid.textContent;
    for (let i = 1; i <= 11; i++) {
      assert.ok(elevenText.includes(`${i}. `), `Missing payout confirmation field #${i}`);
    }
    // Unchecked explicit checkbox blocks submission
    doc.elements.btnConfirmExecute.click();
    await new Promise(r => setTimeout(r, 15));
    assert.equal(calls.some(c => c.u.includes('/payout/approve')), false);

    // Checked explicit checkbox submits payout
    doc.elements.confirmExplicitHumanCheck.checked = true;
    doc.elements.btnConfirmExecute.click();
    await new Promise(r => setTimeout(r, 25));
    assert.equal(calls.some(c => c.u.includes('/payout/approve') && c.method === 'POST'), true);
  } finally {
    globalThis.fetch = origFetch;
  }
});

test('Admin Replacement Queue & explicit Take Over Refund Operations flow before mutation', async () => {
  const origFetch = globalThis.fetch;
  let takeoverConfirmed = false;
  const calls = [];
  const doc = createFakeDoc({
    refundOpsRoot: 'div',
    admKpiTotalRequests: 'div',
    admKpiManagerlessCinemas: 'div',
    admCinemaReportBody: 'tbody',
    adminCinemaAuthorityContent: 'div',
    opsReplacementQueueBody: 'tbody',
    opsRefundTableBody: 'tbody',
    opsRefundDetailPanel: 'div',
    adminTakeoverModal: 'div',
    takeoverRequestSummary: 'div',
    takeoverReasonInput: 'textarea',
    takeoverModalError: 'div',
    btnTakeoverConfirm: 'button',
    btnTakeoverCancel: 'button'
  });
  doc.elements.refundOpsRoot.dataset = { roleScope: 'admin', opsMode: 'refunds' };

  const mglDetail = () => ({
    id: 808, requestCode: 'RFD-808', bookingCode: 'BOX-808', cinemaId: 99, cinemaName: 'BOX No-Manager',
    hasActiveManager: false, adminTakeoverActive: takeoverConfirmed, currentOperationalOwner: takeoverConfirmed ? 'Admin tiếp quản' : 'Chờ Admin tiếp quản',
    customerName: 'Khach MGL', purchaseEmail: 'mgl@box.test', reasonCategory: 'CINEMA_INCIDENT', description: 'Sự cố',
    requestedCashTotal: 200000, requestStatus: 'PENDING_REVIEW', workflowStatus: 'REQUESTED', payoutStatus: 'NOT_REQUIRED',
    items: [{ id: 1, itemLabel: 'Ghế C1', itemKind: 'TICKET', requestedQuantity: 1, itemStatus: 'PENDING' }]
  });

  globalThis.fetch = async (url, opts = {}) => {
    const u = String(url);
    const method = opts.method || 'GET';
    calls.push({ u, method });
    if (u === '/api/admin/cinemas') return jsonResp([{ cinemaId: 99, cinemaName: 'BOX No-Manager' }]);
    if (u === '/api/admin/refunds/cinema-authority-overview') {
      return jsonResp([{ cinemaId: 99, cinemaName: 'BOX No-Manager', hasActiveManager: false, activeManagerNames: [], takeoverActive: takeoverConfirmed, currentOperationalOwner: 'Chờ Admin tiếp quản' }]);
    }
    if (u === '/api/admin/refunds/overview') {
      return jsonResp({ totalRequests: 1, cinemasWithoutActiveManagerCount: 1, cinemaReports: [{ cinemaId: 99, cinemaName: 'BOX No-Manager', hasActiveManager: false, totalRequests: 1 }] });
    }
    if (u.startsWith('/api/admin/refunds/replacement-queue')) return jsonResp({ content: [mglDetail()], totalPages: 1 });
    if (u === '/api/admin/refunds/808/take-over' && method === 'POST') {
      takeoverConfirmed = true;
      return jsonResp({ takeover: { active: true }, detail: mglDetail() });
    }
    if (u.startsWith('/api/admin/refunds/808')) return jsonResp(mglDetail());
    if (u.startsWith('/api/admin/refunds?')) return jsonResp({ content: [mglDetail()], totalPages: 1, totalElements: 1 });
    return jsonResp({ content: [] });
  };

  try {
    initRefundOperationsWorkspace(doc);
    await new Promise(r => setTimeout(r, 25));

    assert.equal(doc.elements.admKpiManagerlessCinemas.textContent, '1');
    assert.equal(doc.elements.opsReplacementQueueBody.children.length, 1);

    const viewBtn = doc.elements.opsRefundTableBody.children[0].querySelector('button');
    viewBtn.click();
    await new Promise(r => setTimeout(r, 25));

    // Before takeover: ONLY "Take Over Refund Operations", zero mutation buttons
    const preBtn = doc.elements.opsRefundDetailPanel.querySelectorAll('button').find(b => b.textContent.includes('Take Over Refund Operations'));
    assert.ok(preBtn, 'Must show Take Over Refund Operations CTA before Admin mutation on managerless cinema');
    assert.equal(doc.elements.opsRefundDetailPanel.querySelectorAll('button').some(b => b.textContent.includes('Start Verification')), false);

    // Confirm takeover via modal
    preBtn.click();
    doc.elements.takeoverReasonInput.value = 'Cinema has no active manager — Admin taking over operations';
    doc.elements.btnTakeoverConfirm.click();
    await new Promise(r => setTimeout(r, 35));

    assert.equal(calls.some(c => c.u === '/api/admin/refunds/808/take-over' && c.method === 'POST'), true);
    assert.equal(doc.elements.opsRefundDetailPanel.querySelectorAll('button').some(b => b.textContent.includes('Start Verification')), true);
  } finally {
    globalThis.fetch = origFetch;
  }
});
