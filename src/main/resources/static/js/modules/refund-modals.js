// BOX Cinema — Reusable Accessible Modal System for Refund Management
// Strictly DOM APIs only (createElement / textContent / replaceChildren) — no unsafe DOM string sinks.

export function fmtVnd(val) {
  const n = Number(val || 0);
  if (!Number.isFinite(n)) return '0 VND';
  return Math.round(n).toLocaleString('en-US') + ' VND';
}

export function fmtDate(val) {
  if (!val) return '—';
  const s = String(val);
  return s.length >= 16 ? s.slice(0, 19).replace('T', ' ') : s;
}

export function statusTone(status) {
  const s = String(status || '').toUpperCase();
  if (['COMPLETED', 'PAYOUT_SUCCEEDED', 'SUCCEEDED', 'SUCCESS', 'SENT', 'CLEAN', 'VERIFIED', 'APPROVED', 'ISSUED', 'ACTIVE', 'ON_TIME', 'RESOLVED', 'DELIVERED', 'USED'].some(k => s.includes(k))) {
    return 'rfd-badge-success';
  }
  if (['FAILED', 'REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE', 'PAYOUT_BLOCKED', 'BLOCKED', 'OVERDUE', 'QUARANTINED', 'UNAVAILABLE'].some(k => s.includes(k))) {
    return 'rfd-badge-danger';
  }
  if (['PENDING', 'PROCESSING', 'UNKNOWN', 'MORE_INFO', 'AWAITING', 'RETRY', 'DUE_SOON', 'UNDER_VERIFICATION', 'UNDER_REVIEW', 'PREPARING'].some(k => s.includes(k))) {
    return 'rfd-badge-warning';
  }
  if (['EXCEPTION', 'PARTIAL', 'APPEAL', 'NOTIFIED', 'PREPARED', 'VALID', 'BANK_PAYOUT'].some(k => s.includes(k))) {
    return 'rfd-badge-info';
  }
  return 'rfd-badge-neutral';
}

export function makeBadge(doc, text, statusKey = text) {
  const span = doc.createElement('span');
  span.className = `rfd-badge ${statusTone(statusKey)}`;
  span.textContent = text || '—';
  return span;
}

function el(doc, tag, text = '', cls = '') {
  const node = doc.createElement(tag);
  if (cls) node.className = cls;
  if (text !== undefined && text !== null && text !== '') node.textContent = String(text);
  return node;
}

function kvRow(doc, label, value, valueCls = 'text-light fw-semibold text-end') {
  const row = el(doc, 'div', '', 'rfd-kv-row');
  row.append(el(doc, 'span', label, 'text-secondary'), el(doc, 'span', value ?? '—', valueCls));
  return row;
}

export function createModalController(doc = globalThis.document, { id = 'rfdDynamicModal', size = 'md', title = '', subtitle = '' } = {}) {
  if (!doc || !doc.body) return null;
  let existing = doc.getElementById(id);
  if (existing) existing.remove();

  const backdrop = doc.createElement('div');
  backdrop.id = id;
  backdrop.className = 'rfd-modal-backdrop';
  backdrop.setAttribute('role', 'dialog');
  backdrop.setAttribute('aria-modal', 'true');

  const sizeCls = size === 'sm' ? 'rfd-modal-sm' : (size === 'lg' ? 'rfd-modal-lg' : '');
  const shell = el(doc, 'div', '', `rfd-modal-shell ${sizeCls}`.trim());

  const header = el(doc, 'div', '', 'rfd-modal-header');
  const titleWrap = el(doc, 'div');
  const titleEl = el(doc, 'h5', title, 'text-white fw-bold mb-1');
  const subtitleEl = el(doc, 'div', subtitle, 'small text-secondary');
  titleWrap.append(titleEl);
  if (subtitle) titleWrap.append(subtitleEl);

  const closeBtn = el(doc, 'button', 'Close', 'btn btn-sm btn-outline-secondary');
  closeBtn.type = 'button';
  closeBtn.setAttribute('aria-label', 'Close modal');
  header.append(titleWrap, closeBtn);

  const body = el(doc, 'div', '', 'rfd-modal-body');
  const alertBox = el(doc, 'div', '', 'alert py-2 small d-none mb-3');
  const contentBox = el(doc, 'div');
  body.append(alertBox, contentBox);

  const footer = el(doc, 'div', '', 'rfd-modal-footer');
  shell.append(header, body, footer);
  backdrop.append(shell);
  doc.body.append(backdrop);

  const onKeyDown = (ev) => {
    if (ev && ev.key === 'Escape') close();
  };
  doc.addEventListener?.('keydown', onKeyDown);

  function close() {
    doc.removeEventListener?.('keydown', onKeyDown);
    backdrop.remove();
  }

  closeBtn.addEventListener('click', close);
  backdrop.addEventListener('click', (ev) => {
    if (ev && ev.target === backdrop) close();
  });

  function setLoading(msg = 'Loading data...') {
    alertBox.className = 'alert py-2 small d-none mb-3';
    alertBox.textContent = '';
    contentBox.replaceChildren(el(doc, 'div', msg, 'text-secondary text-center py-4 small'));
  }

  function setError(msg) {
    alertBox.className = 'alert alert-danger py-2 small mb-3';
    alertBox.textContent = msg || 'Operation failed.';
  }

  function setSuccess(msg) {
    alertBox.className = 'alert alert-success py-2 small mb-3';
    alertBox.textContent = msg || 'Completed.';
  }

  function setFooterButtons(buttons = []) {
    footer.replaceChildren();
    if (!buttons.length) {
      const btn = el(doc, 'button', 'Close', 'btn btn-sm btn-outline-secondary');
      btn.type = 'button';
      btn.addEventListener('click', close);
      footer.append(btn);
      return;
    }
    buttons.forEach(b => footer.append(b));
  }

  setFooterButtons();
  return { backdrop, shell, body, contentBox, footer, setLoading, setError, setSuccess, setFooterButtons, close };
}

