package com.boxcinema.refund.service;

import com.boxcinema.common.entity.Booking;
import com.boxcinema.common.entity.PayOsPayoutTransaction;
import com.boxcinema.common.entity.Payment;
import com.boxcinema.common.entity.RefundRequest;
import com.boxcinema.common.entity.RefundRequestItem;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.repository.PayOsPayoutTransactionRepository;
import com.boxcinema.common.repository.PaymentRepository;
import com.boxcinema.common.repository.RefundRequestItemRepository;
import com.boxcinema.common.repository.RefundRequestRepository;
import com.boxcinema.common.service.BankDataEncryptionService;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Centralized 13-point screening & validation gate determining whether a RefundRequest
 * is eligible to enter or be dispatched from the Admin Payout Approval queue.
 */
@Service
public class PayoutEligibilityService {

    public static final Set<String> PAYOUT_ELIGIBLE_BOOKING_STATUSES = Set.of(
            "CONFIRMED", "PAID", "PAID_SEAT_CONFLICT", "PARTIALLY_REFUNDED", "PAYMENT_RECONCILED_FOR_REFUND"
    );
    public static final Set<String> TERMINAL_REJECT_CANCEL_STATUSES = Set.of("REJECTED", "PAYOUT_REJECTED", "CANCELLED", "INELIGIBLE");
    public static final Set<String> BUSINESS_APPROVED_STATUSES = Set.of("AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED", "PAYOUT_FAILED", "APPROVED", "PARTIALLY_APPROVED");

    private final PaymentRepository paymentRepository;
    private final RefundRequestItemRepository itemRepository;
    private final PayOsPayoutTransactionRepository payoutRepository;
    private final BankDataEncryptionService bankEncryptionService;
    private final RefundRequestRepository refundRequestRepository;

    public PayoutEligibilityService(
            PaymentRepository paymentRepository,
            RefundRequestItemRepository itemRepository,
            PayOsPayoutTransactionRepository payoutRepository,
            BankDataEncryptionService bankEncryptionService) {
        this(paymentRepository, itemRepository, payoutRepository, bankEncryptionService, null);
    }

    @Autowired
    public PayoutEligibilityService(
            PaymentRepository paymentRepository,
            RefundRequestItemRepository itemRepository,
            PayOsPayoutTransactionRepository payoutRepository,
            BankDataEncryptionService bankEncryptionService,
            @Autowired(required = false) RefundRequestRepository refundRequestRepository) {
        this.paymentRepository = paymentRepository;
        this.itemRepository = itemRepository;
        this.payoutRepository = payoutRepository;
        this.bankEncryptionService = bankEncryptionService;
        this.refundRequestRepository = refundRequestRepository;
    }

    public record EvaluationResult(boolean eligible, List<String> reasons, String primaryErrorCode, long amountVnd) {}

