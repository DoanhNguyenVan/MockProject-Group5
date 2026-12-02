package com.boxcinema.common.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "manager_handovers")
public class ManagerHandover {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "handover_code", nullable = false, unique = true, length = 50)
    private String handoverCode;

    @Column(name = "cinema_id", nullable = false)
    private Long cinemaId;

    @Column(name = "outgoing_manager_id")
    private Long outgoingManagerId;

    @Column(name = "incoming_manager_id")
    private Long incomingManagerId;

    @Column(name = "incoming_admin_id")
    private Long incomingAdminId;

    @Column(name = "handover_type", nullable = false, length = 40)
    private String handoverType;

    @Column(name = "effective_at", nullable = false)
    private LocalDateTime effectiveAt = LocalDateTime.now();

    @Column(name = "performed_by_admin_id", nullable = false)
    private Long performedByAdminId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "pending_refunds_count", nullable = false)
    private int pendingRefundsCount = 0;

    @Column(name = "under_verification_count", nullable = false)
    private int underVerificationCount = 0;

    @Column(name = "waiting_info_count", nullable = false)
    private int waitingInfoCount = 0;

    @Column(name = "awaiting_payout_count", nullable = false)
    private int awaitingPayoutCount = 0;

    @Column(name = "pending_appeals_count", nullable = false)
    private int pendingAppealsCount = 0;

    @Column(name = "active_incidents_count", nullable = false)
    private int activeIncidentsCount = 0;

    @Column(name = "processing_payouts_count", nullable = false)
    private int processingPayoutsCount = 0;

    @Column(name = "unknown_payouts_count", nullable = false)
    private int unknownPayoutsCount = 0;

    @Column(name = "failed_payouts_count", nullable = false)
    private int failedPayoutsCount = 0;

    @Column(name = "snapshot_json", columnDefinition = "LONGTEXT")
    private String snapshotJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.effectiveAt == null) this.effectiveAt = now;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getHandoverCode() { return handoverCode; }
    public void setHandoverCode(String handoverCode) { this.handoverCode = handoverCode; }

    public Long getCinemaId() { return cinemaId; }
    public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }

    public Long getOutgoingManagerId() { return outgoingManagerId; }
    public void setOutgoingManagerId(Long outgoingManagerId) { this.outgoingManagerId = outgoingManagerId; }

    public Long getIncomingManagerId() { return incomingManagerId; }
    public void setIncomingManagerId(Long incomingManagerId) { this.incomingManagerId = incomingManagerId; }

    public Long getIncomingAdminId() { return incomingAdminId; }
    public void setIncomingAdminId(Long incomingAdminId) { this.incomingAdminId = incomingAdminId; }

    public String getHandoverType() { return handoverType; }
    public void setHandoverType(String handoverType) { this.handoverType = handoverType; }

    public LocalDateTime getEffectiveAt() { return effectiveAt; }
    public void setEffectiveAt(LocalDateTime effectiveAt) { this.effectiveAt = effectiveAt; }

    public Long getPerformedByAdminId() { return performedByAdminId; }
    public void setPerformedByAdminId(Long performedByAdminId) { this.performedByAdminId = performedByAdminId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public int getPendingRefundsCount() { return pendingRefundsCount; }
    public void setPendingRefundsCount(int pendingRefundsCount) { this.pendingRefundsCount = pendingRefundsCount; }

    public int getUnderVerificationCount() { return underVerificationCount; }
    public void setUnderVerificationCount(int underVerificationCount) { this.underVerificationCount = underVerificationCount; }

    public int getWaitingInfoCount() { return waitingInfoCount; }
    public void setWaitingInfoCount(int waitingInfoCount) { this.waitingInfoCount = waitingInfoCount; }

    public int getAwaitingPayoutCount() { return awaitingPayoutCount; }
    public void setAwaitingPayoutCount(int awaitingPayoutCount) { this.awaitingPayoutCount = awaitingPayoutCount; }

    public int getPendingAppealsCount() { return pendingAppealsCount; }
    public void setPendingAppealsCount(int pendingAppealsCount) { this.pendingAppealsCount = pendingAppealsCount; }

    public int getActiveIncidentsCount() { return activeIncidentsCount; }
    public void setActiveIncidentsCount(int activeIncidentsCount) { this.activeIncidentsCount = activeIncidentsCount; }

    public int getProcessingPayoutsCount() { return processingPayoutsCount; }
    public void setProcessingPayoutsCount(int processingPayoutsCount) { this.processingPayoutsCount = processingPayoutsCount; }

    public int getUnknownPayoutsCount() { return unknownPayoutsCount; }
    public void setUnknownPayoutsCount(int unknownPayoutsCount) { this.unknownPayoutsCount = unknownPayoutsCount; }

    public int getFailedPayoutsCount() { return failedPayoutsCount; }
    public void setFailedPayoutsCount(int failedPayoutsCount) { this.failedPayoutsCount = failedPayoutsCount; }

    public String getSnapshotJson() { return snapshotJson; }
    public void setSnapshotJson(String snapshotJson) { this.snapshotJson = snapshotJson; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
