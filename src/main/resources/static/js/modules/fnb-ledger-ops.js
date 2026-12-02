import { getCsrfHeaders } from '../core/http-client.js';

function byId(doc, id) {
  return doc ? doc.getElementById(id) : null;
}

function clearNode(node) {
  if (!node) return;
  while (node.firstChild) {
    node.removeChild(node.firstChild);
  }
  if ('textContent' in node) node.textContent = '';
}

function el(doc, tag, className = '', text = null) {
  const n = doc.createElement(tag);
  if (className) n.className = className;
  if (text !== null && text !== undefined) n.textContent = String(text);
  return n;
}

function fmtVnd(val) {
  const num = Number(val || 0);
  return Number.isNaN(num) ? '0 VND' : `${num.toLocaleString('en-US')} VND`;
}

function fmtDate(val) {
  return val ? String(val).replace('T', ' ').slice(0, 19) : '-';
}

function csrfHeaders(doc, extra = {}) {
  const headers = { 'Content-Type': 'application/json', ...extra, ...getCsrfHeaders() };
  if (doc && typeof doc.querySelector === 'function') {
    const t = doc.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const h = doc.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';
    if (t) headers[h] = t;
  }
  return headers;
}

async function fetchJson(fetchImpl, doc, url, opts = {}) {
  const method = (opts.method || 'GET').toUpperCase();
  const headers = ['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)
    ? csrfHeaders(doc, opts.headers || {})
    : { ...(opts.headers || {}) };
  const res = await fetchImpl(url, { ...opts, method, headers, credentials: 'same-origin' });
  let payload = null;
  try {
    payload = await res.json();
  } catch {
    payload = null;
  }
  if (!res.ok) {
    const err = new Error((payload && (payload.message || payload.error)) || `HTTP ${res.status}`);
    err.status = res.status;
    err.payload = payload;
    throw err;
  }
  return payload;
}

export function initCustomerFnbAndVoucherPanel(doc = globalThis.document, fetchImpl = globalThis.fetch) {
  const root = byId(doc, 'custFnbCompensationCard');
  if (!root || typeof fetchImpl !== 'function') return null;

  const listEl = byId(doc, 'custFnbCasesList');
  const voucherBox = byId(doc, 'custVoucherBenefitBox');
  const reqCode = doc.querySelector && doc.querySelector('[data-request-code]')?.getAttribute('data-request-code');

  async function reload() {
    const tasks = [fetchJson(fetchImpl, doc, '/api/refunds/public/my-fnb-cases')];
    if (reqCode) {
      tasks.push(fetchJson(fetchImpl, doc, `/api/refunds/public/my-refunds/${encodeURIComponent(reqCode)}`).catch(() => null));
    }
    const [cases, detail] = await Promise.all(tasks);

    if (voucherBox && detail) {
      clearNode(voucherBox);
      const vr = detail.recoveryVoucher;
      const hasVoucherBenefit = Boolean(
        (vr && vr.newVoucherCode)
        || (detail.voucherStatus && detail.voucherStatus !== 'NOT_REQUIRED')
        || (detail.approvedVoucherTotal && Number(detail.approvedVoucherTotal) > 0)
      );
      voucherBox.classList?.toggle('d-none', !hasVoucherBenefit);
      if (hasVoucherBenefit) {
        voucherBox.appendChild(el(doc, 'div', 'fw-semibold text-info mb-1', 'Voucher Restoration'));
        voucherBox.appendChild(el(doc, 'div', 'small text-light', `Approved Cash: ${fmtVnd(detail.approvedCashTotal)} (Payout: ${detail.payoutStatus || '-'})`));
        if (vr && vr.newVoucherCode) {
          voucherBox.appendChild(el(doc, 'div', 'small text-warning fw-semibold mt-1',
            `Recovery Voucher Code: ${vr.newVoucherCode} • Value: ${fmtVnd(vr.recoveryAmount)} • Expires: ${fmtDate(vr.expiresAt)} • Single-use.`));
        } else {
          voucherBox.appendChild(el(doc, 'div', 'small text-secondary mt-1',
            `Status: ${detail.voucherStatus || 'NOT_REQUIRED'}`));
        }
      }
    }

    if (!listEl) return cases;
    clearNode(listEl);
    if (!cases || !cases.length) {
      root.classList?.add('d-none');
      return cases;
    }
    root.classList?.remove('d-none');
    for (const c of cases) {
      const card = el(doc, 'div', 'p-2 mb-2 rounded border border-secondary bg-black bg-opacity-25');
      card.appendChild(el(doc, 'div', 'fw-semibold text-white small', `${c.caseCode} • ${c.affectedItemLabel} (Qty: ${c.affectedQuantity})`));
      card.appendChild(el(doc, 'div', 'small text-secondary', `Issue: ${c.issueType} • Status: ${c.status} • Compensation: ${c.compensationType}`));
      if (c.offeredSubstituteDescription) {
        card.appendChild(el(doc, 'div', 'small text-warning mt-1', `Offered Substitute: ${c.offeredSubstituteDescription}`));
      }
      if (c.status === 'SUBSTITUTE_OFFERED') {
        const btnWrap = el(doc, 'div', 'd-flex gap-2 mt-2');
        const btnAccept = el(doc, 'button', 'btn btn-sm btn-success', 'Accept Substitute');
        btnAccept.type = 'button';
        btnAccept.addEventListener('click', async () => {
          await fetchJson(fetchImpl, doc, `/api/refunds/public/fnb-compensation/${c.id}/decision`, {
            method: 'POST',
            body: JSON.stringify({ acceptSubstitute: true, note: 'Customer voluntarily accepted the substitute item.' })
          });
          await reload();
        });
        const btnDecline = el(doc, 'button', 'btn btn-sm btn-outline-danger', 'Decline — Request Refund');
        btnDecline.type = 'button';
        btnDecline.addEventListener('click', async () => {
          await fetchJson(fetchImpl, doc, `/api/refunds/public/fnb-compensation/${c.id}/decision`, {
            method: 'POST',
            body: JSON.stringify({ acceptSubstitute: false, note: 'Customer declined the substitute and requested a refund.' })
          });
          await reload();
        });
        btnWrap.appendChild(btnAccept);
        btnWrap.appendChild(btnDecline);
        card.appendChild(btnWrap);
      }
      listEl.appendChild(card);
    }
    return cases;
  }

  const ready = reload().catch(() => {});
  return { ready, reload };
}

export function initManagerFnbAndLedgerPanels(doc = globalThis.document, fetchImpl = globalThis.fetch) {
  const fnbBody = byId(doc, 'mgrFnbCasesTableBody');
  const ledgerBody = byId(doc, 'mgrLedgerTableBody');
  if (!fnbBody && !ledgerBody) return null;

  const flash = byId(doc, 'mgrFnbStatusMsg');

  async function loadFnbCases() {
    if (!fnbBody) return [];
    const status = byId(doc, 'mgrFnbStatusFilter')?.value || '';
    const q = status ? `?status=${encodeURIComponent(status)}` : '';
    const rows = await fetchJson(fetchImpl, doc, `/api/manager/fnb-compensation${q}`);
    clearNode(fnbBody);
    if (!rows.length) {
      const tr = el(doc, 'tr');
      const td = el(doc, 'td', 'text-center text-secondary py-2', 'No F&B compensation cases requiring action.');
      td.colSpan = 7;
      tr.appendChild(td);
      fnbBody.appendChild(tr);
      return rows;
    }
    for (const c of rows) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'font-monospace small text-warning', c.caseCode));
      tr.appendChild(el(doc, 'td', 'small', `${c.bookingCode || '-'} • ${c.affectedItemLabel} x${c.affectedQuantity}`));
      tr.appendChild(el(doc, 'td', 'small', c.issueType));
      tr.appendChild(el(doc, 'td', 'small', c.status));
      tr.appendChild(el(doc, 'td', 'small', c.compensationType));
      tr.appendChild(el(doc, 'td', 'small text-secondary', c.customerDecision || c.offeredSubstituteDescription || '-'));
      const tdAct = el(doc, 'td');
      const wrap = el(doc, 'div', 'd-flex gap-1 flex-wrap');
      if (c.status === 'REPORTED') {
        const bVer = el(doc, 'button', 'btn btn-sm btn-outline-warning', 'Verify');
        bVer.type = 'button';
        bVer.addEventListener('click', async () => {
          await fetchJson(fetchImpl, doc, `/api/manager/fnb-compensation/${c.id}/verify`, { method: 'POST', body: JSON.stringify({}) });
          await loadFnbCases();
        });
        wrap.appendChild(bVer);
      }
      if (['VERIFIED_UNAVAILABLE', 'REPORTED'].includes(c.status)) {
        const bSub = el(doc, 'button', 'btn btn-sm btn-outline-info', 'Offer Substitute');
        bSub.type = 'button';
        bSub.addEventListener('click', async () => {
          await fetchJson(fetchImpl, doc, `/api/manager/fnb-compensation/${c.id}/offer-substitute`, {
            method: 'POST',
            body: JSON.stringify({ substituteDescription: 'Equivalent item currently available at concession counter' })
          });
          await loadFnbCases();
        });
        wrap.appendChild(bSub);
      }
      if (['SUBSTITUTE_ACCEPTED', 'REPLACEMENT_SCHEDULED'].includes(c.status) || (!['PAID_BUT_UNAVAILABLE'].includes(c.issueType) && c.status !== 'REPLACEMENT_COMPLETED' && c.status !== 'MANDATORY_REFUND_CREATED')) {
        const bComp = el(doc, 'button', 'btn btn-sm btn-outline-success', 'Confirm Delivered');
        bComp.type = 'button';
        bComp.addEventListener('click', async () => {
          await fetchJson(fetchImpl, doc, `/api/manager/fnb-compensation/${c.id}/confirm-replacement`, { method: 'POST', body: JSON.stringify({}) });
          await Promise.all([loadFnbCases(), loadBranchLedger()]);
        });
        wrap.appendChild(bComp);
      }
      if (!c.linkedRefundRequestId && c.status !== 'REPLACEMENT_COMPLETED' && c.status !== 'CLOSED') {
        const bRef = el(doc, 'button', 'btn btn-sm btn-danger', 'Mandatory Refund');
        bRef.type = 'button';
        bRef.addEventListener('click', async () => {
          try {
            const bin = byId(doc, 'mgrFnbRefundBin')?.value || '970436';
            const acc = byId(doc, 'mgrFnbRefundAccount')?.value || '0123456789';
            const holder = byId(doc, 'mgrFnbRefundHolder')?.value || 'BOX CINEMA CUSTOMER';
            await fetchJson(fetchImpl, doc, `/api/manager/fnb-compensation/${c.id}/trigger-refund`, {
              method: 'POST',
              body: JSON.stringify({ toBin: bin, toAccountNumber: acc, bankAccountName: holder, note: 'Mandatory F&B refund per policy' })
            });
            await Promise.all([loadFnbCases(), loadBranchLedger()]);
          } catch (e) {
            if (flash) {
              flash.textContent = e.message;
              flash.className = 'alert alert-danger py-2 small mt-2';
            }
          }
        });
        wrap.appendChild(bRef);
      }
      tdAct.appendChild(wrap);
      tr.appendChild(tdAct);
      fnbBody.appendChild(tr);
    }
    return rows;
  }

  async function loadBranchLedger() {
    if (!ledgerBody) return null;
    const ev = byId(doc, 'mgrLedgerEventFilter')?.value || '';
    const q = ev ? `?eventType=${encodeURIComponent(ev)}` : '';
    const page = await fetchJson(fetchImpl, doc, `/api/manager/refunds/ledger${q}`);
    const rows = page.content || [];
    clearNode(ledgerBody);
    for (const r of rows) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'font-monospace small text-info', r.entryCode));
      tr.appendChild(el(doc, 'td', 'small fw-semibold', r.eventType));
      tr.appendChild(el(doc, 'td', 'small', `#${r.refundRequestId || r.fnbCaseId || r.bookingId || '-'}`));
      tr.appendChild(el(doc, 'td', 'small text-success', fmtVnd(r.amountVnd)));
      tr.appendChild(el(doc, 'td', 'small text-warning', fmtVnd(r.voucherValueVnd)));
      tr.appendChild(el(doc, 'td', 'small text-secondary', fmtVnd(r.feeVnd)));
      tr.appendChild(el(doc, 'td', 'small', fmtDate(r.createdAt)));
      ledgerBody.appendChild(tr);
    }
    return page;
  }

  byId(doc, 'btnMgrReloadFnb')?.addEventListener('click', () => loadFnbCases().catch(() => {}));
  byId(doc, 'btnMgrReloadLedger')?.addEventListener('click', () => loadBranchLedger().catch(() => {}));
  byId(doc, 'btnMgrReportFnbSubmit')?.addEventListener('click', async () => {
    try {
      await fetchJson(fetchImpl, doc, '/api/manager/fnb-compensation/report', {
        method: 'POST',
        body: JSON.stringify({
          bookingCode: byId(doc, 'mgrFnbBookingCode')?.value || '',
          bookingFoodItemId: byId(doc, 'mgrFnbItemId')?.value || null,
          bookingFoodItemComponentId: byId(doc, 'mgrFnbCompId')?.value || null,
          quantity: Number(byId(doc, 'mgrFnbQty')?.value || 1),
          issueType: byId(doc, 'mgrFnbIssueType')?.value || 'PAID_BUT_UNAVAILABLE',
          note: byId(doc, 'mgrFnbNote')?.value || ''
        })
      });
      await loadFnbCases();
    } catch (e) {
      if (flash) {
        flash.textContent = e.message;
        flash.className = 'alert alert-danger py-2 small mt-2';
      }
    }
  });

  byId(doc, 'btnMgrConcludeIncident')?.addEventListener('click', async () => {
    const incId = byId(doc, 'mgrIncConcludeId')?.value;
    if (!incId) return;
    await fetchJson(fetchImpl, doc, `/api/manager/incidents/${incId}/conclude`, {
      method: 'POST',
      body: JSON.stringify({
        status: byId(doc, 'mgrIncConcludeStatus')?.value || 'UNCONFIRMED',
        causeClassification: byId(doc, 'mgrIncCauseSelect')?.value || 'UNDETERMINED',
        managerFindings: byId(doc, 'mgrIncFindingsInput')?.value || '',
        compensationDecision: byId(doc, 'mgrIncCompDecision')?.value || 'CASH_REFUND',
        hrAccountabilityStatus: byId(doc, 'mgrIncHrStatus')?.value || 'OPEN'
      })
    });
  });

  const ready = Promise.all([loadFnbCases(), loadBranchLedger()]).catch(() => {});
  return { ready, loadFnbCases, loadBranchLedger };
}

