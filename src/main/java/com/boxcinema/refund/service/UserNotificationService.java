package com.boxcinema.refund.service;

import com.boxcinema.common.entity.Booking;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.FnbCompensationCase;
import com.boxcinema.common.entity.IncidentReport;
import com.boxcinema.common.entity.OperationalAnomalyAlert;
import com.boxcinema.common.entity.PayOsPayoutTransaction;
import com.boxcinema.common.entity.RefundAppeal;
import com.boxcinema.common.entity.RefundRequest;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.entity.UserNotification;
import com.boxcinema.common.entity.VoucherRecovery;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.UserNotificationRepository;
import com.boxcinema.common.repository.UserRepository;
import com.boxcinema.refund.dto.UserNotificationDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Persistent in-app notification service scoped strictly to authenticated recipients.
 * Notifications are deduplicated via stable event dedupKey and never expose private staff notes.
 */
@Service
public class UserNotificationService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final UserNotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Autowired
    public UserNotificationService(UserNotificationRepository notificationRepository,
                                   UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<UserNotificationDto> listForUser(Long userId, boolean unreadOnly, int page, int size) {
        requireAuthenticatedUser(userId);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pr = PageRequest.of(safePage, safeSize);
        Page<UserNotification> result = unreadOnly
                ? notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(userId, pr)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pr);
        return result.map(this::toDto);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        requireAuthenticatedUser(userId);
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional(readOnly = true)
    public UserNotificationDto getByIdForUser(Long notificationId, Long userId) {
        requireAuthenticatedUser(userId);
        UserNotification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Notification not found."));
        if (!userId.equals(n.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOTIFICATION_ACCESS_DENIED",
                    "You do not have permission to access another user's notifications.");
        }
        return toDto(n);
    }

    @Transactional
    public UserNotificationDto markAsRead(Long notificationId, Long userId) {
        requireAuthenticatedUser(userId);
        UserNotification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Notification not found."));
        if (!userId.equals(n.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOTIFICATION_ACCESS_DENIED",
                    "You do not have permission to update another user's notifications.");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(LocalDateTime.now());
            notificationRepository.save(n);
        }
        return toDto(n);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        requireAuthenticatedUser(userId);
        return notificationRepository.markAllAsReadForUser(userId, LocalDateTime.now());
    }

    // ------------------------------------------------------------------ Refund & Appeal event notifications

    public void notifyRefundRejected(RefundRequest req,
                                     String customerVisibleReason,
                                     LocalDateTime appealDeadlineAt,
                                     String dedupSuffix) {
        Long customerId = resolveCustomerUserId(req);
        if (customerId == null) {
            return;
        }
        String code = safe(req.getRequestCode(), "#" + req.getId());
        String reason = safe(customerVisibleReason, "Does not meet refund eligibility requirements under our policy.");
        String deadlineText = appealDeadlineAt != null ? appealDeadlineAt.format(DT_FMT) : "within the specified period";
        String title = "Refund Request #" + code + " Rejected";
        String message = "Your refund request #" + code + " has been rejected.\n\n"
                + "Reason: " + reason + "\n\n"
                + "Appeal deadline: " + deadlineText + " (Vietnam time).\n"
                + "You can view the details and submit an appeal within the specified period. Click here to view your refund request.";
        String targetUrl = buildCustomerRefundUrl(req);
        String dedupKey = "NOTIF:REFUND_REJECTED:" + req.getId() + ":" + safe(dedupSuffix, "1") + ":U" + customerId;
        createDeduplicated(customerId, "REFUND_REJECTED", dedupKey, title, message, targetUrl, req.getId(), null);
    }

    public void notifyAppealSubmitted(RefundRequest req, RefundAppeal appeal, List<User> responsibleReviewers) {
        String reqCode = safe(req.getRequestCode(), "#" + req.getId());
        String appealCode = safe(appeal.getAppealCode(), "#" + appeal.getId());

        Long customerId = resolveCustomerUserId(req);
        if (customerId != null) {
            String title = "Appeal Received: " + appealCode;
            String message = "Your appeal " + appealCode + " for refund request #" + reqCode
                    + " has been submitted successfully and is awaiting Manager/Admin review.\n"
                    + "Click here to track your appeal progress.";
            createDeduplicated(customerId, "APPEAL_SUBMITTED",
                    "NOTIF:APPEAL_SUBMITTED:" + appeal.getId() + ":U" + customerId,
                    title, message, buildCustomerRefundUrl(req), req.getId(), appeal.getId());
        }

        if (responsibleReviewers != null) {
            for (User reviewer : responsibleReviewers) {
                if (reviewer == null || reviewer.getUserId() == null) {
                    continue;
                }
                String targetUrl = "ADMIN".equalsIgnoreCase(reviewer.getRole())
                        ? "/admin/refunds?tab=appeals&appealId=" + appeal.getId()
                        : "/manager/dashboard?tab=appeals&appealId=" + appeal.getId();
                String title = "New Appeal " + appealCode + " (#" + reqCode + ")";
                String message = "Customer submitted appeal " + appealCode + " for refund request #" + reqCode
                        + ". Please review and process it.";
                createDeduplicated(reviewer.getUserId(), "APPEAL_SUBMITTED",
                        "NOTIF:APPEAL_SUBMITTED:" + appeal.getId() + ":U" + reviewer.getUserId(),
                        title, message, targetUrl, req.getId(), appeal.getId());
            }
        }
    }

    public void notifyAppealUnderReview(RefundRequest req, RefundAppeal appeal) {
        Long customerId = resolveCustomerUserId(req);
        if (customerId == null) {
            return;
        }
        String reqCode = safe(req.getRequestCode(), "#" + req.getId());
        String appealCode = safe(appeal.getAppealCode(), "#" + appeal.getId());
        String title = "Appeal " + appealCode + " Under Review";
        String message = "Your appeal " + appealCode + " for refund request #" + reqCode
                + " is now Under Review (APPEAL_UNDER_REVIEW). "
                + "We will notify you as soon as a decision is made.";
        createDeduplicated(customerId, "APPEAL_UNDER_REVIEW",
                "NOTIF:APPEAL_UNDER_REVIEW:" + appeal.getId() + ":U" + customerId,
                title, message, buildCustomerRefundUrl(req), req.getId(), appeal.getId());
    }

    public void notifyAppealAcceptedAndReopened(RefundRequest req,
                                                RefundAppeal appeal,
                                                String customerVisibleDecision,
                                                List<User> responsibleReviewers) {
        String reqCode = safe(req.getRequestCode(), "#" + req.getId());
        String appealCode = safe(appeal.getAppealCode(), "#" + appeal.getId());
        String decision = safe(customerVisibleDecision, "Your appeal has been accepted.");

        Long customerId = resolveCustomerUserId(req);
        if (customerId != null) {
            String title = "Appeal " + appealCode + " Accepted — Refund Request Reopened";
            String message = "Your appeal " + appealCode + " for refund request #" + reqCode + " has been ACCEPTED.\n\n"
                    + "Response: " + decision + "\n\n"
                    + "Your original refund request #" + reqCode + " has been reopened to Under Review (UNDER_REVIEW) "
                    + "for re-evaluation under our standard approval process. Note: funds are not automatically disbursed at this stage.";
            createDeduplicated(customerId, "APPEAL_ACCEPTED",
                    "NOTIF:APPEAL_ACCEPTED:" + appeal.getId() + ":U" + customerId,
                    title, message, buildCustomerRefundUrl(req), req.getId(), appeal.getId());
        }

        if (responsibleReviewers != null) {
            for (User reviewer : responsibleReviewers) {
                if (reviewer == null || reviewer.getUserId() == null) {
                    continue;
                }
                String targetUrl = "ADMIN".equalsIgnoreCase(reviewer.getRole())
                        ? "/admin/refunds?refundId=" + req.getId()
                        : "/manager/dashboard?refundId=" + req.getId();
                String title = "Refund Request #" + reqCode + " Reopened (UNDER_REVIEW)";
                String message = "Appeal " + appealCode + " has been accepted. Refund request #" + reqCode
                        + " has returned to UNDER_REVIEW status and requires review and approval under the standard workflow.";
                createDeduplicated(reviewer.getUserId(), "REFUND_REOPENED_FOR_REVIEW",
                        "NOTIF:REFUND_REOPENED:" + appeal.getId() + ":U" + reviewer.getUserId(),
                        title, message, targetUrl, req.getId(), appeal.getId());
            }
        }
    }

    public void notifyAppealRejected(RefundRequest req,
                                     RefundAppeal appeal,
                                     String customerVisibleDecision) {
        Long customerId = resolveCustomerUserId(req);
        if (customerId == null) {
            return;
        }
        String reqCode = safe(req.getRequestCode(), "#" + req.getId());
        String appealCode = safe(appeal.getAppealCode(), "#" + appeal.getId());
        String decision = safe(customerVisibleDecision, "The appeal did not provide sufficient grounds to overturn the original decision.");
        String title = "Appeal " + appealCode + " Rejected";
        String message = "Your appeal " + appealCode + " for refund request #" + reqCode + " has been REJECTED.\n\n"
                + "Reason: " + decision + "\n\n"
                + "The original rejection decision for refund request #" + reqCode + " remains unchanged.";
        createDeduplicated(customerId, "APPEAL_REJECTED",
                "NOTIF:APPEAL_REJECTED:" + appeal.getId() + ":U" + customerId,
                title, message, buildCustomerRefundUrl(req), req.getId(), appeal.getId());
    }

    public UserNotification createDeduplicated(Long userId,
                                               String eventType,
                                               String dedupKey,
                                               String title,
                                               String message,
                                               String targetUrl,
                                               Long refundRequestId,
                                               Long appealId) {
        if (userId == null || dedupKey == null || dedupKey.isBlank()) {
            return null;
        }
        if (notificationRepository.existsByDedupKey(dedupKey)) {
            return null;
        }
        UserNotification n = new UserNotification();
        n.setUserId(userId);
        n.setEventType(eventType);
        n.setDedupKey(dedupKey);
        n.setTitle(title);
        n.setMessage(message);
        n.setTargetUrl(targetUrl);
        n.setRefundRequestId(refundRequestId);
        n.setAppealId(appealId);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());
        try {
            return notificationRepository.save(n);
        } catch (DataIntegrityViolationException ex) {
            return null;
        }
    }

    public Long resolveCustomerUserId(RefundRequest req) {
        if (req == null) {
            return null;
        }
        if (req.getCustomerUser() != null && req.getCustomerUser().getUserId() != null) {
            return req.getCustomerUser().getUserId();
        }
        if (req.getBooking() != null && req.getBooking().getUser() != null
                && req.getBooking().getUser().getUserId() != null) {
            return req.getBooking().getUser().getUserId();
        }
        if (req.getPurchaseEmail() != null && !req.getPurchaseEmail().isBlank() && userRepository != null) {
            return userRepository.findByEmail(req.getPurchaseEmail().trim())
                    .map(User::getUserId)
                    .orElse(null);
        }
        return null;
    }

    public void notifyMoreInfoRequired(RefundRequest req, long commId, String question) {
        Long customerId = resolveCustomerUserId(req);
        if (customerId == null) {
            return;
        }
        String code = safe(req.getRequestCode(), "#" + req.getId());
        String title = "Additional Information Needed for Refund Request #" + code;
        String message = "Our verification team requires additional information for refund request #" + code + ":\n\n"
                + safe(question, "Please provide additional verification details.") + "\n\n"
                + "Click here to respond directly on the refund request details page.";
        createDeduplicated(customerId, "REFUND_MORE_INFO",
                "NOTIF:REFUND_MORE_INFO:" + req.getId() + ":" + commId + ":U" + customerId,
                title, message, buildCustomerRefundUrl(req), req.getId(), null);
    }

    public void notifyPayoutSucceeded(RefundRequest req, PayOsPayoutTransaction tx) {
        Long customerId = resolveCustomerUserId(req);
        if (customerId == null || req == null) {
            return;
        }
        String code = safe(req.getRequestCode(), "#" + req.getId());
        BigDecimal amount = (tx != null && tx.getAmount() != null)
                ? BigDecimal.valueOf(tx.getAmount())
                : (req.getApprovedCashTotal() != null ? req.getApprovedCashTotal() : BigDecimal.ZERO);
        String formattedAmount = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " VND";
        String refId = tx != null ? safe(tx.getReferenceId(), "PO-" + tx.getId()) : code;
        String title = "Refund Payout Succeeded for Request #" + code;
        String message = "Your refund of " + formattedAmount + " for request #" + code
                + " has been disbursed via PayOS (transaction ref: " + refId + "). "
                + "Click here to view your refund request details.";
        createDeduplicated(customerId, "REFUND_PAYOUT_SUCCEEDED",
                "NOTIF:REFUND_PAYOUT_SUCCEEDED:" + req.getId() + ":" + refId + ":U" + customerId,
                title, message, buildCustomerRefundUrl(req), req.getId(), null);
    }

    public void notifyManagerCinemaAssigned(User manager, Cinema cinema, Long assignmentId, String reason) {
        if (manager == null || manager.getUserId() == null || cinema == null) return;
        String title = "Assigned as Cinema Manager for " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId());
        String message = "An administrator has assigned you as Operations Manager for "
                + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + ".\nReason: "
                + safe(reason, "Cinema operations assignment.")
                + "\nYou have full authority to review refunds, handle appeals, manage incidents, and process PayOS payouts for this cinema.";
        createDeduplicated(manager.getUserId(), "MANAGER_CINEMA_ASSIGNED",
                "NOTIF:MCA_ASSIGNED:" + assignmentId + ":U" + manager.getUserId(),
                title, message, "/manager/refunds", null, null);
    }

    public void notifyManagerAssignmentRevoked(User manager, Cinema cinema, Long assignmentId, String reason) {
        if (manager == null || manager.getUserId() == null || cinema == null) return;
        String title = "Cinema Management Assignment Ended for " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId());
        String message = "Your management assignment for "
                + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + " has been revoked/ended.\nReason: "
                + safe(reason, "Management assignment adjustment.");
        createDeduplicated(manager.getUserId(), "MANAGER_ASSIGNMENT_REVOKED",
                "NOTIF:MCA_REVOKED:" + assignmentId + ":U" + manager.getUserId(),
                title, message, "/manager/refunds", null, null);
    }

    public void notifyManagerHandover(User recipient, Cinema cinema, String handoverCode, String roleLabel, String reason) {
        if (recipient == null || recipient.getUserId() == null || cinema == null) return;
        String title = "Refund Operations Handover for " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId())
                + " [" + safe(handoverCode, "HO") + "]";
        String message = "Handover record " + safe(handoverCode, "") + " (" + safe(roleLabel, "Handover") + ") "
                + "at " + safe(cinema.getCinemaName(), "") + ".\nReason: " + safe(reason, "Operational authority handover.")
                + "\nAll processing history and in-flight PayOS payout transactions retain their original reference codes.";
        createDeduplicated(recipient.getUserId(), "MANAGER_HANDOVER",
                "NOTIF:HANDOVER:" + safe(handoverCode, "0") + ":U" + recipient.getUserId(),
                title, message, "/manager/refunds", null, null);
    }

    public void notifyAdminsCinemaUnassigned(List<User> admins, Cinema cinema, String handoverCode, String reason) {
        if (admins == null || cinema == null) return;
        String title = "Alert: Cinema " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + " Currently Has No Active Manager";
        String message = "Cinema " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId())
                + " has transitioned to having no active assigned Manager (" + safe(handoverCode, "Replacement Queue") + ").\n"
                + "Reason: " + safe(reason, "Manager revoked or suspended.")
                + "\nPlease check the Replacement Operations Queue to monitor or take over operations.";
        for (User adm : admins) {
            if (adm == null || adm.getUserId() == null) continue;
            createDeduplicated(adm.getUserId(), "CINEMA_UNASSIGNED_ALERT",
                    "NOTIF:CINEMA_UNASSIGNED:" + safe(handoverCode, String.valueOf(cinema.getCinemaId())) + ":U" + adm.getUserId(),
                    title, message, "/admin/replacement-operations", null, null);
        }
    }

    public void notifyAdminsAnomalyAlert(List<User> admins, OperationalAnomalyAlert alert) {
        if (admins == null || alert == null || alert.getAlertCode() == null) return;
        String title = "[Operational Alert - " + safe(alert.getSeverity(), "MEDIUM") + "] " + safe(alert.getTitle(), alert.getAlertType());
        String message = safe(alert.getDescription(), "Operational anomaly detected requiring review.");
        for (User adm : admins) {
            if (adm == null || adm.getUserId() == null) continue;
            createDeduplicated(adm.getUserId(), "OPERATIONAL_ANOMALY_ALERT",
                    "NOTIF:ANOMALY:" + alert.getAlertCode() + ":U" + adm.getUserId(),
                    title, message, "/admin/anomaly-alerts", alert.getRefundRequestId(), alert.getAppealId());
        }
    }

    public void notifyVoucherRestored(RefundRequest req, VoucherRecovery vr) {
        if (req == null || vr == null || vr.getNewVoucherCode() == null) return;
        Long recipientId = resolveCustomerUserId(req);
        if (recipientId == null) return;
        String title = "New Recovery Voucher Issued: " + vr.getNewVoucherCode();
        String message = "Your voucher benefit from refund request " + req.getRequestCode()
                + " has been restored with new code " + vr.getNewVoucherCode()
                + " (value " + safe(vr.getRecoveryAmount() != null ? vr.getRecoveryAmount().toBigInteger().toString() : "0", "0") + " VND, single-use, non-stackable).";
        createDeduplicated(recipientId, "VOUCHER_RESTORED",
                "NOTIF:VOUCHER:" + req.getId() + ":" + vr.getNewVoucherCode(),
                title, message, buildCustomerRefundUrl(req), req.getId(), null);
    }

    public void notifyFnbUnavailable(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "Paid F&B Item Unavailable: " + safe(fnbCase.getAffectedItemLabel(), fnbCase.getCaseCode());
        String message = "Item " + safe(fnbCase.getAffectedItemLabel(), "F&B")
                + " in booking " + safe(booking.getBookingCode(), "")
                + " is currently unavailable. You are entitled to a full refund or may voluntarily accept a substitute item if offered by the cinema.";
        createDeduplicated(booking.getUser().getUserId(), "FNB_ITEM_UNAVAILABLE",
                "NOTIF:FNB_UNAVAIL:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyFnbSubstituteOffered(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "F&B Substitute Offered for Booking " + safe(booking.getBookingCode(), "");
        String message = "The manager has offered a substitute: " + safe(fnbCase.getOfferedSubstituteDescription(), "Equivalent product")
                + ". You have every right to decline and receive an immediate refund.";
        createDeduplicated(booking.getUser().getUserId(), "FNB_SUBSTITUTE_OFFERED",
                "NOTIF:FNB_SUB:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyFnbReplacementScheduled(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "F&B Redelivery / Replacement Scheduled: " + safe(fnbCase.getAffectedItemLabel(), fnbCase.getCaseCode());
        String message = "Your redelivery / replacement request (" + fnbCase.getCaseCode() + ") for booking "
                + safe(booking.getBookingCode(), "") + " has been scheduled.";
        createDeduplicated(booking.getUser().getUserId(), "FNB_REPLACEMENT_SCHEDULED",
                "NOTIF:FNB_SCHED:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyFnbReplacementCompleted(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "F&B Redelivery / Replacement Completed: " + safe(fnbCase.getAffectedItemLabel(), fnbCase.getCaseCode());
        String message = "Customer has received the replacement/redelivered item for case " + fnbCase.getCaseCode() + ".";
        createDeduplicated(booking.getUser().getUserId(), "FNB_REPLACEMENT_COMPLETED",
                "NOTIF:FNB_COMP:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyStaffExplanationRequested(User staff, IncidentReport ir, String prompt) {
        if (staff == null || staff.getUserId() == null || ir == null) return;
        String title = "Incident Explanation Requested: " + safe(ir.getIncidentCode(), "");
        String message = "Manager requested your explanation regarding incident " + safe(ir.getTitle(), "") + ".\nRequest details: " + safe(prompt, "Please provide an explanation and supporting evidence.");
        createDeduplicated(staff.getUserId(), "STAFF_EXPLANATION_REQUESTED",
                "NOTIF:STAFF_EXP_REQ:" + ir.getId() + ":" + safe(ir.getStaffExplanationRequestedAt() != null ? ir.getStaffExplanationRequestedAt().toString() : "", "0"),
                title, message, "/staff/incidents", null, null);
    }

    public void notifyManagerStaffExplanationSubmitted(List<User> managers, IncidentReport ir, User staff) {
        if (managers == null || ir == null) return;
        String title = "Staff Submitted Explanation for Incident " + safe(ir.getIncidentCode(), "");
        String message = "Staff member " + (staff != null ? safe(staff.getFullName(), staff.getEmail()) : "-")
                + " has submitted an explanation for incident " + safe(ir.getIncidentCode(), "") + ".";
        for (User mgr : managers) {
            if (mgr == null || mgr.getUserId() == null) continue;
            createDeduplicated(mgr.getUserId(), "STAFF_EXPLANATION_SUBMITTED",
                    "NOTIF:STAFF_EXP_SUB:" + ir.getId() + ":U" + mgr.getUserId(),
                    title, message, "/manager/refunds", null, null);
        }
    }

    public void notifyConflictOfInterestRerouted(List<User> recipients, IncidentReport ir, User conflictedManager) {
        if (recipients == null || ir == null) return;
        String title = "Conflict of Interest: Incident " + safe(ir.getIncidentCode(), "") + " Rerouted";
        String message = "Manager " + (conflictedManager != null ? safe(conflictedManager.getFullName(), conflictedManager.getEmail()) : "")
                + " is directly involved in incident " + safe(ir.getIncidentCode(), "") + " and cannot self-review.";
        for (User u : recipients) {
            if (u == null || u.getUserId() == null) continue;
            createDeduplicated(u.getUserId(), "CONFLICT_OF_INTEREST_REROUTED",
                    "NOTIF:COI:" + ir.getId() + ":U" + u.getUserId(),
                    title, message, "/admin/incidents", null, null);
        }
    }

    public void notifyShowtimeCancelled(User customer,
                                        IncidentReport incident,
                                        Booking booking,
                                        RefundRequest linkedRefundOrNull,
                                        BigDecimal estimatedCashVnd,
                                        BigDecimal estimatedVoucherVnd) {
        if (customer == null || customer.getUserId() == null || incident == null || booking == null) {
            return;
        }
        String movieTitle = (booking.getShowtime() != null && booking.getShowtime().getMovie() != null)
                ? booking.getShowtime().getMovie().getTitle() : "";
        String cinemaName = incident.getCinema() != null ? incident.getCinema().getCinemaName() : "BOX Cinema";
        String formattedCash = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"))
                .format(estimatedCashVnd != null ? estimatedCashVnd : BigDecimal.ZERO) + " VND";
        String title = "Showtime Cancellation Notice – Booking " + safe(booking.getBookingCode(), "#" + booking.getBookingId());
        StringBuilder msg = new StringBuilder();
        msg.append("Cinema ").append(safe(cinemaName, "BOX Cinema"))
                .append(" regrets to inform you that the showtime for ")
                .append(safe(movieTitle, ""))
                .append(" under booking ").append(safe(booking.getBookingCode(), ""))
                .append(" has been cancelled due to: ")
                .append(safe(incident.getCustomerFacingExplanation(), safe(incident.getDescription(), "Operational incident.")))
                .append("\nEstimated cash refund: ").append(formattedCash);
        if (estimatedVoucherVnd != null && estimatedVoucherVnd.compareTo(BigDecimal.ZERO) > 0) {
            msg.append(" (+ voucher restoration of ")
                    .append(NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(estimatedVoucherVnd))
                    .append(" VND after payout completes)");
        }
        if (linkedRefundOrNull != null) {
            msg.append("\nAuto-generated refund case code: #").append(linkedRefundOrNull.getRequestCode());
        }
        msg.append("\nYou do not need to submit a duplicate refund request. Click here to track your refund and confirm your payout bank account.");
        String targetUrl = linkedRefundOrNull != null ? buildCustomerRefundUrl(linkedRefundOrNull) : "/my-refunds";
        Long refundId = linkedRefundOrNull != null ? linkedRefundOrNull.getId() : null;
        createDeduplicated(customer.getUserId(), "SHOWTIME_CANCELLED",
                "NOTIF:SHOWTIME_CANCEL:" + incident.getId() + ":B" + booking.getBookingId() + ":U" + customer.getUserId(),
                title, msg.toString(), targetUrl, refundId, null);
    }

    public static String buildCustomerRefundUrl(RefundRequest req) {
        if (req == null || req.getRequestCode() == null || req.getRequestCode().isBlank()) {
            return "/my-refunds";
        }
        String encodedCode = URLEncoder.encode(req.getRequestCode().trim(), StandardCharsets.UTF_8);
        if (req.getCustomerUser() != null || (req.getBooking() != null && req.getBooking().getUser() != null)) {
            return "/my-refunds/" + encodedCode;
        }
        String emailParam = (req.getPurchaseEmail() != null && !req.getPurchaseEmail().isBlank())
                ? "&email=" + URLEncoder.encode(req.getPurchaseEmail().trim(), StandardCharsets.UTF_8)
                : "";
        return "/contact?refundCode=" + encodedCode + emailParam + "#refundStatusPanel";
    }

    private void requireAuthenticatedUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED",
                    "Please sign in to view notifications.");
        }
    }

    private UserNotificationDto toDto(UserNotification n) {
        UserNotificationDto dto = new UserNotificationDto();
        dto.setId(n.getId());
        dto.setUserId(n.getUserId());
        dto.setEventType(n.getEventType());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setTargetUrl(n.getTargetUrl());
        dto.setRefundRequestId(n.getRefundRequestId());
        dto.setAppealId(n.getAppealId());
        dto.setRead(n.isRead());
        dto.setReadAt(n.getReadAt());
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }

    private static String safe(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }
}
