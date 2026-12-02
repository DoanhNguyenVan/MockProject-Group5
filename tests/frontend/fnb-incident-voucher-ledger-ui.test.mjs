import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import {
  initCustomerFnbAndVoucherPanel,
  initManagerFnbAndLedgerPanels,
  initAdminFnbPolicyAndLedgerPanels
} from '../../src/main/resources/static/js/modules/fnb-ledger-ops.js';

function createFakeElement(tag, id = '') {
  const listeners = {};
  const attrs = {};
  let ownText = '';
  const el = {
    tagName: String(tag || 'DIV').toUpperCase(),
    id,
    value: '',
    type: '',
    className: '',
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

function findButtonsByText(node, text) {
  let out = [];
  if (node.tagName === 'BUTTON' && node.textContent.includes(text)) out.push(node);
  for (const c of node.children || []) out = out.concat(findButtonsByText(c, text));
  return out;
}

function createFakeDoc(ids = [], queryMap = {}) {
  const map = {};
  for (const id of ids) map[id] = createFakeElement('div', id);
  return {
    createElement(tag) {
      return createFakeElement(tag);
    },
    getElementById(id) {
      return map[id] || null;
    },
    querySelector(sel) {
      return queryMap[sel] || null;
    },
    map
  };
}

test('Static template & JS safety checks for F&B, Voucher Separation, Accountability & Ledger UI', () => {
  const jsSource = fs.readFileSync('src/main/resources/static/js/modules/fnb-ledger-ops.js', 'utf8');
  assert.equal(/\binnerHTML\b|\bouterHTML\b|\binsertAdjacentHTML\b/.test(jsSource), false, 'fnb-ledger-ops.js must never contain HTML injection sinks');

  const custHtml = fs.readFileSync('src/main/resources/templates/customer/refund-detail.html', 'utf8');
  assert.ok(custHtml.includes('id="custVoucherBenefitBox"'));
  assert.ok(custHtml.includes('id="custFnbCompensationCard"'));

  const mgrHtml = fs.readFileSync('src/main/resources/templates/manager/dashboard.html', 'utf8');
  assert.ok(mgrHtml.includes('id="mgr-fnb-compensation"'));
  assert.ok(mgrHtml.includes('id="mgr-financial-ledger"'));

  const admHtml = fs.readFileSync('src/main/resources/templates/admin/refunds.html', 'utf8');
  assert.ok(admHtml.includes('id="admin-tab-global-ledger"'));
  assert.ok(admHtml.includes('id="adminFnbPolicyHoursInput"'));
});

test('Customer panel separates Cash Refund vs Restored Voucher and allows voluntary substitute Accept/Decline', async () => {
  const reqEl = createFakeElement('main');
  reqEl.setAttribute('data-request-code', 'RFD-VCH-100');
  const csrfToken = createFakeElement('meta');
  csrfToken.setAttribute('content', 'csrf-cust');
  const csrfHeader = createFakeElement('meta');
  csrfHeader.setAttribute('content', 'X-CSRF-TOKEN');

  const doc = createFakeDoc(['custFnbCompensationCard', 'custFnbCasesList', 'custVoucherBenefitBox'], {
    '[data-request-code]': reqEl,
    'meta[name="_csrf"]': csrfToken,
    'meta[name="_csrf_header"]': csrfHeader
  });

  const calls = [];
  const mockFetch = async (url, opts = {}) => {
    calls.push({ url, method: opts.method || 'GET', body: opts.body || null });
    if (url === '/api/refunds/public/my-fnb-cases') {
      return {
        ok: true, status: 200,
        async json() {
          return [{ id: 15, caseCode: 'FNB-15', affectedItemLabel: 'Bap pho mai', affectedQuantity: 1, issueType: 'PAID_BUT_UNAVAILABLE', status: 'SUBSTITUTE_OFFERED', compensationType: 'NONE', offeredSubstituteDescription: 'Bap caramel size L' }];
        }
      };
    }
    if (url.startsWith('/api/refunds/public/my-refunds/')) {
      return {
        ok: true, status: 200,
        async json() {
          return {
            approvedCashTotal: 80000,
            payoutStatus: 'SUCCEEDED',
            voucherStatus: 'GENERATED',
            recoveryVoucher: { newVoucherCode: 'RFDVCH-888', recoveryAmount: 20000, expiresAt: '2027-01-01T00:00:00' }
          };
        }
      };
    }
    if (url === '/api/refunds/public/fnb-compensation/15/decision') {
      return { ok: true, status: 200, async json() { return { id: 15, status: 'SUBSTITUTE_DECLINED' }; } };
    }
    return { ok: true, status: 200, async json() { return {}; } };
  };

  const panel = initCustomerFnbAndVoucherPanel(doc, mockFetch);
  await panel.ready;

  assert.ok(doc.map.custVoucherBenefitBox.textContent.includes('RFDVCH-888'));
  assert.ok(doc.map.custVoucherBenefitBox.textContent.includes('80,000 VND'));

  const declineBtns = findButtonsByText(doc.map.custFnbCasesList, 'Decline');
  assert.equal(declineBtns.length, 1);
  await declineBtns[0].trigger('click');

  const decCall = calls.find((c) => c.url === '/api/refunds/public/fnb-compensation/15/decision');
  assert.ok(decCall);
  assert.equal(JSON.parse(decCall.body).acceptSubstitute, false);
});

test('Manager F&B Compensation + Branch Ledger and Admin Policy + Global Ledger work cleanly', async () => {
  const mgrDoc = createFakeDoc(['mgrFnbCasesTableBody', 'mgrLedgerTableBody', 'mgrFnbStatusMsg', 'btnMgrReloadFnb', 'btnMgrReloadLedger', 'mgrFnbStatusFilter', 'mgrLedgerEventFilter']);
  const mgrFetch = async (url) => ({
    ok: true, status: 200,
    async json() {
      if (url.startsWith('/api/manager/fnb-compensation')) {
        return [{ id: 8, caseCode: 'FNB-8', bookingCode: 'BOX-1', affectedItemLabel: 'Pepsi L', affectedQuantity: 1, issueType: 'PAID_BUT_UNAVAILABLE', status: 'VERIFIED_UNAVAILABLE', compensationType: 'NONE' }];
      }
      return { content: [{ entryCode: 'LDG-1', eventType: 'VOUCHER_RESTORATION', refundRequestId: 50, amountVnd: 0, voucherValueVnd: 20000, feeVnd: 0, createdAt: '2026-12-01T12:00:00' }] };
    }
  });
  const mgrPanels = initManagerFnbAndLedgerPanels(mgrDoc, mgrFetch);
  await mgrPanels.ready;
  assert.ok(mgrDoc.map.mgrFnbCasesTableBody.textContent.includes('FNB-8'));
  assert.ok(mgrDoc.map.mgrLedgerTableBody.textContent.includes('VOUCHER_RESTORATION'));

  const admDoc = createFakeDoc(['adminLedgerTableBody', 'adminFnbPolicyHoursInput', 'btnAdminSaveFnbPolicy', 'btnAdminReloadLedger', 'adminFnbPolicyStatus', 'adminLedgerEventFilter']);
  const admCalls = [];
  const admFetch = async (url, opts = {}) => {
    admCalls.push({ url, method: opts.method || 'GET', body: opts.body || null });
    if (url === '/api/admin/refunds/fnb-policy') return { ok: true, status: 200, async json() { return { complaintWindowHours: 48 }; } };
    return { ok: true, status: 200, async json() { return { content: [{ entryCode: 'LDG-99', cinemaName: 'BOX My Dinh', eventType: 'PAYOUT_SUCCEEDED', refundRequestId: 77, amountVnd: 150000, voucherValueVnd: 0, createdAt: '2026-12-01T12:10:00' }] }; } };
  };
  const admPanels = initAdminFnbPolicyAndLedgerPanels(admDoc, admFetch);
  await admPanels.ready;
  assert.equal(admDoc.map.adminFnbPolicyHoursInput.value, '48');
  assert.ok(admDoc.map.adminLedgerTableBody.textContent.includes('PAYOUT_SUCCEEDED'));
  admDoc.map.adminFnbPolicyHoursInput.value = '36';
  await admDoc.map.btnAdminSaveFnbPolicy.trigger('click');
  assert.ok(admCalls.some((c) => c.url === '/api/admin/refunds/fnb-policy' && c.method === 'PUT' && JSON.parse(c.body).complaintWindowHours === 36));
});
