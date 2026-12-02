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
        String subject = "BOX Cinema - Refund Request #" + req.getRequestCode() + " Rejected";
        StringBuilder reasons = new StringBuilder();
        for (RefundRequestItem item : items) {
            reasons.append("<li><strong>").append(esc(item.getItemLabelSnapshot(), "")).append(":</strong> ")
                    .append(esc(item.getDecisionReason(), customerVisibleReason != null ? customerVisibleReason : "Does not meet refund eligibility requirements"))
                    .append("</li>");
        }
        String visibleReason = (customerVisibleReason != null && !customerVisibleReason.isBlank())
                ? customerVisibleReason.trim()
                : (req.getDecisionNote() != null && !req.getDecisionNote().isBlank()
                    ? req.getDecisionNote().trim()
                    : "Does not meet refund eligibility requirements under our policy.");
        String deadlineStr = appealDeadlineAt != null ? appealDeadlineAt.format(DT_FMT) + " (Vietnam time)" : "within the specified period";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Refund Request Rejected",
                "#dc2626",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has been rejected following our review.</p>"
                        + "<div style='background:#fef2f2;border-left:4px solid #dc2626;padding:12px;margin:12px 0;color:#7f1d1d;'>"
                        + "<strong>Reason:</strong> " + esc(visibleReason, "") + "</div>"
                        + (reasons.length() > 0 ? "<p><strong>Item Details:</strong></p><ul>" + reasons + "</ul>" : "")
                        + "<p><strong>Appeal Deadline:</strong> " + esc(deadlineStr, "") + "</p>"
                        + "<p>You can view the details and submit an appeal (with supporting evidence, if any) within the specified period via the link below:</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>View Refund Request &amp; Submit Appeal</a></p>"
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
        String subject = "BOX Cinema - Refund Payout Rejected (#" + req.getRequestCode() + ")";
        String deadlineStr = appealDeadlineAt != null ? appealDeadlineAt.format(DT_FMT) + " (Vietnam time)" : "within the specified period";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Refund Payout Rejected",
                "#dc2626",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> was rejected during payout approval.</p>"
                        + "<div style='background:#fef2f2;border-left:4px solid #dc2626;padding:12px;margin:12px 0;color:#7f1d1d;'>"
                        + "<strong>Reason:</strong> " + esc(reason, "Did not pass payout verification requirements.") + "</div>"
                        + "<p><strong>Appeal Deadline:</strong> " + esc(deadlineStr, "") + "</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>View Refund Request &amp; Submit Appeal</a></p>"
        );
        saveOutbox(req, "REFUND_PAYOUT_REJECTED", subject, body, dedupKey);
    }

    public void enqueueAppealSubmittedEmail(RefundRequest req, RefundAppeal appeal) {
        String dedupKey = "APPEAL_SUBMITTED:" + appeal.getId();
        String subject = "BOX Cinema - Appeal Received " + appeal.getAppealCode() + " (#" + req.getRequestCode() + ")";
        String submittedTime = appeal.getSubmittedAt() != null ? appeal.getSubmittedAt().format(DT_FMT) : "";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Refund Appeal Received",
                "#d97706",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>We have received your appeal <strong>" + esc(appeal.getAppealCode(), "") + "</strong> for refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong>.</p>"
                        + "<ul>"
                        + "<li><strong>Appeal Status:</strong> Submitted (APPEAL_SUBMITTED)</li>"
                        + "<li><strong>Submitted At:</strong> " + esc(submittedTime, "") + "</li>"
                        + "<li><strong>Appeal Reason:</strong> " + esc(appeal.getAppealReason(), "") + "</li>"
                        + "</ul>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#d97706;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Track Appeal Status</a></p>"
        );
        saveOutbox(req, "APPEAL_SUBMITTED", subject, body, dedupKey);
    }

    public void enqueueAppealUnderReviewEmail(RefundRequest req, RefundAppeal appeal) {
        String dedupKey = "APPEAL_UNDER_REVIEW:" + appeal.getId();
        String subject = "BOX Cinema - Appeal " + appeal.getAppealCode() + " Under Review (#" + req.getRequestCode() + ")";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Appeal Under Review",
                "#2563eb",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your appeal <strong>" + esc(appeal.getAppealCode(), "") + "</strong> for refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> is now <strong>Under Review (APPEAL_UNDER_REVIEW)</strong>.</p>"
                        + "<p>Our Manager/Admin team is re-evaluating your case and will notify you as soon as a decision is made.</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#2563eb;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>View Request Details</a></p>"
        );
        saveOutbox(req, "APPEAL_UNDER_REVIEW", subject, body, dedupKey);
    }

    public void enqueueAppealAcceptedEmail(RefundRequest req, RefundAppeal appeal, String customerVisibleDecision) {
        String dedupKey = "APPEAL_ACCEPTED:" + appeal.getId();
        String subject = "BOX Cinema - Appeal " + appeal.getAppealCode() + " Accepted (#" + req.getRequestCode() + ")";
        String decisionTime = appeal.getReviewedAt() != null ? appeal.getReviewedAt().format(DT_FMT) : "";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Appeal Accepted",
                "#059669",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your appeal <strong>" + esc(appeal.getAppealCode(), "") + "</strong> for refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has been <strong>ACCEPTED (APPEAL_ACCEPTED)</strong>.</p>"
                        + "<div style='background:#ecfdf5;border-left:4px solid #059669;padding:12px;margin:12px 0;color:#065f46;'>"
                        + "<strong>Decision Explanation:</strong> " + esc(customerVisibleDecision, "") + "</div>"
                        + "<p><strong>Decision Time:</strong> " + esc(decisionTime, "") + "</p>"
                        + "<p>Your original refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has been reopened to <strong>Under Review (UNDER_REVIEW)</strong> for re-evaluation under our standard approval process. No payout has been automatically disbursed at this stage.</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#059669;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>View Refund Request Details</a></p>"
        );
        saveOutbox(req, "APPEAL_ACCEPTED", subject, body, dedupKey);
    }

    public void enqueueAppealRejectedEmail(RefundRequest req, RefundAppeal appeal, String customerVisibleDecision) {
        String dedupKey = "APPEAL_REJECTED:" + appeal.getId();
        String subject = "BOX Cinema - Appeal Outcome " + appeal.getAppealCode() + " (#" + req.getRequestCode() + ")";
        String decisionTime = appeal.getReviewedAt() != null ? appeal.getReviewedAt().format(DT_FMT) : "";
        String detailUrl = buildAbsoluteUrl(UserNotificationService.buildCustomerRefundUrl(req));
        String body = wrapCard(
                "Appeal Rejected",
                "#dc2626",
                "<p>Dear " + esc(req.getCustomerName(), "Valued Customer") + ",</p>"
                        + "<p>Your appeal <strong>" + esc(appeal.getAppealCode(), "") + "</strong> for refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has been <strong>REJECTED (APPEAL_REJECTED)</strong>.</p>"
                        + "<div style='background:#fef2f2;border-left:4px solid #dc2626;padding:12px;margin:12px 0;color:#7f1d1d;'>"
                        + "<strong>Reason:</strong> " + esc(customerVisibleDecision, "") + "</div>"
                        + "<p><strong>Decision Time:</strong> " + esc(decisionTime, "") + "</p>"
                        + "<p>The original rejection decision for refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> remains unchanged.</p>"
                        + "<p><a href='" + esc(detailUrl, "") + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>View Request Details</a></p>"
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
        String subject = "BOX Cinema - Refund Request #" + req.getRequestCode() + " Reopened (UNDER_REVIEW)";
        String body = wrapCard(
                "Refund Request Reopened After Appeal",
                "#2563eb",
                "<p>Hello " + esc(reviewer.getFullName(), reviewer.getRole()) + ",</p>"
                        + "<p>Appeal <strong>" + esc(appeal.getAppealCode(), "") + "</strong> has been accepted. "
                        + "Refund request <strong>#" + esc(req.getRequestCode(), "") + "</strong> has returned to <strong>UNDER_REVIEW</strong> status.</p>"
                        + "<p>Please review and proceed with the standard verification and approval process.</p>"
                        + "<p><a href='" + esc(url, "") + "' style='display:inline-block;background:#2563eb;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>Open Refund Management</a></p>"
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

        String subject = "[BOX CINEMA] SHOWTIME CANCELLATION NOTICE – TICKET & CONCESSIONS REFUND GUIDE";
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
            fnbHtml.append("<p><strong>Concessions / Combos Eligible for Refund with This Order:</strong></p><ul>");
            for (BookingFoodItem f : eligibleFnbItems) {
                fnbHtml.append("<li>").append(esc(f.getProductNameSnapshot(), "F&B"))
                        .append(" (Qty: ").append(f.getQuantity()).append(")</li>");
            }
            fnbHtml.append("</ul>");
        }
        if (excludedDeliveredFnbItems != null && !excludedDeliveredFnbItems.isEmpty()) {
            fnbHtml.append("<p style='color:#64748b;font-size:13px;'><strong>Note on Delivered F&amp;B:</strong> ");
            fnbHtml.append("Items that were successfully delivered before the showtime cancellation are not included in automatic refunds (");
            for (int i = 0; i < excludedDeliveredFnbItems.size(); i++) {
                if (i > 0) fnbHtml.append(", ");
                fnbHtml.append(esc(excludedDeliveredFnbItems.get(i).getProductNameSnapshot(), "F&B"));
            }
            fnbHtml.append("). If you need further assistance, please contact the Cinema Manager for individual review.</p>");
        }

        String explanation = incident.getCustomerFacingExplanation() != null && !incident.getCustomerFacingExplanation().isBlank()
                ? incident.getCustomerFacingExplanation()
                : incident.getDescription();
        long totalCash = (ticketCashVnd != null ? ticketCashVnd.longValue() : 0L)
                + (fnbCashVnd != null ? fnbCashVnd.longValue() : 0L);
        String refundCaseLine = linkedRefundOrNull != null
                ? "<p><strong>Auto-Generated Refund Case Code:</strong> <code>#" + esc(linkedRefundOrNull.getRequestCode(), "") + "</code></p>"
                : "<p><strong>Auto-Generated Refund Case:</strong> Currently being created by the cinema and linked to your booking code.</p>";
        String detailPath = linkedRefundOrNull != null
                ? UserNotificationService.buildCustomerRefundUrl(linkedRefundOrNull)
                : "/my-refunds";
        String actionUrl = buildAbsoluteUrl(detailPath);
        String bankNotice = hasBankDetails
                ? "<p>Your payout bank account details are already on file and securely stored. Our cinema team will verify and process your refund via PayOS as soon as possible.</p>"
                : "<p style='background:#fef3c7;border:1px solid #f59e0b;padding:10px;border-radius:8px;color:#92400e;'>"
                + "<strong>Next Step:</strong> You do not need to submit a new refund request. Please open the link below to add or confirm your payout bank account.</p>";

        String body = wrapCard(
                "Showtime Cancellation Notice & Refund Guide",
                "#dc2626",
                "<p>Dear <strong>" + esc(customerName, "Valued Customer") + "</strong>,</p>"
                        + "<p>BOX Cinema sincerely apologizes that the following showtime could not proceed as scheduled due to a technical/operational incident at the cinema:</p>"
                        + "<div style='background:#f8fafc;border-left:4px solid #dc2626;padding:12px 14px;border-radius:6px;margin:12px 0;'>"
                        + "<div><strong>Cinema:</strong> " + esc(cinemaName, "") + (roomName.isBlank() ? "" : " &bull; Room " + esc(roomName, "")) + "</div>"
                        + "<div><strong>Movie:</strong> " + esc(movieTitle, "") + "</div>"
                        + "<div><strong>Scheduled Showtime:</strong> " + esc(showtimeStr, "") + "</div>"
                        + "<div><strong>Your Booking Code:</strong> <strong>" + esc(booking.getBookingCode(), "") + "</strong></div>"
                        + (seatLabels.isEmpty() ? "" : "<div><strong>Affected Ticket Codes:</strong> " + esc(seatLabels.toString(), "") + "</div>")
                        + "<div><strong>Reason from Cinema:</strong> " + esc(explanation, "Unforeseen technical or operational incident at the cinema.") + "</div>"
                        + "</div>"
                        + refundCaseLine
                        + fnbHtml
                        + "<p><strong>Estimated Refund Details for Booking " + esc(booking.getBookingCode(), "") + ":</strong></p>"
                        + "<ul>"
                        + "<li>Net Ticket Refund: <strong>" + formatVnd(ticketCashVnd) + "</strong></li>"
                        + "<li>Eligible Concessions / Combo Refund: <strong>" + formatVnd(fnbCashVnd) + "</strong> (" + esc(fnbCaseSummary, "N/A") + ")</li>"
                        + "<li>Estimated Total Bank Transfer Refund: <strong>" + formatVnd(BigDecimal.valueOf(totalCash)) + "</strong></li>"
                        + (voucherVnd != null && voucherVnd.compareTo(BigDecimal.ZERO) > 0
                            ? "<li>Estimated Voucher Benefit Restoration (a new single-use code will be issued after the cash refund completes): <strong>"
                              + formatVnd(voucherVnd) + "</strong></li>"
                            : "")
                        + "</ul>"
                        + bankNotice
                        + "<p style='margin-top:14px;'><a href='" + esc(actionUrl, "#")
                        + "' style='display:inline-block;background:#dc2626;color:#ffffff;padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;'>View Refund Details / Confirm Bank Account</a></p>"
                        + "<p style='font-size:12px;color:#64748b;'>If you have any questions, please contact our hotline at 1900 6868 or support@boxcinema.vn.</p>"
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
