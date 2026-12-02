package com.boxcinema.admin.service;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.service.SessionManagementService;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import com.boxcinema.refund.service.CinemaRefundAuthorityService;
import com.boxcinema.refund.service.RefundEmailService;
import com.boxcinema.refund.service.UserNotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Complete Admin Manager Governance, Cinema Assignment, Handover, Replacement Operations & Monitoring Service.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
public class ManagerGovernanceService {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
    private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final UserRepository userRepository;
    private final CinemaRepository cinemaRepository;
    private final ManagerCinemaAssignmentRepository assignmentRepository;
    private final ManagerHandoverRepository handoverRepository;
    private final OperationalAnomalyAlertRepository alertRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final RefundAppealRepository refundAppealRepository;
    private final PayOsPayoutTransactionRepository payoutRepository;
    private final IncidentReportRepository incidentRepository;
    private final RefundAuditLogRepository auditLogRepository;
    private final AdminAccountService adminAccountService;
    private final CinemaRefundAuthorityService authorityService;
    private final SessionManagementService sessionManagementService;

    @Autowired(required = false)
    private OperationalAnomalyService anomalyService;

    @Autowired(required = false)
    private UserNotificationService userNotificationService;

    @Autowired(required = false)
    private RefundEmailService refundEmailService;

    public ManagerGovernanceService(UserRepository userRepository,
                                    CinemaRepository cinemaRepository,
                                    ManagerCinemaAssignmentRepository assignmentRepository,
                                    ManagerHandoverRepository handoverRepository,
                                    OperationalAnomalyAlertRepository alertRepository,
                                    RefundRequestRepository refundRequestRepository,
                                    RefundAppealRepository refundAppealRepository,
                                    PayOsPayoutTransactionRepository payoutRepository,
                                    IncidentReportRepository incidentRepository,
                                    RefundAuditLogRepository auditLogRepository,
                                    AdminAccountService adminAccountService,
                                    CinemaRefundAuthorityService authorityService,
                                    SessionManagementService sessionManagementService) {
        this.userRepository = userRepository;
        this.cinemaRepository = cinemaRepository;
        this.assignmentRepository = assignmentRepository;
        this.handoverRepository = handoverRepository;
        this.alertRepository = alertRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.refundAppealRepository = refundAppealRepository;
        this.payoutRepository = payoutRepository;
        this.incidentRepository = incidentRepository;
        this.auditLogRepository = auditLogRepository;
        this.adminAccountService = adminAccountService;
        this.authorityService = authorityService;
        this.sessionManagementService = sessionManagementService;
    }

    // ------------------------------------------------------------------ 3.1 Summary Metrics

