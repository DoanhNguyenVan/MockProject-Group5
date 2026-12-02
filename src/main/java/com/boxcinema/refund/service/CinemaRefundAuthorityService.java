package com.boxcinema.refund.service;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.RefundAuditLog;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.RefundAuditLogRepository;
import com.boxcinema.common.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Definitive BOX Cinema Refund & PayOS Payout Authority Policy Service.
 *
 * <ul>
 *   <li>MANAGER: Full operational and PayOS payout authority for every Cinema assigned to that active Manager
 *       ({@code role=MANAGER}, {@code cinemaId=cinemaId}, {@code accountStatus=ACTIVE}). Strictly blocked (403)
 *       from operating on any unassigned Cinema.</li>
 *   <li>ADMIN: System-wide read/monitoring/audit/configuration visibility. Admin directly takes over operational
 *       refund approval, appeal decisions, or PayOS payout execution ONLY when the target Cinema has NO active
 *       assigned Manager (Replacement Operator), with durable audit logging.</li>
 * </ul>
 */
@Service
public class CinemaRefundAuthorityService {

    public static final String EVENT_ADMIN_REPLACEMENT_OPERATOR_ACTION = "ADMIN_REPLACEMENT_OPERATOR_ACTION";
    public static final String ENTITY_OPERATIONAL_TAKEOVER = "ADMIN_OPERATIONAL_TAKEOVER";
    public static final String EVENT_ADMIN_TAKEOVER_CONFIRMED = "ADMIN_TAKEOVER_CONFIRMED";
    public static final String REASON_NO_ACTIVE_ASSIGNED_MANAGER = "NO_ACTIVE_ASSIGNED_MANAGER";
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final UserRepository userRepository;
    private final CinemaRepository cinemaRepository;
    private final RefundAuditLogRepository auditLogRepository;

    @Autowired(required = false)
    private com.boxcinema.admin.service.OperationalAnomalyService operationalAnomalyService;

    @Autowired
    public CinemaRefundAuthorityService(UserRepository userRepository,
                                        CinemaRepository cinemaRepository,
                                        RefundAuditLogRepository auditLogRepository) {
        this.userRepository = userRepository;
        this.cinemaRepository = cinemaRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public record AuthorityDecision(User actor, boolean adminReplacement, String replacementReason) {}

    public record TakeoverInfo(boolean active,
                               Long cinemaId,
                               Long refundRequestId,
                               Long adminUserId,
                               String adminName,
                               String adminEmail,
                               String reason,
                               LocalDateTime takenOverAt) {}

    public List<User> findActiveAssignedManagers(Long cinemaId) {
        if (cinemaId == null) {
            return List.of();
        }
        return userRepository.findByRoleIgnoreCaseAndCinemaId("MANAGER", cinemaId).stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(trimUpper(u.getAccountStatus())))
                .toList();
    }

    public boolean hasActiveAssignedManager(Long cinemaId) {
        return !findActiveAssignedManagers(cinemaId).isEmpty();
    }

