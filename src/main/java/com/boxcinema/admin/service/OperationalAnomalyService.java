package com.boxcinema.admin.service;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.*;
import com.boxcinema.refund.service.RefundEmailService;
import com.boxcinema.refund.service.UserNotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Signal-only Operational & Financial Anomaly Detection & Resolution Service.
 *
 * <p>Important architectural invariants:</p>
 * <ul>
 *   <li>Alerts are investigative signals only — they NEVER automatically strip Manager authority.</li>
 *   <li>They NEVER restore removed legacy 500k/2M/5M/10M approval limits.</li>
 *   <li>They NEVER automatically approve, reject, or disburse any refund.</li>
 * </ul>
 */
@Service
public class OperationalAnomalyService {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
    private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OperationalAnomalyAlertRepository alertRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final PayOsPayoutTransactionRepository payoutRepository;
    private final PaymentRepository paymentRepository;
    private final RefundAuditLogRepository auditLogRepository;
    private final ManagerCinemaAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final CinemaRepository cinemaRepository;

    @Autowired(required = false)
    private UserNotificationService userNotificationService;

    @Autowired(required = false)
    private RefundEmailService refundEmailService;

    public OperationalAnomalyService(OperationalAnomalyAlertRepository alertRepository,
                                     RefundRequestRepository refundRequestRepository,
                                     PayOsPayoutTransactionRepository payoutRepository,
                                     PaymentRepository paymentRepository,
                                     RefundAuditLogRepository auditLogRepository,
                                     ManagerCinemaAssignmentRepository assignmentRepository,
                                     UserRepository userRepository,
                                     CinemaRepository cinemaRepository) {
        this.alertRepository = alertRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.payoutRepository = payoutRepository;
        this.paymentRepository = paymentRepository;
        this.auditLogRepository = auditLogRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.cinemaRepository = cinemaRepository;
    }

    @Transactional
    public List<Map<String, Object>> scanAndPersistAnomalies() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime sevenDaysAgo = now.minusDays(7);
        LocalDateTime oneDayAgo = now.minusHours(24);
        List<OperationalAnomalyAlert> created = new ArrayList<>();

        List<RefundRequest> allRefunds = refundRequestRepository.findAll();
        List<PayOsPayoutTransaction> allPayouts = payoutRepository.findAll();

        // Group payouts by refundRequestId & beneficiary hash & referenceId
        Map<Long, List<PayOsPayoutTransaction>> payoutsByReq = new HashMap<>();
        Map<String, List<PayOsPayoutTransaction>> payoutsByRef = new HashMap<>();
        for (PayOsPayoutTransaction p : allPayouts) {
            if (p.getRefundRequest() != null && p.getRefundRequest().getId() != null) {
                payoutsByReq.computeIfAbsent(p.getRefundRequest().getId(), k -> new ArrayList<>()).add(p);
            }
            if (p.getReferenceId() != null && !p.getReferenceId().isBlank()) {
                payoutsByRef.computeIfAbsent(p.getReferenceId().trim(), k -> new ArrayList<>()).add(p);
            }
        }

