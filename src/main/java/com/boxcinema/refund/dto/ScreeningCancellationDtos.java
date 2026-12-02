package com.boxcinema.refund.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DTOs for Mass Incident, Screening Cancellation & Controlled Bulk Refund Processing.
 */
public final class ScreeningCancellationDtos {

    private ScreeningCancellationDtos() {}

    public static class ImpactPreviewRequestDto {
        private Long cinemaId;
        private List<Long> showtimeIds = new ArrayList<>();

        public Long getCinemaId() { return cinemaId; }
        public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }
        public List<Long> getShowtimeIds() { return showtimeIds; }
        public void setShowtimeIds(List<Long> showtimeIds) { this.showtimeIds = showtimeIds; }
    }

    public static class CreateScreeningCancellationRequestDto {
        private String incidentType = "SHOWTIME_CANCELLED";
        private Long cinemaId;
        private Long movieId;
        private Long roomId;
        private List<Long> showtimeIds = new ArrayList<>();
        private LocalDateTime discoveredAt;
        private LocalDateTime confirmedAt;
        private String causeClassification;
        private String title;
        private String description;
        private String customerFacingExplanation;
        private String internalNotes;
        private String evidenceUrl;
        private String responsibleDepartment;
        private String severity = "HIGH";
        private Boolean autoGenerateRefundCases = Boolean.TRUE;

        public String getIncidentType() { return incidentType; }
        public void setIncidentType(String incidentType) { this.incidentType = incidentType; }
        public Long getCinemaId() { return cinemaId; }
        public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }
        public Long getMovieId() { return movieId; }
        public void setMovieId(Long movieId) { this.movieId = movieId; }
        public Long getRoomId() { return roomId; }
        public void setRoomId(Long roomId) { this.roomId = roomId; }
        public List<Long> getShowtimeIds() { return showtimeIds; }
        public void setShowtimeIds(List<Long> showtimeIds) { this.showtimeIds = showtimeIds; }
        public LocalDateTime getDiscoveredAt() { return discoveredAt; }
        public void setDiscoveredAt(LocalDateTime discoveredAt) { this.discoveredAt = discoveredAt; }
        public LocalDateTime getConfirmedAt() { return confirmedAt; }
        public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
        public String getCauseClassification() { return causeClassification; }
        public void setCauseClassification(String causeClassification) { this.causeClassification = causeClassification; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCustomerFacingExplanation() { return customerFacingExplanation; }
        public void setCustomerFacingExplanation(String customerFacingExplanation) { this.customerFacingExplanation = customerFacingExplanation; }
        public String getInternalNotes() { return internalNotes; }
        public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }
        public String getEvidenceUrl() { return evidenceUrl; }
        public void setEvidenceUrl(String evidenceUrl) { this.evidenceUrl = evidenceUrl; }
        public String getResponsibleDepartment() { return responsibleDepartment; }
        public void setResponsibleDepartment(String responsibleDepartment) { this.responsibleDepartment = responsibleDepartment; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public Boolean getAutoGenerateRefundCases() { return autoGenerateRefundCases; }
        public void setAutoGenerateRefundCases(Boolean autoGenerateRefundCases) { this.autoGenerateRefundCases = autoGenerateRefundCases; }
    }

    public static class AffectedShowtimeSummaryDto {
        private Long showtimeId;
        private Long cinemaId;
        private String cinemaName;
        private Long movieId;
        private String movieTitle;
        private Long roomId;
        private String roomName;
        private LocalDateTime startAt;
        private LocalDateTime endAt;
        private String status;
        private String previousStatus;
        private LocalDateTime cancelledAt;

        public Long getShowtimeId() { return showtimeId; }
        public void setShowtimeId(Long showtimeId) { this.showtimeId = showtimeId; }
        public Long getCinemaId() { return cinemaId; }
        public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }
        public String getCinemaName() { return cinemaName; }
        public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }
        public Long getMovieId() { return movieId; }
        public void setMovieId(Long movieId) { this.movieId = movieId; }
        public String getMovieTitle() { return movieTitle; }
        public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }
        public Long getRoomId() { return roomId; }
        public void setRoomId(Long roomId) { this.roomId = roomId; }
        public String getRoomName() { return roomName; }
        public void setRoomName(String roomName) { this.roomName = roomName; }
        public LocalDateTime getStartAt() { return startAt; }
        public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
        public LocalDateTime getEndAt() { return endAt; }
        public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getPreviousStatus() { return previousStatus; }
        public void setPreviousStatus(String previousStatus) { this.previousStatus = previousStatus; }
        public LocalDateTime getCancelledAt() { return cancelledAt; }
        public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    }

    public static class AffectedBookingPreviewDto {
        private Long bookingId;
        private String bookingCode;
        private Long showtimeId;
        private String bookingStatus;
        private Long customerUserId;
        private String customerName;
        private String customerEmail;
        private int ticketCount;
        private int fnbEligibleItemCount;
        private int fnbDeliveredExcludedCount;
        private String fnbFulfillmentCase;
        private String foodFulfillmentStatus;
        private BigDecimal ticketEligibleCashVnd = BigDecimal.ZERO;
        private BigDecimal fnbEligibleCashVnd = BigDecimal.ZERO;
        private BigDecimal totalEligibleCashVnd = BigDecimal.ZERO;
        private BigDecimal eligibleVoucherVnd = BigDecimal.ZERO;
        private BigDecimal internalWasteCostVnd = BigDecimal.ZERO;
        private boolean hasExistingActiveRefund;
        private Long existingRefundRequestId;
        private String existingRefundCode;
        private String existingRefundStatus;
        private boolean alreadyFullyRefunded;
        private boolean bankDetailsAvailable;
        private String maskedBankAccount;
        private String exclusionNote;

        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getBookingCode() { return bookingCode; }
        public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
        public Long getShowtimeId() { return showtimeId; }
        public void setShowtimeId(Long showtimeId) { this.showtimeId = showtimeId; }
        public String getBookingStatus() { return bookingStatus; }
        public void setBookingStatus(String bookingStatus) { this.bookingStatus = bookingStatus; }
        public Long getCustomerUserId() { return customerUserId; }
        public void setCustomerUserId(Long customerUserId) { this.customerUserId = customerUserId; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
        public int getTicketCount() { return ticketCount; }
        public void setTicketCount(int ticketCount) { this.ticketCount = ticketCount; }
        public int getFnbEligibleItemCount() { return fnbEligibleItemCount; }
        public void setFnbEligibleItemCount(int fnbEligibleItemCount) { this.fnbEligibleItemCount = fnbEligibleItemCount; }
        public int getFnbDeliveredExcludedCount() { return fnbDeliveredExcludedCount; }
        public void setFnbDeliveredExcludedCount(int fnbDeliveredExcludedCount) { this.fnbDeliveredExcludedCount = fnbDeliveredExcludedCount; }
        public String getFnbFulfillmentCase() { return fnbFulfillmentCase; }
        public void setFnbFulfillmentCase(String fnbFulfillmentCase) { this.fnbFulfillmentCase = fnbFulfillmentCase; }
        public String getFoodFulfillmentStatus() { return foodFulfillmentStatus; }
        public void setFoodFulfillmentStatus(String foodFulfillmentStatus) { this.foodFulfillmentStatus = foodFulfillmentStatus; }
        public BigDecimal getTicketEligibleCashVnd() { return ticketEligibleCashVnd; }
        public void setTicketEligibleCashVnd(BigDecimal ticketEligibleCashVnd) { this.ticketEligibleCashVnd = ticketEligibleCashVnd; }
        public BigDecimal getFnbEligibleCashVnd() { return fnbEligibleCashVnd; }
        public void setFnbEligibleCashVnd(BigDecimal fnbEligibleCashVnd) { this.fnbEligibleCashVnd = fnbEligibleCashVnd; }
        public BigDecimal getTotalEligibleCashVnd() { return totalEligibleCashVnd; }
        public void setTotalEligibleCashVnd(BigDecimal totalEligibleCashVnd) { this.totalEligibleCashVnd = totalEligibleCashVnd; }
        public BigDecimal getEligibleVoucherVnd() { return eligibleVoucherVnd; }
        public void setEligibleVoucherVnd(BigDecimal eligibleVoucherVnd) { this.eligibleVoucherVnd = eligibleVoucherVnd; }
        public BigDecimal getInternalWasteCostVnd() { return internalWasteCostVnd; }
        public void setInternalWasteCostVnd(BigDecimal internalWasteCostVnd) { this.internalWasteCostVnd = internalWasteCostVnd; }
        public boolean isHasExistingActiveRefund() { return hasExistingActiveRefund; }
        public void setHasExistingActiveRefund(boolean hasExistingActiveRefund) { this.hasExistingActiveRefund = hasExistingActiveRefund; }
        public Long getExistingRefundRequestId() { return existingRefundRequestId; }
        public void setExistingRefundRequestId(Long existingRefundRequestId) { this.existingRefundRequestId = existingRefundRequestId; }
        public String getExistingRefundCode() { return existingRefundCode; }
        public void setExistingRefundCode(String existingRefundCode) { this.existingRefundCode = existingRefundCode; }
        public String getExistingRefundStatus() { return existingRefundStatus; }
        public void setExistingRefundStatus(String existingRefundStatus) { this.existingRefundStatus = existingRefundStatus; }
        public boolean isAlreadyFullyRefunded() { return alreadyFullyRefunded; }
        public void setAlreadyFullyRefunded(boolean alreadyFullyRefunded) { this.alreadyFullyRefunded = alreadyFullyRefunded; }
        public boolean isBankDetailsAvailable() { return bankDetailsAvailable; }
        public void setBankDetailsAvailable(boolean bankDetailsAvailable) { this.bankDetailsAvailable = bankDetailsAvailable; }
        public String getMaskedBankAccount() { return maskedBankAccount; }
        public void setMaskedBankAccount(String maskedBankAccount) { this.maskedBankAccount = maskedBankAccount; }
        public String getExclusionNote() { return exclusionNote; }
        public void setExclusionNote(String exclusionNote) { this.exclusionNote = exclusionNote; }
    }

    public static class ScreeningCancellationImpactPreviewDto {
        private Long cinemaId;
        private String cinemaName;
        private List<AffectedShowtimeSummaryDto> affectedShowtimes = new ArrayList<>();
        private int affectedShowtimesCount;
        private int affectedPaidBookingsCount;
        private int affectedCustomersCount;
        private int affectedTicketsCount;
        private int affectedFnbItemsCount;
        private int fnbCaseACount;
        private int fnbCaseBCount;
        private int fnbCaseCDeliveredExcludedCount;
        private int excludedUnpaidBookingsCount;
        private int excludedAlreadyRefundedCount;
        private int newRefundCasesToCreateCount;
        private int existingActiveRefundCasesToLinkCount;
        private BigDecimal estimatedTicketCashVnd = BigDecimal.ZERO;
        private BigDecimal estimatedFnbCashVnd = BigDecimal.ZERO;
        private BigDecimal estimatedTotalCashRefundVnd = BigDecimal.ZERO;
        private BigDecimal estimatedVoucherRestoreVnd = BigDecimal.ZERO;
        private BigDecimal estimatedInternalWasteCostVnd = BigDecimal.ZERO;
        private List<AffectedBookingPreviewDto> bookings = new ArrayList<>();

        public Long getCinemaId() { return cinemaId; }
        public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }
        public String getCinemaName() { return cinemaName; }
        public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }
        public List<AffectedShowtimeSummaryDto> getAffectedShowtimes() { return affectedShowtimes; }
        public void setAffectedShowtimes(List<AffectedShowtimeSummaryDto> affectedShowtimes) { this.affectedShowtimes = affectedShowtimes; }
        public int getAffectedShowtimesCount() { return affectedShowtimesCount; }
        public void setAffectedShowtimesCount(int affectedShowtimesCount) { this.affectedShowtimesCount = affectedShowtimesCount; }
        public int getAffectedPaidBookingsCount() { return affectedPaidBookingsCount; }
        public void setAffectedPaidBookingsCount(int affectedPaidBookingsCount) { this.affectedPaidBookingsCount = affectedPaidBookingsCount; }
        public int getAffectedCustomersCount() { return affectedCustomersCount; }
        public void setAffectedCustomersCount(int affectedCustomersCount) { this.affectedCustomersCount = affectedCustomersCount; }
        public int getAffectedTicketsCount() { return affectedTicketsCount; }
        public void setAffectedTicketsCount(int affectedTicketsCount) { this.affectedTicketsCount = affectedTicketsCount; }
        public int getAffectedFnbItemsCount() { return affectedFnbItemsCount; }
        public void setAffectedFnbItemsCount(int affectedFnbItemsCount) { this.affectedFnbItemsCount = affectedFnbItemsCount; }
        public int getFnbCaseACount() { return fnbCaseACount; }
        public void setFnbCaseACount(int fnbCaseACount) { this.fnbCaseACount = fnbCaseACount; }
        public int getFnbCaseBCount() { return fnbCaseBCount; }
        public void setFnbCaseBCount(int fnbCaseBCount) { this.fnbCaseBCount = fnbCaseBCount; }
        public int getFnbCaseCDeliveredExcludedCount() { return fnbCaseCDeliveredExcludedCount; }
        public void setFnbCaseCDeliveredExcludedCount(int fnbCaseCDeliveredExcludedCount) { this.fnbCaseCDeliveredExcludedCount = fnbCaseCDeliveredExcludedCount; }
        public int getExcludedUnpaidBookingsCount() { return excludedUnpaidBookingsCount; }
        public void setExcludedUnpaidBookingsCount(int excludedUnpaidBookingsCount) { this.excludedUnpaidBookingsCount = excludedUnpaidBookingsCount; }
        public int getExcludedAlreadyRefundedCount() { return excludedAlreadyRefundedCount; }
        public void setExcludedAlreadyRefundedCount(int excludedAlreadyRefundedCount) { this.excludedAlreadyRefundedCount = excludedAlreadyRefundedCount; }
        public int getNewRefundCasesToCreateCount() { return newRefundCasesToCreateCount; }
        public void setNewRefundCasesToCreateCount(int newRefundCasesToCreateCount) { this.newRefundCasesToCreateCount = newRefundCasesToCreateCount; }
        public int getExistingActiveRefundCasesToLinkCount() { return existingActiveRefundCasesToLinkCount; }
        public void setExistingActiveRefundCasesToLinkCount(int existingActiveRefundCasesToLinkCount) { this.existingActiveRefundCasesToLinkCount = existingActiveRefundCasesToLinkCount; }
        public BigDecimal getEstimatedTicketCashVnd() { return estimatedTicketCashVnd; }
        public void setEstimatedTicketCashVnd(BigDecimal estimatedTicketCashVnd) { this.estimatedTicketCashVnd = estimatedTicketCashVnd; }
        public BigDecimal getEstimatedFnbCashVnd() { return estimatedFnbCashVnd; }
        public void setEstimatedFnbCashVnd(BigDecimal estimatedFnbCashVnd) { this.estimatedFnbCashVnd = estimatedFnbCashVnd; }
        public BigDecimal getEstimatedTotalCashRefundVnd() { return estimatedTotalCashRefundVnd; }
        public void setEstimatedTotalCashRefundVnd(BigDecimal estimatedTotalCashRefundVnd) { this.estimatedTotalCashRefundVnd = estimatedTotalCashRefundVnd; }
        public BigDecimal getEstimatedVoucherRestoreVnd() { return estimatedVoucherRestoreVnd; }
        public void setEstimatedVoucherRestoreVnd(BigDecimal estimatedVoucherRestoreVnd) { this.estimatedVoucherRestoreVnd = estimatedVoucherRestoreVnd; }
        public BigDecimal getEstimatedInternalWasteCostVnd() { return estimatedInternalWasteCostVnd; }
        public void setEstimatedInternalWasteCostVnd(BigDecimal estimatedInternalWasteCostVnd) { this.estimatedInternalWasteCostVnd = estimatedInternalWasteCostVnd; }
        public List<AffectedBookingPreviewDto> getBookings() { return bookings; }
        public void setBookings(List<AffectedBookingPreviewDto> bookings) { this.bookings = bookings; }
    }

    public static class BulkRefundRowDto {
        private Long refundRequestId;
        private String requestCode;
        private Long incidentId;
        private String incidentCode;
        private Long bookingId;
        private String bookingCode;
        private String customerName;
        private String purchaseEmail;
        private Long cinemaId;
        private String cinemaName;
        private Long movieId;
        private String movieTitle;
        private Long showtimeId;
        private String showtimeLabel;
        private String categoryLabel;
        private BigDecimal eligibleCashVnd = BigDecimal.ZERO;
        private BigDecimal approvedCashVnd = BigDecimal.ZERO;
        private BigDecimal eligibleVoucherVnd = BigDecimal.ZERO;
        private String requestStatus;
        private String payoutStatus;
        private String workflowStatus;
        private String emailDeliveryStatus;
        private boolean bankDetailsAvailable;
        private String maskedBankAccount;
        private boolean eligibleForApproval;
        private boolean eligibleForPayout;
        private List<String> validationWarnings = new ArrayList<>();

        public Long getRefundRequestId() { return refundRequestId; }
        public void setRefundRequestId(Long refundRequestId) { this.refundRequestId = refundRequestId; }
        public String getRequestCode() { return requestCode; }
        public void setRequestCode(String requestCode) { this.requestCode = requestCode; }
        public Long getIncidentId() { return incidentId; }
        public void setIncidentId(Long incidentId) { this.incidentId = incidentId; }
        public String getIncidentCode() { return incidentCode; }
        public void setIncidentCode(String incidentCode) { this.incidentCode = incidentCode; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getBookingCode() { return bookingCode; }
        public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getPurchaseEmail() { return purchaseEmail; }
        public void setPurchaseEmail(String purchaseEmail) { this.purchaseEmail = purchaseEmail; }
        public Long getCinemaId() { return cinemaId; }
        public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }
        public String getCinemaName() { return cinemaName; }
        public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }
        public Long getMovieId() { return movieId; }
        public void setMovieId(Long movieId) { this.movieId = movieId; }
        public String getMovieTitle() { return movieTitle; }
        public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }
        public Long getShowtimeId() { return showtimeId; }
        public void setShowtimeId(Long showtimeId) { this.showtimeId = showtimeId; }
        public String getShowtimeLabel() { return showtimeLabel; }
        public void setShowtimeLabel(String showtimeLabel) { this.showtimeLabel = showtimeLabel; }
        public String getCategoryLabel() { return categoryLabel; }
        public void setCategoryLabel(String categoryLabel) { this.categoryLabel = categoryLabel; }
        public BigDecimal getEligibleCashVnd() { return eligibleCashVnd; }
        public void setEligibleCashVnd(BigDecimal eligibleCashVnd) { this.eligibleCashVnd = eligibleCashVnd; }
        public BigDecimal getApprovedCashVnd() { return approvedCashVnd; }
        public void setApprovedCashVnd(BigDecimal approvedCashVnd) { this.approvedCashVnd = approvedCashVnd; }
        public BigDecimal getEligibleVoucherVnd() { return eligibleVoucherVnd; }
        public void setEligibleVoucherVnd(BigDecimal eligibleVoucherVnd) { this.eligibleVoucherVnd = eligibleVoucherVnd; }
        public String getRequestStatus() { return requestStatus; }
        public void setRequestStatus(String requestStatus) { this.requestStatus = requestStatus; }
        public String getPayoutStatus() { return payoutStatus; }
        public void setPayoutStatus(String payoutStatus) { this.payoutStatus = payoutStatus; }
        public String getWorkflowStatus() { return workflowStatus; }
        public void setWorkflowStatus(String workflowStatus) { this.workflowStatus = workflowStatus; }
        public String getEmailDeliveryStatus() { return emailDeliveryStatus; }
        public void setEmailDeliveryStatus(String emailDeliveryStatus) { this.emailDeliveryStatus = emailDeliveryStatus; }
        public boolean isBankDetailsAvailable() { return bankDetailsAvailable; }
        public void setBankDetailsAvailable(boolean bankDetailsAvailable) { this.bankDetailsAvailable = bankDetailsAvailable; }
        public String getMaskedBankAccount() { return maskedBankAccount; }
        public void setMaskedBankAccount(String maskedBankAccount) { this.maskedBankAccount = maskedBankAccount; }
        public boolean isEligibleForApproval() { return eligibleForApproval; }
        public void setEligibleForApproval(boolean eligibleForApproval) { this.eligibleForApproval = eligibleForApproval; }
        public boolean isEligibleForPayout() { return eligibleForPayout; }
        public void setEligibleForPayout(boolean eligibleForPayout) { this.eligibleForPayout = eligibleForPayout; }
        public List<String> getValidationWarnings() { return validationWarnings; }
        public void setValidationWarnings(List<String> validationWarnings) { this.validationWarnings = validationWarnings; }
    }

    public static class BulkActionRequestDto {
        private List<Long> refundRequestIds = new ArrayList<>();
        private String note;

        public List<Long> getRefundRequestIds() { return refundRequestIds; }
        public void setRefundRequestIds(List<Long> refundRequestIds) { this.refundRequestIds = refundRequestIds; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }

    public static class BulkItemOutcomeDto {
        private Long refundRequestId;
        private String requestCode;
        private String bookingCode;
        private String outcomeStatus;
        private String message;
        private String currentRequestStatus;
        private String currentPayoutStatus;
        private BigDecimal eligibleCashVnd = BigDecimal.ZERO;
        private BigDecimal eligibleVoucherVnd = BigDecimal.ZERO;

        public Long getRefundRequestId() { return refundRequestId; }
        public void setRefundRequestId(Long refundRequestId) { this.refundRequestId = refundRequestId; }
        public String getRequestCode() { return requestCode; }
        public void setRequestCode(String requestCode) { this.requestCode = requestCode; }
        public String getBookingCode() { return bookingCode; }
        public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
        public String getOutcomeStatus() { return outcomeStatus; }
        public void setOutcomeStatus(String outcomeStatus) { this.outcomeStatus = outcomeStatus; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getCurrentRequestStatus() { return currentRequestStatus; }
        public void setCurrentRequestStatus(String currentRequestStatus) { this.currentRequestStatus = currentRequestStatus; }
        public String getCurrentPayoutStatus() { return currentPayoutStatus; }
        public void setCurrentPayoutStatus(String currentPayoutStatus) { this.currentPayoutStatus = currentPayoutStatus; }
        public BigDecimal getEligibleCashVnd() { return eligibleCashVnd; }
        public void setEligibleCashVnd(BigDecimal eligibleCashVnd) { this.eligibleCashVnd = eligibleCashVnd; }
        public BigDecimal getEligibleVoucherVnd() { return eligibleVoucherVnd; }
        public void setEligibleVoucherVnd(BigDecimal eligibleVoucherVnd) { this.eligibleVoucherVnd = eligibleVoucherVnd; }
    }

    public static class BulkActionResponseDto {
        private int requestedCount;
        private int validOrSucceededCount;
        private int skippedOrFailedCount;
        private List<BulkItemOutcomeDto> items = new ArrayList<>();

        public int getRequestedCount() { return requestedCount; }
        public void setRequestedCount(int requestedCount) { this.requestedCount = requestedCount; }
        public int getValidOrSucceededCount() { return validOrSucceededCount; }
        public void setValidOrSucceededCount(int validOrSucceededCount) { this.validOrSucceededCount = validOrSucceededCount; }
        public int getSkippedOrFailedCount() { return skippedOrFailedCount; }
        public void setSkippedOrFailedCount(int skippedOrFailedCount) { this.skippedOrFailedCount = skippedOrFailedCount; }
        public List<BulkItemOutcomeDto> getItems() { return items; }
        public void setItems(List<BulkItemOutcomeDto> items) { this.items = items; }
    }

    public static class EmailDeliveryRowDto {
        private Long outboxId;
        private Long bookingId;
        private String bookingCode;
        private Long refundRequestId;
        private String recipientEmail;
        private String emailType;
        private String templateVersion;
        private String subject;
        private String status;
        private int retryCount;
        private LocalDateTime lastAttemptAt;
        private LocalDateTime sentAt;
        private String lastError;
        private LocalDateTime createdAt;

        public Long getOutboxId() { return outboxId; }
        public void setOutboxId(Long outboxId) { this.outboxId = outboxId; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getBookingCode() { return bookingCode; }
        public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
        public Long getRefundRequestId() { return refundRequestId; }
        public void setRefundRequestId(Long refundRequestId) { this.refundRequestId = refundRequestId; }
        public String getRecipientEmail() { return recipientEmail; }
        public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }
        public String getEmailType() { return emailType; }
        public void setEmailType(String emailType) { this.emailType = emailType; }
        public String getTemplateVersion() { return templateVersion; }
        public void setTemplateVersion(String templateVersion) { this.templateVersion = templateVersion; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public int getRetryCount() { return retryCount; }
        public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
        public LocalDateTime getLastAttemptAt() { return lastAttemptAt; }
        public void setLastAttemptAt(LocalDateTime lastAttemptAt) { this.lastAttemptAt = lastAttemptAt; }
        public LocalDateTime getSentAt() { return sentAt; }
        public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
        public String getLastError() { return lastError; }
        public void setLastError(String lastError) { this.lastError = lastError; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class PayoutResultRowDto {
        private Long refundRequestId;
        private String requestCode;
        private String bookingCode;
        private String customerName;
        private BigDecimal approvedCashVnd = BigDecimal.ZERO;
        private String refundStatus;
        private String payoutStatus;
        private String payoutReferenceId;
        private String lastPayoutError;
        private boolean voucherRestored;
        private String restoredVoucherCode;
        private BigDecimal restoredVoucherAmount = BigDecimal.ZERO;

        public Long getRefundRequestId() { return refundRequestId; }
        public void setRefundRequestId(Long refundRequestId) { this.refundRequestId = refundRequestId; }
        public String getRequestCode() { return requestCode; }
        public void setRequestCode(String requestCode) { this.requestCode = requestCode; }
        public String getBookingCode() { return bookingCode; }
        public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public BigDecimal getApprovedCashVnd() { return approvedCashVnd; }
        public void setApprovedCashVnd(BigDecimal approvedCashVnd) { this.approvedCashVnd = approvedCashVnd; }
        public String getRefundStatus() { return refundStatus; }
        public void setRefundStatus(String refundStatus) { this.refundStatus = refundStatus; }
        public String getPayoutStatus() { return payoutStatus; }
        public void setPayoutStatus(String payoutStatus) { this.payoutStatus = payoutStatus; }
        public String getPayoutReferenceId() { return payoutReferenceId; }
        public void setPayoutReferenceId(String payoutReferenceId) { this.payoutReferenceId = payoutReferenceId; }
        public String getLastPayoutError() { return lastPayoutError; }
        public void setLastPayoutError(String lastPayoutError) { this.lastPayoutError = lastPayoutError; }
        public boolean isVoucherRestored() { return voucherRestored; }
        public void setVoucherRestored(boolean voucherRestored) { this.voucherRestored = voucherRestored; }
        public String getRestoredVoucherCode() { return restoredVoucherCode; }
        public void setRestoredVoucherCode(String restoredVoucherCode) { this.restoredVoucherCode = restoredVoucherCode; }
        public BigDecimal getRestoredVoucherAmount() { return restoredVoucherAmount; }
        public void setRestoredVoucherAmount(BigDecimal restoredVoucherAmount) { this.restoredVoucherAmount = restoredVoucherAmount; }
    }

    public static class AuditHistoryRowDto {
        private Long auditId;
        private String eventType;
        private String actorRole;
        private Long actorUserId;
        private String detailsJson;
        private LocalDateTime createdAt;

        public Long getAuditId() { return auditId; }
        public void setAuditId(Long auditId) { this.auditId = auditId; }
        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }
        public String getActorRole() { return actorRole; }
        public void setActorRole(String actorRole) { this.actorRole = actorRole; }
        public Long getActorUserId() { return actorUserId; }
        public void setActorUserId(Long actorUserId) { this.actorUserId = actorUserId; }
        public String getDetailsJson() { return detailsJson; }
        public void setDetailsJson(String detailsJson) { this.detailsJson = detailsJson; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class IncidentSummaryDto {
        private Long incidentId;
        private String incidentCode;
        private String incidentType;
        private String lifecycleStatus;
        private String incidentStatus;
        private Long cinemaId;
        private String cinemaName;
        private String title;
        private String causeClassification;
        private String responsibleDepartment;
        private String customerFacingExplanation;
        private String internalNotes;
        private LocalDateTime discoveredAt;
        private LocalDateTime confirmedAt;
        private LocalDateTime firstNoticeSentAt;
        private Integer noticeMinutesBeforeShowtime;
        private int affectedShowtimesCount;
        private int affectedBookingsCount;
        private int refundCasesGeneratedCount;
        private int emailsSentCount;
        private int emailsFailedCount;
        private int emailsPendingCount;
        private BigDecimal totalCashRefundedVnd = BigDecimal.ZERO;
        private BigDecimal totalVoucherRestoredVnd = BigDecimal.ZERO;
        private BigDecimal internalWasteCostVnd = BigDecimal.ZERO;

        public Long getIncidentId() { return incidentId; }
        public void setIncidentId(Long incidentId) { this.incidentId = incidentId; }
        public String getIncidentCode() { return incidentCode; }
        public void setIncidentCode(String incidentCode) { this.incidentCode = incidentCode; }
        public String getIncidentType() { return incidentType; }
        public void setIncidentType(String incidentType) { this.incidentType = incidentType; }
        public String getLifecycleStatus() { return lifecycleStatus; }
        public void setLifecycleStatus(String lifecycleStatus) { this.lifecycleStatus = lifecycleStatus; }
        public String getIncidentStatus() { return incidentStatus; }
        public void setIncidentStatus(String incidentStatus) { this.incidentStatus = incidentStatus; }
        public Long getCinemaId() { return cinemaId; }
        public void setCinemaId(Long cinemaId) { this.cinemaId = cinemaId; }
        public String getCinemaName() { return cinemaName; }
        public void setCinemaName(String cinemaName) { this.cinemaName = cinemaName; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCauseClassification() { return causeClassification; }
        public void setCauseClassification(String causeClassification) { this.causeClassification = causeClassification; }
        public String getResponsibleDepartment() { return responsibleDepartment; }
        public void setResponsibleDepartment(String responsibleDepartment) { this.responsibleDepartment = responsibleDepartment; }
        public String getCustomerFacingExplanation() { return customerFacingExplanation; }
        public void setCustomerFacingExplanation(String customerFacingExplanation) { this.customerFacingExplanation = customerFacingExplanation; }
        public String getInternalNotes() { return internalNotes; }
        public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }
        public LocalDateTime getDiscoveredAt() { return discoveredAt; }
        public void setDiscoveredAt(LocalDateTime discoveredAt) { this.discoveredAt = discoveredAt; }
        public LocalDateTime getConfirmedAt() { return confirmedAt; }
        public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
        public LocalDateTime getFirstNoticeSentAt() { return firstNoticeSentAt; }
        public void setFirstNoticeSentAt(LocalDateTime firstNoticeSentAt) { this.firstNoticeSentAt = firstNoticeSentAt; }
        public Integer getNoticeMinutesBeforeShowtime() { return noticeMinutesBeforeShowtime; }
        public void setNoticeMinutesBeforeShowtime(Integer noticeMinutesBeforeShowtime) { this.noticeMinutesBeforeShowtime = noticeMinutesBeforeShowtime; }
        public int getAffectedShowtimesCount() { return affectedShowtimesCount; }
        public void setAffectedShowtimesCount(int affectedShowtimesCount) { this.affectedShowtimesCount = affectedShowtimesCount; }
        public int getAffectedBookingsCount() { return affectedBookingsCount; }
        public void setAffectedBookingsCount(int affectedBookingsCount) { this.affectedBookingsCount = affectedBookingsCount; }
        public int getRefundCasesGeneratedCount() { return refundCasesGeneratedCount; }
        public void setRefundCasesGeneratedCount(int refundCasesGeneratedCount) { this.refundCasesGeneratedCount = refundCasesGeneratedCount; }
        public int getEmailsSentCount() { return emailsSentCount; }
        public void setEmailsSentCount(int emailsSentCount) { this.emailsSentCount = emailsSentCount; }
        public int getEmailsFailedCount() { return emailsFailedCount; }
        public void setEmailsFailedCount(int emailsFailedCount) { this.emailsFailedCount = emailsFailedCount; }
        public int getEmailsPendingCount() { return emailsPendingCount; }
        public void setEmailsPendingCount(int emailsPendingCount) { this.emailsPendingCount = emailsPendingCount; }
        public BigDecimal getTotalCashRefundedVnd() { return totalCashRefundedVnd; }
        public void setTotalCashRefundedVnd(BigDecimal totalCashRefundedVnd) { this.totalCashRefundedVnd = totalCashRefundedVnd; }
        public BigDecimal getTotalVoucherRestoredVnd() { return totalVoucherRestoredVnd; }
        public void setTotalVoucherRestoredVnd(BigDecimal totalVoucherRestoredVnd) { this.totalVoucherRestoredVnd = totalVoucherRestoredVnd; }
        public BigDecimal getInternalWasteCostVnd() { return internalWasteCostVnd; }
        public void setInternalWasteCostVnd(BigDecimal internalWasteCostVnd) { this.internalWasteCostVnd = internalWasteCostVnd; }
    }

    public static class IncidentMonitoringDashboardDto {
        private IncidentSummaryDto overview = new IncidentSummaryDto();
        private int affectedCustomersCount;
        private int totalAffectedTickets;
        private int totalEligibleFnbItems;
        private int totalDeliveredExcludedFnbItems;
        private int refundsPendingReviewCount;
        private int refundsApprovedCount;
        private int payoutsSucceededCount;
        private int payoutsFailedCount;
        private int payoutsUnknownCount;
        private List<AffectedShowtimeSummaryDto> affectedShowtimes = new ArrayList<>();
        private List<AffectedBookingPreviewDto> affectedBookings = new ArrayList<>();
        private List<BulkRefundRowDto> ticketRefunds = new ArrayList<>();
        private List<BulkRefundRowDto> fnbRefunds = new ArrayList<>();
        private List<EmailDeliveryRowDto> emailDelivery = new ArrayList<>();
        private List<PayoutResultRowDto> payoutResults = new ArrayList<>();
        private List<AuditHistoryRowDto> auditHistory = new ArrayList<>();

        public IncidentSummaryDto getOverview() { return overview; }
        public void setOverview(IncidentSummaryDto overview) { this.overview = overview; }
        public int getAffectedCustomersCount() { return affectedCustomersCount; }
        public void setAffectedCustomersCount(int affectedCustomersCount) { this.affectedCustomersCount = affectedCustomersCount; }
        public int getTotalAffectedTickets() { return totalAffectedTickets; }
        public void setTotalAffectedTickets(int totalAffectedTickets) { this.totalAffectedTickets = totalAffectedTickets; }
        public int getTotalEligibleFnbItems() { return totalEligibleFnbItems; }
        public void setTotalEligibleFnbItems(int totalEligibleFnbItems) { this.totalEligibleFnbItems = totalEligibleFnbItems; }
        public int getTotalDeliveredExcludedFnbItems() { return totalDeliveredExcludedFnbItems; }
        public void setTotalDeliveredExcludedFnbItems(int totalDeliveredExcludedFnbItems) { this.totalDeliveredExcludedFnbItems = totalDeliveredExcludedFnbItems; }
        public int getRefundsPendingReviewCount() { return refundsPendingReviewCount; }
        public void setRefundsPendingReviewCount(int refundsPendingReviewCount) { this.refundsPendingReviewCount = refundsPendingReviewCount; }
        public int getRefundsApprovedCount() { return refundsApprovedCount; }
        public void setRefundsApprovedCount(int refundsApprovedCount) { this.refundsApprovedCount = refundsApprovedCount; }
        public int getPayoutsSucceededCount() { return payoutsSucceededCount; }
        public void setPayoutsSucceededCount(int payoutsSucceededCount) { this.payoutsSucceededCount = payoutsSucceededCount; }
        public int getPayoutsFailedCount() { return payoutsFailedCount; }
        public void setPayoutsFailedCount(int payoutsFailedCount) { this.payoutsFailedCount = payoutsFailedCount; }
        public int getPayoutsUnknownCount() { return payoutsUnknownCount; }
        public void setPayoutsUnknownCount(int payoutsUnknownCount) { this.payoutsUnknownCount = payoutsUnknownCount; }
        public List<AffectedShowtimeSummaryDto> getAffectedShowtimes() { return affectedShowtimes; }
        public void setAffectedShowtimes(List<AffectedShowtimeSummaryDto> affectedShowtimes) { this.affectedShowtimes = affectedShowtimes; }
        public List<AffectedBookingPreviewDto> getAffectedBookings() { return affectedBookings; }
        public void setAffectedBookings(List<AffectedBookingPreviewDto> affectedBookings) { this.affectedBookings = affectedBookings; }
        public List<BulkRefundRowDto> getTicketRefunds() { return ticketRefunds; }
        public void setTicketRefunds(List<BulkRefundRowDto> ticketRefunds) { this.ticketRefunds = ticketRefunds; }
        public List<BulkRefundRowDto> getFnbRefunds() { return fnbRefunds; }
        public void setFnbRefunds(List<BulkRefundRowDto> fnbRefunds) { this.fnbRefunds = fnbRefunds; }
        public List<EmailDeliveryRowDto> getEmailDelivery() { return emailDelivery; }
        public void setEmailDelivery(List<EmailDeliveryRowDto> emailDelivery) { this.emailDelivery = emailDelivery; }
        public List<PayoutResultRowDto> getPayoutResults() { return payoutResults; }
        public void setPayoutResults(List<PayoutResultRowDto> payoutResults) { this.payoutResults = payoutResults; }
        public List<AuditHistoryRowDto> getAuditHistory() { return auditHistory; }
        public void setAuditHistory(List<AuditHistoryRowDto> auditHistory) { this.auditHistory = auditHistory; }
    }
}
