# Stage 13 — Refund Management UI/UX Redesign, Modal System, Financial Calculation Fix & Audit

**Date:** `2026-12-02`
**Status:** `PASS` (Frontend 11 suites: `43/43 PASS`; Core Backend Refund UI/Modal/Financial/Mass-Incident Suites: `12/12 PASS`; Live HTTP Routes Probed; Historical Stage 1/2 legacy tests noted below)

---

## 1. Section 10 Financial Calculation Defect — Root Cause & Live Database Audit

### Live Database Evidence (`box_cinema`)
- **Booking:** `#69` (`BOX-20261201-3926`), `total_amount = 39000.00`, `service_fee = 0.00`, `discount_amount = 0.00`, `booking_status = REFUNDED`.
- **Payment:** `#21`, `paid_amt = 39000.00`, `payment_status = PAID`.
- **Refund Requests on Booking #69:**
  - `RFD-20261201-1554` (`id = 69`): `CANCELLED`, `0.00`.
  - `RFD-20261201-7208` (`id = 70`): `COMPLETED` / `payout_status = SUCCEEDED`, `39000.00`.
- **Payout & Ledger Verification:**
  - `payos_payout_transactions`: `id = 52` (`RFD-70-A7`, `batch_07f3d34009a442d289652859e5f26ebd`, `39000`, `SUCCEEDED`); `id = 46..51` (`A1..A6`) were prior `FAILED` attempts.
  - `refund_financial_ledger`: 1 `REFUND_RESERVATION`, 6 `PAYOUT_FAILED`, 1 `PAYOUT_SUCCEEDED`.
  - **Audit conclusion:** **No duplicate payout and no over-refund occurred** on `BOX-20261201-3926`.

### Root Cause
`PayOsPayoutTransactionRepository.sumCommittedOrInFlightAmountByBookingId(bookingId)` summed all `PENDING`, `PROCESSING`, and `SUCCEEDED` payout transactions on the booking **without excluding `excludeRefundRequestId`**. Consequently, `PayoutEligibilityService.computeCommittedOrApprovedAmountExcluding(bookingId, req.getId())` included request #70's own `39,000 VND` payout inside `previouslyRefundedCashVnd`, causing the UI to display contradictory figures: `Previously Refunded Cash: 39,000 VND` and `Max Cash Cap: 0 VND` alongside a `39,000 VND` completed refund.

### Backend Fix
- `PayOsPayoutTransactionRepository`: added `sumSucceededAmountByBookingIdExcludingRequest(bookingId, excludeRefundRequestId)` and `sumInFlightAmountByBookingIdExcludingRequest(bookingId, excludeRefundRequestId)`.
- `PayoutEligibilityService`: fixed `computeCommittedOrApprovedAmountExcluding`, added `BookingFinancialSummary` and `computeBookingFinancialSummary(bookingId, excludeRefundRequestId, currentPayoutAmountVnd)` cleanly separating:
  - `originalSettledAmountVnd` (`39,000`)
  - `previouslyRefundedCashVnd` (`0` for the first/only refund)
  - `activeReservationsCashVnd` (`0`)
  - `remainingRefundableBeforeCurrentVnd` (`39,000`)
  - `remainingRefundableAfterCurrentVnd` (`0` after `39,000` payout)
  - `currentPayoutAmountVnd` (`39,000`)
- `RefundService` + `RefundRequestDetailDto`: populated booking-level financial breakdown, item-level `previouslyCompensatedQuantity`, `previouslyRefundedCashAmount`, `activeReservedCashAmount`, `remainingRefundableCashAmount`, `fulfillmentStatus`, `emailDeliveryStatus`, `latestEmailSentAt`, `latestEmailError`, `slaStatus`, `customerUserId`, `customerAccountStatus`, `customerRelatedRefundCount`, `bookingStatus`, `bookingPaymentStatus`, `ticketCheckInSummary`, `fnbOrderCount`, and `evidenceFiles` (`EvidenceFileDto`). Internal notes/errors/logs are masked when `!includeInternal`.

---

## 2. UI/UX Redesign, Design System, Modals & Dedicated Detail Pages

