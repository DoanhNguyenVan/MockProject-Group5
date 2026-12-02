package com.boxcinema.admin.controller;

import com.boxcinema.admin.service.ManagerGovernanceService;
import com.boxcinema.admin.service.OperationalAnomalyService;
import com.boxcinema.common.util.SecurityContextUtils;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/managers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminManagerApiController {

    private final ManagerGovernanceService managerGovernanceService;
    private final OperationalAnomalyService operationalAnomalyService;

    public AdminManagerApiController(ManagerGovernanceService managerGovernanceService,
                                     OperationalAnomalyService operationalAnomalyService) {
        this.managerGovernanceService = managerGovernanceService;
        this.operationalAnomalyService = operationalAnomalyService;
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        return ResponseEntity.ok(managerGovernanceService.getGovernanceSummary());
    }

    @GetMapping
    public ResponseEntity<Page<Map<String, Object>>> listManagers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) String accountStatus,
            @RequestParam(required = false) String assignmentStatus,
            @RequestParam(required = false) Boolean pendingIssuesOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(managerGovernanceService.listManagers(
                search, cinemaId, accountStatus, assignmentStatus, pendingIssuesOnly, page, size));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createManager(@RequestBody Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        String fullName = asString(body.get("fullName"));
        String email = asString(body.get("email"));
        String phone = asString(body.get("phone"));
        Long cinemaId = asLong(body.get("cinemaId"));
        String password = asString(body.get("password"));
        String reason = asString(body.get("reason"));
        Map<String, Object> created = managerGovernanceService.createManagerAccount(
                fullName, email, phone, cinemaId, password, reason, adminUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getManagerProfile(@PathVariable Long id) {
        return ResponseEntity.ok(managerGovernanceService.getManagerProfile(id));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<Map<String, Object>> suspendManager(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        String reason = body != null ? asString(body.get("reason")) : null;
        return ResponseEntity.ok(managerGovernanceService.suspendManager(id, reason, adminUserId));
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<Map<String, Object>> reactivateManager(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        String reason = body != null ? asString(body.get("reason")) : null;
        return ResponseEntity.ok(managerGovernanceService.reactivateManager(id, reason, adminUserId));
    }

    @GetMapping({"/cinemas", "/assignments"})
    public ResponseEntity<Map<String, Object>> getCinemaAssignmentsOverview() {
        return ResponseEntity.ok(managerGovernanceService.getCinemaAssignmentsOverview());
    }

    @GetMapping("/handover-preview")
    public ResponseEntity<Map<String, Object>> previewHandover(@RequestParam Long cinemaId) {
        return ResponseEntity.ok(managerGovernanceService.previewCinemaHandover(cinemaId));
    }

    @PostMapping("/assign")
    public ResponseEntity<Map<String, Object>> assignManager(@RequestBody Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        Long managerId = asLong(body.get("managerId"));
        Long cinemaId = asLong(body.get("cinemaId"));
        String reason = asString(body.get("reason"));
        boolean replaceExisting = Boolean.TRUE.equals(body.get("replaceExisting"))
                || "true".equalsIgnoreCase(asString(body.get("replaceExisting")));
        return ResponseEntity.ok(managerGovernanceService.assignManagerToCinema(
                managerId, cinemaId, reason, replaceExisting, adminUserId));
    }

    @PostMapping("/change")
    public ResponseEntity<Map<String, Object>> changeCinemaManager(@RequestBody Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        Long managerId = asLong(body.get("managerId"));
        if (managerId == null) {
            managerId = asLong(body.get("incomingManagerId"));
        }
        Long cinemaId = asLong(body.get("cinemaId"));
        String reason = asString(body.get("reason"));
        return ResponseEntity.ok(managerGovernanceService.assignManagerToCinema(
                managerId, cinemaId, reason, true, adminUserId));
    }

    @PostMapping("/assignments/{assignmentId}/revoke")
    public ResponseEntity<Map<String, Object>> revokeAssignment(
            @PathVariable Long assignmentId,
            @RequestBody(required = false) Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        String reason = body != null ? asString(body.get("reason")) : null;
        return ResponseEntity.ok(managerGovernanceService.revokeAssignment(assignmentId, reason, adminUserId));
    }

    @GetMapping("/handovers")
    public ResponseEntity<List<Map<String, Object>>> listHandovers(
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) Long managerId) {
        return ResponseEntity.ok(managerGovernanceService.listHandovers(cinemaId, managerId));
    }

    @GetMapping("/replacement-cinemas")
    public ResponseEntity<List<Map<String, Object>>> listReplacementCinemas() {
        return ResponseEntity.ok(managerGovernanceService.listReplacementCinemas());
    }

    @PostMapping("/replacement-cinemas/{cinemaId}/take-over")
    public ResponseEntity<Map<String, Object>> takeOverCinemaOperations(
            @PathVariable Long cinemaId,
            @RequestBody(required = false) Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        String reason = body != null ? asString(body.get("reason")) : null;
        return ResponseEntity.ok(managerGovernanceService.takeOverCinemaOperations(cinemaId, reason, adminUserId));
    }

    @GetMapping("/monitoring")
    public ResponseEntity<Map<String, Object>> getManagerMonitoring(
            @RequestParam(required = false) Long managerId,
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String refundState,
            @RequestParam(required = false) String appealState,
            @RequestParam(required = false) String payoutState) {
        LocalDateTime from = parseBound(fromDate, false);
        LocalDateTime to = parseBound(toDate, true);
        return ResponseEntity.ok(managerGovernanceService.getManagerMonitoring(
                managerId, cinemaId, from, to, refundState, appealState, payoutState));
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<Map<String, Object>>> listAnomalyAlerts(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String alertType,
            @RequestParam(required = false) Long cinemaId,
            @RequestParam(required = false) Long managerUserId) {
        return ResponseEntity.ok(operationalAnomalyService.listAlerts(
                status, severity, alertType, cinemaId, managerUserId));
    }

    @PostMapping("/alerts/scan")
    public ResponseEntity<Map<String, Object>> scanAnomalies() {
        List<Map<String, Object>> alerts = operationalAnomalyService.scanAndPersistAnomalies();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scannedAt", LocalDateTime.now());
        out.put("count", alerts.size());
        out.put("alerts", alerts);
        return ResponseEntity.ok(out);
    }

    @PostMapping("/alerts/{alertId}/resolve")
    public ResponseEntity<Map<String, Object>> resolveAnomalyAlert(
            @PathVariable Long alertId,
            @RequestBody(required = false) Map<String, Object> body) {
        Long adminUserId = SecurityContextUtils.resolveCurrentUserId();
        String newStatus = body != null ? asString(body.get("status")) : "RESOLVED";
        String note = body != null ? asString(body.get("resolutionNote")) : null;
        if ((note == null || note.isBlank()) && body != null) {
            note = asString(body.get("reason"));
        }
        return ResponseEntity.ok(operationalAnomalyService.resolveAlert(alertId, adminUserId, newStatus, note));
    }

    private static String asString(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static Long asLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        return Long.parseLong(s);
    }

    private static LocalDateTime parseBound(String raw, boolean endOfDay) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            if (trimmed.length() == 10) {
                LocalDate d = LocalDate.parse(trimmed);
                return endOfDay ? d.atTime(23, 59, 59) : d.atStartOfDay();
            }
            return LocalDateTime.parse(trimmed);
        } catch (Exception ignored) {
            return null;
        }
    }
}
