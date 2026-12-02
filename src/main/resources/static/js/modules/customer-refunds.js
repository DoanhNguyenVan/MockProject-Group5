import { getCsrfHeaders } from '../core/http-client.js';
import { openEvidenceViewerModal } from './refund-modals.js';

/**
 * Customer Refund & Appeal Navigation Workspace
 * Pages: /my-refunds, /my-refunds/{code}, /my-refunds/{code}/appeal, /my-refunds/appeals/{appealCode}.
 * All server strings are rendered strictly via textContent (never unsafe DOM sinks).
 * Never exposes database IDs, raw PayOS JSON, or internal staff notes.
 */

export function formatVnd(amount) {
  const n = Number(amount || 0);
  if (!Number.isFinite(n)) return '0 VND';
  return `${Math.trunc(n).toLocaleString('en-US')} VND`;
}

export function formatDt(iso) {
  if (!iso) return '—';
  return String(iso).replace('T', ' ').slice(0, 16);
}

export function describeCustomerRefundStatus(wf, reqStatus) {
  const s = String(reqStatus || wf || '').toUpperCase();
  if (['COMPLETED', 'PAYOUT_SUCCEEDED', 'SUCCESS'].includes(s)) return { label: 'Refund Completed', cls: 'bg-success' };
  if (['REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE'].includes(s)) return { label: 'Rejected', cls: 'bg-danger' };
  if (s === 'MORE_INFO_REQUIRED') return { label: 'More Info Required', cls: 'bg-warning text-dark' };
  if (['AWAITING_PAYOUT_APPROVAL', 'PAYOUT_APPROVED', 'PAYOUT_PROCESSING', 'PROCESSING'].includes(s)) return { label: 'Approved — Processing Payout', cls: 'bg-info text-dark' };
  if (s === 'PAYOUT_FAILED') return { label: 'Payout Issue (Cinema Reviewing)', cls: 'bg-warning text-dark' };
  if (s === 'CANCELLED') return { label: 'Cancelled', cls: 'bg-secondary' };
  return { label: 'Under Review', cls: 'bg-primary' };
}

export function describeAppealStatus(status) {
  const s = String(status || '').toUpperCase();
  if (s === 'APPEAL_SUBMITTED') return { label: 'Appeal Submitted', cls: 'bg-warning text-dark' };
  if (s === 'APPEAL_UNDER_REVIEW') return { label: 'Appeal Under Review', cls: 'bg-info text-dark' };
  if (s === 'APPEAL_ACCEPTED') return { label: 'Appeal Accepted', cls: 'bg-success' };
  if (s === 'APPEAL_REJECTED') return { label: 'Appeal Rejected', cls: 'bg-danger' };
  return { label: s || '—', cls: 'bg-secondary' };
}

export function getCustomerDetailActions(detail, appeals = []) {
  if (!detail) return [];
  const reqStatus = String(detail.requestStatus || '').toUpperCase();
  const wfStatus = String(detail.workflowStatus || '').toUpperCase();
  const isRejected = wfStatus === 'REJECTED' || ['REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE'].includes(reqStatus);
  const hasOpenAppeal = (appeals || []).some((a) => ['APPEAL_SUBMITTED', 'APPEAL_UNDER_REVIEW'].includes(String(a.status || '').toUpperCase()));
  const actions = [];
  if (reqStatus === 'MORE_INFO_REQUIRED') {
    actions.push('PROVIDE_MORE_INFO');
  }
  if (isRejected && !detail.appealWindowExpired && !hasOpenAppeal) {
    actions.push('SUBMIT_APPEAL');
  }
  if (Array.isArray(appeals) && appeals.length > 0) {
    actions.push('VIEW_APPEAL');
  }
  if (detail.withdrawable === true) {
    actions.push('WITHDRAW_REQUEST');
  }
  actions.push('VIEW_BOOKING');
  return actions;
}