        // 1. Refund exceeds settled payment, 2. Self-related review, 3. Duplicate refund attempts on same booking
        Map<Long, List<RefundRequest>> refundsByBooking = new HashMap<>();
        Map<Long, Long> approvals24hByManager = new HashMap<>();
        for (RefundRequest r : allRefunds) {
            if (r.getBooking() != null && r.getBooking().getBookingId() != null) {
                refundsByBooking.computeIfAbsent(r.getBooking().getBookingId(), k -> new ArrayList<>()).add(r);
            }
            Long cinemaId = r.getCinema() != null ? r.getCinema().getCinemaId() : null;
            Long reviewerId = r.getReviewedBy() != null ? r.getReviewedBy().getUserId() : null;
            if (reviewerId != null && r.getReviewedAt() != null && r.getReviewedAt().isAfter(oneDayAgo)
                    && r.getApprovedCashTotal() != null && r.getApprovedCashTotal().compareTo(BigDecimal.ZERO) > 0) {
                approvals24hByManager.merge(reviewerId, 1L, Long::sum);
            }

            if (r.getBooking() != null && r.getApprovedCashTotal() != null
                    && r.getApprovedCashTotal().compareTo(BigDecimal.ZERO) > 0) {
                Payment paid = paymentRepository.findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(
                        r.getBooking().getBookingId(), "PAID").orElse(null);
                if (paid != null && paid.getAmount() != null && r.getApprovedCashTotal().compareTo(paid.getAmount()) > 0) {
                    persistAlertIfNew("REFUND_EXCEEDS_SETTLED", "CRITICAL",
                            cinemaId, reviewerId, r.getId(), null, null, null,
                            "Refund amount exceeds net paid amount (#" + r.getRequestCode() + ")",
                            "Approved " + r.getApprovedCashTotal() + " VND > PAID " + paid.getAmount() + " VND.",
                            Map.of("refundRequestCode", r.getRequestCode(), "approved", r.getApprovedCashTotal(), "paid", paid.getAmount()),
                            "EXCEEDS_SETTLED:" + r.getId(), created);
                }
            }

            if (r.getCustomerUser() != null && reviewerId != null && reviewerId.equals(r.getCustomerUser().getUserId())) {
                persistAlertIfNew("SELF_RELATED_ACTIVITY", "HIGH",
                        cinemaId, reviewerId, r.getId(), null, null, null,
                        "Self-review / self-involvement detected (#" + r.getRequestCode() + ")",
                        "Reviewer ID matches customer user ID on refund request " + r.getRequestCode() + ".",
                        Map.of("refundRequestCode", r.getRequestCode(), "userId", reviewerId),
                        "SELF_ACTIVITY:" + r.getId() + ":" + reviewerId, created);
            }

            List<PayOsPayoutTransaction> reqPayouts = payoutsByReq.getOrDefault(r.getId(), List.of());
            long failedOrUnknown = reqPayouts.stream()
                    .filter(t -> "FAILED".equalsIgnoreCase(t.getStatus())
                            || "UNKNOWN".equalsIgnoreCase(t.getStatus())
                            || "UNKNOWN_OUTCOME".equalsIgnoreCase(t.getTransactionState()))
                    .count();
            if (failedOrUnknown >= 2) {
                persistAlertIfNew("REPEATED_FAILED_OR_UNKNOWN_PAYOUT", "HIGH",
                        cinemaId, reviewerId, r.getId(), null, null, reqPayouts.get(0).getId(),
                        "Repeated FAILED/UNKNOWN payout transactions (#" + r.getRequestCode() + ")",
                        "Detected " + failedOrUnknown + " FAILED/UNKNOWN PayOS payout attempts on " + r.getRequestCode() + ".",
                        Map.of("refundRequestCode", r.getRequestCode(), "failedOrUnknownCount", failedOrUnknown),
                        "REPEATED_FAIL_PO:" + r.getId() + ":" + failedOrUnknown, created);
            }

            long succeededCount = reqPayouts.stream().filter(t -> "SUCCEEDED".equalsIgnoreCase(t.getStatus())).count();
            if (succeededCount >= 2) {
                persistAlertIfNew("DUPLICATE_PAYOUT_REFERENCE", "CRITICAL",
                        cinemaId, reviewerId, r.getId(), null, null, reqPayouts.get(0).getId(),
                        "Suspected duplicate PayOS payout (#" + r.getRequestCode() + ")",
                        "Found " + succeededCount + " SUCCEEDED payouts on refund " + r.getRequestCode() + ".",
                        Map.of("refundRequestCode", r.getRequestCode(), "succeededCount", succeededCount),
                        "DUP_SUCCEEDED_PO:" + r.getId() + ":" + succeededCount, created);
            }
        }

        // Duplicate refund attempts across same booking (>= 3 non-cancelled requests on same booking)
        for (Map.Entry<Long, List<RefundRequest>> e : refundsByBooking.entrySet()) {
            List<RefundRequest> activeReqs = e.getValue().stream()
                    .filter(r -> !"CANCELLED".equalsIgnoreCase(r.getRequestStatus()))
                    .toList();
            if (activeReqs.size() >= 3) {
                RefundRequest sample = activeReqs.get(0);
                Long cId = sample.getCinema() != null ? sample.getCinema().getCinemaId() : null;
                persistAlertIfNew("DUPLICATE_REFUND_ATTEMPT", "MEDIUM",
                        cId, null, sample.getId(), null, null, null,
                        "Multiple repeated refund requests on the same order",
                        "Booking #" + (sample.getBooking() != null ? sample.getBooking().getBookingCode() : e.getKey())
                                + " has " + activeReqs.size() + " refund requests.",
                        Map.of("bookingId", e.getKey(), "count", activeReqs.size()),
                        "DUP_BOOKING_RFD:" + e.getKey() + ":" + activeReqs.size(), created);
            }
        }

