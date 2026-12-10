import {
  fmtVnd,
  fmtDate,
  makeBadge,
  openCustomerProfileModal,
  openBookingDetailsModal,
  openFinancialBreakdownModal,
  openEvidenceViewerModal,
  openApproveRefundModal,
  openRejectRefundModal,
  openRequestMoreInfoModal,
  openPayoutResultModal,
  openActivityHistoryModal
} from './refund-modals.js';

export function initRefundDetailPage(doc = globalThis.document, fetchImpl = globalThis.fetch) {
  const root = doc?.getElementById('refundDetailPageRoot');
  const container = doc?.getElementById('refundDetailContainer');
  if (!root || !container) return null;

  const roleScope = (root.dataset?.roleScope || 'manager').toLowerCase();
  const refundId = root.dataset?.refundId;
  const apiBase = roleScope === 'admin' ? '/api/admin' : '/api/manager';
  const get = (id) => doc.getElementById(id);

  function getCsrfHeaders() {
    const token = doc.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const header = doc.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';
    return token ? { [header]: token } : {};
  }

  function el(tag, text = '', cls = '') {
    const node = doc.createElement(tag);
    if (cls) node.className = cls;
    if (text !== undefined && text !== null && text !== '') node.textContent = String(text);
    return node;
  }

  function kvRow(label, value, valCls = 'text-light fw-semibold text-end') {
    const r = el('div', '', 'rfd-kv-row');
    r.append(el('span', label, 'text-secondary'), el('span', value ?? '—', valCls));
    return r;
  }

  function kpiTile(label, value, valCls = 'text-white') {
    const tile = el('div', '', 'rfd-kpi');
    tile.append(el('div', label, 'rfd-kpi-label'), el('div', value ?? '—', `rfd-kpi-value ${valCls}`));
    tile.querySelector('.rfd-kpi-value').style.fontSize = '1.05rem';
    return tile;
  }

  let currentDetail = null;

  function resolveVisibilityState(r) {
    const req = String(r.requestStatus || '').toUpperCase();
    const pay = String(r.payoutStatus || '').toUpperCase();
    const wf = String(r.workflowStatus || '').toUpperCase();
    const isRejected = ['REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE', 'CANCELLED'].includes(req) || wf === 'REJECTED';
    const isCompleted = ['COMPLETED', 'PAYOUT_SUCCEEDED'].includes(req) || pay === 'SUCCEEDED' || wf === 'SUCCESS';
    const isProcessing = ['PAYOUT_APPROVED', 'PAYOUT_PROCESSING'].includes(req) || ['PENDING', 'PROCESSING'].includes(pay) || ['PROCESSING', 'UNKNOWN'].includes(wf);
    const isAwaitingPayout = (req === 'AWAITING_PAYOUT_APPROVAL' || req === 'PAYOUT_FAILED' || pay === 'AWAITING_APPROVAL' || pay === 'FAILED' || wf === 'PAYOUT_BLOCKED') && !isCompleted && !isRejected && !isProcessing;
    return {
      isNewPending: req === 'PENDING_REVIEW',
      isUnderVerification: req === 'UNDER_VERIFICATION',
      isMoreInfo: req === 'MORE_INFO_REQUIRED',
      isReadyToApprove: ['UNDER_VERIFICATION', 'VERIFIED', 'MORE_INFO_REQUIRED', 'PENDING_REVIEW'].includes(req),
      isAwaitingPayout,
      isProcessing,
      isCompleted,
      isRejected,
      monitoringOnly: roleScope === 'admin' && Boolean(r.hasActiveManager),
      needsTakeover: roleScope === 'admin' && !r.hasActiveManager && !r.adminTakeoverActive
    };
  }

  async function postReviewAction(payload, btnToDisable) {
    if (btnToDisable) btnToDisable.disabled = true;
    try {
      const res = await fetchImpl(`${apiBase}/refunds/${refundId}/review`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
        credentials: 'same-origin',
        body: JSON.stringify(payload)
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        const msgBox = get('refundDetailError');
        if (msgBox) {
          msgBox.classList.remove('d-none');
          msgBox.textContent = data.message || 'Action failed.';
        }
        return;
      }
      await loadDetail();
    } finally {
      if (btnToDisable) btnToDisable.disabled = false;
    }
  }

  async function openLiveConfirmModal(r) {
    const modal = get('payoutConfirmModal');
    if (!modal) return;
    if (get('confirmModalError')) {
      get('confirmModalError').classList.add('d-none');
      get('confirmModalError').textContent = '';
    }
    if (get('confirmExplicitHumanCheck')) get('confirmExplicitHumanCheck').checked = false;
    if (get('confirmNoteInput')) get('confirmNoteInput').value = '';

    const amt = Math.round(Number(r.approvedCashTotal > 0 ? r.approvedCashTotal : r.requestedCashTotal) || 0);
    if (get('confirmModalTitle')) get('confirmModalTitle').textContent = `Confirm PayOS Live Payout — ${r.requestCode}`;
    if (get('confirmSelectedCount')) get('confirmSelectedCount').textContent = '1';
    if (get('confirmSelectedTotal')) get('confirmSelectedTotal').textContent = fmtVnd(amt);
    if (get('confirmSourceBalanceNote')) {
      get('confirmSourceBalanceNote').textContent = 'Checking PayOS source wallet balance...';
      fetchImpl(`${apiBase}/payouts/account-balance`, { credentials: 'same-origin' })
        .then(res => (res.ok ? res.json() : null))
        .then(b => {
          if (!b) return;
          get('confirmSourceBalanceNote').textContent =
            `PayOS Source Wallet (${b.mode || 'LIVE'}): ${b.accountNumberMasked || 'N/A'} • Balance: ${b.balance ? fmtVnd(b.balance) : 'Unknown'} (${b.liveVerified ? 'Verified' : 'Unverified'})`;
        }).catch(() => {});
    }

    const previewRes = await fetchImpl(`${apiBase}/refunds/${r.id}/payout/preview`, { credentials: 'same-origin' }).catch(() => null);
    const preview = previewRes && previewRes.ok ? await previewRes.json().catch(() => null) : null;
    const item = preview?.eligibleItems?.[0] || preview?.ineligibleItems?.[0] || null;
    const blockedReasons = item?.ineligibleReasons || r.payoutEligibilityErrors || [];

    const feeBanner = get('confirmFeeBlockedBanner');
    if (feeBanner) {
      if (blockedReasons.length || r.guaranteedFullReceipt === false) {
        feeBanner.classList.remove('d-none');
        feeBanner.textContent = blockedReasons.join(' | ') || r.payoutBlockedReason || 'Payout blocked by eligibility/fee guard.';
      } else {
        feeBanner.classList.add('d-none');
      }
    }

    const grid11 = get('confirmElevenFieldsGrid');
    if (grid11) {
      grid11.replaceChildren();
      const rows = [
        ['1. Refund Request Code', r.requestCode || '-'],
        ['2. Approved Refund Cash', fmtVnd(amt)],
        ['3. Previously Refunded Cash (Other Requests)', fmtVnd(r.previouslyRefundedCashVnd || 0)],
        ['4. Remaining Refundable Cap Before Payout', fmtVnd(r.remainingRefundableBeforeCurrentVnd ?? r.approvedCashTotal ?? 0)],
        ['5. Recipient Bank', `${r.toBankName || '-'} (${r.toBin || ''})`],
        ['6. Recipient Account (Masked)', r.toAccountNumberMasked || '-'],
        ['7. Account Holder Name', r.accountHolderName || r.customerName || '-'],
        ['8. Transfer Fee / Bearer', `${fmtVnd(r.feeAmountVnd || 0)} (${r.feeAssessmentStatus || 'SENDER_PAYS'})`],
        ['9. Net Customer Receipt (100%)', fmtVnd(r.netRecipientVnd ?? amt)],
        ['10. Unique Idempotency Payout Ref', r.nextPayoutReference || `RF${r.id}A1`],
        ['11. Provider & Readiness', `${r.livePayoutEnabled ? 'LIVE READY' : (r.payoutMode || 'LIVE')} • Real funds cannot be undone once confirmed.`]
      ];
      rows.forEach(([k, v]) => grid11.append(kvRow(k, v, 'fw-semibold text-end text-warning')));
    }

    const execBtn = get('btnConfirmExecute');
    if (execBtn) {
      execBtn.disabled = !r.payoutEligible || Boolean(blockedReasons.length);
      execBtn.onclick = async () => {
        if (!get('confirmExplicitHumanCheck')?.checked) {
          get('confirmModalError')?.classList.remove('d-none');
          if (get('confirmModalError')) get('confirmModalError').textContent = 'Check the explicit human confirmation box before dispatching PayOS payout.';
          return;
        }
        execBtn.disabled = true;
        try {
          const res = await fetchImpl(`${apiBase}/refunds/${r.id}/payout/approve`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
            credentials: 'same-origin',
            body: JSON.stringify({ note: get('confirmNoteInput')?.value?.trim() || null })
          });
          const d = await res.json().catch(() => ({}));
          if (!res.ok) {
            get('confirmModalError')?.classList.remove('d-none');
            if (get('confirmModalError')) get('confirmModalError').textContent = d.message || 'Payout dispatch failed.';
            execBtn.disabled = false;
            return;
          }
          modal.classList.add('d-none');
          await loadDetail();
        } catch (err) {
          get('confirmModalError')?.classList.remove('d-none');
          if (get('confirmModalError')) get('confirmModalError').textContent = err?.message || 'Error executing payout.';
          execBtn.disabled = false;
        }
      };
    }
    if (get('btnConfirmCancel')) get('btnConfirmCancel').onclick = () => modal.classList.add('d-none');
    modal.classList.remove('d-none');
  }

  function openTakeoverModal(r) {
    const modal = get('adminTakeoverModal');
    if (!modal) return;
    if (get('takeoverRequestSummary')) {
      get('takeoverRequestSummary').textContent = `Request ${r.requestCode} at ${r.cinemaName} (no active assigned Manager).`;
    }
    if (get('takeoverModalError')) get('takeoverModalError').classList.add('d-none');
    if (get('takeoverReasonInput')) get('takeoverReasonInput').value = '';
    if (get('btnTakeoverCancel')) get('btnTakeoverCancel').onclick = () => modal.classList.add('d-none');
    if (get('btnTakeoverConfirm')) {
      get('btnTakeoverConfirm').onclick = async () => {
        const reason = get('takeoverReasonInput')?.value?.trim() || '';
        if (reason.length < 5) {
          get('takeoverModalError')?.classList.remove('d-none');
          if (get('takeoverModalError')) get('takeoverModalError').textContent = 'Takeover reason is required (min 5 characters).';
          return;
        }
        const res = await fetchImpl(`/api/admin/refunds/${r.id}/take-over`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
          credentials: 'same-origin',
          body: JSON.stringify({ reason })
        });
        const d = await res.json().catch(() => ({}));
        if (!res.ok) {
          get('takeoverModalError')?.classList.remove('d-none');
          if (get('takeoverModalError')) get('takeoverModalError').textContent = d.message || 'Takeover failed.';
          return;
        }
        modal.classList.add('d-none');
        await loadDetail();
      };
    }
    modal.classList.remove('d-none');
  }

  async function reconcileTx(tx) {
    const res = await fetchImpl(`${apiBase}/payouts/${tx.id}/reconcile`, {
      method: 'POST',
      headers: { ...getCsrfHeaders() },
      credentials: 'same-origin'
    });
    const d = await res.json().catch(() => ({}));
    if (res.ok) {
      await loadDetail();
      openPayoutResultModal({ doc, tx: d, refundDetail: currentDetail, onReconcile: reconcileTx });
    }
  }

  function render(r) {
    currentDetail = r;
    const vis = resolveVisibilityState(r);
    const canMutate = !vis.monitoringOnly && !vis.needsTakeover;

    // 5.1 Header — Refund Overview
    const sec1 = el('section', '', 'rfd-panel rfd-panel-accent mb-3');
    const hTop = el('div', '', 'd-flex justify-content-between align-items-start flex-wrap gap-3');
    const hLeft = el('div');
    hLeft.append(
      el('div', `Refund Request • ${r.cinemaName || '—'}`, 'small text-secondary text-uppercase fw-semibold mb-1'),
      el('h2', `${r.requestCode} — ${r.bookingCode || ''}`, 'h4 text-white fw-bold mb-1'),
      el('div', `Operator: ${r.currentOperationalOwner || 'Assigned Manager'} • Created: ${fmtDate(r.createdAt)} • Updated: ${fmtDate(r.updatedAt)} • Deadline: ${fmtDate(r.refundDeadlineAt)}`, 'small text-secondary')
    );
    const hRight = el('div', '', 'd-flex flex-column align-items-end gap-2');
    hRight.append(makeBadge(doc, `SLA: ${r.slaStatus || 'ON_TIME'}`, r.slaStatus || 'ON_TIME'));

    const actionBar = el('div', '', 'rfd-action-bar mt-2');
    if (canMutate && vis.isNewPending) {
      const b = el('button', 'Accept / Start Review', 'btn btn-sm btn-info text-dark fw-semibold');
      b.onclick = () => postReviewAction({ action: 'START_VERIFICATION' }, b);
      actionBar.append(b);
    }
    if (canMutate && vis.isUnderVerification) {
      const b = el('button', 'Mark Verified', 'btn btn-sm btn-outline-info');
      b.onclick = () => postReviewAction({ action: 'MARK_VERIFIED' }, b);
      actionBar.append(b);
    }
    if (canMutate && vis.isReadyToApprove) {
      const bApprove = el('button', 'Approve Refund', 'btn btn-sm btn-success fw-semibold');
      bApprove.onclick = () => openApproveRefundModal({ doc, apiBase, detail: r, getCsrfHeaders, fetchImpl, onSuccess: loadDetail });
      const bMore = el('button', 'Request More Info', 'btn btn-sm btn-outline-warning');
      bMore.onclick = () => openRequestMoreInfoModal({ doc, apiBase, detail: r, getCsrfHeaders, fetchImpl, onSuccess: loadDetail });
      const bRej = el('button', 'Reject', 'btn btn-sm btn-outline-danger');
      bRej.onclick = () => openRejectRefundModal({ doc, apiBase, detail: r, mode: 'review', getCsrfHeaders, fetchImpl, onSuccess: loadDetail });
      actionBar.append(bApprove, bMore, bRej);
    }
    if (canMutate && vis.isAwaitingPayout) {
      const bPay = el('button', 'Execute PayOS Payout', 'btn btn-sm btn-danger fw-semibold');
      bPay.onclick = () => openLiveConfirmModal(r);
      const bRejPay = el('button', 'Reject Payout', 'btn btn-sm btn-outline-danger');
      bRejPay.onclick = () => openRejectRefundModal({ doc, apiBase, detail: r, mode: 'payout', getCsrfHeaders, fetchImpl, onSuccess: loadDetail });
      actionBar.append(bPay, bRejPay);
    }
    if (canMutate && r.latestPayout && ['PENDING', 'PROCESSING', 'UNKNOWN'].includes(String(r.latestPayout.status || '').toUpperCase())) {
      const bRec = el('button', 'Reconcile Payout', 'btn btn-sm btn-warning text-dark fw-semibold');
      bRec.onclick = () => openPayoutResultModal({ doc, tx: r.latestPayout, refundDetail: r, onReconcile: reconcileTx });
      actionBar.append(bRec);
    }
    if (vis.needsTakeover) {
      const bTk = el('button', 'Take Over Refund Operations', 'btn btn-sm btn-warning text-dark fw-semibold');
      bTk.onclick = () => openTakeoverModal(r);
      actionBar.append(bTk);
    }
    const bAct = el('button', 'Activity History', 'btn btn-sm btn-outline-light');
    bAct.onclick = () => openActivityHistoryModal({ doc, apiBase, refundId: r.id, fetchImpl });
    actionBar.append(bAct);
    if (r.relatedIncidents?.length) {
      const incBtn = el('a', 'View Incident', 'btn btn-sm btn-outline-light');
      incBtn.href = roleScope === 'admin' ? '/admin/incidents' : '/manager/incidents';
      actionBar.append(incBtn);
    }
    if (r.appealEligible || vis.isRejected) {
      const apBtn = el('a', 'Process Appeal', 'btn btn-sm btn-outline-secondary');
      apBtn.href = roleScope === 'admin' ? '/admin/appeals' : '/manager/appeals';
      actionBar.append(apBtn);
    }
    hRight.append(actionBar);
    hTop.append(hLeft, hRight);

    const statusStrip = el('div', '', 'rfd-status-strip');
    const pillCard = (title, label, key, sub = '') => {
      const c = el('div', '', 'rfd-status-pill-card');
      c.append(el('div', title, 'rfd-status-pill-title'), makeBadge(doc, label, key));
      if (sub) c.append(el('div', sub, 'small text-secondary mt-1'));
      return c;
    };
    const emailLabel = r.emailDeliveryStatus || 'NOT_SENT';
    const voucherLabel = r.recoveryVoucher?.newVoucherCode ? `${r.recoveryVoucher.status || 'ISSUED'} (${r.recoveryVoucher.newVoucherCode})` : (r.voucherStatus || 'NOT_APPLICABLE');
    statusStrip.append(
      pillCard('Refund Status', r.requestStatus || 'PENDING', r.requestStatus),
      pillCard('Payout Status', r.payoutStatus || 'NOT_REQUIRED', r.payoutStatus),
      pillCard('Email Notification', emailLabel, emailLabel, r.latestEmailSentAt ? `Sent: ${fmtDate(r.latestEmailSentAt)}` : ''),
      pillCard('Voucher Restoration', voucherLabel, r.recoveryVoucher?.status || r.voucherStatus)
    );
    sec1.append(hTop);
    if (vis.monitoringOnly) {
      sec1.append(el('div', `Monitoring mode: Active assigned Manager (${r.assignedManagerNames || 'Branch Manager'}) owns refund execution for this cinema.`, 'alert alert-warning py-2 small mt-3 mb-0'));
    }
    sec1.append(statusStrip);

    // 5.2 Customer Info + 5.3 Booking, Showtime & Seats
    const grid23 = el('div', '', 'rfd-detail-grid mb-3');
    const sec2 = el('section', '', 'rfd-panel mb-0');
    const s2Head = el('div', '', 'd-flex justify-content-between align-items-center mb-2');
    s2Head.append(el('h3', 'Customer Information', 'h6 text-white fw-bold mb-0'));
    const bCust = el('button', 'View Customer Profile', 'btn btn-sm btn-outline-light');
    bCust.onclick = () => openCustomerProfileModal({ doc, apiBase, refundId: r.id, fetchImpl });
    s2Head.append(bCust);
    sec2.append(
      s2Head,
      kvRow('Customer Name', r.customerName || '—'),
      kvRow('Customer ID', r.customerUserId ? `#${r.customerUserId}` : 'Guest'),
      kvRow('Email', r.purchaseEmail || '—'),
      kvRow('Phone', r.customerPhone || '—'),
      kvRow('Account Status', r.customerAccountStatus || 'GUEST'),
      kvRow('Related Refunds Count', String(r.customerRelatedRefundCount ?? 1))
    );

    const sec3 = el('section', '', 'rfd-panel mb-0');
    const s3Head = el('div', '', 'd-flex justify-content-between align-items-center mb-2');
    s3Head.append(el('h3', 'Booking, Showtime & Seats', 'h6 text-white fw-bold mb-0'));
    const bBook = el('button', 'View Booking Details', 'btn btn-sm btn-outline-light');
    bBook.onclick = () => openBookingDetailsModal({ doc, apiBase, refundId: r.id, fetchImpl });
    s3Head.append(bBook);
    sec3.append(
      s3Head,
      kvRow('Booking Code', `${r.bookingCode || '—'} (${r.bookingStatus || '—'})`),
      kvRow('Payment Status', r.bookingPaymentStatus || r.originalPayment?.paymentStatus || '—'),
      kvRow('Cinema & Room', `${r.cinemaName || '—'} • ${r.roomName || '—'}`),
      kvRow('Movie', r.movieTitle || '—'),
      kvRow('Showtime', fmtDate(r.showtimeStartAt)),
      kvRow('Seats', Array.isArray(r.seatLabels) && r.seatLabels.length ? r.seatLabels.join(', ') : '—'),
      kvRow('Check-In / F&B Orders', `${r.ticketCheckInSummary || '—'} • ${r.fnbOrderCount ?? 0} F&B item(s)`),
      kvRow('Related Incident', r.relatedIncidents?.length ? r.relatedIncidents.map(i => i.incidentCode).join(', ') : 'None')
    );
    grid23.append(sec2, sec3);

    // 5.4 Refund Reason & Incident Information
    const sec4 = el('section', '', 'rfd-panel mb-3');
    sec4.append(el('h3', 'Refund Reason & Verified Incident', 'h6 text-white fw-bold mb-3'));
    const reasonGrid = el('div', '', 'rfd-detail-grid');
    const custClaim = el('div', '', 'rfd-subcard');
    custClaim.append(
      el('div', 'Customer Claim & Description', 'rfd-subcard-title'),
      kvRow('Reason Category', r.reasonCategory || '—'),
      el('div', r.description || 'No description provided.', 'small text-light mt-2')
    );
    const incBox = el('div', '', 'rfd-subcard');
    incBox.append(el('div', 'Official Incident Verification', 'rfd-subcard-title'));
    if (r.relatedIncidents?.length) {
      r.relatedIncidents.forEach(inc => {
        incBox.append(
          kvRow('Incident ID / Type', `${inc.incidentCode} (${inc.incidentType || inc.incidentGroup})`),
          kvRow('Status / Cinema', `${inc.status || 'VERIFIED'} • ${inc.cinemaName || r.cinemaName || '—'}`),
          kvRow('Affected Showtime ID', inc.showtimeId ? `#${inc.showtimeId}` : 'Booking-specific'),
          el('div', `Official Explanation: ${inc.description || '—'}`, 'small text-light mt-2'),
          el('div', `Investigation Conclusion: ${inc.finalConclusion || inc.managerFindings || inc.managerNote || 'Pending'}`, 'small text-info mt-1')
        );
      });
    } else {
      incBox.append(el('div', 'No verified incident linked to this booking or showtime.', 'small text-secondary'));
    }
    reasonGrid.append(custClaim, incBox);
    sec4.append(reasonGrid);

    // 5.5 Financial Summary Card (12 KPIs + Breakdown Table + Modal)
    const sec5 = el('section', '', 'rfd-panel mb-3');
    const s5Head = el('div', '', 'd-flex justify-content-between align-items-center flex-wrap gap-2 mb-3');
    s5Head.append(el('h3', 'Financial Summary & Reconciliation', 'h6 text-white fw-bold mb-0'));
    const bFin = el('button', 'View Calculation Details', 'btn btn-sm btn-outline-info');
    bFin.onclick = () => openFinancialBreakdownModal({ doc, detail: r });
    s5Head.append(bFin);

    const kpiGrid = el('div', '', 'rfd-kpi-grid mb-3');
    kpiGrid.append(
      kpiTile('Original Payment', fmtVnd(r.originalPayment?.amount || 0)),
      kpiTile('Original Settled Cap', fmtVnd(r.originalSettledAmountVnd ?? r.originalPayment?.amount ?? 0)),
      kpiTile('Voucher Discount', fmtVnd(r.bookingDiscountAmount || 0), 'text-info'),
      kpiTile('Previously Refunded', fmtVnd(r.previouslyRefundedCashVnd || 0), 'text-info'),
      kpiTile('Active Reservations', fmtVnd(r.activeReservationsCashVnd || 0), 'text-warning'),
      kpiTile('Remaining Refundable', fmtVnd(r.remainingRefundableAfterCurrentVnd ?? r.maxRefundableCashVnd ?? 0), 'text-success'),
      kpiTile('Requested Cash', fmtVnd(r.requestedCashTotal || 0)),
      kpiTile('Approved Cash', fmtVnd(r.approvedCashTotal || 0), 'text-warning'),
      kpiTile('Current Payout', fmtVnd(r.currentPayoutAmountVnd ?? r.approvedCashTotal ?? 0), 'text-warning'),
      kpiTile('Restored Voucher', fmtVnd(r.approvedVoucherTotal || 0), 'text-info'),
      kpiTile('Payout Fee', fmtVnd(r.feeAmountVnd || 0)),
      kpiTile('Recipient Net (100%)', fmtVnd(r.netRecipientVnd ?? r.currentPayoutAmountVnd ?? 0), 'text-success')
    );

    const fTblWrap = el('div', '', 'table-responsive');
    const fTbl = el('table', '', 'table table-dark rfd-table table-sm mb-0');
    const fThead = el('thead');
    const fHr = el('tr');
    ['Item', 'Gross Price', 'Voucher Alloc.', 'Actual Net Paid', 'Prev. Refunded', 'Active Reserved', 'Approved Cash', 'Remaining Cap', 'Voucher Rest.'].forEach(h => fHr.append(el('th', h)));
    fThead.append(fHr);
    const fTbody = el('tbody');
    (r.items || []).forEach(it => {
      const tr = el('tr');
      tr.append(
        el('td', `${it.itemLabel || it.itemKind}`, 'small fw-semibold text-white'),
        el('td', fmtVnd(it.grossUnitPrice), 'small'),
        el('td', fmtVnd(it.discountAllocatedAmount), 'small'),
        el('td', fmtVnd(it.netPaidAmount), 'small text-info'),
        el('td', fmtVnd(it.previouslyRefundedCashAmount || 0), 'small'),
        el('td', fmtVnd(it.activeReservedCashAmount || 0), 'small'),
        el('td', fmtVnd(it.approvedCashAmount || 0), 'small text-warning fw-semibold'),
        el('td', fmtVnd(it.remainingRefundableCashAmount ?? 0), 'small text-success'),
        el('td', fmtVnd(it.approvedVoucherAmount || 0), 'small text-info')
      );
      fTbody.append(tr);
    });
    fTbl.append(fThead, fTbody);
    fTblWrap.append(fTbl);
    sec5.append(s5Head, kpiGrid, fTblWrap);

    // 5.6 Refunded Items & Fulfillment Cards
    const sec6 = el('section', '', 'rfd-panel mb-3');
    sec6.append(el('h3', 'Refunded Items & Fulfillment Breakdown', 'h6 text-white fw-bold mb-3'));
    (r.items || []).forEach(it => {
      const card = el('div', '', 'rfd-item-card');
      const top = el('div', '', 'd-flex justify-content-between align-items-center flex-wrap gap-2 mb-2');
      top.append(el('span', `${it.itemLabel || it.itemKind} (#${it.id} • ${it.itemKind})`, 'fw-bold text-white small'));
      const bWrap = el('div', '', 'd-flex gap-2 flex-wrap');
      bWrap.append(
        makeBadge(doc, `Status: ${it.itemStatus}`, it.itemStatus),
        makeBadge(doc, `Fulfillment: ${it.fulfillmentStatus || 'PENDING'}`, it.fulfillmentStatus || 'PENDING')
      );
      top.append(bWrap);
      card.append(
        top,
        el('div', `Qty Purchased: ${it.purchasedQuantity} • Requested: ${it.requestedQuantity} • Approved: ${it.approvedQuantity} • Prev. Compensated: ${it.previouslyCompensatedQuantity ?? 0}`, 'small text-secondary mb-1'),
        el('div', `Gross: ${fmtVnd(it.grossUnitPrice)} • Voucher Alloc: ${fmtVnd(it.discountAllocatedAmount)} • Net Paid: ${fmtVnd(it.netPaidAmount)} • Approved Cash: ${fmtVnd(it.approvedCashAmount)} • Restored Voucher: ${fmtVnd(it.approvedVoucherAmount)}`, 'small text-light')
      );
      if (it.decisionReason) card.append(el('div', `Reason: ${it.decisionReason}`, 'small text-warning mt-1'));
      sec6.append(card);
    });

    // 5.7 Beneficiary & Payout Details + 5.8 Evidence & Attachments
    const grid78 = el('div', '', 'rfd-detail-grid mb-3');
    const sec7 = el('section', '', 'rfd-panel mb-0');
    const s7Head = el('div', '', 'd-flex justify-content-between align-items-center mb-2');
    s7Head.append(el('h3', 'Beneficiary & PayOS Payout', 'h6 text-white fw-bold mb-0'));
    if (r.latestPayout) {
      const bTx = el('button', 'View Payout Result', 'btn btn-sm btn-outline-light');
      bTx.onclick = () => openPayoutResultModal({ doc, tx: r.latestPayout, refundDetail: r, onReconcile: reconcileTx });
      s7Head.append(bTx);
    }
    const tx = r.latestPayout;
    sec7.append(
      s7Head,
      kvRow('Bank & BIN', `${r.toBankName || '—'} (${r.toBin || '—'})`),
      kvRow('Masked Account', r.toAccountNumberMasked || '—'),
      kvRow('Account Holder', r.accountHolderName || '—'),
      kvRow('Source', r.savedBankAccountId ? `Saved Bank Account #${r.savedBankAccountId}` : 'Customer Form Submission'),
      kvRow('Internal Payout Ref', tx?.referenceId || r.nextPayoutReference || '—'),
      kvRow('PayOS Transaction Ref', tx?.payosPayoutId || tx?.providerReference || '—'),
      kvRow('Payout Amount / Fee', `${fmtVnd(tx?.amount ?? r.currentPayoutAmountVnd ?? 0)} / ${fmtVnd(r.feeAmountVnd || 0)} (${r.feeAssessmentStatus || 'SENDER_PAYS'})`),
      kvRow('Recipient Net Amount', fmtVnd(r.netRecipientVnd ?? tx?.amount ?? r.currentPayoutAmountVnd ?? 0), 'text-success fw-semibold text-end'),
      kvRow('Created / Confirmed Time', `${fmtDate(tx?.initiatedAt)} / ${fmtDate(tx?.succeededAt || tx?.lastReconciledAt)}`),
      kvRow('Reconciliation State', tx?.transactionState || tx?.status || r.payoutDisplayStage || '—')
    );

    const sec8 = el('section', '', 'rfd-panel mb-0');
    const s8Head = el('div', '', 'd-flex justify-content-between align-items-center mb-2');
    s8Head.append(el('h3', 'Evidence & Attachments', 'h6 text-white fw-bold mb-0'));
    const evList = Array.isArray(r.evidenceFiles) ? r.evidenceFiles : [];
    if (evList.length) {
      const bEv = el('button', 'Open Viewer', 'btn btn-sm btn-outline-info');
      bEv.onclick = () => openEvidenceViewerModal({ doc, evidenceList: evList, initialIndex: 0 });
      s8Head.append(bEv);
    }
    sec8.append(s8Head);
    if (!evList.length) {
      sec8.append(el('div', 'No evidence files uploaded for this refund request.', 'small text-secondary'));
    } else {
      evList.forEach((ev, i) => {
        const er = el('div', '', 'd-flex justify-content-between align-items-center gap-2 py-2 border-bottom border-secondary border-opacity-25 small');
        const info = el('div');
        info.append(
          el('div', `${ev.fileName} (${ev.contentType || 'file'})`, 'text-white fw-semibold'),
          el('div', `${ev.category || 'EVIDENCE'} • Uploaded: ${fmtDate(ev.uploadedAt)} • ${ev.scanStatus || 'CLEAN'}`, 'text-secondary')
        );
        const viewBtn = el('button', 'Preview', 'btn btn-sm btn-outline-light');
        viewBtn.onclick = () => openEvidenceViewerModal({ doc, evidenceList: evList, initialIndex: i });
        er.append(info, viewBtn);
        sec8.append(er);
      });
    }
    grid78.append(sec7, sec8);

    // 5.9 Activity Timeline
    const sec9 = el('section', '', 'rfd-panel mb-3');
    const s9Head = el('div', '', 'd-flex justify-content-between align-items-center mb-3');
    s9Head.append(el('h3', 'Activity Timeline', 'h6 text-white fw-bold mb-0'));
    const bFullAct = el('button', 'Filter Full Audit History', 'btn btn-sm btn-outline-light');
    bFullAct.onclick = () => openActivityHistoryModal({ doc, apiBase, refundId: r.id, fetchImpl });
    s9Head.append(bFullAct);
    sec9.append(s9Head);
    if (!(r.history || []).length) {
      sec9.append(el('div', 'No recorded timeline events.', 'small text-secondary'));
    } else {
      (r.history || []).forEach(h => {
        const tItem = el('div', '', 'rfd-timeline-item');
        const tHead = el('div', '', 'd-flex justify-content-between gap-2 flex-wrap');
        tHead.append(
          el('span', `${h.action} • ${h.actorName || 'System'} (${h.actorRole || 'SYSTEM'})`, 'small text-white fw-semibold'),
          el('span', fmtDate(h.createdAt), 'small text-secondary')
        );
        tItem.append(tHead, el('div', `${h.previousStatus || 'NEW'} → ${h.newStatus}${h.note ? ' — ' + h.note : ''}`, 'small text-secondary'));
        sec9.append(tItem);
      });
    }

    container.replaceChildren(sec1, grid23, sec4, sec5, sec6, grid78, sec9);
  }

  async function loadDetail() {
    if (!refundId) return;
    get('refundDetailError')?.classList.add('d-none');
    try {
      const res = await fetchImpl(`${apiBase}/refunds/${refundId}`, { credentials: 'same-origin' });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (get('refundDetailError')) {
          get('refundDetailError').classList.remove('d-none');
          get('refundDetailError').textContent = data.message || `Unable to load refund request (HTTP ${res.status}).`;
        }
        container.replaceChildren();
        return null;
      }
      render(data);
      return data;
    } catch (err) {
      if (get('refundDetailError')) {
        get('refundDetailError').classList.remove('d-none');
        get('refundDetailError').textContent = err?.message || 'Network or server error while loading refund details.';
      }
      container.replaceChildren();
      return null;
    }
  }

  loadDetail();
  return { loadDetail, render };
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', () => initRefundDetailPage());
}
