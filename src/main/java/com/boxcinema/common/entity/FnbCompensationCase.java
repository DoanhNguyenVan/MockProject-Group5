package com.boxcinema.common.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fnb_compensation_cases")
public class FnbCompensationCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_code", nullable = false, unique = true, length = 50)
    private String caseCode;

    @Column(name = "cinema_id", nullable = false)
    private Long cinemaId;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "booking_food_item_id")
    private Long bookingFoodItemId;

    @Column(name = "booking_food_item_component_id")
    private Long bookingFoodItemComponentId;

    @Column(name = "affected_item_label", nullable = false, length = 200)
    private String affectedItemLabel;

    @Column(name = "affected_quantity", nullable = false)
    private int affectedQuantity = 1;

    /** PAID_BUT_UNAVAILABLE, WRONG_ITEM_DELIVERED, MISSING_ITEM, FAULTY_PRODUCT_QUALITY, COMBO_COMPONENT_ISSUE */
    @Column(name = "issue_type", nullable = false, length = 40)
    private String issueType;

    /** REPORTED, VERIFIED_UNAVAILABLE, SUBSTITUTE_OFFERED, SUBSTITUTE_ACCEPTED, SUBSTITUTE_DECLINED, REPLACEMENT_SCHEDULED, REPLACEMENT_COMPLETED, MANDATORY_REFUND_CREATED, RESOLVED, CLOSED */
    @Column(name = "status", nullable = false, length = 40)
    private String status = "REPORTED";

    /** NONE, CASH_REFUND, VOUCHER_RESTORATION, REPLACEMENT_OR_REDELIVERY */
    @Column(name = "compensation_type", nullable = false, length = 40)
    private String compensationType = "NONE";

    @Column(name = "offered_substitute_description", length = 255)
    private String offeredSubstituteDescription;

    @Column(name = "customer_decision", length = 30)
    private String customerDecision;

    @Column(name = "customer_decision_note", columnDefinition = "TEXT")
    private String customerDecisionNote;

    @Column(name = "customer_decided_at")
    private LocalDateTime customerDecidedAt;

    @Column(name = "replacement_scheduled_at")
    private LocalDateTime replacementScheduledAt;

    @Column(name = "replacement_completed_at")
    private LocalDateTime replacementCompletedAt;

    @Column(name = "food_safety_alert", nullable = false)
    private boolean foodSafetyAlert = false;

    @Column(name = "requires_component_pricing_investigation", nullable = false)
    private boolean requiresComponentPricingInvestigation = false;

    @Column(name = "linked_refund_request_id")
    private Long linkedRefundRequestId;

    @Column(name = "linked_incident_id")
    private Long linkedIncidentId;

    @Column(name = "documented_exception_reason", columnDefinition = "TEXT")
    private String documentedExceptionReason;

    @Column(name = "reported_by_user_id")
    private Long reportedByUserId;

    @Column(name = "verified_by_manager_id")
    private Long verifiedByManagerId;

    @Column(name = "manager_note", columnDefinition = "TEXT")
    private String managerNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCaseCode() { return caseCode; }
    public void setCaseCode(String caseCode) { this.caseCode = caseCode; }

    public Long getCinemaId() { return cinemaId; }
    public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public Long getBookingFoodItemId() { return bookingFoodItemId; }
    public void setBookingFoodItemId(Long bookingFoodItemId) { this.bookingFoodItemId = bookingFoodItemId; }

    public Long getBookingFoodItemComponentId() { return bookingFoodItemComponentId; }
    public void setBookingFoodItemComponentId(Long bookingFoodItemComponentId) { this.bookingFoodItemComponentId = bookingFoodItemComponentId; }

    public String getAffectedItemLabel() { return affectedItemLabel; }
    public void setAffectedItemLabel(String affectedItemLabel) { this.affectedItemLabel = affectedItemLabel; }

    public int getAffectedQuantity() { return affectedQuantity; }
    public void setAffectedQuantity(int affectedQuantity) { this.affectedQuantity = affectedQuantity; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCompensationType() { return compensationType; }
    public void setCompensationType(String compensationType) { this.compensationType = compensationType; }

    public String getOfferedSubstituteDescription() { return offeredSubstituteDescription; }
    public void setOfferedSubstituteDescription(String offeredSubstituteDescription) { this.offeredSubstituteDescription = offeredSubstituteDescription; }

    public String getCustomerDecision() { return customerDecision; }
    public void setCustomerDecision(String customerDecision) { this.customerDecision = customerDecision; }

    public String getCustomerDecisionNote() { return customerDecisionNote; }
    public void setCustomerDecisionNote(String customerDecisionNote) { this.customerDecisionNote = customerDecisionNote; }

    public LocalDateTime getCustomerDecidedAt() { return customerDecidedAt; }
    public void setCustomerDecidedAt(LocalDateTime customerDecidedAt) { this.customerDecidedAt = customerDecidedAt; }

    public LocalDateTime getReplacementScheduledAt() { return replacementScheduledAt; }
    public void setReplacementScheduledAt(LocalDateTime replacementScheduledAt) { this.replacementScheduledAt = replacementScheduledAt; }

    public LocalDateTime getReplacementCompletedAt() { return replacementCompletedAt; }
    public void setReplacementCompletedAt(LocalDateTime replacementCompletedAt) { this.replacementCompletedAt = replacementCompletedAt; }

    public boolean isFoodSafetyAlert() { return foodSafetyAlert; }
    public void setFoodSafetyAlert(boolean foodSafetyAlert) { this.foodSafetyAlert = foodSafetyAlert; }

    public boolean isRequiresComponentPricingInvestigation() { return requiresComponentPricingInvestigation; }
    public void setRequiresComponentPricingInvestigation(boolean requiresComponentPricingInvestigation) { this.requiresComponentPricingInvestigation = requiresComponentPricingInvestigation; }

    public Long getLinkedRefundRequestId() { return linkedRefundRequestId; }
    public void setLinkedRefundRequestId(Long linkedRefundRequestId) { this.linkedRefundRequestId = linkedRefundRequestId; }

    public Long getLinkedIncidentId() { return linkedIncidentId; }
    public void setLinkedIncidentId(Long linkedIncidentId) { this.linkedIncidentId = linkedIncidentId; }

    public String getDocumentedExceptionReason() { return documentedExceptionReason; }
    public void setDocumentedExceptionReason(String documentedExceptionReason) { this.documentedExceptionReason = documentedExceptionReason; }

    public Long getReportedByUserId() { return reportedByUserId; }
    public void setReportedByUserId(Long reportedByUserId) { this.reportedByUserId = reportedByUserId; }

    public Long getVerifiedByManagerId() { return verifiedByManagerId; }
    public void setVerifiedByManagerId(Long verifiedByManagerId) { this.verifiedByManagerId = verifiedByManagerId; }

    public String getManagerNote() { return managerNote; }
    public void setManagerNote(String managerNote) { this.managerNote = managerNote; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
