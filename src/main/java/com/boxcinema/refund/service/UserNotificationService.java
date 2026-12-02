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
                        "Không tìm thấy thông báo."));
        if (!userId.equals(n.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOTIFICATION_ACCESS_DENIED",
                    "Bạn không có quyền truy cập thông báo của người dùng khác.");
        }
        return toDto(n);
    }

    @Transactional
    public UserNotificationDto markAsRead(Long notificationId, Long userId) {
        requireAuthenticatedUser(userId);
        UserNotification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Không tìm thấy thông báo."));
        if (!userId.equals(n.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOTIFICATION_ACCESS_DENIED",
                    "Bạn không có quyền cập nhật thông báo của người dùng khác.");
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
        String reason = safe(customerVisibleReason, "Không đáp ứng điều kiện hoàn tiền theo quy định.");
        String deadlineText = appealDeadlineAt != null ? appealDeadlineAt.format(DT_FMT) : "theo thời hạn quy định";
        String title = "Yêu cầu hoàn tiền #" + code + " đã bị từ chối";
        String message = "Yêu cầu hoàn tiền #" + code + " của bạn đã bị từ chối.\n\n"
                + "Lý do: " + reason + "\n\n"
                + "Hạn gửi khiếu nại: " + deadlineText + " (giờ Việt Nam).\n"
                + "Bạn có thể xem chi tiết và gửi khiếu nại trong thời hạn được quy định. Nhấn vào đây để xem yêu cầu hoàn tiền.";
        String targetUrl = buildCustomerRefundUrl(req);
        String dedupKey = "NOTIF:REFUND_REJECTED:" + req.getId() + ":" + safe(dedupSuffix, "1") + ":U" + customerId;
        createDeduplicated(customerId, "REFUND_REJECTED", dedupKey, title, message, targetUrl, req.getId(), null);
    }

    public void notifyAppealSubmitted(RefundRequest req, RefundAppeal appeal, List<User> responsibleReviewers) {
        String reqCode = safe(req.getRequestCode(), "#" + req.getId());
        String appealCode = safe(appeal.getAppealCode(), "#" + appeal.getId());

        Long customerId = resolveCustomerUserId(req);
        if (customerId != null) {
            String title = "Đã tiếp nhận khiếu nại " + appealCode;
            String message = "Khiếu nại " + appealCode + " cho yêu cầu hoàn tiền #" + reqCode
                    + " đã được gửi thành công và đang chờ Quản lý/Admin xem xét.\n"
                    + "Nhấn vào đây để theo dõi tiến trình khiếu nại.";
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
                String title = "Khiếu nại mới " + appealCode + " (#" + reqCode + ")";
                String message = "Khách hàng đã gửi khiếu nại " + appealCode + " cho yêu cầu hoàn tiền #" + reqCode
                        + ". Vui lòng kiểm tra và xử lý.";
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
        String title = "Khiếu nại " + appealCode + " đang được xem xét";
        String message = "Khiếu nại " + appealCode + " cho yêu cầu hoàn tiền #" + reqCode
                + " đã chuyển sang trạng thái Đang xem xét (APPEAL_UNDER_REVIEW). "
                + "Chúng tôi sẽ thông báo ngay khi có kết quả.";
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
        String decision = safe(customerVisibleDecision, "Khiếu nại của bạn đã được chấp nhận.");

        Long customerId = resolveCustomerUserId(req);
        if (customerId != null) {
            String title = "Khiếu nại " + appealCode + " được chấp nhận — Yêu cầu hoàn tiền đã mở lại";
            String message = "Khiếu nại " + appealCode + " cho yêu cầu hoàn tiền #" + reqCode + " đã được CHẤP NHẬN.\n\n"
                    + "Phản hồi: " + decision + "\n\n"
                    + "Yêu cầu hoàn tiền gốc #" + reqCode + " đã được mở lại sang trạng thái Đang xem xét (UNDER_REVIEW) "
                    + "để thẩm định lại theo quy trình phê duyệt chuẩn. Lưu ý: khoản tiền chưa được duyệt chi tự động.";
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
                String title = "Yêu cầu hoàn tiền #" + reqCode + " đã mở lại (UNDER_REVIEW)";
                String message = "Khiếu nại " + appealCode + " đã được chấp nhận. Yêu cầu hoàn tiền #" + reqCode
                        + " đã quay lại trạng thái UNDER_REVIEW và cần thẩm định phê duyệt theo quy trình thông thường.";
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
        String decision = safe(customerVisibleDecision, "Khiếu nại không đủ căn cứ để thay đổi quyết định ban đầu.");
        String title = "Khiếu nại " + appealCode + " không được chấp nhận";
        String message = "Khiếu nại " + appealCode + " cho yêu cầu hoàn tiền #" + reqCode + " đã bị TỪ CHỐI.\n\n"
                + "Lý do: " + decision + "\n\n"
                + "Quyết định từ chối ban đầu đối với yêu cầu hoàn tiền #" + reqCode + " được giữ nguyên.";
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
        String title = "Yêu cầu bổ sung thông tin cho đơn hoàn tiền #" + code;
        String message = "Bộ phận thẩm định cần bạn bổ sung thêm thông tin cho yêu cầu hoàn tiền #" + code + ":\n\n"
                + safe(question, "Vui lòng cung cấp thêm thông tin xác minh.") + "\n\n"
                + "Nhấn vào đây để phản hồi trực tiếp trên trang chi tiết yêu cầu hoàn tiền.";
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
        String title = "Chi trả hoàn tiền thành công cho đơn #" + code;
        String message = "Khoản hoàn tiền " + formattedAmount + " cho yêu cầu #" + code
                + " đã được chi trả qua PayOS (mã giao dịch: " + refId + "). "
                + "Nhấn vào đây để xem chi tiết đơn hoàn tiền.";
        createDeduplicated(customerId, "REFUND_PAYOUT_SUCCEEDED",
                "NOTIF:REFUND_PAYOUT_SUCCEEDED:" + req.getId() + ":" + refId + ":U" + customerId,
                title, message, buildCustomerRefundUrl(req), req.getId(), null);
    }

    public void notifyManagerCinemaAssigned(User manager, Cinema cinema, Long assignmentId, String reason) {
        if (manager == null || manager.getUserId() == null || cinema == null) return;
        String title = "Bạn được phân công quản lý rạp " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId());
        String message = "Quản trị viên đã phân công bạn làm Quản lý vận hành tại rạp "
                + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + ".\nLý do: "
                + safe(reason, "Phân công vận hành rạp.")
                + "\nBạn có toàn quyền thẩm định, xử lý khiếu nại, quản lý sự cố và chi trả PayOS cho rạp này.";
        createDeduplicated(manager.getUserId(), "MANAGER_CINEMA_ASSIGNED",
                "NOTIF:MCA_ASSIGNED:" + assignmentId + ":U" + manager.getUserId(),
                title, message, "/manager/refunds", null, null);
    }

    public void notifyManagerAssignmentRevoked(User manager, Cinema cinema, Long assignmentId, String reason) {
        if (manager == null || manager.getUserId() == null || cinema == null) return;
        String title = "Quyền phụ trách rạp " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + " đã kết thúc";
        String message = "Phân công quản lý của bạn tại rạp "
                + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + " đã được thu hồi/chấm dứt.\nLý do: "
                + safe(reason, "Điều chỉnh phân công quản lý.");
        createDeduplicated(manager.getUserId(), "MANAGER_ASSIGNMENT_REVOKED",
                "NOTIF:MCA_REVOKED:" + assignmentId + ":U" + manager.getUserId(),
                title, message, "/manager/refunds", null, null);
    }

    public void notifyManagerHandover(User recipient, Cinema cinema, String handoverCode, String roleLabel, String reason) {
        if (recipient == null || recipient.getUserId() == null || cinema == null) return;
        String title = "Bàn giao vận hành hoàn tiền tại rạp " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId())
                + " [" + safe(handoverCode, "HO") + "]";
        String message = "Biên bản bàn giao " + safe(handoverCode, "") + " (" + safe(roleLabel, "Bàn giao") + ") "
                + "tại rạp " + safe(cinema.getCinemaName(), "") + ".\nLý do: " + safe(reason, "Bàn giao quyền vận hành.")
                + "\nToàn bộ lịch sử xử lý và giao dịch PayOS đang chạy vẫn được giữ nguyên mã tham chiếu.";
        createDeduplicated(recipient.getUserId(), "MANAGER_HANDOVER",
                "NOTIF:HANDOVER:" + safe(handoverCode, "0") + ":U" + recipient.getUserId(),
                title, message, "/manager/refunds", null, null);
    }

    public void notifyAdminsCinemaUnassigned(List<User> admins, Cinema cinema, String handoverCode, String reason) {
        if (admins == null || cinema == null) return;
        String title = "Cảnh báo: Rạp " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId()) + " hiện chưa có Quản lý hoạt động";
        String message = "Rạp " + safe(cinema.getCinemaName(), "#" + cinema.getCinemaId())
                + " vừa chuyển sang trạng thái chưa có Quản lý phụ trách hoạt động (" + safe(handoverCode, "Replacement Queue") + ").\n"
                + "Lý do: " + safe(reason, "Thu hồi/tạm ngưng Quản lý.")
                + "\nVui lòng vào Hàng đợi Tiếp quản Vận hành để theo dõi hoặc tiếp quản thay thế.";
        for (User adm : admins) {
            if (adm == null || adm.getUserId() == null) continue;
            createDeduplicated(adm.getUserId(), "CINEMA_UNASSIGNED_ALERT",
                    "NOTIF:CINEMA_UNASSIGNED:" + safe(handoverCode, String.valueOf(cinema.getCinemaId())) + ":U" + adm.getUserId(),
                    title, message, "/admin/replacement-operations", null, null);
        }
    }

    public void notifyAdminsAnomalyAlert(List<User> admins, OperationalAnomalyAlert alert) {
        if (admins == null || alert == null || alert.getAlertCode() == null) return;
        String title = "[Cảnh báo vận hành - " + safe(alert.getSeverity(), "MEDIUM") + "] " + safe(alert.getTitle(), alert.getAlertType());
        String message = safe(alert.getDescription(), "Phát hiện bất thường vận hành cần kiểm tra.");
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
        String title = "Voucher hoàn lại mới đã được cấp: " + vr.getNewVoucherCode();
        String message = "Quyền lợi voucher từ yêu cầu hoàn tiền " + req.getRequestCode()
                + " đã được khôi phục với mã mới " + vr.getNewVoucherCode()
                + " (trị giá " + safe(vr.getRecoveryAmount() != null ? vr.getRecoveryAmount().toBigInteger().toString() : "0", "0") + " VND, dùng 1 lần, không cộng dồn).";
        createDeduplicated(recipientId, "VOUCHER_RESTORED",
                "NOTIF:VOUCHER:" + req.getId() + ":" + vr.getNewVoucherCode(),
                title, message, buildCustomerRefundUrl(req), req.getId(), null);
    }

    public void notifyFnbUnavailable(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "Thông báo hết món F&B đã thanh toán: " + safe(fnbCase.getAffectedItemLabel(), fnbCase.getCaseCode());
        String message = "Món " + safe(fnbCase.getAffectedItemLabel(), "F&B")
                + " trong đơn " + safe(booking.getBookingCode(), "")
                + " hiện không thể cung cấp. Bạn có quyền được hoàn tiền bắt buộc hoặc tự nguyện chọn món thay thế nếu rạp đề xuất.";
        createDeduplicated(booking.getUser().getUserId(), "FNB_ITEM_UNAVAILABLE",
                "NOTIF:FNB_UNAVAIL:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyFnbSubstituteOffered(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "Đề xuất món thay thế F&B cho đơn " + safe(booking.getBookingCode(), "");
        String message = "Quản lý đề xuất thay thế: " + safe(fnbCase.getOfferedSubstituteDescription(), "Sản phẩm tương đương")
                + ". Bạn hoàn toàn có quyền từ chối để nhận hoàn tiền ngay.";
        createDeduplicated(booking.getUser().getUserId(), "FNB_SUBSTITUTE_OFFERED",
                "NOTIF:FNB_SUB:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyFnbReplacementScheduled(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "Đã lên lịch giao lại / thay thế món: " + safe(fnbCase.getAffectedItemLabel(), fnbCase.getCaseCode());
        String message = "Yêu cầu giao lại / thay thế (" + fnbCase.getCaseCode() + ") cho đơn "
                + safe(booking.getBookingCode(), "") + " đã được lên lịch.";
        createDeduplicated(booking.getUser().getUserId(), "FNB_REPLACEMENT_SCHEDULED",
                "NOTIF:FNB_SCHED:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyFnbReplacementCompleted(Booking booking, FnbCompensationCase fnbCase) {
        if (booking == null || booking.getUser() == null || fnbCase == null) return;
        String title = "Hoàn tất giao lại / thay thế F&B: " + safe(fnbCase.getAffectedItemLabel(), fnbCase.getCaseCode());
        String message = "Khách hàng đã nhận sản phẩm thay thế/giao bù cho hồ sơ " + fnbCase.getCaseCode() + ".";
        createDeduplicated(booking.getUser().getUserId(), "FNB_REPLACEMENT_COMPLETED",
                "NOTIF:FNB_COMP:" + fnbCase.getCaseCode(),
                title, message, "/my-refunds", fnbCase.getLinkedRefundRequestId(), null);
    }

    public void notifyStaffExplanationRequested(User staff, IncidentReport ir, String prompt) {
        if (staff == null || staff.getUserId() == null || ir == null) return;
        String title = "Yêu cầu giải trình sự cố " + safe(ir.getIncidentCode(), "");
        String message = "Quản lý yêu cầu bạn giải trình về sự cố " + safe(ir.getTitle(), "") + ".\nNội dung yêu cầu: " + safe(prompt, "Vui lòng cung cấp giải trình và minh chứng.");
        createDeduplicated(staff.getUserId(), "STAFF_EXPLANATION_REQUESTED",
                "NOTIF:STAFF_EXP_REQ:" + ir.getId() + ":" + safe(ir.getStaffExplanationRequestedAt() != null ? ir.getStaffExplanationRequestedAt().toString() : "", "0"),
                title, message, "/staff/incidents", null, null);
    }

    public void notifyManagerStaffExplanationSubmitted(List<User> managers, IncidentReport ir, User staff) {
        if (managers == null || ir == null) return;
        String title = "Nhân viên đã gửi giải trình sự cố " + safe(ir.getIncidentCode(), "");
        String message = "Nhân viên " + (staff != null ? safe(staff.getFullName(), staff.getEmail()) : "-")
                + " đã nộp giải trình cho sự cố " + safe(ir.getIncidentCode(), "") + ".";
        for (User mgr : managers) {
            if (mgr == null || mgr.getUserId() == null) continue;
            createDeduplicated(mgr.getUserId(), "STAFF_EXPLANATION_SUBMITTED",
                    "NOTIF:STAFF_EXP_SUB:" + ir.getId() + ":U" + mgr.getUserId(),
                    title, message, "/manager/refunds", null, null);
        }
    }

    public void notifyConflictOfInterestRerouted(List<User> recipients, IncidentReport ir, User conflictedManager) {
        if (recipients == null || ir == null) return;
        String title = "Xung đột lợi ích: Chuyển xử lý sự cố " + safe(ir.getIncidentCode(), "");
        String message = "Quản lý " + (conflictedManager != null ? safe(conflictedManager.getFullName(), conflictedManager.getEmail()) : "")
                + " có liên quan trực tiếp đến sự cố " + safe(ir.getIncidentCode(), "") + " và không được tự thẩm định.";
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
        String title = "Thông báo hủy suất chiếu – Đơn " + safe(booking.getBookingCode(), "#" + booking.getBookingId());
        StringBuilder msg = new StringBuilder();
        msg.append("Rạp ").append(safe(cinemaName, "BOX Cinema"))
                .append(" thông báo suất chiếu ")
                .append(safe(movieTitle, ""))
                .append(" của đơn ").append(safe(booking.getBookingCode(), ""))
                .append(" đã bị hủy do: ")
                .append(safe(incident.getCustomerFacingExplanation(), safe(incident.getDescription(), "Sự cố vận hành.")))
                .append("\nSố tiền hoàn dự kiến: ").append(formattedCash);
        if (estimatedVoucherVnd != null && estimatedVoucherVnd.compareTo(BigDecimal.ZERO) > 0) {
            msg.append(" (+ khôi phục voucher ")
                    .append(NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(estimatedVoucherVnd))
                    .append(" VND sau khi chi tiền hoàn tất)");
        }
        if (linkedRefundOrNull != null) {
            msg.append("\nMã hồ sơ hoàn tiền tự động: #").append(linkedRefundOrNull.getRequestCode());
        }
        msg.append("\nBạn không cần gửi yêu cầu hoàn tiền trùng. Nhấn vào đây để theo dõi và xác nhận tài khoản nhận tiền.");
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
                    "Vui lòng đăng nhập để xem thông báo.");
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