    public EvaluationResult evaluateForBusinessApproval(RefundRequest req, Booking booking, BigDecimal approvedCashTotal, User reviewer) {
        List<String> reasons = new ArrayList<>();
        String errorCode = null;

        if (req == null || isBlank(req.getRequestCode())) {
            reasons.add("Refund request does not exist or is missing a request code.");
            errorCode = "REFUND_NOT_FOUND";
        }
        if (booking == null) {
            reasons.add("Request is not linked to a valid order.");
            if (errorCode == null) errorCode = "BOOKING_NOT_FOUND";
        } else {
            String bStatus = upper(booking.getBookingStatus());
            if (!PAYOUT_ELIGIBLE_BOOKING_STATUSES.contains(bStatus)) {
                reasons.add("Order status (" + bStatus + ") is not eligible for refund.");
                if (errorCode == null) errorCode = "ORDER_NOT_PAID";
            }
            if (booking.isSnapshotReviewRequired()) {
                reasons.add("Order is flagged for accounting snapshot review.");
                if (errorCode == null) errorCode = "SNAPSHOT_REVIEW_REQUIRED";
            }
        }

        if (req != null) {
            if (req.isDeadlineExceeded() && req.getDeadlineExceptionBy() == null) {
                reasons.add("Refund request has passed the deadline without an Admin-approved exception.");
                if (errorCode == null) errorCode = "REFUND_DEADLINE_EXCEEDED";
            }
            if (isBlank(req.getPurchaseEmail()) || isBlank(resolveRecipientHolderName(req, booking))) {
                reasons.add("Missing customer / recipient information.");
                if (errorCode == null) errorCode = "CUSTOMER_INFO_MISSING";
            }
            if (isBlank(req.getReasonCategory()) || isBlank(req.getDescription())) {
                reasons.add("Missing a clear refund reason.");
                if (errorCode == null) errorCode = "REASON_REQUIRED";
            }
        }

        long cashVnd = approvedCashTotal != null ? PurchaseSnapshotService.toVndLong(approvedCashTotal) : 0L;
        if (cashVnd <= 0) {
            reasons.add("Refund amount must be greater than 0 VND.");
            if (errorCode == null) errorCode = "INVALID_PAYOUT_AMOUNT";
        }

        Optional<Payment> paidOpt = booking != null
                ? paymentRepository.findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(booking.getBookingId(), "PAID")
                : Optional.empty();
        if (booking != null && (paidOpt.isEmpty() || paidOpt.get().getAmount() == null
                || PurchaseSnapshotService.toVndLong(paidOpt.get().getAmount()) <= 0)) {
            reasons.add("Order does not have a valid PAID payment transaction.");
            if (errorCode == null) errorCode = "NO_PAID_PAYMENT";
        } else if (booking != null && cashVnd > 0) {
            long effectiveCap = computeEffectivePaidCap(booking, paidOpt.orElse(null));
            long committedOrInFlight = computeCommittedOrApprovedAmountExcluding(
                    booking.getBookingId(), req != null ? req.getId() : null);
            if (committedOrInFlight + cashVnd > effectiveCap) {
                reasons.add("Total payout amount exceeds the net amount paid by the customer.");
                if (errorCode == null) errorCode = "PAYOUT_CAP_EXCEEDED";
            }
        }

        if (reviewer == null || reviewer.getUserId() == null) {
            reasons.add("No responsible verifier / business approver recorded.");
            if (errorCode == null) errorCode = "VERIFIER_REQUIRED";
        } else {
            if (req != null && req.getCustomerUser() != null
                    && reviewer.getUserId().equals(req.getCustomerUser().getUserId())) {
                reasons.add("Verifier cannot self-approve their own refund request.");
                if (errorCode == null) errorCode = "SELF_APPROVAL_FORBIDDEN";
            }
            if (!isAuthorizedBusinessApprover(req, reviewer)) {
                reasons.add("Business approver does not have sufficient authority for this branch.");
                if (errorCode == null) errorCode = "BRANCH_ACCESS_DENIED";
            }
        }

        if (req != null) {
            validateBankDetails(req, reasons);
            if (errorCode == null && !reasons.isEmpty()) {
                errorCode = "INVALID_BANK_INFO";
            }
        }

        return new EvaluationResult(reasons.isEmpty(), reasons, errorCode, Math.max(0L, cashVnd));
    }

    public EvaluationResult evaluate(RefundRequest req, boolean requireAwaitingQueueStatus) {
        return evaluate(req, requireAwaitingQueueStatus, null);
    }