    public List<User> findActiveAdmins() {
        return userRepository.findByRoleIgnoreCase("ADMIN").stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(trimUpper(u.getAccountStatus())))
                .toList();
    }

    public User requireActiveActor(Long actorUserId) {
        if (actorUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication required.");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Actor not found."));
        if (!"ACTIVE".equalsIgnoreCase(trimUpper(actor.getAccountStatus()))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", "Tài khoản không ở trạng thái hoạt động.");
        }
        return actor;
    }

    public User requireManagerOrAdminReadAccess(Long actorUserId, Long cinemaId) {
        User actor = requireActiveActor(actorUserId);
        String role = trimUpper(actor.getRole());
        if ("ADMIN".equals(role)) {
            return actor;
        }
        if ("MANAGER".equals(role)) {
            if (actor.getCinemaId() == null) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "CROSS_CINEMA_OPERATION_FORBIDDEN",
                        "Tài khoản Quản lý chưa được phân công rạp phụ trách.");
            }
            if (cinemaId != null && !actor.getCinemaId().equals(cinemaId)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "CROSS_CINEMA_OPERATION_FORBIDDEN",
                        "Quản lý chỉ có quyền xem dữ liệu của rạp được phân công.");
            }
            return actor;
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "REFUND_OPERATION_FORBIDDEN",
                "Chỉ Quản lý hoặc Quản trị viên mới có quyền truy cập.");
    }

    /**
     * Read-only authority validation (safe inside read-only pre-lock transactions; writes NO audit rows).
     */
    public AuthorityDecision validateOperationalAuthorityReadOnly(Long actorUserId, Long cinemaId, String operationName) {
        return validateOperationalAuthorityReadOnly(actorUserId, cinemaId, operationName, null);
    }

    public AuthorityDecision validateOperationalAuthorityReadOnly(Long actorUserId,
                                                                  Long cinemaId,
                                                                  String operationName,
                                                                  Long refundRequestId) {
        User actor = requireActiveActor(actorUserId);
        return checkOperationalAuthority(actor, cinemaId, operationName, refundRequestId);
    }

    /**
     * Enforces Manager full authority per assigned Cinema and Admin replacement-only operational authority,
     * requiring an explicit Admin takeover confirmation for managerless Cinemas and persisting a durable
     * {@code ADMIN_REPLACEMENT_OPERATOR_ACTION} audit log when Admin operates on that Cinema.
     */
    @Transactional
    public AuthorityDecision requireOperationalAuthority(User actor,
                                                         Long cinemaId,
                                                         String operationName,
                                                         Long refundRequestId) {
        AuthorityDecision decision = checkOperationalAuthority(actor, cinemaId, operationName, refundRequestId);
        if (decision.adminReplacement()) {
            recordReplacementAudit(actor, cinemaId, operationName, refundRequestId, decision.replacementReason());
        }
        return decision;
    }

    @Transactional
    public AuthorityDecision requireOperationalAuthority(Long actorUserId,
                                                         Long cinemaId,
                                                         String operationName,
                                                         Long refundRequestId) {
        User actor = requireActiveActor(actorUserId);
        return requireOperationalAuthority(actor, cinemaId, operationName, refundRequestId);
    }

    @Transactional(readOnly = true)
    public TakeoverInfo findActiveAdminTakeover(Long cinemaId) {
        return findActiveAdminTakeover(cinemaId, null);
    }

    @Transactional(readOnly = true)
    public TakeoverInfo findActiveAdminTakeover(Long cinemaId, Long refundRequestId) {
        if (hasActiveAssignedManager(cinemaId) || auditLogRepository == null) {
            return null;
        }
        List<RefundAuditLog> logs = (cinemaId != null)
                ? auditLogRepository.findByEntityTypeAndCinemaIdAndEventTypeOrderByCreatedAtDesc(
                        ENTITY_OPERATIONAL_TAKEOVER, cinemaId, EVENT_ADMIN_TAKEOVER_CONFIRMED)
                : auditLogRepository.findByEntityTypeAndEventTypeOrderByCreatedAtDesc(
                        ENTITY_OPERATIONAL_TAKEOVER, EVENT_ADMIN_TAKEOVER_CONFIRMED);
        if (logs == null || logs.isEmpty()) {
            return null;
        }
        Long supersededBeforeAuditId = null;
        if (cinemaId != null) {
            for (RefundAuditLog cinemaLog : auditLogRepository.findByCinemaIdOrderByIdDesc(cinemaId)) {
                if ("MANAGER_CINEMA_ASSIGNMENT".equalsIgnoreCase(cinemaLog.getEntityType())
                        && ("MANAGER_RETURNED".equalsIgnoreCase(cinemaLog.getEventType())
                        || "MANAGER_ASSIGNED".equalsIgnoreCase(cinemaLog.getEventType())
                        || "MANAGER_CHANGE".equalsIgnoreCase(cinemaLog.getEventType()))) {
                    supersededBeforeAuditId = cinemaLog.getId();
                    break;
                }
            }
        }
        List<RefundAuditLog> orderedLogs = new ArrayList<>(logs);
        orderedLogs.sort((a, b) -> Long.compare(b.getId() != null ? b.getId() : 0L, a.getId() != null ? a.getId() : 0L));
        for (RefundAuditLog log : orderedLogs) {
            if (supersededBeforeAuditId != null && log.getId() != null && log.getId() < supersededBeforeAuditId) {
                continue;
            }
            if (cinemaId == null && refundRequestId != null
                    && !refundRequestId.equals(log.getRefundRequestId())) {
                continue;
            }
            String adminName = null;
            String adminEmail = null;
            String reason = REASON_NO_ACTIVE_ASSIGNED_MANAGER;
            if (log.getDetailsJson() != null && !log.getDetailsJson().isBlank()) {
                try {
                    JsonNode node = JSON_MAPPER.readTree(log.getDetailsJson());
                    if (node.hasNonNull("actorName")) {
                        adminName = node.get("actorName").asText();
                    }
                    if (node.hasNonNull("actorEmail")) {
                        adminEmail = node.get("actorEmail").asText();
                    }
                    if (node.hasNonNull("reason") && !node.get("reason").asText().isBlank()) {
                        reason = node.get("reason").asText();
                    }
                } catch (Exception ignored) {
                }
            }
            if ((adminName == null || adminName.isBlank()) && log.getActorUserId() != null) {
                User adminUser = userRepository.findById(log.getActorUserId()).orElse(null);
                if (adminUser != null) {
                    adminName = (adminUser.getFullName() != null && !adminUser.getFullName().isBlank())
                            ? adminUser.getFullName()
                            : adminUser.getEmail();
                    adminEmail = adminUser.getEmail();
                }
            }
            return new TakeoverInfo(true, cinemaId, log.getRefundRequestId(),
                    log.getActorUserId(), adminName, adminEmail, reason, log.getCreatedAt());
        }
        return null;
    }

    public boolean isAdminTakeoverActive(Long cinemaId, Long refundRequestId) {
        return findActiveAdminTakeover(cinemaId, refundRequestId) != null;
    }

    public String resolveCurrentOperationalOwnerLabel(Long cinemaId, Long refundRequestId) {
        List<User> activeManagers = findActiveAssignedManagers(cinemaId);
        if (!activeManagers.isEmpty()) {
            String names = activeManagers.stream()
                    .map(u -> u.getFullName() != null && !u.getFullName().isBlank() ? u.getFullName() : u.getEmail())
                    .collect(Collectors.joining(", "));
            return "Quản lý rạp (" + names + ")";
        }
        TakeoverInfo takeover = findActiveAdminTakeover(cinemaId, refundRequestId);
        if (takeover != null && takeover.active()) {
            String who = (takeover.adminName() != null && !takeover.adminName().isBlank())
                    ? takeover.adminName()
                    : (takeover.adminEmail() != null ? takeover.adminEmail() : "Admin");
            return "Admin tiếp quản (" + who + ")";
        }
        return "Chờ Admin tiếp quản (Chưa có Quản lý hoạt động)";
    }

    @Transactional
    public TakeoverInfo takeOverRefundOperations(Long adminUserId,
                                                 Long cinemaId,
                                                 Long refundRequestId,
                                                 String reason) {
        User actor = requireActiveActor(adminUserId);
        if (!"ADMIN".equals(trimUpper(actor.getRole()))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ADMIN_ONLY",
                    "Chỉ Quản trị viên mới có quyền xác nhận tiếp quản vận hành hoàn tiền thay thế.");
        }
        String trimmedReason = reason == null ? "" : reason.trim();
        if (trimmedReason.length() < 5) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TAKEOVER_REASON_REQUIRED",
                    "Vui lòng nhập lý do tiếp quản vận hành (tối thiểu 5 ký tự).");
        }
        List<User> activeManagers = findActiveAssignedManagers(cinemaId);
        if (!activeManagers.isEmpty()) {
            String managerNames = activeManagers.stream()
                    .map(u -> u.getFullName() != null && !u.getFullName().isBlank() ? u.getFullName() : u.getEmail())
                    .collect(Collectors.joining(", "));
            throw new BusinessException(HttpStatus.FORBIDDEN, "MANAGER_OWNS_CINEMA_OPERATIONS",
                    "Không thể tiếp quản vì rạp vẫn đang có Quản lý hoạt động (" + managerNames + ").");
        }
        List<Map<String, Object>> inactiveAssignedSnapshot = cinemaId == null ? List.of() :
                userRepository.findByRoleIgnoreCaseAndCinemaId("MANAGER", cinemaId).stream()
                        .map(u -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("userId", u.getUserId());
                            m.put("name", u.getFullName());
                            m.put("email", u.getEmail());
                            m.put("accountStatus", u.getAccountStatus());
                            return m;
                        })
                        .toList();

        RefundAuditLog log = new RefundAuditLog();
        log.setRefundRequestId(refundRequestId);
        log.setEntityType(ENTITY_OPERATIONAL_TAKEOVER);
        log.setEntityId(cinemaId != null ? cinemaId : (refundRequestId != null ? refundRequestId : 0L));
        log.setEventType(EVENT_ADMIN_TAKEOVER_CONFIRMED);
        log.setActorUserId(actor.getUserId());
        log.setActorRole(actor.getRole());
        log.setCinemaId(cinemaId);
        String actorDisplayName = (actor.getFullName() != null && !actor.getFullName().isBlank())
                ? actor.getFullName()
                : actor.getEmail();
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("cinemaId", cinemaId);
        details.put("refundRequestId", refundRequestId);
        details.put("reason", trimmedReason);
        details.put("actorName", actorDisplayName);
        details.put("actorEmail", actor.getEmail());
        details.put("activeAssignedManagerCount", 0);
        details.put("assignedManagerSnapshot", inactiveAssignedSnapshot);
        log.setDetailsJson(toJson(details));
        RefundAuditLog saved = auditLogRepository.save(log);

        return new TakeoverInfo(true, cinemaId, refundRequestId, actor.getUserId(),
                actorDisplayName, actor.getEmail(), trimmedReason, saved.getCreatedAt());
    }

    private AuthorityDecision checkOperationalAuthority(User actor,
                                                        Long cinemaId,
                                                        String operationName,
                                                        Long refundRequestId) {
        if (actor == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication required.");
        }
        if (!"ACTIVE".equalsIgnoreCase(trimUpper(actor.getAccountStatus()))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", "Tài khoản không ở trạng thái hoạt động.");
        }
        String role = trimUpper(actor.getRole());
        if ("MANAGER".equals(role)) {
            if (actor.getCinemaId() == null || cinemaId == null || !actor.getCinemaId().equals(cinemaId)) {
                recordUnauthorizedAnomalySafely(actor, cinemaId, refundRequestId, "CROSS_CINEMA_OPERATION_FORBIDDEN",
                        "Manager attempted operation " + operationName + " on unassigned cinema #" + cinemaId);
                throw new BusinessException(HttpStatus.FORBIDDEN, "CROSS_CINEMA_OPERATION_FORBIDDEN",
                        "Quản lý chỉ có toàn quyền xử lý hoàn tiền, khiếu nại và chi tiền cho rạp được phân công.");
            }
            return new AuthorityDecision(actor, false, null);
        }
        if ("ADMIN".equals(role)) {
            List<User> activeManagers = findActiveAssignedManagers(cinemaId);
            if (!activeManagers.isEmpty()) {
                String managerNames = activeManagers.stream()
                        .map(u -> u.getFullName() != null && !u.getFullName().isBlank() ? u.getFullName() : u.getEmail())
                        .collect(Collectors.joining(", "));
                recordUnauthorizedAnomalySafely(actor, cinemaId, refundRequestId, "MANAGER_OWNS_CINEMA_OPERATIONS",
                        "Admin attempted direct operation " + operationName + " while active Manager(s) own cinema #" + cinemaId);
                throw new BusinessException(HttpStatus.FORBIDDEN, "MANAGER_OWNS_CINEMA_OPERATIONS",
                        "Rạp này đang có Quản lý phụ trách hoạt động (" + managerNames
                                + "). Quản trị viên chỉ theo dõi/kiểm toán và chỉ tiếp quản vận hành trực tiếp ("
                                + (operationName != null ? operationName : "OPERATION")
                                + ") khi rạp chưa có Quản lý hoạt động.");
            }
            if (!isAdminTakeoverActive(cinemaId, refundRequestId)) {
                throw new BusinessException(HttpStatus.CONFLICT, "ADMIN_TAKEOVER_REQUIRED",
                        "Rạp chưa có Quản lý hoạt động. Quản trị viên cần xác nhận 'Tiếp quản vận hành hoàn tiền' (Take Over Refund Operations) và ghi nhận lý do trước khi thực hiện thao tác thay thế ("
                                + (operationName != null ? operationName : "OPERATION") + ").");
            }
            return new AuthorityDecision(actor, true, REASON_NO_ACTIVE_ASSIGNED_MANAGER);
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "REFUND_OPERATION_FORBIDDEN",
                "Tài khoản không có quyền thực hiện nghiệp vụ hoàn tiền / chi trả.");
    }

    private void recordUnauthorizedAnomalySafely(User actor,
                                                 Long cinemaId,
                                                 Long refundRequestId,
                                                 String errorCode,
                                                 String detail) {
        if (operationalAnomalyService == null) {
            return;
        }
        try {
            operationalAnomalyService.recordUnauthorizedAccessAnomaly(actor, cinemaId, refundRequestId, errorCode, detail);
        } catch (Exception ignored) {
        }
    }

    private void recordReplacementAudit(User admin,
                                        Long cinemaId,
                                        String operationName,
                                        Long refundRequestId,
                                        String replacementReason) {
        if (auditLogRepository == null || admin == null) {
            return;
        }
        RefundAuditLog log = new RefundAuditLog();
        log.setRefundRequestId(refundRequestId);
        log.setEntityType("CINEMA_AUTHORITY");
        log.setEntityId(cinemaId != null ? cinemaId : (refundRequestId != null ? refundRequestId : 0L));
        log.setEventType(EVENT_ADMIN_REPLACEMENT_OPERATOR_ACTION);
        log.setActorUserId(admin.getUserId());
        log.setActorRole(admin.getRole());
        log.setCinemaId(cinemaId);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("operation", operationName != null ? operationName : "OPERATIONAL_ACTION");
        details.put("cinemaId", cinemaId);
        details.put("reason", replacementReason != null ? replacementReason : REASON_NO_ACTIVE_ASSIGNED_MANAGER);
        details.put("actorEmail", admin.getEmail());
        if (refundRequestId != null) {
            details.put("refundRequestId", refundRequestId);
        }
        log.setDetailsJson(toJson(details));
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCinemaAuthorityOverview() {
        List<Cinema> cinemas = cinemaRepository.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Cinema c : cinemas) {
            List<User> activeManagers = findActiveAssignedManagers(c.getCinemaId());
            boolean hasManager = !activeManagers.isEmpty();
            TakeoverInfo takeover = hasManager ? null : findActiveAdminTakeover(c.getCinemaId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("cinemaId", c.getCinemaId());
            row.put("cinemaName", c.getCinemaName());
            row.put("city", c.getCity());
            row.put("hasActiveManager", hasManager);
            row.put("activeManagerCount", activeManagers.size());
            row.put("activeManagerNames", activeManagers.stream()
                    .map(u -> u.getFullName() != null && !u.getFullName().isBlank() ? u.getFullName() : u.getEmail())
                    .toList());
            row.put("adminOperationalMode", hasManager ? "MONITORING_ONLY" : "REPLACEMENT_OPERATOR");
            row.put("takeoverActive", takeover != null && takeover.active());
            row.put("takeoverByName", takeover != null ? takeover.adminName() : null);
            row.put("takeoverAt", takeover != null ? takeover.takenOverAt() : null);
            row.put("takeoverReason", takeover != null ? takeover.reason() : null);
            row.put("currentOperationalOwner", resolveCurrentOperationalOwnerLabel(c.getCinemaId(), null));
            row.put("policyNotice", hasManager
                    ? "Quản lý rạp chịu trách nhiệm toàn bộ thẩm định, khiếu nại và chi trả PayOS."
                    : (takeover != null && takeover.active()
                            ? "Chưa có Quản lý hoạt động — Admin đã xác nhận tiếp quản vận hành thay thế."
                            : "Chưa có Quản lý hoạt động — Chờ Admin xác nhận 'Tiếp quản vận hành hoàn tiền' trước khi xử lý."));
            out.add(row);
        }
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getActorAuthorityStatus(Long actorUserId) {
        User actor = requireActiveActor(actorUserId);
        String role = trimUpper(actor.getRole());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("userId", actor.getUserId());
        out.put("role", role);
        out.put("internalApprovalLimitsEnabled", false);
        if ("MANAGER".equals(role)) {
            Long cinemaId = actor.getCinemaId();
            Cinema cinema = cinemaId != null ? cinemaRepository.findById(cinemaId).orElse(null) : null;
            out.put("assignedCinemaId", cinemaId);
            out.put("assignedCinemaName", cinema != null ? cinema.getCinemaName() : null);
            out.put("fullOperationalAuthority", cinemaId != null);
            out.put("canExecutePayOsPayout", cinemaId != null);
            out.put("authorityScope", cinemaId != null ? "ASSIGNED_CINEMA_FULL_AUTHORITY" : "NO_CINEMA_ASSIGNED");
        } else if ("ADMIN".equals(role)) {
            out.put("authorityScope", "SYSTEM_MONITORING_AND_REPLACEMENT_ONLY");
            out.put("cinemas", getCinemaAuthorityOverview());
        } else {
            out.put("authorityScope", "RESTRICTED");
        }
        return out;
    }

    private static String trimUpper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String toJson(Map<String, ?> map) {
        try {
            return JSON_MAPPER.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