// 6.1 Customer Profile Modal
export async function openCustomerProfileModal({ doc = globalThis.document, apiBase, refundId, fetchImpl = globalThis.fetch }) {
  const modal = createModalController(doc, {
    id: 'rfdCustomerProfileModal',
    size: 'lg',
    title: 'Customer Profile & History',
    subtitle: 'Authorized cinema-scoped customer context'
  });
  if (!modal) return null;
  modal.setLoading('Loading customer profile...');
  try {
    const res = await fetchImpl(`${apiBase}/refunds/${refundId}/customer-profile`, { credentials: 'same-origin' });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      modal.setError(data.message || 'Unable to load customer profile.');
      modal.contentBox.replaceChildren();
      return modal;
    }

    const headerCard = el(doc, 'div', '', 'rfd-subcard mb-3 d-flex align-items-center justify-content-between flex-wrap gap-3');
    const idWrap = el(doc, 'div', '', 'd-flex align-items-center gap-3');
    const initial = String(data.fullName || data.email || 'C').trim().charAt(0).toUpperCase();
    const avatar = el(doc, 'div', initial, 'rounded-circle bg-danger text-white fw-bold d-flex align-items-center justify-content-center');
    avatar.style.width = '44px';
    avatar.style.height = '44px';
    const meta = el(doc, 'div');
    meta.append(
      el(doc, 'div', `${data.fullName || 'Guest Customer'}${data.customerUserId ? ' (ID #' + data.customerUserId + ')' : ''}`, 'text-white fw-bold'),
      el(doc, 'div', `${data.email || '—'} • ${data.phone || 'No phone'}`, 'small text-secondary')
    );
    idWrap.append(avatar, meta);
    headerCard.append(idWrap, makeBadge(doc, data.accountStatus || 'GUEST', data.accountStatus || 'NEUTRAL'));

    const statsGrid = el(doc, 'div', '', 'rfd-kpi-grid mb-3');
    const kpi = (label, value, cls = 'text-white') => {
      const c = el(doc, 'div', '', 'rfd-kpi');
      c.append(el(doc, 'div', label, 'rfd-kpi-label'), el(doc, 'div', String(value ?? 0), `rfd-kpi-value ${cls}`));
      return c;
    };
    statsGrid.append(
      kpi('Bookings', data.bookingCount || 0),
      kpi('Refund Requests', data.refundCount || 0, 'text-info'),
      kpi('Completed Refunds', data.completedRefundCount || 0, 'text-success'),
      kpi('Appeals', data.appealCount || 0, 'text-warning')
    );

    const refBox = el(doc, 'div', '', 'rfd-subcard mb-3');
    refBox.append(el(doc, 'div', 'Related Refund History', 'rfd-subcard-title'));
    const refunds = Array.isArray(data.relatedRefunds) ? data.relatedRefunds : [];
    if (!refunds.length) {
      refBox.append(el(doc, 'div', 'No refund requests found in authorized scope.', 'small text-secondary'));
    } else {
      const tblWrap = el(doc, 'div', '', 'table-responsive');
      const tbl = el(doc, 'table', '', 'table table-dark rfd-table table-sm mb-0');
      const thead = el(doc, 'thead');
      const hr = el(doc, 'tr');
      ['Refund Code', 'Booking', 'Cinema', 'Requested', 'Approved', 'Status', 'Date'].forEach(h => hr.append(el(doc, 'th', h)));
      thead.append(hr);
      const tbody = el(doc, 'tbody');
      refunds.forEach(r => {
        const tr = el(doc, 'tr');
        const link = el(doc, 'a', r.requestCode, 'text-info fw-semibold text-decoration-none');
        link.href = `${apiBase.includes('/admin') ? '/admin' : '/manager'}/refunds/${r.id}`;
        const c1 = el(doc, 'td');
        c1.append(link);
        const c6 = el(doc, 'td');
        c6.append(makeBadge(doc, r.requestStatus, r.requestStatus));
        tr.append(
          c1,
          el(doc, 'td', r.bookingCode || '—', 'small'),
          el(doc, 'td', r.cinemaName || '—', 'small'),
          el(doc, 'td', fmtVnd(r.requestedCashTotal), 'small'),
          el(doc, 'td', fmtVnd(r.approvedCashTotal), 'small text-warning'),
          c6,
          el(doc, 'td', fmtDate(r.createdAt), 'small text-secondary')
        );
        tbody.append(tr);
      });
      tbl.append(thead, tbody);
      tblWrap.append(tbl);
      refBox.append(tblWrap);
    }

    const apBox = el(doc, 'div', '', 'rfd-subcard');
    apBox.append(el(doc, 'div', 'Appeal History', 'rfd-subcard-title'));
    const appeals = Array.isArray(data.appeals) ? data.appeals : [];
    if (!appeals.length) {
      apBox.append(el(doc, 'div', 'No appeals submitted.', 'small text-secondary'));
    } else {
      appeals.forEach(a => {
        const row = el(doc, 'div', '', 'py-2 border-bottom border-secondary border-opacity-25 small');
        const top = el(doc, 'div', '', 'd-flex justify-content-between align-items-center gap-2');
        top.append(el(doc, 'span', `${a.appealCode} (${a.refundRequestCode || '—'})`, 'text-white fw-semibold'), makeBadge(doc, a.status, a.status));
        row.append(top, el(doc, 'div', a.appealReason || '—', 'text-secondary mt-1'));
        apBox.append(row);
      });
    }

    modal.contentBox.replaceChildren(headerCard, statsGrid, refBox, apBox);
  } catch (err) {
    modal.setError(err?.message || 'Error loading customer profile.');
  }
  return modal;
}