    public EvaluationResult evaluate(RefundRequest req, boolean requireAwaitingQueueStatus, Long candidatePayoutAdminId) {
        List<String> reasons = new ArrayList<>();
        String errorCode = null;

        if (req == null || req.getId() == null || isBlank(req.getRequestCode())) {
            return new EvaluationResult(false, List.of("Refund request not found."), "REFUND_NOT_FOUND", 0L);
        }

        Booking booking = req.getBooking();
        if (booking == null) {
            reasons.add("Missing linked order information.");
            errorCode = "BOOKING_NOT_FOUND";
        } else {
            String bStatus = upper(booking.getBookingStatus());
            if (!PAYOUT_ELIGIBLE_BOOKING_STATUSES.contains(bStatus)) {
                reasons.add("Order has not been validly paid (" + bStatus + ").");
                if (errorCode == null) errorCode = "ORDER_NOT_PAID";
            }
            if (booking.isSnapshotReviewRequired()) {
                reasons.add("Order requires accounting snapshot review before payout.");
                if (errorCode == null) errorCode = "SNAPSHOT_REVIEW_REQUIRED";
            }
        }

        if (isBlank(req.getPurchaseEmail()) || isBlank(resolveRecipientHolderName(req, booking))) {
            reasons.add("Missing customer or recipient name.");
            if (errorCode == null) errorCode = "CUSTOMER_INFO_MISSING";
        }

        if (isBlank(req.getReasonCategory()) || isBlank(req.getDescription())) {
            reasons.add("Missing a clear refund reason.");
            if (errorCode == null) errorCode = "REASON_REQUIRED";
        }

        if (req.isDeadlineExceeded() && req.getDeadlineExceptionBy() == null) {
            reasons.add("Refund request has passed the deadline without an Admin-approved exception.");
            if (errorCode == null) errorCode = "REFUND_DEADLINE_EXCEEDED";
        }

        String reqStatus = upper(req.getRequestStatus());
        String pStatus = upper(req.getPayoutStatus());

        if (TERMINAL_REJECT_CANCEL_STATUSES.contains(reqStatus) || "REJECTED".equals(pStatus) || "CANCELLED".equals(pStatus)) {
            reasons.add("Request was rejected, cancelled, or marked ineligible (" + reqStatus + ").");
            if (errorCode == null) errorCode = "REFUND_TERMINAL_STATE";
        }

        if ("SUCCEEDED".equals(pStatus) || "COMPLETED".equals(reqStatus) || "PAYOUT_SUCCEEDED".equals(reqStatus)) {
            reasons.add("Request has already been paid out / completed previously.");
            if (errorCode == null) errorCode = "ALREADY_REFUNDED";
        }

        if (Set.of("PENDING", "PROCESSING").contains(pStatus) || payoutRepository.findByActiveRequestLock(req.getId()).isPresent()) {
            reasons.add("An active or locked PayOS Payout transaction already exists for this request.");
            if (errorCode == null) errorCode = "PAYOUT_IN_PROGRESS";
        }

        List<PayOsPayoutTransaction> historyTx = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(req.getId());
        if (historyTx.stream().anyMatch(tx -> "SUCCEEDED".equalsIgnoreCase(tx.getStatus()))) {
            if (!reasons.contains("Request has already been paid out / completed previously.")) {
                reasons.add("Transaction history already contains a SUCCEEDED payout.");
            }
            if (errorCode == null) errorCode = "ALREADY_REFUNDED";
        }

        User reviewer = req.getReviewedBy();
        if (reviewer == null || req.getReviewedAt() == null) {
            reasons.add("Request has not completed verification with a responsible verifier.");
            if (errorCode == null) errorCode = "VERIFICATION_INCOMPLETE";
        } else {
            if (req.getCustomerUser() != null && reviewer.getUserId() != null
                    && reviewer.getUserId().equals(req.getCustomerUser().getUserId())) {
                reasons.add("Stage 1 verifier cannot be the same customer who submitted the refund request.");
                if (errorCode == null) errorCode = "SELF_APPROVAL_FORBIDDEN";
            }
            if (!isAuthorizedBusinessApprover(req, reviewer)) {
                reasons.add("Business approver is not valid for this branch.");
                if (errorCode == null) errorCode = "UNAUTHORIZED_VERIFIER";
            }
        }

        if (candidatePayoutAdminId != null) {
            if (req.getCustomerUser() != null && candidatePayoutAdminId.equals(req.getCustomerUser().getUserId())) {
                reasons.add("Administrator cannot self-approve payout for their own refund request.");
                if (errorCode == null) errorCode = "SELF_APPROVAL_FORBIDDEN";
            }
        }

        List<RefundRequestItem> items = itemRepository.findByRefundRequest_IdOrderByIdAsc(req.getId());
        boolean hasApprovedItem = items.stream().anyMatch(i -> "APPROVED".equalsIgnoreCase(i.getItemStatus()));
        if (!hasApprovedItem) {
            reasons.add("No items have been approved during business review.");
            if (errorCode == null) errorCode = "BUSINESS_APPROVAL_REQUIRED";
        }

        if (requireAwaitingQueueStatus && (!"AWAITING_PAYOUT_APPROVAL".equals(reqStatus) || !"AWAITING_APPROVAL".equals(pStatus))) {
            reasons.add("Request is not awaiting payout approval (" + reqStatus + " / " + pStatus + ").");
            if (errorCode == null) errorCode = "NOT_AWAITING_PAYOUT_APPROVAL";
        } else if (!requireAwaitingQueueStatus && !BUSINESS_APPROVED_STATUSES.contains(reqStatus)) {
            reasons.add("Request has not received business approval (" + reqStatus + ").");
            if (errorCode == null) errorCode = "BUSINESS_APPROVAL_REQUIRED";
        }

        long amountVnd = req.getApprovedCashTotal() != null
                ? PurchaseSnapshotService.toVndLong(req.getApprovedCashTotal())
                : 0L;
        if (amountVnd <= 0) {
            reasons.add("Refund amount is invalid (<= 0 VND).");
            if (errorCode == null) errorCode = "INVALID_PAYOUT_AMOUNT";
        }

        Optional<Payment> paidOpt = booking != null
                ? paymentRepository.findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(booking.getBookingId(), "PAID")
                : Optional.empty();
        if (booking != null && (paidOpt.isEmpty() || paidOpt.get().getAmount() == null
                || PurchaseSnapshotService.toVndLong(paidOpt.get().getAmount()) <= 0)) {
            reasons.add("No valid PAID payment transaction found.");
            if (errorCode == null) errorCode = "NO_PAID_PAYMENT";
        } else if (booking != null && amountVnd > 0) {
            long effectiveCap = computeEffectivePaidCap(booking, paidOpt.orElse(null));
            long committedOrInFlight = computeCommittedOrApprovedAmountExcluding(booking.getBookingId(), req.getId());
            if (committedOrInFlight + amountVnd > effectiveCap) {
                reasons.add("Refund amount exceeds the net paid amount for this order.");
                if (errorCode == null) errorCode = "PAYOUT_CAP_EXCEEDED";
            }
        }

        int bankSizeBefore = reasons.size();
        validateBankDetails(req, reasons);
        if (reasons.size() > bankSizeBefore && errorCode == null) {
            errorCode = "INVALID_BANK_INFO";
        }

        return new EvaluationResult(reasons.isEmpty(), reasons, errorCode, Math.max(0L, amountVnd));
    }

