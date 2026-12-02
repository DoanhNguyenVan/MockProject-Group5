/**
 * BOX Cinema Stage 12 ES Module:
 * Screening Cancellation Incident Workflow, Impact Preview, 7-Tab Monitoring Dashboard & Controlled Bulk Refund Processing.
 * Strictly uses safe DOM manipulation (createElement + textContent).
 */

function getCsrfHeaders() {
    const token = document.querySelector('meta[name="_csrf"]')?.getAttribute('content') || '';
    const header = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers[header] = token;
    return headers;
}

async function apiJson(url, options = {}) {
    const resp = await fetch(url, {
        credentials: 'same-origin',
        headers: { ...getCsrfHeaders(), ...(options.headers || {}) },
        ...options
    });
    const text = await resp.text();
    let payload = null;
    try {
        payload = text ? JSON.parse(text) : null;
    } catch {
        payload = { message: text };
    }
    if (!resp.ok) {
        const msg = payload?.message || payload?.error || `HTTP ${resp.status}`;
        throw new Error(msg);
    }
    return payload;
}

function fmtVnd(amount) {
    const num = Number(amount || 0);
    return `${new Intl.NumberFormat('en-US').format(Math.round(num))} VND`;
}

function fmtDate(val) {
    if (!val) return '-';
    return String(val).replace('T', ' ').slice(0, 16);
}

function clearNode(node) {
    while (node && node.firstChild) {
        node.removeChild(node.firstChild);
    }
}

function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = String(text);
    return node;
}

function showMessage(containerId, kind, msg) {
    const box = document.getElementById(containerId);
    if (!box) return;
    box.className = `alert alert-${kind} py-2 small mt-2`;
    box.textContent = msg;
    box.classList.remove('d-none');
}

function createKpiCol(label, value, colorClass) {
    const col = el('div', 'col-6 col-md-3 col-lg-2');
    const card = el('div', 'mgr-card py-2 px-3 mb-0');
    card.appendChild(el('div', 'small text-secondary', label));
    card.appendChild(el('div', `h6 mb-0 fw-bold ${colorClass || 'text-white'}`, value));
    col.appendChild(card);
    return col;
}

// =========================================================================
// Page 1: Screening Cancellation & Incident Monitoring Dashboard
// =========================================================================

function getSelectedShowtimeIds() {
    const checks = document.querySelectorAll('#scShowtimesBody input[type="checkbox"]:checked');
    return Array.from(checks).map((c) => Number(c.value)).filter((n) => n > 0);
}