// 6.2 Booking Details Modal
export async function openBookingDetailsModal({ doc = globalThis.document, apiBase, refundId, fetchImpl = globalThis.fetch }) {
  const modal = createModalController(doc, {
    id: 'rfdBookingDetailsModal',
    size: 'lg',
    title: 'Booking & Fulfillment Details',
    subtitle: 'Seats, tickets, F&B items, combo components, and settled payment'
  });
  if (!modal) return null;
  modal.setLoading('Loading booking details...');
  try {
    const res = await fetchImpl(`${apiBase}/refunds/${refundId}/booking-details`, { credentials: 'same-origin' });
    const d = await res.json().catch(() => ({}));
    if (!res.ok) {
      modal.setError(d.message || 'Unable to load booking details.');
      modal.contentBox.replaceChildren();
      return modal;
    }

    const topGrid = el(doc, 'div', '', 'rfd-detail-grid mb-3');
    const summaryCard = el(doc, 'div', '', 'rfd-subcard');
    summaryCard.append(
      el(doc, 'div', 'Showtime & Seats', 'rfd-subcard-title'),
      kvRow(doc, 'Booking Code', d.bookingCode),
      kvRow(doc, 'Status / Channel', `${d.bookingStatus || '—'} (${d.bookingChannel || 'ONLINE'})`),
      kvRow(doc, 'Movie', d.movieTitle || '—'),
      kvRow(doc, 'Cinema & Room', `${d.cinemaName || '—'} • ${d.roomName || '—'}`),
      kvRow(doc, 'Showtime', fmtDate(d.showtimeStartAt)),
      kvRow(doc, 'Seats', Array.isArray(d.seats) && d.seats.length ? d.seats.join(', ') : '—')
    );

    const payCard = el(doc, 'div', '', 'rfd-subcard');
    payCard.append(
      el(doc, 'div', 'Payment & Voucher', 'rfd-subcard-title'),
      kvRow(doc, 'Ticket Subtotal', fmtVnd(d.ticketSubtotal)),
      kvRow(doc, 'F&B Subtotal', fmtVnd(d.foodSubtotal)),
      kvRow(doc, 'Service Fee', fmtVnd(d.serviceFee)),
      kvRow(doc, 'Voucher / Discount', `${d.voucherCode || 'None'} (${fmtVnd(d.discountAmount)})`),
      kvRow(doc, 'Booking Total', fmtVnd(d.totalAmount), 'text-warning fw-bold text-end'),
      kvRow(doc, 'Settled Payment', d.payment ? `${fmtVnd(d.payment.amount)} (${d.payment.paymentMethod || 'PayOS'} • ${d.payment.paymentStatus})` : 'No PAID payment')
    );
    topGrid.append(summaryCard, payCard);

    const ticketCard = el(doc, 'div', '', 'rfd-subcard mb-3');
    ticketCard.append(el(doc, 'div', 'Tickets & Check-In', 'rfd-subcard-title'));
    const tickets = Array.isArray(d.tickets) ? d.tickets : [];
    if (!tickets.length) {
      ticketCard.append(el(doc, 'div', 'No tickets on this booking.', 'small text-secondary'));
    } else {
      tickets.forEach(t => {
        const r = el(doc, 'div', '', 'd-flex justify-content-between align-items-center flex-wrap gap-2 py-1 border-bottom border-secondary border-opacity-25 small');
        const left = el(doc, 'span', `${t.ticketCode} • Net: ${fmtVnd(t.netPaidAmount)} (Gross: ${fmtVnd(t.grossPrice)}, Discount: ${fmtVnd(t.discountAllocated)})`, 'text-light');
        const right = el(doc, 'div', '', 'd-flex gap-1');
        right.append(
          makeBadge(doc, t.checkedInAt ? 'CHECKED-IN' : (t.ticketStatus || 'VALID'), t.checkedInAt ? 'USED' : t.ticketStatus),
          makeBadge(doc, `Refund: ${t.refundStatus || 'NONE'}`, t.refundStatus || 'NEUTRAL')
        );
        r.append(left, right);
        ticketCard.append(r);
      });
    }

    const fnbCard = el(doc, 'div', '', 'rfd-subcard');
    fnbCard.append(el(doc, 'div', 'Food, Beverage & Combo Fulfillment', 'rfd-subcard-title'));
    const fnbItems = Array.isArray(d.fnbItems) ? d.fnbItems : [];
    if (!fnbItems.length) {
      fnbCard.append(el(doc, 'div', 'No food or combo items on this booking.', 'small text-secondary'));
    } else {
      fnbItems.forEach(f => {
        const itemWrap = el(doc, 'div', '', 'py-2 border-bottom border-secondary border-opacity-25 small');
        const row = el(doc, 'div', '', 'd-flex justify-content-between align-items-center flex-wrap gap-2');
        row.append(
          el(doc, 'span', `${f.productName}${f.variantName ? ' (' + f.variantName + ')' : ''} ×${f.quantity} — Net: ${fmtVnd(f.netPaidAmount)}`, 'text-white fw-semibold'),
          makeBadge(doc, `${f.deliveryStatus} (Delivered ${f.deliveredQuantity}/${f.quantity}, Refunded ${f.refundedQuantity})`, f.deliveryStatus)
        );
        itemWrap.append(row);
        if (Array.isArray(f.components) && f.components.length) {
          const det = doc.createElement('details');
          det.className = 'mt-1 ms-2';
          const sum = el(doc, 'summary', `View ${f.components.length} combo components`, 'small text-info');
          det.append(sum);
          f.components.forEach(c => {
            const cRow = el(doc, 'div', '', 'd-flex justify-content-between gap-2 py-1 text-secondary');
            cRow.append(
              el(doc, 'span', `• ${c.componentName} ×${c.totalQuantity} — Net: ${fmtVnd(c.netPaidAmount)} (Discount: ${fmtVnd(c.discountAllocated)})`),
              makeBadge(doc, c.deliveryStatus, c.deliveryStatus)
            );
            det.append(cRow);
          });
          itemWrap.append(det);
        }
        fnbCard.append(itemWrap);
      });
    }

    modal.contentBox.replaceChildren(topGrid, ticketCard, fnbCard);
  } catch (err) {
    modal.setError(err?.message || 'Error loading booking details.');
  }
  return modal;
}

