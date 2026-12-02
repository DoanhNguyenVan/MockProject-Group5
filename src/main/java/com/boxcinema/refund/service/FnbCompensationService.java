package com.boxcinema.refund.service;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import com.boxcinema.refund.dto.IncidentCreateRequestDto;
import com.boxcinema.refund.dto.IncidentResponseDto;
import com.boxcinema.refund.dto.PublicRefundSubmitRequestDto;
import com.boxcinema.refund.dto.RefundRequestDetailDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class FnbCompensationService {

    private static final Set<String> VALID_ISSUE_TYPES = Set.of(
            "PAID_BUT_UNAVAILABLE", "WRONG_ITEM_DELIVERED", "MISSING_ITEM",
            "FAULTY_PRODUCT_QUALITY", "COMBO_COMPONENT_ISSUE");
    private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final FnbCompensationCaseRepository caseRepository;
    private final FnbPolicyConfigRepository policyConfigRepository;
    private final BookingRepository bookingRepository;
    private final BookingFoodItemRepository bookingFoodItemRepository;
    private final BookingFoodItemComponentRepository componentRepository;
    private final CinemaRepository cinemaRepository;
    private final UserRepository userRepository;
    private final RefundService refundService;
    private final CinemaRefundAuthorityService authorityService;
    private final RefundFinancialLedgerService ledgerService;
    private final UserNotificationService userNotificationService;

    @Autowired(required = false)
    private IncidentService incidentService;

    @Autowired(required = false)
    private FoodFulfillmentRepository foodFulfillmentRepository;

    @Autowired(required = false)
    private RefundDeadlineService refundDeadlineService;

    public FnbCompensationService(FnbCompensationCaseRepository caseRepository,
                                  FnbPolicyConfigRepository policyConfigRepository,
                                  BookingRepository bookingRepository,
                                  BookingFoodItemRepository bookingFoodItemRepository,
                                  BookingFoodItemComponentRepository componentRepository,
                                  CinemaRepository cinemaRepository,
                                  UserRepository userRepository,
                                  RefundService refundService,
                                  CinemaRefundAuthorityService authorityService,
                                  RefundFinancialLedgerService ledgerService,
                                  UserNotificationService userNotificationService) {
        this.caseRepository = caseRepository;
        this.policyConfigRepository = policyConfigRepository;
        this.bookingRepository = bookingRepository;
        this.bookingFoodItemRepository = bookingFoodItemRepository;
        this.componentRepository = componentRepository;
        this.cinemaRepository = cinemaRepository;
        this.userRepository = userRepository;
        this.refundService = refundService;
        this.authorityService = authorityService;
        this.ledgerService = ledgerService;
        this.userNotificationService = userNotificationService;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    public Map<String, Object> reportIssue(String bookingCode,
                                           Long bookingFoodItemId,
                                           Long bookingFoodItemComponentId,
                                           int quantity,
                                           String issueType,
                                           String note,
                                           boolean foodSafetyAlert,
                                           Long actorUserId) {
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Actor not found."));
        String cleanType = issueType != null ? issueType.trim().toUpperCase(Locale.ROOT) : "";
        if (!VALID_ISSUE_TYPES.contains(cleanType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_FNB_ISSUE_TYPE",
                    "Issue type must be PAID_BUT_UNAVAILABLE, WRONG_ITEM_DELIVERED, MISSING_ITEM, FAULTY_PRODUCT_QUALITY, or COMBO_COMPONENT_ISSUE.");
        }
        if (bookingCode == null || bookingCode.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BOOKING_CODE_REQUIRED", "Booking code is required.");
        }
        if (quantity <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_QUANTITY", "Quantity must be >= 1.");
        }
        Booking booking = bookingRepository.findByBookingCodeIgnoreCase(bookingCode.trim())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        Long cinemaId = booking.resolveCinemaId();
        if (cinemaId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CINEMA_NOT_FOUND", "Cinema could not be resolved.");
        }
        if (!"ADMIN".equalsIgnoreCase(actor.getRole())
                && (actor.getCinemaId() == null || !actor.getCinemaId().equals(cinemaId))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "BRANCH_ACCESS_DENIED",
                    "Staff/Manager cannot report F&B compensation issues for another Cinema.");
        }
        String statusUpper = booking.getBookingStatus() != null ? booking.getBookingStatus().toUpperCase(Locale.ROOT) : "";
        if (!PayoutEligibilityService.PAYOUT_ELIGIBLE_BOOKING_STATUSES.contains(statusUpper)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ORDER_NOT_PAID", "Order has not been paid/confirmed.");
        }

        // Time rule check for post-fulfillment complaints; PAID_BUT_UNAVAILABLE is always immediate
        if (!"PAID_BUT_UNAVAILABLE".equals(cleanType) && foodFulfillmentRepository != null && refundDeadlineService != null) {
            FoodFulfillment ff = foodFulfillmentRepository.findByBooking_BookingId(booking.getBookingId()).orElse(null);
            LocalDateTime fulfilledAt = ff != null ? ff.getPickedUpAt() : null;
            if (fulfilledAt != null) {
                RefundDeadlineService.DeadlineEvaluation eval = refundDeadlineService.evaluateForFnb(
                        booking, null, false, getComplaintWindowHours(), fulfilledAt, refundDeadlineService.now());
                if (eval.deadlineExceeded() && "STAFF".equalsIgnoreCase(actor.getRole())) {
                    throw new BusinessException(HttpStatus.CONFLICT, "FNB_COMPLAINT_WINDOW_EXCEEDED",
                            "The post-delivery F&B complaint window has expired; routed to Manager for exception review.");
                }
            }
        }

        String label = "F&B Item";
        boolean missingComponentPricing = false;
        if (bookingFoodItemComponentId != null) {
            BookingFoodItemComponent comp = componentRepository.findById(bookingFoodItemComponentId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "COMPONENT_NOT_FOUND", "Combo component not found."));
            if (!comp.getBooking().getBookingId().equals(booking.getBookingId())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEM_MISMATCH", "Component does not belong to booking.");
            }
            int remaining = comp.getTotalQuantity() - comp.getRefundedQuantity() - comp.getReplacementAcceptedQuantity();
            if (quantity > remaining) {
                throw new BusinessException(HttpStatus.CONFLICT, "EXCESS_QUANTITY", "Quantity exceeds remaining eligible component quantity (" + remaining + ").");
            }
            label = comp.getComponentNameSnapshot();
            if (comp.getAllocatedSubtotal() == null || comp.getAllocatedSubtotal().compareTo(BigDecimal.ZERO) <= 0) {
                missingComponentPricing = true;
            }
        } else if (bookingFoodItemId != null) {
            BookingFoodItem bfi = bookingFoodItemRepository.findById(bookingFoodItemId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FOOD_ITEM_NOT_FOUND", "Booking food item not found."));
            if (!bfi.getBooking().getBookingId().equals(booking.getBookingId())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEM_MISMATCH", "Food item does not belong to booking.");
            }
            int remaining = bfi.getQuantity() - bfi.getRefundedQuantity() - bfi.getReplacementAcceptedQuantity();
            if (quantity > remaining) {
                throw new BusinessException(HttpStatus.CONFLICT, "EXCESS_QUANTITY", "Quantity exceeds remaining eligible food quantity (" + remaining + ").");
            }
            label = bfi.getProductNameSnapshot();
            if ("COMBO".equalsIgnoreCase(bfi.getItemType()) && "COMBO_COMPONENT_ISSUE".equals(cleanType)) {
                List<BookingFoodItemComponent> comps = componentRepository.findByBookingFoodItem_Id(bfi.getId());
                if (comps.isEmpty()) {
                    missingComponentPricing = true;
                }
            }
        } else {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FNB_ITEM_REQUIRED", "Specify bookingFoodItemId or bookingFoodItemComponentId.");
        }

        FnbCompensationCase fnbCase = new FnbCompensationCase();
        fnbCase.setCaseCode("FNB-" + LocalDateTime.now().format(CODE_FMT) + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT));
        fnbCase.setCinemaId(cinemaId);
        fnbCase.setBookingId(booking.getBookingId());
        fnbCase.setBookingFoodItemId(bookingFoodItemId);
        fnbCase.setBookingFoodItemComponentId(bookingFoodItemComponentId);
        fnbCase.setAffectedItemLabel(label);
        fnbCase.setAffectedQuantity(quantity);
        fnbCase.setIssueType(cleanType);
        fnbCase.setStatus("REPORTED");
        fnbCase.setCompensationType("NONE");
        fnbCase.setFoodSafetyAlert(foodSafetyAlert);
        fnbCase.setRequiresComponentPricingInvestigation(missingComponentPricing);
        fnbCase.setReportedByUserId(actor.getUserId());
        fnbCase.setManagerNote(note != null ? note.trim() : null);

        if ((foodSafetyAlert || "FAULTY_PRODUCT_QUALITY".equals(cleanType)) && incidentService != null) {
            IncidentCreateRequestDto incReq = new IncidentCreateRequestDto();
            incReq.setCinemaId(cinemaId);
            incReq.setBookingCode(booking.getBookingCode());
            incReq.setBookingFoodItemId(bookingFoodItemId);
            incReq.setBookingFoodItemComponentId(bookingFoodItemComponentId);
            incReq.setIncidentGroup("PRODUCT_INCIDENT");
            incReq.setIncidentType(foodSafetyAlert ? "FOOD_SAFETY_QUALITY" : cleanType);
            incReq.setSeverity(foodSafetyAlert ? "HIGH" : "MEDIUM");
            incReq.setAffectedProductLabel(label);
            incReq.setAffectedQuantity(quantity);
            incReq.setTitle((foodSafetyAlert ? "[Food Safety] " : "[F&B Incident] ") + label);
            incReq.setDescription(note != null && !note.isBlank() ? note.trim() : ("F&B incident report: " + cleanType));
            IncidentResponseDto createdInc = incidentService.createIncident(incReq, actor.getUserId());
            fnbCase.setLinkedIncidentId(createdInc.getId());
        }

        fnbCase = caseRepository.save(fnbCase);
        return toCaseDto(fnbCase);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public Map<String, Object> verifyIssue(Long caseId, String verifiedIssueType, String managerNote, Long actorUserId) {
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        CinemaRefundAuthorityService.AuthorityDecision auth = authorityService.requireOperationalAuthority(
                actorUserId, fnbCase.getCinemaId(), "FNB_VERIFY_ISSUE", null);
        if (verifiedIssueType != null && !verifiedIssueType.isBlank()) {
            String clean = verifiedIssueType.trim().toUpperCase(Locale.ROOT);
            if (VALID_ISSUE_TYPES.contains(clean)) {
                fnbCase.setIssueType(clean);
            }
        }
        fnbCase.setVerifiedByManagerId(auth.actor().getUserId());
        fnbCase.setStatus("VERIFIED_UNAVAILABLE");
        if (managerNote != null && !managerNote.isBlank()) {
            fnbCase.setManagerNote(managerNote.trim());
        }
        fnbCase = caseRepository.save(fnbCase);

        Booking booking = bookingRepository.findById(fnbCase.getBookingId()).orElse(null);
        if (userNotificationService != null && booking != null && "PAID_BUT_UNAVAILABLE".equalsIgnoreCase(fnbCase.getIssueType())) {
            userNotificationService.notifyFnbUnavailable(booking, fnbCase);
        }
        return toCaseDto(fnbCase);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public Map<String, Object> rejectCase(Long caseId, String reason, Long actorUserId) {
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        authorityService.requireOperationalAuthority(actorUserId, fnbCase.getCinemaId(), "FNB_REJECT_CASE", null);
        if ("PAID_BUT_UNAVAILABLE".equalsIgnoreCase(fnbCase.getIssueType())
                && !"SUBSTITUTE_ACCEPTED".equalsIgnoreCase(fnbCase.getStatus())
                && !"REPLACEMENT_COMPLETED".equalsIgnoreCase(fnbCase.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "MANDATORY_REFUND_UNAVAILABLE_ITEM",
                    "Paid F&B items that the cinema cannot fulfill MUST be refunded or voluntarily accepted as a replacement by the customer — cannot be rejected.");
        }
        if (reason == null || reason.trim().length() < 5) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED", "Closing/rejection reason must be at least 5 characters.");
        }
        fnbCase.setStatus("CLOSED");
        fnbCase.setManagerNote(reason.trim());
        fnbCase = caseRepository.save(fnbCase);
        return toCaseDto(fnbCase);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public Map<String, Object> offerVoluntarySubstitute(Long caseId, String substituteDescription, String managerNote, Long actorUserId) {
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        authorityService.requireOperationalAuthority(actorUserId, fnbCase.getCinemaId(), "FNB_OFFER_SUBSTITUTE", null);
        if (substituteDescription == null || substituteDescription.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SUBSTITUTE_DESCRIPTION_REQUIRED",
                    "A description of the proposed replacement item is required.");
        }
        fnbCase.setOfferedSubstituteDescription(substituteDescription.trim());
        fnbCase.setStatus("SUBSTITUTE_OFFERED");
        if (managerNote != null && !managerNote.isBlank()) {
            fnbCase.setManagerNote(managerNote.trim());
        }
        fnbCase = caseRepository.save(fnbCase);

        Booking booking = bookingRepository.findById(fnbCase.getBookingId()).orElse(null);
        if (userNotificationService != null && booking != null) {
            userNotificationService.notifyFnbSubstituteOffered(booking, fnbCase);
        }
        return toCaseDto(fnbCase);
    }

    @Transactional
    public Map<String, Object> submitCustomerDecision(Long caseId, boolean acceptSubstitute, String note, Long customerUserId) {
        if (customerUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
        }
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        Booking booking = bookingRepository.findById(fnbCase.getBookingId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        if (booking.getUser() == null || !customerUserId.equals(booking.getUser().getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FNB_CASE_ACCESS_DENIED",
                    "You do not have permission to act on another customer's order.");
        }
        fnbCase.setCustomerDecision(acceptSubstitute ? "ACCEPTED_SUBSTITUTE" : "DECLINED_SUBSTITUTE");
        fnbCase.setCustomerDecisionNote(note != null ? note.trim() : null);
        fnbCase.setCustomerDecidedAt(LocalDateTime.now());
        fnbCase.setStatus(acceptSubstitute ? "SUBSTITUTE_ACCEPTED" : "SUBSTITUTE_DECLINED");
        fnbCase = caseRepository.save(fnbCase);
        return toCaseDto(fnbCase);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public Map<String, Object> scheduleReplacement(Long caseId, LocalDateTime scheduledAt, String managerNote, Long actorUserId) {
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        authorityService.requireOperationalAuthority(actorUserId, fnbCase.getCinemaId(), "FNB_SCHEDULE_REPLACEMENT", null);
        if ("PAID_BUT_UNAVAILABLE".equalsIgnoreCase(fnbCase.getIssueType())
                && !"SUBSTITUTE_ACCEPTED".equalsIgnoreCase(fnbCase.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "SUBSTITUTE_ACCEPTANCE_REQUIRED",
                    "Cannot force replacement: customer has not voluntarily accepted the proposed replacement.");
        }
        fnbCase.setStatus("REPLACEMENT_SCHEDULED");
        fnbCase.setReplacementScheduledAt(scheduledAt != null ? scheduledAt : LocalDateTime.now().plusMinutes(15));
        if (managerNote != null && !managerNote.isBlank()) {
            fnbCase.setManagerNote(managerNote.trim());
        }
        fnbCase = caseRepository.save(fnbCase);

        Booking booking = bookingRepository.findById(fnbCase.getBookingId()).orElse(null);
        if (userNotificationService != null && booking != null) {
            userNotificationService.notifyFnbReplacementScheduled(booking, fnbCase);
        }
        return toCaseDto(fnbCase);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public Map<String, Object> confirmReplacementCompleted(Long caseId, String managerNote, Long actorUserId) {
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        CinemaRefundAuthorityService.AuthorityDecision auth = authorityService.requireOperationalAuthority(
                actorUserId, fnbCase.getCinemaId(), "FNB_CONFIRM_REPLACEMENT", null);
        if ("MANDATORY_REFUND_CREATED".equalsIgnoreCase(fnbCase.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_COMPENSATION_FORBIDDEN",
                    "This case has already been escalated to mandatory refund; cannot issue a duplicate replacement.");
        }
        if ("PAID_BUT_UNAVAILABLE".equalsIgnoreCase(fnbCase.getIssueType())
                && !Set.of("SUBSTITUTE_ACCEPTED", "REPLACEMENT_SCHEDULED").contains(fnbCase.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "SUBSTITUTE_ACCEPTANCE_REQUIRED",
                    "Out-of-stock items can only be confirmed for replacement once the customer has voluntarily chosen the replacement.");
        }

        long compensatedValueVnd = 0L;
        if (fnbCase.getBookingFoodItemComponentId() != null) {
            BookingFoodItemComponent comp = componentRepository.findByIdForUpdate(fnbCase.getBookingFoodItemComponentId())
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "COMPONENT_NOT_FOUND", "Combo component not found."));
            int remaining = comp.getTotalQuantity() - comp.getRefundedQuantity() - comp.getReplacementAcceptedQuantity();
            if (fnbCase.getAffectedQuantity() > remaining) {
                throw new BusinessException(HttpStatus.CONFLICT, "EXCESS_QUANTITY", "Insufficient remaining quantity for replacement.");
            }
            comp.setReplacementAcceptedQuantity(comp.getReplacementAcceptedQuantity() + fnbCase.getAffectedQuantity());
            comp.setDeliveryStatus("EXCHANGED");
            componentRepository.save(comp);
            compensatedValueVnd = comp.getTotalQuantity() > 0
                    ? PurchaseSnapshotService.toVndLong(comp.getNetPaidAmount()) * fnbCase.getAffectedQuantity() / comp.getTotalQuantity()
                    : 0L;
        } else if (fnbCase.getBookingFoodItemId() != null) {
            BookingFoodItem bfi = bookingFoodItemRepository.findByIdForUpdate(fnbCase.getBookingFoodItemId())
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FOOD_ITEM_NOT_FOUND", "Food item not found."));
            int remaining = bfi.getQuantity() - bfi.getRefundedQuantity() - bfi.getReplacementAcceptedQuantity();
            if (fnbCase.getAffectedQuantity() > remaining) {
                throw new BusinessException(HttpStatus.CONFLICT, "EXCESS_QUANTITY", "Insufficient remaining quantity for replacement.");
            }
            bfi.setReplacementAcceptedQuantity(bfi.getReplacementAcceptedQuantity() + fnbCase.getAffectedQuantity());
            bfi.setDeliveryStatus("EXCHANGED");
            bookingFoodItemRepository.save(bfi);
            compensatedValueVnd = bfi.getQuantity() > 0
                    ? PurchaseSnapshotService.toVndLong(bfi.getNetPaidAmount()) * fnbCase.getAffectedQuantity() / bfi.getQuantity()
                    : 0L;
        }

        fnbCase.setStatus("REPLACEMENT_COMPLETED");
        fnbCase.setCompensationType("REPLACEMENT_OR_REDELIVERY");
        fnbCase.setReplacementCompletedAt(LocalDateTime.now());
        if (managerNote != null && !managerNote.isBlank()) {
            fnbCase.setManagerNote(managerNote.trim());
        }
        fnbCase = caseRepository.save(fnbCase);

        if (ledgerService != null) {
            ledgerService.recordEntry(
                    "REPLACEMENT_OR_REDELIVERY",
                    "FNB_REPLACEMENT:" + fnbCase.getId(),
                    fnbCase.getCinemaId(),
                    fnbCase.getBookingId(),
                    null,
                    fnbCase.getId(),
                    null, null,
                    auth.actor(),
                    compensatedValueVnd,
                    0L, 0L,
                    Map.of("caseCode", fnbCase.getCaseCode(), "label", fnbCase.getAffectedItemLabel(), "qty", fnbCase.getAffectedQuantity())
            );
        }

        Booking booking = bookingRepository.findById(fnbCase.getBookingId()).orElse(null);
        if (userNotificationService != null && booking != null) {
            userNotificationService.notifyFnbReplacementCompleted(booking, fnbCase);
        }
        return toCaseDto(fnbCase);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public Map<String, Object> triggerMandatoryRefund(Long caseId,
                                                      String toBin,
                                                      String toAccountNumber,
                                                      String bankAccountName,
                                                      String managerNote,
                                                      String documentedExceptionReason,
                                                      Long actorUserId) {
        FnbCompensationCase fnbCase = caseRepository.findByIdForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FNB_CASE_NOT_FOUND", "F&B case not found."));
        authorityService.requireOperationalAuthority(actorUserId, fnbCase.getCinemaId(), "FNB_TRIGGER_MANDATORY_REFUND", null);
        if ("REPLACEMENT_COMPLETED".equalsIgnoreCase(fnbCase.getStatus())
                && (documentedExceptionReason == null || documentedExceptionReason.isBlank())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_COMPENSATION_FORBIDDEN",
                    "Replacement has already been completed; cannot issue a duplicate refund for the same issue without a recorded exception reason.");
        }
        if (fnbCase.getLinkedRefundRequestId() != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "REFUND_ALREADY_LINKED",
                    "This F&B case is already linked to refund request #" + fnbCase.getLinkedRefundRequestId());
        }
        if (fnbCase.isRequiresComponentPricingInvestigation() && (managerNote == null || managerNote.isBlank())) {
            throw new BusinessException(HttpStatus.CONFLICT, "COMPONENT_PRICING_INVESTIGATION_REQUIRED",
                    "Combo component price configuration is missing: Manager must document the pricing investigation basis before creating a refund.");
        }
        Booking booking = bookingRepository.findById(fnbCase.getBookingId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));

        PublicRefundSubmitRequestDto submitDto = new PublicRefundSubmitRequestDto();
        submitDto.setOrderCode(booking.getBookingCode());
        String email = booking.getUser() != null && booking.getUser().getEmail() != null
                ? booking.getUser().getEmail() : booking.getGuestEmail();
        submitDto.setPurchaseEmail(email);
        submitDto.setReasonCategory("PAID_BUT_UNAVAILABLE".equalsIgnoreCase(fnbCase.getIssueType())
                ? "FNB_PAID_BUT_UNAVAILABLE" : fnbCase.getIssueType());
        submitDto.setDescription("F&B Compensation (" + fnbCase.getCaseCode() + "): " + fnbCase.getAffectedItemLabel()
                + (managerNote != null && !managerNote.isBlank() ? " — " + managerNote.trim() : ""));
        submitDto.setToBin(toBin);
        submitDto.setToAccountNumber(toAccountNumber);
        submitDto.setConfirmAccountNumber(toAccountNumber);
        submitDto.setBankAccountName(bankAccountName);

        PublicRefundSubmitRequestDto.RequestedItemDto item = new PublicRefundSubmitRequestDto.RequestedItemDto();
        if (fnbCase.getBookingFoodItemComponentId() != null) {
            item.setItemKind("COMBO_COMPONENT");
            item.setTargetId(fnbCase.getBookingFoodItemComponentId());
        } else {
            item.setItemKind("FOOD_ITEM");
            item.setTargetId(fnbCase.getBookingFoodItemId());
        }
        item.setQuantity(fnbCase.getAffectedQuantity());
        submitDto.setItems(List.of(item));

        RefundRequestDetailDto createdRefund = refundService.submitStaffRefundRequest(submitDto, actorUserId, "127.0.0.1");
        fnbCase.setLinkedRefundRequestId(createdRefund.getId());
        fnbCase.setStatus("MANDATORY_REFUND_CREATED");
        fnbCase.setCompensationType("CASH_REFUND");
        if (documentedExceptionReason != null && !documentedExceptionReason.isBlank()) {
            fnbCase.setDocumentedExceptionReason(documentedExceptionReason.trim());
        }
        if (managerNote != null && !managerNote.isBlank()) {
            fnbCase.setManagerNote(managerNote.trim());
        }
        fnbCase = caseRepository.save(fnbCase);

        Map<String, Object> out = toCaseDto(fnbCase);
        out.put("refundRequest", createdRefund);
        return out;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    public List<Map<String, Object>> listCasesForActor(Long actorUserId, String statusFilter) {
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Actor not found."));
        List<FnbCompensationCase> rows = "ADMIN".equalsIgnoreCase(actor.getRole())
                ? caseRepository.findAllByOrderByCreatedAtDescIdDesc()
                : (actor.getCinemaId() != null ? caseRepository.findByCinemaIdOrderByCreatedAtDescIdDesc(actor.getCinemaId()) : List.of());
        String st = (statusFilter != null && !statusFilter.isBlank()) ? statusFilter.trim().toUpperCase(Locale.ROOT) : null;
        return rows.stream()
                .filter(c -> st == null || st.equalsIgnoreCase(c.getStatus()))
                .map(this::toCaseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCasesForCustomer(Long customerUserId) {
        if (customerUserId == null) {
            return List.of();
        }
        Set<Long> myBookingIds = new HashSet<>();
        for (Booking b : bookingRepository.findByUser_UserIdOrderByBookedAtDesc(customerUserId)) {
            myBookingIds.add(b.getBookingId());
        }
        if (myBookingIds.isEmpty()) {
            return List.of();
        }
        return caseRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .filter(c -> myBookingIds.contains(c.getBookingId()))
                .map(this::toCaseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public int getComplaintWindowHours() {
        return policyConfigRepository.findByConfigKey("FNB_COMPLAINT_WINDOW_HOURS")
                .map(cfg -> {
                    try {
                        return Math.max(1, Integer.parseInt(cfg.getConfigValue().trim()));
                    } catch (Exception ex) {
                        return 24;
                    }
                })
                .orElse(24);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateComplaintWindowHours(int hours, Long adminUserId) {
        if (hours < 1 || hours > 720) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_HOURS", "Complaint window hours must be between 1 and 720.");
        }
        FnbPolicyConfig cfg = policyConfigRepository.findByConfigKey("FNB_COMPLAINT_WINDOW_HOURS")
                .orElseGet(() -> {
                    FnbPolicyConfig n = new FnbPolicyConfig();
                    n.setConfigKey("FNB_COMPLAINT_WINDOW_HOURS");
                    n.setDescription("Post-fulfillment F&B complaint window in hours.");
                    return n;
                });
        cfg.setConfigValue(String.valueOf(hours));
        cfg.setUpdatedByAdminId(adminUserId);
        cfg = policyConfigRepository.save(cfg);
        return Map.of(
                "configKey", cfg.getConfigKey(),
                "complaintWindowHours", Integer.parseInt(cfg.getConfigValue()),
                "description", cfg.getDescription() != null ? cfg.getDescription() : "",
                "updatedAt", cfg.getUpdatedAt()
        );
    }

    public Map<String, Object> toCaseDto(FnbCompensationCase c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("caseCode", c.getCaseCode());
        m.put("cinemaId", c.getCinemaId());
        cinemaRepository.findById(c.getCinemaId()).ifPresent(cin -> m.put("cinemaName", cin.getCinemaName()));
        m.put("bookingId", c.getBookingId());
        bookingRepository.findById(c.getBookingId()).ifPresent(b -> m.put("bookingCode", b.getBookingCode()));
        m.put("bookingFoodItemId", c.getBookingFoodItemId());
        m.put("bookingFoodItemComponentId", c.getBookingFoodItemComponentId());
        m.put("affectedItemLabel", c.getAffectedItemLabel());
        m.put("affectedQuantity", c.getAffectedQuantity());
        m.put("issueType", c.getIssueType());
        m.put("status", c.getStatus());
        m.put("compensationType", c.getCompensationType());
        m.put("offeredSubstituteDescription", c.getOfferedSubstituteDescription());
        m.put("customerDecision", c.getCustomerDecision());
        m.put("customerDecisionNote", c.getCustomerDecisionNote());
        m.put("customerDecidedAt", c.getCustomerDecidedAt());
        m.put("replacementScheduledAt", c.getReplacementScheduledAt());
        m.put("replacementCompletedAt", c.getReplacementCompletedAt());
        m.put("foodSafetyAlert", c.isFoodSafetyAlert());
        m.put("requiresComponentPricingInvestigation", c.isRequiresComponentPricingInvestigation());
        m.put("linkedRefundRequestId", c.getLinkedRefundRequestId());
        m.put("linkedIncidentId", c.getLinkedIncidentId());
        m.put("documentedExceptionReason", c.getDocumentedExceptionReason());
        m.put("managerNote", c.getManagerNote());
        m.put("createdAt", c.getCreatedAt());
        m.put("updatedAt", c.getUpdatedAt());
        return m;
    }
}
