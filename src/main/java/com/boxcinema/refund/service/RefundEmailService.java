package com.boxcinema.refund.service;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.EmailOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Enqueues durable, deduplicated EmailOutbox records for all refund and appeal lifecycle stages.
 */
@Service
public class RefundEmailService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EmailOutboxRepository emailOutboxRepository;

    @Value("${app.public-base-url:http://localhost:8080}")
    private String publicBaseUrl = "http://localhost:8080";

    public RefundEmailService(EmailOutboxRepository emailOutboxRepository) {
        this.emailOutboxRepository = emailOutboxRepository;
    }

    public void enqueueReceivedEmail(RefundRequest req, List<RefundRequestItem> items) {
        String dedupKey = "REFUND_RECEIVED:" + req.getId();
        String subject = "BOX Cinema - Refund Request Received (#" + req.getRequestCode() + ")";
        StringBuilder itemRows = new StringBuilder();
        for (RefundRequestItem item : items) {
            itemRows.append("<li>")
                    .append(HtmlUtils.htmlEscape(item.getItemLabelSnapshot()))
                    .append(" (Qty: ").append(item.getRequestedQuantity()).append(")</li>");
        }
        String body = wrapCard(
                "Refund Request Received",
                "#2563eb",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>We have <strong>received</strong> your refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> "
                        + "for order <strong>" + esc(req.getSubmittedOrderCode(), "") + "</strong>.</p>"
                        + "<div style='background:#fef3c7;border:1px solid #f59e0b;padding:12px;border-radius:8px;margin:12px 0;color:#92400e;'>"
                        + "<strong>Important Notice:</strong> Your request is currently <strong>pending review and verification</strong>. "
                        + "It has <strong>NOT yet been approved or refunded</strong>."
                        + "</div>"
                        + "<p><strong>Requested Items:</strong></p><ul>" + itemRows + "</ul>"
                        + "<p><strong>Registered Payout Account:</strong> "
                        + esc(req.getToBankName(), "") + " (" + esc(req.getToBin(), "") + ") - "
                        + esc(req.getToAccountNumberMasked(), "N/A") + "</p>"
                        + "<p>You can track updates at our Contact &amp; Refund Support page using code <strong>"
                        + esc(req.getRequestCode(), "") + "</strong> and your purchase email.</p>"
        );
        saveOutbox(req, "REFUND_RECEIVED", subject, body, dedupKey);
    }

    public void enqueueMoreInfoEmail(RefundRequest req, long commId, String question) {
        String dedupKey = "REFUND_MORE_INFO:" + req.getId() + ":" + commId;
        String subject = "BOX Cinema - Additional Information Needed (#" + req.getRequestCode() + ")";
        String body = wrapCard(
                "Additional Information Requested",
                "#d97706",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Our cinema team needs additional details to verify refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong>:</p>"
                        + "<blockquote style='background:#f8fafc;border-left:4px solid #d97706;padding:12px;margin:12px 0;'>"
                        + esc(question, "") + "</blockquote>"
                        + "<p>Please visit BOX Cinema's <strong>/contact</strong> page under <em>Track Request Status &amp; Communication</em>, "
                        + "enter request code <strong>" + esc(req.getRequestCode(), "") + "</strong> and your purchase email to reply.</p>"
        );
        saveOutbox(req, "REFUND_MORE_INFO", subject, body, dedupKey);
    }

    public void enqueueBankReverifyEmail(RefundRequest req, long commId, String reason) {
        String dedupKey = "REFUND_BANK_REVERIFY:" + req.getId() + ":" + commId;
        String subject = "BOX Cinema - Bank Account Re-verification Needed (#" + req.getRequestCode() + ")";
        String body = wrapCard(
                "Bank Account Update Required",
                "#d97706",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Our Finance team has placed payout for refund request <strong>#" + esc(req.getRequestCode(), "")
                        + "</strong> on hold so you can verify or update your recipient bank account ("
                        + esc(req.getToBankName(), "") + " " + esc(req.getToAccountNumberMasked(), "") + "):</p>"
                        + "<blockquote style='background:#f8fafc;border-left:4px solid #d97706;padding:12px;margin:12px 0;'>"
                        + esc(reason, "Please verify your recipient bank account details.") + "</blockquote>"
                        + "<p>Please visit BOX Cinema's <strong>/contact</strong> page under <em>Track Request Status &amp; Communication</em>, "
                        + "enter request code <strong>" + esc(req.getRequestCode(), "") + "</strong> and your purchase email to update your bank details.</p>"
        );
        saveOutbox(req, "REFUND_MORE_INFO", subject, body, dedupKey);
    }

    public void enqueueRejectedEmail(RefundRequest req, List<RefundRequestItem> items) {
        enqueueRejectedEmail(req, items, req.getDecisionNote(), req.getAppealDeadlineAt(), null);
    }

    public void enqueueRejectedEmail(RefundRequest req,
                                     List<RefundRequestItem> items,
                                     String customerVisibleReason,
                                     LocalDateTime appealDeadlineAt,
                                     String dedupSuffix) {
        String suffix = (dedupSuffix != null && !dedupSuffix.isBlank()) ? (":" + dedupSuffix.trim()) : "";
        String dedupKey = "REFUND_REJECTED:" + req.getId() + suffix;
        String subject = "BOX Cinema - Yêu cầu hoàn tiền #" + req.getRequestCode() + " đã bị từ chối";
        StringBuilder reasons = new StringBuilder();
        for (RefundRequestItem item : items) {
            reasons.append("<li><strong>").append(esc(item.getItemLabelSnapshot(), "")).append(":</strong> ")
                    .append(esc(item.getDecisionReason(), customerVisibleReason != null ? customerVisibleReason : "Không đáp ứng điều kiện hoàn tiền"))
                    .append("</li>");
        }
        String visibleReason = (customerVisibleReason != null && !customerVisibleReason.isBlank())
                ? customerVisibleReason.trim()
                : (req.getDecisionNote() != null && !req.getDecisionNote().isBlank()
                    ? req.getDecisionNote().trim()
                    : "Không đáp ứng điều kiện hoàn tiền theo quy định.");
        String deadlineStr = appealDeadlineAt != null ? appealDeadlineAt.format(DT_FMT) + " (giờ Việt Nam)" : "trong thời hạn quy định";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Yêu cầu hoàn tiền bị từ chối",
                "#dc2626",
                "<p>Kính chào " + esc(req.getCustomerName(), "Quý khách") + ",</p>"
                        + "<p>Yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> của bạn đã bị từ chối sau quá trình thẩm định.</p>"
                        + "<div style='background:#fef2f2;border-left:4px solid #dc2626;padding:12px;margin:12px 0;color:#7f1d1d;'>"
                        + "<strong>Lý do:</strong> " + esc(visibleReason, "") + "</div>"
                        + (reasons.length() > 0 ? "<p><strong>Chi tiết hạng mục:</strong></p><ul>" + reasons + "</ul>" : "")
                        + "<p><strong>Hạn gửi khiếu nại:</strong> " + esc(deadlineStr, "") + "</p>"
                        + "<p>Bạn có thể xem chi tiết và gửi khiếu nại (kèm minh chứng nếu có) trong thời hạn được quy định tại liên kết dưới đây:</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Xem yêu cầu hoàn tiền &amp; Gửi khiếu nại</a></p>"
        );
        saveOutbox(req, "REFUND_REJECTED", subject, body, dedupKey);
    }

    public void enqueueApprovedEmail(RefundRequest req) {
        String dedupKey = "REFUND_APPROVED:" + req.getId();
        String subject = "BOX Cinema - Refund Request Approved (#" + req.getRequestCode() + ")";
        boolean hasCashPayout = req.getApprovedCashTotal() != null
                && req.getApprovedCashTotal().compareTo(BigDecimal.ZERO) > 0;
        String payoutBlock = hasCashPayout
                ? "<div style='background:#eff6ff;border:1px solid #3b82f6;padding:12px;border-radius:8px;margin:12px 0;color:#1e40af;'>"
                        + "<strong>Transfer Status:</strong> Your refund request has passed business verification and is now queued for final Admin PayOS Payout disbursement to "
                        + esc(req.getToBankName(), "") + " (" + esc(req.getToAccountNumberMasked(), "") + "). "
                        + "<strong>Funds have NOT yet arrived in your bank account</strong> — you will receive a separate confirmation email once the bank transfer succeeds."
                        + "</div>"
                : "<div style='background:#f5f3ff;border:1px solid #8b5cf6;padding:12px;border-radius:8px;margin:12px 0;color:#5b21b6;'>"
                        + "<strong>Recovery Method:</strong> Your refund is issued solely as a recovery voucher — no bank transfer is required, and your new voucher code is being delivered in a separate email."
                        + "</div>";
        String body = wrapCard(
                "Refund Request Approved",
                "#059669",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has been <strong>APPROVED</strong>.</p>"
                        + "<ul>"
                        + "<li><strong>Approved Cash Refund:</strong> " + formatVnd(req.getApprovedCashTotal()) + "</li>"
                        + "<li><strong>Voucher Value Recovery:</strong> " + formatVnd(req.getApprovedVoucherTotal()) + "</li>"
                        + "</ul>"
                        + payoutBlock
        );
        saveOutbox(req, "REFUND_APPROVED", subject, body, dedupKey);
    }

    public void enqueuePayoutSucceededEmail(RefundRequest req, PayOsPayoutTransaction tx) {
        String dedupKey = "REFUND_PAYOUT_SUCCEEDED:" + req.getId();
        String subject = "BOX Cinema - Bank Transfer Completed (#" + req.getRequestCode() + ")";
        String txTime = tx.getSucceededAt() != null ? tx.getSucceededAt().format(DT_FMT) : "Now";
        String body = wrapCard(
                "Refund Payout Succeeded",
                "#10b981",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your refund bank transfer for request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has <strong>SUCCEEDED</strong>.</p>"
                        + "<ul>"
                        + "<li><strong>Transferred Amount:</strong> " + formatVnd(BigDecimal.valueOf(tx.getAmount())) + "</li>"
                        + "<li><strong>Destination Bank:</strong> " + esc(req.getToBankName(), "") + " (BIN " + esc(tx.getToBin(), "") + ")</li>"
                        + "<li><strong>Recipient Account:</strong> " + esc(tx.getToAccountNumberMasked(), "") + "</li>"
                        + "<li><strong>Reference ID:</strong> " + esc(tx.getReferenceId(), "") + "</li>"
                        + (tx.getPayosPayoutId() != null ? "<li><strong>PayOS Payout ID:</strong> " + esc(tx.getPayosPayoutId(), "") + "</li>" : "")
                        + "<li><strong>Completed At:</strong> " + esc(txTime, "") + "</li>"
                        + "</ul>"
        );
        saveOutbox(req, "REFUND_PAYOUT_SUCCEEDED", subject, body, dedupKey);
    }

    public void enqueuePayoutRejectedEmail(RefundRequest req, String reason) {
        enqueuePayoutRejectedEmail(req, reason, req.getAppealDeadlineAt(), null);
    }

    public void enqueuePayoutRejectedEmail(RefundRequest req, String reason, LocalDateTime appealDeadlineAt, String dedupSuffix) {
        String suffix = (dedupSuffix != null && !dedupSuffix.isBlank()) ? (":" + dedupSuffix.trim()) : "";
        String dedupKey = "REFUND_PAYOUT_REJECTED:" + req.getId() + suffix;
        String subject = "BOX Cinema - Từ chối duyệt chi yêu cầu hoàn tiền (#" + req.getRequestCode() + ")";
        String deadlineStr = appealDeadlineAt != null ? appealDeadlineAt.format(DT_FMT) + " (giờ Việt Nam)" : "trong thời hạn quy định";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Từ chối duyệt chi hoàn tiền",
                "#dc2626",
                "<p>Kính chào " + esc(req.getCustomerName(), "Quý khách") + ",</p>"
                        + "<p>Yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> của bạn đã bị từ chối ở bước duyệt chi.</p>"
                        + "<div style='background:#fef2f2;border-left:4px solid #dc2626;padding:12px;margin:12px 0;color:#7f1d1d;'>"
                        + "<strong>Lý do:</strong> " + esc(reason, "Không đáp ứng yêu cầu kiểm tra duyệt chi.") + "</div>"
                        + "<p><strong>Hạn gửi khiếu nại:</strong> " + esc(deadlineStr, "") + "</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Xem yêu cầu hoàn tiền &amp; Gửi khiếu nại</a></p>"
        );
        saveOutbox(req, "REFUND_PAYOUT_REJECTED", subject, body, dedupKey);
    }

    public void enqueueAppealSubmittedEmail(RefundRequest req, RefundAppeal appeal) {
        String dedupKey = "APPEAL_SUBMITTED:" + appeal.getId();
        String subject = "BOX Cinema - Đã tiếp nhận khiếu nại " + appeal.getAppealCode() + " (#" + req.getRequestCode() + ")";
        String submittedTime = appeal.getSubmittedAt() != null ? appeal.getSubmittedAt().format(DT_FMT) : "";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Tiếp nhận khiếu nại hoàn tiền",
                "#d97706",
                "<p>Kính chào " + esc(req.getCustomerName(), "Quý khách") + ",</p>"
                        + "<p>Chúng tôi đã tiếp nhận khiếu nại <strong>" + esc(appeal.getAppealCode(), "") + "</strong> cho yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong>.</p>"
                        + "<ul>"
                        + "<li><strong>Trạng thái khiếu nại:</strong> Đã tiếp nhận (APPEAL_SUBMITTED)</li>"
                        + "<li><strong>Thời gian gửi:</strong> " + esc(submittedTime, "") + "</li>"
                        + "<li><strong>Nội dung giải trình:</strong> " + esc(appeal.getAppealReason(), "") + "</li>"
                        + "</ul>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#d97706;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Theo dõi trạng thái khiếu nại</a></p>"
        );
        saveOutbox(req, "APPEAL_SUBMITTED", subject, body, dedupKey);
    }

    public void enqueueAppealUnderReviewEmail(RefundRequest req, RefundAppeal appeal) {
        String dedupKey = "APPEAL_UNDER_REVIEW:" + appeal.getId();
        String subject = "BOX Cinema - Khiếu nại " + appeal.getAppealCode() + " đang được xem xét (#" + req.getRequestCode() + ")";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Khiếu nại đang được xem xét",
                "#2563eb",
                "<p>Kính chào " + esc(req.getCustomerName(), "Quý khách") + ",</p>"
                        + "<p>Khiếu nại <strong>" + esc(appeal.getAppealCode(), "") + "</strong> cho yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> đã được chuyển sang trạng thái <strong>Đang xem xét (APPEAL_UNDER_REVIEW)</strong>.</p>"
                        + "<p>Đội ngũ Quản lý/Admin đang thẩm định lại hồ sơ và sẽ gửi thông báo ngay khi có kết quả.</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#2563eb;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Xem chi tiết yêu cầu</a></p>"
        );
        saveOutbox(req, "APPEAL_UNDER_REVIEW", subject, body, dedupKey);
    }

    public void enqueueAppealAcceptedEmail(RefundRequest req, RefundAppeal appeal, String customerVisibleDecision) {
        String dedupKey = "APPEAL_ACCEPTED:" + appeal.getId();
        String subject = "BOX Cinema - Khiếu nại " + appeal.getAppealCode() + " được chấp nhận (#" + req.getRequestCode() + ")";
        String decisionTime = appeal.getReviewedAt() != null ? appeal.getReviewedAt().format(DT_FMT) : "";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Khiếu nại được chấp nhận",
                "#059669",
                "<p>Kính chào " + esc(req.getCustomerName(), "Quý khách") + ",</p>"
                        + "<p>Khiếu nại <strong>" + esc(appeal.getAppealCode(), "") + "</strong> đối với yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> đã được <strong>CHẤP NHẬN (APPEAL_ACCEPTED)</strong>.</p>"
                        + "<div style='background:#ecfdf5;border-left:4px solid #059669;padding:12px;margin:12px 0;color:#065f46;'>"
                        + "<strong>Giải trình quyết định:</strong> " + esc(customerVisibleDecision, "") + "</div>"
                        + "<p><strong>Thời gian quyết định:</strong> " + esc(decisionTime, "") + "</p>"
                        + "<p>Yêu cầu hoàn tiền gốc <strong>#" + esc(req.getRequestCode(), "") + "</strong> đã được mở lại sang trạng thái <strong>Đang xem xét (UNDER_REVIEW)</strong> để thẩm định lại theo quy trình chuẩn. Khoản tiền chưa được tự động chi trả ở bước này.</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#059669;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Xem chi tiết yêu cầu hoàn tiền</a></p>"
        );
        saveOutbox(req, "APPEAL_ACCEPTED", subject, body, dedupKey);
    }

    public void enqueueAppealRejectedEmail(RefundRequest req, RefundAppeal appeal, String customerVisibleDecision) {
        String dedupKey = "APPEAL_REJECTED:" + appeal.getId();
        String subject = "BOX Cinema - Kết quả khiếu nại " + appeal.getAppealCode() + " (#" + req.getRequestCode() + ")";
        String decisionTime = appeal.getReviewedAt() != null ? appeal.getReviewedAt().format(DT_FMT) : "";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Khiếu nại không được chấp nhận",
                "#dc2626",
                "<p>Kính chào " + esc(req.getCustomerName(), "Quý khách") + ",</p>"
                        + "<p>Khiếu nại <strong>" + esc(appeal.getAppealCode(), "") + "</strong> đối với yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> đã bị <strong>TỪ CHỐI (APPEAL_REJECTED)</strong>.</p>"
                        + "<div style='background:#fef2f2;border-left:4px solid #dc2626;padding:12px;margin:12px 0;color:#7f1d1d;'>"
                        + "<strong>Lý do:</strong> " + esc(customerVisibleDecision, "") + "</div>"
                        + "<p><strong>Thời gian quyết định:</strong> " + esc(decisionTime, "") + "</p>"
                        + "<p>Quyết định từ chối ban đầu đối với yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> được giữ nguyên.</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Xem chi tiết yêu cầu</a></p>"
        );
        saveOutbox(req, "APPEAL_REJECTED", subject, body, dedupKey);
    }

    public void enqueueReviewerReopenedEmail(RefundRequest req, RefundAppeal appeal, User reviewer) {
        if (reviewer == null || reviewer.getEmail() == null || reviewer.getEmail().isBlank()) {
            return;
        }
        String dedupKey = "REFUND_REOPENED:" + appeal.getId() + ":U" + reviewer.getUserId();
        if (emailOutboxRepository.existsByDedupKey(dedupKey)) {
            return;
        }
        String path = "ADMIN".equalsIgnoreCase(reviewer.getRole())
                ? "/admin/refunds?refundId=" + req.getId()
                : "/manager/dashboard?refundId=" + req.getId();
        String url = buildAbsoluteUrl(path);
        String subject = "BOX Cinema - Yêu cầu hoàn tiền #" + req.getRequestCode() + " đã mở lại (UNDER_REVIEW)";
        String body = wrapCard(
                "Yêu cầu hoàn tiền mở lại sau khiếu nại",
                "#2563eb",
                "<p>Xin chào " + esc(reviewer.getFullName(), reviewer.getRole()) + ",</p>"
                        + "<p>Khiếu nại <strong>" + esc(appeal.getAppealCode(), "") + "</strong> đã được chấp nhận. "
                        + "Yêu cầu hoàn tiền <strong>#" + esc(req.getRequestCode(), "") + "</strong> đã quay lại trạng thái <strong>UNDER_REVIEW</strong>.</p>"
                        + "<p>Vui lòng kiểm tra và thực hiện quy trình thẩm định/phê duyệt thông thường.</p>"
                        + "<p><a href='" + esc(url, "") + "' style='display:inline-block;background:#2563eb;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Mở trang quản lý hoàn tiền</a></p>"
        );
        EmailOutbox outbox = new EmailOutbox();
        outbox.setBooking(req.getBooking());
        outbox.setRefundRequestId(req.getId());
        outbox.setRecipientEmail(reviewer.getEmail().trim());
        outbox.setEmailType("REFUND_REOPENED_FOR_REVIEW");
        outbox.setSubject(subject);
        outbox.setBodyHtml(body);
        outbox.setDedupKey(dedupKey);
        outbox.setStatus("PENDING");
        emailOutboxRepository.save(outbox);
    }

    private String buildAbsoluteUrl(String relativePath) {
        String base = (publicBaseUrl == null || publicBaseUrl.isBlank()) ? "http://localhost:8080" : publicBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (relativePath == null || relativePath.isBlank()) {
            return base;
        }
        return relativePath.startsWith("/") ? (base + relativePath) : (base + "/" + relativePath);
    }

    public EmailOutbox enqueueShowtimeCancellationNoticeEmail(IncidentReport incident,
                                                             Booking booking,
                                                             RefundRequest linkedRefundOrNull,
                                                             List<Ticket> affectedTickets,
                                                             List<BookingFoodItem> eligibleFnbItems,
                                                             List<BookingFoodItem> excludedDeliveredFnbItems,
                                                             BigDecimal ticketCashVnd,
                                                             BigDecimal fnbCashVnd,
                                                             BigDecimal voucherVnd,
                                                             String fnbCaseSummary,
                                                             boolean hasBankDetails) {
        if (booking == null || incident == null) {
            return null;
        }
        String recipientEmail = booking.getGuestEmail();
        if ((recipientEmail == null || recipientEmail.isBlank()) && booking.getUser() != null) {
            recipientEmail = booking.getUser().getEmail();
        }
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return null;
        }
        String dedupKey = "SHOWTIME_CANCEL_NOTICE:" + incident.getId() + ":" + booking.getBookingId();
        EmailOutbox existing = emailOutboxRepository.findByDedupKey(dedupKey).orElse(null);
        if (existing != null) {
            return existing;
        }

        String subject = "[BOX CINEMA] THÔNG BÁO HỦY SUẤT CHIẾU – HƯỚNG DẪN HOÀN TIỀN VÉ VÀ ĐỒ ĂN";
        String customerName = booking.getGuestName();
        if ((customerName == null || customerName.isBlank()) && booking.getUser() != null) {
            customerName = booking.getUser().getFullName();
        }
        Showtime st = booking.getShowtime();
        String cinemaName = (st != null && st.getRoom() != null && st.getRoom().getCinema() != null)
                ? st.getRoom().getCinema().getCinemaName() : (incident.getCinema() != null ? incident.getCinema().getCinemaName() : "BOX Cinema");
        String roomName = (st != null && st.getRoom() != null) ? st.getRoom().getRoomName() : "";
        String movieTitle = (st != null && st.getMovie() != null) ? st.getMovie().getTitle() : "";
        String showtimeStr = (st != null && st.getStartAt() != null) ? st.getStartAt().format(DT_FMT) : "";

        StringBuilder seatLabels = new StringBuilder();
        if (affectedTickets != null && !affectedTickets.isEmpty()) {
            for (Ticket t : affectedTickets) {
                if (t == null) continue;
                if (!seatLabels.isEmpty()) seatLabels.append(", ");
                String label = (t.getTicketCode() != null && !t.getTicketCode().isBlank())
                        ? t.getTicketCode()
                        : ("#" + t.getTicketId());
                seatLabels.append(label);
            }
        }
        StringBuilder fnbHtml = new StringBuilder();
        if (eligibleFnbItems != null && !eligibleFnbItems.isEmpty()) {
            fnbHtml.append("<p><strong>Đồ ăn / Combo được hoàn tiền cùng đơn:</strong></p><ul>");
            for (BookingFoodItem f : eligibleFnbItems) {
                fnbHtml.append("<li>").append(esc(f.getProductNameSnapshot(), "F&B"))
                        .append(" (SL: ").append(f.getQuantity()).append(")</li>");
            }
            fnbHtml.append("</ul>");
        }
        if (excludedDeliveredFnbItems != null && !excludedDeliveredFnbItems.isEmpty()) {
            fnbHtml.append("<p style='color:#64748b;font-size:13px;'><strong>Lưu ý về F&amp;B đã giao:</strong> ");
            fnbHtml.append("Các món đã được giao thành công trước thời điểm hủy suất chiếu không nằm trong hoàn tiền tự động (");
            for (int i = 0; i < excludedDeliveredFnbItems.size(); i++) {
                if (i > 0) fnbHtml.append(", ");
                fnbHtml.append(esc(excludedDeliveredFnbItems.get(i).getProductNameSnapshot(), "F&B"));
            }
            fnbHtml.append("). Nếu cần hỗ trợ thêm, bạn có thể liên hệ Quản lý rạp để được xem xét riêng.</p>");
        }

        String explanation = incident.getCustomerFacingExplanation() != null && !incident.getCustomerFacingExplanation().isBlank()
                ? incident.getCustomerFacingExplanation()
                : incident.getDescription();
        long totalCash = (ticketCashVnd != null ? ticketCashVnd.longValue() : 0L)
                + (fnbCashVnd != null ? fnbCashVnd.longValue() : 0L);
        String refundCaseLine = linkedRefundOrNull != null
                ? "<p><strong>Mã hồ sơ hoàn tiền tự động:</strong> <code>#" + esc(linkedRefundOrNull.getRequestCode(), "") + "</code></p>"
                : "<p><strong>Hồ sơ hoàn tiền tự động:</strong> Đang được rạp khởi tạo và liên kết với mã đặt chỗ của bạn.</p>";
        String detailPath = linkedRefundOrNull != null
                ? UserNotificationService.buildCustomerRefundUrl(linkedRefundOrNull)
                : "/my-refunds";
        String actionUrl = buildAbsoluteUrl(detailPath);
        String bankNotice = hasBankDetails
                ? "<p>Thông tin tài khoản nhận hoàn tiền của bạn đã có sẵn và được bảo mật. Rạp sẽ thẩm định và chi trả qua PayOS trong thời gian sớm nhất.</p>"
                : "<p style='background:#fef3c7;border:1px solid #f59e0b;padding:10px;border-radius:8px;color:#92400e;'>"
                + "<strong>Bước tiếp theo:</strong> Bạn chưa cần tạo yêu cầu hoàn tiền mới. Vui lòng mở đường dẫn bên dưới để bổ sung hoặc xác nhận tài khoản ngân hàng nhận tiền hoàn trả.</p>";

        String body = wrapCard(
                "Thông Báo Hủy Suất Chiếu & Hướng Dẫn Hoàn Tiền",
                "#dc2626",
                "<p>Kính gửi Quý khách <strong>" + esc(customerName, "Quý khách") + "</strong>,</p>"
                        + "<p>BOX Cinema chân thành xin lỗi Quý khách vì suất chiếu dưới đây không thể thực hiện như dự kiến do sự cố kỹ thuật/vận hành tại rạp:</p>"
                        + "<div style='background:#f8fafc;border-left:4px solid #dc2626;padding:12px 14px;border-radius:6px;margin:12px 0;'>"
                        + "<div><strong>Rạp:</strong> " + esc(cinemaName, "") + (roomName.isBlank() ? "" : " &bull; Phòng " + esc(roomName, "")) + "</div>"
                        + "<div><strong>Phim:</strong> " + esc(movieTitle, "") + "</div>"
                        + "<div><strong>Suất chiếu dự kiến:</strong> " + esc(showtimeStr, "") + "</div>"
                        + "<div><strong>Mã đặt vé của Quý khách:</strong> <strong>" + esc(booking.getBookingCode(), "") + "</strong></div>"
                        + (seatLabels.isEmpty() ? "" : "<div><strong>Mã vé bị ảnh hưởng:</strong> " + esc(seatLabels.toString(), "") + "</div>")
                        + "<div><strong>Lý do từ rạp:</strong> " + esc(explanation, "Sự cố kỹ thuật vận hành bất khả kháng tại rạp.") + "</div>"
                        + "</div>"
                        + refundCaseLine
                        + fnbHtml
                        + "<p><strong>Chi tiết quyền lợi hoàn trả dự kiến cho đơn hàng " + esc(booking.getBookingCode(), "") + ":</strong></p>"
                        + "<ul>"
                        + "<li>Hoàn tiền vé thực trả: <strong>" + formatVnd(ticketCashVnd) + "</strong></li>"
                        + "<li>Hoàn tiền đồ ăn/combo đủ điều kiện: <strong>" + formatVnd(fnbCashVnd) + "</strong> (" + esc(fnbCaseSummary, "N/A") + ")</li>"
                        + "<li>Tổng tiền hoàn qua chuyển khoản dự kiến: <strong>" + formatVnd(BigDecimal.valueOf(totalCash)) + "</strong></li>"
                        + (voucherVnd != null && voucherVnd.compareTo(BigDecimal.ZERO) > 0
                            ? "<li>Quyền lợi voucher dự kiến khôi phục (cấp mã mới dùng 1 lần sau khi giao dịch hoàn tiền mặt hoàn tất): <strong>"
                              + formatVnd(voucherVnd) + "</strong></li>"
                            : "")
                        + "</ul>"
                        + bankNotice
                        + "<p style='margin-top:14px;'><a href='" + esc(actionUrl, "#")
                        + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Xem Chi Tiết Hoàn Tiền / Xác Nhận Ngân Hàng</a></p>"
                        + "<p style='font-size:12px;color:#64748b;'>Mọi thắc mắc vui lòng liên hệ tổng đài 1900 6868 hoặc support@boxcinema.vn.</p>"
        );

        EmailOutbox outbox = new EmailOutbox();
        outbox.setBooking(booking);
        outbox.setIncidentId(incident.getId());
        outbox.setRefundRequestId(linkedRefundOrNull != null ? linkedRefundOrNull.getId() : null);
        outbox.setRecipientEmail(recipientEmail.trim());
        outbox.setEmailType("SHOWTIME_CANCELLED_NOTICE");
        outbox.setTemplateVersion("SHOWTIME_CANCEL_V1");
        outbox.setSubject(subject);
        outbox.setBodyHtml(body);
        outbox.setDedupKey(dedupKey);
        outbox.setStatus("PENDING");
        return emailOutboxRepository.save(outbox);
    }

    public void enqueueVoucherIssuedEmail(RefundRequest req, VoucherRecovery vr) {
        String dedupKey = "REFUND_VOUCHER_ISSUED:" + req.getId();
        String subject = "BOX Cinema - Replacement Voucher Issued (#" + req.getRequestCode() + ")";
        String exp = vr.getExpiresAt() != null ? vr.getExpiresAt().format(DT_FMT) : "30 days";
        String body = wrapCard(
                "Recovery Voucher Issued",
                "#7c3aed",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>As part of approved refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong>, "
                        + "we have issued a new single-use voucher covering the promotional discount portion of your refunded item(s):</p>"
                        + "<div style='background:#f5f3ff;border:2px dashed #7c3aed;padding:16px;text-align:center;border-radius:8px;margin:14px 0;'>"
                        + "<div style='font-size:12px;color:#5b21b6;text-transform:uppercase;'>New Single-Use Voucher Code</div>"
                        + "<div style='font-size:22px;font-weight:bold;color:#4c1d95;letter-spacing:2px;margin:6px 0;'>"
                        + esc(vr.getNewVoucherCode(), "") + "</div>"
                        + "<div style='font-size:14px;color:#334155;'>Value: <strong>" + formatVnd(vr.getRecoveryAmount())
                        + "</strong> &bull; Valid until: <strong>" + esc(exp, "") + "</strong></div>"
                        + "</div>"
                        + "<p>This voucher is single-use and bound to your purchase email (" + esc(req.getPurchaseEmail(), "") + ").</p>"
        );
        saveOutbox(req, "REFUND_VOUCHER_ISSUED", subject, body, dedupKey);
    }

    public void enqueueGovernanceEmail(String recipientEmail, String emailType, String subject, String htmlBody, String dedupKey) {
        if (recipientEmail == null || recipientEmail.isBlank() || emailOutboxRepository == null) {
            return;
        }
        String key = (dedupKey != null && dedupKey.length() > 115) ? dedupKey.substring(0, 115) : dedupKey;
        if (key != null && emailOutboxRepository.existsByDedupKey(key)) {
            return;
        }
        EmailOutbox outbox = new EmailOutbox();
        outbox.setBooking(null);
        outbox.setRefundRequestId(null);
        outbox.setRecipientEmail(recipientEmail.trim());
        outbox.setEmailType(emailType != null ? emailType : "GOVERNANCE_NOTICE");
        outbox.setSubject(subject);
        outbox.setBodyHtml(wrapCard(subject, "#dc2626", htmlBody != null ? htmlBody : ""));
        outbox.setDedupKey(key);
        outbox.setStatus("PENDING");
        emailOutboxRepository.save(outbox);
    }

    private void saveOutbox(RefundRequest req, String emailType, String subject, String bodyHtml, String dedupKey) {
        if (emailOutboxRepository.existsByDedupKey(dedupKey)) {
            return;
        }
        EmailOutbox outbox = new EmailOutbox();
        outbox.setBooking(req.getBooking());
        outbox.setRefundRequestId(req.getId());
        outbox.setRecipientEmail(req.getPurchaseEmail());
        outbox.setEmailType(emailType);
        outbox.setSubject(subject);
        outbox.setBodyHtml(bodyHtml);
        outbox.setDedupKey(dedupKey);
        outbox.setStatus("PENDING");
        emailOutboxRepository.save(outbox);
    }

    private String wrapCard(String title, String accentHex, String innerHtml) {
        return "<!DOCTYPE html><html><head><meta charset='utf-8'/></head>"
                + "<body style='font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;'>"
                + "<div style='max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;'>"
                + "<div style='background:" + accentHex + ";color:#ffffff;padding:18px 24px;'>"
                + "<h2 style='margin:0;font-size:20px;'>BOX CINEMA &bull; " + esc(title, "") + "</h2>"
                + "</div>"
                + "<div style='padding:24px;color:#0f172a;line-height:1.55;font-size:14px;'>" + innerHtml + "</div>"
                + "<div style='background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;'>"
                + "BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn"
                + "</div></div></body></html>";
    }

    private static String esc(String val, String fallback) {
        String s = (val == null || val.isBlank()) ? fallback : val;
        return HtmlUtils.htmlEscape(s != null ? s : "");
    }

    private static String formatVnd(BigDecimal amount) {
        long val = amount != null ? amount.longValue() : 0L;
        return NumberFormat.getInstance(Locale.US).format(val) + " VND";
    }
}