export function initCustomerRefundsApp(
  doc = (typeof document !== 'undefined' ? document : null),
  fetchImpl = (typeof fetch !== 'undefined' ? fetch : null)
) {
  if (!doc || !fetchImpl) return null;
  const main = doc.querySelector('[data-customer-refund-page]');
  if (!main) return null;
  const page = main.getAttribute('data-customer-refund-page');
  const get = (id) => doc.getElementById(id);
  const el = (tag, text = '', cls = '') => {
    const node = doc.createElement(tag);
    if (cls) node.className = cls;
    if (text !== undefined && text !== null && text !== '') node.textContent = String(text);
    return node;
  };
  const infoRow = (label, value) => {
    const row = el('div', '', 'd-flex justify-content-between gap-2 py-1 border-bottom border-secondary border-opacity-25');
    row.append(el('span', label, 'text-secondary'), el('span', value ?? '—', 'text-light fw-semibold text-end'));
    return row;
  };

  if (page === 'list') {
    let allRefunds = [];
    let allAppeals = [];

    function switchTab(tab) {
      const map = { refunds: 'paneMyRefunds', appeals: 'paneMyAppeals', notifications: 'paneMyNotifications' };
      const btnMap = { refunds: 'tabBtnMyRefunds', appeals: 'tabBtnMyAppeals', notifications: 'tabBtnMyNotifications' };
      Object.entries(map).forEach(([k, id]) => get(id)?.classList.toggle('d-none', k !== tab));
      Object.entries(btnMap).forEach(([k, id]) => get(id)?.classList.toggle('active', k === tab));
      if (tab === 'notifications') loadNotificationsTab();
    }

    get('tabBtnMyRefunds')?.addEventListener('click', () => switchTab('refunds'));
    get('tabBtnMyAppeals')?.addEventListener('click', () => switchTab('appeals'));
    get('tabBtnMyNotifications')?.addEventListener('click', () => switchTab('notifications'));

    function renderRefundRows() {
      const tbody = get('custRefundTableBody');
      if (!tbody) return;
      const q = (get('custRefundSearch')?.value || '').trim().toLowerCase();
      const sf = (get('custRefundStatusFilter')?.value || '').trim().toUpperCase();
      const fromD = (get('custRefundFromDate')?.value || '').trim();
      const toD = (get('custRefundToDate')?.value || '').trim();
      const filtered = allRefunds.filter((r) => {
        if (q) {
          const hay = `${r.requestCode || ''} ${r.bookingCode || ''} ${r.movieTitle || ''}`.toLowerCase();
          if (!hay.includes(q)) return false;
        }
        if (sf) {
          const st = String(r.requestStatus || r.workflowStatus || '').toUpperCase();
          if (sf === 'PENDING' && !['PENDING_REVIEW', 'UNDER_VERIFICATION', 'UNDER_REVIEW', 'VERIFIED', 'ESCALATED_TO_ADMIN'].includes(st)) return false;
          if (sf === 'REJECTED' && !['REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE'].includes(st)) return false;
          if (sf === 'APPROVED' && !['APPROVED', 'PARTIALLY_APPROVED', 'AWAITING_PAYOUT_APPROVAL', 'PAYOUT_APPROVED', 'PAYOUT_PROCESSING'].includes(st)) return false;
          if (sf === 'COMPLETED' && !['COMPLETED', 'PAYOUT_SUCCEEDED'].includes(st)) return false;
          if (sf === 'MORE_INFO_REQUIRED' && st !== 'MORE_INFO_REQUIRED') return false;
          if (sf === 'CANCELLED' && st !== 'CANCELLED') return false;
        }
        const datePart = String(r.createdAt || '').slice(0, 10);
        if (fromD && datePart && datePart < fromD) return false;
        if (toD && datePart && datePart > toD) return false;
        return true;
      });
      tbody.replaceChildren();
      if (!filtered.length) {
        const tr = el('tr');
        const td = el('td', 'No matching refund requests found.', 'text-center text-secondary py-4');
        td.colSpan = 8;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      for (const r of filtered) {
        const tr = el('tr');
        const st = describeCustomerRefundStatus(r.workflowStatus, r.requestStatus);
        const detailUrl = `/my-refunds/${encodeURIComponent(r.requestCode)}`;
        const viewBtn = el('a', 'View Details', 'btn btn-sm btn-outline-light');
        viewBtn.href = detailUrl;
        const stTd = el('td');
        stTd.appendChild(el('span', st.label, `badge ${st.cls}`));
        const actTd = el('td', '', 'text-end');
        actTd.appendChild(viewBtn);
        tr.append(
          el('td', r.requestCode || '—', 'fw-bold text-white'),
          el('td', r.bookingCode || '—', 'small text-light'),
          el('td', r.movieTitle || r.cinemaName || '—', 'small text-light'),
          el('td', formatDt(r.createdAt), 'small text-secondary'),
          el('td', formatVnd(r.requestedCashTotal), 'fw-semibold text-warning'),
          stTd,
          el('td', formatDt(r.updatedAt || r.createdAt), 'small text-secondary'),
          actTd
        );
        tbody.appendChild(tr);
      }
    }

    function renderAppealRows() {
      const tbody = get('custAppealTableBody');
      if (!tbody) return;
      tbody.replaceChildren();
      if (!allAppeals.length) {
        const tr = el('tr');
        const td = el('td', 'You have not submitted any appeals.', 'text-center text-secondary py-4');
        td.colSpan = 6;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      for (const a of allAppeals) {
        const tr = el('tr');
        const st = describeAppealStatus(a.status);
        const stTd = el('td');
        stTd.appendChild(el('span', st.label, `badge ${st.cls}`));
        const actGroup = el('div', '', 'd-flex justify-content-end gap-1 flex-wrap');
        const apDetailLink = el('a', 'View Appeal', 'btn btn-sm btn-warning text-dark fw-semibold');
        apDetailLink.href = `/my-refunds/appeals/${encodeURIComponent(a.appealCode || '')}`;
        const origLink = el('a', 'Refund Detail', 'btn btn-sm btn-outline-light');
        origLink.href = `/my-refunds/${encodeURIComponent(a.refundRequestCode || '')}`;
        actGroup.append(apDetailLink, origLink);
        const actTd = el('td', '', 'text-end');
        actTd.appendChild(actGroup);
        tr.append(
          el('td', a.appealCode || '—', 'fw-bold text-white'),
          el('td', a.refundRequestCode || '—', 'small'),
          el('td', a.appealReason || '—', 'small text-light'),
          stTd,
          el('td', formatDt(a.submittedAt), 'small text-secondary'),
          actTd
        );
        tbody.appendChild(tr);
      }
    }

    async function loadNotificationsTab() {
      const box = get('custNotificationList');
      if (!box) return;
      const res = await fetchImpl('/api/notifications?page=0&size=30', { credentials: 'same-origin' });
      if (!res.ok) return;
      const data = await res.json();
      const items = Array.isArray(data) ? data : (data.content || []);
      box.replaceChildren();
      if (!items.length) {
        box.appendChild(el('div', 'You have no notifications yet.', 'text-secondary text-center py-3 small'));
        return;
      }
      for (const n of items) {
        const card = el('div', '', `p-3 rounded border ${n.read ? 'border-secondary border-opacity-25' : 'border-danger'} bg-dark`);
        const top = el('div', '', 'd-flex justify-content-between align-items-center gap-2');
        top.append(el('div', n.title || 'Notification', 'fw-semibold text-white small'), el('span', formatDt(n.createdAt), 'small text-secondary'));
        const msg = el('div', n.message || '', 'small text-light mt-1');
        msg.style.whiteSpace = 'pre-line';
        const actions = el('div', '', 'd-flex gap-2 mt-2');
        if (n.targetUrl) {
          const openBtn = el('a', 'Open Related Request', 'btn btn-sm btn-outline-info');
          openBtn.href = n.targetUrl;
          openBtn.addEventListener('click', async () => {
            if (!n.read && n.id) {
              await fetchImpl(`/api/notifications/${n.id}/read`, { method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin' });
            }
          });
          actions.appendChild(openBtn);
        }
        card.append(top, msg, actions);
        box.appendChild(card);
      }
    }

    async function loadAll() {
      const [rRes, aRes] = await Promise.all([
        fetchImpl('/api/refunds/public/my-refunds', { credentials: 'same-origin' }),
        fetchImpl('/api/refunds/public/my-appeals', { credentials: 'same-origin' }),
      ]);
      if (rRes.ok) allRefunds = await rRes.json();
      if (aRes.ok) allAppeals = await aRes.json();

      const rejected = allRefunds.filter((r) => ['REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE'].includes(String(r.requestStatus || r.workflowStatus || '').toUpperCase())).length;
      const approved = allRefunds.filter((r) => ['APPROVED', 'PARTIALLY_APPROVED', 'AWAITING_PAYOUT_APPROVAL', 'PAYOUT_APPROVED', 'PAYOUT_PROCESSING', 'PAYOUT_SUCCEEDED', 'COMPLETED'].includes(String(r.requestStatus || '').toUpperCase())).length;
      const pending = Math.max(0, allRefunds.length - rejected - approved);
      const openAppeals = allAppeals.filter((a) => ['APPEAL_SUBMITTED', 'APPEAL_UNDER_REVIEW'].includes(String(a.status || '').toUpperCase())).length;

      if (get('sumPending')) get('sumPending').textContent = String(pending);
      if (get('sumRejected')) get('sumRejected').textContent = String(rejected);
      if (get('sumApproved')) get('sumApproved').textContent = String(approved);
      if (get('sumOpenAppeals')) get('sumOpenAppeals').textContent = String(openAppeals);

      renderRefundRows();
      renderAppealRows();
    }

    get('custRefundSearch')?.addEventListener('input', renderRefundRows);
    get('custRefundStatusFilter')?.addEventListener('change', renderRefundRows);
    get('custRefundFromDate')?.addEventListener('change', renderRefundRows);
    get('custRefundToDate')?.addEventListener('change', renderRefundRows);
    get('btnCustReloadRefunds')?.addEventListener('click', loadAll);
    get('btnCustMarkAllRead')?.addEventListener('click', async () => {
      await fetchImpl('/api/notifications/read-all', { method: 'POST', headers: { ...getCsrfHeaders() }, credentials: 'same-origin' });
      loadNotificationsTab();
    });

    const initialTab = main.getAttribute('data-active-tab') || 'refunds';
    switchTab(initialTab);
    loadAll();
    return { loadAll, switchTab, renderRefundRows };
  }

  if (page === 'detail') {
    const code = main.getAttribute('data-request-code') || '';
    if (typeof window !== 'undefined' && new URLSearchParams(window.location.search).get('appealSubmitted') === '1') {
      const b = get('custDetailBanner');
      if (b) {
        b.className = 'alert alert-success small';
        b.textContent = 'Your appeal has been submitted successfully and is awaiting Manager/Admin review.';
      }
    }

    async function loadDetail() {
      const res = await fetchImpl(`/api/refunds/public/my-refunds/${encodeURIComponent(code)}`, { credentials: 'same-origin' });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        const errEl = get('custDetailError');
        if (errEl) {
          errEl.classList.remove('d-none');
          errEl.textContent = err.message || 'Unable to load refund request details.';
        }
        return;
      }
      const d = await res.json();
      const apRes = await fetchImpl(`/api/refunds/public/${encodeURIComponent(d.requestCode)}/appeals`, { credentials: 'same-origin' });
      const appeals = apRes.ok ? await apRes.json() : [];
      const bookingUrl = d.bookingId ? `/booking/detail/${encodeURIComponent(d.bookingId)}` : '/booking/history';

      if (get('btnCustViewBookingTop')) get('btnCustViewBookingTop').href = bookingUrl;
      if (get('btnCustViewBookingInline')) get('btnCustViewBookingInline').href = bookingUrl;

      if (get('custDetailSubtitle')) {
        get('custDetailSubtitle').textContent = `Booking: ${d.bookingCode || '—'} • Cinema: ${d.cinemaName || '—'} • Submitted: ${formatDt(d.createdAt)}`;
      }

      // Section 1: Refund request information
      const sec1 = get('custSec1Body');
      if (sec1) {
        sec1.replaceChildren(
          infoRow('Refund Reference', d.requestCode || '—'),
          infoRow('Request Date', formatDt(d.createdAt)),
          infoRow('Last Updated', formatDt(d.updatedAt || d.createdAt)),
          infoRow('Reason Category', d.reasonCategory || '—'),
          infoRow('Customer Description', d.description || '—')
        );
      }

      // Section 2: Movie, Cinema, showtime, seats & relevant food/combo details
      const sec2 = get('custSec2Body');
      if (sec2) {
        const foodItems = (d.items || []).filter((it) => it.itemKind !== 'TICKET')
          .map((it) => `${it.itemLabel || it.itemKind} (x${it.requestedQuantity})`).join(', ');
        sec2.replaceChildren(
          infoRow('Movie', d.movieTitle || '—'),
          infoRow('Cinema', d.cinemaName || '—'),
          infoRow('Showtime & Room', `${formatDt(d.showtimeStartAt)}${d.roomName ? ' • ' + d.roomName : ''}`),
          infoRow('Seats', Array.isArray(d.seatLabels) && d.seatLabels.length ? d.seatLabels.join(', ') : '—'),
          infoRow('Food / Combo', foodItems || 'None')
        );
      }

      // Section 3: Payment breakdown and voucher allocation
      const itemsBox = get('custDetailItems');
      if (itemsBox) {
        itemsBox.replaceChildren();
        if (d.originalPayment) {
          itemsBox.append(
            infoRow('Payment Method', `${d.originalPayment.paymentMethod || 'PayOS'} (Order ${d.originalPayment.orderCode || d.bookingCode || '—'})`),
            infoRow('Total Paid', formatVnd(d.originalPayment.amount))
          );
        }
        itemsBox.append(
          infoRow('Applied Voucher', d.bookingVoucherCode || 'No voucher applied'),
          infoRow('Order Discount', formatVnd(d.bookingDiscountAmount || 0))
        );
        const listWrap = el('div', '', 'mt-2');
        for (const it of d.items || []) {
          listWrap.appendChild(el('div', `• ${it.itemLabel || it.itemKind} (Qty: ${it.requestedQuantity}) — Gross: ${formatVnd(it.grossUnitPrice)} • Voucher Allocated: ${formatVnd(it.discountAllocatedAmount)} • Net Paid: ${formatVnd(it.netPaidAmount)}`, 'mb-1'));
        }
        itemsBox.appendChild(listWrap);
      }

      // Section 4: Requested and approved amounts
      const sec4 = get('custSec4Body');
      if (sec4) {
        sec4.replaceChildren(
          infoRow('Requested Cash Refund', formatVnd(d.requestedCashTotal)),
          infoRow('Approved Cash Refund', formatVnd(d.approvedCashTotal)),
          infoRow('Restorable Voucher Value', formatVnd(d.approvedVoucherTotal)),
          infoRow('Payout Destination', `${d.toBankName || '—'} • ${d.toAccountNumberMasked || '—'}`)
        );
      }

      // Section 5: Current processing status (independent Refund / Payout / Voucher indicators)
      const st = describeCustomerRefundStatus(d.workflowStatus, d.requestStatus);
      const badgeBox = get('custDetailStatusBadge');
      if (badgeBox) {
        const payStat = String(d.payoutStatus || 'NOT_REQUIRED').toUpperCase();
        const payCls = payStat === 'SUCCEEDED' ? 'bg-success' : (payStat === 'FAILED' || payStat === 'REJECTED' ? 'bg-danger' : 'bg-secondary');
        badgeBox.replaceChildren(
          el('span', st.label, `badge ${st.cls} fs-6 me-2`),
          el('span', `Payout: ${payStat}`, `badge ${payCls} me-2`)
        );
        if (d.voucherStatus && d.voucherStatus !== 'NOT_REQUIRED') {
          badgeBox.appendChild(el('span', `Voucher: ${d.voucherStatus}`, 'badge bg-info text-dark'));
        }
      }
      if (get('custSec5Note')) {
        get('custSec5Note').textContent = `Last updated: ${formatDt(d.updatedAt || d.createdAt)}`;
      }

      // Section 6: Customer-visible rejection or additional-information explanation
      const reqUpper = String(d.requestStatus || '').toUpperCase();
      const wfUpper = String(d.workflowStatus || '').toUpperCase();
      const isRejected = wfUpper === 'REJECTED' || ['REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE'].includes(reqUpper);
      const sec6Wrap = get('custSec6Explanation');
      const rejBox = get('custRejectionBox');
      const sec6Body = get('custSec6ExplanationBody');
      const showSec6 = isRejected || reqUpper === 'MORE_INFO_REQUIRED' || Boolean(d.decisionNote);
      sec6Wrap?.classList.toggle('d-none', !showSec6);
      if (rejBox && isRejected) {
        rejBox.classList.remove('d-none');
        rejBox.replaceChildren(
          el('div', 'Refund Request Rejected', 'fw-bold mb-1'),
          el('div', `Reason: ${d.decisionNote || d.payoutDecisionNote || 'Does not meet refund eligibility criteria.'}`),
          el('div', `Rejected at: ${formatDt(d.rejectedAt || d.reviewedAt)} • Appeal deadline: ${formatDt(d.appealDeadlineAt)} (Asia/Ho_Chi_Minh)`, 'mt-1')
        );
        if (d.appealWindowExpired) {
          rejBox.appendChild(el('div', 'The appeal window has expired for this refund request.', 'fw-semibold text-warning mt-1'));
        }
        if (sec6Body) sec6Body.textContent = '';
      } else if (rejBox) {
        rejBox.classList.add('d-none');
        const staffAsk = (d.communications || []).slice().reverse().find((c) => String(c.senderType || '').toUpperCase() !== 'CUSTOMER');
        if (sec6Body) {
          if (reqUpper === 'MORE_INFO_REQUIRED') {
            sec6Body.textContent = `Additional information requested: ${staffAsk?.message || d.decisionNote || 'Please provide additional details to complete verification.'}`;
          } else {
            sec6Body.textContent = d.decisionNote || '';
          }
        }
      }

      // Section 7: Evidence attachments
      const sec7Wrap = get('custSec7Evidence');
      const sec7 = get('custSec7Body');
      if (sec7) {
        sec7.replaceChildren();
        const urls = [];
        if (d.evidenceUrl) urls.push({ label: 'Initial Evidence', url: d.evidenceUrl });
        for (const c of d.communications || []) {
          if (c.attachmentUrl) urls.push({ label: `Attachment (${formatDt(c.createdAt)})`, url: c.attachmentUrl });
        }
        sec7Wrap?.classList.toggle('d-none', !urls.length);
        if (urls.length) {
          const evFiles = Array.isArray(d.evidenceFiles) && d.evidenceFiles.length
            ? d.evidenceFiles
            : urls.map(u => ({ fileName: u.label, url: u.url, category: 'EVIDENCE', scanStatus: 'CLEAN' }));
          urls.forEach((item, idx) => {
            const prevBtn = el('button', `${item.label} — Preview`, 'btn btn-sm btn-outline-info me-2 mb-2');
            prevBtn.type = 'button';
            prevBtn.addEventListener('click', () => openEvidenceViewerModal({ doc, evidenceList: evFiles, initialIndex: idx }));
            const a = el('a', 'Open File', 'btn btn-sm btn-outline-light me-2 mb-2');
            a.href = item.url;
            a.target = '_blank';
            a.rel = 'noopener noreferrer';
            sec7.appendChild(prevBtn);
            sec7.appendChild(a);
          });
        }
      }

      // Section 8: Refund processing timeline
      const tlBox = get('custDetailTimeline');
      if (tlBox) {
        tlBox.replaceChildren();
        for (const h of d.history || []) {
          tlBox.appendChild(el('div', `• [${formatDt(h.createdAt)}] ${h.action}: ${h.previousStatus || 'NEW'} → ${h.newStatus}${h.note ? ' — ' + h.note : ''}`, 'mb-1'));
        }
      }

      // Section 9: Related appeal information
      const sec9Wrap = get('custSec9Appeal');
      const apBox = get('custDetailAppeals');
      sec9Wrap?.classList.toggle('d-none', !appeals.length && !isRejected);
      if (apBox) {
        apBox.replaceChildren();
        if (!appeals.length) {
          apBox.appendChild(el('div', isRejected
            ? `No appeal submitted yet. Appeal deadline: ${formatDt(d.appealDeadlineAt)}.`
            : 'No appeals submitted for this request.'));
        } else {
          for (const a of appeals) {
            const ast = describeAppealStatus(a.status);
            const card = el('div', '', 'p-2 mb-2 rounded border border-secondary border-opacity-25 bg-black bg-opacity-25');
            const head = el('div', '', 'd-flex justify-content-between align-items-center gap-2 flex-wrap');
            const titleLink = el('a', `${a.appealCode} • ${formatDt(a.submittedAt)}`, 'fw-semibold text-warning text-decoration-none');
            titleLink.href = `/my-refunds/appeals/${encodeURIComponent(a.appealCode || '')}`;
            head.append(titleLink, el('span', ast.label, `badge ${ast.cls}`));
            card.append(head, el('div', `Explanation: ${a.appealReason || '—'}`, 'text-light mt-1'));
            if (a.decisionNote) {
              card.append(el('div', `Resolution note: ${a.decisionNote}`, 'text-info mt-1'));
            }
            const viewAppealLink = el('a', 'View Appeal Detail', 'btn btn-sm btn-outline-warning mt-2');
            viewAppealLink.href = `/my-refunds/appeals/${encodeURIComponent(a.appealCode || '')}`;
            card.appendChild(viewAppealLink);
            apBox.appendChild(card);
          }
        }
      }

      // Primary actions sidebar
      const bankBox = get('custDetailBankInfo');
      if (bankBox) {
        bankBox.textContent = `${d.toBankName || '—'} • ${d.toAccountNumberMasked || '—'} • Holder: ${d.accountHolderName || '—'}`;
      }
      const bankForm = get('custBankConfirmForm');
      if (bankForm) {
        bankForm.classList?.toggle('d-none', !d.bankAccountEditable);
        const bankSel = get('custBankBinSelect');
        if (d.bankAccountEditable && bankSel && bankSel.options && bankSel.options.length <= 1) {
          fetchImpl('/api/refunds/public/banks', { credentials: 'same-origin' })
            .then((r) => (r.ok ? r.json() : []))
            .then((banks) => {
              if (!Array.isArray(banks)) return;
              for (const bk of banks) {
                const opt = el('option', `${bk.bankName || bk.shortName || bk.bin} (${bk.bin})`);
                opt.value = bk.bin || '';
                if (d.toBin && opt.value === d.toBin) opt.selected = true;
                bankSel.appendChild(opt);
              }
            })
            .catch(() => {});
        }
        const holderInput = get('custBankHolderInput');
        if (holderInput && !holderInput.value && d.accountHolderName) {
          holderInput.value = d.accountHolderName;
        }
        bankForm.onsubmit = async (ev) => {
          ev.preventDefault();
          const stBox = get('custBankSaveStatus');
          const bin = (get('custBankBinSelect')?.value || '').trim();
          const acc = (get('custBankAccountInput')?.value || '').trim();
          const confirmAcc = (get('custBankConfirmInput')?.value || '').trim();
          const holder = (get('custBankHolderInput')?.value || '').trim();
          if (!bin || !acc || acc !== confirmAcc || !holder) {
            if (stBox) {
              stBox.className = 'alert alert-danger py-1 px-2 mt-2 small';
              stBox.textContent = !acc || acc !== confirmAcc
                ? 'Account number and confirmation must match.'
                : 'Please enter bank, account number, and holder name.';
            }
            return;
          }
          const saveBtn = get('btnCustBankSave');
          if (saveBtn) saveBtn.disabled = true;
          try {
            const resp = await fetchImpl(`/api/refunds/public/${encodeURIComponent(d.requestCode)}/bank-account`, {
              method: 'PUT',
              headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
              credentials: 'same-origin',
              body: JSON.stringify({
                purchaseEmail: d.purchaseEmail || '',
                toBin: bin,
                toAccountNumber: acc,
                confirmAccountNumber: confirmAcc,
                bankAccountName: holder,
              }),
            });
            const payload = await resp.json().catch(() => ({}));
            if (!resp.ok) {
              if (stBox) {
                stBox.className = 'alert alert-danger py-1 px-2 mt-2 small';
                stBox.textContent = payload.message || 'Unable to update payout bank account.';
              }
              return;
            }
            if (get('custBankAccountInput')) get('custBankAccountInput').value = '';
            if (get('custBankConfirmInput')) get('custBankConfirmInput').value = '';
            if (stBox) {
              stBox.className = 'alert alert-success py-1 px-2 mt-2 small';
              stBox.textContent = 'Payout bank account confirmed successfully.';
            }
            await loadDetail();
          } finally {
            if (saveBtn) saveBtn.disabled = false;
          }
        };
      }

      const actions = getCustomerDetailActions(d, appeals);
      const ctaSlot = get('custPrimaryActionSlot');
      if (ctaSlot) {
        ctaSlot.replaceChildren();
        if (actions.includes('PROVIDE_MORE_INFO')) {
          const infoBtn = el('button', 'Provide Additional Information', 'btn btn-info text-dark fw-semibold');
          infoBtn.type = 'button';
          infoBtn.id = 'btnCustFocusReply';
          infoBtn.addEventListener('click', () => get('custReplyMessage')?.focus());
          ctaSlot.appendChild(infoBtn);
        }
        if (actions.includes('SUBMIT_APPEAL')) {
          const apBtn = el('a', 'Submit Appeal', 'btn btn-warning fw-semibold');
          apBtn.id = 'btnCustSubmitAppeal';
          apBtn.href = `/my-refunds/${encodeURIComponent(d.requestCode)}/appeal`;
          ctaSlot.appendChild(apBtn);
        }
        if (actions.includes('VIEW_APPEAL') && appeals[0]?.appealCode) {
          const vaBtn = el('a', 'View Appeal', 'btn btn-outline-warning');
          vaBtn.id = 'btnCustViewAppeal';
          vaBtn.href = `/my-refunds/appeals/${encodeURIComponent(appeals[0].appealCode)}`;
          ctaSlot.appendChild(vaBtn);
        }
        if (actions.includes('WITHDRAW_REQUEST')) {
          const wdBtn = el('button', 'Withdraw Request', 'btn btn-outline-danger');
          wdBtn.type = 'button';
          wdBtn.id = 'btnCustWithdrawRefund';
          wdBtn.addEventListener('click', async () => {
            const win = typeof window !== 'undefined' ? window : null;
            if (win?.confirm && !win.confirm(`Are you sure you want to withdraw refund request ${d.requestCode}?`)) {
              return;
            }
            wdBtn.disabled = true;
            try {
              const r = await fetchImpl(`/api/refunds/public/my-refunds/${encodeURIComponent(d.requestCode)}/withdraw`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
                credentials: 'same-origin',
                body: JSON.stringify({ reason: 'Customer proactively withdrew request.' }),
              });
              if (r.ok) {
                await loadDetail();
              } else {
                const err = await r.json().catch(() => ({}));
                const b = get('custDetailBanner');
                if (b) {
                  b.className = 'alert alert-danger small';
                  b.textContent = err.message || 'Unable to withdraw refund request.';
                }
              }
            } finally {
              wdBtn.disabled = false;
            }
          });
          ctaSlot.appendChild(wdBtn);
        }
        const vbBtn = el('a', 'View Booking', 'btn btn-outline-light');
        vbBtn.id = 'btnCustViewBookingSide';
        vbBtn.href = bookingUrl;
        ctaSlot.appendChild(vbBtn);
      }

      const commsBox = get('custDetailComms');
      if (commsBox) {
        commsBox.replaceChildren();
        if (!(d.communications || []).length) {
          commsBox.textContent = 'No messages yet.';
        } else {
          for (const c of d.communications) {
            commsBox.appendChild(el('div', `[${formatDt(c.createdAt)}] ${c.senderName || c.senderType}: ${c.message}`, 'mb-2 text-light'));
          }
        }
      }

      const replyForm = get('custReplyForm');
      if (replyForm) {
        replyForm.classList.toggle('d-none', reqUpper !== 'MORE_INFO_REQUIRED');
        const uploadInput = get('custReplyEvidenceFile');
        if (uploadInput && !uploadInput.dataset.bound) {
          uploadInput.dataset.bound = '1';
          uploadInput.addEventListener('change', async () => {
            const file = uploadInput.files?.[0];
            const stBox = get('custReplyUploadStatus');
            if (!file) return;
            const fd = new FormData();
            fd.append('file', file);
            if (stBox) stBox.textContent = 'Uploading evidence...';
            const upRes = await fetchImpl('/api/refunds/public/evidence-upload', {
              method: 'POST',
              headers: { ...getCsrfHeaders() },
              credentials: 'same-origin',
              body: fd,
            });
            const upData = await upRes.json().catch(() => ({}));
            if (!upRes.ok) {
              if (stBox) { stBox.className = 'small text-danger mb-2'; stBox.textContent = upData.message || 'File upload failed.'; }
              return;
            }
            if (get('custReplyEvidenceUrl')) get('custReplyEvidenceUrl').value = upData.url || '';
            if (stBox) { stBox.className = 'small text-success mb-2'; stBox.textContent = 'Evidence uploaded successfully.'; }
          });
        }
        if (reqUpper === 'MORE_INFO_REQUIRED') {
          replyForm.onsubmit = async (ev) => {
            ev.preventDefault();
            const msg = (get('custReplyMessage')?.value || '').trim();
            if (!msg) return;
            const btn = get('btnCustReplySubmit');
            if (btn) btn.disabled = true;
            try {
              const r = await fetchImpl(`/api/refunds/public/${encodeURIComponent(d.requestCode)}/respond`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
                credentials: 'same-origin',
                body: JSON.stringify({
                  purchaseEmail: d.purchaseEmail,
                  message: msg,
                  evidenceUrl: (get('custReplyEvidenceUrl')?.value || '').trim() || null,
                }),
              });
              if (r.ok) {
                if (get('custReplyMessage')) get('custReplyMessage').value = '';
                if (get('custReplyEvidenceUrl')) get('custReplyEvidenceUrl').value = '';
                await loadDetail();
              }
            } finally {
              if (btn) btn.disabled = false;
            }
          };
        }
      }
    }

    loadDetail();
    return { loadDetail };
  }

  if (page === 'appeal') {
    const code = main.getAttribute('data-request-code') || '';
    let refundData = null;

    async function loadForAppeal() {
      const res = await fetchImpl(`/api/refunds/public/my-refunds/${encodeURIComponent(code)}`, { credentials: 'same-origin' });
      const sum = get('appealOriginalSummary');
      if (!res.ok) {
        if (sum) sum.textContent = 'Refund request not found or access denied.';
        if (get('btnDedicatedAppealSubmit')) get('btnDedicatedAppealSubmit').disabled = true;
        return;
      }
      refundData = await res.json();
      if (sum) {
        sum.replaceChildren(
          el('div', `Refund Request: ${refundData.requestCode} (Order ${refundData.bookingCode || '—'})`, 'fw-bold'),
          el('div', `Original Rejection Reason: ${refundData.decisionNote || refundData.payoutDecisionNote || 'Does not meet refund eligibility criteria.'}`),
          el('div', `Appeal Deadline: ${formatDt(refundData.appealDeadlineAt)} (Asia/Ho_Chi_Minh)`)
        );
      }
      if (!refundData.appealEligible) {
        const alertEl = get('appealPageAlert');
        if (alertEl) {
          alertEl.className = 'alert alert-warning small';
          alertEl.textContent = refundData.appealWindowExpired
            ? 'The appeal deadline for this refund request has expired.'
            : 'This refund request is not currently eligible for an appeal.';
        }
        if (get('btnDedicatedAppealSubmit')) get('btnDedicatedAppealSubmit').disabled = true;
      }
    }

    get('dedicatedAppealFile')?.addEventListener('change', async () => {
      const file = get('dedicatedAppealFile')?.files?.[0];
      const st = get('dedicatedAppealUploadStatus');
      if (!file) return;
      const fd = new FormData();
      fd.append('file', file);
      if (refundData?.id) fd.append('refundRequestId', String(refundData.id));
      if (st) st.textContent = 'Uploading evidence file...';
      const r = await fetchImpl('/api/refunds/evidence/upload', {
        method: 'POST',
        headers: { ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: fd,
      });
      const data = await r.json().catch(() => ({}));
      if (!r.ok) {
        if (st) { st.className = 'small text-danger mt-1'; st.textContent = data.message || 'Evidence upload failed.'; }
        return;
      }
      if (get('dedicatedAppealEvidenceUrl')) get('dedicatedAppealEvidenceUrl').value = data.url || '';
      if (st) { st.className = 'small text-success mt-1'; st.textContent = 'Evidence uploaded securely.'; }
    });

    get('dedicatedAppealForm')?.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const reason = (get('dedicatedAppealReason')?.value || '').trim();
      const alertEl = get('appealPageAlert');
      if (!reason) {
        if (alertEl) { alertEl.className = 'alert alert-danger small'; alertEl.textContent = 'Please enter your appeal explanation.'; }
        return;
      }
      const btn = get('btnDedicatedAppealSubmit');
      if (btn) btn.disabled = true;
      try {
        const r = await fetchImpl(`/api/refunds/public/${encodeURIComponent(code)}/appeals`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
          credentials: 'same-origin',
          body: JSON.stringify({
            purchaseEmail: refundData?.purchaseEmail || '',
            appealReason: reason,
            evidenceUrl: (get('dedicatedAppealEvidenceUrl')?.value || '').trim() || null,
          }),
        });
        const data = await r.json().catch(() => ({}));
        if (!r.ok) {
          if (alertEl) { alertEl.className = 'alert alert-danger small'; alertEl.textContent = data.message || 'Unable to submit appeal.'; }
          return;
        }
        if (typeof window !== 'undefined' && window.location) {
          window.location.href = `/my-refunds/${encodeURIComponent(code)}?appealSubmitted=1`;
        }
      } finally {
        if (btn) btn.disabled = false;
      }
    });

    loadForAppeal();
    return { loadForAppeal };
  }

  if (page === 'appeal-detail') {
    const appealCode = main.getAttribute('data-appeal-code') || '';

    async function loadAppealDetail() {
      const res = await fetchImpl(`/api/refunds/public/my-appeals/${encodeURIComponent(appealCode)}`, { credentials: 'same-origin' });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        const errEl = get('custAppealDetailError');
        if (errEl) {
          errEl.classList.remove('d-none');
          errEl.textContent = err.message || 'Unable to load appeal details.';
        }
        return;
      }
      const a = await res.json();
      const ast = describeAppealStatus(a.status);
      if (get('custAppealDetailTitle')) get('custAppealDetailTitle').textContent = `Appeal ${a.appealCode || appealCode}`;
      if (get('custAppealDetailSubtitle')) get('custAppealDetailSubtitle').textContent = `Submitted: ${formatDt(a.submittedAt)} • Refund Request: ${a.refundRequestCode || '—'}`;
      if (get('btnCustBackToRefund')) get('btnCustBackToRefund').href = `/my-refunds/${encodeURIComponent(a.refundRequestCode || '')}`;
      const badge = get('custAppealStatusBadge');
      if (badge) {
        badge.className = `badge ${ast.cls}`;
        badge.textContent = ast.label;
      }
      const origSum = get('custAppealOrigSummary');
      if (origSum) {
        origSum.replaceChildren(
          infoRow('Original Refund Reference', a.refundRequestCode || '—'),
          infoRow('Movie / Cinema', `${a.movieTitle || '—'} • ${a.cinemaName || '—'}`),
          infoRow('Requested Cash Amount', formatVnd(a.requestedCashAmount || 0))
        );
      }
      const origRej = get('custAppealOrigRejection');
      if (origRej) {
        origRej.replaceChildren(
          infoRow('Original Rejection Reason', a.originalRejectionReason || '—'),
          infoRow('Rejected Date', formatDt(a.rejectedAt)),
          infoRow('Appeal Deadline', formatDt(a.appealDeadlineAt))
        );
      }
      const reasonBox = get('custAppealReasonBox');
      if (reasonBox) reasonBox.textContent = a.appealReason || '—';
      const evBox = get('custAppealEvidenceBox');
      if (evBox) {
        evBox.replaceChildren();
        if (a.evidenceUrl) {
          const link = el('a', 'Open Submitted Evidence', 'btn btn-sm btn-outline-light');
          link.href = a.evidenceUrl;
          link.target = '_blank';
          link.rel = 'noopener noreferrer';
          evBox.appendChild(link);
        } else {
          evBox.textContent = 'No evidence file attached.';
        }
      }
      const decBox = get('custAppealDecisionBox');
      if (decBox) {
        decBox.replaceChildren(
          infoRow('Outcome', ast.label),
          infoRow('Customer Decision Note', a.decisionNote || 'Pending review'),
          infoRow('Reviewed At', formatDt(a.reviewedAt))
        );
      }
      const tlBox = get('custAppealTimeline');
      if (tlBox) {
        tlBox.replaceChildren();
        for (const h of a.history || []) {
          tlBox.appendChild(el('div', `• [${formatDt(h.createdAt)}] ${h.action}: ${h.previousStatus || 'NEW'} → ${h.newStatus}${h.note ? ' — ' + h.note : ''}`, 'mb-1'));
        }
      }
    }

    loadAppealDetail();
    return { loadAppealDetail };
  }

  return null;
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', () => initCustomerRefundsApp(document));
}