async function initScreeningCancellationPage() {
    const cinemaInput = document.getElementById('scCinemaId');
    const showtimesBody = document.getElementById('scShowtimesBody');
    const incidentSelector = document.getElementById('scIncidentSelector');

    try {
        const auth = await apiJson('/api/manager/authority-status');
        if (cinemaInput && !cinemaInput.value && auth?.cinemaId) {
            cinemaInput.value = auth.cinemaId;
        }
    } catch {
        // Ignore pre-fill error when Admin opens page globally
    }

    async function loadShowtimes() {
        clearNode(showtimesBody);
        try {
            const cId = cinemaInput?.value ? `?cinemaId=${encodeURIComponent(cinemaInput.value)}` : '';
            const list = await apiJson(`/api/manager/mass-incidents/showtimes${cId}`);
            if (!Array.isArray(list) || list.length === 0) {
                const tr = el('tr');
                const td = el('td', 'text-secondary small', 'No showtimes found for this cinema.');
                td.colSpan = 6;
                tr.appendChild(td);
                showtimesBody.appendChild(tr);
                return;
            }
            for (const st of list) {
                if (cinemaInput && !cinemaInput.value && st.cinemaId) {
                    cinemaInput.value = st.cinemaId;
                }
                const tr = el('tr');
                const tdChk = el('td');
                const chk = document.createElement('input');
                chk.type = 'checkbox';
                chk.className = 'form-check-input';
                chk.value = String(st.showtimeId);
                tdChk.appendChild(chk);
                tr.appendChild(tdChk);
                tr.appendChild(el('td', 'small', `#${st.showtimeId}`));
                tr.appendChild(el('td', 'small text-white', st.movieTitle || '-'));
                tr.appendChild(el('td', 'small', st.roomName || '-'));
                tr.appendChild(el('td', 'small', fmtDate(st.startAt)));
                const tdSt = el('td', 'small');
                const badge = el('span', st.status === 'CANCELLED' ? 'badge bg-danger' : 'badge bg-success', st.status);
                tdSt.appendChild(badge);
                tr.appendChild(tdSt);
                showtimesBody.appendChild(tr);
            }
        } catch (err) {
            showMessage('scFormMessage', 'danger', `Failed to load showtimes: ${err.message}`);
        }
    }

    async function loadIncidentsList(selectId) {
        if (!incidentSelector) return;
        try {
            const cId = cinemaInput?.value ? `?cinemaId=${encodeURIComponent(cinemaInput.value)}` : '';
            const list = await apiJson(`/api/manager/mass-incidents${cId}`);
            clearNode(incidentSelector);
            incidentSelector.appendChild(el('option', '', '-- Select Screening Cancellation Incident --')).value = '';
            for (const inc of list) {
                const opt = el('option', '', `${inc.incidentCode} • ${inc.title} (${inc.lifecycleStatus})`);
                opt.value = String(inc.incidentId);
                incidentSelector.appendChild(opt);
            }
            if (selectId) {
                incidentSelector.value = String(selectId);
            } else if (list.length > 0 && !incidentSelector.value) {
                incidentSelector.value = String(list[0].incidentId);
            }
            if (incidentSelector.value) {
                await loadDashboard(Number(incidentSelector.value));
            }
        } catch (err) {
            showMessage('scFormMessage', 'warning', `Unable to load incidents list: ${err.message}`);
        }
    }

    async function previewImpact() {
        const showtimeIds = getSelectedShowtimeIds();
        const cinemaId = Number(cinemaInput?.value || 0);
        if (!cinemaId || showtimeIds.length === 0) {
            showMessage('scFormMessage', 'warning', 'Please enter Cinema ID and select at least 1 showtime.');
            return;
        }
        try {
            const prev = await apiJson('/api/manager/mass-incidents/preview-impact', {
                method: 'POST',
                body: JSON.stringify({ cinemaId, showtimeIds })
            });
            const card = document.getElementById('scImpactPreviewCard');
            const metrics = document.getElementById('scImpactMetricsRow');
            const tbody = document.getElementById('scImpactBookingsBody');
            card.classList.remove('d-none');
            clearNode(metrics);
            metrics.appendChild(createKpiCol('Cancelled Showtimes', prev.affectedShowtimesCount, 'text-danger'));
            metrics.appendChild(createKpiCol('Paid Bookings', prev.affectedPaidBookingsCount, 'text-info'));
            metrics.appendChild(createKpiCol('Affected Tickets', prev.affectedTicketsCount, 'text-white'));
            metrics.appendChild(createKpiCol('F&B Refund / Excl.', `${prev.affectedFnbItemsCount} / ${prev.fnbCaseCDeliveredExcludedCount}`, 'text-warning'));
            metrics.appendChild(createKpiCol('Est. Cash Refund', fmtVnd(prev.estimatedTotalCashRefundVnd), 'text-success'));
            metrics.appendChild(createKpiCol('Recovery Voucher', fmtVnd(prev.estimatedVoucherRestoreVnd), 'text-info'));

            clearNode(tbody);
            for (const b of prev.bookings || []) {
                const tr = el('tr');
                tr.appendChild(el('td', 'small fw-semibold', b.bookingCode));
                tr.appendChild(el('td', 'small', `${b.customerName} (${b.customerEmail || '-'})`));
                tr.appendChild(el('td', 'small', b.ticketCount));
                tr.appendChild(el('td', 'small', `${b.fnbFulfillmentCase} (Eligible ${b.fnbEligibleItemCount}, Excl ${b.fnbDeliveredExcludedCount})`));
                tr.appendChild(el('td', 'small text-success', fmtVnd(b.totalEligibleCashVnd)));
                tr.appendChild(el('td', 'small text-info', fmtVnd(b.eligibleVoucherVnd)));
                tr.appendChild(el('td', 'small text-warning', fmtVnd(b.internalWasteCostVnd)));
                tr.appendChild(el('td', 'small', b.hasExistingActiveRefund ? `Linked #${b.existingRefundCode}` : 'Auto-create new'));
                tbody.appendChild(tr);
            }
            showMessage('scFormMessage', 'info', `Previewed impact for ${prev.affectedShowtimesCount} showtime(s) and ${prev.affectedPaidBookingsCount} eligible booking(s).`);
        } catch (err) {
            showMessage('scFormMessage', 'danger', `Impact preview error: ${err.message}`);
        }
    }

    async function confirmIncident() {
        const showtimeIds = getSelectedShowtimeIds();
        const cinemaId = Number(cinemaInput?.value || 0);
        if (!cinemaId || showtimeIds.length === 0) {
            showMessage('scFormMessage', 'warning', 'Please enter Cinema ID and select at least 1 showtime.');
            return;
        }
        const payload = {
            incidentType: document.getElementById('scIncidentType')?.value || 'SHOWTIME_CANCELLED',
            cinemaId,
            showtimeIds,
            causeClassification: document.getElementById('scCause')?.value || 'PROJECTOR_FAILURE',
            responsibleDepartment: document.getElementById('scDepartment')?.value || '',
            title: document.getElementById('scTitle')?.value || 'Cinema Screening Cancellation',
            discoveredAt: document.getElementById('scDiscoveredAt')?.value || null,
            evidenceUrl: document.getElementById('scEvidenceUrl')?.value || null,
            customerFacingExplanation: document.getElementById('scCustomerExplanation')?.value || 'Unforeseen technical issue at the cinema prevented the screening.',
            internalNotes: document.getElementById('scInternalNotes')?.value || '',
            autoGenerateRefundCases: document.getElementById('scAutoGenerateRefunds')?.checked !== false
        };
        try {
            const dash = await apiJson('/api/manager/mass-incidents/screening-cancellations', {
                method: 'POST',
                body: JSON.stringify(payload)
            });
            showMessage('scFormMessage', 'success', `Confirmed incident ${dash.overview.incidentCode}, cancelled showtime(s), and queued customer notifications.`);
            await loadShowtimes();
            await loadIncidentsList(dash.overview.incidentId);
        } catch (err) {
            showMessage('scFormMessage', 'danger', `Unable to confirm incident: ${err.message}`);
        }
    }

    async function loadDashboard(incidentId) {
        if (!incidentId) return;
        const dash = await apiJson(`/api/manager/mass-incidents/${incidentId}/dashboard`);
        const ov = dash.overview || {};
        const kpiHeader = document.getElementById('scKpiHeader');
        clearNode(kpiHeader);
        kpiHeader.appendChild(createKpiCol('Incident Status', ov.lifecycleStatus || '-', 'text-warning'));
        kpiHeader.appendChild(createKpiCol('Early Notice (min)', ov.noticeMinutesBeforeShowtime ?? '-', 'text-info'));
        kpiHeader.appendChild(createKpiCol('Bookings / Cust.', `${ov.affectedBookingsCount} / ${dash.affectedCustomersCount}`, 'text-white'));
        kpiHeader.appendChild(createKpiCol('Email Sent / Fail', `${ov.emailsSentCount} / ${ov.emailsFailedCount}`, 'text-info'));
        kpiHeader.appendChild(createKpiCol('Payout OK / Fail', `${dash.payoutsSucceededCount} / ${dash.payoutsFailedCount}`, 'text-success'));
        kpiHeader.appendChild(createKpiCol('Cash / Voucher / Waste', `${fmtVnd(ov.totalCashRefundedVnd)} | ${fmtVnd(ov.totalVoucherRestoredVnd)} | ${fmtVnd(ov.internalWasteCostVnd)}`, 'text-danger'));

        const ovDiv = document.getElementById('scOverviewDetail');
        clearNode(ovDiv);
        ovDiv.appendChild(el('p', 'mb-1', `Incident Code: ${ov.incidentCode} | Type: ${ov.incidentType} | Cinema: ${ov.cinemaName || '-'}`));
        ovDiv.appendChild(el('p', 'mb-1', `Customer Explanation: ${ov.customerFacingExplanation || '-'}`));
        ovDiv.appendChild(el('p', 'mb-0 text-secondary', `Responsible Department: ${ov.responsibleDepartment || '-'} | Internal Notes: ${ov.internalNotes || '-'}`));

        const bBody = document.getElementById('scDashBookingsBody');
        clearNode(bBody);
        for (const b of dash.affectedBookings || []) {
            const tr = el('tr');
            tr.appendChild(el('td', 'small fw-semibold', b.bookingCode));
            tr.appendChild(el('td', 'small', `${b.customerName} (${b.customerEmail || '-'})`));
            tr.appendChild(el('td', 'small', b.ticketCount));
            tr.appendChild(el('td', 'small', b.fnbFulfillmentCase));
            tr.appendChild(el('td', 'small text-success', fmtVnd(b.totalEligibleCashVnd)));
            tr.appendChild(el('td', 'small text-info', fmtVnd(b.eligibleVoucherVnd)));
            tr.appendChild(el('td', 'small', b.existingRefundCode ? `${b.existingRefundCode} (${b.existingRefundStatus})` : '-'));
            bBody.appendChild(tr);
        }

        const fillRefundTab = (tbodyId, rows) => {
            const tbody = document.getElementById(tbodyId);
            clearNode(tbody);
            for (const r of rows || []) {
                const tr = el('tr');
                tr.appendChild(el('td', 'small fw-semibold', r.requestCode));
                tr.appendChild(el('td', 'small', r.bookingCode));
                tr.appendChild(el('td', 'small', r.customerName));
                tr.appendChild(el('td', 'small text-success', fmtVnd(r.eligibleCashVnd)));
                tr.appendChild(el('td', 'small text-info', fmtVnd(r.eligibleVoucherVnd)));
                tr.appendChild(el('td', 'small', r.requestStatus));
                tr.appendChild(el('td', 'small', r.payoutStatus));
                tbody.appendChild(tr);
            }
        };
        fillRefundTab('scDashTicketsBody', dash.ticketRefunds);
        fillRefundTab('scDashFnbBody', dash.fnbRefunds);

        const eBody = document.getElementById('scDashEmailsBody');
        clearNode(eBody);
        for (const e of dash.emailDelivery || []) {
            const tr = el('tr');
            tr.appendChild(el('td', 'small', e.bookingCode || '-'));
            tr.appendChild(el('td', 'small', e.recipientEmail));
            tr.appendChild(el('td', 'small', `${e.emailType} (${e.templateVersion || '-'})`));
            tr.appendChild(el('td', 'small', e.status));
            tr.appendChild(el('td', 'small', e.retryCount));
            tr.appendChild(el('td', 'small', fmtDate(e.lastAttemptAt || e.sentAt)));
            tr.appendChild(el('td', 'small text-danger', e.lastError || '-'));
            eBody.appendChild(tr);
        }

        const pBody = document.getElementById('scDashPayoutsBody');
        clearNode(pBody);
        for (const p of dash.payoutResults || []) {
            const tr = el('tr');
            tr.appendChild(el('td', 'small fw-semibold', p.requestCode));
            tr.appendChild(el('td', 'small', p.bookingCode));
            tr.appendChild(el('td', 'small text-success', fmtVnd(p.approvedCashVnd)));
            tr.appendChild(el('td', 'small', p.payoutStatus));
            tr.appendChild(el('td', 'small', p.payoutReferenceId || '-'));
            tr.appendChild(el('td', 'small text-info', p.voucherRestored ? `${p.restoredVoucherCode} (${fmtVnd(p.restoredVoucherAmount)})` : 'Awaiting payout completion'));
            tr.appendChild(el('td', 'small text-danger', p.lastPayoutError || '-'));
            pBody.appendChild(tr);
        }

        const aBody = document.getElementById('scDashAuditBody');
        clearNode(aBody);
        for (const a of dash.auditHistory || []) {
            const tr = el('tr');
            tr.appendChild(el('td', 'small', fmtDate(a.createdAt)));
            tr.appendChild(el('td', 'small fw-semibold', a.eventType));
            tr.appendChild(el('td', 'small', `${a.actorRole || '-'} (#${a.actorUserId || '-'})`));
            tr.appendChild(el('td', 'small text-secondary', a.detailsJson || '{}'));
            aBody.appendChild(tr);
        }
    }

    document.getElementById('btnScLoadShowtimes')?.addEventListener('click', loadShowtimes);
    document.getElementById('btnScPreviewImpact')?.addEventListener('click', previewImpact);
    document.getElementById('btnScConfirmIncident')?.addEventListener('click', confirmIncident);
    document.getElementById('btnScRefreshDashboard')?.addEventListener('click', () => {
        if (incidentSelector?.value) loadDashboard(Number(incidentSelector.value));
    });
    incidentSelector?.addEventListener('change', () => {
        if (incidentSelector.value) loadDashboard(Number(incidentSelector.value));
    });
    document.getElementById('btnScGenerateMissingRefunds')?.addEventListener('click', async () => {
        if (!incidentSelector?.value) return;
        const res = await apiJson(`/api/manager/mass-incidents/${incidentSelector.value}/generate-refunds`, { method: 'POST' });
        showMessage('scFormMessage', 'success', `Created ${res.createdCount}, linked ${res.linkedExistingCount}, skipped already refunded ${res.skippedAlreadyRefundedCount}.`);
        await loadDashboard(Number(incidentSelector.value));
    });
    document.getElementById('btnScRetryFailedEmails')?.addEventListener('click', async () => {
        if (!incidentSelector?.value) return;
        const res = await apiJson(`/api/manager/mass-incidents/${incidentSelector.value}/retry-failed-emails`, { method: 'POST' });
        showMessage('scFormMessage', 'info', `Requeued ${res.requeuedCount} failed email(s) (skipped ${res.alreadySentSkipped} already sent).`);
        await loadDashboard(Number(incidentSelector.value));
    });

    await loadShowtimes();
    await loadIncidentsList();
}