        // Duplicate provider references
        for (Map.Entry<String, List<PayOsPayoutTransaction>> e : payoutsByRef.entrySet()) {
            if (e.getValue().size() > 1) {
                PayOsPayoutTransaction p = e.getValue().get(0);
                Long rId = p.getRefundRequest() != null ? p.getRefundRequest().getId() : null;
                Long cId = (p.getRefundRequest() != null && p.getRefundRequest().getCinema() != null)
                        ? p.getRefundRequest().getCinema().getCinemaId() : null;
                persistAlertIfNew("DUPLICATE_PAYOUT_REFERENCE", "CRITICAL",
                        cId, p.getInitiatedBy(), rId, null, null, p.getId(),
                        "Duplicate PayOS payout reference ID: " + e.getKey(),
                        "Reference ID " + e.getKey() + " appeared " + e.getValue().size() + " times.",
                        Map.of("referenceId", e.getKey(), "count", e.getValue().size()),
                        "DUP_REF:" + e.getKey() + ":" + e.getValue().size(), created);
            }
        }

        // Repeated assignment changes for same cinema within 7 days (>= 3)
        for (Cinema c : cinemaRepository.findAll()) {
            long changes = assignmentRepository.countByCinemaIdAndCreatedAtAfter(c.getCinemaId(), sevenDaysAgo);
            if (changes >= 3) {
                persistAlertIfNew("REPEATED_ASSIGNMENT_CHANGES", "MEDIUM",
                        c.getCinemaId(), null, null, null, null, null,
                        "Frequent manager changes at " + c.getCinemaName(),
                        "Recorded " + changes + " manager assignment records in the last 7 days for " + c.getCinemaName() + ".",
                        Map.of("cinemaId", c.getCinemaId(), "changesLast7Days", changes),
                        "REP_ASSIGN:" + c.getCinemaId() + ":" + changes, created);
            }
        }

        // Unusual repeated refund approvals by a single Manager (>= 10 in 24h)
        for (Map.Entry<Long, Long> e : approvals24hByManager.entrySet()) {
            if (e.getValue() >= 10) {
                User mgr = userRepository.findById(e.getKey()).orElse(null);
                persistAlertIfNew("UNUSUAL_MANAGER_REFUND_SPIKE", "MEDIUM",
                        mgr != null ? mgr.getCinemaId() : null, e.getKey(), null, null, null, null,
                        "Unusually high refund approval frequency within 24 hours",
                        "Manager " + (mgr != null ? mgr.getFullName() : "#" + e.getKey())
                                + " processed " + e.getValue() + " approved refunds in the last 24h (signal only).",
                        Map.of("managerUserId", e.getKey(), "approvedLast24h", e.getValue()),
                        "MGR_SPIKE:" + e.getKey() + ":" + now.toLocalDate(), created);
            }
        }

        // Unusual beneficiary account modifications per refund (>= 2 audit events)
        Map<Long, Long> bankUpdatesByReq = new HashMap<>();
        for (RefundAuditLog l : auditLogRepository.findAll()) {
            if ("BANK_ACCOUNT_UPDATED".equalsIgnoreCase(l.getEventType()) && l.getRefundRequestId() != null) {
                bankUpdatesByReq.merge(l.getRefundRequestId(), 1L, Long::sum);
            }
        }
        for (Map.Entry<Long, Long> e : bankUpdatesByReq.entrySet()) {
            if (e.getValue() >= 2) {
                RefundRequest rr = refundRequestRepository.findById(e.getKey()).orElse(null);
                persistAlertIfNew("UNUSUAL_BENEFICIARY_CHANGE", "MEDIUM",
                        rr != null && rr.getCinema() != null ? rr.getCinema().getCinemaId() : null,
                        rr != null && rr.getReviewedBy() != null ? rr.getReviewedBy().getUserId() : null,
                        e.getKey(), null, null, null,
                        "Frequent recipient refund bank account changes",
                        "Refund #" + (rr != null ? rr.getRequestCode() : e.getKey()) + " had " + e.getValue() + " beneficiary updates.",
                        Map.of("refundRequestId", e.getKey(), "updates", e.getValue()),
                        "BANK_CHGS:" + e.getKey() + ":" + e.getValue(), created);
            }
        }

