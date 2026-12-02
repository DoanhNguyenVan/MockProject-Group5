package com.boxcinema.refund.controller;

import com.boxcinema.common.util.SecurityContextUtils;
import com.boxcinema.refund.dto.BatchPayoutPreviewDto;
import com.boxcinema.refund.dto.BatchPayoutRequestDto;
import com.boxcinema.refund.dto.BatchPayoutResponseDto;
import com.boxcinema.refund.dto.ScreeningCancellationDtos.*;
import com.boxcinema.refund.service.RefundService;
import com.boxcinema.refund.service.ScreeningCancellationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class ManagerMassIncidentApiController {

    private final ScreeningCancellationService cancellationService;
    private final RefundService refundService;

    public ManagerMassIncidentApiController(
            ScreeningCancellationService cancellationService,
            RefundService refundService) {
        this.cancellationService = cancellationService;
        this.refundService = refundService;
    }

    @GetMapping("/mass-incidents/showtimes")
    public ResponseEntity<List<AffectedShowtimeSummaryDto>> listCinemaShowtimes(
            @RequestParam(required = false) Long cinemaId) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.listShowtimesForCinema(cinemaId, actorId));
    }

    @PostMapping("/mass-incidents/preview-impact")
    public ResponseEntity<ScreeningCancellationImpactPreviewDto> previewImpact(
            @RequestBody ImpactPreviewRequestDto req) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.previewScreeningCancellationImpact(
                req != null ? req.getCinemaId() : null,
                req != null ? req.getShowtimeIds() : List.of(),
                actorId));
    }

    @PostMapping("/mass-incidents/screening-cancellations")
    public ResponseEntity<IncidentMonitoringDashboardDto> createAndConfirmCancellation(
            @RequestBody CreateScreeningCancellationRequestDto req) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.createAndConfirmCancellationIncident(req, actorId));
    }

    @GetMapping("/mass-incidents")
    public ResponseEntity<List<IncidentSummaryDto>> listMassIncidents(
            @RequestParam(required = false) Long cinemaId) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.listMassIncidents(cinemaId, actorId));
    }

    @GetMapping("/mass-incidents/{incidentId}/dashboard")
    public ResponseEntity<IncidentMonitoringDashboardDto> getIncidentDashboard(
            @PathVariable Long incidentId) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.getIncidentMonitoringDashboard(incidentId, actorId));
    }

    @PostMapping("/mass-incidents/{incidentId}/generate-refunds")
    public ResponseEntity<Map<String, Object>> generateRefundCases(
            @PathVariable Long incidentId) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.generateBulkRefundCasesForIncident(incidentId, actorId));
    }

    @PostMapping("/mass-incidents/{incidentId}/retry-failed-emails")
    public ResponseEntity<Map<String, Object>> retryFailedEmails(
            @PathVariable Long incidentId) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.retryFailedIncidentEmails(incidentId, actorId));
    }

    @GetMapping("/refunds/bulk")
    public ResponseEntity<Page<BulkRefundRowDto>> listBulkRefunds(
            @RequestParam(required = false) Long incidentId,
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Long showtimeId,
            @RequestParam(required = false) String refundStatus,
            @RequestParam(required = false) String payoutStatus,
            @RequestParam(required = false) String itemCategory,
            @RequestParam(required = false) String emailStatus,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.listBulkRefunds(
                incidentId, cinemaId, movieId, showtimeId,
                refundStatus, payoutStatus, itemCategory, emailStatus,
                search, page, size, actorId));
    }

    @PostMapping("/refunds/bulk/validate")
    public ResponseEntity<BulkActionResponseDto> validateBulkRefunds(
            @RequestBody BulkActionRequestDto req) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.validateAndRecalculateBulkRefunds(
                req != null ? req.getRefundRequestIds() : List.of(), actorId));
    }

    @PostMapping("/refunds/bulk/approve")
    public ResponseEntity<BulkActionResponseDto> bulkApproveRefunds(
            @RequestBody BulkActionRequestDto req) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.executeBulkApproval(
                req != null ? req.getRefundRequestIds() : List.of(),
                req != null ? req.getNote() : null,
                actorId));
    }

    @GetMapping("/refunds/bulk/export")
    public ResponseEntity<byte[]> exportBulkRefundCsv(
            @RequestParam(required = false) Long incidentId,
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Long showtimeId,
            @RequestParam(required = false) String refundStatus,
            @RequestParam(required = false) String payoutStatus,
            @RequestParam(required = false) String itemCategory,
            @RequestParam(required = false) String emailStatus,
            @RequestParam(required = false) String search) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        byte[] csv = cancellationService.exportBulkRefundCsv(
                incidentId, cinemaId, movieId, showtimeId,
                refundStatus, payoutStatus, itemCategory, emailStatus,
                search, actorId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bulk-refunds-report.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @PostMapping("/refunds/payout/batch-preview")
    public ResponseEntity<BatchPayoutPreviewDto> previewBatchPayout(
            @RequestBody BatchPayoutRequestDto req) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.previewBatchPayout(
                req != null ? req.getRefundRequestIds() : List.of(), actorId));
    }

    @PostMapping("/refunds/payout/batch-approve")
    public ResponseEntity<BatchPayoutResponseDto> executeBatchPayout(
            @RequestBody BatchPayoutRequestDto req,
            HttpServletRequest servletReq) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(refundService.executeBatchPayout(req, actorId));
    }
}