// 6.3 Financial Breakdown Modal
export function openFinancialBreakdownModal({ doc = globalThis.document, detail }) {
  const modal = createModalController(doc, {
    id: 'rfdFinancialBreakdownModal',
    size: 'lg',
    title: `Financial Breakdown — ${detail?.requestCode || ''}`,
    subtitle: 'Exact traceable calculation across settlement, voucher allocation, prior refunds, reservations, and payout fee'
  });
  if (!modal) return null;

  const summary = el(doc, 'div', '', 'rfd-subcard mb-3');
  summary.append(
    el(doc, 'div', 'Booking-Level Reconciliation Ledger', 'rfd-subcard-title'),
    kvRow(doc, 'Original Payment (Order)', detail.originalPayment ? `${fmtVnd(detail.originalPayment.amount)} (Order ${detail.originalPayment.orderCode || '—'})` : '—'),
    kvRow(doc, 'Effective Settled Refund Cap (excl. service fee)', fmtVnd(detail.originalSettledAmountVnd ?? detail.originalPayment?.amount ?? 0)),
    kvRow(doc, 'Booking Voucher & Discount', `${detail.bookingVoucherCode || 'None'} (${fmtVnd(detail.bookingDiscountAmount || 0)})`),
    kvRow(doc, 'Previously Settled Refunds (Other Requests)', fmtVnd(detail.previouslyRefundedCashVnd || 0), 'text-info fw-semibold text-end'),
    kvRow(doc, 'Active Reservations (Other Requests)', fmtVnd(detail.activeReservationsCashVnd || 0), 'text-warning fw-semibold text-end'),
    kvRow(doc, 'Available Cap Before This Request', fmtVnd(detail.remainingRefundableBeforeCurrentVnd ?? 0), 'text-light fw-semibold text-end'),
    kvRow(doc, 'Requested Cash Total', fmtVnd(detail.requestedCashTotal || 0)),
    kvRow(doc, 'Approved Cash Total (Current Request)', fmtVnd(detail.approvedCashTotal || 0), 'text-warning fw-bold text-end'),
    kvRow(doc, 'Restored Voucher Value (Non-Cash)', fmtVnd(detail.approvedVoucherTotal || 0), 'text-info fw-semibold text-end'),
    kvRow(doc, 'Remaining Booking Refundable After This Request', fmtVnd(detail.remainingRefundableAfterCurrentVnd ?? detail.maxRefundableCashVnd ?? 0), 'text-success fw-bold text-end'),
    kvRow(doc, 'PayOS Transfer Fee / Policy', `${fmtVnd(detail.feeAmountVnd || 0)} (${detail.feeAssessmentStatus || 'SENDER_PAYS'})`),
    kvRow(doc, 'Net Recipient Payout (100%)', fmtVnd(detail.netRecipientVnd ?? detail.currentPayoutAmountVnd ?? detail.approvedCashTotal ?? 0), 'text-success fw-bold text-end')
  );

  const tblCard = el(doc, 'div', '', 'rfd-subcard');
  tblCard.append(el(doc, 'div', 'Per-Item Financial Allocation', 'rfd-subcard-title'));
  const wrap = el(doc, 'div', '', 'table-responsive');
  const tbl = el(doc, 'table', '', 'table table-dark rfd-table table-sm mb-0');
  const thead = el(doc, 'thead');
  const hr = el(doc, 'tr');
  ['Item', 'Gross Price', 'Voucher Alloc.', 'Net Paid', 'Prev. Refunded', 'Active Reserved', 'Approved Cash', 'Remaining Cap', 'Voucher Rest.'].forEach(h => hr.append(el(doc, 'th', h)));
  thead.append(hr);
  const tbody = el(doc, 'tbody');
  (detail.items || []).forEach(it => {
    const tr = el(doc, 'tr');
    tr.append(
      el(doc, 'td', `${it.itemLabel || it.itemKind} (${it.approvedQuantity || it.requestedQuantity}/${it.purchasedQuantity})`, 'small fw-semibold text-white'),
      el(doc, 'td', fmtVnd(it.grossUnitPrice), 'small'),
      el(doc, 'td', fmtVnd(it.discountAllocatedAmount), 'small'),
      el(doc, 'td', fmtVnd(it.netPaidAmount), 'small text-info'),
      el(doc, 'td', fmtVnd(it.previouslyRefundedCashAmount || 0), 'small'),
      el(doc, 'td', fmtVnd(it.activeReservedCashAmount || 0), 'small'),
      el(doc, 'td', fmtVnd(it.approvedCashAmount || 0), 'small text-warning fw-semibold'),
      el(doc, 'td', fmtVnd(it.remainingRefundableCashAmount ?? 0), 'small text-success'),
      el(doc, 'td', fmtVnd(it.approvedVoucherAmount || 0), 'small text-info')
    );
    tbody.append(tr);
  });
  tbl.append(thead, tbody);
  wrap.append(tbl);
  tblCard.append(wrap);

  modal.contentBox.replaceChildren(summary, tblCard);
  return modal;
}

