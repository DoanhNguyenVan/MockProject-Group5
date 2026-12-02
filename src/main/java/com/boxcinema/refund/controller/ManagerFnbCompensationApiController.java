package com.boxcinema.refund.controller;

import com.boxcinema.common.entity.User;
import com.boxcinema.common.repository.UserRepository;
import com.boxcinema.common.util.SecurityContextUtils;
import com.boxcinema.refund.dto.IncidentResponseDto;
import com.boxcinema.refund.service.FnbCompensationService;
import com.boxcinema.refund.service.IncidentService;
import com.boxcinema.refund.service.RefundFinancialLedgerService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class ManagerFnbCompensationApiController {

    private final FnbCompensationService fnbCompensationService;
    private final IncidentService incidentService;
    private final RefundFinancialLedgerService ledgerService;
    private final UserRepository userRepository;

    public ManagerFnbCompensationApiController(FnbCompensationService fnbCompensationService,
                                               IncidentService incidentService,
                                               RefundFinancialLedgerService ledgerService,
                                               UserRepository userRepository) {
        this.fnbCompensationService = fnbCompensationService;
        this.incidentService = incidentService;
        this.ledgerService = ledgerService;
        this.userRepository = userRepository;
    }

    @GetMapping("/fnb-compensation")
    public ResponseEntity<List<Map<String, Object>>> listCases(@RequestParam(required = false) String status) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.listCasesForActor(userId, status));
    }

    @PostMapping("/fnb-compensation/report")
    public ResponseEntity<Map<String, Object>> reportIssue(@RequestBody Map<String, Object> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String bookingCode = str(body != null ? body.get("bookingCode") : null);
        Long itemId = toLong(body != null ? body.get("bookingFoodItemId") : null);
        Long compId = toLong(body != null ? body.get("bookingFoodItemComponentId") : null);
        int qty = body != null && body.get("quantity") != null ? Integer.parseInt(String.valueOf(body.get("quantity"))) : 1;
        String issueType = str(body != null ? body.get("issueType") : null);
        String note = str(body != null ? body.get("note") : null);
        boolean foodSafety = body != null && Boolean.TRUE.equals(body.get("foodSafetyAlert"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fnbCompensationService.reportIssue(bookingCode, itemId, compId, qty, issueType, note, foodSafety, userId));
    }

    @PostMapping("/fnb-compensation/{caseId}/verify")
    public ResponseEntity<Map<String, Object>> verifyIssue(
            @PathVariable Long caseId,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.verifyIssue(
                caseId,
                body != null ? body.get("issueType") : null,
                body != null ? body.get("note") : null,
                userId));
    }

    @PostMapping("/fnb-compensation/{caseId}/reject")
    public ResponseEntity<Map<String, Object>> rejectCase(
            @PathVariable Long caseId,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.rejectCase(
                caseId,
                body != null ? body.get("reason") : null,
                userId));
    }

    @PostMapping("/fnb-compensation/{caseId}/offer-substitute")
    public ResponseEntity<Map<String, Object>> offerSubstitute(
            @PathVariable Long caseId,
            @RequestBody Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.offerVoluntarySubstitute(
                caseId,
                body != null ? body.get("substituteDescription") : null,
                body != null ? body.get("note") : null,
                userId));
    }

    @PostMapping("/fnb-compensation/{caseId}/schedule-replacement")
    public ResponseEntity<Map<String, Object>> scheduleReplacement(
            @PathVariable Long caseId,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        LocalDateTime when = null;
        if (body != null && body.get("scheduledAt") != null && !body.get("scheduledAt").isBlank()) {
            when = LocalDateTime.parse(body.get("scheduledAt").trim());
        }
        return ResponseEntity.ok(fnbCompensationService.scheduleReplacement(
                caseId,
                when,
                body != null ? body.get("note") : null,
                userId));
    }

    @PostMapping("/fnb-compensation/{caseId}/confirm-replacement")
    public ResponseEntity<Map<String, Object>> confirmReplacement(
            @PathVariable Long caseId,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.confirmReplacementCompleted(
                caseId,
                body != null ? body.get("note") : null,
                userId));
    }

    @PostMapping("/fnb-compensation/{caseId}/trigger-refund")
    public ResponseEntity<Map<String, Object>> triggerMandatoryRefund(
            @PathVariable Long caseId,
            @RequestBody Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.triggerMandatoryRefund(
                caseId,
                body != null ? body.get("toBin") : null,
                body != null ? body.get("toAccountNumber") : null,
                body != null ? body.get("bankAccountName") : null,
                body != null ? body.get("note") : null,
                body != null ? body.get("documentedExceptionReason") : null,
                userId));
    }

    @PostMapping("/incidents/{id}/request-explanation")
    public ResponseEntity<IncidentResponseDto> requestStaffExplanation(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(incidentService.requestStaffExplanation(
                id,
                body != null ? body.get("prompt") : null,
                userId));
    }

    @PostMapping("/incidents/{id}/conclude")
    public ResponseEntity<IncidentResponseDto> concludeIncident(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(incidentService.concludeIncident(
                id,
                str(body.get("status")),
                str(body.get("causeClassification")),
                str(body.get("managerFindings")),
                str(body.get("compensationDecision")),
                toLong(body.get("compensationCostVnd")),
                str(body.get("missingEvidenceNotes")),
                str(body.get("hrAccountabilityStatus")),
                userId));
    }

    @GetMapping("/refunds/ledger")
    public ResponseEntity<Page<Map<String, Object>>> getBranchLedger(
            @RequestParam(required = false) Long refundRequestId,
            @RequestParam(required = false) String eventType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        User actor = userRepository.findById(userId).orElse(null);
        Long scopedCinemaId = (actor != null && !"ADMIN".equalsIgnoreCase(actor.getRole())) ? actor.getCinemaId() : null;
        return ResponseEntity.ok(ledgerService.listLedger(scopedCinemaId, refundRequestId, eventType, page, size));
    }

    private static String str(Object v) { return v == null ? null : String.valueOf(v); }

    private static Long toLong(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() || "null".equalsIgnoreCase(s) ? null : Long.parseLong(s);
    }
}
