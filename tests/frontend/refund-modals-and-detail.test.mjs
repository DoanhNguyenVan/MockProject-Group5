import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';

import {
  openCustomerProfileModal,
  openBookingDetailsModal,
  openFinancialBreakdownModal,
  openEvidenceViewerModal,
  openApproveRefundModal,
  openRejectRefundModal,
  openRequestMoreInfoModal,
  openPayoutResultModal,
  openActivityHistoryModal
} from '../../src/main/resources/static/js/modules/refund-modals.js';
import { initRefundDetailPage } from '../../src/main/resources/static/js/modules/refund-detail-page.js';

function createFakeElement(tag, id = '') {
  const listeners = {};
  let ownText = '';
  const el = {
    tagName: String(tag || 'DIV').toUpperCase(),
    id,
    value: '',
    href: '',
    src: '',
    title: '',
    alt: '',
    type: '',
    checked: false,
    disabled: false,
    className: '',
    rows: 0,
    style: {},
    dataset: {},
    attrs: {},
    children: [],
    setAttribute(k, v) { el.attrs[k] = String(v); },
    getAttribute(k) { return el.attrs[k] ?? null; },
    remove() {
      if (el.parentNode && el.parentNode.children) {
        el.parentNode.children = el.parentNode.children.filter(c => c !== el);
      }
    },
    get textContent() {
      if (!el.children.length) return ownText;
      const childText = el.children.map(c => c.textContent || '').filter(Boolean).join(' ');
      return ownText && childText ? `${ownText} ${childText}` : (ownText || childText);
    },
    set textContent(v) {
      ownText = v === null || v === undefined ? '' : String(v);
      el.children = [];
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
        if (typeof n === 'string') {
          const t = createFakeElement('SPAN');
          t.textContent = n;
          t.parentNode = el;
          el.children.push(t);
          continue;
        }
        n.parentNode = el;
        el.children.push(n);
      }
    },
    appendChild(n) {
      if (n) {
        n.parentNode = el;
        el.children.push(n);
      }
      return n;
    },
    replaceChildren(...nodes) {
      ownText = '';
      el.children = [];
      el.append(...nodes);
    },
    addEventListener(type, fn) {
      listeners[type] = listeners[type] || [];
      listeners[type].push(fn);
    },
    removeEventListener(type, fn) {
      if (!listeners[type]) return;
      listeners[type] = listeners[type].filter(f => f !== fn);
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
          else if (sel === 'textarea' && c.tagName === 'TEXTAREA') out.push(c);
          else if (sel === 'input' && c.tagName === 'INPUT') out.push(c);
          else if (sel === 'iframe' && c.tagName === 'IFRAME') out.push(c);
          else if (sel === 'img' && c.tagName === 'IMG') out.push(c);
          else if (sel.startsWith('.') && c.classList?.contains(sel.slice(1))) out.push(c);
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

function createFakeDoc(idMap = {}) {
  const body = createFakeElement('body');
  const elements = {};
  for (const [id, tag] of Object.entries(idMap)) {
    elements[id] = createFakeElement(tag, id);
  }
  return {
    body,
    elements,
    listeners: {},
    createElement(tag) { return createFakeElement(tag); },
    createTextNode(txt) { const n = createFakeElement('TEXT'); n.textContent = txt; return n; },
    getElementById(id) {
      if (elements[id]) return elements[id];
      const walk = node => {
        for (const c of node.children || []) {
          if (c.id === id) return c;
          const hit = walk(c);
          if (hit) return hit;
        }
        return null;
      };
      return walk(body);
    },
    querySelector() { return null; },
    addEventListener(t, fn) { this.listeners[t] = fn; },
    removeEventListener(t) { delete this.listeners[t]; }
  };
}

const jsonResp = (data, status = 200) => ({ ok: status >= 200 && status < 300, status, async json() { return data; } });

test('Zero unsafe DOM sinks in new refund-modals.js, refund-detail-page.js, and detail templates', () => {
  const files = [
    'src/main/resources/static/js/modules/refund-modals.js',
    'src/main/resources/static/js/modules/refund-detail-page.js',
    'src/main/resources/templates/admin/refund-detail.html',
    'src/main/resources/templates/manager/refund-detail.html'
  ];
  for (const f of files) {
    const src = fs.readFileSync(f, 'utf8');
    assert.ok(!src.includes('innerHTML'), `${f} must never use innerHTML`);
    assert.ok(!src.includes('outerHTML'), `${f} must never use outerHTML`);
    assert.ok(!src.includes('insertAdjacentHTML'), `${f} must never use insertAdjacentHTML`);
    assert.ok(!src.includes('document.write'), `${f} must never use document.write`);
    assert.ok(!/\beval\s*\(/.test(src), `${f} must never use eval(`);
  }
  const admDetail = fs.readFileSync('src/main/resources/templates/admin/refund-detail.html', 'utf8');
  assert.ok(admDetail.includes('id="refundDetailPageRoot"'));
  assert.ok(admDetail.includes('id="payoutConfirmModal"'));
  assert.ok(admDetail.includes('id="adminTakeoverModal"'));
});

test('All modal workflows enforce validations, UNKNOWN reconcile guard, and render real backend context', async () => {
  const doc = createFakeDoc();

  // 1. Customer Profile Modal
  const custModal = await openCustomerProfileModal({
    doc,
    apiBase: '/api/manager',
    refundId: 70,
    fetchImpl: async () => jsonResp({
      customerUserId: 12, fullName: 'Nguyen An', email: 'an@box.test', phone: '0901234567',
      accountStatus: 'ACTIVE', bookingCount: 3, refundCount: 1, completedRefundCount: 1, appealCount: 0,
      relatedRefunds: [{ id: 70, requestCode: 'RFD-70', bookingCode: 'BOX-69', cinemaName: 'Royal', requestedCashTotal: 39000, approvedCashTotal: 39000, requestStatus: 'COMPLETED' }],
      appeals: []
    })
  });
  assert.ok(custModal.shell.textContent.includes('Nguyen An'));
  assert.ok(custModal.shell.textContent.includes('RFD-70'));
  custModal.close();

  // 2. Booking Details Modal with expandable combo component
  const bookModal = await openBookingDetailsModal({
    doc,
    apiBase: '/api/manager',
    refundId: 70,
    fetchImpl: async () => jsonResp({
      bookingCode: 'BOX-69', bookingStatus: 'REFUNDED', movieTitle: 'Dune', cinemaName: 'Royal', roomName: 'R1',
      seats: ['A1'], ticketSubtotal: 39000, foodSubtotal: 0, serviceFee: 0, discountAmount: 0, totalAmount: 39000,
      tickets: [{ ticketCode: 'TCK-1', netPaidAmount: 39000, grossPrice: 39000, discountAllocated: 0, ticketStatus: 'VALID', refundStatus: 'REFUNDED' }],
      fnbItems: [{ productName: 'Solo Combo', quantity: 1, netPaidAmount: 50000, deliveryStatus: 'DELIVERED', deliveredQuantity: 1, refundedQuantity: 0, components: [{ componentName: 'Popcorn M', totalQuantity: 1, netPaidAmount: 30000, discountAllocated: 0, deliveryStatus: 'DELIVERED' }] }]
    })
  });
  assert.ok(bookModal.shell.textContent.includes('Popcorn M'));
  bookModal.close();

  // 3. Evidence Viewer supports both Image and PDF
  const evModal = openEvidenceViewerModal({
    doc,
    evidenceList: [
      { fileName: 'proof.png', contentType: 'image/png', url: '/api/refunds/evidence/a.png', scanStatus: 'CLEAN' },
      { fileName: 'receipt.pdf', contentType: 'application/pdf', url: '/api/refunds/evidence/b.pdf', scanStatus: 'CLEAN' }
    ]
  });
  assert.equal(evModal.shell.querySelectorAll('img').length, 1);
  const nextEvBtn = evModal.footer.querySelectorAll('button').find(b => b.textContent === 'Next');
  nextEvBtn.click();
  assert.equal(evModal.shell.querySelectorAll('iframe').length, 1);
  evModal.close();

  // 4. Approve Modal requires reason if approved differs from requested; does NOT call PayOS
  let reviewCalls = [];
  const appModal = openApproveRefundModal({
    doc,
    apiBase: '/api/manager',
    detail: {
      id: 70, requestCode: 'RFD-70', requestedCashTotal: 100000, originalSettledAmountVnd: 100000,
      remainingRefundableBeforeCurrentVnd: 100000,
      items: [{ id: 1, itemLabel: 'Seat A1', requestedQuantity: 2, purchasedQuantity: 2, netPaidAmount: 100000, discountAllocatedAmount: 0 }]
    },
    getCsrfHeaders: () => ({ 'X-CSRF-TOKEN': 't' }),
    fetchImpl: async (url, opts) => {
      reviewCalls.push({ url, body: JSON.parse(opts.body) });
      return jsonResp({ id: 70, requestStatus: 'AWAITING_PAYOUT_APPROVAL' });
    }
  });
  const qtyInp = appModal.contentBox.querySelectorAll('input').find(i => i.type === 'number');
  qtyInp.value = '1';
  qtyInp.dispatchEvent({ type: 'input' });
  const appBtn = appModal.footer.querySelectorAll('button').find(b => b.textContent.includes('Approve Refund'));
  appBtn.click();
  assert.equal(reviewCalls.length, 0, 'Must block approval without reason when approved cash differs from requested');
  const reasonNote = appModal.contentBox.querySelectorAll('textarea')[0];
  reasonNote.value = 'Partial refund for 1 impacted seat only';
  appBtn.click();
  await new Promise(r => setTimeout(r, 15));
  assert.equal(reviewCalls.length, 1);
  assert.equal(reviewCalls[0].url, '/api/manager/refunds/70/review');

  // 5. Reject Modal requires >= 10 char customer-visible reason
  let rejectCalls = [];
  const rejModal = openRejectRefundModal({
    doc,
    apiBase: '/api/manager',
    detail: { id: 70, requestCode: 'RFD-70' },
    getCsrfHeaders: () => ({}),
    fetchImpl: async (url, opts) => { rejectCalls.push(JSON.parse(opts.body)); return jsonResp({ id: 70 }); }
  });
  const rejBtn = rejModal.footer.querySelectorAll('button').find(b => b.textContent.includes('Confirm Rejection'));
  rejBtn.click();
  assert.equal(rejectCalls.length, 0);
  rejModal.contentBox.querySelectorAll('textarea')[0].value = 'Ticket already checked in cleanly without incident';
  rejModal.contentBox.querySelectorAll('textarea')[1].value = 'Private internal staff check passed';
  rejBtn.click();
  await new Promise(r => setTimeout(r, 15));
  assert.equal(rejectCalls.length, 1);
  assert.equal(rejectCalls[0].internalNote, 'Private internal staff check passed');

  // 6. Payout Result Modal on UNKNOWN disables new payout & shows Reconcile
  let reconciledId = null;
  const txModal = openPayoutResultModal({
    doc,
    tx: { id: 99, referenceId: 'RFD-70-A2', status: 'PROCESSING', unknownOutcome: true, amount: 39000 },
    refundDetail: { feeAmountVnd: 0, feeAssessmentStatus: 'SENDER_PAYS' },
    onReconcile: async (tx) => { reconciledId = tx.id; }
  });
  const recBtn = txModal.footer.querySelectorAll('button').find(b => b.textContent.includes('Reconcile Using Original Reference'));
  assert.ok(recBtn);
  recBtn.click();
  assert.equal(reconciledId, 99);

  // 7. Activity History Modal category filter
  const actCalls = [];
  const actModal = await openActivityHistoryModal({
    doc,
    apiBase: '/api/manager',
    refundId: 70,
    fetchImpl: async (url) => {
      actCalls.push(url);
      return jsonResp([{ category: 'PAYOS', eventName: 'PAYOUT_SUCCEEDED', actor: 'PayOS', timestamp: '2026-12-02T00:30:54', reference: 'RFD-70-A7' }]);
    }
  });
  const payosBtn = actModal.contentBox.querySelectorAll('button').find(b => b.textContent === 'PayOS');
  payosBtn.click();
  await new Promise(r => setTimeout(r, 15));
  assert.ok(actCalls.some(u => u.includes('category=PAYOS')));
  actModal.close();
});

test('Dedicated Refund Detail Page renders corrected 39,000 VND financial breakdown with 0 VND Previously Refunded', async () => {
  const doc = createFakeDoc({
    refundDetailPageRoot: 'div',
    refundDetailContainer: 'div',
    refundDetailError: 'div'
  });
  doc.elements.refundDetailPageRoot.dataset = { roleScope: 'manager', refundId: '70' };

  const detailPayload = {
    id: 70,
    requestCode: 'RFD-20261201-7208',
    bookingCode: 'BOX-20261201-3926',
    bookingStatus: 'REFUNDED',
    bookingPaymentStatus: 'PAID',
    cinemaName: 'BOX Royal City',
    customerName: 'Nguyen Van A',
    customerUserId: 15,
    purchaseEmail: 'a@box.test',
    requestStatus: 'COMPLETED',
    payoutStatus: 'SUCCEEDED',
    emailDeliveryStatus: 'SENT',
    voucherStatus: 'NOT_REQUIRED',
    slaStatus: 'RESOLVED',
    originalPayment: { orderCode: 21, amount: 39000, paymentMethod: 'PAYOS_VIETQR', paymentStatus: 'PAID' },
    originalSettledAmountVnd: 39000,
    previouslyRefundedCashVnd: 0,
    activeReservationsCashVnd: 0,
    remainingRefundableBeforeCurrentVnd: 39000,
    remainingRefundableAfterCurrentVnd: 0,
    requestedCashTotal: 39000,
    approvedCashTotal: 39000,
    currentPayoutAmountVnd: 39000,
    approvedVoucherTotal: 0,
    feeAmountVnd: 0,
    feeAssessmentStatus: 'SENDER_PAYS',
    netRecipientVnd: 39000,
    items: [{
      id: 1, itemKind: 'TICKET', itemLabel: 'Seat C4', purchasedQuantity: 1, requestedQuantity: 1, approvedQuantity: 1,
      previouslyCompensatedQuantity: 0, grossUnitPrice: 39000, discountAllocatedAmount: 0, netPaidAmount: 39000,
      previouslyRefundedCashAmount: 0, activeReservedCashAmount: 0, approvedCashAmount: 39000, remainingRefundableCashAmount: 0,
      approvedVoucherAmount: 0, itemStatus: 'APPROVED', fulfillmentStatus: 'REFUNDED'
    }],
    history: [],
    evidenceFiles: []
  };

  const controller = initRefundDetailPage(doc, async () => jsonResp(detailPayload));
  await new Promise(r => setTimeout(r, 20));
  const txt = doc.elements.refundDetailContainer.textContent;
  assert.ok(txt.includes('RFD-20261201-7208'));
  assert.ok(txt.includes('Previously Refunded 0 VND'));
  assert.ok(txt.includes('Active Reservations 0 VND'));
  assert.ok(txt.includes('Remaining Refundable 0 VND'));
  assert.ok(txt.includes('Recipient Net (100%) 39,000 VND'));

  const modal = openFinancialBreakdownModal({ doc, detail: detailPayload });
  assert.ok(modal.shell.textContent.includes('Available Cap Before This Request 39,000 VND'));
  assert.ok(modal.shell.textContent.includes('Previously Settled Refunds (Other Requests) 0 VND'));
  modal.close();
  assert.ok(controller);
});