// 6.4 Evidence Viewer Modal (Images & PDF)
export function openEvidenceViewerModal({ doc = globalThis.document, evidenceList = [], initialIndex = 0 }) {
  const modal = createModalController(doc, {
    id: 'rfdEvidenceViewerModal',
    size: 'lg',
    title: 'Evidence Viewer',
    subtitle: 'Authorized secure evidence preview and verification metadata'
  });
  if (!modal) return null;
  if (!evidenceList.length) {
    modal.contentBox.replaceChildren(el(doc, 'div', 'No evidence files attached.', 'text-secondary text-center py-4 small'));
    return modal;
  }

  let idx = Math.max(0, Math.min(initialIndex, evidenceList.length - 1));
  function renderItem() {
    const ev = evidenceList[idx];
    const url = ev.url || '';
    const isPdf = String(ev.contentType || '').toLowerCase().includes('pdf') || url.toLowerCase().endsWith('.pdf');

    const previewWrap = el(doc, 'div', '', 'rfd-subcard mb-3 text-center');
    if (isPdf) {
      const iframe = doc.createElement('iframe');
      iframe.src = url;
      iframe.title = ev.fileName || 'PDF Evidence';
      iframe.className = 'w-100 rounded border border-secondary';
      iframe.style.height = '440px';
      previewWrap.append(iframe);
    } else {
      const img = doc.createElement('img');
      img.src = url;
      img.alt = ev.fileName || 'Evidence Image';
      img.className = 'img-fluid rounded border border-secondary';
      img.style.maxHeight = '440px';
      img.addEventListener('error', () => {
        previewWrap.replaceChildren(el(doc, 'div', 'Preview unavailable — use Open / Download link below.', 'small text-warning py-4'));
      });
      previewWrap.append(img);
    }

    const metaCard = el(doc, 'div', '', 'rfd-subcard');
    metaCard.append(
      el(doc, 'div', 'File Metadata', 'rfd-subcard-title'),
      kvRow(doc, 'File Name', ev.fileName || '—'),
      kvRow(doc, 'Content Type', ev.contentType || '—'),
      kvRow(doc, 'File Size', ev.fileSizeBytes ? `${Math.round(ev.fileSizeBytes / 1024)} KB` : '—'),
      kvRow(doc, 'Category', ev.category || 'REFUND_EVIDENCE'),
      kvRow(doc, 'Uploaded By', ev.uploadedByEmail || 'Authorized User'),
      kvRow(doc, 'Upload Time', fmtDate(ev.uploadedAt)),
      kvRow(doc, 'Verification / Scan', ev.scanStatus || 'CLEAN')
    );

    modal.contentBox.replaceChildren(previewWrap, metaCard);

    const btns = [];
    if (evidenceList.length > 1) {
      const prevBtn = el(doc, 'button', 'Previous', 'btn btn-sm btn-outline-light');
      prevBtn.type = 'button';
      prevBtn.disabled = idx === 0;
      prevBtn.addEventListener('click', () => { idx--; renderItem(); });
      const nextBtn = el(doc, 'button', 'Next', 'btn btn-sm btn-outline-light');
      nextBtn.type = 'button';
      nextBtn.disabled = idx >= evidenceList.length - 1;
      nextBtn.addEventListener('click', () => { idx++; renderItem(); });
      btns.push(prevBtn, nextBtn);
    }
    if (url) {
      const dl = el(doc, 'a', 'Open / Download', 'btn btn-sm btn-info text-dark fw-semibold');
      dl.href = url;
      dl.target = '_blank';
      dl.rel = 'noopener noreferrer';
      btns.push(dl);
    }
    const cls = el(doc, 'button', 'Close', 'btn btn-sm btn-outline-secondary');
    cls.type = 'button';
    cls.addEventListener('click', modal.close);
    btns.push(cls);
    modal.setFooterButtons(btns);
  }
  renderItem();
  return modal;
}

// 6.5 Approve Refund Modal (Business approval only — NEVER calls PayOS)
export function openApproveRefundModal({ doc = globalThis.document, apiBase, detail, getCsrfHeaders, onSuccess, fetchImpl = globalThis.fetch }) {
  const modal = createModalController(doc, {
    id: 'rfdApproveRefundModal',
    size: 'lg',
    title: `Approve Refund — ${detail.requestCode}`,
    subtitle: 'Business verification approval only (does NOT dispatch PayOS payout automatically)'
  });
  if (!modal) return null;

  const info = el(doc, 'div', '', 'rfd-subcard mb-3');
  info.append(
    kvRow(doc, 'Customer', `${detail.customerName || '—'} (${detail.purchaseEmail || '—'})`),
    kvRow(doc, 'Booking', `${detail.bookingCode || '—'} • Settled Cap: ${fmtVnd(detail.originalSettledAmountVnd ?? detail.originalPayment?.amount ?? 0)}`),
    kvRow(doc, 'Requested Cash / Eligible Remaining Cap', `${fmtVnd(detail.requestedCashTotal)} / ${fmtVnd(detail.remainingRefundableBeforeCurrentVnd ?? detail.maxRefundableCashVnd ?? 0)}`),
    kvRow(doc, 'Refund Method', detail.refundMethod || 'BANK_PAYOUT')
  );

  const itemsCard = el(doc, 'div', '', 'rfd-subcard mb-3');
  itemsCard.append(el(doc, 'div', 'Select Approved Items & Quantities', 'rfd-subcard-title'));
  const controls = [];

  (detail.items || []).forEach(it => {
    const row = el(doc, 'div', '', 'p-2 mb-2 rounded border border-secondary border-opacity-25');
    const top = el(doc, 'div', '', 'd-flex justify-content-between align-items-center flex-wrap gap-2 mb-2');
    top.append(
      el(doc, 'span', `${it.itemLabel || it.itemKind} — Net Cap: ${fmtVnd(it.netPaidAmount)} • Requested: ${it.requestedQuantity}`, 'small text-white fw-semibold'),
      el(doc, 'span', `Unit: ${fmtVnd((Number(it.netPaidAmount || 0)) / Math.max(1, it.requestedQuantity))}`, 'small text-info')
    );
    const grid = el(doc, 'div', '', 'row g-2 align-items-center');
    const c1 = el(doc, 'div', '', 'col-md-3');
    const sel = doc.createElement('select');
    sel.className = 'form-select form-select-sm form-select-dark';
    ['APPROVED', 'REJECTED'].forEach(v => {
      const o = el(doc, 'option', v);
      o.value = v;
      sel.append(o);
    });
    c1.append(sel);

    const c2 = el(doc, 'div', '', 'col-md-3');
    const qty = doc.createElement('input');
    qty.type = 'number';
    qty.min = '1';
    qty.max = String(it.requestedQuantity || 1);
    qty.value = String(it.requestedQuantity || 1);
    qty.className = 'form-control form-control-sm form-control-dark';
    c2.append(qty);

    const c3 = el(doc, 'div', '', 'col-md-6');
    const itemReason = doc.createElement('input');
    itemReason.type = 'text';
    itemReason.className = 'form-control form-control-sm form-control-dark';
    itemReason.placeholder = 'Item decision note (required if rejecting or partial)...';
    c3.append(itemReason);

    grid.append(c1, c2, c3);
    row.append(top, grid);
    itemsCard.append(row);
    controls.push({ item: it, sel, qty, itemReason });
  });

  const proposedBox = el(doc, 'div', '', 'alert alert-info py-2 small mb-3');
  const noteLabel = el(doc, 'label', 'Customer-Facing Approval / Adjustment Note', 'form-label small text-light');
  const noteInp = doc.createElement('textarea');
  noteInp.className = 'form-control form-control-dark mb-2';
  noteInp.rows = 2;
  noteInp.placeholder = 'Explanation shown to customer (required when approved amount differs from requested amount)...';

  const intLabel = el(doc, 'label', 'Private Internal Note (Staff / Manager / Admin Only)', 'form-label small text-secondary');
  const intInp = doc.createElement('textarea');
  intInp.className = 'form-control form-control-dark';
  intInp.rows = 2;
  intInp.placeholder = 'Internal verification notes...';

  function updateEstimate() {
    let proposedCash = 0;
    let proposedVoucher = 0;
    controls.forEach(({ item, sel, qty }) => {
      if (sel.value !== 'APPROVED') return;
      const reqQ = Math.max(1, Number(item.requestedQuantity || 1));
      const appQ = Math.max(1, Math.min(reqQ, Number(qty.value || reqQ)));
      const ratio = appQ / reqQ;
      proposedCash += Math.round(Number(item.netPaidAmount || 0) * ratio);
      proposedVoucher += Math.round(Number(item.discountAllocatedAmount || 0) * ratio);
    });
    const reqCash = Math.round(Number(detail.requestedCashTotal || 0));
    const differs = proposedCash !== reqCash;
    proposedBox.textContent = `Proposed Approved Cash: ${fmtVnd(proposedCash)} • Estimated Voucher Restoration: ${fmtVnd(proposedVoucher)}${differs ? ' — Note: Approved amount differs from Requested (' + fmtVnd(reqCash) + '), please enter a reason.' : ''}`;
    return { proposedCash, reqCash, differs };
  }

  controls.forEach(c => {
    c.sel.addEventListener('change', updateEstimate);
    c.qty.addEventListener('input', updateEstimate);
  });
  updateEstimate();

  modal.contentBox.replaceChildren(info, itemsCard, proposedBox, noteLabel, noteInp, intLabel, intInp);

  const btnCancel = el(doc, 'button', 'Cancel', 'btn btn-sm btn-outline-secondary');
  btnCancel.type = 'button';
  btnCancel.addEventListener('click', modal.close);

  const btnSubmit = el(doc, 'button', 'Approve Refund (Move to Payout Queue)', 'btn btn-sm btn-success fw-semibold');
  btnSubmit.type = 'button';
  btnSubmit.addEventListener('click', async () => {
    const est = updateEstimate();
    const note = noteInp.value.trim();
    if (est.differs && !note) {
      modal.setError('A reason is required when approved cash differs from the requested amount.');
      return;
    }
    btnSubmit.disabled = true;
    try {
      const payload = {
        action: 'DECIDE_ITEMS',
        note: note || null,
        internalNote: intInp.value.trim() || null,
        itemDecisions: controls.map(c => ({
          itemId: c.item.id,
          decision: c.sel.value,
          approvedQuantity: Math.max(1, Number(c.qty.value || 1)),
          reason: c.itemReason.value.trim()
        }))
      };
      const res = await fetchImpl(`${apiBase}/refunds/${detail.id}/review`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify(payload)
      });
      const resData = await res.json().catch(() => ({}));
      if (!res.ok) {
        modal.setError(resData.message || 'Approval failed.');
        btnSubmit.disabled = false;
        return;
      }
      modal.close();
      if (onSuccess) await onSuccess(resData);
    } catch (err) {
      modal.setError(err?.message || 'Error saving approval.');
      btnSubmit.disabled = false;
    }
  });
  modal.setFooterButtons([btnCancel, btnSubmit]);
  return modal;
}