export function initAdminFnbPolicyAndLedgerPanels(doc = globalThis.document, fetchImpl = globalThis.fetch) {
  const ledgerBody = byId(doc, 'adminLedgerTableBody');
  const policyHoursInput = byId(doc, 'adminFnbPolicyHoursInput');
  if (!ledgerBody && !policyHoursInput) return null;

  async function loadPolicy() {
    if (!policyHoursInput) return null;
    const data = await fetchJson(fetchImpl, doc, '/api/admin/refunds/fnb-policy');
    policyHoursInput.value = String(data.complaintWindowHours ?? 24);
    return data;
  }

  async function loadGlobalLedger() {
    if (!ledgerBody) return null;
    const ev = byId(doc, 'adminLedgerEventFilter')?.value || '';
    const q = ev ? `?eventType=${encodeURIComponent(ev)}` : '';
    const page = await fetchJson(fetchImpl, doc, `/api/admin/refunds/ledger${q}`);
    const rows = page.content || [];
    clearNode(ledgerBody);
    for (const r of rows) {
      const tr = el(doc, 'tr');
      tr.appendChild(el(doc, 'td', 'font-monospace small text-info', r.entryCode));
      tr.appendChild(el(doc, 'td', 'small', r.cinemaName || '-'));
      tr.appendChild(el(doc, 'td', 'small fw-semibold', r.eventType));
      tr.appendChild(el(doc, 'td', 'small', `#${r.refundRequestId || r.fnbCaseId || r.bookingId || '-'}`));
      tr.appendChild(el(doc, 'td', 'small text-success', fmtVnd(r.amountVnd)));
      tr.appendChild(el(doc, 'td', 'small text-warning', fmtVnd(r.voucherValueVnd)));
      tr.appendChild(el(doc, 'td', 'small', fmtDate(r.createdAt)));
      ledgerBody.appendChild(tr);
    }
    return page;
  }

  byId(doc, 'btnAdminSaveFnbPolicy')?.addEventListener('click', async () => {
    const hours = Number(policyHoursInput?.value || 24);
    await fetchJson(fetchImpl, doc, '/api/admin/refunds/fnb-policy', {
      method: 'PUT',
      body: JSON.stringify({ complaintWindowHours: hours })
    });
    const st = byId(doc, 'adminFnbPolicyStatus');
    if (st) {
      st.textContent = `Updated F&B complaint window: ${hours} hours.`;
      st.className = 'alert alert-success py-2 small mt-2';
    }
  });
  byId(doc, 'btnAdminReloadLedger')?.addEventListener('click', () => loadGlobalLedger().catch(() => {}));

  const ready = Promise.all([loadPolicy(), loadGlobalLedger()]).catch(() => {});
  return { ready, loadPolicy, loadGlobalLedger };
}

if (typeof document !== 'undefined') {
  const boot = () => {
    initCustomerFnbAndVoucherPanel(document, fetch);
    initManagerFnbAndLedgerPanels(document, fetch);
    initAdminFnbPolicyAndLedgerPanels(document, fetch);
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
}
