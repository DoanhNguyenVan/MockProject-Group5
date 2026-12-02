package com.boxcinema.common.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "refund_financial_ledger")
public class RefundFinancialLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entry_code", nullable = false, unique = true, length = 60)
    private String entryCode;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
    private String idempotencyKey;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "cinema_id")
    private Long cinemaId;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "refund_request_id")
    private Long refundRequestId;

    @Column(name = "fnb_case_id")
    private Long fnbCaseId;

    @Column(name = "payout_transaction_id")
    private Long payoutTransactionId;

    @Column(name = "voucher_recovery_id")
    private Long voucherRecoveryId;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "actor_role", length = 30)
    private String actorRole;

    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd = 0L;

    @Column(name = "voucher_value_vnd", nullable = false)
    private long voucherValueVnd = 0L;

    @Column(name = "fee_vnd", nullable = false)
    private long feeVnd = 0L;

    @Column(nullable = false, length = 10)
    private String currency = "VND";

    @Column(name = "details_json", columnDefinition = "LONGTEXT")
    private String detailsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    public void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEntryCode() { return entryCode; }
    public void setEntryCode(String entryCode) { this.entryCode = entryCode; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public Long getCinemaId() { return cinemaId; }
    public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public Long getRefundRequestId() { return refundRequestId; }
    public void setRefundRequestId(Long refundRequestId) { this.refundRequestId = refundRequestId; }

    public Long getFnbCaseId() { return fnbCaseId; }
    public void setFnbCaseId(Long fnbCaseId) { this.fnbCaseId = fnbCaseId; }

    public Long getPayoutTransactionId() { return payoutTransactionId; }
    public void setPayoutTransactionId(Long payoutTransactionId) { this.payoutTransactionId = payoutTransactionId; }

    public Long getVoucherRecoveryId() { return voucherRecoveryId; }
    public void setVoucherRecoveryId(Long voucherRecoveryId) { this.voucherRecoveryId = voucherRecoveryId; }

    public Long getActorUserId() { return actorUserId; }
    public void setActorUserId(Long actorUserId) { this.actorUserId = actorUserId; }

    public String getActorRole() { return actorRole; }
    public void setActorRole(String actorRole) { this.actorRole = actorRole; }

    public long getAmountVnd() { return amountVnd; }
    public void setAmountVnd(long amountVnd) { this.amountVnd = amountVnd; }

    public long getVoucherValueVnd() { return voucherValueVnd; }
    public void setVoucherValueVnd(long voucherValueVnd) { this.voucherValueVnd = voucherValueVnd; }

    public long getFeeVnd() { return feeVnd; }
    public void setFeeVnd(long feeVnd) { this.feeVnd = feeVnd; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getDetailsJson() { return detailsJson; }
    public void setDetailsJson(String detailsJson) { this.detailsJson = detailsJson; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