// 6.6 Reject Refund Modal
export function openRejectRefundModal({ doc = globalThis.document, apiBase, detail, mode = 'review', getCsrfHeaders, onSuccess, fetchImpl = globalThis.fetch }) {
  const modal = createModalController(doc, {
    id: 'rfdRejectRefundModal',
    size: 'sm',
    title: mode === 'payout' ? `Reject Payout — ${detail.requestCode}` : `Reject Refund Request — ${detail.requestCode}`,
    subtitle: 'Customer receives the customer-visible rejection reason & appeal deadline'
  });
  if (!modal) return null;

  const custLabel = el(doc, 'label', 'Customer-Visible Rejection Reason (Required, >= 10 chars)', 'form-label small text-light');
  const custInp = doc.createElement('textarea');
  custInp.className = 'form-control form-control-dark mb-3';
  custInp.rows = 3;
  custInp.placeholder = 'Provide a clear reason the customer will see (internal notes will never be exposed)...';

  const intLabel = el(doc, 'label', 'Private Internal Note (Manager / Admin Only)', 'form-label small text-secondary');
  const intInp = doc.createElement('textarea');
  intInp.className = 'form-control form-control-dark mb-2';
  intInp.rows = 2;
  intInp.placeholder = 'Optional private staff/operator investigation note...';

  modal.contentBox.replaceChildren(custLabel, custInp, intLabel, intInp);

  const btnCancel = el(doc, 'button', 'Cancel', 'btn btn-sm btn-outline-secondary');
  btnCancel.type = 'button';
  btnCancel.addEventListener('click', modal.close);

  const btnReject = el(doc, 'button', 'Confirm Rejection', 'btn btn-sm btn-danger fw-semibold');
  btnReject.type = 'button';
  btnReject.addEventListener('click', async () => {
    const reason = custInp.value.trim();
    if (reason.length < 10) {
      modal.setError('Please enter a meaningful customer-visible rejection reason (at least 10 characters).');
      return;
    }
    btnReject.disabled = true;
    try {
      const endpoint = mode === 'payout'
        ? `${apiBase}/refunds/${detail.id}/payout/reject`
        : `${apiBase}/refunds/${detail.id}/review`;
      const body = mode === 'payout'
        ? { reason, note: reason }
        : { action: 'MARK_INELIGIBLE', note: reason, internalNote: intInp.value.trim() || null };
      const res = await fetchImpl(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify(body)
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        modal.setError(data.message || 'Rejection failed.');
        btnReject.disabled = false;
        return;
      }
      modal.close();
      if (onSuccess) await onSuccess(data);
    } catch (err) {
      modal.setError(err?.message || 'Error rejecting refund.');
      btnReject.disabled = false;
    }
  });
  modal.setFooterButtons([btnCancel, btnReject]);
  return modal;
}

