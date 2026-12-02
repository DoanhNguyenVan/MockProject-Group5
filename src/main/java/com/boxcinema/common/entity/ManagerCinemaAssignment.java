package com.boxcinema.common.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "manager_cinema_assignments")
public class ManagerCinemaAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "manager_user_id", nullable = false)
    private Long managerUserId;

    @Column(name = "cinema_id", nullable = false)
    private Long cinemaId;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "active_pair_lock", length = 80, unique = true)
    private String activePairLock;

    @Column(name = "effective_start_at", nullable = false)
    private LocalDateTime effectiveStartAt = LocalDateTime.now();

    @Column(name = "effective_end_at")
    private LocalDateTime effectiveEndAt;

    @Column(name = "assigned_by_admin_id")
    private Long assignedByAdminId;

    @Column(name = "ended_by_admin_id")
    private Long endedByAdminId;

    @Column(name = "assignment_reason", columnDefinition = "TEXT")
    private String assignmentReason;

    @Column(name = "end_reason", columnDefinition = "TEXT")
    private String endReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
        if (this.effectiveStartAt == null) this.effectiveStartAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getManagerUserId() { return managerUserId; }
    public void setManagerUserId(Long managerUserId) { this.managerUserId = managerUserId; }

    public Long getCinemaId() { return cinemaId; }
    public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getActivePairLock() { return activePairLock; }
    public void setActivePairLock(String activePairLock) { this.activePairLock = activePairLock; }

    public LocalDateTime getEffectiveStartAt() { return effectiveStartAt; }
    public void setEffectiveStartAt(LocalDateTime effectiveStartAt) { this.effectiveStartAt = effectiveStartAt; }

    public LocalDateTime getEffectiveEndAt() { return effectiveEndAt; }
    public void setEffectiveEndAt(LocalDateTime effectiveEndAt) { this.effectiveEndAt = effectiveEndAt; }

    public Long getAssignedByAdminId() { return assignedByAdminId; }
    public void setAssignedByAdminId(Long assignedByAdminId) { this.assignedByAdminId = assignedByAdminId; }

    public Long getEndedByAdminId() { return endedByAdminId; }
    public void setEndedByAdminId(Long endedByAdminId) { this.endedByAdminId = endedByAdminId; }

    public String getAssignmentReason() { return assignmentReason; }
    public void setAssignmentReason(String assignmentReason) { this.assignmentReason = assignmentReason; }

    public String getEndReason() { return endReason; }
    public void setEndReason(String endReason) { this.endReason = endReason; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
