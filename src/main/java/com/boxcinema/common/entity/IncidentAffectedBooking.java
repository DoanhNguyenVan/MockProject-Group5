package com.boxcinema.common.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "incident_affected_bookings",
        uniqueConstraints = @UniqueConstraint(name = "uq_incident_affected_booking",
                columnNames = {"incident_report_id", "booking_id"}))
public class IncidentAffectedBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_report_id", nullable = false)
    private IncidentReport incidentReport;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "showtime_id", nullable = false)
    private Long showtimeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_request_id")
    private RefundRequest refundRequest;

    @Column(name = "ticket_count", nullable = false)
    private int ticketCount = 0;

    @Column(name = "ticket_eligible_cash_vnd", nullable = false, precision = 12, scale = 2)
    private BigDecimal ticketEligibleCashVnd = BigDecimal.ZERO;

    @Column(name = "fnb_eligible_cash_vnd", nullable = false, precision = 12, scale = 2)
    private BigDecimal fnbEligibleCashVnd = BigDecimal.ZERO;

    @Column(name = "eligible_voucher_vnd", nullable = false, precision = 12, scale = 2)
    private BigDecimal eligibleVoucherVnd = BigDecimal.ZERO;

    @Column(name = "fnb_fulfillment_case", nullable = false, length = 40)
    private String fnbFulfillmentCase = "NONE";

    @Column(name = "internal_waste_cost_vnd", nullable = false, precision = 12, scale = 2)
    private BigDecimal internalWasteCostVnd = BigDecimal.ZERO;

    @Column(name = "exclusion_note", columnDefinition = "TEXT")
    private String exclusionNote;

    @Column(name = "customer_notified_at")
    private LocalDateTime customerNotifiedAt;

    @Column(name = "email_outbox_id")
    private Long emailOutboxId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public IncidentAffectedBooking() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IncidentReport getIncidentReport() { return incidentReport; }
    public void setIncidentReport(IncidentReport incidentReport) { this.incidentReport = incidentReport; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public Long getShowtimeId() { return showtimeId; }
    public void setShowtimeId(Long showtimeId) { this.showtimeId = showtimeId; }

    public RefundRequest getRefundRequest() { return refundRequest; }
    public void setRefundRequest(RefundRequest refundRequest) { this.refundRequest = refundRequest; }

    public int getTicketCount() { return ticketCount; }
    public void setTicketCount(int ticketCount) { this.ticketCount = ticketCount; }

    public BigDecimal getTicketEligibleCashVnd() { return ticketEligibleCashVnd; }
    public void setTicketEligibleCashVnd(BigDecimal ticketEligibleCashVnd) { this.ticketEligibleCashVnd = ticketEligibleCashVnd; }

    public BigDecimal getFnbEligibleCashVnd() { return fnbEligibleCashVnd; }
    public void setFnbEligibleCashVnd(BigDecimal fnbEligibleCashVnd) { this.fnbEligibleCashVnd = fnbEligibleCashVnd; }

    public BigDecimal getEligibleVoucherVnd() { return eligibleVoucherVnd; }
    public void setEligibleVoucherVnd(BigDecimal eligibleVoucherVnd) { this.eligibleVoucherVnd = eligibleVoucherVnd; }

    public String getFnbFulfillmentCase() { return fnbFulfillmentCase; }
    public void setFnbFulfillmentCase(String fnbFulfillmentCase) { this.fnbFulfillmentCase = fnbFulfillmentCase; }

    public BigDecimal getInternalWasteCostVnd() { return internalWasteCostVnd; }
    public void setInternalWasteCostVnd(BigDecimal internalWasteCostVnd) { this.internalWasteCostVnd = internalWasteCostVnd; }

    public String getExclusionNote() { return exclusionNote; }
    public void setExclusionNote(String exclusionNote) { this.exclusionNote = exclusionNote; }

    public LocalDateTime getCustomerNotifiedAt() { return customerNotifiedAt; }
    public void setCustomerNotifiedAt(LocalDateTime customerNotifiedAt) { this.customerNotifiedAt = customerNotifiedAt; }

    public Long getEmailOutboxId() { return emailOutboxId; }
    public void setEmailOutboxId(Long emailOutboxId) { this.emailOutboxId = emailOutboxId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