// 6.7 Request More Information Modal
export function openRequestMoreInfoModal({ doc = globalThis.document, apiBase, detail, getCsrfHeaders, onSuccess, fetchImpl = globalThis.fetch }) {
  const modal = createModalController(doc, {
    id: 'rfdRequestMoreInfoModal',
    size: 'sm',
    title: `Request More Information — ${detail.requestCode}`,
    subtitle: 'Specify required details, accepted evidence formats, and deadline'
  });
  if (!modal) return null;

  const infoLabel = el(doc, 'label', 'Required Information / Instructions for Customer *', 'form-label small text-light');
  const infoInp = doc.createElement('textarea');
  infoInp.className = 'form-control form-control-dark mb-3';
  infoInp.rows = 3;
  infoInp.placeholder = 'Explain exactly what details or proof the customer needs to submit...';

  const evTitle = el(doc, 'div', 'Requested Evidence Types', 'small text-secondary mb-1');
  const evGroup = el(doc, 'div', '', 'd-flex flex-wrap gap-3 mb-3');
  const checkboxes = [];
  ['Receipt / Payment Proof', 'Ticket / QR Photo', 'F&B Issue Photo', 'PDF Supporting Document'].forEach(label => {
    const wrap = el(doc, 'label', '', 'form-check form-check-inline small text-light m-0');
    const cb = doc.createElement('input');
    cb.type = 'checkbox';
    cb.className = 'form-check-input me-1';
    cb.value = label;
    wrap.append(cb, doc.createTextNode(label));
    evGroup.append(wrap);
    checkboxes.push(cb);
  });

  const dlLabel = el(doc, 'label', 'Suggested Response Deadline (Optional)', 'form-label small text-secondary');
  const dlInp = doc.createElement('input');
  dlInp.type = 'date';
  dlInp.className = 'form-control form-control-sm form-control-dark';

  modal.contentBox.replaceChildren(infoLabel, infoInp, evTitle, evGroup, dlLabel, dlInp);

  const btnCancel = el(doc, 'button', 'Cancel', 'btn btn-sm btn-outline-secondary');
  btnCancel.type = 'button';
  btnCancel.addEventListener('click', modal.close);

  const btnSend = el(doc, 'button', 'Send Request to Customer', 'btn btn-sm btn-warning text-dark fw-semibold');
  btnSend.type = 'button';
  btnSend.addEventListener('click', async () => {
    const raw = infoInp.value.trim();
    if (!raw) {
      modal.setError('Please enter instructions describing the required information.');
      return;
    }
    const chosen = checkboxes.filter(c => c.checked).map(c => c.value);
    const parts = [raw];
    if (chosen.length) parts.push(`Required evidence: ${chosen.join(', ')}`);
    if (dlInp.value) parts.push(`Please respond by: ${dlInp.value}`);

    btnSend.disabled = true;
    try {
      const res = await fetchImpl(`${apiBase}/refunds/${detail.id}/review`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify({ action: 'REQUEST_MORE_INFO', note: parts.join(' | ') })
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        modal.setError(data.message || 'Failed to request more information.');
        btnSend.disabled = false;
        return;
      }
      modal.close();
      if (onSuccess) await onSuccess(data);
    } catch (err) {
      modal.setError(err?.message || 'Error sending request.');
      btnSend.disabled = false;
    }
  });
  modal.setFooterButtons([btnCancel, btnSend]);
  return modal;
}

// 6.9 Payout Result Modal
export function openPayoutResultModal({ doc = globalThis.document, tx, refundDetail, onReconcile }) {
  const statusUpper = String(tx?.status || '').toUpperCase();
  const isUncertain = statusUpper === 'PROCESSING' || statusUpper === 'UNKNOWN' || Boolean(tx?.unknownOutcome);
  const modal = createModalController(doc, {
    id: 'rfdPayoutResultModal',
    size: 'md',
    title: `PayOS Payout Result — ${tx?.referenceId || ''}`,
    subtitle: isUncertain ? 'Outcome not yet confirmed — reconciliation required using original reference' : 'PayOS transaction record'
  });
  if (!modal) return null;

  const box = el(doc, 'div', '', 'rfd-subcard mb-3');
  const head = el(doc, 'div', '', 'd-flex justify-content-between align-items-center mb-2');
  head.append(el(doc, 'span', 'Transaction Summary', 'rfd-subcard-title mb-0'), makeBadge(doc, isUncertain ? 'UNKNOWN / PROCESSING' : (tx?.status || '—'), tx?.unknownOutcome ? 'UNKNOWN' : tx?.status));
  box.append(
    head,
    kvRow(doc, 'Internal Reference', tx?.referenceId || '—'),
    kvRow(doc, 'PayOS Payout ID', tx?.payosPayoutId || tx?.providerReference || '—'),
    kvRow(doc, 'Amount', fmtVnd(tx?.amount || 0), 'text-warning fw-bold text-end'),
    kvRow(doc, 'Fee / Recipient Net (100%)', `${fmtVnd(refundDetail?.feeAmountVnd || 0)} (${refundDetail?.feeAssessmentStatus || 'SENDER_PAYS'}) -> ${fmtVnd(tx?.amount || 0)}`, 'text-success fw-semibold text-end'),
    kvRow(doc, 'Beneficiary', `${tx?.toAccountHolderName || refundDetail?.accountHolderName || '—'} • ${tx?.toAccountNumberMasked || refundDetail?.toAccountNumberMasked || '—'}`),
    kvRow(doc, 'Timestamp', fmtDate(tx?.succeededAt || tx?.failedAt || tx?.lastReconciledAt || tx?.initiatedAt)),
    kvRow(doc, 'Reconciliation State', tx?.transactionState || tx?.approvalState || '—'),
    kvRow(doc, 'Provider Response', tx?.payosResponseDesc || tx?.errorMessage || 'OK')
  );

  const children = [box];
  if (isUncertain) {
    children.push(el(doc, 'div',
      'Final outcome is unconfirmed at PayOS. Creating a new payout is disabled to protect against double transfer. Use Reconcile to query the existing reference.',
      'alert alert-warning py-2 small mb-0'));
  }
  modal.contentBox.replaceChildren(...children);

  const btns = [];
  if (isUncertain && typeof onReconcile === 'function') {
    const recBtn = el(doc, 'button', 'Reconcile Using Original Reference', 'btn btn-sm btn-warning text-dark fw-semibold');
    recBtn.type = 'button';
    recBtn.addEventListener('click', async () => {
      recBtn.disabled = true;
      await onReconcile(tx);
      modal.close();
    });
    btns.push(recBtn);
  }
  const closeBtn = el(doc, 'button', 'Close', 'btn btn-sm btn-outline-secondary');
  closeBtn.type = 'button';
  closeBtn.addEventListener('click', modal.close);
  btns.push(closeBtn);
  modal.setFooterButtons(btns);
  return modal;
}