    public record BookingFinancialSummary(
            long originalSettledAmountVnd,
            long previouslyRefundedCashVnd,
            long activeReservationsExcludingCurrentVnd,
            long currentRequestReservationVnd,
            long currentRequestSettledVnd,
            long remainingRefundableBeforeCurrentVnd,
            long remainingRefundableAfterCurrentVnd
    ) {}

    public BookingFinancialSummary computeBookingFinancialSummary(Booking booking, Payment paidPayment, RefundRequest currentReq) {
        if (booking == null) {
            return new BookingFinancialSummary(0L, 0L, 0L, 0L, 0L, 0L, 0L);
        }
        long settledCap = computeEffectivePaidCap(booking, paidPayment);
        Long bookingId = booking.getBookingId();
        Long excludeId = currentReq != null ? currentReq.getId() : null;

        long prevSucceeded = payoutRepository.sumSucceededAmountByBookingIdExcludingRequest(bookingId, excludeId);
        long otherInFlightTx = payoutRepository.sumInFlightAmountByBookingIdExcludingRequest(bookingId, excludeId);
        long otherReservedRequests = 0L;
        if (refundRequestRepository != null) {
            for (RefundRequest sib : refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bookingId)) {
                if (excludeId != null && excludeId.equals(sib.getId())) {
                    continue;
                }
                String sibStatus = upper(sib.getRequestStatus());
                boolean isReservedStatus = "PAYOUT_APPROVED".equals(sibStatus)
                        || "AWAITING_PAYOUT_APPROVAL".equals(sibStatus)
                        || "PAYOUT_PROCESSING".equals(sibStatus);
                if (isReservedStatus && sib.getApprovedCashTotal() != null) {
                    List<PayOsPayoutTransaction> sibTxs = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(sib.getId());
                    boolean alreadyCountedInTx = sibTxs.stream()
                            .anyMatch(tx -> Set.of("PENDING", "PROCESSING", "SUCCEEDED").contains(upper(tx.getStatus())));
                    if (!alreadyCountedInTx) {
                        otherReservedRequests += PurchaseSnapshotService.toVndLong(sib.getApprovedCashTotal());
                    }
                }
            }
        }
        long activeExcludingCurrent = otherInFlightTx + otherReservedRequests;

