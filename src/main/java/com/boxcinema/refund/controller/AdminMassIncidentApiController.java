package com.boxcinema.refund.controller;

import com.boxcinema.common.util.SecurityContextUtils;
import com.boxcinema.refund.dto.ScreeningCancellationDtos.*;
import com.boxcinema.refund.service.ScreeningCancellationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin Global Read Monitoring + Replacement Admin Operations (when Cinema has no active assigned Manager)
 * for Screening Cancellations & Bulk Refund Processing.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMassIncidentApiController {

    private final ScreeningCancellationService cancellationService;

    public AdminMassIncidentApiController(ScreeningCancellationService cancellationService) {
        this.cancellationService = cancellationService;
    }

    @GetMapping("/mass-incidents")
    public ResponseEntity<List<IncidentSummaryDto>> listAllMassIncidents(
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

    @PostMapping("/mass-incidents/screening-cancellations")
    public ResponseEntity<IncidentMonitoringDashboardDto> createAsReplacementAdmin(
            @RequestBody CreateScreeningCancellationRequestDto req) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.createAndConfirmCancellationIncident(req, actorId));
    }

    @PostMapping("/mass-incidents/{incidentId}/retry-failed-emails")
    public ResponseEntity<Map<String, Object>> retryFailedEmailsAsReplacement(
            @PathVariable Long incidentId) {
        Long actorId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(cancellationService.retryFailedIncidentEmails(incidentId, actorId));
    }

    @GetMapping("/refunds/bulk")
    public ResponseEntity<Page<BulkRefundRowDto>> listGlobalBulkRefunds(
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
}