// 6.10 Activity History Modal
export async function openActivityHistoryModal({ doc = globalThis.document, apiBase, refundId, fetchImpl = globalThis.fetch }) {
  const modal = createModalController(doc, {
    id: 'rfdActivityHistoryModal',
    size: 'lg',
    title: 'Immutable Activity & Audit History',
    subtitle: 'Chronological trace of customer actions, operator decisions, PayOS events, and emails'
  });
  if (!modal) return null;

  let activeCategory = 'ALL';
  const filterBar = el(doc, 'div', '', 'rfd-subcard mb-3');
  const pills = el(doc, 'div', '', 'd-flex flex-wrap gap-1 mb-2');
  const cats = [
    ['ALL', 'All'],
    ['CUSTOMER', 'Customer'],
    ['OPERATOR', 'Manager / Admin'],
    ['SYSTEM', 'System'],
    ['PAYOS', 'PayOS'],
    ['EMAIL', 'Email'],
    ['INCIDENT', 'Incident']
  ];

  const rowInputs = el(doc, 'div', '', 'row g-2');
  const searchInp = doc.createElement('input');
  searchInp.type = 'text';
  searchInp.className = 'form-control form-control-sm form-control-dark';
  searchInp.placeholder = 'Search events, actor, reference...';
  const cSearch = el(doc, 'div', '', 'col-md-5');
  cSearch.append(searchInp);

  const fromInp = doc.createElement('input');
  fromInp.type = 'date';
  fromInp.className = 'form-control form-control-sm form-control-dark';
  const cFrom = el(doc, 'div', '', 'col-md-3');
  cFrom.append(fromInp);

  const toInp = doc.createElement('input');
  toInp.type = 'date';
  toInp.className = 'form-control form-control-sm form-control-dark';
  const cTo = el(doc, 'div', '', 'col-md-3');
  cTo.append(toInp);

  const applyBtn = el(doc, 'button', 'Filter', 'btn btn-sm btn-outline-light w-100');
  applyBtn.type = 'button';
  const cBtn = el(doc, 'div', '', 'col-md-1');
  cBtn.append(applyBtn);
  rowInputs.append(cSearch, cFrom, cTo, cBtn);

  const listContainer = el(doc, 'div');

  async function reload() {
    listContainer.replaceChildren(el(doc, 'div', 'Loading audit timeline...', 'small text-secondary text-center py-3'));
    const params = new URLSearchParams();
    if (activeCategory !== 'ALL') params.set('category', activeCategory);
    if (searchInp.value.trim()) params.set('search', searchInp.value.trim());
    if (fromInp.value) params.set('fromDate', fromInp.value);
    if (toInp.value) params.set('toDate', toInp.value);
    try {
      const qs = params.toString();
      const res = await fetchImpl(`${apiBase}/refunds/${refundId}/activity${qs ? '?' + qs : ''}`, { credentials: 'same-origin' });
      const rows = await res.json().catch(() => []);
      if (!res.ok) {
        modal.setError(rows.message || 'Failed to load activity history.');
        listContainer.replaceChildren();
        return;
      }
      if (!rows.length) {
        listContainer.replaceChildren(el(doc, 'div', 'No activity events match the current filter.', 'small text-secondary text-center py-4'));
        return;
      }
      listContainer.replaceChildren(...rows.map(ev => {
        const item = el(doc, 'div', '', 'rfd-timeline-item');
        const head = el(doc, 'div', '', 'd-flex justify-content-between align-items-center flex-wrap gap-2');
        const left = el(doc, 'div', '', 'd-flex align-items-center gap-2 flex-wrap');
        left.append(makeBadge(doc, ev.category || 'SYSTEM', ev.category), el(doc, 'span', ev.eventName || 'EVENT', 'text-white fw-semibold small'));
        head.append(left, el(doc, 'span', fmtDate(ev.timestamp), 'small text-secondary'));
        item.append(head);
        item.append(el(doc, 'div', `Actor: ${ev.actor || 'SYSTEM'} (${ev.actorRole || 'SYSTEM'})${ev.reference ? ' • Ref: ' + ev.reference : ''}`, 'small text-secondary mt-1'));
        if (ev.previousState || ev.newState) {
          item.append(el(doc, 'div', `Transition: ${ev.previousState || '—'} → ${ev.newState || '—'}`, 'small text-info'));
        }
        if (ev.reason) {
          item.append(el(doc, 'div', ev.reason, 'small text-light mt-1'));
        }
        return item;
      }));
    } catch (err) {
      modal.setError(err?.message || 'Error loading activity timeline.');
    }
  }

  cats.forEach(([key, label]) => {
    const b = el(doc, 'button', label, `btn btn-sm ${key === activeCategory ? 'btn-danger' : 'btn-outline-secondary'}`);
    b.type = 'button';
    b.addEventListener('click', () => {
      activeCategory = key;
      pills.querySelectorAll('button').forEach((btn, i) => {
        btn.className = `btn btn-sm ${cats[i][0] === activeCategory ? 'btn-danger' : 'btn-outline-secondary'}`;
      });
      reload();
    });
    pills.append(b);
  });

  filterBar.append(pills, rowInputs);
  modal.contentBox.replaceChildren(filterBar, listContainer);
  applyBtn.addEventListener('click', reload);
  await reload();
  return modal;
}