        long currentSettled = 0L;
        long currentReservation = 0L;
        if (currentReq != null && currentReq.getId() != null) {
            List<PayOsPayoutTransaction> currentTxs = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(currentReq.getId());
            long succeededSum = currentTxs.stream()
                    .filter(tx -> "SUCCEEDED".equalsIgnoreCase(tx.getStatus()) && tx.getAmount() != null)
                    .mapToLong(PayOsPayoutTransaction::getAmount)
                    .sum();
            long inFlightSum = currentTxs.stream()
                    .filter(tx -> Set.of("PENDING", "PROCESSING").contains(upper(tx.getStatus())) && tx.getAmount() != null)
                    .mapToLong(PayOsPayoutTransaction::getAmount)
                    .sum();
            String curReqStatus = upper(currentReq.getRequestStatus());
            String curPayoutStatus = upper(currentReq.getPayoutStatus());
            if (succeededSum > 0L) {
                currentSettled = succeededSum;
            } else if ("COMPLETED".equals(curReqStatus) || "PAYOUT_SUCCEEDED".equals(curReqStatus) || "SUCCEEDED".equals(curPayoutStatus)) {
                currentSettled = currentReq.getApprovedCashTotal() != null
                        ? PurchaseSnapshotService.toVndLong(currentReq.getApprovedCashTotal())
                        : 0L;
            } else if (inFlightSum > 0L) {
                currentReservation = inFlightSum;
            } else if (Set.of("AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED", "PAYOUT_PROCESSING").contains(curReqStatus)
                    && !TERMINAL_REJECT_CANCEL_STATUSES.contains(curReqStatus)) {
                currentReservation = currentReq.getApprovedCashTotal() != null
                        ? PurchaseSnapshotService.toVndLong(currentReq.getApprovedCashTotal())
                        : 0L;
            }
        }