        return created.stream().map(this::toAlertDto).toList();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordUnauthorizedAccessAnomaly(User actor,
                                                Long cinemaId,
                                                Long refundRequestId,
                                                String errorCode,
                                                String detail) {
        if (actor == null || alertRepository == null) return;
        Long managerId = "MANAGER".equalsIgnoreCase(actor.getRole()) ? actor.getUserId() : null;
        String bucket = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        persistAlertIfNew(
                "UNAUTHORIZED_ACCESS_ATTEMPT",
                "HIGH",
                cinemaId,
                managerId,
                refundRequestId,
                null,
                null,
                null,
                "Unauthorized access / out-of-scope action detected (" + (errorCode != null ? errorCode : "FORBIDDEN") + ")",
                detail != null ? detail : ("Actor " + actor.getEmail() + " attempted unauthorized operation."),
                Map.of("actorUserId", actor.getUserId(), "actorRole", String.valueOf(actor.getRole()),
                        "errorCode", String.valueOf(errorCode), "cinemaId", String.valueOf(cinemaId)),
                "UNAUTH:" + actor.getUserId() + ":" + (cinemaId != null ? cinemaId : 0L) + ":" + bucket,
                new ArrayList<>()
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAlerts(String status,
                                                String severity,
                                                String alertType,
                                                Long cinemaId,
                                                Long managerUserId) {
        String cleanStatus = trimUpperOrNull(status);
        String cleanSev = trimUpperOrNull(severity);
        String cleanType = trimUpperOrNull(alertType);
        return alertRepository.findAllByOrderByDetectedAtDescIdDesc().stream()
                .filter(a -> cleanStatus == null || cleanStatus.equalsIgnoreCase(a.getStatus()))
                .filter(a -> cleanSev == null || cleanSev.equalsIgnoreCase(a.getSeverity()))
                .filter(a -> cleanType == null || cleanType.equalsIgnoreCase(a.getAlertType()))
                .filter(a -> cinemaId == null || cinemaId.equals(a.getCinemaId()))
                .filter(a -> managerUserId == null || managerUserId.equals(a.getManagerUserId()))
                .map(this::toAlertDto)
                .toList();
    }

    @Transactional
    public Map<String, Object> resolveAlert(Long alertId,
                                            Long adminUserId,
                                            String newStatus,
                                            String resolutionNote) {
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Admin not found."));
        if (!"ADMIN".equalsIgnoreCase(admin.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ADMIN_ONLY", "Only administrators can handle anomaly alerts.");
        }
        OperationalAnomalyAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", "Anomaly alert not found."));
        String targetStatus = trimUpperOrNull(newStatus);
        if (targetStatus == null || !Set.of("INVESTIGATING", "RESOLVED", "DISMISSED").contains(targetStatus)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ALERT_STATUS",
                    "Valid alert statuses: INVESTIGATING, RESOLVED, DISMISSED.");
        }
        String note = resolutionNote == null ? "" : resolutionNote.trim();
        if (note.length() < 5) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "RESOLUTION_NOTE_REQUIRED",
                    "Please enter an investigation conclusion / closing reason (at least 5 characters).");
        }
        String prevStatus = alert.getStatus();
        alert.setStatus(targetStatus);
        alert.setResolvedByAdminId(admin.getUserId());
        alert.setResolvedAt(LocalDateTime.now());
        alert.setResolutionNote(note);
        alert = alertRepository.save(alert);

        RefundAuditLog log = new RefundAuditLog();
        log.setRefundRequestId(alert.getRefundRequestId());
        log.setCinemaId(alert.getCinemaId());
        log.setEntityType("OPERATIONAL_ANOMALY_ALERT");
        log.setEntityId(alert.getId());
        log.setEventType("ANOMALY_ALERT_UPDATED");
        log.setActorUserId(admin.getUserId());
        log.setActorRole(admin.getRole());
        log.setDetailsJson(toJson(Map.of(
                "alertCode", alert.getAlertCode(),
                "previousStatus", String.valueOf(prevStatus),
                "newStatus", targetStatus,
                "resolutionNote", note
        )));
        auditLogRepository.save(log);

        return toAlertDto(alert);
    }