- **Design Tokens & Dark Theme (`static/css/refund-ui.css`):** Preserved BOX Cinema's dark Bootstrap 5 palette (`#0f131a`–`#161b22`), unified `.rfd-badge*` semantic colors (green, amber, red, blue, gray — always paired with explicit text labels), `.rfd-status-strip`, `.rfd-item-card`, `.rfd-timeline-item`, `.rfd-modal-shell` / header / body / footer, and full-screen mobile modal adaptation.
- **Reusable DOM-Safe Modal System (`static/js/modules/refund-modals.js`):** 9 real-backend modals built exclusively via safe DOM APIs (zero `innerHTML`, `outerHTML`, `insertAdjacentHTML`, `document.write`, or `eval`):
  1. `openCustomerProfileModal` (`GET .../customer-profile`)
  2. `openBookingDetailsModal` (`GET .../booking-details`)
  3. `openFinancialBreakdownModal`
  4. `openEvidenceViewerModal` (images + inline PDF iframe preview + metadata + download)
  5. `openApproveRefundModal`
  6. `openRejectRefundModal`
  7. `openRequestMoreInfoModal`
  8. `openPayoutResultModal` (batch/single summary + `UNKNOWN` manual reconciliation guard)
  9. `openActivityHistoryModal` (`GET .../activity`)
- **Dedicated Refund Detail Pages (`/manager/refunds/{id}`, `/admin/refunds/{id}`):**
  - `templates/manager/refund-detail.html`, `templates/admin/refund-detail.html`, and `static/js/modules/refund-detail-page.js`: 9-section full-page workspace featuring sticky status strip, corrected Financial Breakdown, Booking & Customer context (with Customer Profile & Booking Details modals), Refunded Tickets & F&B Items, Voucher & Compensation Separation, Evidence Preview & PDF support, PayOS Payout Execution / Live Confirmation Modal, Email Delivery & SLA, and Audit / Activity Timeline.
  - Admin page additionally provides Takeover Governance (`Admin Takeover` modal) and hides operational mutations while Cinema Manager is active (`MONITORING_ONLY` / active Manager policy).
- **Dashboard & Cross-Module Integration:**
  - `templates/admin/refunds.html`, `templates/manager/dashboard.html`, `static/js/modules/refund-ops.js`: 9-KPI summary bar (`#mgrOvTotalRequests`, `#mgrOvFailedUnknown`), filter drawer (`#opsRefundMethodFilter`, `#opsRefundAppealFilter`, `#opsSortSelect`, `#btnOpsClearFilters`, `#btnOpsExportCsv`), unified 12-column table linking to `/admin|manager/refunds/{id}`, corrected detail financial labels in `#opsRefundDetailPanel`, and CSV export (`.../export.csv` with formula-injection sanitization).
  - Linked `refund-ui.css` into `manager/screening-cancellation.html`, `manager/bulk-refunds.html`, `customer/refund-appeal.html`, and `customer/appeal-detail.html`; updated `customer/refund-detail.html`, `customer/refund-appeal.html`, `EvidenceMalwareScanner`, `EvidenceStorageService`, and `RefundEvidenceApiController` for safe PDF evidence upload/preview (`%PDF-`, active JS/launch rejection); updated `customer-refunds.js` with independent Refund/Payout/Voucher badges and `openEvidenceViewerModal`.

---

## 3. Verification Results (Latest Runs)

| Suite / Command | Result | Details |
|---|---|---|
| Frontend 11 Suites (`node --test ... refund-modals-and-detail.test.mjs` + all 10 prior suites) | **PASS** | `43/43` tests passed, `0` failed, `0` cancelled, `0` skipped. Zero unsafe DOM sinks (`innerHTML` etc.) across all JS/HTML files. |
| Core Backend Suites (`mvn -o test "-Dtest=RefundFinancialCalculationAndModalApiTest,MassIncidentShowtimeCancellationIntegrationTest,FinalRefundUserJourneysIntegrationTest"`) | **PASS** | `12/12` tests passed, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESS`). Verifies Section 10 `39,000 VND` fix, multi-refund `120,000 VND` cap math, RBAC/cinema isolation (`403` cross-cinema Manager & Customer on ops modal/export/detail endpoints). |
| Legacy Stage 1/2 Suites (`mvn -o test "-Dtest=PayOsPayoutAndRefundFullAuditIntegrationTest,Stage2GovernanceLimitsAppealsSecurityTest"`) | **FAIL** *(pre-existing Stage 5 authority drift)* | `11` run, `6` failures, `1` error (`0` skipped). Failed assertions call Admin `/payout/approve` or Admin `/appeals/.../decide` without Takeover on an active-Manager cinema (`403` under Stage 5 Manager Full Authority) or assert legacy `500,000 VND` Manager limit. No regression from Stage 13 UI/financial edits. |
| Real PayOS Live Payout Trigger | **NOT RUN** *(by safety constraint)* | Live PayOS disbursement is intentionally guarded behind the Live Confirmation modal and never triggered automatically. |
| Schema Migrations | **No migration required** | Existing production/test schemas (`box_cinema`, `box_cinema_test`) reused without DDL alterations. |
