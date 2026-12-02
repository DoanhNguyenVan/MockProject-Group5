package com.boxcinema.refund.service;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import com.boxcinema.refund.dto.RefundRequestDetailDto;
import com.boxcinema.refund.dto.RefundReviewRequestDto;
import com.boxcinema.refund.dto.ScreeningCancellationDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Screening Cancellation Incident & Controlled Bulk Refund Workflow Service.
 * Reuses CinemaRefundAuthorityService, RefundService, PayoutEligibilityService,
 * PurchaseSnapshotService, RefundEmailService, UserNotificationService, and EmailOutbox.
 */
@Service
public class ScreeningCancellationService {

    private static final Logger log = LoggerFactory.getLogger(ScreeningCancellationService.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Set<String> ALLOWED_INCIDENT_TYPES = Set.of("SHOWTIME_CANCELLED", "UNABLE_TO_SCREEN");
    private static final Set<String> PAID_BOOKING_STATUSES = Set.of(
            "CONFIRMED", "PAID", "PARTIALLY_REFUNDED", "PAID_SEAT_CONFLICT", "PAYMENT_RECONCILED_FOR_REFUND"
    );
    private static final Set<String> ACTIVE_REFUND_STATUSES = Set.of(
            "PENDING_REVIEW", "UNDER_VERIFICATION", "MORE_INFO_REQUIRED", "VERIFIED",
            "ESCALATED_TO_ADMIN", "AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED",
            "PAYOUT_PROCESSING", "APPROVED", "PARTIALLY_APPROVED", "PAYOUT_FAILED"
    );
    private static final Set<String> COMPLETED_REFUND_STATUSES = Set.of("PAYOUT_SUCCEEDED", "COMPLETED");

    private final IncidentReportRepository incidentRepository;
    private final IncidentAffectedShowtimeRepository affectedShowtimeRepository;
    private final IncidentAffectedBookingRepository affectedBookingRepository;
    private final CinemaRepository cinemaRepository;
    private final ShowtimeRepository showtimeRepository;
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BookingFoodItemRepository bookingFoodItemRepository;
    private final BookingFoodItemComponentRepository componentRepository;
    private final FoodFulfillmentRepository foodFulfillmentRepository;
    private final PaymentRepository paymentRepository;
    private final OrderVoucherRedemptionRepository voucherRedemptionRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final RefundRequestItemRepository refundRequestItemRepository;
    private final RefundApprovalHistoryRepository historyRepository;
    private final RefundAuditLogRepository auditLogRepository;
    private final PayOsPayoutTransactionRepository payoutRepository;
    private final VoucherRecoveryRepository voucherRecoveryRepository;
    private final EmailOutboxRepository emailOutboxRepository;
    private final UserRepository userRepository;
    private final CustomerBankAccountRepository customerBankAccountRepository;
    private final CinemaRefundAuthorityService cinemaRefundAuthorityService;
    private final RefundService refundService;
    private final PurchaseSnapshotService snapshotService;
    private final RefundApprovalTxService approvalTxService;
    private final PayoutEligibilityService payoutEligibilityService;
    private final RefundEmailService refundEmailService;
    private final UserNotificationService userNotificationService;
    private final RefundFinancialLedgerService ledgerService;
    private final TransactionTemplate txTemplate;
    private final TransactionTemplate requiresNewTxTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    public ScreeningCancellationService(
            IncidentReportRepository incidentRepository,
            IncidentAffectedShowtimeRepository affectedShowtimeRepository,
            IncidentAffectedBookingRepository affectedBookingRepository,
            CinemaRepository cinemaRepository,
            ShowtimeRepository showtimeRepository,
            BookingRepository bookingRepository,
            TicketRepository ticketRepository,
            BookingSeatRepository bookingSeatRepository,
            BookingFoodItemRepository bookingFoodItemRepository,
            BookingFoodItemComponentRepository componentRepository,
            FoodFulfillmentRepository foodFulfillmentRepository,
            PaymentRepository paymentRepository,
            OrderVoucherRedemptionRepository voucherRedemptionRepository,
            RefundRequestRepository refundRequestRepository,
            RefundRequestItemRepository refundRequestItemRepository,
            RefundApprovalHistoryRepository historyRepository,
            RefundAuditLogRepository auditLogRepository,
            PayOsPayoutTransactionRepository payoutRepository,
            VoucherRecoveryRepository voucherRecoveryRepository,
            EmailOutboxRepository emailOutboxRepository,
            UserRepository userRepository,
            CustomerBankAccountRepository customerBankAccountRepository,
            CinemaRefundAuthorityService cinemaRefundAuthorityService,
            RefundService refundService,
            PurchaseSnapshotService snapshotService,
            RefundApprovalTxService approvalTxService,
            PayoutEligibilityService payoutEligibilityService,
            RefundEmailService refundEmailService,
            UserNotificationService userNotificationService,
            RefundFinancialLedgerService ledgerService,
            PlatformTransactionManager txManager) {
        this.incidentRepository = incidentRepository;
        this.affectedShowtimeRepository = affectedShowtimeRepository;
        this.affectedBookingRepository = affectedBookingRepository;
        this.cinemaRepository = cinemaRepository;
        this.showtimeRepository = showtimeRepository;
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.bookingFoodItemRepository = bookingFoodItemRepository;
        this.componentRepository = componentRepository;
        this.foodFulfillmentRepository = foodFulfillmentRepository;
        this.paymentRepository = paymentRepository;
        this.voucherRedemptionRepository = voucherRedemptionRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.refundRequestItemRepository = refundRequestItemRepository;
        this.historyRepository = historyRepository;
        this.auditLogRepository = auditLogRepository;
        this.payoutRepository = payoutRepository;
        this.voucherRecoveryRepository = voucherRecoveryRepository;
        this.emailOutboxRepository = emailOutboxRepository;
        this.userRepository = userRepository;
        this.customerBankAccountRepository = customerBankAccountRepository;
        this.cinemaRefundAuthorityService = cinemaRefundAuthorityService;
        this.refundService = refundService;
        this.snapshotService = snapshotService;
        this.approvalTxService = approvalTxService;
        this.payoutEligibilityService = payoutEligibilityService;
        this.refundEmailService = refundEmailService;
        this.userNotificationService = userNotificationService;
        this.ledgerService = ledgerService;
        this.txTemplate = new TransactionTemplate(txManager);
        TransactionTemplate rn = new TransactionTemplate(txManager);
        rn.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.requiresNewTxTemplate = rn;
    }

    // -------------------------------------------------------------------------
    // Internal calculation record
    // -------------------------------------------------------------------------

    private record FnbEvaluationResult(
            String caseClassification,
            String foodFulfillmentStatus,
            List<RefundRequestItem> candidateFnbItems,
            List<BookingFoodItem> eligibleFoodEntities,
            List<BookingFoodItem> excludedDeliveredFoodEntities,
            List<FoodFulfillment> fulfillmentsToCancel,
            BigDecimal fnbEligibleCashVnd,
            BigDecimal fnbEligibleVoucherVnd,
            BigDecimal internalWasteCostVnd,
            String exclusionNote
    ) {}

    private record BookingImpactCalc(
            Booking booking,
            boolean paidEligible,
            boolean alreadyFullyRefunded,
            RefundRequest existingActiveRefund,
            List<Ticket> eligibleTickets,
            FnbEvaluationResult fnbEval,
            BigDecimal ticketCashVnd,
            BigDecimal ticketVoucherVnd,
            BigDecimal totalCashVnd,
            BigDecimal totalVoucherVnd,
            boolean bankDetailsAvailable,
            String maskedBankAccount
    ) {}

    // -------------------------------------------------------------------------
    // 1. Showtime Lookup & Live Impact Preview
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AffectedShowtimeSummaryDto> listShowtimesForCinema(Long cinemaId, Long actorUserId) {
        User actor = cinemaRefundAuthorityService.requireManagerOrAdminReadAccess(actorUserId, cinemaId);
        Long targetCinemaId = cinemaId != null ? cinemaId : actor.getCinemaId();
        List<Showtime> showtimes = showtimeRepository.findAllForAdmin(targetCinemaId);
        List<AffectedShowtimeSummaryDto> out = new ArrayList<>();
        for (Showtime st : showtimes) {
            out.add(toShowtimeSummary(st, null));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public ScreeningCancellationImpactPreviewDto previewScreeningCancellationImpact(
            Long cinemaId, List<Long> showtimeIds, Long actorUserId) {
        if (cinemaId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CINEMA_REQUIRED", "Please select a cinema.");
        }
        cinemaRefundAuthorityService.validateOperationalAuthorityReadOnly(actorUserId, cinemaId, "PREVIEW_SHOWTIME_CANCELLATION");
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));
        List<Showtime> selectedShowtimes = validateAndLoadShowtimesForCinema(cinemaId, showtimeIds);

        List<Long> stIds = selectedShowtimes.stream().map(Showtime::getShowtimeId).toList();
        List<Booking> bookings = bookingRepository.findByShowtime_ShowtimeIdInOrderByBookedAtAsc(stIds);

        ScreeningCancellationImpactPreviewDto preview = new ScreeningCancellationImpactPreviewDto();
        preview.setCinemaId(cinema.getCinemaId());
        preview.setCinemaName(cinema.getCinemaName());
        for (Showtime st : selectedShowtimes) {
            preview.getAffectedShowtimes().add(toShowtimeSummary(st, null));
        }
        preview.setAffectedShowtimesCount(selectedShowtimes.size());

        Set<String> distinctCustomers = new HashSet<>();
        int affectedBookings = 0;
        int totalTickets = 0;
        int totalFnb = 0;
        int caseACount = 0;
        int caseBCount = 0;
        int caseCExcludedCount = 0;
        int excludedUnpaid = 0;
        int excludedAlreadyRefunded = 0;
        int newRefundsToCreate = 0;
        int existingActiveLinks = 0;
        BigDecimal ticketCashTotal = BigDecimal.ZERO;
        BigDecimal fnbCashTotal = BigDecimal.ZERO;
        BigDecimal voucherTotal = BigDecimal.ZERO;
        BigDecimal wasteTotal = BigDecimal.ZERO;

        for (Booking b : bookings) {
            BookingImpactCalc calc = evaluateBookingImpact(b);
            if (!calc.paidEligible()) {
                excludedUnpaid++;
                continue;
            }
            if (calc.alreadyFullyRefunded()) {
                excludedAlreadyRefunded++;
                continue;
            }
            affectedBookings++;
            String custKey = b.getUser() != null ? "U:" + b.getUser().getUserId()
                    : "E:" + (b.getGuestEmail() != null ? b.getGuestEmail().toLowerCase(Locale.ROOT) : b.getBookingId());
            distinctCustomers.add(custKey);

            totalTickets += calc.eligibleTickets().size();
            totalFnb += calc.fnbEval().eligibleFoodEntities().size();
            caseCExcludedCount += calc.fnbEval().excludedDeliveredFoodEntities().size();
            String fnbCase = calc.fnbEval().caseClassification();
            if ("UNPREPARED".equals(fnbCase)) caseACount++;
            else if ("PREPARED_UNDELIVERED".equals(fnbCase)) caseBCount++;
            else if ("MIXED_PARTIAL".equals(fnbCase)) {
                caseACount++;
                caseBCount++;
            }

            if (calc.existingActiveRefund() != null) {
                existingActiveLinks++;
            } else {
                newRefundsToCreate++;
            }

            ticketCashTotal = ticketCashTotal.add(calc.ticketCashVnd());
            fnbCashTotal = fnbCashTotal.add(calc.fnbEval().fnbEligibleCashVnd());
            voucherTotal = voucherTotal.add(calc.totalVoucherVnd());
            wasteTotal = wasteTotal.add(calc.fnbEval().internalWasteCostVnd());

            preview.getBookings().add(toAffectedBookingPreviewDto(calc));
        }

        preview.setAffectedPaidBookingsCount(affectedBookings);
        preview.setAffectedCustomersCount(distinctCustomers.size());
        preview.setAffectedTicketsCount(totalTickets);
        preview.setAffectedFnbItemsCount(totalFnb);
        preview.setFnbCaseACount(caseACount);
        preview.setFnbCaseBCount(caseBCount);
        preview.setFnbCaseCDeliveredExcludedCount(caseCExcludedCount);
        preview.setExcludedUnpaidBookingsCount(excludedUnpaid);
        preview.setExcludedAlreadyRefundedCount(excludedAlreadyRefunded);
        preview.setNewRefundCasesToCreateCount(newRefundsToCreate);
        preview.setExistingActiveRefundCasesToLinkCount(existingActiveLinks);
        preview.setEstimatedTicketCashVnd(ticketCashTotal);
        preview.setEstimatedFnbCashVnd(fnbCashTotal);
        preview.setEstimatedTotalCashRefundVnd(ticketCashTotal.add(fnbCashTotal));
        preview.setEstimatedVoucherRestoreVnd(voucherTotal);
        preview.setEstimatedInternalWasteCostVnd(wasteTotal);
        return preview;
    }

    // -------------------------------------------------------------------------
    // 2. Create & Confirm Official Screening Cancellation Incident + Dispatch Notices
    // -------------------------------------------------------------------------

    @Transactional
    public IncidentMonitoringDashboardDto createAndConfirmCancellationIncident(
            CreateScreeningCancellationRequestDto req, Long actorUserId) {
        if (req == null || req.getCinemaId() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CINEMA_REQUIRED", "Please select the cinema where the incident occurred.");
        }
        User actor = cinemaRefundAuthorityService.requireOperationalAuthority(
                actorUserId, req.getCinemaId(), "CREATE_CONFIRM_SHOWTIME_CANCELLATION", null).actor();
        String role = upper(actor.getRole());
        if ("STAFF".equals(role)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "STAFF_CANNOT_CONFIRM_OFFICIAL_INCIDENT",
                    "Staff members do not have permission to confirm an official showtime cancellation incident.");
        }

        String incidentType = upper(req.getIncidentType());
        if (incidentType.isBlank()) incidentType = "SHOWTIME_CANCELLED";
        if (!ALLOWED_INCIDENT_TYPES.contains(incidentType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_INCIDENT_TYPE",
                    "Invalid incident type. Only SHOWTIME_CANCELLED or UNABLE_TO_SCREEN are accepted.");
        }

        Cinema cinema = cinemaRepository.findById(req.getCinemaId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CINEMA_NOT_FOUND", "Cinema not found."));
        List<Showtime> selectedShowtimes = validateAndLoadShowtimesForCinema(cinema.getCinemaId(), req.getShowtimeIds());
        LocalDateTime now = LocalDateTime.now();

        String explanation = req.getCustomerFacingExplanation() != null ? req.getCustomerFacingExplanation().trim() : "";
        String title = (req.getTitle() != null && !req.getTitle().isBlank())
                ? req.getTitle().trim()
                : ("Showtime Cancellation at " + cinema.getCinemaName());
        String description = (req.getDescription() != null && !req.getDescription().isBlank())
                ? req.getDescription().trim()
                : (!explanation.isBlank() ? explanation : title);

        IncidentReport incident = new IncidentReport();
        incident.setIncidentCode("INC-SC-" + now.format(CODE_FMT) + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        incident.setCinema(cinema);
        incident.setShowtime(selectedShowtimes.get(0));
        incident.setRoomId(req.getRoomId() != null ? req.getRoomId()
                : (selectedShowtimes.get(0).getRoom() != null ? selectedShowtimes.get(0).getRoom().getRoomId() : null));
        incident.setIncidentGroup("CINEMA_INCIDENT");
        incident.setIncidentType(incidentType);
        incident.setSeverity(req.getSeverity() != null && !req.getSeverity().isBlank() ? upper(req.getSeverity()) : "HIGH");
        incident.setTitle(title);
        incident.setDescription(description);
        incident.setEvidenceUrl(req.getEvidenceUrl());
        incident.setOccurredAt(req.getDiscoveredAt() != null ? req.getDiscoveredAt() : now);
        incident.setDiscoveredAt(req.getDiscoveredAt() != null ? req.getDiscoveredAt() : now);
        incident.setConfirmedAt(req.getConfirmedAt() != null ? req.getConfirmedAt() : now);
        incident.setConfirmedByUserId(actor.getUserId());
        incident.setCustomerFacingExplanation(!explanation.isBlank() ? explanation : description);
        incident.setResponsibleDepartment(req.getResponsibleDepartment() != null && !req.getResponsibleDepartment().isBlank()
                ? req.getResponsibleDepartment().trim() : "Cinema / Technical Operations");
        incident.setCauseClassification(req.getCauseClassification() != null && !req.getCauseClassification().isBlank()
                ? upper(req.getCauseClassification()) : "EQUIPMENT_FAILURE");
        incident.setReportedByStaff(actor);
        incident.setManagerVerifiedBy(actor);
        incident.setManagerDecision("VERIFIED");
        incident.setManagerNote(req.getInternalNotes() != null ? req.getInternalNotes().trim() : "Confirmed Official Showtime Cancellation");
        incident.setManagerFindings(req.getInternalNotes());
        incident.setManagerDecidedAt(now);
        incident.setStatus("VERIFIED");
        incident.setFinalConclusion("VERIFIED_FAULT_CINEMA");
        incident.setCustomerNotifiedAt(now);
        incident.setFirstNoticeSentAt(now);
        incident.setUpdatedBy(actor.getUserId());
        incident.setMassIncidentLifecycleStatus("CONFIRMED");

        LocalDateTime earliestStart = selectedShowtimes.stream()
                .map(Showtime::getStartAt)
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .orElse(null);
        if (earliestStart != null) {
            long mins = Duration.between(now, earliestStart).toMinutes();
            incident.setNoticeMinutesBeforeShowtime((int) Math.max(Integer.MIN_VALUE / 2, Math.min(Integer.MAX_VALUE / 2, mins)));
        }
        incident = incidentRepository.saveAndFlush(incident);

        List<Long> stIds = new ArrayList<>();
        for (Showtime st : selectedShowtimes) {
            stIds.add(st.getShowtimeId());
            IncidentAffectedShowtime link = new IncidentAffectedShowtime();
            link.setIncidentReport(incident);
            link.setShowtime(st);
            link.setCinemaId(cinema.getCinemaId());
            link.setMovieId(st.getMovie() != null ? st.getMovie().getMovieId() : null);
            link.setRoomId(st.getRoom() != null ? st.getRoom().getRoomId() : null);
            link.setScheduledStartAt(st.getStartAt());
            link.setScheduledEndAt(st.getEndAt());
            link.setPreviousShowtimeStatus(st.getStatus());
            link.setCancelledAt(now);
            affectedShowtimeRepository.save(link);

            if (!"CANCELLED".equalsIgnoreCase(st.getStatus())) {
                st.setStatus("CANCELLED");
                showtimeRepository.save(st);
            }
        }

        List<Booking> candidateBookings = bookingRepository.findByShowtime_ShowtimeIdInOrderByBookedAtAsc(stIds);
        BigDecimal totalInternalWaste = BigDecimal.ZERO;
        List<IncidentAffectedBooking> affectedLinks = new ArrayList<>();
        int queuedEmails = 0;

        for (Booking b : candidateBookings) {
            BookingImpactCalc calc = evaluateBookingImpact(b);
            if (!calc.paidEligible() || calc.alreadyFullyRefunded()) {
                continue;
            }
            // Cancel unprepared / prepared-not-delivered F&B fulfillment (Case A / Case B) without touching delivered (Case C)
            for (FoodFulfillment ff : calc.fnbEval().fulfillmentsToCancel()) {
                String prevFfStatus = upper(ff.getStatus());
                ff.setStatus("CANCELLED");
                String wasteNote = ("PREPARING".equals(prevFfStatus) || "READY".equals(prevFfStatus))
                        ? "Cancelled due to Showtime Cancellation Incident " + incident.getIncidentCode() + " (Prepared/Not Handed Over — internal waste recorded)"
                        : "Cancelled due to Showtime Cancellation Incident " + incident.getIncidentCode() + " (Unprepared)";
                ff.setNote(wasteNote);
                foodFulfillmentRepository.save(ff);
            }

            totalInternalWaste = totalInternalWaste.add(calc.fnbEval().internalWasteCostVnd());

            IncidentAffectedBooking iab = new IncidentAffectedBooking();
            iab.setIncidentReport(incident);
            iab.setBooking(b);
            iab.setShowtimeId(b.getShowtime().getShowtimeId());
            iab.setRefundRequest(calc.existingActiveRefund());
            iab.setTicketCount(calc.eligibleTickets().size());
            iab.setTicketEligibleCashVnd(calc.ticketCashVnd());
            iab.setFnbEligibleCashVnd(calc.fnbEval().fnbEligibleCashVnd());
            iab.setEligibleVoucherVnd(calc.totalVoucherVnd());
            iab.setFnbFulfillmentCase(calc.fnbEval().caseClassification());
            iab.setInternalWasteCostVnd(calc.fnbEval().internalWasteCostVnd());
            iab.setExclusionNote(calc.fnbEval().exclusionNote());
            iab = affectedBookingRepository.save(iab);
            affectedLinks.add(iab);
        }

        incident.setInternalWasteCostVnd(totalInternalWaste.setScale(2, RoundingMode.HALF_UP));
        incident = incidentRepository.save(incident);

        boolean autoGenerate = !Boolean.FALSE.equals(req.getAutoGenerateRefundCases());
        if (autoGenerate && !affectedLinks.isEmpty()) {
            generateBulkRefundCasesForIncidentInternal(incident, affectedLinks, actor);
        }

        // Dispatch individualized notifications + EmailOutbox (email errors NEVER abort confirmation)
        for (IncidentAffectedBooking iab : affectedLinks) {
            Booking b = iab.getBooking();
            BookingImpactCalc calc = evaluateBookingImpact(b);
            RefundRequest linkedRefund = iab.getRefundRequest();
            try {
                if (b.getUser() != null) {
                    userNotificationService.notifyShowtimeCancelled(
                            b.getUser(), incident, b, linkedRefund, calc.totalCashVnd(), calc.totalVoucherVnd());
                }
            } catch (Exception ex) {
                log.warn("Showtime cancellation in-app notification skipped for booking {}: {}", b.getBookingCode(), ex.getMessage());
            }
            try {
                EmailOutbox outbox = refundEmailService.enqueueShowtimeCancellationNoticeEmail(
                        incident,
                        b,
                        linkedRefund,
                        calc.eligibleTickets(),
                        calc.fnbEval().eligibleFoodEntities(),
                        calc.fnbEval().excludedDeliveredFoodEntities(),
                        iab.getTicketEligibleCashVnd(),
                        iab.getFnbEligibleCashVnd(),
                        iab.getEligibleVoucherVnd(),
                        iab.getFnbFulfillmentCase(),
                        calc.bankDetailsAvailable());
                if (outbox != null) {
                    iab.setEmailOutboxId(outbox.getId());
                    iab.setCustomerNotifiedAt(now);
                    affectedBookingRepository.save(iab);
                    queuedEmails++;
                }
            } catch (Exception ex) {
                log.warn("Showtime cancellation email outbox enqueue failed for booking {}: {}", b.getBookingCode(), ex.getMessage());
            }
        }

        if (queuedEmails > 0) {
            incident.setMassIncidentLifecycleStatus(autoGenerate && !affectedLinks.isEmpty() ? "REFUND_CASES_GENERATED" : "NOTICE_QUEUED");
        }
        recomputeIncidentLifecycle(incident);
        incidentRepository.save(incident);

        recordMassIncidentAudit("MASS_INCIDENT_CONFIRMED", incident.getId(), actor, cinema.getCinemaId(), Map.of(
                "incidentCode", incident.getIncidentCode(),
                "incidentType", incident.getIncidentType(),
                "showtimeIds", stIds,
                "affectedBookings", affectedLinks.size(),
                "queuedEmails", queuedEmails,
                "internalWasteCostVnd", totalInternalWaste.longValue()
        ));

        return getIncidentMonitoringDashboard(incident.getId(), actorUserId);
    }

    // -------------------------------------------------------------------------
    // 3. Idempotent Per-Booking Refund Case Generation
    // -------------------------------------------------------------------------

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> generateBulkRefundCasesForIncident(Long incidentId, Long actorUserId) {
        IncidentReport incident = incidentRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Incident not found."));
        Long cinemaId = incident.getCinema() != null ? incident.getCinema().getCinemaId() : null;
        User actor = cinemaRefundAuthorityService.requireOperationalAuthority(
                actorUserId, cinemaId, "GENERATE_BULK_REFUND_CASES", null).actor();

        List<IncidentAffectedBooking> links = affectedBookingRepository.findByIncidentReport_IdOrderByIdAsc(incidentId);
        Map<String, Object> result = generateBulkRefundCasesForIncidentInternal(incident, links, actor);
        recomputeIncidentLifecycle(incident);
        incidentRepository.save(incident);
        return result;
    }

    private Map<String, Object> generateBulkRefundCasesForIncidentInternal(
            IncidentReport incident, List<IncidentAffectedBooking> links, User actor) {
        int createdCount = 0;
        int linkedExistingCount = 0;
        int skippedAlreadyRefundedCount = 0;
        List<Long> refundIds = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (IncidentAffectedBooking link : links) {
            Booking lockedBooking = bookingRepository.findByIdForUpdate(link.getBooking().getBookingId()).orElse(null);
            if (lockedBooking == null) {
                continue;
            }
            if (link.getRefundRequest() != null) {
                RefundRequest existing = link.getRefundRequest();
                if (existing.getIncidentReport() == null) {
                    existing.setIncidentReport(incident);
                    refundRequestRepository.save(existing);
                }
                refundIds.add(existing.getId());
                linkedExistingCount++;
                continue;
            }

            List<RefundRequest> bookingRefunds = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(lockedBooking.getBookingId());
            RefundRequest activeExisting = bookingRefunds.stream()
                    .filter(r -> ACTIVE_REFUND_STATUSES.contains(upper(r.getRequestStatus())))
                    .findFirst().orElse(null);
            if (activeExisting != null) {
                if (activeExisting.getIncidentReport() == null) {
                    activeExisting.setIncidentReport(incident);
                    refundRequestRepository.save(activeExisting);
                }
                link.setRefundRequest(activeExisting);
                affectedBookingRepository.save(link);
                refundIds.add(activeExisting.getId());
                linkedExistingCount++;
                continue;
            }

            BookingImpactCalc calc = evaluateBookingImpact(lockedBooking);
            if (calc.alreadyFullyRefunded() || (calc.eligibleTickets().isEmpty() && calc.fnbEval().candidateFnbItems().isEmpty())) {
                skippedAlreadyRefundedCount++;
                continue;
            }

            RefundRequest rr = new RefundRequest();
            rr.setRequestCode("RFD-SC-" + now.format(CODE_FMT) + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
            rr.setBooking(lockedBooking);
            rr.setCinema(incident.getCinema());
            rr.setCustomerUser(lockedBooking.getUser());
            rr.setCustomerName(resolveCustomerName(lockedBooking));
            rr.setCustomerPhone(lockedBooking.getGuestPhone());
            rr.setPurchaseEmail(resolveCustomerEmail(lockedBooking));
            rr.setSubmittedOrderCode(lockedBooking.getBookingCode());
            rr.setIncidentReport(incident);
            rr.setReasonCategory("SHOWTIME_CANCELLED");
            rr.setDescription("Auto-generated from showtime cancellation incident " + incident.getIncidentCode()
                    + ": " + safe(incident.getCustomerFacingExplanation(), incident.getDescription()));

            // Pre-fill default saved bank account if available; otherwise leave blank for Customer confirmation
            CustomerBankAccount defaultBank = resolveDefaultBankAccount(lockedBooking.getUser());
            if (defaultBank != null) {
                rr.setToBin(defaultBank.getBankBin());
                rr.setToBankName(defaultBank.getBankName());
                rr.setToAccountNumberEncrypted(defaultBank.getAccountNumberEncrypted());
                rr.setToAccountNumberMasked(defaultBank.getAccountNumberMasked());
                rr.setToAccountNumberHash(defaultBank.getAccountNumberHash());
                rr.setAccountHolderName(defaultBank.getAccountHolderName());
                rr.setSavedBankAccountId(defaultBank.getId());
                rr.setBankNote("Auto-populated from Customer default bank account");
            } else {
                rr.setBankNote("Awaiting customer confirmation of payout bank account");
            }

            BigDecimal requestedCash = calc.totalCashVnd().setScale(2, RoundingMode.HALF_UP);
            rr.setRequestedCashTotal(requestedCash);
            rr.setApprovedCashTotal(BigDecimal.ZERO);
            rr.setApprovedVoucherTotal(BigDecimal.ZERO);
            rr.setRequestStatus("PENDING_REVIEW");
            rr.setWorkflowStatus("PENDING_REVIEW");
            rr.setPayoutStatus("NOT_REQUIRED");
            rr.setDeadlineBasis("LATE_INCIDENT");
            rr.setDeadlineExceeded(false);
            rr.setRefundDeadlineAt(lockedBooking.getShowtime() != null && lockedBooking.getShowtime().getEndAt() != null
                    ? lockedBooking.getShowtime().getEndAt().plusDays(30) : now.plusDays(30));

            Payment settledPay = paymentRepository
                    .findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(lockedBooking.getBookingId(), "PAID")
                    .orElse(null);
            if (settledPay != null) {
                rr.setOriginalPaymentId(settledPay.getPaymentId());
                rr.setOriginalPaymentRef(settledPay.getProviderTransactionId() != null
                        ? settledPay.getProviderTransactionId() : settledPay.getPaymentLinkId());
            }

            rr = refundRequestRepository.saveAndFlush(rr);

            Map<Long, BookingSeat> seatMap = new HashMap<>();
            for (BookingSeat bs : bookingSeatRepository.findByBooking_BookingId(lockedBooking.getBookingId())) {
                seatMap.put(bs.getBookingSeatId(), bs);
            }

            List<RefundRequestItem> itemsToSave = new ArrayList<>();
            for (Ticket t : calc.eligibleTickets()) {
                RefundRequestItem item = new RefundRequestItem();
                item.setRefundRequest(rr);
                item.setItemKind("TICKET");
                item.setTicketId(t.getTicketId());
                item.setBookingSeatId(t.getBookingSeatId());
                BookingSeat bs = seatMap.get(t.getBookingSeatId());
                item.setItemLabelSnapshot(bs != null
                        ? ("Ticket " + bs.getSeatLabelSnapshot() + " (" + t.getTicketCode() + ")")
                        : ("Ticket (" + t.getTicketCode() + ")"));
                item.setPurchasedQuantity(1);
                item.setRequestedQuantity(1);
                BigDecimal gross = (t.getGrossPrice() != null && t.getGrossPrice().compareTo(BigDecimal.ZERO) > 0) ? t.getGrossPrice() : t.getPrice();
                BigDecimal disc = t.getDiscountAllocated() != null ? t.getDiscountAllocated() : BigDecimal.ZERO;
                BigDecimal net = (t.getNetPaidAmount() != null && t.getNetPaidAmount().compareTo(BigDecimal.ZERO) > 0)
                        ? t.getNetPaidAmount() : (t.getDiscountAllocated() != null && t.getDiscountAllocated().compareTo(BigDecimal.ZERO) > 0 ? BigDecimal.ZERO : gross);
                item.setGrossUnitPrice(gross);
                item.setDiscountAllocatedAmount(disc);
                item.setNetPaidAmount(net);
                item.setItemStatus("PENDING");
                item.setActiveLockKey("TICKET:" + t.getTicketId() + ":" + rr.getId());
                itemsToSave.add(item);
            }

            for (RefundRequestItem cand : calc.fnbEval().candidateFnbItems()) {
                cand.setRefundRequest(rr);
                if ("COMBO_COMPONENT".equals(cand.getItemKind())) {
                    cand.setActiveLockKey("COMP:" + cand.getBookingFoodItemComponentId() + ":" + rr.getId());
                } else {
                    cand.setActiveLockKey("FOOD:" + cand.getBookingFoodItemId() + ":" + rr.getId());
                }
                itemsToSave.add(cand);
            }

            refundRequestItemRepository.saveAll(itemsToSave);

            RefundApprovalHistory hist = new RefundApprovalHistory();
            hist.setRefundRequest(rr);
            hist.setActorUser(actor);
            hist.setActorRole(actor.getRole());
            hist.setAction("AUTO_GENERATED_FROM_SHOWTIME_INCIDENT");
            hist.setNewStatus("PENDING_REVIEW");
            hist.setNote("Auto-generated from showtime cancellation incident " + incident.getIncidentCode()
                    + (defaultBank != null ? " (Default account " + defaultBank.getAccountNumberMasked() + ")" : " (Awaiting customer bank account confirmation)"));
            historyRepository.save(hist);

            if (ledgerService != null) {
                ledgerService.recordEntry(
                        "MASS_REFUND_CASE_CREATED",
                        "MASS_CASE:" + incident.getId() + ":" + lockedBooking.getBookingId(),
                        incident.getCinema().getCinemaId(),
                        lockedBooking.getBookingId(),
                        rr.getId(),
                        null,
                        null,
                        null,
                        actor,
                        PurchaseSnapshotService.toVndLong(requestedCash),
                        PurchaseSnapshotService.toVndLong(calc.totalVoucherVnd()),
                        0L,
                        Map.of("incidentCode", incident.getIncidentCode(), "requestCode", rr.getRequestCode())
                );
            }

            link.setRefundRequest(rr);
            affectedBookingRepository.save(link);
            refundIds.add(rr.getId());
            createdCount++;
        }

        recordMassIncidentAudit("BULK_REFUND_CASES_GENERATED", incident.getId(), actor,
                incident.getCinema() != null ? incident.getCinema().getCinemaId() : null,
                Map.of("createdCount", createdCount, "linkedExistingCount", linkedExistingCount,
                        "skippedAlreadyRefundedCount", skippedAlreadyRefundedCount));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("incidentId", incident.getId());
        out.put("incidentCode", incident.getIncidentCode());
        out.put("createdCount", createdCount);
        out.put("linkedExistingCount", linkedExistingCount);
        out.put("skippedAlreadyRefundedCount", skippedAlreadyRefundedCount);
        out.put("refundRequestIds", refundIds);
        return out;
    }

    // -------------------------------------------------------------------------
    // 4. Bulk Refund Filtering, Validation & Recalculation, Independent Bulk Approval
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<BulkRefundRowDto> listBulkRefunds(
            Long incidentId,
            Long cinemaId,
            Long movieId,
            Long showtimeId,
            String refundStatus,
            String payoutStatus,
            String itemCategory,
            String emailStatus,
            String search,
            int page,
            int size,
            Long actorUserId) {
        User actor = cinemaRefundAuthorityService.requireManagerOrAdminReadAccess(actorUserId, cinemaId);
        Long effectiveCinemaId = cinemaId != null ? cinemaId : ("MANAGER".equalsIgnoreCase(actor.getRole()) ? actor.getCinemaId() : null);

        List<RefundRequest> source;
        if (incidentId != null) {
            source = refundRequestRepository.findByIncidentReport_IdOrderByCreatedAtDesc(incidentId);
        } else {
            source = refundRequestRepository.searchRefundRequests(
                    effectiveCinemaId, null, null, search, PageRequest.of(0, 500)
            ).getContent();
        }

        String cleanRefundStatus = trimUpperOrNull(refundStatus);
        String cleanPayoutStatus = trimUpperOrNull(payoutStatus);
        String cleanCategory = trimUpperOrNull(itemCategory);
        String cleanEmailStatus = trimUpperOrNull(emailStatus);
        String cleanSearch = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;

        List<BulkRefundRowDto> filtered = new ArrayList<>();
        for (RefundRequest rr : source) {
            if (effectiveCinemaId != null && (rr.getCinema() == null || !effectiveCinemaId.equals(rr.getCinema().getCinemaId()))) {
                continue;
            }
            BulkRefundRowDto row = mapToBulkRefundRow(rr, actorUserId);
            if (movieId != null && !Objects.equals(movieId, row.getMovieId())) continue;
            if (showtimeId != null && !Objects.equals(showtimeId, row.getShowtimeId())) continue;
            if (cleanRefundStatus != null && !cleanRefundStatus.equals(upper(row.getRequestStatus()))) continue;
            if (cleanPayoutStatus != null && !cleanPayoutStatus.equals(upper(row.getPayoutStatus()))) continue;
            if (cleanCategory != null && (row.getCategoryLabel() == null || !row.getCategoryLabel().toUpperCase(Locale.ROOT).contains(cleanCategory))) continue;
            if (cleanEmailStatus != null && !cleanEmailStatus.equals(upper(row.getEmailDeliveryStatus()))) continue;
            if (cleanSearch != null) {
                String hay = (safe(row.getRequestCode(), "") + " " + safe(row.getBookingCode(), "")
                        + " " + safe(row.getCustomerName(), "") + " " + safe(row.getPurchaseEmail(), "")).toLowerCase(Locale.ROOT);
                if (!hay.contains(cleanSearch)) continue;
            }
            filtered.add(row);
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(200, size));
        int fromIdx = Math.min(safePage * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        return new PageImpl<>(filtered.subList(fromIdx, toIdx), PageRequest.of(safePage, safeSize), filtered.size());
    }

    @Transactional
    public BulkActionResponseDto validateAndRecalculateBulkRefunds(List<Long> refundIds, Long actorUserId) {
        User actor = cinemaRefundAuthorityService.requireActiveActor(actorUserId);
        List<Long> ordered = deduplicateIds(refundIds);
        BulkActionResponseDto resp = new BulkActionResponseDto();
        resp.setRequestedCount(ordered.size());

        int validCount = 0;
        int invalidCount = 0;

        for (Long id : ordered) {
            BulkItemOutcomeDto itemOut = new BulkItemOutcomeDto();
            itemOut.setRefundRequestId(id);
            RefundRequest rr = refundRequestRepository.findById(id).orElse(null);
            if (rr == null) {
                itemOut.setRequestCode("#" + id);
                itemOut.setOutcomeStatus("INVALID");
                itemOut.setMessage("Refund request not found.");
                invalidCount++;
                resp.getItems().add(itemOut);
                continue;
            }
            Long cId = rr.getCinema() != null ? rr.getCinema().getCinemaId() : null;
            cinemaRefundAuthorityService.requireOperationalAuthority(actor, cId, "BULK_VALIDATE_REFUNDS", rr.getId());

            itemOut.setRequestCode(rr.getRequestCode());
            itemOut.setBookingCode(rr.getBooking() != null ? rr.getBooking().getBookingCode() : rr.getSubmittedOrderCode());
            itemOut.setCurrentRequestStatus(rr.getRequestStatus());
            itemOut.setCurrentPayoutStatus(rr.getPayoutStatus());

            List<RefundRequestItem> items = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rr.getId());
            BigDecimal recomputedCash = BigDecimal.ZERO;
            BigDecimal recomputedVoucher = BigDecimal.ZERO;
            for (RefundRequestItem it : items) {
                recomputedCash = recomputedCash.add(it.getNetPaidAmount() != null ? it.getNetPaidAmount() : BigDecimal.ZERO);
                recomputedVoucher = recomputedVoucher.add(it.getDiscountAllocatedAmount() != null ? it.getDiscountAllocatedAmount() : BigDecimal.ZERO);
            }
            if ("PENDING_REVIEW".equalsIgnoreCase(rr.getRequestStatus()) || "UNDER_VERIFICATION".equalsIgnoreCase(rr.getRequestStatus())) {
                rr.setRequestedCashTotal(recomputedCash.setScale(2, RoundingMode.HALF_UP));
                refundRequestRepository.save(rr);
            }
            itemOut.setEligibleCashVnd(recomputedCash);
            itemOut.setEligibleVoucherVnd(recomputedVoucher);

            List<String> warnings = evaluateBulkApprovalReadiness(rr, items, recomputedCash, recomputedVoucher, actor);
            if (warnings.isEmpty()) {
                validCount++;
                itemOut.setOutcomeStatus("VALID");
                itemOut.setMessage("Eligible for bulk approval.");
            } else {
                invalidCount++;
                itemOut.setOutcomeStatus("INVALID");
                itemOut.setMessage(String.join("; ", warnings));
            }
            resp.getItems().add(itemOut);
        }

        resp.setValidOrSucceededCount(validCount);
        resp.setSkippedOrFailedCount(invalidCount);
        return resp;
    }

    /**
     * Executes Bulk Approval independently per RefundRequest in separate REQUIRES_NEW transactions
     * so invalid cases are cleanly skipped with exact reasons and NEVER roll back valid cases.
     */
    public BulkActionResponseDto executeBulkApproval(List<Long> refundIds, String note, Long actorUserId) {
        User actor = cinemaRefundAuthorityService.requireActiveActor(actorUserId);
        List<Long> ordered = deduplicateIds(refundIds);
        if (ordered.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BULK_IDS_REQUIRED", "Please select at least 1 refund request.");
        }
        String effectiveNote = (note != null && !note.isBlank()) ? note.trim() : "Bulk approved due to showtime cancellation incident";

        BulkActionResponseDto resp = new BulkActionResponseDto();
        resp.setRequestedCount(ordered.size());
        int succeeded = 0;
        int skipped = 0;
        Set<Long> touchedIncidentIds = new LinkedHashSet<>();

        for (Long id : ordered) {
            BulkItemOutcomeDto out = requiresNewTxTemplate.execute(status -> {
                BulkItemOutcomeDto itemRes = new BulkItemOutcomeDto();
                itemRes.setRefundRequestId(id);
                RefundRequest rr = refundRequestRepository.findById(id).orElse(null);
                if (rr == null) {
                    itemRes.setRequestCode("#" + id);
                    itemRes.setOutcomeStatus("SKIPPED");
                    itemRes.setMessage("Refund request not found.");
                    return itemRes;
                }
                itemRes.setRequestCode(rr.getRequestCode());
                itemRes.setBookingCode(rr.getBooking() != null ? rr.getBooking().getBookingCode() : rr.getSubmittedOrderCode());
                if (rr.getIncidentReport() != null) {
                    touchedIncidentIds.add(rr.getIncidentReport().getId());
                }

                Long cinemaId = rr.getCinema() != null ? rr.getCinema().getCinemaId() : null;
                try {
                    cinemaRefundAuthorityService.requireOperationalAuthority(actor, cinemaId, "BULK_APPROVE_REFUND", rr.getId());
                } catch (BusinessException authEx) {
                    itemRes.setOutcomeStatus("SKIPPED_UNAUTHORIZED");
                    itemRes.setMessage(authEx.getMessage());
                    itemRes.setCurrentRequestStatus(rr.getRequestStatus());
                    itemRes.setCurrentPayoutStatus(rr.getPayoutStatus());
                    return itemRes;
                }

                String st = upper(rr.getRequestStatus());
                if (COMPLETED_REFUND_STATUSES.contains(st) || "AWAITING_PAYOUT_APPROVAL".equals(st) || "PAYOUT_SUCCEEDED".equals(st)) {
                    itemRes.setOutcomeStatus("SKIPPED_ALREADY_APPROVED");
                    itemRes.setMessage("Refund request has already been approved or refunded (" + st + ").");
                    itemRes.setCurrentRequestStatus(rr.getRequestStatus());
                    itemRes.setCurrentPayoutStatus(rr.getPayoutStatus());
                    return itemRes;
                }

                List<RefundRequestItem> items = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rr.getId());
                if (items.isEmpty()) {
                    itemRes.setOutcomeStatus("SKIPPED_NO_ITEMS");
                    itemRes.setMessage("Refund request has no eligible refund items.");
                    itemRes.setCurrentRequestStatus(rr.getRequestStatus());
                    itemRes.setCurrentPayoutStatus(rr.getPayoutStatus());
                    return itemRes;
                }

                RefundReviewRequestDto reviewDto = new RefundReviewRequestDto();
                reviewDto.setAction("DECIDE_ITEMS");
                reviewDto.setNote(effectiveNote);
                reviewDto.setInternalNote("Bulk Approval executed by " + safe(actor.getFullName(), actor.getEmail()));
                reviewDto.setDeadlineExceptionApproved(Boolean.TRUE);
                reviewDto.setDeadlineExceptionReason("Confirmed showtime cancellation incident");
                for (RefundRequestItem it : items) {
                    RefundReviewRequestDto.ItemDecisionDto dec = new RefundReviewRequestDto.ItemDecisionDto();
                    dec.setItemId(it.getId());
                    dec.setDecision("APPROVED");
                    dec.setApprovedQuantity(it.getRequestedQuantity());
                    dec.setReason(effectiveNote);
                    reviewDto.getItemDecisions().add(dec);
                }

                try {
                    RefundRequestDetailDto approved = refundService.reviewRefundRequest(rr.getId(), reviewDto, actorUserId);
                    itemRes.setOutcomeStatus("APPROVED");
                    itemRes.setMessage("Business approval succeeded.");
                    itemRes.setCurrentRequestStatus(approved.getRequestStatus());
                    itemRes.setCurrentPayoutStatus(approved.getPayoutStatus());
                    itemRes.setEligibleCashVnd(approved.getApprovedCashTotal());
                    itemRes.setEligibleVoucherVnd(approved.getApprovedVoucherTotal());
                    return itemRes;
                } catch (Exception ex) {
                    status.setRollbackOnly();
                    itemRes.setOutcomeStatus("SKIPPED_INVALID");
                    itemRes.setMessage(ex.getMessage());
                    itemRes.setCurrentRequestStatus(rr.getRequestStatus());
                    itemRes.setCurrentPayoutStatus(rr.getPayoutStatus());
                    return itemRes;
                }
            });

            if (out != null && "APPROVED".equals(out.getOutcomeStatus())) {
                succeeded++;
            } else {
                skipped++;
            }
            resp.getItems().add(out);
        }

        for (Long incId : touchedIncidentIds) {
            txTemplate.executeWithoutResult(s -> incidentRepository.findById(incId).ifPresent(inc -> {
                recomputeIncidentLifecycle(inc);
                incidentRepository.save(inc);
            }));
        }

        resp.setValidOrSucceededCount(succeeded);
        resp.setSkippedOrFailedCount(skipped);
        return resp;
    }

    // -------------------------------------------------------------------------
    // 5. Email Retry & Reconcile Helpers
    // -------------------------------------------------------------------------

    @Transactional
    public Map<String, Object> retryFailedIncidentEmails(Long incidentId, Long actorUserId) {
        IncidentReport incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Incident not found."));
        Long cinemaId = incident.getCinema() != null ? incident.getCinema().getCinemaId() : null;
        User actor = cinemaRefundAuthorityService.requireOperationalAuthority(
                actorUserId, cinemaId, "RETRY_FAILED_INCIDENT_EMAILS", null).actor();

        List<EmailOutbox> allOutbox = emailOutboxRepository.findByIncidentIdOrderByCreatedAtDescIdDesc(incidentId);
        int requeued = 0;
        int alreadySentSkipped = 0;
        for (EmailOutbox row : allOutbox) {
            if ("SENT".equalsIgnoreCase(row.getStatus())) {
                alreadySentSkipped++;
                continue;
            }
            if ("FAILED".equalsIgnoreCase(row.getStatus()) || "RETRYING".equalsIgnoreCase(row.getStatus())) {
                row.setStatus("PENDING");
                row.setRetryCount(0);
                row.setLastError(null);
                emailOutboxRepository.save(row);
                requeued++;
            }
        }
        recomputeIncidentLifecycle(incident);
        incidentRepository.save(incident);
        recordMassIncidentAudit("INCIDENT_EMAIL_RETRY_TRIGGERED", incidentId, actor, cinemaId,
                Map.of("requeuedCount", requeued, "alreadySentSkipped", alreadySentSkipped));

        return Map.of(
                "incidentId", incidentId,
                "requeuedCount", requeued,
                "alreadySentSkipped", alreadySentSkipped
        );
    }

    // -------------------------------------------------------------------------
    // 6. Incident Monitoring Dashboard (Header KPIs + 7 Tabs) & Lifecycle
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<IncidentSummaryDto> listMassIncidents(Long cinemaId, Long actorUserId) {
        User actor = cinemaRefundAuthorityService.requireManagerOrAdminReadAccess(actorUserId, cinemaId);
        Long targetCinemaId = cinemaId != null ? cinemaId : ("MANAGER".equalsIgnoreCase(actor.getRole()) ? actor.getCinemaId() : null);

        List<IncidentReport> all = targetCinemaId != null
                ? incidentRepository.findByCinema_CinemaIdOrderByCreatedAtDesc(targetCinemaId)
                : incidentRepository.findAll().stream()
                    .sorted(Comparator.comparing(IncidentReport::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();

        List<IncidentSummaryDto> out = new ArrayList<>();
        for (IncidentReport ir : all) {
            if ("SHOWTIME_CANCELLED".equalsIgnoreCase(ir.getIncidentType())
                    || "UNABLE_TO_SCREEN".equalsIgnoreCase(ir.getIncidentType())) {
                out.add(buildIncidentSummary(ir));
            }
        }
        return out;
    }

    @Transactional
    public IncidentMonitoringDashboardDto getIncidentMonitoringDashboard(Long incidentId, Long actorUserId) {
        IncidentReport ir = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Incident not found."));
        Long cinemaId = ir.getCinema() != null ? ir.getCinema().getCinemaId() : null;
        cinemaRefundAuthorityService.requireManagerOrAdminReadAccess(actorUserId, cinemaId);

        recomputeIncidentLifecycle(ir);
        incidentRepository.save(ir);

        IncidentMonitoringDashboardDto dash = new IncidentMonitoringDashboardDto();
        dash.setOverview(buildIncidentSummary(ir));

        List<IncidentAffectedShowtime> showtimes = affectedShowtimeRepository.findByIncidentReport_IdOrderByScheduledStartAtAsc(incidentId);
        for (IncidentAffectedShowtime stLink : showtimes) {
            dash.getAffectedShowtimes().add(toShowtimeSummary(stLink.getShowtime(), stLink));
        }

        List<IncidentAffectedBooking> bookingLinks = affectedBookingRepository.findByIncidentReport_IdOrderByIdAsc(incidentId);
        Set<String> customers = new HashSet<>();
        int totalTickets = 0;
        int totalEligibleFnb = 0;
        int totalExcludedFnb = 0;
        for (IncidentAffectedBooking link : bookingLinks) {
            Booking b = link.getBooking();
            String custKey = b.getUser() != null ? "U:" + b.getUser().getUserId()
                    : "E:" + safe(b.getGuestEmail(), String.valueOf(b.getBookingId()));
            customers.add(custKey);
            totalTickets += link.getTicketCount();

            BookingImpactCalc calc = evaluateBookingImpact(b);
            totalEligibleFnb += calc.fnbEval().eligibleFoodEntities().size();
            totalExcludedFnb += calc.fnbEval().excludedDeliveredFoodEntities().size();
            AffectedBookingPreviewDto abDto = toAffectedBookingPreviewDto(calc);
            if (link.getRefundRequest() != null) {
                abDto.setHasExistingActiveRefund(true);
                abDto.setExistingRefundRequestId(link.getRefundRequest().getId());
                abDto.setExistingRefundCode(link.getRefundRequest().getRequestCode());
                abDto.setExistingRefundStatus(link.getRefundRequest().getRequestStatus());
            }
            dash.getAffectedBookings().add(abDto);
        }
        dash.setAffectedCustomersCount(customers.size());
        dash.setTotalAffectedTickets(totalTickets);
        dash.setTotalEligibleFnbItems(totalEligibleFnb);
        dash.setTotalDeliveredExcludedFnbItems(totalExcludedFnb);

        List<RefundRequest> refunds = refundRequestRepository.findByIncidentReport_IdOrderByCreatedAtDesc(incidentId);
        int pendingCount = 0;
        int approvedCount = 0;
        int payoutSucceeded = 0;
        int payoutFailed = 0;
        int payoutUnknown = 0;

        for (RefundRequest rr : refunds) {
            BulkRefundRowDto row = mapToBulkRefundRow(rr, actorUserId);
            String st = upper(rr.getRequestStatus());
            String po = upper(rr.getPayoutStatus());
            if (Set.of("PENDING_REVIEW", "UNDER_VERIFICATION", "MORE_INFO_REQUIRED").contains(st)) pendingCount++;
            if (Set.of("AWAITING_PAYOUT_APPROVAL", "APPROVED", "PARTIALLY_APPROVED", "PAYOUT_APPROVED", "PAYOUT_SUCCEEDED", "COMPLETED").contains(st)) {
                approvedCount++;
            }
            if ("SUCCEEDED".equals(po) || "PAYOUT_SUCCEEDED".equals(st) || "COMPLETED".equals(st)) payoutSucceeded++;
            else if ("FAILED".equals(po) || "PAYOUT_FAILED".equals(st)) payoutFailed++;
            else if ("UNKNOWN".equals(po)) payoutUnknown++;

            String cat = upper(row.getCategoryLabel());
            if (cat.contains("TICKET")) dash.getTicketRefunds().add(row);
            if (cat.contains("FOOD") || cat.contains("COMBO") || cat.contains("FNB")) dash.getFnbRefunds().add(row);

            PayoutResultRowDto pr = new PayoutResultRowDto();
            pr.setRefundRequestId(rr.getId());
            pr.setRequestCode(rr.getRequestCode());
            pr.setBookingCode(rr.getBooking() != null ? rr.getBooking().getBookingCode() : rr.getSubmittedOrderCode());
            pr.setCustomerName(rr.getCustomerName());
            pr.setApprovedCashVnd(rr.getApprovedCashTotal());
            pr.setRefundStatus(rr.getRequestStatus());
            pr.setPayoutStatus(rr.getPayoutStatus());
            List<PayOsPayoutTransaction> txs = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rr.getId());
            if (!txs.isEmpty()) {
                pr.setPayoutReferenceId(txs.get(0).getReferenceId());
                pr.setLastPayoutError(txs.get(0).getErrorMessage());
            }
            List<VoucherRecovery> vouchers = voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rr.getId());
            for (VoucherRecovery vr : vouchers) {
                if ("GENERATED".equalsIgnoreCase(vr.getStatus())) {
                    pr.setVoucherRestored(true);
                    pr.setRestoredVoucherCode(vr.getNewVoucherCode());
                    pr.setRestoredVoucherAmount(pr.getRestoredVoucherAmount().add(vr.getRecoveryAmount() != null ? vr.getRecoveryAmount() : BigDecimal.ZERO));
                }
            }
            dash.getPayoutResults().add(pr);
        }

        dash.setRefundsPendingReviewCount(pendingCount);
        dash.setRefundsApprovedCount(approvedCount);
        dash.setPayoutsSucceededCount(payoutSucceeded);
        dash.setPayoutsFailedCount(payoutFailed);
        dash.setPayoutsUnknownCount(payoutUnknown);

        for (EmailOutbox em : emailOutboxRepository.findByIncidentIdOrderByCreatedAtDescIdDesc(incidentId)) {
            EmailDeliveryRowDto er = new EmailDeliveryRowDto();
            er.setOutboxId(em.getId());
            er.setBookingId(em.getBooking() != null ? em.getBooking().getBookingId() : null);
            er.setBookingCode(em.getBooking() != null ? em.getBooking().getBookingCode() : null);
            er.setRefundRequestId(em.getRefundRequestId());
            er.setRecipientEmail(em.getRecipientEmail());
            er.setEmailType(em.getEmailType());
            er.setTemplateVersion(em.getTemplateVersion());
            er.setSubject(em.getSubject());
            er.setStatus(em.getStatus());
            er.setRetryCount(em.getRetryCount());
            er.setLastAttemptAt(em.getLastAttemptAt());
            er.setSentAt(em.getSentAt());
            er.setLastError(em.getLastError());
            er.setCreatedAt(em.getCreatedAt());
            dash.getEmailDelivery().add(er);
        }

        List<RefundAuditLog> logs = cinemaId != null
                ? auditLogRepository.findByCinemaIdOrderByIdDesc(cinemaId)
                : List.of();
        for (RefundAuditLog al : logs) {
            boolean matchesIncident = Objects.equals(al.getEntityId(), incidentId)
                    && ("MASS_INCIDENT".equalsIgnoreCase(al.getEntityType()) || "INCIDENT_REPORT".equalsIgnoreCase(al.getEntityType()));
            boolean matchesRefund = refunds.stream().anyMatch(r -> Objects.equals(r.getId(), al.getRefundRequestId()));
            if (matchesIncident || matchesRefund) {
                AuditHistoryRowDto ar = new AuditHistoryRowDto();
                ar.setAuditId(al.getId());
                ar.setEventType(al.getEventType());
                ar.setActorRole(al.getActorRole());
                ar.setActorUserId(al.getActorUserId());
                ar.setDetailsJson(al.getDetailsJson());
                ar.setCreatedAt(al.getCreatedAt());
                dash.getAuditHistory().add(ar);
            }
        }
        return dash;
    }

    @Transactional
    public void recomputeIncidentLifecycle(IncidentReport incident) {
        if (incident == null || incident.getId() == null) return;
        if ("CLOSED".equalsIgnoreCase(incident.getMassIncidentLifecycleStatus())) return;

        List<EmailOutbox> emails = emailOutboxRepository.findByIncidentIdOrderByCreatedAtDescIdDesc(incident.getId());
        List<RefundRequest> refunds = refundRequestRepository.findByIncidentReport_IdOrderByCreatedAtDesc(incident.getId());
        List<IncidentAffectedBooking> affected = affectedBookingRepository.findByIncidentReport_IdOrderByIdAsc(incident.getId());

        long emailSent = emails.stream().filter(e -> "SENT".equalsIgnoreCase(e.getStatus())).count();
        long emailFailed = emails.stream().filter(e -> "FAILED".equalsIgnoreCase(e.getStatus())).count();

        if (refunds.isEmpty()) {
            if (!emails.isEmpty()) {
                if (emailSent == emails.size()) {
                    incident.setMassIncidentLifecycleStatus("NOTICE_SENT");
                } else if (emailSent > 0 || emailFailed > 0) {
                    incident.setMassIncidentLifecycleStatus("NOTICE_PARTIALLY_SENT");
                } else {
                    incident.setMassIncidentLifecycleStatus("NOTICE_QUEUED");
                }
            } else if (incident.getConfirmedAt() != null) {
                incident.setMassIncidentLifecycleStatus("CONFIRMED");
            }
            return;
        }

        // Refunds exist -> never auto-RESOLVED simply because emails succeeded
        int totalRefunds = refunds.size();
        long terminalResolved = refunds.stream().filter(r -> {
            String st = upper(r.getRequestStatus());
            String po = upper(r.getPayoutStatus());
            if ("SUCCEEDED".equals(po) || "PAYOUT_SUCCEEDED".equals(st) || "COMPLETED".equals(st)
                    || "REJECTED".equals(st) || "CANCELLED".equals(st)) {
                return true;
            }
            // Pure voucher refund with 0 cash approved becomes COMPLETED
            return false;
        }).count();

        long inProgressOrApproved = refunds.stream().filter(r -> {
            String st = upper(r.getRequestStatus());
            return !"PENDING_REVIEW".equals(st);
        }).count();

        if (!affected.isEmpty() && terminalResolved >= affected.size() && terminalResolved == totalRefunds) {
            incident.setMassIncidentLifecycleStatus("RESOLVED");
        } else if (terminalResolved > 0) {
            incident.setMassIncidentLifecycleStatus("PARTIALLY_RESOLVED");
        } else if (inProgressOrApproved > 0) {
            incident.setMassIncidentLifecycleStatus("PROCESSING_REFUNDS");
        } else {
            incident.setMassIncidentLifecycleStatus("REFUND_CASES_GENERATED");
        }
    }

    // -------------------------------------------------------------------------
    // 7. Sanitized CSV Export (RFC 4180 + formula-injection neutralizer + masked bank only)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public byte[] exportBulkRefundCsv(
            Long incidentId, Long cinemaId, Long movieId, Long showtimeId,
            String refundStatus, String payoutStatus, String itemCategory, String emailStatus,
            String search, Long actorUserId) {
        List<BulkRefundRowDto> rows = listBulkRefunds(
                incidentId, cinemaId, movieId, showtimeId,
                refundStatus, payoutStatus, itemCategory, emailStatus,
                search, 0, 200, actorUserId).getContent();
        StringBuilder sb = new StringBuilder();
        sb.append("RefundCode,BookingCode,CustomerName,Email,Cinema,Movie,Showtime,Category,EligibleCashVND,EligibleVoucherVND,RefundStatus,PayoutStatus,EmailStatus,MaskedBank\n");
        for (BulkRefundRowDto r : rows) {
            sb.append(csvCell(r.getRequestCode())).append(',')
              .append(csvCell(r.getBookingCode())).append(',')
              .append(csvCell(r.getCustomerName())).append(',')
              .append(csvCell(r.getPurchaseEmail())).append(',')
              .append(csvCell(r.getCinemaName())).append(',')
              .append(csvCell(r.getMovieTitle())).append(',')
              .append(csvCell(r.getShowtimeLabel())).append(',')
              .append(csvCell(r.getCategoryLabel())).append(',')
              .append(r.getEligibleCashVnd() != null ? r.getEligibleCashVnd().toPlainString() : "0").append(',')
              .append(r.getEligibleVoucherVnd() != null ? r.getEligibleVoucherVnd().toPlainString() : "0").append(',')
              .append(csvCell(r.getRequestStatus())).append(',')
              .append(csvCell(r.getPayoutStatus())).append(',')
              .append(csvCell(r.getEmailDeliveryStatus())).append(',')
              .append(csvCell(r.getMaskedBankAccount())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    // -------------------------------------------------------------------------
    // Core Evaluation Helpers (Tickets + F&B Cases A/B/C/D/E + Voucher Math)
    // -------------------------------------------------------------------------

    private List<Showtime> validateAndLoadShowtimesForCinema(Long cinemaId, List<Long> showtimeIds) {
        List<Long> cleanIds = deduplicateIds(showtimeIds);
        if (cleanIds.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SHOWTIMES_REQUIRED",
                    "Please select at least one affected showtime.");
        }
        List<Showtime> loaded = new ArrayList<>();
        for (Long stId : cleanIds) {
            Showtime st = showtimeRepository.findById(stId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SHOWTIME_NOT_FOUND",
                            "Showtime not found with ID: " + stId));
            Long stCinemaId = (st.getRoom() != null && st.getRoom().getCinema() != null)
                    ? st.getRoom().getCinema().getCinemaId() : null;
            if (!cinemaId.equals(stCinemaId)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "SHOWTIME_CINEMA_MISMATCH",
                        "Showtime #" + stId + " does not belong to the selected cinema.");
            }
            loaded.add(st);
        }
        loaded.sort(Comparator.comparing(Showtime::getStartAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return loaded;
    }

    private BookingImpactCalc evaluateBookingImpact(Booking booking) {
        String bStatus = upper(booking.getBookingStatus());
        Optional<Payment> paidOpt = paymentRepository
                .findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(booking.getBookingId(), "PAID");
        boolean hasSettledPayment = paidOpt.isPresent()
                && paidOpt.get().getAmount() != null
                && paidOpt.get().getAmount().compareTo(BigDecimal.ZERO) > 0;
        boolean voucherZeroPaid = "CONFIRMED".equals(bStatus) || "PAID".equals(bStatus)
                || "PARTIALLY_REFUNDED".equals(bStatus) || "PAID_SEAT_CONFLICT".equals(bStatus)
                || "PAYMENT_RECONCILED_FOR_REFUND".equals(bStatus);
        boolean paidEligible = PAID_BOOKING_STATUSES.contains(bStatus) && (hasSettledPayment || voucherZeroPaid);

        if (!paidEligible) {
            return new BookingImpactCalc(booking, false, false, null, List.of(),
                    new FnbEvaluationResult("NONE", "NONE", List.of(), List.of(), List.of(), List.of(),
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, null);
        }

        List<RefundRequest> bookingRefunds = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(booking.getBookingId());
        RefundRequest existingActive = bookingRefunds.stream()
                .filter(r -> ACTIVE_REFUND_STATUSES.contains(upper(r.getRequestStatus())))
                .findFirst().orElse(null);

        List<Ticket> allTickets = ticketRepository.findByBooking_BookingId(booking.getBookingId());
        List<Ticket> eligibleTickets = new ArrayList<>();
        BigDecimal ticketCash = BigDecimal.ZERO;
        BigDecimal ticketVoucher = BigDecimal.ZERO;
        for (Ticket t : allTickets) {
            boolean refunded = "REFUNDED".equalsIgnoreCase(t.getTicketStatus()) || "REFUNDED".equalsIgnoreCase(t.getRefundStatus());
            if (!refunded) {
                eligibleTickets.add(t);
                BigDecimal net = (t.getNetPaidAmount() != null && t.getNetPaidAmount().compareTo(BigDecimal.ZERO) > 0)
                        ? t.getNetPaidAmount()
                        : ((t.getDiscountAllocated() != null && t.getDiscountAllocated().compareTo(BigDecimal.ZERO) > 0)
                            ? BigDecimal.ZERO : (t.getPrice() != null ? t.getPrice() : BigDecimal.ZERO));
                ticketCash = ticketCash.add(net);
                ticketVoucher = ticketVoucher.add(t.getDiscountAllocated() != null ? t.getDiscountAllocated() : BigDecimal.ZERO);
            }
        }

        FnbEvaluationResult fnbEval = evaluateBookingFnb(booking);
        boolean hasExistingCompleted = !bookingRefunds.isEmpty()
                && bookingRefunds.stream().anyMatch(r -> COMPLETED_REFUND_STATUSES.contains(upper(r.getRequestStatus())));
        boolean alreadyFullyRefunded = hasExistingCompleted && eligibleTickets.isEmpty() && fnbEval.candidateFnbItems().isEmpty();

        CustomerBankAccount defaultBank = resolveDefaultBankAccount(booking.getUser());
        boolean bankAvail = (existingActive != null && existingActive.getToBin() != null && existingActive.getToAccountNumberEncrypted() != null)
                || defaultBank != null;
        String masked = (existingActive != null && existingActive.getToAccountNumberMasked() != null)
                ? existingActive.getToAccountNumberMasked()
                : (defaultBank != null ? defaultBank.getAccountNumberMasked() : null);

        BigDecimal totalCash = ticketCash.add(fnbEval.fnbEligibleCashVnd());
        BigDecimal totalVoucher = ticketVoucher.add(fnbEval.fnbEligibleVoucherVnd());
        return new BookingImpactCalc(
                booking, true, alreadyFullyRefunded, existingActive,
                eligibleTickets, fnbEval,
                ticketCash, ticketVoucher, totalCash, totalVoucher,
                bankAvail, masked);
    }

    private FnbEvaluationResult evaluateBookingFnb(Booking booking) {
        List<BookingFoodItem> foodItems = bookingFoodItemRepository.findByBooking_BookingId(booking.getBookingId());
        if (foodItems == null || foodItems.isEmpty()) {
            return new FnbEvaluationResult("NONE", "NONE", List.of(), List.of(), List.of(), List.of(),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null);
        }

        Optional<FoodFulfillment> ffOpt = foodFulfillmentRepository.findByBooking_BookingId(booking.getBookingId());
        String ffStatus = ffOpt.map(ff -> upper(ff.getStatus())).orElse("QUEUED");
        boolean orderPreparedNotDelivered = "PREPARING".equals(ffStatus) || "READY".equals(ffStatus);
        boolean orderPickedUp = "PICKED_UP".equals(ffStatus);

        List<RefundRequestItem> candidateItems = new ArrayList<>();
        List<BookingFoodItem> eligibleEntities = new ArrayList<>();
        List<BookingFoodItem> excludedDelivered = new ArrayList<>();
        BigDecimal fnbCash = BigDecimal.ZERO;
        BigDecimal fnbVoucher = BigDecimal.ZERO;
        BigDecimal internalWaste = BigDecimal.ZERO;
        boolean hasUnprepared = false;
        boolean hasPreparedUndelivered = false;
        boolean hasDelivered = false;
        boolean hasCombo = false;

        for (BookingFoodItem bfi : foodItems) {
            int remainingQty = Math.max(0, bfi.getQuantity() - bfi.getRefundedQuantity() - bfi.getReplacementAcceptedQuantity());
            if (remainingQty <= 0) {
                continue;
            }
            boolean itemDelivered = orderPickedUp
                    || "DELIVERED".equalsIgnoreCase(bfi.getDeliveryStatus())
                    || "PICKED_UP".equalsIgnoreCase(bfi.getDeliveryStatus())
                    || bfi.getDeliveredQuantity() >= bfi.getQuantity();
            if (itemDelivered) {
                hasDelivered = true;
                excludedDelivered.add(bfi);
                continue;
            }

            eligibleEntities.add(bfi);
            if (orderPreparedNotDelivered) {
                hasPreparedUndelivered = true;
            } else {
                hasUnprepared = true;
            }

            if ("COMBO".equalsIgnoreCase(bfi.getItemType())) {
                List<BookingFoodItemComponent> comps = componentRepository.findByBookingFoodItem_Id(bfi.getId());
                if (comps != null && !comps.isEmpty()) {
                    hasCombo = true;
                    for (BookingFoodItemComponent comp : comps) {
                        int compRemaining = Math.max(0, comp.getTotalQuantity() - comp.getRefundedQuantity() - comp.getReplacementAcceptedQuantity());
                        if (compRemaining <= 0 || comp.getDeliveredQuantity() >= comp.getTotalQuantity()) {
                            continue;
                        }
                        long[] prev = approvalTxService.computePriorFoodRefundedTotals(booking.getBookingId(), null, comp.getId());
                        long[] est = snapshotService.calculateQuantityRefund(
                                comp.getTotalQuantity(), comp.getNetPaidAmount(), comp.getDiscountAllocated(),
                                comp.getRefundedQuantity(), BigDecimal.valueOf(prev[0]), BigDecimal.valueOf(prev[1]), compRemaining);
                        RefundRequestItem item = new RefundRequestItem();
                        item.setItemKind("COMBO_COMPONENT");
                        item.setBookingFoodItemId(bfi.getId());
                        item.setBookingFoodItemComponentId(comp.getId());
                        item.setItemLabelSnapshot(comp.getComponentNameSnapshot() + " — " + bfi.getProductNameSnapshot());
                        item.setPurchasedQuantity(comp.getTotalQuantity());
                        item.setRequestedQuantity(compRemaining);
                        item.setGrossUnitPrice(comp.getAllocatedUnitPrice());
                        item.setNetPaidAmount(BigDecimal.valueOf(est[0]).setScale(2, RoundingMode.HALF_UP));
                        item.setDiscountAllocatedAmount(BigDecimal.valueOf(est[1]).setScale(2, RoundingMode.HALF_UP));
                        item.setItemStatus("PENDING");
                        candidateItems.add(item);

                        fnbCash = fnbCash.add(item.getNetPaidAmount());
                        fnbVoucher = fnbVoucher.add(item.getDiscountAllocatedAmount());
                        if (orderPreparedNotDelivered) {
                            internalWaste = internalWaste.add(comp.getAllocatedSubtotal() != null ? comp.getAllocatedSubtotal() : item.getNetPaidAmount());
                        }
                    }
                    continue;
                }
            }

            long[] prev = approvalTxService.computePriorFoodRefundedTotals(booking.getBookingId(), bfi.getId(), null);
            long[] est = snapshotService.calculateQuantityRefund(
                    bfi.getQuantity(), bfi.getNetPaidAmount(), bfi.getDiscountAllocated(),
                    bfi.getRefundedQuantity(), BigDecimal.valueOf(prev[0]), BigDecimal.valueOf(prev[1]), remainingQty);
            RefundRequestItem item = new RefundRequestItem();
            item.setItemKind("FOOD_ITEM");
            item.setBookingFoodItemId(bfi.getId());
            item.setItemLabelSnapshot(bfi.getProductNameSnapshot()
                    + (bfi.getVariantNameSnapshot() != null ? " (" + bfi.getVariantNameSnapshot() + ")" : ""));
            item.setPurchasedQuantity(bfi.getQuantity());
            item.setRequestedQuantity(remainingQty);
            item.setGrossUnitPrice(bfi.getUnitPriceSnapshot());
            item.setNetPaidAmount(BigDecimal.valueOf(est[0]).setScale(2, RoundingMode.HALF_UP));
            item.setDiscountAllocatedAmount(BigDecimal.valueOf(est[1]).setScale(2, RoundingMode.HALF_UP));
            item.setItemStatus("PENDING");
            candidateItems.add(item);

            fnbCash = fnbCash.add(item.getNetPaidAmount());
            fnbVoucher = fnbVoucher.add(item.getDiscountAllocatedAmount());
            if (orderPreparedNotDelivered) {
                internalWaste = internalWaste.add(bfi.getSubtotal() != null ? bfi.getSubtotal() : item.getNetPaidAmount());
            }
        }

        String caseLabel;
        if (hasPreparedUndelivered && hasDelivered) caseLabel = "MIXED_PARTIAL";
        else if (hasPreparedUndelivered) caseLabel = "PREPARED_UNDELIVERED";
        else if (hasCombo && hasUnprepared) caseLabel = "COMBO_COMPONENT";
        else if (hasUnprepared) caseLabel = "UNPREPARED";
        else if (hasDelivered) caseLabel = "DELIVERED_EXCLUDED";
        else caseLabel = "NONE";

        List<FoodFulfillment> cancelList = (!eligibleEntities.isEmpty() && ffOpt.isPresent() && !orderPickedUp)
                ? List.of(ffOpt.get()) : List.of();
        String exclNote = excludedDelivered.isEmpty()
                ? null
                : "Automatically excluded " + excludedDelivered.size() + " delivered F&B item(s) (Case C).";

        return new FnbEvaluationResult(
                caseLabel, ffStatus, candidateItems, eligibleEntities, excludedDelivered, cancelList,
                fnbCash.setScale(2, RoundingMode.HALF_UP),
                fnbVoucher.setScale(2, RoundingMode.HALF_UP),
                internalWaste.setScale(2, RoundingMode.HALF_UP),
                exclNote);
    }

    private List<String> evaluateBulkApprovalReadiness(
            RefundRequest rr, List<RefundRequestItem> items, BigDecimal cashVnd, BigDecimal voucherVnd, User actor) {
        List<String> warnings = new ArrayList<>();
        String st = upper(rr.getRequestStatus());
        if (!Set.of("PENDING_REVIEW", "UNDER_VERIFICATION", "VERIFIED").contains(st)) {
            warnings.add("Refund request status (" + st + ") is not eligible for bulk approval.");
        }
        if (items.isEmpty()) {
            warnings.add("No refund items found.");
        }
        boolean needsCash = cashVnd != null && cashVnd.compareTo(BigDecimal.ZERO) > 0;
        boolean needsVoucher = voucherVnd != null && voucherVnd.compareTo(BigDecimal.ZERO) > 0;
        if (!needsCash && !needsVoucher) {
            warnings.add("Total refund value (cash & voucher) is 0.");
        }
        if (needsCash && payoutEligibilityService != null) {
            PayoutEligibilityService.EvaluationResult eval =
                    payoutEligibilityService.evaluateForBusinessApproval(rr, rr.getBooking(), cashVnd, actor);
            if (!eval.eligible()) {
                warnings.addAll(eval.reasons());
            }
        }
        return warnings;
    }

    private BulkRefundRowDto mapToBulkRefundRow(RefundRequest rr, Long actorUserId) {
        BulkRefundRowDto row = new BulkRefundRowDto();
        row.setRefundRequestId(rr.getId());
        row.setRequestCode(rr.getRequestCode());
        if (rr.getIncidentReport() != null) {
            row.setIncidentId(rr.getIncidentReport().getId());
            row.setIncidentCode(rr.getIncidentReport().getIncidentCode());
        }
        Booking b = rr.getBooking();
        if (b != null) {
            row.setBookingId(b.getBookingId());
            row.setBookingCode(b.getBookingCode());
            if (b.getShowtime() != null) {
                row.setShowtimeId(b.getShowtime().getShowtimeId());
                String stLabel = b.getShowtime().getStartAt() != null
                        ? b.getShowtime().getStartAt().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")) : "";
                row.setShowtimeLabel(stLabel);
                if (b.getShowtime().getMovie() != null) {
                    row.setMovieId(b.getShowtime().getMovie().getMovieId());
                    row.setMovieTitle(b.getShowtime().getMovie().getTitle());
                }
            }
        } else {
            row.setBookingCode(rr.getSubmittedOrderCode());
        }
        row.setCustomerName(safe(rr.getCustomerName(), b != null ? resolveCustomerName(b) : "Customer"));
        row.setPurchaseEmail(rr.getPurchaseEmail());
        if (rr.getCinema() != null) {
            row.setCinemaId(rr.getCinema().getCinemaId());
            row.setCinemaName(rr.getCinema().getCinemaName());
        }

        List<RefundRequestItem> items = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rr.getId());
        boolean hasTicket = items.stream().anyMatch(i -> "TICKET".equalsIgnoreCase(i.getItemKind()));
        boolean hasFood = items.stream().anyMatch(i -> "FOOD_ITEM".equalsIgnoreCase(i.getItemKind()));
        boolean hasCombo = items.stream().anyMatch(i -> "COMBO_COMPONENT".equalsIgnoreCase(i.getItemKind()));
        List<String> cats = new ArrayList<>();
        if (hasTicket) cats.add("TICKET");
        if (hasFood) cats.add("FOOD");
        if (hasCombo) cats.add("COMBO");
        row.setCategoryLabel(cats.isEmpty() ? "NONE" : String.join("+", cats));

        BigDecimal cashSum = BigDecimal.ZERO;
        BigDecimal voucherSum = BigDecimal.ZERO;
        for (RefundRequestItem i : items) {
            cashSum = cashSum.add(i.getNetPaidAmount() != null ? i.getNetPaidAmount() : BigDecimal.ZERO);
            voucherSum = voucherSum.add(i.getDiscountAllocatedAmount() != null ? i.getDiscountAllocatedAmount() : BigDecimal.ZERO);
        }
        row.setEligibleCashVnd(cashSum);
        row.setApprovedCashVnd(rr.getApprovedCashTotal());
        row.setEligibleVoucherVnd(voucherSum);
        row.setRequestStatus(rr.getRequestStatus());
        row.setPayoutStatus(rr.getPayoutStatus());
        row.setWorkflowStatus(rr.getWorkflowStatus());
        row.setBankDetailsAvailable(rr.getToBin() != null && !rr.getToBin().isBlank() && rr.getToAccountNumberEncrypted() != null);
        row.setMaskedBankAccount(rr.getToAccountNumberMasked());

        if (rr.getIncidentReport() != null && b != null) {
            String dedupKey = "SHOWTIME_CANCEL_NOTICE:" + rr.getIncidentReport().getId() + ":" + b.getBookingId();
            row.setEmailDeliveryStatus(emailOutboxRepository.findByDedupKey(dedupKey).map(EmailOutbox::getStatus).orElse("NONE"));
        } else {
            row.setEmailDeliveryStatus("NONE");
        }

        User actor = userRepository.findById(actorUserId).orElse(null);
        List<String> approvalWarnings = actor != null
                ? evaluateBulkApprovalReadiness(rr, items, cashSum, voucherSum, actor)
                : List.of("Actor not found");
        row.setValidationWarnings(approvalWarnings);
        row.setEligibleForApproval(approvalWarnings.isEmpty());
        boolean payoutReady = payoutEligibilityService != null && payoutEligibilityService.evaluate(rr, true, actorUserId).eligible();
        row.setEligibleForPayout(payoutReady);
        return row;
    }

    private IncidentSummaryDto buildIncidentSummary(IncidentReport ir) {
        IncidentSummaryDto s = new IncidentSummaryDto();
        s.setIncidentId(ir.getId());
        s.setIncidentCode(ir.getIncidentCode());
        s.setIncidentType(ir.getIncidentType());
        s.setLifecycleStatus(ir.getMassIncidentLifecycleStatus() != null ? ir.getMassIncidentLifecycleStatus() : ir.getStatus());
        s.setIncidentStatus(ir.getStatus());
        if (ir.getCinema() != null) {
            s.setCinemaId(ir.getCinema().getCinemaId());
            s.setCinemaName(ir.getCinema().getCinemaName());
        }
        s.setTitle(ir.getTitle());
        s.setCauseClassification(ir.getCauseClassification());
        s.setResponsibleDepartment(ir.getResponsibleDepartment());
        s.setCustomerFacingExplanation(ir.getCustomerFacingExplanation());
        s.setInternalNotes(ir.getManagerNote());
        s.setDiscoveredAt(ir.getDiscoveredAt());
        s.setConfirmedAt(ir.getConfirmedAt());
        s.setFirstNoticeSentAt(ir.getFirstNoticeSentAt());
        s.setNoticeMinutesBeforeShowtime(ir.getNoticeMinutesBeforeShowtime());
        s.setInternalWasteCostVnd(ir.getInternalWasteCostVnd() != null ? ir.getInternalWasteCostVnd() : BigDecimal.ZERO);

        List<IncidentAffectedShowtime> sts = affectedShowtimeRepository.findByIncidentReport_IdOrderByScheduledStartAtAsc(ir.getId());
        s.setAffectedShowtimesCount(sts.size());
        List<IncidentAffectedBooking> bookings = affectedBookingRepository.findByIncidentReport_IdOrderByIdAsc(ir.getId());
        s.setAffectedBookingsCount(bookings.size());
        List<RefundRequest> refunds = refundRequestRepository.findByIncidentReport_IdOrderByCreatedAtDesc(ir.getId());
        s.setRefundCasesGeneratedCount(refunds.size());

        List<EmailOutbox> emails = emailOutboxRepository.findByIncidentIdOrderByCreatedAtDescIdDesc(ir.getId());
        s.setEmailsSentCount((int) emails.stream().filter(e -> "SENT".equalsIgnoreCase(e.getStatus())).count());
        s.setEmailsFailedCount((int) emails.stream().filter(e -> "FAILED".equalsIgnoreCase(e.getStatus())).count());
        s.setEmailsPendingCount((int) emails.stream().filter(e -> Set.of("PENDING", "RETRYING", "PROCESSING").contains(upper(e.getStatus()))).count());

        BigDecimal cashRefunded = BigDecimal.ZERO;
        BigDecimal voucherRestored = BigDecimal.ZERO;
        for (RefundRequest rr : refunds) {
            if ("SUCCEEDED".equalsIgnoreCase(rr.getPayoutStatus()) || "PAYOUT_SUCCEEDED".equalsIgnoreCase(rr.getRequestStatus())
                    || "COMPLETED".equalsIgnoreCase(rr.getRequestStatus())) {
                cashRefunded = cashRefunded.add(rr.getApprovedCashTotal() != null ? rr.getApprovedCashTotal() : BigDecimal.ZERO);
            }
            for (VoucherRecovery vr : voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rr.getId())) {
                if ("GENERATED".equalsIgnoreCase(vr.getStatus()) && vr.getRecoveryAmount() != null) {
                    voucherRestored = voucherRestored.add(vr.getRecoveryAmount());
                }
            }
        }
        s.setTotalCashRefundedVnd(cashRefunded);
        s.setTotalVoucherRestoredVnd(voucherRestored);
        return s;
    }

    private AffectedShowtimeSummaryDto toShowtimeSummary(Showtime st, IncidentAffectedShowtime link) {
        AffectedShowtimeSummaryDto dto = new AffectedShowtimeSummaryDto();
        if (st != null) {
            dto.setShowtimeId(st.getShowtimeId());
            dto.setStartAt(st.getStartAt());
            dto.setEndAt(st.getEndAt());
            dto.setStatus(st.getStatus());
            if (st.getMovie() != null) {
                dto.setMovieId(st.getMovie().getMovieId());
                dto.setMovieTitle(st.getMovie().getTitle());
            }
            if (st.getRoom() != null) {
                dto.setRoomId(st.getRoom().getRoomId());
                dto.setRoomName(st.getRoom().getRoomName());
                if (st.getRoom().getCinema() != null) {
                    dto.setCinemaId(st.getRoom().getCinema().getCinemaId());
                    dto.setCinemaName(st.getRoom().getCinema().getCinemaName());
                }
            }
        }
        if (link != null) {
            dto.setPreviousStatus(link.getPreviousShowtimeStatus());
            dto.setCancelledAt(link.getCancelledAt());
        }
        return dto;
    }

    private AffectedBookingPreviewDto toAffectedBookingPreviewDto(BookingImpactCalc calc) {
        Booking b = calc.booking();
        AffectedBookingPreviewDto dto = new AffectedBookingPreviewDto();
        dto.setBookingId(b.getBookingId());
        dto.setBookingCode(b.getBookingCode());
        dto.setShowtimeId(b.getShowtime() != null ? b.getShowtime().getShowtimeId() : null);
        dto.setBookingStatus(b.getBookingStatus());
        dto.setCustomerUserId(b.getUser() != null ? b.getUser().getUserId() : null);
        dto.setCustomerName(resolveCustomerName(b));
        dto.setCustomerEmail(resolveCustomerEmail(b));
        dto.setTicketCount(calc.eligibleTickets().size());
        dto.setFnbEligibleItemCount(calc.fnbEval().eligibleFoodEntities().size());
        dto.setFnbDeliveredExcludedCount(calc.fnbEval().excludedDeliveredFoodEntities().size());
        dto.setFnbFulfillmentCase(calc.fnbEval().caseClassification());
        dto.setFoodFulfillmentStatus(calc.fnbEval().foodFulfillmentStatus());
        dto.setTicketEligibleCashVnd(calc.ticketCashVnd());
        dto.setFnbEligibleCashVnd(calc.fnbEval().fnbEligibleCashVnd());
        dto.setTotalEligibleCashVnd(calc.totalCashVnd());
        dto.setEligibleVoucherVnd(calc.totalVoucherVnd());
        dto.setInternalWasteCostVnd(calc.fnbEval().internalWasteCostVnd());
        if (calc.existingActiveRefund() != null) {
            dto.setHasExistingActiveRefund(true);
            dto.setExistingRefundRequestId(calc.existingActiveRefund().getId());
            dto.setExistingRefundCode(calc.existingActiveRefund().getRequestCode());
            dto.setExistingRefundStatus(calc.existingActiveRefund().getRequestStatus());
        }
        dto.setAlreadyFullyRefunded(calc.alreadyFullyRefunded());
        dto.setBankDetailsAvailable(calc.bankDetailsAvailable());
        dto.setMaskedBankAccount(calc.maskedBankAccount());
        dto.setExclusionNote(calc.fnbEval().exclusionNote());
        return dto;
    }

    private CustomerBankAccount resolveDefaultBankAccount(User customer) {
        if (customer == null || customer.getUserId() == null) return null;
        List<CustomerBankAccount> list = customerBankAccountRepository.findByUser_UserIdOrderByIsDefaultDescUpdatedAtDesc(customer.getUserId());
        return list.isEmpty() ? null : list.get(0);
    }

    private void recordMassIncidentAudit(String eventType, Long incidentId, User actor, Long cinemaId, Map<String, ?> details) {
        RefundAuditLog logRow = new RefundAuditLog();
        logRow.setEntityType("MASS_INCIDENT");
        logRow.setEntityId(incidentId);
        logRow.setEventType(eventType);
        logRow.setActorUserId(actor != null ? actor.getUserId() : null);
        logRow.setActorRole(actor != null ? actor.getRole() : null);
        logRow.setCinemaId(cinemaId);
        try {
            logRow.setDetailsJson(JSON.writeValueAsString(details));
        } catch (Exception ignored) {
            logRow.setDetailsJson("{}");
        }
        auditLogRepository.save(logRow);
    }

    private static List<Long> deduplicateIds(List<Long> raw) {
        if (raw == null || raw.isEmpty()) return List.of();
        LinkedHashSet<Long> set = new LinkedHashSet<>();
        for (Long id : raw) {
            if (id != null && id > 0) set.add(id);
        }
        return new ArrayList<>(set);
    }

    private static String resolveCustomerName(Booking b) {
        if (b.getGuestName() != null && !b.getGuestName().isBlank()) return b.getGuestName().trim();
        if (b.getUser() != null && b.getUser().getFullName() != null && !b.getUser().getFullName().isBlank()) return b.getUser().getFullName().trim();
        return "Customer";
    }

    private static String resolveCustomerEmail(Booking b) {
        if (b.getGuestEmail() != null && !b.getGuestEmail().isBlank()) return b.getGuestEmail().trim();
        if (b.getUser() != null && b.getUser().getEmail() != null) return b.getUser().getEmail().trim();
        return "";
    }

    private static String csvCell(String val) {
        String s = val == null ? "" : val.replace("\r", " ").replace("\n", " ");
        if (!s.isEmpty() && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@"))) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String trimUpperOrNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String safe(String s, String fallback) {
        return (s == null || s.isBlank()) ? fallback : s.trim();
    }
}