    public Map<String, Object> toAlertDto(OperationalAnomalyAlert a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("alertCode", a.getAlertCode());
        m.put("alertType", a.getAlertType());
        m.put("severity", a.getSeverity());
        m.put("status", a.getStatus());
        m.put("cinemaId", a.getCinemaId());
        if (a.getCinemaId() != null) {
            cinemaRepository.findById(a.getCinemaId()).ifPresent(c -> m.put("cinemaName", c.getCinemaName()));
        }
        m.put("managerUserId", a.getManagerUserId());
        if (a.getManagerUserId() != null) {
            userRepository.findById(a.getManagerUserId()).ifPresent(u -> m.put("managerName", u.getFullName()));
        }
        m.put("refundRequestId", a.getRefundRequestId());
        m.put("appealId", a.getAppealId());
        m.put("incidentId", a.getIncidentId());
        m.put("payoutTransactionId", a.getPayoutTransactionId());
        m.put("title", a.getTitle());
        m.put("description", a.getDescription());
        m.put("evidenceJson", a.getEvidenceJson());
        m.put("detectedAt", a.getDetectedAt());
        m.put("resolvedByAdminId", a.getResolvedByAdminId());
        if (a.getResolvedByAdminId() != null) {
            userRepository.findById(a.getResolvedByAdminId()).ifPresent(u -> m.put("resolvedByAdminName", u.getFullName()));
        }
        m.put("resolvedAt", a.getResolvedAt());
        m.put("resolutionNote", a.getResolutionNote());
        String targetUrl = "/admin/anomaly-alerts";
        if (a.getRefundRequestId() != null) {
            targetUrl = "/admin/refunds?refundId=" + a.getRefundRequestId();
        } else if (a.getAppealId() != null) {
            targetUrl = "/admin/appeals?appealId=" + a.getAppealId();
        } else if (a.getIncidentId() != null) {
            targetUrl = "/admin/incidents";
        } else if (a.getManagerUserId() != null) {
            targetUrl = "/admin/managers/" + a.getManagerUserId();
        }
        m.put("targetUrl", targetUrl);
        return m;
    }

    private void persistAlertIfNew(String alertType,
                                   String severity,
                                   Long cinemaId,
                                   Long managerUserId,
                                   Long refundRequestId,
                                   Long appealId,
                                   Long incidentId,
                                   Long payoutTxId,
                                   String title,
                                   String description,
                                   Map<String, Object> evidence,
                                   String dedupKey,
                                   List<OperationalAnomalyAlert> collector) {
        if (alertRepository.findByDedupKey(dedupKey).isPresent()) {
            return;
        }
        OperationalAnomalyAlert a = new OperationalAnomalyAlert();
        a.setAlertCode("ANM-" + LocalDateTime.now().format(CODE_FMT) + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT));
        a.setAlertType(alertType);
        a.setSeverity(severity);
        a.setStatus("OPEN");
        a.setCinemaId(cinemaId);
        a.setManagerUserId(managerUserId);
        a.setRefundRequestId(refundRequestId);
        a.setAppealId(appealId);
        a.setIncidentId(incidentId);
        a.setPayoutTransactionId(payoutTxId);
        a.setTitle(title);
        a.setDescription(description);
        a.setEvidenceJson(toJson(evidence));
        a.setDedupKey(dedupKey);
        try {
            OperationalAnomalyAlert saved = alertRepository.saveAndFlush(a);
            collector.add(saved);
            if (userNotificationService != null && userRepository != null) {
                List<User> admins = userRepository.findByRoleIgnoreCase("ADMIN").stream()
                        .filter(u -> "ACTIVE".equalsIgnoreCase(u.getAccountStatus()))
                        .collect(Collectors.toList());
                userNotificationService.notifyAdminsAnomalyAlert(admins, saved);
            }
        } catch (DataIntegrityViolationException ignored) {
            // Concurrent dedup race — safe no-op
        }
    }

    private static String trimUpperOrNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String toJson(Map<String, ?> map) {
        try {
            return JSON_MAPPER.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }
}