// =========================================================================
// Page 2: Bulk Refund Processing Console
// =========================================================================

async function initBulkRefundsPage() {
    const tbody = document.getElementById('bulkRefundTableBody');
    let currentRows = [];

    function buildFilterQuery() {
        const params = new URLSearchParams();
        const add = (id, key) => {
            const v = document.getElementById(id)?.value?.trim();
            if (v) params.set(key, v);
        };
        add('bulkFilterIncidentId', 'incidentId');
        add('bulkFilterCinemaId', 'cinemaId');
        add('bulkFilterMovieId', 'movieId');
        add('bulkFilterShowtimeId', 'showtimeId');
        add('bulkFilterRefundStatus', 'refundStatus');
        add('bulkFilterPayoutStatus', 'payoutStatus');
        add('bulkFilterCategory', 'itemCategory');
        add('bulkFilterEmailStatus', 'emailStatus');
        add('bulkFilterSearch', 'search');
        params.set('size', '100');
        return params.toString();
    }

    function selectedIds() {
        return Array.from(document.querySelectorAll('#bulkRefundTableBody input.bulk-row-chk:checked'))
            .map((c) => Number(c.value)).filter((n) => n > 0);
    }

    async function loadRows() {
        clearNode(tbody);
        try {
            const page = await apiJson(`/api/manager/refunds/bulk?${buildFilterQuery()}`);
            currentRows = page?.content || [];
            if (currentRows.length === 0) {
                const tr = el('tr');
                const td = el('td', 'text-secondary small', 'No refund cases match the selected filters.');
                td.colSpan = 10;
                tr.appendChild(td);
                tbody.appendChild(tr);
                return;
            }
            for (const r of currentRows) {
                const tr = el('tr');
                const tdChk = el('td');
                const chk = document.createElement('input');
                chk.type = 'checkbox';
                chk.className = 'form-check-input bulk-row-chk';
                chk.value = String(r.refundRequestId);
                tdChk.appendChild(chk);
                tr.appendChild(tdChk);
                tr.appendChild(el('td', 'small fw-semibold text-white', r.requestCode));
                tr.appendChild(el('td', 'small', r.bookingCode || '-'));
                tr.appendChild(el('td', 'small', `${r.customerName} (${r.purchaseEmail || '-'})`));
                tr.appendChild(el('td', 'small', `${r.cinemaName || '-'} • ${r.showtimeLabel || '-'}`));
                tr.appendChild(el('td', 'small', r.categoryLabel || '-'));
                tr.appendChild(el('td', 'small text-success', `${fmtVnd(r.eligibleCashVnd)} / V:${fmtVnd(r.eligibleVoucherVnd)}`));
                tr.appendChild(el('td', 'small', r.requestStatus));
                tr.appendChild(el('td', 'small', `${r.payoutStatus || 'NONE'} (${r.bankDetailsAvailable ? r.maskedBankAccount : 'No Bank Account'})`));
                tr.appendChild(el('td', 'small', r.emailDeliveryStatus || 'NONE'));
                tbody.appendChild(tr);
            }
        } catch (err) {
            showMessage('bulkStatusAlert', 'danger', `Failed to load bulk refund cases: ${err.message}`);
        }
    }

    document.getElementById('bulkMasterCheckbox')?.addEventListener('change', (ev) => {
        const checked = !!ev.target.checked;
        document.querySelectorAll('#bulkRefundTableBody input.bulk-row-chk').forEach((c) => { c.checked = checked; });
    });

    document.getElementById('btnBulkSelectAll')?.addEventListener('click', () => {
        const all = document.querySelectorAll('#bulkRefundTableBody input.bulk-row-chk');
        const anyUnchecked = Array.from(all).some((c) => !c.checked);
        all.forEach((c) => { c.checked = anyUnchecked; });
    });

    document.getElementById('btnBulkSearch')?.addEventListener('click', loadRows);

    document.getElementById('btnBulkValidate')?.addEventListener('click', async () => {
        const ids = selectedIds();
        if (ids.length === 0) return showMessage('bulkStatusAlert', 'warning', 'Please select at least 1 case.');
        try {
            const res = await apiJson('/api/manager/refunds/bulk/validate', {
                method: 'POST',
                body: JSON.stringify({ refundRequestIds: ids })
            });
            showMessage('bulkStatusAlert', 'info', `Validation completed: ${res.validOrSucceededCount} valid, ${res.skippedOrFailedCount} ineligible.`);
        } catch (err) {
            showMessage('bulkStatusAlert', 'danger', `Validation failed: ${err.message}`);
        }
    });

    document.getElementById('btnBulkApprove')?.addEventListener('click', async () => {
        const ids = selectedIds();
        if (ids.length === 0) return showMessage('bulkStatusAlert', 'warning', 'Please select at least 1 case to approve.');
        try {
            const res = await apiJson('/api/manager/refunds/bulk/approve', {
                method: 'POST',
                body: JSON.stringify({ refundRequestIds: ids, note: 'Bulk approved from Bulk Processing Console' })
            });
            showMessage('bulkStatusAlert', 'success', `Bulk Approve: ${res.validOrSucceededCount} succeeded, ${res.skippedOrFailedCount} skipped (eligible cases were not rolled back).`);
            await loadRows();
        } catch (err) {
            showMessage('bulkStatusAlert', 'danger', `Bulk Approve error: ${err.message}`);
        }
    });

    document.getElementById('btnBulkRetryEmails')?.addEventListener('click', async () => {
        const incId = Number(document.getElementById('bulkFilterIncidentId')?.value || 0);
        if (!incId) return showMessage('bulkStatusAlert', 'warning', 'Enter an Incident ID in the filter to retry failed incident emails.');
        try {
            const res = await apiJson(`/api/manager/mass-incidents/${incId}/retry-failed-emails`, { method: 'POST' });
            showMessage('bulkStatusAlert', 'info', `Requeued ${res.requeuedCount} failed email(s).`);
            await loadRows();
        } catch (err) {
            showMessage('bulkStatusAlert', 'danger', `Retry emails error: ${err.message}`);
        }
    });

    document.getElementById('btnBulkExportCsv')?.addEventListener('click', () => {
        window.location.href = `/api/manager/refunds/bulk/export?${buildFilterQuery()}`;
    });

    const modal = document.getElementById('bulkPayoutPreviewModal');
    let lastPreviewIds = [];
    let lastPreviewTotal = 0;

    document.getElementById('btnBulkPreviewPayout')?.addEventListener('click', async () => {
        const ids = selectedIds();
        if (ids.length === 0) return showMessage('bulkStatusAlert', 'warning', 'Please select at least 1 case to preview payout.');
        try {
            const prev = await apiJson('/api/manager/refunds/payout/batch-preview', {
                method: 'POST',
                body: JSON.stringify({ refundRequestIds: ids })
            });
            lastPreviewIds = (prev.eligibleItems || []).map((i) => i.refundRequestId);
            lastPreviewTotal = Number(prev.totalAmountVnd || 0);
            document.getElementById('bulkPayoutSummaryText').textContent =
                `Eligible: ${prev.eligibleCount} | Ineligible: ${prev.ineligibleCount} | Est. Total Payout: ${fmtVnd(prev.totalAmountVnd)}`;
            const pBody = document.getElementById('bulkPayoutPreviewBody');
            clearNode(pBody);
            for (const item of [...(prev.eligibleItems || []), ...(prev.ineligibleItems || [])]) {
                const tr = el('tr');
                tr.appendChild(el('td', 'small fw-semibold', item.requestCode));
                tr.appendChild(el('td', 'small', item.customerName || '-'));
                tr.appendChild(el('td', 'small', `${item.toBankName || '-'} ${item.toAccountNumberMasked || ''}`));
                tr.appendChild(el('td', 'small text-success', fmtVnd(item.amountVnd)));
                tr.appendChild(el('td', item.eligible ? 'small text-success' : 'small text-danger',
                    item.eligible ? 'Ready for PayOS Payout' : (item.ineligibleReasons || []).join('; ')));
                pBody.appendChild(tr);
            }
            modal.classList.remove('d-none');
        } catch (err) {
            showMessage('bulkStatusAlert', 'danger', `Batch Payout preview error: ${err.message}`);
        }
    });

    document.getElementById('btnBulkPayoutCancel')?.addEventListener('click', () => {
        modal.classList.add('d-none');
    });

    document.getElementById('btnBulkPayoutConfirm')?.addEventListener('click', async () => {
        if (lastPreviewIds.length === 0) {
            modal.classList.add('d-none');
            return showMessage('bulkStatusAlert', 'warning', 'No eligible cases in this batch to execute payout.');
        }
        try {
            const res = await apiJson('/api/manager/refunds/payout/batch-approve', {
                method: 'POST',
                body: JSON.stringify({
                    refundRequestIds: lastPreviewIds,
                    expectedTotalVnd: lastPreviewTotal,
                    strictTotalMatch: true,
                    note: document.getElementById('bulkPayoutNoteInput')?.value || 'Controlled Bulk Payout'
                })
            });
            modal.classList.add('d-none');
            showMessage('bulkStatusAlert', 'success',
                `Batch ${res.batchCode}: Succeeded ${res.succeededCount}, Processing ${res.processingCount}, UNKNOWN ${res.unknownOutcomeCount ?? 0}, Failed ${res.failedCount}, Skipped ${res.skippedCount}.`);
            await loadRows();
        } catch (err) {
            showMessage('bulkStatusAlert', 'danger', `Batch Payout execution error: ${err.message}`);
        }
    });

    await loadRows();
}

document.addEventListener('DOMContentLoaded', () => {
    const root = document.getElementById('massIncidentRoot');
    if (!root) return;
    const mode = root.getAttribute('data-page-mode');
    if (mode === 'screening-cancellation') {
        initScreeningCancellationPage();
    } else if (mode === 'bulk-refunds') {
        initBulkRefundsPage();
    }
});