    @Transactional(readOnly = true)
    public Map<String, Object> getGovernanceSummary() {
        List<User> managers = userRepository.findByRoleIgnoreCase("MANAGER");
        List<Cinema> cinemas = cinemaRepository.findAll(Sort.by(Sort.Direction.ASC, "cinemaId"));
        List<RefundRequest> allRefunds = refundRequestRepository.findAll();
        List<PayOsPayoutTransaction> allPayouts = payoutRepository.findAll();
        List<OperationalAnomalyAlert> openAlerts = alertRepository.findAllByOrderByDetectedAtDescIdDesc().stream()
                .filter(a -> Set.of("OPEN", "INVESTIGATING").contains(upper(a.getStatus())))
                .toList();

        long activeManagers = 0;
        long suspendedManagers = 0;
        long unassignedManagers = 0;
        long managersWithPendingRefunds = 0;
        long managersWithPayoutIssues = 0;
        long managersWithOpenAlerts = 0;

        Set<Long> cinemasWithPendingRefunds = allRefunds.stream()
                .filter(ManagerGovernanceService::isPendingRefundWork)
                .map(r -> r.getCinema() != null ? r.getCinema().getCinemaId() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> cinemasWithPayoutIssues = new HashSet<>();
        for (RefundRequest r : allRefunds) {
            if ("PAYOUT_FAILED".equalsIgnoreCase(r.getRequestStatus())
                    || "UNKNOWN".equalsIgnoreCase(r.getWorkflowStatus())
                    || "PAYOUT_BLOCKED".equalsIgnoreCase(r.getWorkflowStatus())) {
                if (r.getCinema() != null) cinemasWithPayoutIssues.add(r.getCinema().getCinemaId());
            }
        }
        for (PayOsPayoutTransaction p : allPayouts) {
            if (isUnresolvedPayoutIssue(p) && p.getRefundRequest() != null && p.getRefundRequest().getCinema() != null) {
                cinemasWithPayoutIssues.add(p.getRefundRequest().getCinema().getCinemaId());
            }
        }

        for (User m : managers) {
            String acc = upper(m.getAccountStatus());
            if ("ACTIVE".equals(acc)) {
                activeManagers++;
            } else if ("SUSPENDED".equals(acc) || "LOCKED".equals(acc)) {
                suspendedManagers++;
            }
            Long cId = resolveEffectiveAssignedCinemaId(m);
            if (cId == null) {
                unassignedManagers++;
            } else {
                if ("ACTIVE".equals(acc) && cinemasWithPendingRefunds.contains(cId)) {
                    managersWithPendingRefunds++;
                }
                if ("ACTIVE".equals(acc) && cinemasWithPayoutIssues.contains(cId)) {
                    managersWithPayoutIssues++;
                }
            }
            boolean hasAlert = openAlerts.stream().anyMatch(a ->
                    m.getUserId().equals(a.getManagerUserId())
                            || (cId != null && cId.equals(a.getCinemaId())));
            if (hasAlert) {
                managersWithOpenAlerts++;
            }
        }

        long cinemasWithoutActiveManager = cinemas.stream()
                .filter(c -> !authorityService.hasActiveAssignedManager(c.getCinemaId()))
                .count();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalManagers", managers.size());
        out.put("activeManagers", activeManagers);
        out.put("suspendedManagers", suspendedManagers);
        out.put("unassignedManagers", unassignedManagers);
        out.put("cinemasWithoutActiveManager", cinemasWithoutActiveManager);
        out.put("managersWithPendingRefunds", managersWithPendingRefunds);
        out.put("managersWithUnresolvedPayoutIssues", managersWithPayoutIssues);
        out.put("managersWithOpenAlerts", managersWithOpenAlerts);
        out.put("totalOpenAlerts", openAlerts.size());
        return out;
    }

    // ------------------------------------------------------------------ 3.2 Manager Directory

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> listManagers(String search,
                                                  Long cinemaIdFilter,
                                                  String accountStatusFilter,
                                                  String assignmentStatusFilter,
                                                  Boolean pendingIssuesOnly,
                                                  int page,
                                                  int size) {
        List<User> managers = userRepository.findByRoleIgnoreCase("MANAGER").stream()
                .sorted(Comparator.comparing(User::getUserId))
                .toList();
        Map<Long, String> cinemaNames = cinemaRepository.findAll().stream()
                .collect(Collectors.toMap(Cinema::getCinemaId, Cinema::getCinemaName, (a, b) -> a));
        List<RefundRequest> allRefunds = refundRequestRepository.findAll();
        List<RefundAppeal> allAppeals = refundAppealRepository.findAppealsForQueue(null, null);
        List<PayOsPayoutTransaction> allPayouts = payoutRepository.findAll();
        List<OperationalAnomalyAlert> openAlerts = alertRepository.findAllByOrderByDetectedAtDescIdDesc().stream()
                .filter(a -> Set.of("OPEN", "INVESTIGATING").contains(upper(a.getStatus())))
                .toList();

        String cleanSearch = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;
        String cleanAcc = trimUpperOrNull(accountStatusFilter);
        String cleanAssign = trimUpperOrNull(assignmentStatusFilter);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (User m : managers) {
            List<ManagerCinemaAssignment> mAssigns = assignmentRepository
                    .findByManagerUserIdOrderByEffectiveStartAtDescIdDesc(m.getUserId());
            ManagerCinemaAssignment activeAssign = mAssigns.stream()
                    .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatus()))
                    .findFirst().orElse(null);

            Long assignedCinemaId = activeAssign != null ? activeAssign.getCinemaId() : m.getCinemaId();
            String assignmentStatus;
            if (activeAssign != null || m.getCinemaId() != null) {
                assignmentStatus = "ACTIVE";
            } else if (!mAssigns.isEmpty()) {
                assignmentStatus = "ENDED";
            } else {
                assignmentStatus = "UNASSIGNED";
            }

            long pendingRefunds = assignedCinemaId == null ? 0 : allRefunds.stream()
                    .filter(r -> r.getCinema() != null && assignedCinemaId.equals(r.getCinema().getCinemaId()) && isPendingRefundWork(r))
                    .count();
            long pendingAppeals = assignedCinemaId == null ? 0 : allAppeals.stream()
                    .filter(a -> a.getRefundRequest() != null && a.getRefundRequest().getCinema() != null
                            && assignedCinemaId.equals(a.getRefundRequest().getCinema().getCinemaId())
                            && isPendingAppealWork(a))
                    .count();
            long payoutIssues = assignedCinemaId == null ? 0 : countCinemaPayoutIssues(assignedCinemaId, allRefunds, allPayouts);
            long alertCount = openAlerts.stream()
                    .filter(a -> m.getUserId().equals(a.getManagerUserId())
                            || (assignedCinemaId != null && assignedCinemaId.equals(a.getCinemaId())))
                    .count();

            String accStatus = upper(m.getAccountStatus());

            if (cleanSearch != null) {
                String hay = (safe(m.getFullName()) + " " + safe(m.getEmail()) + " " + safe(m.getPhone())).toLowerCase(Locale.ROOT);
                if (!hay.contains(cleanSearch)) continue;
            }
            if (cinemaIdFilter != null && !cinemaIdFilter.equals(assignedCinemaId)) continue;
            if (cleanAcc != null && !cleanAcc.equals(accStatus)) continue;
            if (cleanAssign != null && !cleanAssign.equals(assignmentStatus)) continue;
            if (Boolean.TRUE.equals(pendingIssuesOnly) && (pendingRefunds + pendingAppeals + payoutIssues + alertCount) == 0) {
                continue;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", m.getUserId());
            row.put("fullName", m.getFullName());
            row.put("email", m.getEmail());
            row.put("phone", m.getPhone());
            row.put("assignedCinemaId", assignedCinemaId);
            row.put("assignedCinemaName", assignedCinemaId != null ? cinemaNames.getOrDefault(assignedCinemaId, "Cinema #" + assignedCinemaId) : null);
            row.put("activeAssignmentId", activeAssign != null ? activeAssign.getId() : null);
            row.put("assignmentStatus", assignmentStatus);
            row.put("accountStatus", accStatus);
            row.put("pendingRefundsCount", pendingRefunds);
            row.put("pendingAppealsCount", pendingAppeals);
            row.put("payoutIssuesCount", payoutIssues);
            row.put("openAlertsCount", alertCount);
            row.put("lastLoginAt", m.getLastLoginAt());
            row.put("createdAt", m.getCreatedAt());
            rows.add(row);
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        int from = Math.min(safePage * safeSize, rows.size());
        int to = Math.min(from + safeSize, rows.size());
        return new PageImpl<>(rows.subList(from, to), PageRequest.of(safePage, safeSize), rows.size());
    }

    // ------------------------------------------------------------------ 3.3 Manager Profile Page

    @Transactional(readOnly = true)
    public Map<String, Object> getManagerProfile(Long managerId) {
        User m = userRepository.findById(managerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MANAGER_NOT_FOUND", "Manager account not found."));
        if (!"MANAGER".equalsIgnoreCase(m.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NOT_A_MANAGER", "This account does not have the MANAGER role.");
        }
        Map<Long, String> cinemaNames = cinemaRepository.findAll().stream()
                .collect(Collectors.toMap(Cinema::getCinemaId, Cinema::getCinemaName, (a, b) -> a));
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUserId, User::getFullName, (a, b) -> a));

        // Section A: Personal and Account Information
        Map<String, Object> account = new LinkedHashMap<>();
        account.put("userId", m.getUserId());
        account.put("fullName", m.getFullName());
        account.put("email", m.getEmail());
        account.put("phone", m.getPhone());
        account.put("accountStatus", upper(m.getAccountStatus()));
        account.put("role", upper(m.getRole()));
        account.put("assignedCinemaId", m.getCinemaId());
        account.put("assignedCinemaName", m.getCinemaId() != null ? cinemaNames.get(m.getCinemaId()) : null);
        account.put("createdAt", m.getCreatedAt());
        account.put("lastLoginAt", m.getLastLoginAt());

        // Section B: Cinema Assignments
        List<ManagerCinemaAssignment> assignEntities = assignmentRepository
                .findByManagerUserIdOrderByEffectiveStartAtDescIdDesc(m.getUserId());
        List<Map<String, Object>> assignments = new ArrayList<>();
        Set<Long> relatedCinemaIds = new HashSet<>();
        if (m.getCinemaId() != null) relatedCinemaIds.add(m.getCinemaId());
        for (ManagerCinemaAssignment a : assignEntities) {
            relatedCinemaIds.add(a.getCinemaId());
            Map<String, Object> am = new LinkedHashMap<>();
            am.put("id", a.getId());
            am.put("cinemaId", a.getCinemaId());
            am.put("cinemaName", cinemaNames.getOrDefault(a.getCinemaId(), "Cinema #" + a.getCinemaId()));
            am.put("status", a.getStatus());
            am.put("effectiveStartAt", a.getEffectiveStartAt());
            am.put("effectiveEndAt", a.getEffectiveEndAt());
            am.put("assignedByAdminName", a.getAssignedByAdminId() != null ? userNames.get(a.getAssignedByAdminId()) : null);
            am.put("endedByAdminName", a.getEndedByAdminId() != null ? userNames.get(a.getEndedByAdminId()) : null);
            am.put("assignmentReason", a.getAssignmentReason());
            am.put("endReason", a.getEndReason());
            assignments.add(am);
        }

        // Scope operational/financial metrics to manager's own actions + current assigned cinema
        Long curCinemaId = m.getCinemaId();
        List<RefundRequest> cinemaOrManagerRefunds = refundRequestRepository.findAll().stream()
                .filter(r -> (curCinemaId != null && r.getCinema() != null && curCinemaId.equals(r.getCinema().getCinemaId()))
                        || (r.getReviewedBy() != null && m.getUserId().equals(r.getReviewedBy().getUserId())))
                .toList();
        Set<Long> reqIds = cinemaOrManagerRefunds.stream().map(RefundRequest::getId).collect(Collectors.toSet());

        List<PayOsPayoutTransaction> payouts = payoutRepository.findAll().stream()
                .filter(p -> m.getUserId().equals(p.getInitiatedBy())
                        || (p.getRefundRequest() != null && reqIds.contains(p.getRefundRequest().getId())))
                .sorted(Comparator.comparing(PayOsPayoutTransaction::getInitiatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<RefundAppeal> appeals = refundAppealRepository.findAppealsForQueue(null, null).stream()
                .filter(a -> (a.getReviewedBy() != null && m.getUserId().equals(a.getReviewedBy().getUserId()))
                        || (curCinemaId != null && a.getRefundRequest() != null && a.getRefundRequest().getCinema() != null
                        && curCinemaId.equals(a.getRefundRequest().getCinema().getCinemaId())))
                .toList();

        List<IncidentReport> incidents = incidentRepository.findAll().stream()
                .filter(i -> (i.getManagerVerifiedBy() != null && m.getUserId().equals(i.getManagerVerifiedBy().getUserId()))
                        || (i.getReportedByStaff() != null && m.getUserId().equals(i.getReportedByStaff().getUserId()))
                        || (curCinemaId != null && i.getCinema() != null && curCinemaId.equals(i.getCinema().getCinemaId())))
                .toList();

        // Section C: Operational Performance
        long received = cinemaOrManagerRefunds.size();
        long processed = cinemaOrManagerRefunds.stream()
                .filter(r -> r.getReviewedBy() != null && m.getUserId().equals(r.getReviewedBy().getUserId()))
                .count();
        long approved = cinemaOrManagerRefunds.stream()
                .filter(r -> Set.of("APPROVED", "PARTIALLY_APPROVED", "AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED",
                                "PAYOUT_PROCESSING", "PAYOUT_SUCCEEDED", "COMPLETED").contains(upper(r.getRequestStatus()))
                        || Set.of("APPROVED", "PROCESSING", "SUCCESS").contains(upper(r.getWorkflowStatus())))
                .count();
        long rejected = cinemaOrManagerRefunds.stream()
                .filter(r -> Set.of("REJECTED", "INELIGIBLE", "PAYOUT_REJECTED").contains(upper(r.getRequestStatus()))
                        || "REJECTED".equals(upper(r.getWorkflowStatus())))
                .count();
        long succPayouts = payouts.stream().filter(p -> "SUCCEEDED".equalsIgnoreCase(p.getStatus())).count();
        long failPayouts = payouts.stream().filter(p -> "FAILED".equalsIgnoreCase(p.getStatus())).count();
        long procPayouts = payouts.stream().filter(p -> Set.of("PROCESSING", "PENDING").contains(upper(p.getStatus()))
                && !"UNKNOWN_OUTCOME".equalsIgnoreCase(p.getTransactionState())).count();
        long unkPayouts = payouts.stream().filter(p -> "UNKNOWN".equalsIgnoreCase(p.getStatus())
                || "UNKNOWN_OUTCOME".equalsIgnoreCase(p.getTransactionState())).count();
        long appealsSubmitted = appeals.size();
        long appealsResolved = appeals.stream()
                .filter(a -> Set.of("APPEAL_ACCEPTED", "APPEAL_REJECTED").contains(upper(a.getStatus())))
                .count();
        long incidentsCreated = incidents.size();
        long incidentsResolved = incidents.stream()
                .filter(i -> Set.of("VERIFIED", "RESOLVED", "REJECTED").contains(upper(i.getStatus())))
                .count();

        Map<String, Object> performance = new LinkedHashMap<>();
        performance.put("refundRequestsReceived", received);
        performance.put("refundRequestsProcessed", processed);
        performance.put("approvedRefunds", approved);
        performance.put("rejectedRefunds", rejected);
        performance.put("successfulPayouts", succPayouts);
        performance.put("failedPayouts", failPayouts);
        performance.put("processingPayouts", procPayouts);
        performance.put("unknownPayouts", unkPayouts);
        performance.put("appealsSubmitted", appealsSubmitted);
        performance.put("appealsResolved", appealsResolved);
        performance.put("incidentsCreated", incidentsCreated);
        performance.put("incidentsResolved", incidentsResolved);

        // Section D: Financial Activity
        long totalApprovedVnd = cinemaOrManagerRefunds.stream()
                .mapToLong(r -> r.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(r.getApprovedCashTotal()) : 0L)
                .sum();
        long totalPaidVnd = payouts.stream()
                .filter(p -> "SUCCEEDED".equalsIgnoreCase(p.getStatus()) && p.getAmount() != null)
                .mapToLong(PayOsPayoutTransaction::getAmount)
                .sum();
        long outstandingPayoutVnd = cinemaOrManagerRefunds.stream()
                .filter(r -> Set.of("AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED", "PAYOUT_PROCESSING").contains(upper(r.getRequestStatus())))
                .mapToLong(r -> r.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(r.getApprovedCashTotal()) : 0L)
                .sum();
        long failedOrUnresolvedCount = failPayouts + unkPayouts + procPayouts;
        long providerFeesVnd = cinemaOrManagerRefunds.stream()
                .mapToLong(r -> r.getFeeAmountVnd() != null ? r.getFeeAmountVnd() : 0L)
                .sum();
        List<Map<String, Object>> payoutRefs = payouts.stream().limit(25).map(p -> {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("id", p.getId());
            pm.put("referenceId", p.getReferenceId());
            pm.put("refundRequestId", p.getRefundRequest() != null ? p.getRefundRequest().getId() : null);
            pm.put("refundRequestCode", p.getRefundRequest() != null ? p.getRefundRequest().getRequestCode() : null);
            pm.put("amountVnd", p.getAmount());
            pm.put("status", p.getStatus());
            pm.put("transactionState", p.getTransactionState());
            pm.put("initiatedAt", p.getInitiatedAt());
            return pm;
        }).toList();

        Map<String, Object> financial = new LinkedHashMap<>();
        financial.put("totalApprovedRefundVnd", totalApprovedVnd);
        financial.put("totalPaidVnd", totalPaidVnd);
        financial.put("outstandingPayoutVnd", outstandingPayoutVnd);
        financial.put("failedOrUnresolvedTransactionsCount", failedOrUnresolvedCount);
        financial.put("providerFeesVnd", providerFeesVnd);
        financial.put("payoutReferences", payoutRefs);

        // Section E: Activity, Handovers & Anomaly Alerts
        List<RefundAuditLog> logs = auditLogRepository.findAll().stream()
                .filter(l -> m.getUserId().equals(l.getActorUserId())
                        || m.getUserId().equals(l.getEntityId())
                        || (curCinemaId != null && curCinemaId.equals(l.getCinemaId())))
                .sorted(Comparator.comparing(RefundAuditLog::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(40)
                .toList();

        List<ManagerHandover> handovers = handoverRepository
                .findByOutgoingManagerIdOrIncomingManagerIdOrderByEffectiveAtDescIdDesc(m.getUserId(), m.getUserId());

        List<Map<String, Object>> alerts = alertRepository.findAllByOrderByDetectedAtDescIdDesc().stream()
                .filter(a -> m.getUserId().equals(a.getManagerUserId())
                        || (curCinemaId != null && curCinemaId.equals(a.getCinemaId())))
                .map(a -> anomalyService != null ? anomalyService.toAlertDto(a) : Map.<String, Object>of("alertCode", a.getAlertCode(), "title", a.getTitle(), "status", a.getStatus()))
                .toList();

        Map<String, Object> auditAndAlerts = new LinkedHashMap<>();
        auditAndAlerts.put("auditLogs", logs.stream().map(this::toAuditSummaryMap).toList());
        auditAndAlerts.put("handovers", handovers.stream().map(h -> toHandoverDto(h, cinemaNames, userNames)).toList());
        auditAndAlerts.put("alerts", alerts);

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("account", account);
        profile.put("assignments", assignments);
        profile.put("performance", performance);
        profile.put("financial", financial);
        profile.put("auditAndAlerts", auditAndAlerts);
        return profile;
    }

    // ------------------------------------------------------------------ 3.4 Create Manager Account

    @Transactional
    public Map<String, Object> createManagerAccount(String fullName,
                                                    String email,
                                                    String phone,
                                                    Long cinemaId,
                                                    String rawPassword,
                                                    String reason,
                                                    Long adminUserId) {
        User admin = requireActiveAdmin(adminUserId);
        if (cinemaId != null && cinemaId > 0) {
            Cinema cinema = cinemaRepository.findById(cinemaId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));
            if (!authorityService.findActiveAssignedManagers(cinemaId).isEmpty()) {
                throw new BusinessException(HttpStatus.CONFLICT, "CINEMA_ALREADY_HAS_ACTIVE_MANAGER",
                        "Cinema " + cinema.getCinemaName() + " already has an active Manager. Please create an unassigned Manager or use Replace Manager (Handover).");
            }
        }
        User created;
        try {
            created = adminAccountService.createManagedAccount(fullName, email, phone, "MANAGER", null, rawPassword, admin.getUserId());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_MANAGER_ACCOUNT", ex.getMessage());
        }
        recordAudit(admin, null, created.getUserId(), "MANAGER_ACCOUNT_POLICY", "MANAGER_CREATED",
                Map.of("email", created.getEmail(), "fullName", created.getFullName()));
        if (cinemaId != null && cinemaId > 0) {
            String effectiveReason = (reason != null && reason.trim().length() >= 5)
                    ? reason.trim()
                    : "Assigned as cinema manager upon account creation";
            return assignManagerToCinema(created.getUserId(), cinemaId, effectiveReason, false, adminUserId);
        }
        return getManagerProfile(created.getUserId());
    }

    // ------------------------------------------------------------------ 4 & 5 Cinema Assignment & Safe Handover

    @Transactional(readOnly = true)
    public Map<String, Object> getCinemaAssignmentsOverview() {
        List<Cinema> cinemas = cinemaRepository.findAll(Sort.by(Sort.Direction.ASC, "cinemaId"));
        List<User> allManagers = userRepository.findByRoleIgnoreCase("MANAGER");
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUserId, User::getFullName, (a, b) -> a));
        Map<Long, String> cinemaNames = cinemas.stream()
                .collect(Collectors.toMap(Cinema::getCinemaId, Cinema::getCinemaName, (a, b) -> a));

        List<RefundRequest> allRefunds = refundRequestRepository.findAll();
        List<RefundAppeal> allAppeals = refundAppealRepository.findAppealsForQueue(null, null);
        List<IncidentReport> allIncidents = incidentRepository.findAll();
        List<PayOsPayoutTransaction> allPayouts = payoutRepository.findAll();

        List<Map<String, Object>> cinemaRows = new ArrayList<>();
        for (Cinema c : cinemas) {
            List<User> activeMgrs = authorityService.findActiveAssignedManagers(c.getCinemaId());
            List<ManagerCinemaAssignment> activeAssigns = assignmentRepository
                    .findByCinemaIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(c.getCinemaId(), "ACTIVE");
            ManagerCinemaAssignment latestEnded = assignmentRepository
                    .findByCinemaIdOrderByEffectiveStartAtDescIdDesc(c.getCinemaId()).stream()
                    .filter(a -> !"ACTIVE".equalsIgnoreCase(a.getStatus()))
                    .findFirst().orElse(null);

            WorkloadSnapshot snap = computeWorkloadSnapshot(c.getCinemaId(), allRefunds, allAppeals, allIncidents, allPayouts);
            CinemaRefundAuthorityService.TakeoverInfo takeover = activeMgrs.isEmpty()
                    ? authorityService.findActiveAdminTakeover(c.getCinemaId()) : null;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("cinemaId", c.getCinemaId());
            row.put("cinemaName", c.getCinemaName());
            row.put("city", c.getCity());
            row.put("hasActiveManager", !activeMgrs.isEmpty());
            row.put("activeManagers", activeMgrs.stream().map(u -> {
                Map<String, Object> um = new LinkedHashMap<>();
                um.put("userId", u.getUserId());
                um.put("fullName", u.getFullName());
                um.put("email", u.getEmail());
                um.put("accountStatus", u.getAccountStatus());
                um.put("lastLoginAt", u.getLastLoginAt());
                return um;
            }).toList());
            row.put("activeAssignmentId", activeAssigns.isEmpty() ? null : activeAssigns.get(0).getId());
            row.put("assignmentStatus", !activeMgrs.isEmpty() ? "ACTIVE" : (latestEnded != null ? latestEnded.getStatus() : "UNASSIGNED"));
            row.put("operationalOwner", authorityService.resolveCurrentOperationalOwnerLabel(c.getCinemaId(), null));
            row.put("adminTakeoverActive", takeover != null && takeover.active());
            row.put("workload", snap.toMap());
            if (latestEnded != null) {
                row.put("formerManagerName", userNames.get(latestEnded.getManagerUserId()));
                row.put("unassignedAt", latestEnded.getEffectiveEndAt());
                row.put("endReason", latestEnded.getEndReason());
            }
            cinemaRows.add(row);
        }

        List<Map<String, Object>> history = assignmentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .limit(100)
                .map(a -> toAssignmentDto(a, cinemaNames, userNames))
                .toList();

        List<Map<String, Object>> eligibleManagers = allManagers.stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(u.getAccountStatus()))
                .map(u -> Map.<String, Object>of(
                        "userId", u.getUserId(),
                        "fullName", u.getFullName(),
                        "email", u.getEmail(),
                        "currentCinemaId", u.getCinemaId() != null ? u.getCinemaId() : 0L,
                        "currentCinemaName", u.getCinemaId() != null ? cinemaNames.getOrDefault(u.getCinemaId(), "") : "Unassigned"
                ))
                .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cinemas", cinemaRows);
        out.put("assignmentHistory", history);
        out.put("eligibleManagers", eligibleManagers);
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> previewCinemaHandover(Long cinemaId) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));
        WorkloadSnapshot snap = computeWorkloadSnapshot(
                cinemaId,
                refundRequestRepository.findAll(),
                refundAppealRepository.findAppealsForQueue(null, null),
                incidentRepository.findAll(),
                payoutRepository.findAll()
        );
        List<User> activeManagers = authorityService.findActiveAssignedManagers(cinemaId);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cinemaId", cinema.getCinemaId());
        out.put("cinemaName", cinema.getCinemaName());
        out.put("outgoingManagers", activeManagers.stream().map(u -> Map.of(
                "userId", u.getUserId(),
                "fullName", u.getFullName(),
                "email", u.getEmail(),
                "accountStatus", u.getAccountStatus()
        )).toList());
        out.put("workload", snap.toMap());
        out.put("preservedPayoutReferences", snap.inFlightPayoutRefs);
        out.put("safetyNote", "Review history, appeals, incidents, and in-flight PROCESSING/UNKNOWN PayOS payout references will be preserved intact (no duplicate transactions created).");
        return out;
    }

    @Transactional
    public Map<String, Object> assignManagerToCinema(Long managerId,
                                                     Long cinemaId,
                                                     String reason,
                                                     boolean replaceExisting,
                                                     Long adminUserId) {
        User admin = requireActiveAdmin(adminUserId);
        String cleanReason = requireReason(reason, "Please enter a manager assignment reason (at least 5 characters).");

        User incoming = userRepository.findByIdForUpdate(managerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MANAGER_NOT_FOUND", "Manager not found."));
        if (!"MANAGER".equalsIgnoreCase(incoming.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NOT_A_MANAGER", "Only MANAGER accounts can be assigned.");
        }
        if (!"ACTIVE".equalsIgnoreCase(incoming.getAccountStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "MANAGER_NOT_ACTIVE",
                    "Manager " + incoming.getFullName() + " currently has status " + incoming.getAccountStatus() + " and cannot be assigned to a cinema.");
        }
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));

        if (assignmentRepository.findFirstByManagerUserIdAndCinemaIdAndStatusIgnoreCase(managerId, cinemaId, "ACTIVE").isPresent()
                && Objects.equals(cinemaId, incoming.getCinemaId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_ACTIVE_ASSIGNMENT",
                    "This manager is already actively assigned to " + cinema.getCinemaName() + ".");
        }

        LocalDateTime now = LocalDateTime.now();
        List<User> currentCinemaManagers = userRepository.findByRoleIgnoreCaseAndCinemaId("MANAGER", cinemaId).stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(u.getAccountStatus()) && !u.getUserId().equals(managerId))
                .toList();

        if (!currentCinemaManagers.isEmpty() && !replaceExisting) {
            throw new BusinessException(HttpStatus.CONFLICT, "CINEMA_ALREADY_HAS_ACTIVE_MANAGER",
                    "Cinema " + cinema.getCinemaName() + " already has an active Manager (" + currentCinemaManagers.get(0).getFullName()
                            + "). Please use the Replace Manager / Handover workflow to transfer authority safely.");
        }

        boolean wasManagerless = currentCinemaManagers.isEmpty() && authorityService.findActiveAssignedManagers(cinemaId).isEmpty();
        WorkloadSnapshot snap = computeWorkloadSnapshot(
                cinemaId,
                refundRequestRepository.findAll(),
                refundAppealRepository.findAppealsForQueue(null, null),
                incidentRepository.findAll(),
                payoutRepository.findAll()
        );

        // End incoming manager's prior active assignment elsewhere (1 primary cinema per manager)
        endManagerActiveAssignments(incoming.getUserId(), admin.getUserId(), "Transferred to " + cinema.getCinemaName() + ": " + cleanReason, now);

        User outgoingPrimary = currentCinemaManagers.isEmpty() ? null : currentCinemaManagers.get(0);
        for (User outMgr : currentCinemaManagers) {
            User lockedOut = userRepository.findByIdForUpdate(outMgr.getUserId()).orElse(outMgr);
            endCinemaActiveAssignmentsForUser(lockedOut.getUserId(), cinemaId, admin.getUserId(), "Handed over to new Manager: " + cleanReason, now);
            lockedOut.setCinemaId(null);
            userRepository.save(lockedOut);
            if (sessionManagementService != null) {
                sessionManagementService.invalidateUserSessions(lockedOut.getUserId());
            }
        }
        // Also close any lingering ACTIVE rows on target cinema
        for (ManagerCinemaAssignment stale : assignmentRepository
                .findByCinemaIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(cinemaId, "ACTIVE")) {
            stale.setStatus("ENDED");
            stale.setActivePairLock(null);
            stale.setEffectiveEndAt(now);
            stale.setEndedByAdminId(admin.getUserId());
            stale.setEndReason("Replaced by assignment to " + incoming.getFullName() + ": " + cleanReason);
            assignmentRepository.save(stale);
        }

        incoming.setCinemaId(cinemaId);
        userRepository.save(incoming);

        ManagerCinemaAssignment assignment = new ManagerCinemaAssignment();
        assignment.setManagerUserId(incoming.getUserId());
        assignment.setCinemaId(cinemaId);
        assignment.setStatus("ACTIVE");
        assignment.setActivePairLock(incoming.getUserId() + ":" + cinemaId);
        assignment.setEffectiveStartAt(now);
        assignment.setAssignedByAdminId(admin.getUserId());
        assignment.setAssignmentReason(cleanReason);
        assignment = assignmentRepository.save(assignment);

        String hoType = outgoingPrimary != null ? "MANAGER_CHANGE" : (wasManagerless ? "MANAGER_RETURNED" : "MANAGER_ASSIGNED");
        ManagerHandover handover = saveHandoverRecord(cinema, outgoingPrimary, incoming, null, admin, hoType, cleanReason, snap, now);

        recordAudit(admin, cinemaId, assignment.getId(), "MANAGER_CINEMA_ASSIGNMENT", hoType,
                Map.of("incomingManagerId", incoming.getUserId(),
                        "outgoingManagerId", outgoingPrimary != null ? outgoingPrimary.getUserId() : 0L,
                        "handoverCode", handover.getHandoverCode(),
                        "reason", cleanReason));

        if (userNotificationService != null) {
            userNotificationService.notifyManagerCinemaAssigned(incoming, cinema, assignment.getId(), cleanReason);
            userNotificationService.notifyManagerHandover(incoming, cinema, handover.getHandoverCode(), "Incoming Manager", cleanReason);
            if (outgoingPrimary != null) {
                userNotificationService.notifyManagerAssignmentRevoked(outgoingPrimary, cinema, assignment.getId(), cleanReason);
                userNotificationService.notifyManagerHandover(outgoingPrimary, cinema, handover.getHandoverCode(), "Outgoing Manager", cleanReason);
            }
        }
        if (refundEmailService != null) {
            refundEmailService.enqueueGovernanceEmail(incoming.getEmail(), "MANAGER_ASSIGNED",
                    "BOX Cinema - Cinema Manager Assignment: " + cinema.getCinemaName(),
                    "<p>You have been assigned full operational authority for <strong>" + cinema.getCinemaName() + "</strong>.</p><p>Handover Code: <strong>" + handover.getHandoverCode() + "</strong></p><p>Reason: " + cleanReason + "</p>",
                    "EMAIL:HO_IN:" + handover.getHandoverCode() + ":" + incoming.getUserId());
            if (outgoingPrimary != null) {
                refundEmailService.enqueueGovernanceEmail(outgoingPrimary.getEmail(), "MANAGER_HANDOVER",
                        "BOX Cinema - Cinema Manager Handover: " + cinema.getCinemaName(),
                        "<p>Management authority for <strong>" + cinema.getCinemaName() + "</strong> has been handed over.</p><p>Handover Code: <strong>" + handover.getHandoverCode() + "</strong></p><p>Reason: " + cleanReason + "</p>",
                        "EMAIL:HO_OUT:" + handover.getHandoverCode() + ":" + outgoingPrimary.getUserId());
            }
        }

        if (anomalyService != null) {
            anomalyService.scanAndPersistAnomalies();
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("assignmentId", assignment.getId());
        out.put("handoverCode", handover.getHandoverCode());
        out.put("handoverType", hoType);
        out.put("cinemaId", cinemaId);
        out.put("cinemaName", cinema.getCinemaName());
        out.put("incomingManagerId", incoming.getUserId());
        out.put("outgoingManagerId", outgoingPrimary != null ? outgoingPrimary.getUserId() : null);
        out.put("workload", snap.toMap());
        out.put("preservedPayoutReferences", snap.inFlightPayoutRefs);
        return out;
    }

    @Transactional
    public Map<String, Object> revokeAssignment(Long assignmentId, String reason, Long adminUserId) {
        User admin = requireActiveAdmin(adminUserId);
        String cleanReason = requireReason(reason, "Please enter an unassignment reason (at least 5 characters).");

        ManagerCinemaAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ASSIGNMENT_NOT_FOUND", "Cinema assignment not found."));
        if (!"ACTIVE".equalsIgnoreCase(assignment.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "ASSIGNMENT_NOT_ACTIVE", "This assignment has already ended.");
        }
        Cinema cinema = cinemaRepository.findById(assignment.getCinemaId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));
        User outgoing = userRepository.findByIdForUpdate(assignment.getManagerUserId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MANAGER_NOT_FOUND", "Manager not found."));

        LocalDateTime now = LocalDateTime.now();
        WorkloadSnapshot snap = computeWorkloadSnapshot(
                cinema.getCinemaId(),
                refundRequestRepository.findAll(),
                refundAppealRepository.findAppealsForQueue(null, null),
                incidentRepository.findAll(),
                payoutRepository.findAll()
        );

        assignment.setStatus("REVOKED");
        assignment.setActivePairLock(null);
        assignment.setEffectiveEndAt(now);
        assignment.setEndedByAdminId(admin.getUserId());
        assignment.setEndReason(cleanReason);
        assignmentRepository.save(assignment);

        if (cinema.getCinemaId().equals(outgoing.getCinemaId())) {
            outgoing.setCinemaId(null);
            userRepository.save(outgoing);
        }
        if (sessionManagementService != null) {
            sessionManagementService.invalidateUserSessions(outgoing.getUserId());
        }

        ManagerHandover handover = saveHandoverRecord(cinema, outgoing, null, null, admin, "ASSIGNMENT_REVOKED", cleanReason, snap, now);
        recordAudit(admin, cinema.getCinemaId(), assignment.getId(), "MANAGER_CINEMA_ASSIGNMENT", "ASSIGNMENT_REVOKED",
                Map.of("outgoingManagerId", outgoing.getUserId(), "handoverCode", handover.getHandoverCode(), "reason", cleanReason));

        if (userNotificationService != null) {
            userNotificationService.notifyManagerAssignmentRevoked(outgoing, cinema, assignment.getId(), cleanReason);
            if (!authorityService.hasActiveAssignedManager(cinema.getCinemaId())) {
                userNotificationService.notifyAdminsCinemaUnassigned(authorityService.findActiveAdmins(), cinema, handover.getHandoverCode(), cleanReason);
            }
        }
        if (refundEmailService != null) {
            refundEmailService.enqueueGovernanceEmail(outgoing.getEmail(), "ASSIGNMENT_REVOKED",
                    "BOX Cinema - Cinema Assignment Revoked: " + cinema.getCinemaName(),
                    "<p>Your Cinema Manager assignment at <strong>" + cinema.getCinemaName() + "</strong> has been revoked.</p><p>Reason: " + cleanReason + "</p>",
                    "EMAIL:REVOKE:" + handover.getHandoverCode() + ":" + outgoing.getUserId());
        }

        return Map.of(
                "assignmentId", assignment.getId(),
                "status", "REVOKED",
                "handoverCode", handover.getHandoverCode(),
                "cinemaNowManagerless", !authorityService.hasActiveAssignedManager(cinema.getCinemaId()),
                "workload", snap.toMap()
        );
    }

    // ------------------------------------------------------------------ Suspend & Reactivate Manager

    @Transactional
    public Map<String, Object> suspendManager(Long managerId, String reason, Long adminUserId) {
        User admin = requireActiveAdmin(adminUserId);
        String cleanReason = requireReason(reason, "Please enter a suspension reason (at least 5 characters).");

        User target = userRepository.findByIdForUpdate(managerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MANAGER_NOT_FOUND", "Manager not found."));
        if (!"MANAGER".equalsIgnoreCase(target.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NOT_A_MANAGER", "Applies to MANAGER accounts only.");
        }
        if ("SUSPENDED".equalsIgnoreCase(target.getAccountStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_SUSPENDED", "This manager is already suspended.");
        }

        LocalDateTime now = LocalDateTime.now();
        target.setAccountStatus("SUSPENDED");
        userRepository.saveAndFlush(target);
        if (sessionManagementService != null) {
            sessionManagementService.invalidateUserSessions(target.getUserId());
        }

        String handoverCode = null;
        boolean cinemaEnteredReplacement = false;
        if (target.getCinemaId() != null) {
            Cinema cinema = cinemaRepository.findById(target.getCinemaId()).orElse(null);
            if (cinema != null) {
                WorkloadSnapshot snap = computeWorkloadSnapshot(
                        cinema.getCinemaId(),
                        refundRequestRepository.findAll(),
                        refundAppealRepository.findAppealsForQueue(null, null),
                        incidentRepository.findAll(),
                        payoutRepository.findAll()
                );
                ManagerHandover ho = saveHandoverRecord(cinema, target, null, null, admin, "MANAGER_SUSPENDED", cleanReason, snap, now);
                handoverCode = ho.getHandoverCode();
                cinemaEnteredReplacement = !authorityService.hasActiveAssignedManager(cinema.getCinemaId());
                if (userNotificationService != null && cinemaEnteredReplacement) {
                    userNotificationService.notifyAdminsCinemaUnassigned(authorityService.findActiveAdmins(), cinema, handoverCode,
                            "Manager " + target.getFullName() + " suspended: " + cleanReason);
                }
            }
        }

        recordAudit(admin, target.getCinemaId(), target.getUserId(), "MANAGER_ACCOUNT_POLICY", "MANAGER_SUSPENDED",
                Map.of("managerId", target.getUserId(), "reason", cleanReason, "handoverCode", safe(handoverCode)));

        if (refundEmailService != null) {
            refundEmailService.enqueueGovernanceEmail(target.getEmail(), "MANAGER_SUSPENDED",
                    "BOX Cinema - Manager Account Suspension Notice",
                    "<p>Your Manager account has been temporarily suspended.</p><p>Reason: " + cleanReason + "</p>",
                    "EMAIL:SUSPEND:" + target.getUserId() + ":" + now.format(CODE_FMT));
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("userId", target.getUserId());
        out.put("accountStatus", "SUSPENDED");
        out.put("handoverCode", handoverCode);
        out.put("cinemaEnteredReplacement", cinemaEnteredReplacement);
        return out;
    }

    @Transactional
    public Map<String, Object> reactivateManager(Long managerId, String reason, Long adminUserId) {
        User admin = requireActiveAdmin(adminUserId);
        String cleanReason = requireReason(reason, "Please enter a reactivation reason (at least 5 characters).");

        User target = userRepository.findByIdForUpdate(managerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MANAGER_NOT_FOUND", "Manager not found."));
        if (!"MANAGER".equalsIgnoreCase(target.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NOT_A_MANAGER", "Applies to MANAGER accounts only.");
        }
        if ("ACTIVE".equalsIgnoreCase(target.getAccountStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_ACTIVE", "Manager account is already ACTIVE.");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean clearedStaleAssignment = false;
        if (target.getCinemaId() != null) {
            Long assignedCid = target.getCinemaId();
            boolean activeOtherExists = userRepository.findByRoleIgnoreCaseAndCinemaId("MANAGER", assignedCid).stream()
                    .anyMatch(u -> !u.getUserId().equals(target.getUserId()) && "ACTIVE".equalsIgnoreCase(u.getAccountStatus()));
            boolean hasActiveRecord = assignmentRepository
                    .findFirstByManagerUserIdAndCinemaIdAndStatusIgnoreCase(target.getUserId(), assignedCid, "ACTIVE")
                    .isPresent();
            if (activeOtherExists || !hasActiveRecord) {
                endCinemaActiveAssignmentsForUser(target.getUserId(), assignedCid, admin.getUserId(),
                        "Cinema already has a new Manager or the previous assignment is no longer valid upon reactivation", now);
                target.setCinemaId(null);
                clearedStaleAssignment = true;
            }
        }

        target.setAccountStatus("ACTIVE");
        userRepository.saveAndFlush(target);

        recordAudit(admin, target.getCinemaId(), target.getUserId(), "MANAGER_ACCOUNT_POLICY", "MANAGER_REACTIVATED",
                Map.of("managerId", target.getUserId(), "reason", cleanReason, "clearedStaleAssignment", clearedStaleAssignment));

        return Map.of(
                "userId", target.getUserId(),
                "accountStatus", "ACTIVE",
                "assignedCinemaId", target.getCinemaId() != null ? target.getCinemaId() : 0L,
                "clearedStaleAssignment", clearedStaleAssignment
        );
    }

    // ------------------------------------------------------------------ Handovers & Replacement Operations

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listHandovers(Long cinemaIdFilter, Long managerIdFilter) {
        Map<Long, String> cinemaNames = cinemaRepository.findAll().stream()
                .collect(Collectors.toMap(Cinema::getCinemaId, Cinema::getCinemaName, (a, b) -> a));
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUserId, User::getFullName, (a, b) -> a));
        return handoverRepository.findAllByOrderByEffectiveAtDescIdDesc().stream()
                .filter(h -> cinemaIdFilter == null || cinemaIdFilter.equals(h.getCinemaId()))
                .filter(h -> managerIdFilter == null || managerIdFilter.equals(h.getOutgoingManagerId())
                        || managerIdFilter.equals(h.getIncomingManagerId()))
                .map(h -> toHandoverDto(h, cinemaNames, userNames))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listReplacementCinemas() {
        List<Cinema> cinemas = cinemaRepository.findAll(Sort.by(Sort.Direction.ASC, "cinemaId"));
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUserId, User::getFullName, (a, b) -> a));
        List<RefundRequest> allRefunds = refundRequestRepository.findAll();
        List<RefundAppeal> allAppeals = refundAppealRepository.findAppealsForQueue(null, null);
        List<IncidentReport> allIncidents = incidentRepository.findAll();
        List<PayOsPayoutTransaction> allPayouts = payoutRepository.findAll();

        List<Map<String, Object>> out = new ArrayList<>();
        for (Cinema c : cinemas) {
            if (authorityService.hasActiveAssignedManager(c.getCinemaId())) {
                continue;
            }
            ManagerCinemaAssignment latestEnded = assignmentRepository
                    .findByCinemaIdOrderByEffectiveStartAtDescIdDesc(c.getCinemaId()).stream()
                    .filter(a -> !"ACTIVE".equalsIgnoreCase(a.getStatus()))
                    .findFirst().orElse(null);
            ManagerHandover latestHo = handoverRepository.findByCinemaIdOrderByEffectiveAtDescIdDesc(c.getCinemaId()).stream()
                    .findFirst().orElse(null);
            WorkloadSnapshot snap = computeWorkloadSnapshot(c.getCinemaId(), allRefunds, allAppeals, allIncidents, allPayouts);
            CinemaRefundAuthorityService.TakeoverInfo takeover = authorityService.findActiveAdminTakeover(c.getCinemaId());

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("cinemaId", c.getCinemaId());
            row.put("cinemaName", c.getCinemaName());
            row.put("city", c.getCity());
            String formerMgr = latestEnded != null ? userNames.get(latestEnded.getManagerUserId())
                    : (latestHo != null && latestHo.getOutgoingManagerId() != null ? userNames.get(latestHo.getOutgoingManagerId()) : null);
            row.put("formerManagerName", formerMgr != null ? formerMgr : "Never assigned");
            row.put("assignmentStatus", latestEnded != null ? latestEnded.getStatus() : "UNASSIGNED");
            row.put("unassignedAt", latestEnded != null ? latestEnded.getEffectiveEndAt() : (latestHo != null ? latestHo.getEffectiveAt() : null));
            row.put("endReason", latestEnded != null ? latestEnded.getEndReason() : (latestHo != null ? latestHo.getReason() : null));
            row.put("pendingRefundsCount", snap.pendingRefunds + snap.underVerification + snap.waitingInfo + snap.awaitingPayout);
            row.put("pendingAppealsCount", snap.pendingAppeals);
            row.put("activeIncidentsCount", snap.activeIncidents);
            row.put("reconciliationPayoutsCount", snap.processingPayouts + snap.unknownPayouts + snap.failedPayouts);
            row.put("preservedPayoutReferences", snap.inFlightPayoutRefs);
            row.put("adminTakeoverActive", takeover != null && takeover.active());
            row.put("adminTakeoverByName", takeover != null ? takeover.adminName() : null);
            row.put("adminTakeoverAt", takeover != null ? takeover.takenOverAt() : null);
            row.put("adminTakeoverReason", takeover != null ? takeover.reason() : null);
            out.add(row);
        }
        return out;
    }

    @Transactional
    public Map<String, Object> takeOverCinemaOperations(Long cinemaId, String reason, Long adminUserId) {
        User admin = requireActiveAdmin(adminUserId);
        String cleanReason = requireReason(reason, "Please enter an operations takeover reason (at least 5 characters).");
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));

        CinemaRefundAuthorityService.TakeoverInfo info = authorityService.takeOverRefundOperations(
                admin.getUserId(), cinemaId, null, cleanReason);

        WorkloadSnapshot snap = computeWorkloadSnapshot(
                cinemaId,
                refundRequestRepository.findAll(),
                refundAppealRepository.findAppealsForQueue(null, null),
                incidentRepository.findAll(),
                payoutRepository.findAll()
        );
        ManagerHandover handover = saveHandoverRecord(cinema, null, null, admin, admin, "ADMIN_TAKEOVER", cleanReason, snap, LocalDateTime.now());

        if (refundEmailService != null) {
            refundEmailService.enqueueGovernanceEmail(admin.getEmail(), "ADMIN_TAKEOVER",
                    "BOX Cinema - Admin Operations Takeover Confirmed: " + cinema.getCinemaName(),
                    "<p>Admin <strong>" + admin.getFullName() + "</strong> has confirmed replacement operations takeover for <strong>"
                            + cinema.getCinemaName() + "</strong>.</p><p>Reason: " + cleanReason + "</p>",
                    "EMAIL:TAKEOVER:" + handover.getHandoverCode() + ":" + admin.getUserId());
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("takeover", info);
        out.put("handoverCode", handover.getHandoverCode());
        out.put("cinemaId", cinemaId);
        out.put("cinemaName", cinema.getCinemaName());
        out.put("workload", snap.toMap());
        out.put("preservedPayoutReferences", snap.inFlightPayoutRefs);
        return out;
    }

    // ------------------------------------------------------------------ 5 Manager Activity Monitoring

    @Transactional(readOnly = true)
    public Map<String, Object> getManagerMonitoring(Long managerIdFilter,
                                                    Long cinemaIdFilter,
                                                    LocalDateTime fromDate,
                                                    LocalDateTime toDate,
                                                    String refundStateFilter,
                                                    String appealStateFilter,
                                                    String payoutStateFilter) {
        Long effectiveCinemaId = cinemaIdFilter;
        if (managerIdFilter != null && effectiveCinemaId == null) {
            User mgr = userRepository.findById(managerIdFilter).orElse(null);
            if (mgr != null && mgr.getCinemaId() != null) {
                effectiveCinemaId = mgr.getCinemaId();
            }
        }
        final Long targetCinemaId = effectiveCinemaId;
        String cleanRefState = trimUpperOrNull(refundStateFilter);
        String cleanAppState = trimUpperOrNull(appealStateFilter);
        String cleanPayState = trimUpperOrNull(payoutStateFilter);

        List<RefundRequest> refunds = refundRequestRepository.findAll().stream()
                .filter(r -> targetCinemaId == null || (r.getCinema() != null && targetCinemaId.equals(r.getCinema().getCinemaId())))
                .filter(r -> managerIdFilter == null
                        || (r.getReviewedBy() != null && managerIdFilter.equals(r.getReviewedBy().getUserId()))
                        || (targetCinemaId != null && r.getCinema() != null && targetCinemaId.equals(r.getCinema().getCinemaId())))
                .filter(r -> inDateRange(r.getCreatedAt(), fromDate, toDate))
                .filter(r -> cleanRefState == null || cleanRefState.equalsIgnoreCase(r.getRequestStatus())
                        || cleanRefState.equalsIgnoreCase(r.getWorkflowStatus()))
                .sorted(Comparator.comparing(RefundRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        Set<Long> reqIds = refunds.stream().map(RefundRequest::getId).collect(Collectors.toSet());
        List<PayOsPayoutTransaction> payouts = payoutRepository.findAll().stream()
                .filter(p -> (managerIdFilter == null || managerIdFilter.equals(p.getInitiatedBy())
                        || (p.getRefundRequest() != null && reqIds.contains(p.getRefundRequest().getId())))
                        && (targetCinemaId == null || (p.getRefundRequest() != null && p.getRefundRequest().getCinema() != null
                        && targetCinemaId.equals(p.getRefundRequest().getCinema().getCinemaId()))))
                .filter(p -> inDateRange(p.getInitiatedAt(), fromDate, toDate))
                .filter(p -> cleanPayState == null || cleanPayState.equalsIgnoreCase(p.getStatus())
                        || cleanPayState.equalsIgnoreCase(p.getTransactionState()))
                .sorted(Comparator.comparing(PayOsPayoutTransaction::getInitiatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<RefundAppeal> appeals = refundAppealRepository.findAppealsForQueue(targetCinemaId, cleanAppState).stream()
                .filter(a -> managerIdFilter == null
                        || (a.getReviewedBy() != null && managerIdFilter.equals(a.getReviewedBy().getUserId()))
                        || (targetCinemaId != null))
                .filter(a -> inDateRange(a.getSubmittedAt(), fromDate, toDate))
                .toList();

        List<IncidentReport> incidents = incidentRepository.findAll().stream()
                .filter(i -> targetCinemaId == null || (i.getCinema() != null && targetCinemaId.equals(i.getCinema().getCinemaId())))
                .filter(i -> inDateRange(i.getCreatedAt(), fromDate, toDate))
                .sorted(Comparator.comparing(IncidentReport::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<Map<String, Object>> handovers = listHandovers(targetCinemaId, managerIdFilter);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("refundWorkload", refunds.stream().filter(ManagerGovernanceService::isPendingRefundWork).count());
        summary.put("refundActivityTotal", refunds.size());
        summary.put("successfulPayouts", payouts.stream().filter(p -> "SUCCEEDED".equalsIgnoreCase(p.getStatus())).count());
        summary.put("failedPayouts", payouts.stream().filter(p -> "FAILED".equalsIgnoreCase(p.getStatus())).count());
        summary.put("processingPayouts", payouts.stream().filter(p -> Set.of("PROCESSING", "PENDING").contains(upper(p.getStatus()))).count());
        summary.put("unknownPayouts", payouts.stream().filter(p -> "UNKNOWN".equalsIgnoreCase(p.getStatus())
                || "UNKNOWN_OUTCOME".equalsIgnoreCase(p.getTransactionState())).count());
        summary.put("appealWorkload", appeals.stream().filter(ManagerGovernanceService::isPendingAppealWork).count());
        summary.put("incidentActivity", incidents.size());
        summary.put("handoverEvents", handovers.size());

        List<Map<String, Object>> refundRows = refunds.stream().limit(50).map(r -> {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("id", r.getId());
            rm.put("requestCode", r.getRequestCode());
            rm.put("cinemaName", r.getCinema() != null ? r.getCinema().getCinemaName() : "-");
            rm.put("customerName", r.getCustomerName());
            rm.put("requestStatus", r.getRequestStatus());
            rm.put("payoutStatus", r.getPayoutStatus());
            rm.put("amountVnd", r.getApprovedCashTotal() != null && r.getApprovedCashTotal().compareTo(BigDecimal.ZERO) > 0
                    ? PurchaseSnapshotService.toVndLong(r.getApprovedCashTotal())
                    : PurchaseSnapshotService.toVndLong(r.getRequestedCashTotal()));
            rm.put("createdAt", r.getCreatedAt());
            rm.put("targetUrl", "/admin/refunds?refundId=" + r.getId());
            return rm;
        }).toList();

        List<Map<String, Object>> payoutRows = payouts.stream().limit(50).map(p -> {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("id", p.getId());
            pm.put("referenceId", p.getReferenceId());
            pm.put("refundRequestId", p.getRefundRequest() != null ? p.getRefundRequest().getId() : null);
            pm.put("refundRequestCode", p.getRefundRequest() != null ? p.getRefundRequest().getRequestCode() : null);
            pm.put("amountVnd", p.getAmount());
            pm.put("status", p.getStatus());
            pm.put("transactionState", p.getTransactionState());
            pm.put("initiatedAt", p.getInitiatedAt());
            pm.put("targetUrl", p.getRefundRequest() != null ? ("/admin/refunds?refundId=" + p.getRefundRequest().getId()) : "/admin/refunds");
            return pm;
        }).toList();

        List<Map<String, Object>> appealRows = appeals.stream().limit(50).map(a -> {
            Map<String, Object> am = new LinkedHashMap<>();
            am.put("id", a.getId());
            am.put("appealCode", a.getAppealCode());
            am.put("refundRequestCode", a.getRefundRequest() != null ? a.getRefundRequest().getRequestCode() : null);
            am.put("status", a.getStatus());
            am.put("submittedAt", a.getSubmittedAt());
            am.put("targetUrl", "/admin/appeals?appealId=" + a.getId());
            return am;
        }).toList();

        List<Map<String, Object>> incidentRows = incidents.stream().limit(50).map(i -> {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", i.getId());
            im.put("incidentCode", i.getIncidentCode());
            im.put("title", i.getTitle());
            im.put("status", i.getStatus());
            im.put("createdAt", i.getCreatedAt());
            im.put("targetUrl", "/admin/incidents");
            return im;
        }).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("summary", summary);
        out.put("refunds", refundRows);
        out.put("payouts", payoutRows);
        out.put("appeals", appealRows);
        out.put("incidents", incidentRows);
        out.put("handovers", handovers);
        return out;
    }

    // ------------------------------------------------------------------ Internal Helpers

    private User requireActiveAdmin(Long adminUserId) {
        User admin = authorityService.requireActiveActor(adminUserId);
        if (!"ADMIN".equalsIgnoreCase(admin.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ADMIN_ONLY",
                    "Only Administrators are permitted to perform cinema manager governance operations.");
        }
        return admin;
    }

    private Long resolveEffectiveAssignedCinemaId(User manager) {
        List<ManagerCinemaAssignment> actives = assignmentRepository
                .findByManagerUserIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(manager.getUserId(), "ACTIVE");
        if (!actives.isEmpty()) {
            return actives.get(0).getCinemaId();
        }
        return manager.getCinemaId();
    }

    private void endManagerActiveAssignments(Long managerUserId, Long adminUserId, String reason, LocalDateTime now) {
        for (ManagerCinemaAssignment a : assignmentRepository
                .findByManagerUserIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(managerUserId, "ACTIVE")) {
            a.setStatus("ENDED");
            a.setActivePairLock(null);
            a.setEffectiveEndAt(now);
            a.setEndedByAdminId(adminUserId);
            a.setEndReason(reason);
            assignmentRepository.save(a);
        }
    }

    private void endCinemaActiveAssignmentsForUser(Long managerUserId, Long cinemaId, Long adminUserId, String reason, LocalDateTime now) {
        for (ManagerCinemaAssignment a : assignmentRepository
                .findByManagerUserIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(managerUserId, "ACTIVE")) {
            if (cinemaId.equals(a.getCinemaId())) {
                a.setStatus("ENDED");
                a.setActivePairLock(null);
                a.setEffectiveEndAt(now);
                a.setEndedByAdminId(adminUserId);
                a.setEndReason(reason);
                assignmentRepository.save(a);
            }
        }
    }

    private ManagerHandover saveHandoverRecord(Cinema cinema,
                                               User outgoing,
                                               User incomingMgr,
                                               User incomingAdm,
                                               User admin,
                                               String handoverType,
                                               String reason,
                                               WorkloadSnapshot snap,
                                               LocalDateTime now) {
        ManagerHandover ho = new ManagerHandover();
        ho.setHandoverCode("HO-" + now.format(CODE_FMT) + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT));
        ho.setCinemaId(cinema.getCinemaId());
        ho.setOutgoingManagerId(outgoing != null ? outgoing.getUserId() : null);
        ho.setIncomingManagerId(incomingMgr != null ? incomingMgr.getUserId() : null);
        ho.setIncomingAdminId(incomingAdm != null ? incomingAdm.getUserId() : null);
        ho.setHandoverType(handoverType);
        ho.setEffectiveAt(now);
        ho.setPerformedByAdminId(admin.getUserId());
        ho.setReason(reason);
        ho.setPendingRefundsCount(snap.pendingRefunds);
        ho.setUnderVerificationCount(snap.underVerification);
        ho.setWaitingInfoCount(snap.waitingInfo);
        ho.setAwaitingPayoutCount(snap.awaitingPayout);
        ho.setPendingAppealsCount(snap.pendingAppeals);
        ho.setActiveIncidentsCount(snap.activeIncidents);
        ho.setProcessingPayoutsCount(snap.processingPayouts);
        ho.setUnknownPayoutsCount(snap.unknownPayouts);
        ho.setFailedPayoutsCount(snap.failedPayouts);
        ho.setSnapshotJson(toJson(Map.of(
                "workload", snap.toMap(),
                "preservedPayoutReferences", snap.inFlightPayoutRefs
        )));
        return handoverRepository.save(ho);
    }

    private record WorkloadSnapshot(int pendingRefunds, int underVerification, int waitingInfo, int awaitingPayout,
                                    int pendingAppeals, int activeIncidents, int processingPayouts, int unknownPayouts,
                                    int failedPayouts, List<String> inFlightPayoutRefs) {
        Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("pendingRefunds", pendingRefunds);
            m.put("underVerification", underVerification);
            m.put("waitingCustomerInfo", waitingInfo);
            m.put("awaitingPayout", awaitingPayout);
            m.put("pendingAppeals", pendingAppeals);
            m.put("activeIncidents", activeIncidents);
            m.put("processingPayouts", processingPayouts);
            m.put("unknownPayouts", unknownPayouts);
            m.put("failedPayouts", failedPayouts);
            return m;
        }
    }

    private WorkloadSnapshot computeWorkloadSnapshot(Long cinemaId,
                                                     List<RefundRequest> allRefunds,
                                                     List<RefundAppeal> allAppeals,
                                                     List<IncidentReport> allIncidents,
                                                     List<PayOsPayoutTransaction> allPayouts) {
        int pending = 0, underVer = 0, waitInfo = 0, awaitPay = 0;
        for (RefundRequest r : allRefunds) {
            if (r.getCinema() == null || !cinemaId.equals(r.getCinema().getCinemaId())) continue;
            String rs = upper(r.getRequestStatus());
            if ("PENDING_REVIEW".equals(rs)) pending++;
            else if ("UNDER_VERIFICATION".equals(rs) || "VERIFIED".equals(rs)) underVer++;
            else if ("MORE_INFO_REQUIRED".equals(rs)) waitInfo++;
            else if ("AWAITING_PAYOUT_APPROVAL".equals(rs) || "PAYOUT_APPROVED".equals(rs)) awaitPay++;
        }
        int pendingAppeals = (int) allAppeals.stream()
                .filter(a -> a.getRefundRequest() != null && a.getRefundRequest().getCinema() != null
                        && cinemaId.equals(a.getRefundRequest().getCinema().getCinemaId()) && isPendingAppealWork(a))
                .count();
        int activeIncidents = (int) allIncidents.stream()
                .filter(i -> i.getCinema() != null && cinemaId.equals(i.getCinema().getCinemaId())
                        && Set.of("OPEN", "PENDING_VERIFICATION", "VERIFIED").contains(upper(i.getStatus())))
                .count();
        int proc = 0, unk = 0, fail = 0;
        List<String> refs = new ArrayList<>();
        for (PayOsPayoutTransaction p : allPayouts) {
            if (p.getRefundRequest() == null || p.getRefundRequest().getCinema() == null
                    || !cinemaId.equals(p.getRefundRequest().getCinema().getCinemaId())) continue;
            String st = upper(p.getStatus());
            String ts = upper(p.getTransactionState());
            if ("UNKNOWN".equals(st) || "UNKNOWN_OUTCOME".equals(ts)) {
                unk++;
                if (p.getReferenceId() != null) refs.add(p.getReferenceId());
            } else if ("PROCESSING".equals(st) || "PENDING".equals(st)) {
                proc++;
                if (p.getReferenceId() != null) refs.add(p.getReferenceId());
            } else if ("FAILED".equals(st)) {
                fail++;
            }
        }
        return new WorkloadSnapshot(pending, underVer, waitInfo, awaitPay, pendingAppeals, activeIncidents, proc, unk, fail, refs);
    }

    private void recordAudit(User actor, Long cinemaId, Long entityId, String entityType, String eventType, Map<String, ?> details) {
        RefundAuditLog log = new RefundAuditLog();
        log.setEntityType(entityType);
        log.setEntityId(entityId != null ? entityId : 0L);
        log.setEventType(eventType);
        log.setActorUserId(actor.getUserId());
        log.setActorRole(actor.getRole());
        log.setCinemaId(cinemaId);
        log.setDetailsJson(toJson(details));
        auditLogRepository.save(log);
    }

    private Map<String, Object> toAssignmentDto(ManagerCinemaAssignment a, Map<Long, String> cinemaNames, Map<Long, String> userNames) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("managerUserId", a.getManagerUserId());
        m.put("managerName", userNames.getOrDefault(a.getManagerUserId(), "User #" + a.getManagerUserId()));
        m.put("cinemaId", a.getCinemaId());
        m.put("cinemaName", cinemaNames.getOrDefault(a.getCinemaId(), "Cinema #" + a.getCinemaId()));
        m.put("status", a.getStatus());
        m.put("effectiveStartAt", a.getEffectiveStartAt());
        m.put("effectiveEndAt", a.getEffectiveEndAt());
        m.put("assignedByAdminName", a.getAssignedByAdminId() != null ? userNames.get(a.getAssignedByAdminId()) : null);
        m.put("endedByAdminName", a.getEndedByAdminId() != null ? userNames.get(a.getEndedByAdminId()) : null);
        m.put("assignmentReason", a.getAssignmentReason());
        m.put("endReason", a.getEndReason());
        return m;
    }

    private Map<String, Object> toHandoverDto(ManagerHandover h, Map<Long, String> cinemaNames, Map<Long, String> userNames) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", h.getId());
        m.put("handoverCode", h.getHandoverCode());
        m.put("cinemaId", h.getCinemaId());
        m.put("cinemaName", cinemaNames.getOrDefault(h.getCinemaId(), "Cinema #" + h.getCinemaId()));
        m.put("outgoingManagerId", h.getOutgoingManagerId());
        m.put("outgoingManagerName", h.getOutgoingManagerId() != null ? userNames.get(h.getOutgoingManagerId()) : null);
        m.put("incomingManagerId", h.getIncomingManagerId());
        m.put("incomingManagerName", h.getIncomingManagerId() != null ? userNames.get(h.getIncomingManagerId()) : null);
        m.put("incomingAdminId", h.getIncomingAdminId());
        m.put("incomingAdminName", h.getIncomingAdminId() != null ? userNames.get(h.getIncomingAdminId()) : null);
        m.put("handoverType", h.getHandoverType());
        m.put("effectiveAt", h.getEffectiveAt());
        m.put("performedByAdminName", userNames.get(h.getPerformedByAdminId()));
        m.put("reason", h.getReason());
        m.put("pendingRefundsCount", h.getPendingRefundsCount());
        m.put("underVerificationCount", h.getUnderVerificationCount());
        m.put("waitingInfoCount", h.getWaitingInfoCount());
        m.put("awaitingPayoutCount", h.getAwaitingPayoutCount());
        m.put("pendingAppealsCount", h.getPendingAppealsCount());
        m.put("activeIncidentsCount", h.getActiveIncidentsCount());
        m.put("processingPayoutsCount", h.getProcessingPayoutsCount());
        m.put("unknownPayoutsCount", h.getUnknownPayoutsCount());
        m.put("failedPayoutsCount", h.getFailedPayoutsCount());
        return m;
    }

    private Map<String, Object> toAuditSummaryMap(RefundAuditLog l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("entityType", l.getEntityType());
        m.put("eventType", l.getEventType());
        m.put("refundRequestId", l.getRefundRequestId());
        m.put("cinemaId", l.getCinemaId());
        m.put("actorRole", l.getActorRole());
        m.put("detailsJson", l.getDetailsJson());
        m.put("createdAt", l.getCreatedAt());
        return m;
    }

    private static boolean isPendingRefundWork(RefundRequest r) {
        if (r == null) return false;
        return Set.of("PENDING_REVIEW", "UNDER_VERIFICATION", "MORE_INFO_REQUIRED", "VERIFIED",
                "AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED", "PAYOUT_PROCESSING")
                .contains(upper(r.getRequestStatus()));
    }

    private static boolean isPendingAppealWork(RefundAppeal a) {
        if (a == null) return false;
        return Set.of("SUBMITTED", "PENDING_REVIEW", "UNDER_REVIEW", "APPEAL_SUBMITTED", "APPEAL_UNDER_REVIEW")
                .contains(upper(a.getStatus()));
    }

    private static boolean isUnresolvedPayoutIssue(PayOsPayoutTransaction p) {
        if (p == null) return false;
        return "FAILED".equalsIgnoreCase(p.getStatus())
                || "UNKNOWN".equalsIgnoreCase(p.getStatus())
                || "PROCESSING".equalsIgnoreCase(p.getStatus())
                || "UNKNOWN_OUTCOME".equalsIgnoreCase(p.getTransactionState());
    }

    private static long countCinemaPayoutIssues(Long cinemaId, List<RefundRequest> allRefunds, List<PayOsPayoutTransaction> allPayouts) {
        long rIssues = allRefunds.stream()
                .filter(r -> r.getCinema() != null && cinemaId.equals(r.getCinema().getCinemaId()))
                .filter(r -> "PAYOUT_FAILED".equalsIgnoreCase(r.getRequestStatus())
                        || "UNKNOWN".equalsIgnoreCase(r.getWorkflowStatus())
                        || "PAYOUT_BLOCKED".equalsIgnoreCase(r.getWorkflowStatus()))
                .count();
        long txIssues = allPayouts.stream()
                .filter(p -> isUnresolvedPayoutIssue(p) && p.getRefundRequest() != null && p.getRefundRequest().getCinema() != null
                        && cinemaId.equals(p.getRefundRequest().getCinema().getCinemaId()))
                .count();
        return Math.max(rIssues, txIssues);
    }

    private static boolean inDateRange(LocalDateTime ts, LocalDateTime from, LocalDateTime to) {
        if (ts == null) return from == null && to == null;
        if (from != null && ts.isBefore(from)) return false;
        if (to != null && ts.isAfter(to)) return false;
        return true;
    }

    private static String requireReason(String reason, String errorMsg) {
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.length() < 5) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED", errorMsg);
        }
        return trimmed;
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String trimUpperOrNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String toJson(Map<String, ?> map) {
        try {
            return JSON_MAPPER.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }
}
