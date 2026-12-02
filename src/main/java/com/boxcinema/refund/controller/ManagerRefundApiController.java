package com.boxcinema.refund.controller;

import com.boxcinema.common.util.SecurityContextUtils;
import com.boxcinema.refund.dto.*;
import com.boxcinema.refund.service.IncidentService;
import com.boxcinema.refund.service.RefundAppealService;
import com.boxcinema.refund.service.RefundLimitService;
import com.boxcinema.refund.service.RefundService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class ManagerRefundApiController {

    private final RefundService refundService;
    private final IncidentService incidentService;

    @Autowired(required = false)
    private RefundLimitService refundLimitService;

    @Autowired(required = false)
    private RefundAppealService refundAppealService;

    @Autowired(required = false)
    private com.boxcinema.refund.service.PayOsPayoutService payOsPayoutService;

    @Autowired(required = false)
    private com.boxcinema.refund.service.CinemaRefundAuthorityService cinemaRefundAuthorityService;

    @Autowired(required = false)
    private com.boxcinema.refund.service.LivePayoutGate livePayoutGate;

    public ManagerRefundApiController(RefundService refundService, IncidentService incidentService) {
        this.refundService = refundService;
        this.incidentService = incidentService;
    }

    @GetMapping("/refunds/overview")
    public ResponseEntity<Map<String, Object>> getManagerOverview() {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.getManagerRefundOverview(userId));
    }

    @GetMapping("/refunds")
    public ResponseEntity<Page<RefundRequestDetailDto>> listBranchRefunds(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String payoutStatus,
            @RequestParam(required = false) String reasonCategory,
            @RequestParam(required = false) String itemCategory,
            @RequestParam(required = false) Boolean hasIncident,
            @RequestParam(required = false) String refundMethod,
            @RequestParam(required = false) String appealStatus,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.listRefundRequestsFiltered(
                null, status, payoutStatus, reasonCategory, null,
                minAmount, maxAmount, RefundService.parseDateTimeBound(fromDate, false), RefundService.parseDateTimeBound(toDate, true),
                itemCategory, hasIncident, refundMethod, appealStatus, sortBy, sortDir, search, page, size, userId));
    }

    @GetMapping(value = "/refunds/export.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<String> exportBranchRefundsCsv(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String payoutStatus,
            @RequestParam(required = false) String reasonCategory,
            @RequestParam(required = false) String itemCategory,
            @RequestParam(required = false) Boolean hasIncident,
            @RequestParam(required = false) String refundMethod,
            @RequestParam(required = false) String appealStatus,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String search) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String csv = refundService.exportRefundsCsv(
                null, status, payoutStatus, reasonCategory, null,
                minAmount, maxAmount, RefundService.parseDateTimeBound(fromDate, false), RefundService.parseDateTimeBound(toDate, true),
                itemCategory, hasIncident, refundMethod, appealStatus, sortBy, sortDir, search, userId);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"branch-refunds-export.csv\"")
                .body(csv);
    }

    @GetMapping("/refunds/{id}/customer-profile")
    public ResponseEntity<Map<String, Object>> getRefundCustomerProfile(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.getCustomerProfileContextForRefund(id, userId));
    }

    @GetMapping("/refunds/{id}/booking-details")
    public ResponseEntity<Map<String, Object>> getRefundBookingDetails(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.getBookingDetailsContextForRefund(id, userId));
    }

    @GetMapping("/refunds/{id}/activity")
    public ResponseEntity<List<Map<String, Object>>> getRefundActivityTimeline(
            @PathVariable Long id,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.getActivityTimelineForRefund(
                id, category, search, RefundService.parseDateTimeBound(fromDate, false), RefundService.parseDateTimeBound(toDate, true), userId));
    }

    @GetMapping("/refunds/{id}")
    public ResponseEntity<RefundRequestDetailDto> getRefundDetail(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.getRefundDetailForStaffOrManager(id, userId));
    }

    @PostMapping("/refunds/{id}/review")
    public ResponseEntity<RefundRequestDetailDto> reviewRefund(
            @PathVariable Long id,
            @RequestBody RefundReviewRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.reviewRefundRequest(id, request, userId));
    }

    @GetMapping("/authority-status")
    public ResponseEntity<Map<String, Object>> getAuthorityStatus() {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cinemaRefundAuthorityService != null
                ? cinemaRefundAuthorityService.getActorAuthorityStatus(userId)
                : Map.of("fullOperationalAuthority", true, "internalApprovalLimitsEnabled", false));
    }

    @GetMapping("/refunds/payout-queue")
    public ResponseEntity<Page<RefundRequestDetailDto>> listPayoutQueue(
            @RequestParam(required = false) String reasonCategory,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.listAdminPayoutQueue(
                null, reasonCategory, null, minAmount, maxAmount,
                RefundService.parseDateTimeBound(fromDate, false), RefundService.parseDateTimeBound(toDate, true),
                search, page, size, userId));
    }

    @GetMapping("/refunds/{id}/payout/preview")
    public ResponseEntity<BatchPayoutPreviewDto> previewSinglePayout(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.previewBatchPayout(List.of(id), userId));
    }

    @PostMapping("/refunds/{id}/payout/assess-fee")
    public ResponseEntity<com.boxcinema.refund.provider.PayoutFeeAssessment> assessSinglePayoutFee(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.assessSinglePayoutFeePreflight(id, userId));
    }

    @PostMapping("/refunds/{id}/payout/approve")
    public ResponseEntity<RefundRequestDetailDto> approveSinglePayout(
            @PathVariable Long id,
            @RequestBody(required = false) PayoutDecisionRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        if (livePayoutGate != null && payOsPayoutService != null && payOsPayoutService.isAdminLiveGateEnforced()
                && !livePayoutGate.hasAnyDispatchAuthorization(id)) {
            throw new com.boxcinema.common.exception.BusinessException(HttpStatus.CONFLICT, "LIVE_CONFIRMATION_REQUIRED",
                    "Live payout requires the live confirmation step before dispatch.");
        }
        String note = request != null ? request.getNote() : null;
        return ResponseEntity.ok(refundService.approveSinglePayout(id, note, null, null, userId));
    }

    @PostMapping("/refunds/{id}/payout/reject")
    public ResponseEntity<RefundRequestDetailDto> rejectSinglePayout(
            @PathVariable Long id,
            @RequestBody(required = false) PayoutDecisionRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String reason = request != null && request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason() : (request != null ? request.getNote() : null);
        return ResponseEntity.ok(refundService.rejectSinglePayout(id, reason, userId));
    }

    @PostMapping("/refunds/{id}/payout/hold-for-reverify")
    public ResponseEntity<RefundRequestDetailDto> holdForReverify(
            @PathVariable Long id,
            @RequestBody(required = false) PayoutDecisionRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String reason = request != null && request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason() : (request != null ? request.getNote() : null);
        return ResponseEntity.ok(refundService.holdPayoutForReverify(id, reason, userId));
    }

    @PostMapping("/refunds/{id}/deadline-exception")
    public ResponseEntity<RefundRequestDetailDto> grantDeadlineException(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String reason = body != null ? body.get("reason") : null;
        return ResponseEntity.ok(refundService.grantDeadlineException(id, reason, userId));
    }

    @PostMapping("/refunds/{id}/retry-payout")
    public ResponseEntity<RefundRequestDetailDto> retryPayout(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.retryPayoutOnly(id, userId));
    }

    @PostMapping("/refunds/{id}/retry-voucher")
    public ResponseEntity<RefundRequestDetailDto> retryVoucher(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.retryVoucherOnly(id, userId));
    }

    @GetMapping("/incidents")
    public ResponseEntity<Page<IncidentResponseDto>> listBranchIncidents(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String group,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(incidentService.listIncidents(null, status, group, page, size, userId));
    }

    @GetMapping("/incidents/{id}")
    public ResponseEntity<IncidentResponseDto> getIncident(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(incidentService.getIncident(id, userId));
    }

    @PostMapping("/incidents")
    public ResponseEntity<IncidentResponseDto> createIncident(@RequestBody IncidentCreateRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.createIncident(request, userId));
    }

    @PutMapping("/incidents/{id}")
    public ResponseEntity<IncidentResponseDto> updateIncident(
            @PathVariable Long id,
            @RequestBody IncidentUpdateRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(incidentService.updateIncident(id, request, userId));
    }

    @PatchMapping("/incidents/{id}/customer-notified")
    public ResponseEntity<IncidentResponseDto> updateCustomerNotifiedAt(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String raw = body != null ? body.get("customerNotifiedAt") : null;
        LocalDateTime notifiedAt = (raw != null && !raw.isBlank()) ? LocalDateTime.parse(raw.trim()) : null;
        return ResponseEntity.ok(incidentService.updateCustomerNotifiedAt(id, notifiedAt, userId));
    }

    @DeleteMapping("/incidents/{id}")
    public ResponseEntity<Void> deleteIncident(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        incidentService.deleteIncident(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/incidents/{id}/verify")
    public ResponseEntity<IncidentResponseDto> verifyIncident(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String decision = body != null ? body.get("decision") : null;
        String note = body != null ? body.get("note") : null;
        return ResponseEntity.ok(incidentService.verifyByManager(id, decision, note, userId));
    }

    @GetMapping("/refunds/limits")
    public ResponseEntity<List<RefundLimitConfigDto>> listRefundLimitConfigs() {
        return ResponseEntity.ok(refundLimitService.getAllLimitConfigs());
    }

    @GetMapping("/refunds/limits/summary")
    public ResponseEntity<RefundLimitSummaryDto> getRefundLimitSummary(
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) Long incidentId,
            @RequestParam(required = false) String date) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        LocalDate parsedDate = (date != null && !date.isBlank()) ? LocalDate.parse(date.trim()) : null;
        return ResponseEntity.ok(refundLimitService.getQuotaSummary(cinemaId, userId, incidentId, parsedDate));
    }

    @GetMapping("/refunds/appeals")
    public ResponseEntity<List<RefundAppealResponseDto>> listBranchAppeals(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundAppealService.getAppealQueueForManagerOrAdmin(
                userId, null, status, search,
                RefundService.parseDateTimeBound(fromDate, false),
                RefundService.parseDateTimeBound(toDate, true)));
    }

    @GetMapping("/refunds/{id}/audit-logs")
    public ResponseEntity<List<com.boxcinema.common.entity.RefundAuditLog>> getRefundAuditLogs(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.listAuditLogsForRefund(id, userId));
    }

    @GetMapping("/refunds/appeals/{appealId}")
    public ResponseEntity<RefundAppealResponseDto> getAppealDetail(@PathVariable Long appealId) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundAppealService.getAppealDetail(appealId, userId));
    }

    @PostMapping("/refunds/appeals/{appealId}/start-review")
    public ResponseEntity<RefundAppealResponseDto> startAppealReview(@PathVariable Long appealId) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundAppealService.startAppealReview(appealId, userId));
    }

    @PostMapping({"/refunds/appeals/{appealId}/decide", "/refunds/appeals/{appealId}/decision"})
    public ResponseEntity<RefundAppealResponseDto> decideAppeal(
            @PathVariable Long appealId,
            @RequestBody RefundAppealDecisionRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundAppealService.decideAppeal(appealId, request, userId));
    }

    @GetMapping("/payouts")
    public ResponseEntity<Page<PayoutTransactionDetailDto>> listPayoutTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String batchCode,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.listPayoutTransactions(
                status, batchCode, search,
                RefundService.parseDateTimeBound(fromDate, false),
                RefundService.parseDateTimeBound(toDate, true),
                page, size, userId));
    }

    @GetMapping("/payouts/preflight-status")
    public ResponseEntity<Map<String, Object>> getPayoutPreflightStatus() {
        if (payOsPayoutService == null) {
            return ResponseEntity.ok(Map.of("livePayoutEnabled", false, "payoutMode", "LIVE"));
        }
        return ResponseEntity.ok(payOsPayoutService.getPayoutPreflightStatus());
    }

    @GetMapping("/payouts/account-balance")
    public ResponseEntity<PayoutAccountBalanceDto> getPayoutAccountBalance() {
        return ResponseEntity.ok(payOsPayoutService.fetchPayoutAccountBalance());
    }

    @GetMapping("/payouts/{txId}")
    public ResponseEntity<PayoutTransactionDetailDto> getPayoutTransaction(@PathVariable Long txId) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.getPayoutTransactionDetail(txId, userId));
    }

    @GetMapping("/payouts/{txId}/reconciliation-logs")
    public ResponseEntity<List<com.boxcinema.common.entity.PayoutReconciliationLog>> listPayoutReconciliationLogs(@PathVariable Long txId) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        refundService.getPayoutTransactionDetail(txId, userId);
        return ResponseEntity.ok(payOsPayoutService.listReconciliationLogsForTx(txId));
    }

    @PostMapping("/payouts/{txId}/reconcile")
    public ResponseEntity<PayoutTransactionDetailDto> reconcilePayoutTransaction(@PathVariable Long txId) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.reconcilePayoutTransaction(txId, userId));
    }

    @PostMapping("/payouts/{txId}/confirm-failed")
    public ResponseEntity<PayoutTransactionDetailDto> confirmPayoutFailed(
            @PathVariable Long txId,
            @RequestBody(required = false) PayoutDecisionRequestDto request) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String reason = request != null && request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason() : (request != null ? request.getNote() : null);
        return ResponseEntity.ok(refundService.confirmPayoutFailed(txId, reason, userId));
    }

    @GetMapping("/staff-errors")
    public ResponseEntity<Page<StaffErrorLogDto>> listBranchStaffErrors(
            @RequestParam(required = false) Long staffUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(incidentService.listStaffErrors(null, staffUserId, page, size, userId));
    }
}