        long remBeforeCurrent = Math.max(0L, settledCap - prevSucceeded - activeExcludingCurrent);
        long remAfterCurrent = Math.max(0L, remBeforeCurrent - currentSettled - currentReservation);
        return new BookingFinancialSummary(
                settledCap,
                prevSucceeded,
                activeExcludingCurrent,
                currentReservation,
                currentSettled,
                remBeforeCurrent,
                remAfterCurrent
        );
    }

    public long computeCommittedOrApprovedAmountExcluding(Long bookingId, Long excludeRefundRequestId) {
        if (bookingId == null) return 0L;
        long sum = payoutRepository.sumSucceededAmountByBookingIdExcludingRequest(bookingId, excludeRefundRequestId)
                + payoutRepository.sumInFlightAmountByBookingIdExcludingRequest(bookingId, excludeRefundRequestId);
        if (refundRequestRepository != null) {
            for (RefundRequest sib : refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bookingId)) {
                if (excludeRefundRequestId != null && excludeRefundRequestId.equals(sib.getId())) {
                    continue;
                }
                if ("PAYOUT_APPROVED".equals(upper(sib.getRequestStatus()))
                        && payoutRepository.findByActiveRequestLock(sib.getId()).isEmpty()
                        && payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(sib.getId()).stream()
                                .noneMatch(tx -> "SUCCEEDED".equalsIgnoreCase(tx.getStatus()))) {
                    sum += sib.getApprovedCashTotal() != null
                            ? PurchaseSnapshotService.toVndLong(sib.getApprovedCashTotal())
                            : 0L;
                }
            }
        }
        return sum;
    }

    public static long computeEffectivePaidCap(Booking booking, Payment paidPayment) {
        if (booking == null) return 0L;
        long cap = Math.max(0L,
                PurchaseSnapshotService.toVndLong(booking.getTotalAmount())
                        - PurchaseSnapshotService.toVndLong(booking.getServiceFee()));
        if (paidPayment != null && paidPayment.getAmount() != null) {
            cap = Math.min(cap, PurchaseSnapshotService.toVndLong(paidPayment.getAmount()));
        }
        return cap;
    }

    public static String resolveDisplayStage(RefundRequest req, PayOsPayoutTransaction latestTx) {
        if (req == null) return "";
        String rs = upper(req.getRequestStatus());
        String ps = upper(req.getPayoutStatus());
        String ws = upper(req.getWorkflowStatus());
        if ("PAYOUT_BLOCKED".equals(ws) || "PAYOUT_BLOCKED".equals(rs) || "PAYOUT_BLOCKED".equals(ps)) {
            return "PAYOUT_BLOCKED";
        }
        if (latestTx != null) {
            String txStatus = upper(latestTx.getStatus());
            if ("SUCCEEDED".equals(txStatus)) return "SUCCEEDED";
            if ("FAILED".equals(txStatus)) return "FAILED";
            if ("PROCESSING".equals(txStatus)) {
                String txState = upper(latestTx.getTransactionState());
                return ("UNKNOWN_OUTCOME".equals(txState) || "MANUAL_RECONCILE_REQUIRED".equals(txState) || "UNKNOWN".equals(ws))
                        ? "UNKNOWN_OUTCOME"
                        : "PROCESSING";
            }
            if ("PENDING".equals(txStatus)) return "DISPATCHED";
        }
        if ("UNKNOWN".equals(ws)) return "UNKNOWN_OUTCOME";
        if ("PAYOUT_APPROVED".equals(rs) || "PENDING".equals(ps)) return "PAYOUT_APPROVED";
        if ("AWAITING_PAYOUT_APPROVAL".equals(rs) || "AWAITING_APPROVAL".equals(ps)) return "AWAITING_PAYOUT_APPROVAL";
        if ("PAYOUT_PROCESSING".equals(rs) || "PROCESSING".equals(ps)) return "PROCESSING";
        if ("PAYOUT_SUCCEEDED".equals(rs) || "COMPLETED".equals(rs) || "SUCCEEDED".equals(ps)) return "SUCCEEDED";
        if ("PAYOUT_FAILED".equals(rs) || "FAILED".equals(ps)) return "FAILED";
        if ("PAYOUT_REJECTED".equals(rs) || "REJECTED".equals(ps)) return "PAYOUT_REJECTED";
        return rs;
    }

    private void validateBankDetails(RefundRequest req, List<String> reasons) {
        if (isBlank(req.getToBin())) {
            reasons.add("Missing recipient bank BIN code.");
        } else {
            try {
                bankEncryptionService.validateAndResolveBankName(req.getToBin());
            } catch (IllegalArgumentException ex) {
                reasons.add(ex.getMessage());
            }
        }
        if (isBlank(req.getToAccountNumberEncrypted()) || isBlank(req.getToAccountNumberMasked())) {
            reasons.add("Missing recipient bank account number.");
        } else {
            try {
                String plain = bankEncryptionService.decryptAccountNumber(req.getToAccountNumberEncrypted());
                bankEncryptionService.validateAccountNumber(plain);
            } catch (RuntimeException ex) {
                reasons.add("Bank account number is invalid or could not be decrypted.");
            }
        }
        if (isBlank(resolveRecipientHolderName(req, req.getBooking()))) {
            reasons.add("Missing recipient / bank account holder name.");
        }
    }

    public static String resolveRecipientHolderName(RefundRequest req, Booking booking) {
        if (req != null && !isBlank(req.getAccountHolderName())) return req.getAccountHolderName().trim();
        if (req != null && !isBlank(req.getCustomerName())) return req.getCustomerName().trim();
        if (booking != null && !isBlank(booking.getGuestName())) return booking.getGuestName().trim();
        if (booking != null && booking.getUser() != null && !isBlank(booking.getUser().getFullName())) {
            return booking.getUser().getFullName().trim();
        }
        if (req != null && req.getCustomerUser() != null && !isBlank(req.getCustomerUser().getFullName())) {
            return req.getCustomerUser().getFullName().trim();
        }
        return null;
    }

    private boolean isAuthorizedBusinessApprover(RefundRequest req, User reviewer) {
        if (reviewer == null || isBlank(reviewer.getRole())) return false;
        String role = upper(reviewer.getRole());
        if ("ADMIN".equals(role)) return true;
        if ("MANAGER".equals(role)) {
            Long rCinema = reviewer.getCinemaId();
            Long qCinema = (req != null && req.getCinema() != null) ? req.getCinema().getCinemaId() : null;
            return rCinema != null && rCinema.equals(qCinema);
        }
        return false;
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
