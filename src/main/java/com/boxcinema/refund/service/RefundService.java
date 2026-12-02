package com.boxcinema.refund.service;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.exception.BusinessException;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.service.BankDataEncryptionService;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import com.boxcinema.refund.dto.*;
import com.boxcinema.refund.provider.PayoutFeeAssessment;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BookingFoodItemRepository bookingFoodItemRepository;
    private final BookingFoodItemComponentRepository componentRepository;
    private final FoodFulfillmentRepository foodFulfillmentRepository;
    private final BookingCheckinRepository checkinRepository;
    private final IncidentReportRepository incidentRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final RefundRequestItemRepository refundRequestItemRepository;
    private final RefundApprovalHistoryRepository historyRepository;
    private final RefundCommunicationRepository communicationRepository;
    private final RefundAuditLogRepository auditLogRepository;
    private final PayOsPayoutTransactionRepository payoutRepository;
    private final VoucherRecoveryRepository voucherRecoveryRepository;
    private final UserRepository userRepository;
    private final CinemaRepository cinemaRepository;
    private final PaymentRepository paymentRepository;
    private final BankDataEncryptionService bankEncryptionService;
    private final EvidenceStorageService evidenceStorageService;
    private final PurchaseSnapshotService snapshotService;
    private final RefundEmailService refundEmailService;
    private final RefundApprovalTxService approvalTxService;
    private final PayOsPayoutService payOsPayoutService;
    private final VoucherRecoveryService voucherRecoveryService;
    private final IncidentService incidentService;
    private final PayoutEligibilityService payoutEligibilityService;
    private final CustomerBankAccountService customerBankAccountService;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Deque<Long>> publicRateBuckets = new ConcurrentHashMap<>();
    private final TransactionTemplate txTemplate;
    private final TransactionTemplate readOnlyTxTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired(required = false)
    private RefundDeadlineService refundDeadlineService;

    @Autowired(required = false)
    private RefundRateLimitService refundRateLimitService;

    @Autowired(required = false)
    private RefundLimitService refundLimitService;

    @Autowired(required = false)
    private RefundAppealService refundAppealService;

    @Autowired(required = false)
    private RefundAppealRepository refundAppealRepository;

    @Autowired(required = false)
    private CinemaRefundAuthorityService cinemaRefundAuthorityService;

    @Autowired(required = false)
    private EmailOutboxRepository emailOutboxRepository;

    @Autowired(required = false)
    private RefundEvidenceFileRepository refundEvidenceFileRepository;

    public void setRefundDeadlineService(RefundDeadlineService refundDeadlineService) {
        this.refundDeadlineService = refundDeadlineService;
        if (this.approvalTxService != null) {
            this.approvalTxService.setRefundDeadlineService(refundDeadlineService);
        }
    }

    public void setRefundRateLimitService(RefundRateLimitService refundRateLimitService) {
        this.refundRateLimitService = refundRateLimitService;
    }

    public void setRefundLimitService(RefundLimitService refundLimitService) {
        this.refundLimitService = refundLimitService;
        if (this.approvalTxService != null) {
            this.approvalTxService.setRefundLimitService(refundLimitService);
        }
        if (this.payOsPayoutService != null) {
            this.payOsPayoutService.setRefundLimitService(refundLimitService);
        }
    }

    public void setRefundAppealService(RefundAppealService refundAppealService) {
        this.refundAppealService = refundAppealService;
    }

    public RefundService(
            BookingRepository bookingRepository,
            TicketRepository ticketRepository,
            BookingSeatRepository bookingSeatRepository,
            BookingFoodItemRepository bookingFoodItemRepository,
            BookingFoodItemComponentRepository componentRepository,
            FoodFulfillmentRepository foodFulfillmentRepository,
            BookingCheckinRepository checkinRepository,
            IncidentReportRepository incidentRepository,
            RefundRequestRepository refundRequestRepository,
            RefundRequestItemRepository refundRequestItemRepository,
            RefundApprovalHistoryRepository historyRepository,
            RefundCommunicationRepository communicationRepository,
            RefundAuditLogRepository auditLogRepository,
            PayOsPayoutTransactionRepository payoutRepository,
            VoucherRecoveryRepository voucherRecoveryRepository,
            UserRepository userRepository,
            CinemaRepository cinemaRepository,
            PaymentRepository paymentRepository,
            BankDataEncryptionService bankEncryptionService,
            EvidenceStorageService evidenceStorageService,
            PurchaseSnapshotService snapshotService,
            RefundEmailService refundEmailService,
            RefundApprovalTxService approvalTxService,
            PayOsPayoutService payOsPayoutService,
            VoucherRecoveryService voucherRecoveryService,
            IncidentService incidentService,
            PayoutEligibilityService payoutEligibilityService) {
        this(bookingRepository, ticketRepository, bookingSeatRepository, bookingFoodItemRepository,
                componentRepository, foodFulfillmentRepository, checkinRepository, incidentRepository,
                refundRequestRepository, refundRequestItemRepository, historyRepository, communicationRepository,
                auditLogRepository, payoutRepository, voucherRecoveryRepository, userRepository,
                cinemaRepository, paymentRepository, bankEncryptionService, evidenceStorageService,
                snapshotService, refundEmailService, approvalTxService, payOsPayoutService,
                voucherRecoveryService, incidentService, payoutEligibilityService, null, null);
    }

    public RefundService(
            BookingRepository bookingRepository,
            TicketRepository ticketRepository,
            BookingSeatRepository bookingSeatRepository,
            BookingFoodItemRepository bookingFoodItemRepository,
            BookingFoodItemComponentRepository componentRepository,
            FoodFulfillmentRepository foodFulfillmentRepository,
            BookingCheckinRepository checkinRepository,
            IncidentReportRepository incidentRepository,
            RefundRequestRepository refundRequestRepository,
            RefundRequestItemRepository refundRequestItemRepository,
            RefundApprovalHistoryRepository historyRepository,
            RefundCommunicationRepository communicationRepository,
            RefundAuditLogRepository auditLogRepository,
            PayOsPayoutTransactionRepository payoutRepository,
            VoucherRecoveryRepository voucherRecoveryRepository,
            UserRepository userRepository,
            CinemaRepository cinemaRepository,
            PaymentRepository paymentRepository,
            BankDataEncryptionService bankEncryptionService,
            EvidenceStorageService evidenceStorageService,
            PurchaseSnapshotService snapshotService,
            RefundEmailService refundEmailService,
            RefundApprovalTxService approvalTxService,
            PayOsPayoutService payOsPayoutService,
            VoucherRecoveryService voucherRecoveryService,
            IncidentService incidentService,
            PayoutEligibilityService payoutEligibilityService,
            PlatformTransactionManager transactionManager) {
        this(bookingRepository, ticketRepository, bookingSeatRepository, bookingFoodItemRepository,
                componentRepository, foodFulfillmentRepository, checkinRepository, incidentRepository,
                refundRequestRepository, refundRequestItemRepository, historyRepository, communicationRepository,
                auditLogRepository, payoutRepository, voucherRecoveryRepository, userRepository,
                cinemaRepository, paymentRepository, bankEncryptionService, evidenceStorageService,
                snapshotService, refundEmailService, approvalTxService, payOsPayoutService,
                voucherRecoveryService, incidentService, payoutEligibilityService, transactionManager, null);
    }

    @Autowired
    public RefundService(
            BookingRepository bookingRepository,
            TicketRepository ticketRepository,
            BookingSeatRepository bookingSeatRepository,
            BookingFoodItemRepository bookingFoodItemRepository,
            BookingFoodItemComponentRepository componentRepository,
            FoodFulfillmentRepository foodFulfillmentRepository,
            BookingCheckinRepository checkinRepository,
            IncidentReportRepository incidentRepository,
            RefundRequestRepository refundRequestRepository,
            RefundRequestItemRepository refundRequestItemRepository,
            RefundApprovalHistoryRepository historyRepository,
            RefundCommunicationRepository communicationRepository,
            RefundAuditLogRepository auditLogRepository,
            PayOsPayoutTransactionRepository payoutRepository,
            VoucherRecoveryRepository voucherRecoveryRepository,
            UserRepository userRepository,
            CinemaRepository cinemaRepository,
            PaymentRepository paymentRepository,
            BankDataEncryptionService bankEncryptionService,
            EvidenceStorageService evidenceStorageService,
            PurchaseSnapshotService snapshotService,
            RefundEmailService refundEmailService,
            RefundApprovalTxService approvalTxService,
            PayOsPayoutService payOsPayoutService,
            VoucherRecoveryService voucherRecoveryService,
            IncidentService incidentService,
            PayoutEligibilityService payoutEligibilityService,
            @Autowired(required = false) PlatformTransactionManager transactionManager,
            @Autowired(required = false) CustomerBankAccountService customerBankAccountService) {
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.bookingFoodItemRepository = bookingFoodItemRepository;
        this.componentRepository = componentRepository;
        this.foodFulfillmentRepository = foodFulfillmentRepository;
        this.checkinRepository = checkinRepository;
        this.incidentRepository = incidentRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.refundRequestItemRepository = refundRequestItemRepository;
        this.historyRepository = historyRepository;
        this.communicationRepository = communicationRepository;
        this.auditLogRepository = auditLogRepository;
        this.payoutRepository = payoutRepository;
        this.voucherRecoveryRepository = voucherRecoveryRepository;
        this.userRepository = userRepository;
        this.cinemaRepository = cinemaRepository;
        this.paymentRepository = paymentRepository;
        this.bankEncryptionService = bankEncryptionService;
        this.evidenceStorageService = evidenceStorageService;
        this.snapshotService = snapshotService;
        this.refundEmailService = refundEmailService;
        this.approvalTxService = approvalTxService;
        this.payOsPayoutService = payOsPayoutService;
        this.voucherRecoveryService = voucherRecoveryService;
        this.incidentService = incidentService;
        this.payoutEligibilityService = payoutEligibilityService;
        this.customerBankAccountService = customerBankAccountService;
        if (transactionManager != null) {
            TransactionTemplate writeTpl = new TransactionTemplate(transactionManager);
            writeTpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
            this.txTemplate = writeTpl;

            TransactionTemplate readTpl = new TransactionTemplate(transactionManager);
            readTpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
            readTpl.setReadOnly(true);
            this.readOnlyTxTemplate = readTpl;
        } else {
            this.txTemplate = null;
            this.readOnlyTxTemplate = null;
        }
    }

    private <T> T runInTx(TransactionTemplate tpl, Supplier<T> action) {
        return tpl != null ? tpl.execute(status -> action.get()) : action.get();
    }

    @Transactional(readOnly = true)
    public OrderLookupResponseDto lookupPublicOrder(String orderCode, String purchaseEmail, String clientIp) {
        enforcePublicRateLimit("lookup:" + (clientIp != null ? clientIp : "unknown"), 30, 60_000L);
        Booking booking = resolveAndVerifyPaidBooking(orderCode, purchaseEmail);
        return buildOrderLookupDto(booking);
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public OrderLookupResponseDto lookupOrderForStaff(String orderCode, String purchaseEmail, Long actorUserId) {
        User actor = requireStaffOrManagerActor(actorUserId);
        if (orderCode == null || orderCode.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LOOKUP_INVALID", "Order or ticket code is required.");
        }
        String cleanCode = orderCode.trim();
        Optional<Booking> bookingOpt = bookingRepository.findByBookingCodeIgnoreCase(cleanCode);
        if (bookingOpt.isEmpty()) {
            bookingOpt = ticketRepository.findByTicketCode(cleanCode.toUpperCase(Locale.ROOT)).map(Ticket::getBooking);
        }
        Booking booking = bookingOpt.orElseThrow(() ->
                new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Order not found."));
        enforceBookingBranchScope(actor, booking);
        if (purchaseEmail != null && !purchaseEmail.isBlank()) {
            resolveAndVerifyPaidBooking(booking.getBookingCode(), purchaseEmail);
        } else {
            String status = booking.getBookingStatus() != null ? booking.getBookingStatus().toUpperCase(Locale.ROOT) : "";
            if (!PayoutEligibilityService.PAYOUT_ELIGIBLE_BOOKING_STATUSES.contains(status)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "ORDER_NOT_PAID",
                        "Only paid/confirmed orders are eligible for refund requests.");
            }
        }
        return buildOrderLookupDto(booking);
    }

    private OrderLookupResponseDto buildOrderLookupDto(Booking booking) {

        OrderLookupResponseDto dto = new OrderLookupResponseDto();
        dto.setBookingId(booking.getBookingId());
        dto.setBookingCode(booking.getBookingCode());
        dto.setOrderType(booking.getOrderType());
        dto.setBookingStatus(booking.getBookingStatus());
        dto.setCinemaId(booking.resolveCinemaId());
        if (booking.getCinema() != null) {
            dto.setCinemaName(booking.getCinema().getCinemaName());
        } else if (booking.getShowtime() != null && booking.getShowtime().getRoom() != null && booking.getShowtime().getRoom().getCinema() != null) {
            dto.setCinemaName(booking.getShowtime().getRoom().getCinema().getCinemaName());
        }
        if (booking.getShowtime() != null) {
            if (booking.getShowtime().getMovie() != null) {
                dto.setMovieTitle(booking.getShowtime().getMovie().getTitle());
            }
            if (booking.getShowtime().getStartAt() != null) {
                dto.setShowtimeStart(booking.getShowtime().getStartAt().format(DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy")));
            }
        }
        dto.setTotalPaidAmount(booking.getTotalAmount());
        dto.setDiscountAmount(booking.getDiscountAmount());
        dto.setVoucherCode(booking.getVoucherCodeSnapshot());

        boolean bookingCheckedIn = checkinRepository.findByBooking_BookingId(booking.getBookingId()).isPresent();
        dto.setCheckedIn(bookingCheckedIn);

        Optional<FoodFulfillment> ffOpt = foodFulfillmentRepository.findByBooking_BookingId(booking.getBookingId());
        dto.setFoodFulfillmentStatus(ffOpt.map(FoodFulfillment::getStatus).orElse("NONE"));

        Long showtimeId = booking.getShowtime() != null ? booking.getShowtime().getShowtimeId() : null;
        boolean hasCinemaIncident = incidentRepository.existsVerifiedIncidentForBookingOrShowtime("CINEMA_INCIDENT", booking.getBookingId(), showtimeId);
        boolean hasFoodIncident = incidentRepository.existsVerifiedIncidentForBookingOrShowtime("PRODUCT_INCIDENT", booking.getBookingId(), showtimeId)
                || incidentRepository.existsVerifiedIncidentForBookingOrShowtime("STAFF_ERROR", booking.getBookingId(), showtimeId);

        IncidentReport verifiedInc = null;
        List<IncidentReport> byBookInc = incidentRepository.findByBooking_BookingIdAndStatus(booking.getBookingId(), "VERIFIED");
        if (!byBookInc.isEmpty()) {
            verifiedInc = byBookInc.get(0);
        } else if (showtimeId != null) {
            List<IncidentReport> byShowInc = incidentRepository.findByShowtime_ShowtimeIdAndStatus(showtimeId, "VERIFIED");
            if (!byShowInc.isEmpty()) {
                verifiedInc = byShowInc.get(0);
            }
        }
        if (refundDeadlineService != null) {
            RefundDeadlineService.DeadlineEvaluation dl = refundDeadlineService.evaluate(booking, verifiedInc);
            dto.setRefundDeadlineAt(dl.deadlineAt());
            dto.setDeadlineBasis(dl.deadlineBasis());
            dto.setDeadlineExceeded(dl.deadlineExceeded());
        }

        List<Ticket> tickets = ticketRepository.findByBooking_BookingId(booking.getBookingId());
        Map<Long, BookingSeat> seatMap = new HashMap<>();
        for (BookingSeat bs : bookingSeatRepository.findByBooking_BookingId(booking.getBookingId())) {
            seatMap.put(bs.getBookingSeatId(), bs);
        }
        for (Ticket t : tickets) {
            BookingSeat bs = seatMap.get(t.getBookingSeatId());
            String label = bs != null ? ("Ticket " + bs.getSeatLabelSnapshot() + " (" + t.getTicketCode() + ")") : t.getTicketCode();
            boolean hasActiveOrApproved = refundRequestItemRepository.existsActiveOrApprovedTicket(t.getTicketId());
            boolean isRefunded = "REFUNDED".equalsIgnoreCase(t.getTicketStatus()) || "REFUNDED".equalsIgnoreCase(t.getRefundStatus());
            boolean isConflictUnissued = "CONFLICT_UNISSUED".equalsIgnoreCase(t.getTicketStatus());
            boolean ticketCheckedIn = !isConflictUnissued
                    && ("USED".equalsIgnoreCase(t.getTicketStatus())
                    || "CHECKED_IN".equalsIgnoreCase(t.getTicketStatus())
                    || t.getCheckedInAt() != null);

            OrderLookupResponseDto.OrderItemOption opt = new OrderLookupResponseDto.OrderItemOption();
            opt.setItemKind("TICKET");
            opt.setTargetId(t.getTicketId());
            opt.setLabel(label);
            opt.setPurchasedQuantity(1);
            opt.setAlreadyRefundedQuantity(isRefunded ? 1 : 0);
            opt.setActiveRequestedQuantity(hasActiveOrApproved && !isRefunded ? 1 : 0);
            opt.setRemainingRefundableQuantity((isRefunded || hasActiveOrApproved) ? 0 : 1);
            opt.setGrossAmount(t.getGrossPrice() != null && t.getGrossPrice().compareTo(BigDecimal.ZERO) > 0 ? t.getGrossPrice() : t.getPrice());
            opt.setDiscountAllocated(t.getDiscountAllocated());
            opt.setNetPaidAmount(t.getNetPaidAmount() != null && t.getNetPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? t.getNetPaidAmount() : t.getPrice());
            opt.setItemStatus(t.getTicketStatus());
            opt.setCheckedIn(ticketCheckedIn);
            opt.setEligibleHint(!isRefunded && !hasActiveOrApproved && (isConflictUnissued || !ticketCheckedIn || hasCinemaIncident));
            if (isRefunded) opt.setEligibilityNote("Already refunded");
            else if (hasActiveOrApproved) opt.setEligibilityNote("Refund request already pending");
            else if (isConflictUnissued) opt.setEligibilityNote("Seat conflict on late payment — eligible for full refund");
            else if (ticketCheckedIn && !hasCinemaIncident) opt.setEligibilityNote("Checked-in (requires verified cinema incident)");
            else opt.setEligibilityNote("Eligible for review");
            dto.getItems().add(opt);
        }

        List<BookingFoodItemComponent> allComps = componentRepository.findByBooking_BookingId(booking.getBookingId());
        Map<Long, List<BookingFoodItemComponent>> compMap = new LinkedHashMap<>();
        for (BookingFoodItemComponent c : allComps) {
            if (c.getBookingFoodItem() != null) {
                compMap.computeIfAbsent(c.getBookingFoodItem().getId(), k -> new ArrayList<>()).add(c);
            }
        }

        for (BookingFoodItem bfi : bookingFoodItemRepository.findByBooking_BookingId(booking.getBookingId())) {
            if ("COMBO".equalsIgnoreCase(bfi.getItemType()) && compMap.containsKey(bfi.getId())) {
                for (BookingFoodItemComponent comp : compMap.get(bfi.getId())) {
                    int activeQty = refundRequestItemRepository.sumPendingComponentQty(comp.getId());
                    int maxRemaining = Math.max(0, comp.getTotalQuantity() - comp.getRefundedQuantity() - comp.getReplacementAcceptedQuantity() - activeQty);
                    OrderLookupResponseDto.OrderItemOption opt = new OrderLookupResponseDto.OrderItemOption();
                    opt.setItemKind("COMBO_COMPONENT");
                    opt.setTargetId(comp.getId());
                    opt.setParentLabel(bfi.getProductNameSnapshot());
                    opt.setLabel(comp.getComponentNameSnapshot() + (comp.getVariantNameSnapshot() != null ? " (" + comp.getVariantNameSnapshot() + ")" : "") + " — from " + bfi.getProductNameSnapshot());
                    opt.setPurchasedQuantity(comp.getTotalQuantity());
                    opt.setDeliveredQuantity(comp.getDeliveredQuantity());
                    opt.setReplacementAcceptedQuantity(comp.getReplacementAcceptedQuantity());
                    opt.setAlreadyRefundedQuantity(comp.getRefundedQuantity());
                    opt.setActiveRequestedQuantity(activeQty);
                    opt.setRemainingRefundableQuantity(maxRemaining);
                    opt.setGrossAmount(comp.getAllocatedSubtotal());
                    opt.setDiscountAllocated(comp.getDiscountAllocated());
                    opt.setNetPaidAmount(comp.getNetPaidAmount());
                    opt.setItemStatus(comp.getDeliveryStatus());
                    boolean allDelivered = comp.getDeliveredQuantity() >= comp.getTotalQuantity();
                    opt.setEligibleHint(maxRemaining > 0 && (!allDelivered || hasFoodIncident));
                    opt.setEligibilityNote(buildFoodEligibilityNote(maxRemaining, comp.getDeliveredQuantity(), comp.getTotalQuantity(), comp.getReplacementAcceptedQuantity(), hasFoodIncident));
                    dto.getItems().add(opt);
                }
            } else {
                int activeQty = refundRequestItemRepository.sumPendingFoodQty(bfi.getId());
                int maxRemaining = Math.max(0, bfi.getQuantity() - bfi.getRefundedQuantity() - bfi.getReplacementAcceptedQuantity() - activeQty);
                OrderLookupResponseDto.OrderItemOption opt = new OrderLookupResponseDto.OrderItemOption();
                opt.setItemKind("FOOD_ITEM");
                opt.setTargetId(bfi.getId());
                opt.setLabel(bfi.getProductNameSnapshot() + (bfi.getVariantNameSnapshot() != null ? " (" + bfi.getVariantNameSnapshot() + ")" : ""));
                opt.setPurchasedQuantity(bfi.getQuantity());
                opt.setDeliveredQuantity(bfi.getDeliveredQuantity());
                opt.setReplacementAcceptedQuantity(bfi.getReplacementAcceptedQuantity());
                opt.setAlreadyRefundedQuantity(bfi.getRefundedQuantity());
                opt.setActiveRequestedQuantity(activeQty);
                opt.setRemainingRefundableQuantity(maxRemaining);
                opt.setGrossAmount(bfi.getSubtotal());
                opt.setDiscountAllocated(bfi.getDiscountAllocated());
                opt.setNetPaidAmount(bfi.getNetPaidAmount() != null && bfi.getNetPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? bfi.getNetPaidAmount() : bfi.getSubtotal());
                opt.setItemStatus(bfi.getDeliveryStatus());
                boolean allDelivered = bfi.getDeliveredQuantity() >= bfi.getQuantity();
                opt.setEligibleHint(maxRemaining > 0 && (!allDelivered || hasFoodIncident));
                opt.setEligibilityNote(buildFoodEligibilityNote(maxRemaining, bfi.getDeliveredQuantity(), bfi.getQuantity(), bfi.getReplacementAcceptedQuantity(), hasFoodIncident));
                dto.getItems().add(opt);
            }
        }
        return dto;
    }

    public RefundRequestDetailDto submitPublicRefundRequest(PublicRefundSubmitRequestDto req, Long loggedInUserId, String clientIp) {
        String emailNorm = req.getPurchaseEmail() != null ? req.getPurchaseEmail().trim().toLowerCase(Locale.ROOT) : "";

        if (req.getReasonCategory() == null || req.getReasonCategory().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED", "Refund reason category is required.");
        }
        if (req.getDescription() == null || req.getDescription().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DESCRIPTION_REQUIRED", "Please describe the issue.");
        }
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEMS_REQUIRED", "Please select at least one ticket, food item, or combo component.");
        }

        ResolvedBankPayload bankPayload = resolveBankPayload(
                req.getSavedBankAccountId(),
                req.getToBin(),
                req.getToAccountNumber(),
                req.getConfirmAccountNumber(),
                req.getBankAccountName(),
                req.getBankNote(),
                loggedInUserId);
        String cleanEvidence = evidenceStorageService.sanitizeEvidenceUrl(req.getEvidenceUrl());

        if (refundRateLimitService != null) {
            refundRateLimitService.checkRefundCreateLimit(loggedInUserId, clientIp);
        } else {
            enforcePublicRateLimit("submit:" + (clientIp != null ? clientIp : "unknown") + ":" + emailNorm, 10, 300_000L);
        }

        // Resolve bookingId in a separate read-only TX BEFORE the write TX so InnoDB REPEATABLE READ
        // never establishes a stale snapshot before bookingRepository.findByIdForUpdate(bookingId).
        Long bookingId = runInTx(readOnlyTxTemplate,
                () -> resolveAndVerifyPaidBooking(req.getOrderCode(), req.getPurchaseEmail()).getBookingId());

        return runInTx(txTemplate, () -> submitPublicRefundRequestTx(
                req, loggedInUserId, clientIp, emailNorm, bankPayload, cleanEvidence, bookingId, null));
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    public RefundRequestDetailDto submitStaffRefundRequest(
            PublicRefundSubmitRequestDto req, Long actorUserId, String clientIp) {
        User staffActor = requireStaffOrManagerActor(actorUserId);
        if (req == null || req.getOrderCode() == null || req.getOrderCode().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LOOKUP_INVALID", "Order code is required.");
        }
        if (req.getReasonCategory() == null || req.getReasonCategory().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED", "Refund reason category is required.");
        }
        if (req.getDescription() == null || req.getDescription().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DESCRIPTION_REQUIRED", "Please describe the issue.");
        }
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEMS_REQUIRED",
                    "Please select at least one ticket, food item, or combo component.");
        }
        if (req.getSavedBankAccountId() != null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SAVED_BANK_NOT_ALLOWED_FOR_STAFF",
                    "Counter refund intake requires explicit recipient bank account details.");
        }

        ResolvedBankPayload bankPayload = resolveBankPayload(
                null,
                req.getToBin(),
                req.getToAccountNumber(),
                req.getConfirmAccountNumber(),
                req.getBankAccountName(),
                req.getBankNote(),
                null);
        String cleanEvidence = evidenceStorageService.sanitizeEvidenceUrl(req.getEvidenceUrl());

        record StaffPreBooking(Long bookingId, String resolvedEmail) {}
        StaffPreBooking pre = runInTx(readOnlyTxTemplate, () -> {
            String cleanCode = req.getOrderCode().trim();
            Optional<Booking> bookingOpt = bookingRepository.findByBookingCodeIgnoreCase(cleanCode);
            if (bookingOpt.isEmpty()) {
                bookingOpt = ticketRepository.findByTicketCode(cleanCode.toUpperCase(Locale.ROOT)).map(Ticket::getBooking);
            }
            Booking b = bookingOpt.orElseThrow(() ->
                    new BusinessException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));
            enforceBookingBranchScope(staffActor, b);
            String storedEmail = (b.getUser() != null && b.getUser().getEmail() != null && !b.getUser().getEmail().isBlank())
                    ? b.getUser().getEmail()
                    : b.getGuestEmail();
            String candidateEmail = (req.getPurchaseEmail() != null && !req.getPurchaseEmail().isBlank())
                    ? req.getPurchaseEmail().trim().toLowerCase(Locale.ROOT)
                    : (storedEmail != null ? storedEmail.trim().toLowerCase(Locale.ROOT) : "");
            if (candidateEmail.isBlank()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "CUSTOMER_EMAIL_REQUIRED",
                        "Customer purchase email is required for refund notification and tracking.");
            }
            if (req.getPurchaseEmail() != null && !req.getPurchaseEmail().isBlank()) {
                resolveAndVerifyPaidBooking(b.getBookingCode(), candidateEmail);
            } else {
                String status = b.getBookingStatus() != null ? b.getBookingStatus().toUpperCase(Locale.ROOT) : "";
                if (!PayoutEligibilityService.PAYOUT_ELIGIBLE_BOOKING_STATUSES.contains(status)) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "ORDER_NOT_PAID",
                            "Only paid/confirmed orders are eligible for refund requests.");
                }
            }
            return new StaffPreBooking(b.getBookingId(), candidateEmail);
        });

        return runInTx(txTemplate, () -> submitPublicRefundRequestTx(
                req, null, clientIp, pre.resolvedEmail(), bankPayload, cleanEvidence, pre.bookingId(), staffActor));
    }

    private RefundRequestDetailDto submitPublicRefundRequestTx(
            PublicRefundSubmitRequestDto req, Long loggedInUserId, String clientIp, String emailNorm,
            ResolvedBankPayload bankPayload, String cleanEvidence, Long bookingId, User staffIntakeActor) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found or email mismatch."));

        if (staffIntakeActor != null) {
            enforceBookingBranchScope(staffIntakeActor, booking);
        } else if (booking.getUser() != null
                && (loggedInUserId == null || !booking.getUser().getUserId().equals(loggedInUserId))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "BANK_ACCOUNT_ACCESS_DENIED",
                    "Authentication as the booking owner is required to submit a refund request for a member order.");
        }

        String holderNormalized = bankPayload.holderNormalized();
        Long cinemaId = booking.resolveCinemaId();
        Cinema cinema = cinemaId != null ? cinemaRepository.findById(cinemaId).orElse(null) : null;
        if (cinema == null && staffIntakeActor != null && staffIntakeActor.getCinemaId() != null) {
            cinema = cinemaRepository.findById(staffIntakeActor.getCinemaId()).orElse(null);
        }
        if (cinema == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CINEMA_NOT_FOUND", "Cinema branch could not be resolved for this order.");
        }

        String resolvedCustomerName = req.getCustomerName() != null && !req.getCustomerName().isBlank()
                ? req.getCustomerName().trim()
                : (booking.getGuestName() != null && !booking.getGuestName().isBlank()
                    ? booking.getGuestName()
                    : (booking.getUser() != null ? booking.getUser().getFullName() : null));

        Long resolvedSavedBankId = bankPayload.savedBankAccountId();
        if (Boolean.TRUE.equals(req.getSaveBankAccount())
                && loggedInUserId != null
                && resolvedSavedBankId == null
                && customerBankAccountService != null) {
            resolvedSavedBankId = customerBankAccountService.saveFromRefundIfAbsent(
                    loggedInUserId,
                    bankPayload.bankBin(),
                    bankPayload.bankName(),
                    bankPayload.encryptedAccount(),
                    bankPayload.maskedAccount(),
                    bankPayload.accountHash(),
                    holderNormalized,
                    bankPayload.bankNote());
        }

        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setRequestCode(generateRefundCode());
        refundRequest.setBooking(booking);
        refundRequest.setCinema(cinema);
        refundRequest.setCustomerUser(booking.getUser() != null ? booking.getUser()
                : (loggedInUserId != null ? userRepository.findById(loggedInUserId).orElse(null) : null));
        refundRequest.setCustomerName(resolvedCustomerName);
        refundRequest.setCustomerPhone(req.getCustomerPhone() != null && !req.getCustomerPhone().isBlank()
                ? req.getCustomerPhone().trim() : booking.getGuestPhone());
        refundRequest.setPurchaseEmail(emailNorm);
        refundRequest.setSubmittedOrderCode(req.getOrderCode().trim().toUpperCase(Locale.ROOT));
        refundRequest.setReasonCategory(req.getReasonCategory().trim().toUpperCase(Locale.ROOT));
        refundRequest.setDescription(req.getDescription().trim());
        refundRequest.setEvidenceUrl(cleanEvidence);
        refundRequest.setToBin(bankPayload.bankBin());
        refundRequest.setToBankName(bankPayload.bankName());
        refundRequest.setToAccountNumberEncrypted(bankPayload.encryptedAccount());
        refundRequest.setToAccountNumberMasked(bankPayload.maskedAccount());
        refundRequest.setToAccountNumberHash(bankPayload.accountHash());
        refundRequest.setAccountHolderName(holderNormalized);
        refundRequest.setBankNote(bankPayload.bankNote());
        refundRequest.setSavedBankAccountId(resolvedSavedBankId);
        refundRequest.setRequestStatus("PENDING_REVIEW");
        refundRequest.setPayoutStatus("NOT_REQUIRED");
        refundRequest.setVoucherStatus("NOT_REQUIRED");
        refundRequest.setRefundMethod(com.boxcinema.common.enums.RefundMethod.BANK_PAYOUT.name());

        Optional<Payment> origPaidOpt = paymentRepository.findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(
                booking.getBookingId(), "PAID");
        if (origPaidOpt.isPresent()) {
            Payment pay = origPaidOpt.get();
            refundRequest.setOriginalPaymentId(pay.getPaymentId());
            refundRequest.setOriginalPaymentRef(pay.getProviderTransactionId() != null
                    ? pay.getProviderTransactionId() : pay.getPaymentLinkId());
        }

        Long showtimeId = booking.getShowtime() != null ? booking.getShowtime().getShowtimeId() : null;
        List<IncidentReport> verifiedIncidents = incidentRepository.findByBooking_BookingIdAndStatus(booking.getBookingId(), "VERIFIED");
        if (verifiedIncidents.isEmpty() && showtimeId != null) {
            verifiedIncidents = incidentRepository.findByShowtime_ShowtimeIdAndStatus(showtimeId, "VERIFIED");
        }
        if (!verifiedIncidents.isEmpty()) {
            refundRequest.setIncidentReport(verifiedIncidents.get(0));
        }

        RefundDeadlineService effectiveDeadlineService = refundDeadlineService != null
                ? refundDeadlineService
                : new RefundDeadlineService();
        LocalDateTime submissionNow = effectiveDeadlineService.now();
        refundRequest.setCreatedAt(submissionNow);
        refundRequest.setUpdatedAt(submissionNow);
        RefundDeadlineService.DeadlineEvaluation deadlineEval =
                "FNB_PAID_BUT_UNAVAILABLE".equalsIgnoreCase(req.getReasonCategory())
                        ? effectiveDeadlineService.evaluateForFnb(booking, refundRequest.getIncidentReport(), true, 24, null, submissionNow)
                        : effectiveDeadlineService.evaluate(booking, refundRequest.getIncidentReport(), submissionNow);
        refundRequest.setRefundDeadlineAt(deadlineEval.deadlineAt());
        refundRequest.setDeadlineBasis(deadlineEval.deadlineBasis());
        refundRequest.setDeadlineExceeded(deadlineEval.deadlineExceeded());

        refundRequest = refundRequestRepository.save(refundRequest);

        List<RefundRequestItem> itemEntities = new ArrayList<>();
        BigDecimal requestedCashTotal = BigDecimal.ZERO;
        Set<String> seenTargets = new HashSet<>();

        for (PublicRefundSubmitRequestDto.RequestedItemDto itemReq : req.getItems()) {
            String kind = itemReq.getItemKind() != null ? itemReq.getItemKind().trim().toUpperCase(Locale.ROOT) : "";
            Long targetId = itemReq.getTargetId();
            if (targetId == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ITEM", "Item targetId is required.");
            }
            if (!seenTargets.add(kind + ":" + targetId)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "DUPLICATE_ITEM_IN_REQUEST",
                        "Duplicate item selected in the same request.");
            }

            RefundRequestItem entity = new RefundRequestItem();
            entity.setRefundRequest(refundRequest);
            entity.setItemKind(kind);

            if ("TICKET".equals(kind)) {
                Ticket t = ticketRepository.findById(targetId)
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "TICKET_NOT_FOUND", "Ticket not found."));
                if (!t.getBooking().getBookingId().equals(booking.getBookingId())) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEM_MISMATCH", "Ticket does not belong to this order.");
                }
                if ("REFUNDED".equalsIgnoreCase(t.getTicketStatus())
                        || "REFUNDED".equalsIgnoreCase(t.getRefundStatus())
                        || refundRequestItemRepository.existsActiveOrApprovedTicket(t.getTicketId())) {
                    throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_REFUND_REQUEST",
                            "Ticket " + t.getTicketCode() + " already has an active or completed refund.");
                }
                String seatLabel = bookingSeatRepository.findByBooking_BookingId(booking.getBookingId()).stream()
                        .filter(bs -> bs.getBookingSeatId().equals(t.getBookingSeatId()))
                        .map(BookingSeat::getSeatLabelSnapshot).findFirst().orElse("");
                BigDecimal gross = t.getGrossPrice() != null && t.getGrossPrice().compareTo(BigDecimal.ZERO) > 0 ? t.getGrossPrice() : t.getPrice();
                BigDecimal disc = t.getDiscountAllocated() != null ? t.getDiscountAllocated() : BigDecimal.ZERO;
                BigDecimal net = t.getNetPaidAmount() != null && t.getNetPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? t.getNetPaidAmount() : gross.subtract(disc);

                entity.setTicketId(t.getTicketId());
                entity.setBookingSeatId(t.getBookingSeatId());
                entity.setItemLabelSnapshot("Ticket " + seatLabel + " (" + t.getTicketCode() + ")");
                entity.setPurchasedQuantity(1);
                entity.setRequestedQuantity(1);
                entity.setGrossUnitPrice(gross);
                entity.setDiscountAllocatedAmount(disc);
                entity.setNetPaidAmount(net);
                entity.setActiveLockKey("TICKET:" + t.getTicketId());
                requestedCashTotal = requestedCashTotal.add(net);
            } else if ("FOOD_ITEM".equals(kind)) {
                BookingFoodItem bfi = bookingFoodItemRepository.findByIdForUpdate(targetId)
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "FOOD_NOT_FOUND", "Food item not found."));
                if (!bfi.getBooking().getBookingId().equals(booking.getBookingId())) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEM_MISMATCH", "Food item does not belong to this order.");
                }
                int active = refundRequestItemRepository.sumPendingFoodQty(bfi.getId());
                int availableQty = bfi.getQuantity() - bfi.getRefundedQuantity() - bfi.getReplacementAcceptedQuantity() - active;
                int reqQty = itemReq.getQuantity();
                if (reqQty <= 0 || reqQty > availableQty) {
                    throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_OR_EXCESS_QTY",
                            "Requested quantity exceeds remaining refundable quantity for " + bfi.getProductNameSnapshot());
                }
                BigDecimal lineNet = bfi.getNetPaidAmount() != null && bfi.getNetPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? bfi.getNetPaidAmount() : bfi.getSubtotal();
                BigDecimal lineDisc = bfi.getDiscountAllocated() != null ? bfi.getDiscountAllocated() : BigDecimal.ZERO;
                long[] prev = approvalTxService.computePriorFoodRefundedTotals(booking.getBookingId(), bfi.getId(), null);
                long[] est = snapshotService.calculateQuantityRefund(bfi.getQuantity(), lineNet, lineDisc,
                        bfi.getRefundedQuantity(), BigDecimal.valueOf(prev[0]), BigDecimal.valueOf(prev[1]), reqQty);

                entity.setBookingFoodItemId(bfi.getId());
                entity.setItemLabelSnapshot(bfi.getProductNameSnapshot() + (bfi.getVariantNameSnapshot() != null ? " (" + bfi.getVariantNameSnapshot() + ")" : ""));
                entity.setPurchasedQuantity(bfi.getQuantity());
                entity.setRequestedQuantity(reqQty);
                entity.setGrossUnitPrice(bfi.getUnitPriceSnapshot());
                entity.setDiscountAllocatedAmount(BigDecimal.valueOf(est[1]).setScale(2, RoundingMode.HALF_UP));
                entity.setNetPaidAmount(BigDecimal.valueOf(est[0]).setScale(2, RoundingMode.HALF_UP));
                entity.setActiveLockKey("FOOD:" + bfi.getId() + ":" + refundRequest.getId());
                requestedCashTotal = requestedCashTotal.add(entity.getNetPaidAmount());
            } else if ("COMBO_COMPONENT".equals(kind)) {
                BookingFoodItemComponent comp = componentRepository.findByIdForUpdate(targetId)
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "COMPONENT_NOT_FOUND", "Combo component not found."));
                if (!comp.getBooking().getBookingId().equals(booking.getBookingId())) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "ITEM_MISMATCH", "Combo component does not belong to this order.");
                }
                int active = refundRequestItemRepository.sumPendingComponentQty(comp.getId());
                int availableQty = comp.getTotalQuantity() - comp.getRefundedQuantity() - comp.getReplacementAcceptedQuantity() - active;
                int reqQty = itemReq.getQuantity();
                if (reqQty <= 0 || reqQty > availableQty) {
                    throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_OR_EXCESS_QTY",
                            "Requested quantity exceeds remaining refundable quantity for " + comp.getComponentNameSnapshot());
                }
                long[] prev = approvalTxService.computePriorFoodRefundedTotals(booking.getBookingId(), null, comp.getId());
                long[] est = snapshotService.calculateQuantityRefund(comp.getTotalQuantity(), comp.getNetPaidAmount(), comp.getDiscountAllocated(),
                        comp.getRefundedQuantity(), BigDecimal.valueOf(prev[0]), BigDecimal.valueOf(prev[1]), reqQty);

                entity.setBookingFoodItemId(comp.getBookingFoodItem() != null ? comp.getBookingFoodItem().getId() : null);
                entity.setBookingFoodItemComponentId(comp.getId());
                entity.setItemLabelSnapshot(comp.getComponentNameSnapshot()
                        + (comp.getVariantNameSnapshot() != null ? " (" + comp.getVariantNameSnapshot() + ")" : "")
                        + (comp.getBookingFoodItem() != null ? " — " + comp.getBookingFoodItem().getProductNameSnapshot() : ""));
                entity.setPurchasedQuantity(comp.getTotalQuantity());
                entity.setRequestedQuantity(reqQty);
                entity.setGrossUnitPrice(comp.getAllocatedUnitPrice());
                entity.setDiscountAllocatedAmount(BigDecimal.valueOf(est[1]).setScale(2, RoundingMode.HALF_UP));
                entity.setNetPaidAmount(BigDecimal.valueOf(est[0]).setScale(2, RoundingMode.HALF_UP));
                entity.setActiveLockKey("COMP:" + comp.getId() + ":" + refundRequest.getId());
                requestedCashTotal = requestedCashTotal.add(entity.getNetPaidAmount());
            } else {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ITEM_KIND", "Unsupported item kind: " + kind);
            }

            itemEntities.add(entity);
        }

        try {
            refundRequestItemRepository.saveAll(itemEntities);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_REFUND_REQUEST",
                    "An active refund request already exists for one or more selected items.");
        }

        refundRequest.setRequestedCashTotal(requestedCashTotal.setScale(2, RoundingMode.HALF_UP));
        refundRequest = refundRequestRepository.save(refundRequest);
        if (cleanEvidence != null && evidenceStorageService != null) {
            evidenceStorageService.linkEvidenceToRefund(
                    cleanEvidence,
                    refundRequest.getId(),
                    staffIntakeActor != null ? staffIntakeActor.getUserId() : loggedInUserId,
                    clientIp);
        }

        RefundApprovalHistory h = new RefundApprovalHistory();
        h.setRefundRequest(refundRequest);
        if (staffIntakeActor != null) {
            h.setActorUser(staffIntakeActor);
            h.setActorRole(staffIntakeActor.getRole());
            h.setAction("SUBMITTED_BY_STAFF");
            h.setNewStatus("PENDING_REVIEW");
            h.setNote("Submitted at branch counter by " + staffIntakeActor.getFullName()
                    + " with masked payout account " + bankPayload.maskedAccount());
        } else {
            h.setActorUser(refundRequest.getCustomerUser());
            h.setActorRole(refundRequest.getCustomerUser() != null ? "CUSTOMER" : "CUSTOMER_GUEST");
            h.setAction("SUBMITTED");
            h.setNewStatus("PENDING_REVIEW");
            h.setNote("Submitted via /contact with masked payout account " + bankPayload.maskedAccount());
        }
        historyRepository.save(h);

        RefundCommunication comm = new RefundCommunication();
        comm.setRefundRequest(refundRequest);
        comm.setSenderType(staffIntakeActor != null ? "STAFF" : "CUSTOMER");
        comm.setSenderUser(staffIntakeActor != null ? staffIntakeActor : refundRequest.getCustomerUser());
        comm.setSenderName(staffIntakeActor != null ? staffIntakeActor.getFullName() : refundRequest.getCustomerName());
        comm.setMessage(refundRequest.getDescription());
        comm.setAttachmentUrl(cleanEvidence);
        communicationRepository.save(comm);

        RefundAuditLog audit = new RefundAuditLog();
        audit.setRefundRequestId(refundRequest.getId());
        audit.setEntityType("REFUND_REQUEST");
        audit.setEntityId(refundRequest.getId());
        audit.setEventType(staffIntakeActor != null ? "REFUND_SUBMITTED_BY_STAFF" : "REFUND_SUBMITTED");
        audit.setActorUserId(staffIntakeActor != null ? staffIntakeActor.getUserId() : loggedInUserId);
        audit.setActorRole(staffIntakeActor != null
                ? staffIntakeActor.getRole()
                : (refundRequest.getCustomerUser() != null ? "CUSTOMER" : "CUSTOMER_GUEST"));
        audit.setCinemaId(cinema.getCinemaId());
        audit.setIpAddress(clientIp);
        audit.setDetailsJson(toJson(Map.of(
                "requestCode", refundRequest.getRequestCode(),
                "maskedAccount", bankPayload.maskedAccount()
        )));
        auditLogRepository.save(audit);

        refundEmailService.enqueueReceivedEmail(refundRequest, itemEntities);
        return mapToDetailDto(refundRequest);
    }

    @Transactional(readOnly = true)
    public List<RefundRequestDetailDto> listCustomerOwnRefunds(Long userId, boolean rejectedOnly) {
        if (userId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        Map<Long, RefundRequest> merged = new LinkedHashMap<>();
        for (RefundRequest r : refundRequestRepository.findByCustomerUser_UserIdOrderByCreatedAtDesc(userId)) {
            merged.put(r.getId(), r);
        }
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            for (RefundRequest r : refundRequestRepository.findByPurchaseEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail().trim())) {
                if (r.getCustomerUser() == null || userId.equals(r.getCustomerUser().getUserId())) {
                    merged.putIfAbsent(r.getId(), r);
                }
            }
        }
        List<RefundRequestDetailDto> result = new ArrayList<>();
        for (RefundRequest r : merged.values()) {
            RefundRequestDetailDto dto = mapToDetailDto(r, false);
            if (!rejectedOnly || dto.isAppealEligible()
                    || "REJECTED".equalsIgnoreCase(dto.getWorkflowStatus())
                    || Set.of("REJECTED", "PAYOUT_REJECTED", "INELIGIBLE").contains(dto.getRequestStatus())) {
                result.add(dto);
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public RefundRequestDetailDto getCustomerOwnRefundDetail(String requestCode, Long userId) {
        if (userId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        RefundRequest req = refundRequestRepository.findByRequestCodeIgnoreCase(requestCode != null ? requestCode.trim() : "")
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND",
                        "Refund request not found: " + requestCode));
        boolean ownsById = req.getCustomerUser() != null && userId.equals(req.getCustomerUser().getUserId());
        boolean ownsByBooking = req.getBooking() != null && req.getBooking().getUser() != null
                && userId.equals(req.getBooking().getUser().getUserId());
        boolean ownsByEmail = req.getCustomerUser() == null
                && user.getEmail() != null && req.getPurchaseEmail() != null
                && user.getEmail().trim().equalsIgnoreCase(req.getPurchaseEmail().trim());
        if (!ownsById && !ownsByBooking && !ownsByEmail) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "REFUND_ACCESS_DENIED",
                    "You do not have permission to view another customer's refund request.");
        }
        return mapToDetailDto(req, false);
    }

    @Transactional(readOnly = true)
    public List<RefundAppealResponseDto> listCustomerOwnAppeals(Long userId) {
        if (userId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
        }
        List<RefundRequestDetailDto> myRefunds = listCustomerOwnRefunds(userId, false);
        List<RefundAppealResponseDto> all = new ArrayList<>();
        if (refundAppealService != null) {
            for (RefundRequestDetailDto r : myRefunds) {
                all.addAll(refundAppealService.getAppealsForRefundRequest(r.getId(), userId, r.getPurchaseEmail()));
            }
        }
        all.sort((a, b) -> {
            LocalDateTime ta = a.getSubmittedAt();
            LocalDateTime tb = b.getSubmittedAt();
            if (ta == null && tb == null) return 0;
            if (ta == null) return 1;
            if (tb == null) return -1;
            return tb.compareTo(ta);
        });
        return all;
    }

    @Transactional(readOnly = true)
    public RefundAppealResponseDto getCustomerOwnAppealByCode(String appealCode, Long userId) {
        if (refundAppealService == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "APPEAL_SERVICE_UNAVAILABLE",
                    "Refund appeal service is not configured.");
        }
        return refundAppealService.getCustomerOwnAppealByCode(appealCode, userId);
    }

    public RefundRequestDetailDto withdrawCustomerOwnRefund(String requestCode, Long userId, String reason) {
        if (userId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
        }
        String cleanCode = requestCode == null ? "" : requestCode.trim();
        RefundRequest req = refundRequestRepository.findByRequestCodeIgnoreCase(cleanCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND",
                        "Refund request not found: " + cleanCode));
        approvalTxService.withdrawByCustomer(req.getId(), userId, reason);
        return getCustomerOwnRefundDetail(cleanCode, userId);
    }

    public static boolean isCustomerWithdrawable(RefundRequest req) {
        if (req == null) return false;
        String rs = req.getRequestStatus() != null ? req.getRequestStatus().trim().toUpperCase(Locale.ROOT) : "";
        String ps = req.getPayoutStatus() != null ? req.getPayoutStatus().trim().toUpperCase(Locale.ROOT) : "NOT_REQUIRED";
        String ws = req.getWorkflowStatus() != null ? req.getWorkflowStatus().trim().toUpperCase(Locale.ROOT) : "";
        boolean reviewable = Set.of("PENDING_REVIEW", "UNDER_VERIFICATION", "MORE_INFO_REQUIRED", "VERIFIED", "ESCALATED_TO_ADMIN").contains(rs);
        boolean noPayoutYet = "NOT_REQUIRED".equals(ps) || ps.isBlank();
        boolean nonTerminalWorkflow = !Set.of(
                "APPROVED", "AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED",
                "PROCESSING", "UNKNOWN", "SUCCESS", "SUCCEEDED", "REJECTED", "CANCELLED"
        ).contains(ws);
        return reviewable && noPayoutYet && nonTerminalWorkflow;
    }

    @Transactional(readOnly = true)
    public List<RefundAuditLog> listAuditLogsForRefund(Long refundRequestId, Long actorUserId) {
        requireBranchAuthorizedActor(refundRequestId, actorUserId);
        return auditLogRepository.findByRefundRequestIdOrderByCreatedAtDesc(refundRequestId);
    }

    @Transactional(readOnly = true)
    public RefundRequestDetailDto lookupPublicRefundStatus(String requestCode, String purchaseEmail, String clientIp) {
        enforcePublicRateLimit("status:" + (clientIp != null ? clientIp : "unknown"), 30, 60_000L);
        RefundRequest req = verifyPublicRefundAccess(requestCode, purchaseEmail);
        return mapToDetailDto(req, false);
    }

    @Transactional
    public RefundRequestDetailDto replyToRefundRequest(String requestCode, String purchaseEmail, String message, String evidenceUrl, String clientIp) {
        enforcePublicRateLimit("reply:" + (clientIp != null ? clientIp : "unknown"), 15, 60_000L);
        RefundRequest lookup = verifyPublicRefundAccess(requestCode, purchaseEmail);
        if (message == null || message.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "MESSAGE_REQUIRED", "Reply message cannot be empty.");
        }
        String cleanUrl = evidenceStorageService.sanitizeEvidenceUrl(evidenceUrl);

        Long bookingId = lookup.getBooking() != null ? lookup.getBooking().getBookingId() : null;
        if (entityManager != null && entityManager.contains(lookup)) {
            entityManager.detach(lookup);
        }
        if (bookingId != null) {
            bookingRepository.findByIdForUpdate(bookingId);
        }
        RefundRequest req = refundRequestRepository.findByIdForUpdate(lookup.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_EMAIL_MISMATCH", "Refund request not found or email mismatch."));

        RefundCommunication comm = new RefundCommunication();
        comm.setRefundRequest(req);
        comm.setSenderType("CUSTOMER");
        comm.setSenderUser(req.getCustomerUser());
        comm.setSenderName(req.getCustomerName());
        comm.setMessage(message.trim());
        comm.setAttachmentUrl(cleanUrl);
        communicationRepository.save(comm);

        if (cleanUrl != null && (req.getEvidenceUrl() == null || req.getEvidenceUrl().isBlank())) {
            req.setEvidenceUrl(cleanUrl);
        }
        if (cleanUrl != null && evidenceStorageService != null) {
            evidenceStorageService.linkEvidenceToRefund(
                    cleanUrl,
                    req.getId(),
                    req.getCustomerUser() != null ? req.getCustomerUser().getUserId() : null,
                    clientIp);
        }
        if ("MORE_INFO_REQUIRED".equalsIgnoreCase(req.getRequestStatus())) {
            req.setRequestStatus("PENDING_REVIEW");
            for (RefundRequestItem item : refundRequestItemRepository.findByRefundRequestIdForUpdate(req.getId())) {
                if ("MORE_INFO_REQUIRED".equalsIgnoreCase(item.getItemStatus())) {
                    item.setItemStatus("PENDING");
                }
            }
        }
        refundRequestRepository.save(req);

        RefundApprovalHistory h = new RefundApprovalHistory();
        h.setRefundRequest(req);
        h.setActorRole("CUSTOMER");
        h.setAction("CUSTOMER_REPLIED");
        h.setPreviousStatus("MORE_INFO_REQUIRED");
        h.setNewStatus(req.getRequestStatus());
        h.setNote("Customer submitted additional information.");
        historyRepository.save(h);

        return mapToDetailDto(req);
    }

    public RefundRequestDetailDto updatePublicRefundBankAccount(
            String requestCode,
            RefundBankUpdateRequestDto req,
            Long loggedInUserId,
            String clientIp) {
        enforcePublicRateLimit("bank-update:" + (clientIp != null ? clientIp : "unknown"), 15, 60_000L);
        String purchaseEmail = req != null ? req.getPurchaseEmail() : null;

        record PreUpdateCheck(Long refundId, Long bookingId) {}
        PreUpdateCheck preCheck = runInTx(readOnlyTxTemplate, () -> {
            RefundRequest lookup = verifyPublicRefundAccess(requestCode, purchaseEmail);
            if (lookup.getCustomerUser() != null
                    && (loggedInUserId == null || !lookup.getCustomerUser().getUserId().equals(loggedInUserId))) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "BANK_ACCOUNT_ACCESS_DENIED",
                        "Authentication as the refund owner is required to update recipient bank account details.");
            }
            Long bId = lookup.getBooking() != null ? lookup.getBooking().getBookingId() : null;
            Long rId = lookup.getId();
            if (entityManager != null && entityManager.contains(lookup)) {
                entityManager.detach(lookup);
            }
            return new PreUpdateCheck(rId, bId);
        });

        ResolvedBankPayload bankPayload = resolveBankPayload(
                req != null ? req.getSavedBankAccountId() : null,
                req != null ? req.getToBin() : null,
                req != null ? req.getToAccountNumber() : null,
                req != null ? req.getConfirmAccountNumber() : null,
                req != null ? req.getBankAccountName() : null,
                req != null ? req.getBankNote() : null,
                loggedInUserId);

        return runInTx(txTemplate, () -> {
            if (preCheck.bookingId() != null) {
                bookingRepository.findByIdForUpdate(preCheck.bookingId());
            }
            RefundRequest locked = refundRequestRepository.findByIdForUpdate(preCheck.refundId())
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_EMAIL_MISMATCH",
                            "Refund request not found or email mismatch."));
            if (!locked.getPurchaseEmail().equalsIgnoreCase(purchaseEmail.trim())) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "REFUND_EMAIL_MISMATCH",
                        "Refund request not found or email mismatch.");
            }
            if (locked.getCustomerUser() != null
                    && (loggedInUserId == null || !locked.getCustomerUser().getUserId().equals(loggedInUserId))) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "BANK_ACCOUNT_ACCESS_DENIED",
                        "Authentication as the refund owner is required to update recipient bank account details.");
            }

            if (!isBankAccountEditable(locked) || payoutRepository.findByActiveRequestLock(locked.getId()).isPresent()) {
                throw new BusinessException(HttpStatus.CONFLICT, "BANK_ACCOUNT_LOCKED_AFTER_APPROVAL",
                        "Recipient bank account is locked after business approval or during payout processing.");
            }

            String oldMasked = (locked.getToBankName() != null ? locked.getToBankName() : "")
                    + " " + (locked.getToAccountNumberMasked() != null ? locked.getToAccountNumberMasked() : "");
            String newMasked = bankPayload.bankName() + " " + bankPayload.maskedAccount();
            String prevStatus = locked.getRequestStatus();

            locked.setToBin(bankPayload.bankBin());
            locked.setToBankName(bankPayload.bankName());
            locked.setToAccountNumberEncrypted(bankPayload.encryptedAccount());
            locked.setToAccountNumberMasked(bankPayload.maskedAccount());
            locked.setToAccountNumberHash(bankPayload.accountHash());
            locked.setAccountHolderName(bankPayload.holderNormalized());
            locked.setBankNote(bankPayload.bankNote());
            locked.setSavedBankAccountId(bankPayload.savedBankAccountId());
            if ("MORE_INFO_REQUIRED".equalsIgnoreCase(prevStatus)) {
                locked.setRequestStatus("PENDING_REVIEW");
                List<RefundRequestItem> lockedItems = refundRequestItemRepository.findByRefundRequestIdForUpdate(locked.getId());
                for (RefundRequestItem item : lockedItems) {
                    if ("MORE_INFO_REQUIRED".equalsIgnoreCase(item.getItemStatus())) {
                        item.setItemStatus("PENDING");
                    }
                }
                refundRequestItemRepository.saveAll(lockedItems);
            }
            locked = refundRequestRepository.save(locked);

            RefundApprovalHistory h = new RefundApprovalHistory();
            h.setRefundRequest(locked);
            h.setActorUser(loggedInUserId != null ? userRepository.findById(loggedInUserId).orElse(null) : locked.getCustomerUser());
            h.setActorRole(locked.getCustomerUser() != null ? "CUSTOMER" : "CUSTOMER_GUEST");
            h.setAction("BANK_ACCOUNT_UPDATED");
            h.setPreviousStatus(prevStatus);
            h.setNewStatus(locked.getRequestStatus());
            h.setNote("Updated bank account: " + oldMasked.trim() + " -> " + newMasked.trim());
            historyRepository.save(h);

            RefundAuditLog audit = new RefundAuditLog();
            audit.setRefundRequestId(locked.getId());
            audit.setEntityType("REFUND_REQUEST");
            audit.setEntityId(locked.getId());
            audit.setEventType("REFUND_BANK_ACCOUNT_UPDATED");
            audit.setActorUserId(loggedInUserId);
            audit.setActorRole(locked.getCustomerUser() != null ? "CUSTOMER" : "CUSTOMER_GUEST");
            audit.setCinemaId(locked.getCinema() != null ? locked.getCinema().getCinemaId() : null);
            audit.setIpAddress(clientIp);
            audit.setDetailsJson(toJson(Map.of(
                    "oldMasked", oldMasked.trim(),
                    "newMasked", newMasked.trim()
            )));
            auditLogRepository.save(audit);

            return mapToDetailDto(locked);
        });
    }

    /**
     * Stage 1 business verification & approval entrypoint.
     * Cash payouts are NEVER dispatched automatically here — approved cash requests enter AWAITING_PAYOUT_APPROVAL
     * for Admin Financial Review (Stage 2). Voucher recovery still runs independently in REQUIRES_NEW.
     */
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto reviewRefundRequest(Long refundRequestId, RefundReviewRequestDto reviewDto, Long actorUserId) {
        RefundApprovalTxService.ReviewOutcome outcome = approvalTxService.applyReviewDecision(refundRequestId, reviewDto, actorUserId);

        // Section 4.5: Only issue recovery voucher immediately on business approval if cash payout == 0 (pure voucher restoration).
        // When cash payout > 0, voucher restoration waits until PayOsPayoutService confirms terminal SUCCEEDED payout.
        if (outcome.triggerVoucherRecovery() && !outcome.cashPayoutRequired()) {
            try {
                voucherRecoveryService.generateRecoveryVoucher(refundRequestId, outcome.firstApprovedItemId(), actorUserId);
            } catch (Exception ex) {
                log.error("Voucher recovery generation failed for refundRequestId={}: {}",
                        refundRequestId, sanitizeLogMessage(ex.getMessage()));
            }
        }
        approvalTxService.syncBookingAndSeatsOnTerminalRefund(refundRequestId);
        return getRefundDetailForStaffOrManager(refundRequestId, actorUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto grantDeadlineException(Long refundRequestId, String reason, Long adminUserId) {
        approvalTxService.grantDeadlineExceptionTx(refundRequestId, reason, adminUserId);
        return getRefundDetailForStaffOrManager(refundRequestId, adminUserId);
    }

    /**
     * Stage 2 (Assigned Manager or Replacement Admin): Single Refund Payout Approval & PayOS Dispatch.
     */
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto approveSinglePayout(Long refundRequestId, String note, Long adminUserId) {
        return approveSinglePayout(refundRequestId, note, null, null, adminUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto approveSinglePayout(Long refundRequestId,
                                                      String note,
                                                      Boolean limitOverrideApproved,
                                                      String limitOverrideReason,
                                                      Long adminUserId) {
        RefundApprovalTxService.PayoutDispatchPrep prep =
                approvalTxService.approvePayoutForDispatchTx(
                        refundRequestId, adminUserId, note, null, limitOverrideApproved, limitOverrideReason);
        if (!prep.proceed()) {
            if (!prep.alreadyProcessed()) {
                throw new BusinessException(HttpStatus.CONFLICT, "PAYOUT_INELIGIBLE", prep.message());
            }
            // Idempotent re-dispatch / reconcile if already PAYOUT_APPROVED or PROCESSING
            RefundRequest current = refundRequestRepository.findById(refundRequestId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
            if ("PAYOUT_APPROVED".equalsIgnoreCase(current.getRequestStatus())
                    || "PAYOUT_PROCESSING".equalsIgnoreCase(current.getRequestStatus())) {
                payOsPayoutService.initiateOrReconcilePayout(refundRequestId, adminUserId, null);
            }
            approvalTxService.syncBookingAndSeatsOnTerminalRefund(refundRequestId);
            return getRefundDetailForStaffOrManager(refundRequestId, adminUserId);
        }

        payOsPayoutService.initiateOrReconcilePayout(refundRequestId, adminUserId, null);
        approvalTxService.syncBookingAndSeatsOnTerminalRefund(refundRequestId);
        return getRefundDetailForStaffOrManager(refundRequestId, adminUserId);
    }

    /**
     * Stage 2 (Assigned Manager or Replacement Admin): Single Refund Payout Rejection with mandatory reason.
     */
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto rejectSinglePayout(Long refundRequestId, String reason, Long adminUserId) {
        approvalTxService.rejectPayoutTx(refundRequestId, adminUserId, reason);
        return getRefundDetailForStaffOrManager(refundRequestId, adminUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto holdPayoutForReverify(Long refundRequestId, String reason, Long adminUserId) {
        approvalTxService.holdForBankReverifyTx(refundRequestId, adminUserId, reason);
        return getRefundDetailForStaffOrManager(refundRequestId, adminUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public PayoutTransactionDetailDto confirmPayoutFailed(Long txId, String reason, Long adminUserId) {
        PayOsPayoutTransaction txMeta = payoutRepository.findById(txId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PAYOUT_NOT_FOUND", "Payout transaction not found."));
        RefundRequest rr = txMeta.getRefundRequest();
        Long cinemaId = (rr != null && rr.getCinema() != null) ? rr.getCinema().getCinemaId() : null;
        requireOperationalAuthority(adminUserId, cinemaId, "CONFIRM_PAYOUT_FAILED", rr != null ? rr.getId() : null);
        PayOsPayoutTransaction tx = payOsPayoutService.confirmPayoutFailedByAdmin(txId, reason, adminUserId);
        return getPayoutTransactionDetail(tx.getId(), adminUserId);
    }

    /**
     * Stage 2: Preview a batch payout selection (count, total VND, eligible vs ineligible items).
     */
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public BatchPayoutPreviewDto previewBatchPayout(List<Long> refundRequestIds, Long adminUserId) {
        User actor = requireManagerOrAdminRead(adminUserId, null);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(actor.getRole());
        boolean isManager = "MANAGER".equalsIgnoreCase(actor.getRole());
        List<Long> orderedIds = deduplicateIds(refundRequestIds);

        BatchPayoutPreviewDto preview = new BatchPayoutPreviewDto();
        preview.setRequestedCount(orderedIds.size());
        if (payOsPayoutService != null) {
            preview.setLivePayoutEnabled(payOsPayoutService.isLivePayoutEnabled());
            preview.setPayoutMode(payOsPayoutService.getMode());
            preview.setProviderName(payOsPayoutService.getPayoutProviderAdapter().getProviderName());
            preview.setConfiguredFeePolicy(payOsPayoutService.getPayoutProviderAdapter()
                    .resolveConfiguredPolicy("LIVE".equalsIgnoreCase(payOsPayoutService.getMode())).name());
        }
        if (orderedIds.isEmpty()) {
            return preview;
        }

        Map<Long, RefundRequest> reqMap = new HashMap<>();
        for (RefundRequest rr : refundRequestRepository.findByIdIn(orderedIds)) {
            if (isManager) {
                Long rrCinemaId = rr.getCinema() != null ? rr.getCinema().getCinemaId() : null;
                if (cinemaRefundAuthorityService != null) {
                    cinemaRefundAuthorityService.validateOperationalAuthorityReadOnly(adminUserId, rrCinemaId, "BATCH_PAYOUT_PREVIEW", rr.getId());
                } else if (actor.getCinemaId() == null || !actor.getCinemaId().equals(rrCinemaId)) {
                    throw new BusinessException(HttpStatus.FORBIDDEN, "CROSS_CINEMA_OPERATION_FORBIDDEN",
                            "Managers can only preview payouts for their assigned cinema.");
                }
            }
            reqMap.put(rr.getId(), rr);
        }
        Set<Long> sharedBeneficiaryIds = findSharedBeneficiaryIdsAcrossDistinctBookings(reqMap.values());

        long totalVnd = 0L;
        int blockedCount = 0;
        for (Long id : orderedIds) {
            RefundRequest rr = reqMap.get(id);
            BatchPayoutPreviewDto.BatchPreviewItemDto item = new BatchPayoutPreviewDto.BatchPreviewItemDto();
            item.setRefundRequestId(id);
            if (rr == null) {
                item.setRequestCode("#" + id);
                item.setEligible(false);
                item.setIneligibleReasons(List.of("Refund request not found."));
                preview.getIneligibleItems().add(item);
                continue;
            }
            PayoutEligibilityService.EvaluationResult eval = payoutEligibilityService.evaluate(rr, true, adminUserId);
            List<String> reasons = new ArrayList<>(eval.reasons());
            boolean eligible = eval.eligible();
            if (sharedBeneficiaryIds.contains(rr.getId())) {
                eligible = false;
                reasons.add("Recipient bank account is duplicated across multiple orders/customers in the same payout batch (SHARED_BENEFICIARY_IN_BATCH).");
            }
            if (isAdmin && cinemaRefundAuthorityService != null && rr.getCinema() != null
                    && cinemaRefundAuthorityService.hasActiveAssignedManager(rr.getCinema().getCinemaId())) {
                eligible = false;
                reasons.add("This cinema has an active Manager — Admins only monitor and do not approve payouts directly (MANAGER_OWNS_CINEMA_OPERATIONS).");
            }
            item.setRequestCode(rr.getRequestCode());
            item.setBookingCode(rr.getBooking() != null ? rr.getBooking().getBookingCode() : rr.getSubmittedOrderCode());
            item.setCustomerName(PayoutEligibilityService.resolveRecipientHolderName(rr, rr.getBooking()));
            item.setPurchaseEmail(rr.getPurchaseEmail());
            item.setCinemaId(rr.getCinema() != null ? rr.getCinema().getCinemaId() : null);
            item.setCinemaName(rr.getCinema() != null ? rr.getCinema().getCinemaName() : null);
            item.setReasonCategory(rr.getReasonCategory());
            item.setVerifierName(rr.getReviewedBy() != null ? rr.getReviewedBy().getFullName() : null);
            item.setToBankName(rr.getToBankName());
            item.setToBin(rr.getToBin());
            item.setToAccountNumberMasked(rr.getToAccountNumberMasked());
            item.setAccountHolderName(rr.getAccountHolderName());
            item.setTransferDescription(PayOsPayoutService.buildTransferDescription(rr.getId()));
            item.setRefundMethod(rr.getRefundMethod());
            item.setAmountVnd(eval.amountVnd());
            item.setRequestStatus(rr.getRequestStatus());
            item.setPayoutStatus(rr.getPayoutStatus());
            item.setWorkflowStatus(rr.getWorkflowStatus());
            if (payOsPayoutService != null && eval.amountVnd() > 0) {
                PayoutFeeAssessment fee = payOsPayoutService.assessFeePreflight(rr, eval.amountVnd());
                item.setFeeClassification(fee.classification().name());
                item.setEstimatedFeeVnd(fee.estimatedFeeVnd());
                item.setNetRecipientVnd(fee.netRecipientVnd());
                item.setTotalDebitVnd(fee.totalDebitVnd());
                item.setGuaranteedFullReceipt(fee.guaranteedFullReceipt());
                item.setFeeBlocked(fee.blocked());
                item.setFeeBlockReason(fee.blocked() ? fee.reason() : null);
                if (fee.blocked()) {
                    blockedCount++;
                }
            }
            item.setEligible(eligible);
            item.setIneligibleReasons(reasons);

            if (eligible) {
                totalVnd += eval.amountVnd();
                preview.getEligibleItems().add(item);
            } else {
                preview.getIneligibleItems().add(item);
            }
        }

        preview.setEligibleCount(preview.getEligibleItems().size());
        preview.setIneligibleCount(preview.getIneligibleItems().size());
        preview.setBlockedCount(blockedCount);
        preview.setTotalAmountVnd(totalVnd);
        return preview;
    }

    /**
     * Stage 2 (Admin only): Executes a Batch Payout where EACH RefundRequest gets its own independent
     * atomic approval + PayOS Payout transaction + unique referenceId & idempotencyKey.
     * Intentionally NON-transactional so PayOS HTTP runs outside DB locks and one failure never rolls back others.
     */
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public BatchPayoutResponseDto executeBatchPayout(BatchPayoutRequestDto requestDto, Long adminUserId) {
        User admin = requireManagerOrAdminRead(adminUserId, null);
        List<Long> orderedIds = requestDto != null ? deduplicateIds(requestDto.getRefundRequestIds()) : List.of();
        if (orderedIds.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BATCH_IDS_REQUIRED",
                    "Please select at least one refund request for batch payout.");
        }
        if (orderedIds.size() > 100) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BATCH_SIZE_EXCEEDED",
                    "Maximum 100 refund requests allowed per batch payout.");
        }

        List<RefundRequest> batchSnapshot = refundRequestRepository.findByIdIn(orderedIds);
        Set<Long> sharedBeneficiaryIds = findSharedBeneficiaryIdsAcrossDistinctBookings(batchSnapshot);
        if (!sharedBeneficiaryIds.isEmpty()) {
            throw new BusinessException(HttpStatus.CONFLICT, "SHARED_BENEFICIARY_IN_BATCH",
                    "Batch payout rejected: multiple refund requests across distinct orders/customers share the same recipient bank account.");
        }

        if (requestDto.getExpectedTotalVnd() != null && !Boolean.FALSE.equals(requestDto.getStrictTotalMatch())) {
            BatchPayoutPreviewDto pre = previewBatchPayout(orderedIds, adminUserId);
            if (pre.getTotalAmountVnd() != requestDto.getExpectedTotalVnd()) {
                throw new BusinessException(HttpStatus.CONFLICT, "BATCH_TOTAL_MISMATCH",
                        "Expected batch total (" + requestDto.getExpectedTotalVnd()
                                + " VND) does not match currently eligible total (" + pre.getTotalAmountVnd() + " VND).");
            }
        }

        String batchCode = generateBatchCode();
        String note = requestDto.getNote() != null ? requestDto.getNote().trim() : null;

        BatchPayoutResponseDto response = new BatchPayoutResponseDto();
        response.setBatchCode(batchCode);
        response.setRequestedCount(orderedIds.size());
        if (payOsPayoutService != null) {
            response.setLivePayoutEnabled(payOsPayoutService.isLivePayoutEnabled());
            response.setPayoutMode(payOsPayoutService.getMode());
        }

        int eligibleCount = 0;
        int succeededCount = 0;
        int processingCount = 0;
        int unknownCount = 0;
        int blockedCount = 0;
        int failedCount = 0;
        int skippedCount = 0;
        long requestedTotal = 0L;
        long dispatchedTotal = 0L;
        long succeededTotal = 0L;

        for (Long reqId : orderedIds) {
            BatchPayoutResponseDto.BatchPayoutItemResultDto itemRes = new BatchPayoutResponseDto.BatchPayoutItemResultDto();
            itemRes.setRefundRequestId(reqId);

            RefundRequest snap = refundRequestRepository.findById(reqId).orElse(null);
            if (snap != null) {
                itemRes.setRequestCode(snap.getRequestCode());
                itemRes.setBookingCode(snap.getBooking() != null ? snap.getBooking().getBookingCode() : snap.getSubmittedOrderCode());
                itemRes.setCustomerName(PayoutEligibilityService.resolveRecipientHolderName(snap, snap.getBooking()));
                itemRes.setRecipientBank((snap.getToBankName() != null ? snap.getToBankName() : "") + (snap.getToBin() != null ? " (" + snap.getToBin() + ")" : ""));
                itemRes.setMaskedAccount(snap.getToAccountNumberMasked());
                long amt = snap.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(snap.getApprovedCashTotal()) : 0L;
                itemRes.setAmount(amt);
                requestedTotal += amt;
            } else {
                itemRes.setRequestCode("#" + reqId);
            }

            RefundApprovalTxService.PayoutDispatchPrep prep;
            try {
                prep = approvalTxService.approvePayoutForDispatchTx(reqId, adminUserId, note, batchCode);
            } catch (BusinessException ex) {
                if (ex.getStatus() == HttpStatus.FORBIDDEN) {
                    throw ex;
                }
                skippedCount++;
                itemRes.setResultStatus("SKIPPED_INELIGIBLE");
                itemRes.setMessage(sanitizeLogMessage(ex.getMessage()));
                response.getResults().add(itemRes);
                continue;
            } catch (Exception ex) {
                skippedCount++;
                itemRes.setResultStatus("SKIPPED_INELIGIBLE");
                itemRes.setMessage(sanitizeLogMessage(ex.getMessage()));
                response.getResults().add(itemRes);
                continue;
            }

            if (!prep.proceed()) {
                skippedCount++;
                itemRes.setResultStatus(prep.alreadyProcessed() ? "ALREADY_PROCESSED" : "SKIPPED_INELIGIBLE");
                itemRes.setMessage(prep.message());
                if (snap != null) {
                    itemRes.setRequestStatus(snap.getRequestStatus());
                    itemRes.setPayoutStatus(snap.getPayoutStatus());
                }
                response.getResults().add(itemRes);
                continue;
            }

            eligibleCount++;
            long amtVnd = prep.amountVnd() != null ? prep.amountVnd() : itemRes.getAmount();
            itemRes.setAmount(amtVnd);
            dispatchedTotal += amtVnd;

            try {
                PayOsPayoutTransaction tx = payOsPayoutService.initiateOrReconcilePayout(reqId, adminUserId, batchCode);
                approvalTxService.syncBookingAndSeatsOnTerminalRefund(reqId);
                RefundRequest updated = refundRequestRepository.findById(reqId).orElse(null);
                if (updated != null) {
                    itemRes.setRequestStatus(updated.getRequestStatus());
                    itemRes.setPayoutStatus(updated.getPayoutStatus());
                    itemRes.setWorkflowStatus(updated.getWorkflowStatus());
                    itemRes.setRefundMethod(updated.getRefundMethod());
                    itemRes.setFeeClassification(updated.getFeeAssessmentStatus());
                    itemRes.setEstimatedFeeVnd(updated.getFeeAmountVnd() != null ? updated.getFeeAmountVnd() : 0L);
                }
                if (updated != null && "PAYOUT_BLOCKED".equalsIgnoreCase(updated.getWorkflowStatus())) {
                    blockedCount++;
                    itemRes.setBlocked(true);
                    itemRes.setNetRecipientVnd(0L);
                    itemRes.setResultStatus("PAYOUT_BLOCKED");
                    itemRes.setMessage(updated.getPayoutBlockedReason() != null
                            ? updated.getPayoutBlockedReason()
                            : "Payout blocked by transfer fee policy.");
                } else if (tx != null) {
                    itemRes.setReferenceId(tx.getReferenceId());
                    itemRes.setPayosPayoutId(tx.getPayosPayoutId());
                    itemRes.setIdempotencyKey(tx.getIdempotencyKey());
                    itemRes.setNetRecipientVnd(tx.getAmount() != null ? tx.getAmount() : amtVnd);
                    String txStatus = tx.getStatus() != null ? tx.getStatus().toUpperCase(Locale.ROOT) : "PROCESSING";
                    if ("SUCCEEDED".equals(txStatus)) {
                        succeededCount++;
                        succeededTotal += tx.getAmount() != null ? tx.getAmount() : amtVnd;
                        itemRes.setResultStatus("SUCCEEDED");
                        itemRes.setMessage("Payout succeeded (" + tx.getReferenceId() + ").");
                    } else if ("FAILED".equals(txStatus)) {
                        failedCount++;
                        itemRes.setResultStatus("FAILED");
                        itemRes.setMessage(tx.getErrorMessage() != null ? tx.getErrorMessage() : "PayOS payout failed.");
                    } else {
                        boolean unknown = "UNKNOWN_OUTCOME".equalsIgnoreCase(tx.getTransactionState())
                                || "MANUAL_RECONCILE_REQUIRED".equalsIgnoreCase(tx.getTransactionState())
                                || (updated != null && "UNKNOWN".equalsIgnoreCase(updated.getWorkflowStatus()));
                        itemRes.setUnknownOutcome(unknown);
                        if (unknown) {
                            unknownCount++;
                            itemRes.setResultStatus("UNKNOWN_OUTCOME");
                            itemRes.setMessage(tx.getErrorMessage() != null ? tx.getErrorMessage() : "Outcome unknown — manual reconciliation required.");
                        } else {
                            processingCount++;
                            itemRes.setResultStatus("PROCESSING");
                            itemRes.setMessage("PayOS is processing (" + tx.getReferenceId() + ").");
                        }
                    }
                } else {
                    failedCount++;
                    itemRes.setResultStatus("FAILED");
                    itemRes.setMessage("No PayOS payout transaction created.");
                }
            } catch (Exception ex) {
                failedCount++;
                itemRes.setResultStatus("FAILED");
                itemRes.setMessage(sanitizeLogMessage(ex.getMessage()));
                RefundRequest updated = refundRequestRepository.findById(reqId).orElse(null);
                if (updated != null) {
                    itemRes.setRequestStatus(updated.getRequestStatus());
                    itemRes.setPayoutStatus(updated.getPayoutStatus());
                    itemRes.setWorkflowStatus(updated.getWorkflowStatus());
                }
            }
            response.getResults().add(itemRes);
        }

        String overallStatus;
        if (eligibleCount == 0) {
            overallStatus = "NO_ELIGIBLE_ITEMS";
        } else if (succeededCount == response.getRequestedCount() && blockedCount == 0) {
            overallStatus = "ALL_SUCCEEDED";
        } else if (blockedCount == eligibleCount && skippedCount == 0 && succeededCount == 0 && failedCount == 0 && processingCount == 0 && unknownCount == 0) {
            overallStatus = "ALL_BLOCKED";
        } else if (failedCount == eligibleCount && skippedCount == 0 && processingCount == 0 && unknownCount == 0 && blockedCount == 0) {
            overallStatus = "ALL_FAILED";
        } else if (succeededCount == 0 && (processingCount + unknownCount) > 0 && failedCount == 0 && skippedCount == 0 && blockedCount == 0) {
            overallStatus = "IN_PROGRESS";
        } else {
            overallStatus = "PARTIAL_SUCCESS";
        }

        response.setOverallStatus(overallStatus);
        response.setEligibleCount(eligibleCount);
        response.setSucceededCount(succeededCount);
        response.setProcessingCount(processingCount);
        response.setUnknownOutcomeCount(unknownCount);
        response.setBlockedCount(blockedCount);
        response.setFailedCount(failedCount);
        response.setSkippedCount(skippedCount);
        response.setRequestedTotalAmount(requestedTotal);
        response.setDispatchedTotalAmount(dispatchedTotal);
        response.setSucceededTotalAmount(succeededTotal);

        RefundAuditLog batchAudit = new RefundAuditLog();
        batchAudit.setEntityType("PAYOUT_BATCH");
        batchAudit.setEntityId(0L);
        batchAudit.setEventType("BATCH_PAYOUT_" + overallStatus);
        batchAudit.setActorUserId(admin.getUserId());
        batchAudit.setActorRole(admin.getRole());
        Map<String, Object> batchDetails = new LinkedHashMap<>();
        batchDetails.put("batchCode", batchCode);
        batchDetails.put("requested", orderedIds.size());
        batchDetails.put("eligible", eligibleCount);
        batchDetails.put("succeeded", succeededCount);
        batchDetails.put("processing", processingCount);
        batchDetails.put("unknownOutcome", unknownCount);
        batchDetails.put("failed", failedCount);
        batchDetails.put("skipped", skippedCount);
        batchDetails.put("succeededTotalVnd", succeededTotal);
        batchAudit.setDetailsJson(toJson(batchDetails));
        auditLogRepository.save(batchAudit);

        return response;
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto retryPayoutOnly(Long refundRequestId, Long actorUserId) {
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        Long cinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
        User actor = requireOperationalAuthority(actorUserId, cinemaId, "RETRY_PAYOUT", refundRequestId);
        if (!Set.of("PAYOUT_APPROVED", "PAYOUT_PROCESSING", "PAYOUT_FAILED", "PAYOUT_BLOCKED", "PAYOUT_SUCCEEDED", "COMPLETED")
                .contains(req.getRequestStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "REFUND_NOT_APPROVED",
                    "Payout can only be dispatched or retried after payout approval (current status: " + req.getRequestStatus() + ").");
        }
        payOsPayoutService.initiateOrReconcilePayout(refundRequestId, actor.getUserId(), null);
        approvalTxService.syncBookingAndSeatsOnTerminalRefund(refundRequestId);
        return getRefundDetailForStaffOrManager(refundRequestId, actorUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public RefundRequestDetailDto retryVoucherOnly(Long refundRequestId, Long actorUserId) {
        User actor = requireBranchAuthorizedActor(refundRequestId, actorUserId);
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        if (!Set.of(
                "AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED", "PAYOUT_PROCESSING",
                "PAYOUT_SUCCEEDED", "PAYOUT_FAILED", "APPROVED", "PARTIALLY_APPROVED", "COMPLETED"
        ).contains(req.getRequestStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "REFUND_NOT_APPROVED",
                    "Voucher recovery can only be retried for approved refund requests (current status: " + req.getRequestStatus() + ").");
        }
        if (req.getApprovedCashTotal() != null && req.getApprovedCashTotal().compareTo(BigDecimal.ZERO) > 0
                && !"SUCCEEDED".equalsIgnoreCase(req.getPayoutStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "CASH_PAYOUT_NOT_COMPLETED",
                    "Voucher recovery can only run after PayOS Payout succeeds (current payoutStatus: " + req.getPayoutStatus() + ").");
        }
        Long firstApprovedItemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(refundRequestId).stream()
                .filter(i -> "APPROVED".equalsIgnoreCase(i.getItemStatus()))
                .map(RefundRequestItem::getId).findFirst().orElse(null);
        voucherRecoveryService.generateRecoveryVoucher(req.getId(), firstApprovedItemId, actor.getUserId());
        approvalTxService.syncBookingAndSeatsOnTerminalRefund(refundRequestId);
        return getRefundDetailForStaffOrManager(refundRequestId, actorUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<RefundRequestDetailDto> listAdminPayoutQueue(
            Long cinemaId, String reasonCategory, String verifier,
            BigDecimal minAmount, BigDecimal maxAmount,
            LocalDateTime fromDate, LocalDateTime toDate,
            String search, int page, int size, Long adminUserId) {
        User actor = requireManagerOrAdminRead(adminUserId, null);
        Long effectiveCinemaId = "ADMIN".equalsIgnoreCase(actor.getRole()) ? cinemaId : actor.getCinemaId();
        return listRefundRequestsFiltered(
                effectiveCinemaId, "AWAITING_PAYOUT_APPROVAL", "AWAITING_APPROVAL",
                reasonCategory, verifier, minAmount, maxAmount, fromDate, toDate,
                search, page, size, adminUserId);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<PayoutTransactionDetailDto> listPayoutTransactions(
            String status, String batchCode, String search,
            LocalDateTime fromDate, LocalDateTime toDate,
            int page, int size, Long adminUserId) {
        User actor = requireManagerOrAdminRead(adminUserId, null);
        Long scopedCinemaId = "ADMIN".equalsIgnoreCase(actor.getRole()) ? null : actor.getCinemaId();
        String st = (status != null && !status.isBlank()) ? status.trim().toUpperCase(Locale.ROOT) : null;
        String bc = (batchCode != null && !batchCode.isBlank()) ? batchCode.trim() : null;
        String q = (search != null && !search.isBlank()) ? search.trim() : null;
        return payoutRepository.searchPayoutTransactions(
                        scopedCinemaId, st, bc, q, fromDate, toDate,
                        PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)))
                .map(this::mapToPayoutTxDetailDto);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public PayoutTransactionDetailDto getPayoutTransactionDetail(Long txId, Long adminUserId) {
        PayOsPayoutTransaction tx = payoutRepository.findById(txId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PAYOUT_NOT_FOUND", "Payout transaction not found."));
        Long cinemaId = (tx.getRefundRequest() != null && tx.getRefundRequest().getCinema() != null)
                ? tx.getRefundRequest().getCinema().getCinemaId() : null;
        requireManagerOrAdminRead(adminUserId, cinemaId);
        return mapToPayoutTxDetailDto(tx);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public PayoutFeeAssessment assessSinglePayoutFeePreflight(Long refundRequestId, Long adminUserId) {
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        Long cinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
        requireManagerOrAdminRead(adminUserId, cinemaId);
        long amountVnd = req.getApprovedCashTotal() != null
                ? PurchaseSnapshotService.toVndLong(req.getApprovedCashTotal())
                : (req.getRequestedCashTotal() != null ? PurchaseSnapshotService.toVndLong(req.getRequestedCashTotal()) : 0L);
        return payOsPayoutService.assessFeePreflight(req, amountVnd);
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public PayoutTransactionDetailDto reconcilePayoutTransaction(Long txId, Long adminUserId) {
        PayOsPayoutTransaction txMeta = payoutRepository.findById(txId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PAYOUT_NOT_FOUND", "Payout transaction not found."));
        RefundRequest rr = txMeta.getRefundRequest();
        Long cinemaId = (rr != null && rr.getCinema() != null) ? rr.getCinema().getCinemaId() : null;
        requireOperationalAuthority(adminUserId, cinemaId, "RECONCILE_PAYOUT", rr != null ? rr.getId() : null);
        PayOsPayoutTransaction tx = payOsPayoutService.reconcileTransaction(txId, adminUserId, "MANUAL");
        if (tx != null && tx.getRefundRequest() != null) {
            approvalTxService.syncBookingAndSeatsOnTerminalRefund(tx.getRefundRequest().getId());
        }
        return getPayoutTransactionDetail(tx.getId(), adminUserId);
    }

    public void checkPublicUploadRateLimit(String clientIp) {
        checkPublicUploadRateLimit(null, clientIp);
    }

    public void checkPublicUploadRateLimit(Long actorUserId, String clientIp) {
        if (refundRateLimitService != null) {
            refundRateLimitService.checkEvidenceUploadLimit(actorUserId, clientIp);
        } else {
            enforcePublicRateLimit("upload:" + (clientIp != null ? clientIp : "unknown"), 15, 600_000L);
        }
    }

    public RefundAppealResponseDto submitCustomerAppeal(String idOrCode,
                                                        RefundAppealSubmitRequestDto body,
                                                        Long loggedInUserId,
                                                        String clientIp) {
        String emailNorm = body != null && body.getPurchaseEmail() != null
                ? body.getPurchaseEmail().trim().toLowerCase(Locale.ROOT)
                : null;
        if (refundRateLimitService != null) {
            refundRateLimitService.checkAppealSubmitLimit(loggedInUserId, emailNorm, clientIp);
        } else {
            enforcePublicRateLimit("appeal:" + (clientIp != null ? clientIp : "unknown"), 5, 600_000L);
        }
        if (refundAppealService == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "APPEAL_SERVICE_UNAVAILABLE",
                    "Refund appeal service is not configured.");
        }
        Long refundId = resolveRefundRequestId(idOrCode);
        return refundAppealService.submitCustomerAppeal(refundId, body, loggedInUserId);
    }

    @Transactional(readOnly = true)
    public List<RefundAppealResponseDto> getAppealsForRefundRequest(String idOrCode,
                                                                    Long actorUserId,
                                                                    String purchaseEmail) {
        if (refundAppealService == null) {
            return List.of();
        }
        Long refundId = resolveRefundRequestId(idOrCode);
        return refundAppealService.getAppealsForRefundRequest(refundId, actorUserId, purchaseEmail);
    }

    private Long resolveRefundRequestId(String idOrCode) {
        if (idOrCode == null || idOrCode.trim().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REFUND_ID_REQUIRED", "Refund request ID or code is required.");
        }
        String clean = idOrCode.trim();
        if (clean.matches("^\\d+$")) {
            return Long.parseLong(clean);
        }
        return refundRequestRepository.findByRequestCodeIgnoreCase(clean)
                .map(RefundRequest::getId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND",
                        "Refund request not found: " + clean));
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<RefundRequestDetailDto> listRefundRequests(Long requestedCinemaId, String status, String payoutStatus, String search, int page, int size, Long actorUserId) {
        return listRefundRequestsFiltered(requestedCinemaId, status, payoutStatus, null, null, null, null, null, null, search, page, size, actorUserId);
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<RefundRequestDetailDto> listRefundRequestsFiltered(
            Long requestedCinemaId, String status, String payoutStatus,
            String reasonCategory, String verifier,
            BigDecimal minAmount, BigDecimal maxAmount,
            LocalDateTime fromDate, LocalDateTime toDate,
            String search, int page, int size, Long actorUserId) {
        return listRefundRequestsFiltered(requestedCinemaId, status, payoutStatus, reasonCategory, verifier,
                minAmount, maxAmount, fromDate, toDate, null, null, search, page, size, actorUserId);
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<RefundRequestDetailDto> listRefundRequestsFiltered(
            Long requestedCinemaId, String status, String payoutStatus,
            String reasonCategory, String verifier,
            BigDecimal minAmount, BigDecimal maxAmount,
            LocalDateTime fromDate, LocalDateTime toDate,
            String itemCategory, Boolean hasIncident,
            String search, int page, int size, Long actorUserId) {
        return listRefundRequestsFiltered(requestedCinemaId, status, payoutStatus, reasonCategory, verifier,
                minAmount, maxAmount, fromDate, toDate, itemCategory, hasIncident,
                null, null, "createdAt", "DESC", search, page, size, actorUserId);
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<RefundRequestDetailDto> listRefundRequestsFiltered(
            Long requestedCinemaId, String status, String payoutStatus,
            String reasonCategory, String verifier,
            BigDecimal minAmount, BigDecimal maxAmount,
            LocalDateTime fromDate, LocalDateTime toDate,
            String itemCategory, Boolean hasIncident,
            String refundMethod, String appealStatus,
            String sortBy, String sortDir,
            String search, int page, int size, Long actorUserId) {
        if (actorUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found.");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        Long effectiveCinemaId = requestedCinemaId;
        if (!"ADMIN".equalsIgnoreCase(actor.getRole())) {
            if (actor.getCinemaId() == null) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "NO_BRANCH_ASSIGNED", "Manager has no assigned cinema branch.");
            }
            effectiveCinemaId = actor.getCinemaId();
        }

        List<String> statusList = List.of("__NONE__");
        boolean applyStatuses = false;
        if (status != null && !status.isBlank()) {
            List<String> parsed = Arrays.stream(status.split(","))
                    .map(s -> s.trim().toUpperCase(Locale.ROOT))
                    .filter(s -> !s.isBlank())
                    .toList();
            if (!parsed.isEmpty()) {
                statusList = parsed;
                applyStatuses = true;
            }
        }
        String ps = (payoutStatus != null && !payoutStatus.isBlank()) ? payoutStatus.trim().toUpperCase(Locale.ROOT) : null;
        String rc = (reasonCategory != null && !reasonCategory.isBlank()) ? reasonCategory.trim().toUpperCase(Locale.ROOT) : null;
        String ic = (itemCategory != null && !itemCategory.isBlank()) ? itemCategory.trim().toUpperCase(Locale.ROOT) : null;
        String rm = (refundMethod != null && !refundMethod.isBlank()) ? refundMethod.trim().toUpperCase(Locale.ROOT) : null;
        String as = (appealStatus != null && !appealStatus.isBlank()) ? appealStatus.trim().toUpperCase(Locale.ROOT) : null;
        Long verifierId = null;
        String verifierSearch = null;
        if (verifier != null && !verifier.isBlank()) {
            String trimmedV = verifier.trim();
            if (trimmedV.matches("^\\d+$")) {
                verifierId = Long.parseLong(trimmedV);
            } else {
                verifierSearch = trimmedV;
            }
        }
        String q = (search != null && !search.isBlank()) ? search.trim() : null;

        String sortProp = switch (sortBy != null ? sortBy.trim() : "") {
            case "requestedCashTotal" -> "requestedCashTotal";
            case "approvedCashTotal" -> "approvedCashTotal";
            case "requestStatus" -> "requestStatus";
            case "updatedAt" -> "updatedAt";
            default -> "createdAt";
        };
        Sort.Direction dir = "ASC".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageReq = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by(dir, sortProp).and(Sort.by(Sort.Direction.DESC, "id")));

        return refundRequestRepository.searchRefundRequestsAdvanced(
                        effectiveCinemaId, applyStatuses, statusList, ps, rc, rm, as,
                        verifierId, verifierSearch, minAmount, maxAmount, fromDate, toDate, ic, hasIncident, q, pageReq)
                .map(r -> mapToDetailDto(r, true));
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getManagerRefundOverview(Long actorUserId) {
        User actor = requireManagerOrAdminRead(actorUserId, null);
        Long cinemaId = "ADMIN".equalsIgnoreCase(actor.getRole()) ? null : actor.getCinemaId();
        List<RefundRequest> all = refundRequestRepository.findAll().stream()
                .filter(r -> cinemaId == null || (r.getCinema() != null && cinemaId.equals(r.getCinema().getCinemaId())))
                .toList();
        long totalRequests = all.size();
        long newRequests = 0;
        long underVerification = 0;
        long waitingCustomerInfo = 0;
        long approvedPendingPayout = 0;
        long payoutProcessing = 0;
        long completedRefunds = 0;
        long failedOrUnknownPayouts = 0;
        for (RefundRequest r : all) {
            String rs = r.getRequestStatus() != null ? r.getRequestStatus().toUpperCase(Locale.ROOT) : "";
            String ws = r.getWorkflowStatus() != null ? r.getWorkflowStatus().toUpperCase(Locale.ROOT) : "";
            String ps = r.getPayoutStatus() != null ? r.getPayoutStatus().toUpperCase(Locale.ROOT) : "";
            if ("PENDING_REVIEW".equals(rs) || "REQUESTED".equals(ws)) {
                newRequests++;
            } else if ("UNDER_VERIFICATION".equals(rs) || "VERIFIED".equals(rs) || "UNDER_REVIEW".equals(ws)) {
                underVerification++;
            } else if ("MORE_INFO_REQUIRED".equals(rs)) {
                waitingCustomerInfo++;
            }
            if ("AWAITING_PAYOUT_APPROVAL".equals(rs) || "PAYOUT_APPROVED".equals(rs) || "AWAITING_APPROVAL".equals(ps)) {
                approvedPendingPayout++;
            }
            if ("PAYOUT_PROCESSING".equals(rs) || "PROCESSING".equals(ws) || "PROCESSING".equals(ps)) {
                payoutProcessing++;
            }
            if ("COMPLETED".equals(rs) || "PAYOUT_SUCCEEDED".equals(rs) || "SUCCESS".equals(ws) || "SUCCEEDED".equals(ps)) {
                completedRefunds++;
            }
            if ("PAYOUT_FAILED".equals(rs) || "FAILED".equals(ps) || "UNKNOWN".equals(ws) || "PAYOUT_BLOCKED".equals(ws)) {
                failedOrUnknownPayouts++;
            }
        }
        long newAppeals = 0;
        if (refundAppealRepository != null) {
            newAppeals = refundAppealRepository.findAppealsForQueue(cinemaId, null).stream()
                    .filter(a -> Set.of("SUBMITTED", "PENDING_REVIEW", "UNDER_REVIEW", "APPEAL_SUBMITTED", "APPEAL_UNDER_REVIEW").contains(
                            a.getStatus() != null ? a.getStatus().toUpperCase(Locale.ROOT) : ""))
                    .count();
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cinemaId", cinemaId);
        if (cinemaId != null) {
            cinemaRepository.findById(cinemaId).ifPresent(c -> out.put("cinemaName", c.getCinemaName()));
        }
        out.put("totalRequests", totalRequests);
        out.put("pendingRequests", newRequests);
        out.put("newRequests", newRequests);
        out.put("underReviewRequests", underVerification);
        out.put("underVerification", underVerification);
        out.put("waitingCustomerInfo", waitingCustomerInfo);
        out.put("approvedPendingPayout", approvedPendingPayout);
        out.put("payoutProcessing", payoutProcessing);
        out.put("newAppeals", newAppeals);
        out.put("completedRefunds", completedRefunds);
        out.put("failedOrUnknownPayouts", failedOrUnknownPayouts);
        return out;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getAdminRefundOverview(Long adminUserId) {
        User admin = requireManagerOrAdminRead(adminUserId, null);
        if (!"ADMIN".equalsIgnoreCase(admin.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ADMIN_ONLY", "Only administrators can view the system overview.");
        }
        List<RefundRequest> all = refundRequestRepository.findAll();
        long totalRequests = all.size();
        long totalRequestedAmountVnd = 0L;
        long totalApprovedAmountVnd = 0L;
        long pendingPayoutAmountVnd = 0L;
        long newRequests = 0L;
        long underVerification = 0L;
        long waitingCustomerInfo = 0L;
        long approvedPendingPayout = 0L;
        long processingPayoutCount = 0L;
        long completedRefundCount = 0L;
        long failedOrUnknownPayoutCount = 0L;
        Map<Long, List<RefundRequest>> byCinema = new LinkedHashMap<>();

        for (RefundRequest r : all) {
            long cId = (r.getCinema() != null && r.getCinema().getCinemaId() != null) ? r.getCinema().getCinemaId() : -1L;
            byCinema.computeIfAbsent(cId, k -> new ArrayList<>()).add(r);
            totalRequestedAmountVnd += r.getRequestedCashTotal() != null ? PurchaseSnapshotService.toVndLong(r.getRequestedCashTotal()) : 0L;
            long appVnd = r.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(r.getApprovedCashTotal()) : 0L;
            totalApprovedAmountVnd += appVnd;
            String rs = r.getRequestStatus() != null ? r.getRequestStatus().toUpperCase(Locale.ROOT) : "";
            String ws = r.getWorkflowStatus() != null ? r.getWorkflowStatus().toUpperCase(Locale.ROOT) : "";
            String ps = r.getPayoutStatus() != null ? r.getPayoutStatus().toUpperCase(Locale.ROOT) : "";
            if ("PENDING_REVIEW".equals(rs) || "REQUESTED".equals(ws)) {
                newRequests++;
            } else if ("UNDER_VERIFICATION".equals(rs) || "VERIFIED".equals(rs) || "UNDER_REVIEW".equals(ws)) {
                underVerification++;
            } else if ("MORE_INFO_REQUIRED".equals(rs)) {
                waitingCustomerInfo++;
            }
            if ("AWAITING_PAYOUT_APPROVAL".equals(rs) || "PAYOUT_APPROVED".equals(rs) || "AWAITING_APPROVAL".equals(ps)) {
                pendingPayoutAmountVnd += appVnd;
                approvedPendingPayout++;
            }
            if ("PAYOUT_PROCESSING".equals(rs) || "PROCESSING".equals(ws) || "PROCESSING".equals(ps)) {
                processingPayoutCount++;
            }
            if ("COMPLETED".equals(rs) || "PAYOUT_SUCCEEDED".equals(rs) || "SUCCESS".equals(ws) || "SUCCEEDED".equals(ps)) {
                completedRefundCount++;
            }
            if ("PAYOUT_FAILED".equals(rs) || "FAILED".equals(ps) || "UNKNOWN".equals(ws) || "PAYOUT_BLOCKED".equals(ws)) {
                failedOrUnknownPayoutCount++;
            }
        }
        long newAppealCount = 0L;
        if (refundAppealRepository != null) {
            newAppealCount = refundAppealRepository.findAppealsForQueue(null, null).stream()
                    .filter(a -> Set.of("SUBMITTED", "PENDING_REVIEW", "UNDER_REVIEW", "APPEAL_SUBMITTED", "APPEAL_UNDER_REVIEW").contains(
                            a.getStatus() != null ? a.getStatus().toUpperCase(Locale.ROOT) : ""))
                    .count();
        }
        List<Map<String, Object>> cinemaOverview = cinemaRefundAuthorityService != null
                ? cinemaRefundAuthorityService.getCinemaAuthorityOverview()
                : List.of();
        long cinemasWithoutActiveManagerCount = 0L;
        List<Map<String, Object>> cinemaReports = new ArrayList<>();
        for (Map<String, Object> cRow : cinemaOverview) {
            boolean hasMgr = Boolean.TRUE.equals(cRow.get("hasActiveManager"));
            if (!hasMgr) {
                cinemasWithoutActiveManagerCount++;
            }
            Long cId = cRow.get("cinemaId") instanceof Number n ? n.longValue() : null;
            List<RefundRequest> cList = cId != null ? byCinema.getOrDefault(cId, List.of()) : List.of();
            long cPending = 0L;
            long cCompleted = 0L;
            long cApprovedVnd = 0L;
            for (RefundRequest r : cList) {
                String rs = r.getRequestStatus() != null ? r.getRequestStatus().toUpperCase(Locale.ROOT) : "";
                String ws = r.getWorkflowStatus() != null ? r.getWorkflowStatus().toUpperCase(Locale.ROOT) : "";
                cApprovedVnd += r.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(r.getApprovedCashTotal()) : 0L;
                if ("COMPLETED".equals(rs) || "PAYOUT_SUCCEEDED".equals(rs) || "SUCCESS".equals(ws)) {
                    cCompleted++;
                } else if (!Set.of("REJECTED", "INELIGIBLE", "CANCELLED", "PAYOUT_REJECTED").contains(rs)) {
                    cPending++;
                }
            }
            Map<String, Object> report = new LinkedHashMap<>(cRow);
            report.put("totalRequests", cList.size());
            report.put("pendingCount", cPending);
            report.put("completedCount", cCompleted);
            report.put("approvedAmountVnd", cApprovedVnd);
            cinemaReports.add(report);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalRequests", totalRequests);
        out.put("pendingRequests", newRequests);
        out.put("newRequests", newRequests);
        out.put("underReviewRequests", underVerification);
        out.put("underVerification", underVerification);
        out.put("waitingCustomerInfo", waitingCustomerInfo);
        out.put("approvedPendingPayout", approvedPendingPayout);
        out.put("totalRequestedAmountVnd", totalRequestedAmountVnd);
        out.put("totalApprovedAmountVnd", totalApprovedAmountVnd);
        out.put("pendingPayoutAmountVnd", pendingPayoutAmountVnd);
        out.put("processingPayoutCount", processingPayoutCount);
        out.put("completedRefundCount", completedRefundCount);
        out.put("failedOrUnknownPayoutCount", failedOrUnknownPayoutCount);
        out.put("newAppealCount", newAppealCount);
        out.put("cinemasWithoutActiveManagerCount", cinemasWithoutActiveManagerCount);
        out.put("cinemaReports", cinemaReports);
        return out;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<RefundRequestDetailDto> listAdminReplacementQueue(Long adminUserId, int page, int size) {
        User admin = requireManagerOrAdminRead(adminUserId, null);
        if (!"ADMIN".equalsIgnoreCase(admin.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ADMIN_ONLY", "Only administrators can view the replacement operations queue.");
        }
        List<RefundRequest> candidates = refundRequestRepository.findAll().stream()
                .filter(r -> {
                    Long cId = r.getCinema() != null ? r.getCinema().getCinemaId() : null;
                    if (cId == null || (cinemaRefundAuthorityService != null && cinemaRefundAuthorityService.hasActiveAssignedManager(cId))) {
                        return false;
                    }
                    String rs = r.getRequestStatus() != null ? r.getRequestStatus().toUpperCase(Locale.ROOT) : "";
                    String ws = r.getWorkflowStatus() != null ? r.getWorkflowStatus().toUpperCase(Locale.ROOT) : "";
                    return !Set.of("COMPLETED", "PAYOUT_SUCCEEDED", "CANCELLED", "REJECTED", "INELIGIBLE", "PAYOUT_REJECTED").contains(rs)
                            || Set.of("PROCESSING", "UNKNOWN", "PAYOUT_BLOCKED", "AWAITING_PAYOUT_APPROVAL").contains(ws);
                })
                .sorted((a, b) -> {
                    LocalDateTime ta = a.getCreatedAt();
                    LocalDateTime tb = b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .toList();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        int from = Math.min(safePage * safeSize, candidates.size());
        int to = Math.min(from + safeSize, candidates.size());
        List<RefundRequestDetailDto> content = candidates.subList(from, to).stream()
                .map(r -> mapToDetailDto(r, true))
                .toList();
        return new PageImpl<>(content, PageRequest.of(safePage, safeSize), candidates.size());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> takeOverRefundOperationsForRequest(Long refundRequestId, Long adminUserId, String reason) {
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        Long cinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
        if (cinemaRefundAuthorityService == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "AUTHORITY_SERVICE_UNAVAILABLE", "Authority service unavailable.");
        }
        CinemaRefundAuthorityService.TakeoverInfo info = cinemaRefundAuthorityService.takeOverRefundOperations(
                adminUserId, cinemaId, req.getId(), reason);
        RefundRequestDetailDto detail = mapToDetailDto(req, true);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("takeover", info);
        out.put("detail", detail);
        return out;
    }

    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public RefundRequestDetailDto getRefundDetailForStaffOrManager(Long refundRequestId, Long actorUserId) {
        return runInTx(readOnlyTxTemplate, () -> {
            requireBranchAuthorizedActor(refundRequestId, actorUserId);
            RefundRequest req = refundRequestRepository.findById(refundRequestId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
            return mapToDetailDto(req, true);
        });
    }

    public static LocalDateTime parseDateTimeBound(String raw, boolean endOfDay) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.trim();
        try {
            if (s.length() == 10) {
                java.time.LocalDate d = java.time.LocalDate.parse(s);
                return endOfDay ? d.atTime(java.time.LocalTime.MAX) : d.atStartOfDay();
            }
            return LocalDateTime.parse(s);
        } catch (Exception ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE_FILTER",
                    "Invalid date format '" + s + "'. Use yyyy-MM-dd or yyyy-MM-ddTHH:mm:ss.");
        }
    }

    private static final Set<String> BANK_EDITABLE_REQUEST_STATUSES = Set.of(
            "PENDING_REVIEW", "UNDER_VERIFICATION", "MORE_INFO_REQUIRED", "VERIFIED", "ESCALATED_TO_ADMIN"
    );

    public static boolean isBankAccountEditable(RefundRequest req) {
        if (req == null) return false;
        String rs = req.getRequestStatus() != null ? req.getRequestStatus().trim().toUpperCase(Locale.ROOT) : "";
        String ps = req.getPayoutStatus() != null ? req.getPayoutStatus().trim().toUpperCase(Locale.ROOT) : "";
        return BANK_EDITABLE_REQUEST_STATUSES.contains(rs) && "NOT_REQUIRED".equals(ps);
    }

    private record ResolvedBankPayload(
            String bankBin,
            String bankName,
            String encryptedAccount,
            String maskedAccount,
            String accountHash,
            String holderNormalized,
            String bankNote,
            Long savedBankAccountId
    ) {}

    private ResolvedBankPayload resolveBankPayload(
            Long savedBankAccountId,
            String toBin,
            String toAccountNumber,
            String confirmAccountNumber,
            String bankAccountName,
            String bankNote,
            Long actorUserId) {
        if (savedBankAccountId != null) {
            if (customerBankAccountService == null) {
                throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "BANK_SERVICE_UNAVAILABLE",
                        "Saved bank account service is unavailable.");
            }
            CustomerBankAccountService.ResolvedBankAccount resolved =
                    customerBankAccountService.resolveDecryptedForOwner(savedBankAccountId, actorUserId);
            String cleanNote = (bankNote != null && !bankNote.isBlank()) ? sanitizeBankNote(bankNote) : resolved.note();
            return new ResolvedBankPayload(
                    resolved.bankBin(),
                    resolved.bankName(),
                    resolved.encryptedAccountNumber(),
                    resolved.maskedAccountNumber(),
                    resolved.accountNumberHash(),
                    resolved.accountHolderName(),
                    cleanNote,
                    resolved.savedBankAccountId());
        }

        String bankName;
        String cleanAccount;
        try {
            bankName = bankEncryptionService.validateAndResolveBankName(toBin);
            cleanAccount = bankEncryptionService.validateAccountNumber(toAccountNumber);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_BANK_INFO", ex.getMessage());
        }

        if (confirmAccountNumber == null || confirmAccountNumber.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ACCOUNT_NUMBER_CONFIRM_REQUIRED",
                    "Please confirm your bank account number.");
        }
        String cleanConfirm = confirmAccountNumber.replaceAll("\\s+", "");
        if (!cleanAccount.equals(cleanConfirm)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ACCOUNT_NUMBER_CONFIRM_MISMATCH",
                    "Account number and confirmation account number do not match.");
        }

        if (bankAccountName == null || bankAccountName.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ACCOUNT_HOLDER_REQUIRED",
                    "Bank account holder name is required.");
        }
        String holderNormalized = bankEncryptionService.normalizeAccountHolderName(bankAccountName);
        if (holderNormalized == null || holderNormalized.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ACCOUNT_HOLDER_REQUIRED",
                    "Bank account holder name must contain valid alphanumeric characters.");
        }

        String encryptedAccount = bankEncryptionService.encryptAccountNumber(cleanAccount);
        String maskedAccount = bankEncryptionService.maskAccountNumber(cleanAccount);
        String accountHash = bankEncryptionService.hashAccountNumber(cleanAccount);
        String cleanNote = sanitizeBankNote(bankNote);
        return new ResolvedBankPayload(
                toBin.trim(),
                bankName,
                encryptedAccount,
                maskedAccount,
                accountHash,
                holderNormalized,
                cleanNote,
                null);
    }

    private static String sanitizeBankNote(String rawNote) {
        if (rawNote == null || rawNote.isBlank()) {
            return null;
        }
        String clean = rawNote.trim();
        if (clean.length() > 255) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BANK_NOTE_TOO_LONG",
                    "Bank note must not exceed 255 characters.");
        }
        return clean;
    }

    private User requireStaffOrManagerActor(Long actorUserId) {
        if (actorUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found.");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        String role = actor.getRole() != null ? actor.getRole().trim().toUpperCase(Locale.ROOT) : "";
        if (!Set.of("STAFF", "MANAGER", "ADMIN").contains(role)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Staff, Manager, or Admin role required.");
        }
        if (!"ADMIN".equals(role) && actor.getCinemaId() == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NO_BRANCH_ASSIGNED", "Account has no assigned cinema branch.");
        }
        return actor;
    }

    private void enforceBookingBranchScope(User actor, Booking booking) {
        if (!"ADMIN".equalsIgnoreCase(actor.getRole())) {
            Long actorCinemaId = actor.getCinemaId();
            Long bookingCinemaId = booking.resolveCinemaId();
            if (actorCinemaId == null || !actorCinemaId.equals(bookingCinemaId)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "BRANCH_ACCESS_DENIED",
                        "Access denied: order belongs to another cinema branch.");
            }
        }
    }

    private Set<Long> findSharedBeneficiaryIdsAcrossDistinctBookings(Collection<RefundRequest> requests) {
        if (requests == null || requests.size() < 2) {
            return Set.of();
        }
        Map<String, List<RefundRequest>> byBeneficiary = new HashMap<>();
        for (RefundRequest rr : requests) {
            if (rr == null || rr.getId() == null) continue;
            String benKey = resolveBeneficiaryKey(rr);
            if (benKey != null) {
                byBeneficiary.computeIfAbsent(benKey, k -> new ArrayList<>()).add(rr);
            }
        }
        Set<Long> collidingIds = new HashSet<>();
        for (List<RefundRequest> group : byBeneficiary.values()) {
            if (group.size() < 2) continue;
            Set<Long> distinctBookingIds = new HashSet<>();
            for (RefundRequest rr : group) {
                distinctBookingIds.add(rr.getBooking() != null ? rr.getBooking().getBookingId() : -rr.getId());
            }
            if (distinctBookingIds.size() > 1) {
                for (RefundRequest rr : group) {
                    collidingIds.add(rr.getId());
                }
            }
        }
        return collidingIds;
    }

    private String resolveBeneficiaryKey(RefundRequest rr) {
        if (rr == null) return null;
        String bin = rr.getToBin() != null ? rr.getToBin().trim().toUpperCase(Locale.ROOT) : "";
        if (bin.isEmpty()) return null;
        String hash = rr.getToAccountNumberHash();
        if ((hash == null || hash.isBlank())
                && rr.getToAccountNumberEncrypted() != null
                && !rr.getToAccountNumberEncrypted().isBlank()) {
            try {
                String plain = bankEncryptionService.decryptAccountNumber(rr.getToAccountNumberEncrypted());
                hash = bankEncryptionService.hashAccountNumber(plain);
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        if (hash == null || hash.isBlank()) return null;
        return bin + ":" + hash.trim().toLowerCase(Locale.ROOT);
    }

    private static String toJson(Map<String, ?> map) {
        try {
            return JSON_MAPPER.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private User requireManagerOrAdminRead(Long actorUserId, Long cinemaId) {
        if (cinemaRefundAuthorityService != null) {
            return cinemaRefundAuthorityService.requireManagerOrAdminReadAccess(actorUserId, cinemaId);
        }
        if (actorUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found.");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        String role = actor.getRole() != null ? actor.getRole().trim().toUpperCase(Locale.ROOT) : "";
        if ("ADMIN".equals(role)) {
            return actor;
        }
        if ("MANAGER".equals(role)) {
            if (actor.getCinemaId() == null || (cinemaId != null && !actor.getCinemaId().equals(cinemaId))) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "CROSS_CINEMA_OPERATION_FORBIDDEN",
                        "Access denied for this cinema branch.");
            }
            return actor;
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "REFUND_OPERATION_FORBIDDEN",
                "Only Manager or Admin can access payout operations.");
    }

    private User requireOperationalAuthority(Long actorUserId, Long cinemaId, String operationName, Long refundRequestId) {
        if (cinemaRefundAuthorityService != null) {
            return cinemaRefundAuthorityService.requireOperationalAuthority(actorUserId, cinemaId, operationName, refundRequestId).actor();
        }
        return requireManagerOrAdminRead(actorUserId, cinemaId);
    }

    private User requireAdminActor(Long actorUserId) {
        if (actorUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found.");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        if (!"ADMIN".equalsIgnoreCase(actor.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ADMIN_ONLY", "Only Admin can perform this operation.");
        }
        return actor;
    }

    private User requireBranchAuthorizedActor(Long refundRequestId, Long actorUserId) {
        if (actorUserId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found.");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found."));
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        if (!"ADMIN".equalsIgnoreCase(actor.getRole())) {
            Long userCinemaId = actor.getCinemaId();
            Long reqCinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
            if (userCinemaId == null || !userCinemaId.equals(reqCinemaId)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "BRANCH_ACCESS_DENIED", "Access denied for this cinema branch.");
            }
        }
        return actor;
    }

    private Booking resolveAndVerifyPaidBooking(String orderCode, String purchaseEmail) {
        if (orderCode == null || orderCode.isBlank() || purchaseEmail == null || purchaseEmail.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LOOKUP_INVALID", "Order/ticket code and purchase email are required.");
        }
        String cleanCode = orderCode.trim();
        String cleanEmail = purchaseEmail.trim();

        Optional<Booking> bookingOpt = bookingRepository.findByBookingCodeIgnoreCase(cleanCode);
        if (bookingOpt.isEmpty()) {
            bookingOpt = ticketRepository.findByTicketCode(cleanCode.toUpperCase(Locale.ROOT)).map(Ticket::getBooking);
        }
        if (bookingOpt.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ORDER_EMAIL_MISMATCH", "Order not found or email mismatch.");
        }
        Booking booking = bookingOpt.get();
        String storedEmail = (booking.getUser() != null && booking.getUser().getEmail() != null && !booking.getUser().getEmail().isBlank())
                ? booking.getUser().getEmail()
                : booking.getGuestEmail();

        boolean matchesGuest = booking.getGuestEmail() != null && booking.getGuestEmail().equalsIgnoreCase(cleanEmail);
        boolean matchesUser = storedEmail != null && storedEmail.equalsIgnoreCase(cleanEmail);
        if (!matchesGuest && !matchesUser) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ORDER_EMAIL_MISMATCH", "Order not found or email mismatch.");
        }
        String status = booking.getBookingStatus() != null ? booking.getBookingStatus().toUpperCase(Locale.ROOT) : "";
        if (!PayoutEligibilityService.PAYOUT_ELIGIBLE_BOOKING_STATUSES.contains(status)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ORDER_NOT_PAID", "Only paid/confirmed orders are eligible for refund requests.");
        }
        return booking;
    }

    private RefundRequest verifyPublicRefundAccess(String requestCode, String purchaseEmail) {
        if (requestCode == null || requestCode.isBlank() || purchaseEmail == null || purchaseEmail.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LOOKUP_INVALID", "Refund request code and purchase email are required.");
        }
        RefundRequest req = refundRequestRepository.findByRequestCodeIgnoreCase(requestCode.trim())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_EMAIL_MISMATCH", "Refund request not found or email mismatch."));
        if (!req.getPurchaseEmail().equalsIgnoreCase(purchaseEmail.trim())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "REFUND_EMAIL_MISMATCH", "Refund request not found or email mismatch.");
        }
        return req;
    }

    private void enforcePublicRateLimit(String key, int maxRequests, long windowMs) {
        long now = System.currentTimeMillis();
        Deque<Long> deque = publicRateBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() > windowMs) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequests) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED",
                        "Too many requests. Please wait a moment and try again.");
            }
            deque.addLast(now);
        }
    }

    private String buildFoodEligibilityNote(int remaining, int delivered, int total, int replaced, boolean hasIncident) {
        if (remaining <= 0) return replaced > 0 ? "Fulfilled / replaced or already requested" : "Already refunded or requested";
        if (delivered >= total) {
            return hasIncident ? "Delivered — backed by verified incident" : "Already delivered (requires verified incident)";
        }
        return "Undelivered qty: " + (total - delivered - replaced) + " — eligible for review";
    }

    private String generateRefundCode() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String code;
        do {
            code = "RFD-" + date + "-" + (1000 + random.nextInt(9000));
        } while (refundRequestRepository.findByRequestCodeIgnoreCase(code).isPresent());
        return code;
    }

    private String generateBatchCode() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "BATCH-" + date + "-" + (1000 + random.nextInt(9000));
    }

    private static List<Long> deduplicateIds(List<Long> raw) {
        if (raw == null || raw.isEmpty()) return List.of();
        LinkedHashSet<Long> set = new LinkedHashSet<>();
        for (Long id : raw) {
            if (id != null && id > 0) set.add(id);
        }
        return new ArrayList<>(set);
    }

    private static String sanitizeLogMessage(String raw) {
        if (raw == null || raw.isBlank()) {
            return "unknown error";
        }
        String masked = raw.replaceAll("\\b\\d{6,19}\\b", "******");
        return masked.length() > 300 ? masked.substring(0, 300) : masked;
    }

    public RefundRequestDetailDto mapToDetailDto(RefundRequest req) {
        return mapToDetailDto(req, false);
    }

    public RefundRequestDetailDto mapToDetailDto(RefundRequest req, boolean includeInternal) {
        RefundRequestDetailDto dto = new RefundRequestDetailDto();
        dto.setId(req.getId());
        dto.setRequestCode(req.getRequestCode());
        dto.setBookingId(req.getBooking().getBookingId());
        dto.setBookingCode(req.getBooking().getBookingCode());
        dto.setOrderType(req.getBooking().getOrderType());
        dto.setCinemaId(req.getCinema().getCinemaId());
        dto.setCinemaName(req.getCinema().getCinemaName());
        dto.setCustomerName(req.getCustomerName());
        dto.setCustomerPhone(req.getCustomerPhone());
        dto.setPurchaseEmail(req.getPurchaseEmail());
        dto.setSubmittedOrderCode(req.getSubmittedOrderCode());
        dto.setReasonCategory(req.getReasonCategory());
        dto.setDescription(req.getDescription());
        dto.setEvidenceUrl(req.getEvidenceUrl());
        dto.setToBin(req.getToBin());
        dto.setToBankName(req.getToBankName());
        dto.setToAccountNumberMasked(req.getToAccountNumberMasked());
        dto.setAccountHolderName(req.getAccountHolderName());
        dto.setBankNote(req.getBankNote());
        dto.setSavedBankAccountId(req.getSavedBankAccountId());
        dto.setBankAccountEditable(isBankAccountEditable(req));
        dto.setRequestedCashTotal(req.getRequestedCashTotal());
        dto.setApprovedCashTotal(req.getApprovedCashTotal());
        dto.setApprovedVoucherTotal(req.getApprovedVoucherTotal());
        dto.setRequestStatus(req.getRequestStatus());
        dto.setPayoutStatus(req.getPayoutStatus());
        dto.setVoucherStatus(req.getVoucherStatus());
        dto.setWorkflowStatus(req.getWorkflowStatus());
        dto.setRefundMethod(req.getRefundMethod());
        dto.setOriginalPaymentId(req.getOriginalPaymentId());
        dto.setOriginalPaymentRef(req.getOriginalPaymentRef());
        dto.setRefundDeadlineAt(req.getRefundDeadlineAt());
        dto.setDeadlineBasis(req.getDeadlineBasis());
        dto.setDeadlineExceeded(req.isDeadlineExceeded());
        dto.setDeadlineExceptionBy(req.getDeadlineExceptionBy());
        dto.setDeadlineExceptionReason(req.getDeadlineExceptionReason());
        dto.setDeadlineExceptionAt(req.getDeadlineExceptionAt());
        dto.setFeeAssessmentStatus(req.getFeeAssessmentStatus());
        dto.setFeeAmountVnd(req.getFeeAmountVnd());
        dto.setPayoutBlockedReason(req.getPayoutBlockedReason());
        dto.setRecipientSnapshotHash(req.getRecipientSnapshotHash());
        dto.setTransferDescription(PayOsPayoutService.buildTransferDescription(req.getId()));
        if (payOsPayoutService != null) {
            dto.setLivePayoutEnabled(payOsPayoutService.isLivePayoutEnabled());
            dto.setPayoutMode(payOsPayoutService.getMode());
            long approvedVnd = req.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(req.getApprovedCashTotal()) : 0L;
            if (approvedVnd > 0) {
                PayoutFeeAssessment fee = payOsPayoutService.assessFeePreflight(req, approvedVnd);
                if (dto.getFeeAssessmentStatus() == null || dto.getFeeAssessmentStatus().isBlank()) {
                    dto.setFeeAssessmentStatus(fee.classification().name());
                }
                dto.setNetRecipientVnd(fee.netRecipientVnd());
                dto.setTotalDebitVnd(fee.totalDebitVnd());
                dto.setGuaranteedFullReceipt(fee.guaranteedFullReceipt());
            }
        }
        dto.setLimitOverrideApplied(req.isLimitOverrideApplied());
        dto.setLimitOverrideBy(req.getLimitOverrideBy());
        dto.setLimitOverrideReason(req.getLimitOverrideReason());
        dto.setLimitOverrideAt(req.getLimitOverrideAt());
        dto.setDecisionNote(req.getDecisionNote());
        if (includeInternal) {
            dto.setInternalNote(req.getInternalNote());
        }
        if (req.getReviewedBy() != null) {
            dto.setReviewedById(req.getReviewedBy().getUserId());
            dto.setReviewedByName(req.getReviewedBy().getFullName());
            dto.setReviewedByRole(req.getReviewedBy().getRole());
        }
        dto.setReviewedAt(req.getReviewedAt());
        LocalDateTime effectiveRejectedAt = req.getRejectedAt() != null ? req.getRejectedAt() : req.getReviewedAt();
        LocalDateTime appealDeadline = refundAppealService != null
                ? refundAppealService.resolveAppealDeadline(req)
                : req.getAppealDeadlineAt();
        boolean isRejectedState = "REJECTED".equalsIgnoreCase(req.getWorkflowStatus())
                || Set.of("REJECTED", "PAYOUT_REJECTED", "INELIGIBLE").contains(req.getRequestStatus());
        boolean appealExpired = isRejectedState && refundAppealService != null
                && refundAppealService.isAppealWindowExpired(req);
        dto.setRejectedAt(isRejectedState ? effectiveRejectedAt : req.getRejectedAt());
        dto.setAppealDeadlineAt(appealDeadline);
        dto.setAppealWindowExpired(appealExpired);
        dto.setAppealEligible(isRejectedState && !appealExpired);
        if (req.getPayoutDecidedBy() != null) {
            dto.setPayoutDecidedById(req.getPayoutDecidedBy().getUserId());
            dto.setPayoutDecidedByName(req.getPayoutDecidedBy().getFullName());
        }
        dto.setPayoutDecidedAt(req.getPayoutDecidedAt());
        dto.setPayoutDecisionNote(req.getPayoutDecisionNote());
        dto.setCreatedAt(req.getCreatedAt());
        dto.setUpdatedAt(req.getUpdatedAt());
        dto.setWithdrawable(isCustomerWithdrawable(req));

        Booking booking = req.getBooking();
        if (booking != null) {
            dto.setBookingVoucherCode(booking.getVoucherCodeSnapshot());
            dto.setBookingDiscountAmount(booking.getDiscountAmount());
            if (booking.getShowtime() != null) {
                dto.setShowtimeStartAt(booking.getShowtime().getStartAt());
                if (booking.getShowtime().getMovie() != null) {
                    dto.setMovieTitle(booking.getShowtime().getMovie().getTitle());
                }
                if (booking.getShowtime().getRoom() != null) {
                    dto.setRoomName(booking.getShowtime().getRoom().getRoomName());
                }
            }
            if (booking.getBookingSeats() != null && !booking.getBookingSeats().isEmpty()) {
                List<String> seats = booking.getBookingSeats().stream()
                        .map(BookingSeat::getSeatLabelSnapshot)
                        .filter(Objects::nonNull)
                        .distinct()
                        .sorted()
                        .toList();
                dto.setSeatLabels(new ArrayList<>(seats));
            }
        }

        if (includeInternal && cinemaRefundAuthorityService != null) {
            Long cId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
            List<User> activeManagers = cinemaRefundAuthorityService.findActiveAssignedManagers(cId);
            dto.setHasActiveManager(!activeManagers.isEmpty());
            dto.setAssignedManagerNames(activeManagers.stream()
                    .map(u -> (u.getFullName() != null && !u.getFullName().isBlank()) ? u.getFullName() : u.getEmail())
                    .collect(Collectors.joining(", ")));
            dto.setCurrentOperationalOwner(cinemaRefundAuthorityService.resolveCurrentOperationalOwnerLabel(cId, req.getId()));
            CinemaRefundAuthorityService.TakeoverInfo takeover = cinemaRefundAuthorityService.findActiveAdminTakeover(cId, req.getId());
            if (takeover != null && takeover.active()) {
                dto.setAdminTakeoverActive(true);
                dto.setAdminTakeoverByName(takeover.adminName());
                dto.setAdminTakeoverAt(takeover.takenOverAt());
                dto.setAdminTakeoverReason(takeover.reason());
            }
        }

        final Payment[] paidPaymentRef = new Payment[1];
        paymentRepository.findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(
                req.getBooking().getBookingId(), "PAID").ifPresent(pay -> {
            paidPaymentRef[0] = pay;
            RefundRequestDetailDto.OriginalPaymentDto op = new RefundRequestDetailDto.OriginalPaymentDto();
            op.setPaymentId(pay.getPaymentId());
            op.setOrderCode(pay.getOrderCode());
            op.setAmount(pay.getAmount());
            op.setPaymentStatus(pay.getPaymentStatus());
            op.setPaymentMethod(pay.getPaymentMethod());
            op.setPaidAt(pay.getPaidAt());
            op.setTransactionRef(pay.getProviderTransactionId() != null ? pay.getProviderTransactionId() : pay.getPaymentLinkId());
            dto.setOriginalPayment(op);
            dto.setBookingPaymentStatus(pay.getPaymentStatus());
        });
        if (booking != null) {
            dto.setBookingStatus(booking.getBookingStatus());
            if (dto.getBookingPaymentStatus() == null) {
                dto.setBookingPaymentStatus(paidPaymentRef[0] != null ? paidPaymentRef[0].getPaymentStatus() : "UNPAID");
            }
            PayoutEligibilityService.BookingFinancialSummary finSummary =
                    payoutEligibilityService.computeBookingFinancialSummary(booking, paidPaymentRef[0], req);
            dto.setOriginalSettledAmountVnd(finSummary.originalSettledAmountVnd());
            dto.setPreviouslyRefundedCashVnd(finSummary.previouslyRefundedCashVnd());
            dto.setActiveReservationsCashVnd(finSummary.activeReservationsExcludingCurrentVnd());
            dto.setRemainingRefundableBeforeCurrentVnd(finSummary.remainingRefundableBeforeCurrentVnd());
            dto.setRemainingRefundableAfterCurrentVnd(finSummary.remainingRefundableAfterCurrentVnd());
            dto.setMaxRefundableCashVnd(finSummary.remainingRefundableAfterCurrentVnd());
            long fallbackApproved = req.getApprovedCashTotal() != null
                    ? PurchaseSnapshotService.toVndLong(req.getApprovedCashTotal())
                    : 0L;
            dto.setCurrentPayoutAmountVnd(finSummary.currentRequestSettledVnd() > 0L
                    ? finSummary.currentRequestSettledVnd()
                    : (finSummary.currentRequestReservationVnd() > 0L ? finSummary.currentRequestReservationVnd() : fallbackApproved));
        }

        // SLA Status & Customer Enrichment
        dto.setSlaStatus(resolveSlaStatus(req));
        User cust = req.getCustomerUser();
        if (cust != null) {
            dto.setCustomerUserId(cust.getUserId());
            dto.setCustomerAccountStatus(cust.getAccountStatus());
            if (includeInternal) {
                List<RefundRequest> custRefunds = refundRequestRepository.findByCustomerUser_UserIdOrderByCreatedAtDesc(cust.getUserId());
                dto.setCustomerRelatedRefundCount((long) custRefunds.size());
            }
        } else if (includeInternal && req.getPurchaseEmail() != null && !req.getPurchaseEmail().isBlank()) {
            List<RefundRequest> custRefunds = refundRequestRepository.findByPurchaseEmailIgnoreCaseOrderByCreatedAtDesc(req.getPurchaseEmail());
            dto.setCustomerRelatedRefundCount((long) custRefunds.size());
        }

        // Independent Email Delivery Status
        dto.setEmailDeliveryStatus("NOT_SENT");
        if (emailOutboxRepository != null && req.getId() != null) {
            List<EmailOutbox> emails = emailOutboxRepository.findByRefundRequestIdOrderByCreatedAtDescIdDesc(req.getId());
            if (!emails.isEmpty()) {
                EmailOutbox latestEmail = emails.get(0);
                dto.setEmailDeliveryStatus(latestEmail.getStatus() != null ? latestEmail.getStatus().toUpperCase(Locale.ROOT) : "PENDING");
                dto.setLatestEmailSentAt(latestEmail.getSentAt() != null ? latestEmail.getSentAt() : latestEmail.getLastAttemptAt());
                if (includeInternal) {
                    dto.setLatestEmailError(sanitizeLogMessage(latestEmail.getLastError()));
                }
            }
        }

        PayoutEligibilityService.EvaluationResult eval = payoutEligibilityService.evaluate(req, true);
        dto.setPayoutEligible(eval.eligible());
        dto.setPayoutEligibilityErrors(eval.reasons());

        // Booking Ticket & F&B fulfillment lookup maps
        Map<Long, Ticket> ticketById = new HashMap<>();
        Map<Long, BookingFoodItem> foodById = new HashMap<>();
        Map<Long, BookingFoodItemComponent> compById = new HashMap<>();
        if (booking != null && booking.getBookingId() != null) {
            List<Ticket> bTickets = ticketRepository != null ? ticketRepository.findByBooking_BookingId(booking.getBookingId()) : List.of();
            long usedCount = 0;
            for (Ticket t : bTickets) {
                if (t.getTicketId() != null) ticketById.put(t.getTicketId(), t);
                if (t.getCheckedInAt() != null || "USED".equalsIgnoreCase(t.getTicketStatus())) usedCount++;
            }
            dto.setTicketCheckInSummary(bTickets.isEmpty()
                    ? "No tickets"
                    : (usedCount > 0 ? usedCount + "/" + bTickets.size() + " Checked-In" : "0/" + bTickets.size() + " Not Checked-In"));
            List<BookingFoodItem> bFoods = bookingFoodItemRepository != null ? bookingFoodItemRepository.findByBooking_BookingId(booking.getBookingId()) : List.of();
            for (BookingFoodItem f : bFoods) {
                if (f.getId() != null) foodById.put(f.getId(), f);
            }
            dto.setFnbOrderCount(bFoods.size());
            if (componentRepository != null) {
                for (BookingFoodItemComponent c : componentRepository.findByBooking_BookingId(booking.getBookingId())) {
                    if (c.getId() != null) compById.put(c.getId(), c);
                }
            }
        }

        // Precompute sibling items per booking to trace prior refunds & active reservations per item cleanly
        List<RefundRequest> siblingRequests = (booking != null && booking.getBookingId() != null)
                ? refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(booking.getBookingId())
                : List.of();

        for (RefundRequestItem item : refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(req.getId())) {
            RefundRequestDetailDto.RefundItemDto idto = new RefundRequestDetailDto.RefundItemDto();
            idto.setId(item.getId());
            idto.setItemKind(item.getItemKind());
            idto.setTicketId(item.getTicketId());
            idto.setBookingFoodItemId(item.getBookingFoodItemId());
            idto.setBookingFoodItemComponentId(item.getBookingFoodItemComponentId());
            idto.setItemLabel(item.getItemLabelSnapshot());
            idto.setPurchasedQuantity(item.getPurchasedQuantity());
            idto.setRequestedQuantity(item.getRequestedQuantity());
            idto.setApprovedQuantity(item.getApprovedQuantity());
            idto.setGrossUnitPrice(item.getGrossUnitPrice());
            idto.setDiscountAllocatedAmount(item.getDiscountAllocatedAmount());
            idto.setNetPaidAmount(item.getNetPaidAmount());
            idto.setApprovedCashAmount(item.getApprovedCashAmount());
            idto.setApprovedVoucherAmount(item.getApprovedVoucherAmount());
            idto.setItemStatus(item.getItemStatus());
            idto.setDecisionReason(item.getDecisionReason());
            idto.setFulfillmentStatus(resolveItemFulfillmentStatus(item, ticketById, foodById, compById));
            populateSiblingItemTotals(idto, item, req.getId(), siblingRequests);
            dto.getItems().add(idto);
        }
        if (dto.getSeatLabels().isEmpty()) {
            dto.setSeatLabels(dto.getItems().stream()
                    .filter(i -> "TICKET".equalsIgnoreCase(i.getItemKind()))
                    .map(RefundRequestDetailDto.RefundItemDto::getItemLabel)
                    .filter(Objects::nonNull)
                    .toList());
        }

        for (RefundCommunication c : communicationRepository.findByRefundRequest_IdOrderByCreatedAtAsc(req.getId())) {
            RefundRequestDetailDto.CommunicationDto cdto = new RefundRequestDetailDto.CommunicationDto();
            cdto.setId(c.getId());
            cdto.setSenderType(c.getSenderType());
            cdto.setSenderName(c.getSenderName());
            cdto.setMessage(c.getMessage());
            cdto.setAttachmentUrl(c.getAttachmentUrl());
            cdto.setCreatedAt(c.getCreatedAt());
            dto.getCommunications().add(cdto);
        }

        for (RefundApprovalHistory h : historyRepository.findByRefundRequest_IdOrderByCreatedAtAsc(req.getId())) {
            RefundRequestDetailDto.ApprovalHistoryDto hdto = new RefundRequestDetailDto.ApprovalHistoryDto();
            hdto.setActorName(includeInternal ? (h.getActorUser() != null ? h.getActorUser().getFullName() : null) : h.getActorRole());
            hdto.setActorRole(h.getActorRole());
            hdto.setAction(h.getAction());
            hdto.setPreviousStatus(h.getPreviousStatus());
            hdto.setNewStatus(h.getNewStatus());
            hdto.setNote(includeInternal ? h.getNote() : sanitizeCustomerTimelineNote(h));
            hdto.setCreatedAt(h.getCreatedAt());
            dto.getHistory().add(hdto);
        }

        List<PayOsPayoutTransaction> txs = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(req.getId());
        for (PayOsPayoutTransaction tx : txs) {
            dto.getPayoutTransactions().add(mapToPayoutSummaryDto(tx));
        }
        dto.setNextPayoutReference("RF" + req.getId() + "A" + (txs.size() + 1));
        PayOsPayoutTransaction latestTx = txs.isEmpty() ? null : txs.get(0);
        if (latestTx != null) {
            dto.setLatestPayout(dto.getPayoutTransactions().get(0));
        }
        dto.setPayoutDisplayStage(PayoutEligibilityService.resolveDisplayStage(req, latestTx));

        List<VoucherRecovery> vrs = voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(req.getId());
        if (!vrs.isEmpty()) {
            VoucherRecovery vr = vrs.get(vrs.size() - 1);
            RefundRequestDetailDto.VoucherSummaryDto vdto = new RefundRequestDetailDto.VoucherSummaryDto();
            vdto.setNewVoucherCode(vr.getNewVoucherCode());
            vdto.setRecoveryAmount(vr.getRecoveryAmount());
            vdto.setExpiresAt(vr.getExpiresAt());
            vdto.setStatus(vr.getStatus());
            vdto.setLastError(includeInternal ? sanitizeLogMessage(vr.getLastError()) : null);
            dto.setRecoveryVoucher(vdto);
        }

        Long bId = req.getBooking().getBookingId();
        Long sId = req.getBooking().getShowtime() != null ? req.getBooking().getShowtime().getShowtimeId() : null;
        Set<Long> seenInc = new HashSet<>();
        for (IncidentReport ir : incidentRepository.findByBooking_BookingIdAndStatus(bId, "VERIFIED")) {
            if (seenInc.add(ir.getId())) {
                IncidentResponseDto idto = incidentService.mapToDto(ir);
                if (!includeInternal) maskInternalIncidentFields(idto);
                dto.getRelatedIncidents().add(idto);
            }
        }
        if (sId != null) {
            for (IncidentReport ir : incidentRepository.findByShowtime_ShowtimeIdAndStatus(sId, "VERIFIED")) {
                if (seenInc.add(ir.getId())) {
                    IncidentResponseDto idto = incidentService.mapToDto(ir);
                    if (!includeInternal) maskInternalIncidentFields(idto);
                    dto.getRelatedIncidents().add(idto);
                }
            }
        }

        // Evidence files metadata aggregation
        dto.setEvidenceFiles(buildEvidenceFilesList(req, dto.getCommunications(), dto.getRelatedIncidents(), includeInternal));
        if (!includeInternal) {
            dto.setPayoutBlockedReason(null);
            dto.setAdminTakeoverReason(null);
            dto.setDeadlineExceptionReason(null);
            dto.setLimitOverrideReason(null);
        }
        return dto;
    }

    private String resolveSlaStatus(RefundRequest req) {
        if (req == null) return "ON_TIME";
        String rs = req.getRequestStatus() != null ? req.getRequestStatus().toUpperCase(Locale.ROOT) : "";
        if (Set.of("COMPLETED", "PAYOUT_SUCCEEDED", "REJECTED", "PAYOUT_REJECTED", "INELIGIBLE", "CANCELLED").contains(rs)) {
            return "RESOLVED";
        }
        if (req.isDeadlineExceeded()) {
            return req.getDeadlineExceptionBy() != null ? "EXCEPTION_APPROVED" : "OVERDUE";
        }
        if (req.getRefundDeadlineAt() != null && req.getRefundDeadlineAt().isBefore(LocalDateTime.now().plusHours(12))) {
            return "DUE_SOON";
        }
        return "ON_TIME";
    }

    private String sanitizeCustomerTimelineNote(RefundApprovalHistory h) {
        if (h == null || h.getNote() == null) return null;
        String action = h.getAction() != null ? h.getAction().toUpperCase(Locale.ROOT) : "";
        if (action.contains("TAKEOVER") || action.contains("OVERRIDE") || action.contains("FEE")) {
            return null;
        }
        return h.getNote();
    }

    private String resolveItemFulfillmentStatus(
            RefundRequestItem item,
            Map<Long, Ticket> ticketById,
            Map<Long, BookingFoodItem> foodById,
            Map<Long, BookingFoodItemComponent> compById) {
        if (item == null) return "UNKNOWN";
        if ("APPROVED".equalsIgnoreCase(item.getItemStatus())) {
            RefundRequest parent = item.getRefundRequest();
            if (parent != null && Set.of("COMPLETED", "PAYOUT_SUCCEEDED").contains(
                    parent.getRequestStatus() != null ? parent.getRequestStatus().toUpperCase(Locale.ROOT) : "")) {
                return "REFUNDED";
            }
        }
        if ("TICKET".equalsIgnoreCase(item.getItemKind()) && item.getTicketId() != null) {
            Ticket t = ticketById.get(item.getTicketId());
            if (t != null) {
                if ("REFUNDED".equalsIgnoreCase(t.getRefundStatus())) return "REFUNDED";
                if (t.getCheckedInAt() != null || "USED".equalsIgnoreCase(t.getTicketStatus())) return "USED";
                return t.getTicketStatus() != null ? t.getTicketStatus().toUpperCase(Locale.ROOT) : "VALID";
            }
            return "TICKET";
        }
        if ("COMBO_COMPONENT".equalsIgnoreCase(item.getItemKind()) && item.getBookingFoodItemComponentId() != null) {
            BookingFoodItemComponent comp = compById.get(item.getBookingFoodItemComponentId());
            if (comp != null) {
                if (comp.getRefundedQuantity() > 0) return "REFUNDED";
                if (comp.getReplacementAcceptedQuantity() > 0) return "REPLACED";
                return normalizeFoodDeliveryStatus(comp.getDeliveryStatus());
            }
        }
        if (item.getBookingFoodItemId() != null) {
            BookingFoodItem food = foodById.get(item.getBookingFoodItemId());
            if (food != null) {
                if (food.getRefundedQuantity() > 0) return "REFUNDED";
                if (food.getReplacementAcceptedQuantity() > 0) return "REPLACED";
                return normalizeFoodDeliveryStatus(food.getDeliveryStatus());
            }
        }
        return "PENDING";
    }

    private static String normalizeFoodDeliveryStatus(String raw) {
        if (raw == null || raw.isBlank() || "PENDING".equalsIgnoreCase(raw)) return "NOT_PREPARED";
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private void populateSiblingItemTotals(
            RefundRequestDetailDto.RefundItemDto idto,
            RefundRequestItem currentItem,
            Long currentRequestId,
            List<RefundRequest> siblingRequests) {
        int prevQty = 0;
        BigDecimal prevCash = BigDecimal.ZERO;
        BigDecimal reservedCash = BigDecimal.ZERO;
        for (RefundRequest sib : siblingRequests) {
            if (sib.getId() == null || sib.getId().equals(currentRequestId)) continue;
            String sibStatus = sib.getRequestStatus() != null ? sib.getRequestStatus().toUpperCase(Locale.ROOT) : "";
            String sibPayout = sib.getPayoutStatus() != null ? sib.getPayoutStatus().toUpperCase(Locale.ROOT) : "";
            boolean isSettled = "COMPLETED".equals(sibStatus) || "PAYOUT_SUCCEEDED".equals(sibStatus) || "SUCCEEDED".equals(sibPayout);
            boolean isReserved = !isSettled && Set.of("AWAITING_PAYOUT_APPROVAL", "PAYOUT_APPROVED", "PAYOUT_PROCESSING").contains(sibStatus);
            if (!isSettled && !isReserved) continue;
            for (RefundRequestItem si : refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(sib.getId())) {
                boolean sameItem = ("TICKET".equalsIgnoreCase(currentItem.getItemKind())
                        && Objects.equals(currentItem.getTicketId(), si.getTicketId()) && currentItem.getTicketId() != null)
                        || ("FOOD_ITEM".equalsIgnoreCase(currentItem.getItemKind())
                        && Objects.equals(currentItem.getBookingFoodItemId(), si.getBookingFoodItemId()) && currentItem.getBookingFoodItemId() != null)
                        || ("COMBO_COMPONENT".equalsIgnoreCase(currentItem.getItemKind())
                        && Objects.equals(currentItem.getBookingFoodItemComponentId(), si.getBookingFoodItemComponentId()) && currentItem.getBookingFoodItemComponentId() != null);
                if (sameItem && "APPROVED".equalsIgnoreCase(si.getItemStatus())) {
                    BigDecimal cash = si.getApprovedCashAmount() != null ? si.getApprovedCashAmount() : BigDecimal.ZERO;
                    if (isSettled) {
                        prevQty += Math.max(0, si.getApprovedQuantity());
                        prevCash = prevCash.add(cash);
                    } else {
                        reservedCash = reservedCash.add(cash);
                    }
                }
            }
        }
        idto.setPreviouslyCompensatedQuantity(prevQty);
        idto.setPreviouslyRefundedCashAmount(prevCash);
        idto.setActiveReservedCashAmount(reservedCash);
        BigDecimal netPaid = currentItem.getNetPaidAmount() != null ? currentItem.getNetPaidAmount() : BigDecimal.ZERO;
        BigDecimal curApproved = currentItem.getApprovedCashAmount() != null ? currentItem.getApprovedCashAmount() : BigDecimal.ZERO;
        BigDecimal rem = netPaid.subtract(prevCash).subtract(reservedCash).subtract(curApproved);
        idto.setRemainingRefundableCashAmount(rem.max(BigDecimal.ZERO));
    }

    private static void maskInternalIncidentFields(IncidentResponseDto idto) {
        if (idto == null) return;
        idto.setManagerNote(null);
        idto.setAdminNote(null);
        idto.setStaffExplanation(null);
        idto.setWitnessInfo(null);
        idto.setManagerFindings(null);
        idto.setMissingEvidenceNotes(null);
        idto.setHrAccountabilityStatus(null);
    }

    private List<RefundRequestDetailDto.EvidenceFileDto> buildEvidenceFilesList(
            RefundRequest req,
            List<RefundRequestDetailDto.CommunicationDto> comms,
            List<IncidentResponseDto> incidents,
            boolean includeInternal) {
        List<RefundRequestDetailDto.EvidenceFileDto> list = new ArrayList<>();
        Set<String> seenUrls = new LinkedHashSet<>();
        if (refundEvidenceFileRepository != null && req.getId() != null) {
            for (RefundEvidenceFile f : refundEvidenceFileRepository.findByRefundRequestIdOrderByCreatedAtAsc(req.getId())) {
                String url = "/api/refunds/evidence/" + f.getStorageName();
                seenUrls.add(url);
                seenUrls.add("/api/refunds/public/evidence/" + f.getStorageName());
                RefundRequestDetailDto.EvidenceFileDto ed = new RefundRequestDetailDto.EvidenceFileDto();
                ed.setId(f.getId());
                ed.setFileName(f.getOriginalFilename());
                ed.setContentType(f.getContentType());
                ed.setFileSizeBytes(f.getFileSizeBytes());
                ed.setUploadedByEmail(includeInternal ? f.getUploadedByEmail() : null);
                ed.setUploadedAt(f.getCreatedAt());
                ed.setCategory("REFUND_REQUEST");
                ed.setScanStatus(f.getScanStatus());
                ed.setUrl(url);
                list.add(ed);
            }
        }
        if (req.getEvidenceUrl() != null && !req.getEvidenceUrl().isBlank() && seenUrls.add(req.getEvidenceUrl())) {
            RefundRequestDetailDto.EvidenceFileDto ed = new RefundRequestDetailDto.EvidenceFileDto();
            ed.setFileName(extractNameFromUrl(req.getEvidenceUrl()));
            ed.setContentType(inferMimeFromUrl(req.getEvidenceUrl()));
            ed.setUploadedByEmail(includeInternal ? req.getPurchaseEmail() : null);
            ed.setUploadedAt(req.getCreatedAt());
            ed.setCategory("INITIAL_EVIDENCE");
            ed.setScanStatus("CLEAN");
            ed.setUrl(req.getEvidenceUrl());
            list.add(ed);
        }
        for (RefundRequestDetailDto.CommunicationDto c : comms) {
            if (c.getAttachmentUrl() != null && !c.getAttachmentUrl().isBlank() && seenUrls.add(c.getAttachmentUrl())) {
                RefundRequestDetailDto.EvidenceFileDto ed = new RefundRequestDetailDto.EvidenceFileDto();
                ed.setFileName(extractNameFromUrl(c.getAttachmentUrl()));
                ed.setContentType(inferMimeFromUrl(c.getAttachmentUrl()));
                ed.setUploadedByEmail(c.getSenderName());
                ed.setUploadedAt(c.getCreatedAt());
                ed.setCategory("CUSTOMER_REPLY");
                ed.setScanStatus("CLEAN");
                ed.setUrl(c.getAttachmentUrl());
                list.add(ed);
            }
        }
        for (IncidentResponseDto inc : incidents) {
            if (inc.getEvidenceUrl() != null && !inc.getEvidenceUrl().isBlank() && seenUrls.add(inc.getEvidenceUrl())) {
                RefundRequestDetailDto.EvidenceFileDto ed = new RefundRequestDetailDto.EvidenceFileDto();
                ed.setFileName(extractNameFromUrl(inc.getEvidenceUrl()));
                ed.setContentType(inferMimeFromUrl(inc.getEvidenceUrl()));
                ed.setUploadedAt(inc.getManagerDecidedAt() != null ? inc.getManagerDecidedAt() : inc.getCreatedAt());
                ed.setCategory("INCIDENT_EVIDENCE");
                ed.setScanStatus("VERIFIED");
                ed.setUrl(inc.getEvidenceUrl());
                list.add(ed);
            }
        }
        return list;
    }

    private static String extractNameFromUrl(String url) {
        if (url == null) return "evidence";
        int idx = url.lastIndexOf('/');
        return idx >= 0 && idx < url.length() - 1 ? url.substring(idx + 1) : url;
    }

    private static String inferMimeFromUrl(String url) {
        if (url == null) return "application/octet-stream";
        String low = url.toLowerCase(Locale.ROOT);
        if (low.endsWith(".pdf")) return "application/pdf";
        if (low.endsWith(".png")) return "image/png";
        if (low.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getCustomerProfileContextForRefund(Long refundRequestId, Long actorUserId) {
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        Long reqCinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
        User actor = requireManagerOrAdminRead(actorUserId, reqCinemaId);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(actor.getRole());

        User customer = req.getCustomerUser();
        Long customerUserId = customer != null ? customer.getUserId() : null;
        String email = customer != null ? customer.getEmail() : req.getPurchaseEmail();

        List<Booking> bookings = customerUserId != null
                ? bookingRepository.findByUser_UserIdOrderByBookedAtDesc(customerUserId)
                : List.of();
        if (!isAdmin && actor.getCinemaId() != null) {
            bookings = bookings.stream()
                    .filter(b -> b.getCinema() != null && actor.getCinemaId().equals(b.getCinema().getCinemaId()))
                    .toList();
        }

        List<RefundRequest> refunds = customerUserId != null
                ? refundRequestRepository.findByCustomerUser_UserIdOrderByCreatedAtDesc(customerUserId)
                : (email != null ? refundRequestRepository.findByPurchaseEmailIgnoreCaseOrderByCreatedAtDesc(email) : List.of());
        if (!isAdmin && actor.getCinemaId() != null) {
            refunds = refunds.stream()
                    .filter(r -> r.getCinema() != null && actor.getCinemaId().equals(r.getCinema().getCinemaId()))
                    .toList();
        }

        long completedRefunds = refunds.stream()
                .filter(r -> Set.of("COMPLETED", "PAYOUT_SUCCEEDED").contains(
                        r.getRequestStatus() != null ? r.getRequestStatus().toUpperCase(Locale.ROOT) : ""))
                .count();
        long rejectedRefunds = refunds.stream()
                .filter(r -> Set.of("REJECTED", "PAYOUT_REJECTED", "INELIGIBLE").contains(
                        r.getRequestStatus() != null ? r.getRequestStatus().toUpperCase(Locale.ROOT) : ""))
                .count();

        List<Map<String, Object>> relatedRefundRows = refunds.stream().limit(15).map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("requestCode", r.getRequestCode());
            m.put("bookingCode", r.getBooking() != null ? r.getBooking().getBookingCode() : r.getSubmittedOrderCode());
            m.put("cinemaName", r.getCinema() != null ? r.getCinema().getCinemaName() : null);
            m.put("requestedCashTotal", r.getRequestedCashTotal());
            m.put("approvedCashTotal", r.getApprovedCashTotal());
            m.put("requestStatus", r.getRequestStatus());
            m.put("payoutStatus", r.getPayoutStatus());
            m.put("createdAt", r.getCreatedAt());
            return m;
        }).toList();

        List<Map<String, Object>> appealRows = new ArrayList<>();
        if (refundAppealRepository != null) {
            List<RefundAppeal> appeals = refundAppealRepository.findAppealsForQueue(
                    isAdmin ? null : actor.getCinemaId(), null);
            for (RefundAppeal a : appeals) {
                boolean matchesCustomer = (customerUserId != null && a.getCustomerUser() != null && customerUserId.equals(a.getCustomerUser().getUserId()))
                        || (email != null && email.equalsIgnoreCase(a.getPurchaseEmail()));
                if (!matchesCustomer) continue;
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("id", a.getId());
                am.put("appealCode", a.getAppealCode());
                am.put("refundRequestCode", a.getRefundRequest() != null ? a.getRefundRequest().getRequestCode() : null);
                am.put("status", a.getStatus());
                am.put("submittedAt", a.getSubmittedAt());
                am.put("appealReason", a.getAppealReason());
                appealRows.add(am);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("customerUserId", customerUserId);
        out.put("fullName", customer != null ? customer.getFullName() : req.getCustomerName());
        out.put("email", email);
        out.put("phone", customer != null ? customer.getPhone() : req.getCustomerPhone());
        out.put("accountStatus", customer != null ? customer.getAccountStatus() : "GUEST");
        out.put("createdAt", customer != null ? customer.getCreatedAt() : req.getCreatedAt());
        out.put("bookingCount", bookings.size());
        out.put("refundCount", refunds.size());
        out.put("completedRefundCount", completedRefunds);
        out.put("rejectedRefundCount", rejectedRefunds);
        out.put("appealCount", appealRows.size());
        out.put("relatedRefunds", relatedRefundRows);
        out.put("appeals", appealRows);
        return out;
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getBookingDetailsContextForRefund(Long refundRequestId, Long actorUserId) {
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        Long reqCinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
        requireManagerOrAdminRead(actorUserId, reqCinemaId);

        Booking b = req.getBooking();
        if (b == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found for this refund request.");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("bookingId", b.getBookingId());
        out.put("bookingCode", b.getBookingCode());
        out.put("bookingStatus", b.getBookingStatus());
        out.put("orderType", b.getOrderType());
        out.put("bookingChannel", b.getBookingChannel());
        out.put("bookedAt", b.getBookedAt());
        out.put("confirmedAt", b.getConfirmedAt());
        out.put("cinemaName", req.getCinema() != null ? req.getCinema().getCinemaName() : (b.getCinema() != null ? b.getCinema().getCinemaName() : null));
        out.put("voucherCode", b.getVoucherCodeSnapshot());
        out.put("discountAmount", b.getDiscountAmount());
        out.put("ticketSubtotal", b.getTicketSubtotal());
        out.put("foodSubtotal", b.getFoodSubtotal());
        out.put("serviceFee", b.getServiceFee());
        out.put("totalAmount", b.getTotalAmount());

        if (b.getShowtime() != null) {
            out.put("showtimeId", b.getShowtime().getShowtimeId());
            out.put("showtimeStartAt", b.getShowtime().getStartAt());
            out.put("movieTitle", b.getShowtime().getMovie() != null ? b.getShowtime().getMovie().getTitle() : null);
            out.put("roomName", b.getShowtime().getRoom() != null ? b.getShowtime().getRoom().getRoomName() : null);
        }

        paymentRepository.findFirstByBooking_BookingIdAndPaymentStatusOrderByPaymentIdDesc(b.getBookingId(), "PAID")
                .ifPresent(pay -> {
                    Map<String, Object> pm = new LinkedHashMap<>();
                    pm.put("paymentId", pay.getPaymentId());
                    pm.put("orderCode", pay.getOrderCode());
                    pm.put("amount", pay.getAmount());
                    pm.put("paymentMethod", pay.getPaymentMethod());
                    pm.put("paymentStatus", pay.getPaymentStatus());
                    pm.put("paidAt", pay.getPaidAt());
                    out.put("payment", pm);
                });

        List<String> seats = b.getBookingSeats() != null
                ? b.getBookingSeats().stream().map(BookingSeat::getSeatLabelSnapshot).filter(Objects::nonNull).toList()
                : List.of();
        out.put("seats", seats);

        List<Ticket> tickets = ticketRepository != null ? ticketRepository.findByBooking_BookingId(b.getBookingId()) : List.of();
        List<Map<String, Object>> ticketRows = tickets.stream().map(t -> {
            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("ticketId", t.getTicketId());
            tm.put("ticketCode", t.getTicketCode());
            tm.put("grossPrice", t.getGrossPrice());
            tm.put("discountAllocated", t.getDiscountAllocated());
            tm.put("netPaidAmount", t.getNetPaidAmount());
            tm.put("ticketStatus", t.getTicketStatus());
            tm.put("refundStatus", t.getRefundStatus());
            tm.put("checkedInAt", t.getCheckedInAt());
            return tm;
        }).toList();
        out.put("tickets", ticketRows);

        List<BookingFoodItem> foods = bookingFoodItemRepository != null ? bookingFoodItemRepository.findByBooking_BookingId(b.getBookingId()) : List.of();
        List<Map<String, Object>> fnbRows = foods.stream().map(f -> {
            Map<String, Object> fm = new LinkedHashMap<>();
            fm.put("id", f.getId());
            fm.put("itemType", f.getItemType());
            fm.put("productName", f.getProductNameSnapshot());
            fm.put("variantName", f.getVariantNameSnapshot());
            fm.put("quantity", f.getQuantity());
            fm.put("subtotal", f.getSubtotal());
            fm.put("discountAllocated", f.getDiscountAllocated());
            fm.put("netPaidAmount", f.getNetPaidAmount());
            fm.put("deliveryStatus", normalizeFoodDeliveryStatus(f.getDeliveryStatus()));
            fm.put("deliveredQuantity", f.getDeliveredQuantity());
            fm.put("refundedQuantity", f.getRefundedQuantity());
            fm.put("replacementAcceptedQuantity", f.getReplacementAcceptedQuantity());
            if (componentRepository != null) {
                List<Map<String, Object>> comps = componentRepository.findByBookingFoodItem_Id(f.getId()).stream().map(c -> {
                    Map<String, Object> cm = new LinkedHashMap<>();
                    cm.put("id", c.getId());
                    cm.put("componentName", c.getComponentNameSnapshot());
                    cm.put("variantName", c.getVariantNameSnapshot());
                    cm.put("totalQuantity", c.getTotalQuantity());
                    cm.put("allocatedSubtotal", c.getAllocatedSubtotal());
                    cm.put("discountAllocated", c.getDiscountAllocated());
                    cm.put("netPaidAmount", c.getNetPaidAmount());
                    cm.put("deliveryStatus", normalizeFoodDeliveryStatus(c.getDeliveryStatus()));
                    cm.put("refundedQuantity", c.getRefundedQuantity());
                    cm.put("replacementAcceptedQuantity", c.getReplacementAcceptedQuantity());
                    return cm;
                }).toList();
                fm.put("components", comps);
            }
            return fm;
        }).toList();
        out.put("fnbItems", fnbRows);
        return out;
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getActivityTimelineForRefund(
            Long refundRequestId,
            String category,
            String search,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            Long actorUserId) {
        RefundRequest req = refundRequestRepository.findById(refundRequestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Refund request not found."));
        Long reqCinemaId = req.getCinema() != null ? req.getCinema().getCinemaId() : null;
        requireManagerOrAdminRead(actorUserId, reqCinemaId);

        List<Map<String, Object>> events = new ArrayList<>();
        for (RefundApprovalHistory h : historyRepository.findByRefundRequest_IdOrderByCreatedAtAsc(req.getId())) {
            String action = h.getAction() != null ? h.getAction().toUpperCase(Locale.ROOT) : "SYSTEM_EVENT";
            String role = h.getActorRole() != null ? h.getActorRole().toUpperCase(Locale.ROOT) : "SYSTEM";
            String cat = "SYSTEM";
            if ("CUSTOMER".equals(role) || "PUBLIC".equals(role)) cat = "CUSTOMER";
            else if ("MANAGER".equals(role) || "ADMIN".equals(role) || "STAFF".equals(role)) cat = "OPERATOR";
            if (action.contains("PAYOUT") || action.contains("PAYOS")) cat = "PAYOS";
            if (action.contains("INCIDENT")) cat = "INCIDENT";
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("category", cat);
            m.put("eventName", h.getAction());
            m.put("actor", h.getActorUser() != null ? h.getActorUser().getFullName() : role);
            m.put("actorRole", role);
            m.put("previousState", h.getPreviousStatus());
            m.put("newState", h.getNewStatus());
            m.put("reason", h.getNote());
            m.put("reference", req.getRequestCode());
            m.put("timestamp", h.getCreatedAt());
            events.add(m);
        }
        if (auditLogRepository != null) {
            for (RefundAuditLog a : auditLogRepository.findByRefundRequestIdOrderByCreatedAtDesc(req.getId())) {
                String ev = a.getEventType() != null ? a.getEventType().toUpperCase(Locale.ROOT) : "AUDIT";
                String cat = ev.contains("PAYOUT") || ev.contains("PAYOS") ? "PAYOS"
                        : (ev.contains("EMAIL") ? "EMAIL" : (ev.contains("INCIDENT") ? "INCIDENT" : "SYSTEM"));
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("category", cat);
                m.put("eventName", a.getEventType());
                m.put("actor", a.getActorUserId() != null ? "User #" + a.getActorUserId() : "SYSTEM");
                m.put("actorRole", a.getActorRole() != null ? a.getActorRole() : "SYSTEM");
                m.put("previousState", null);
                m.put("newState", null);
                m.put("reason", a.getDetailsJson());
                m.put("reference", a.getEntityType() + "#" + a.getEntityId());
                m.put("timestamp", a.getCreatedAt());
                events.add(m);
            }
        }
        for (PayOsPayoutTransaction tx : payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(req.getId())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("category", "PAYOS");
            m.put("eventName", "PAYOUT_ATTEMPT_" + tx.getAttemptCount() + "_" + tx.getStatus());
            m.put("actor", tx.getInitiatedBy() != null ? "User #" + tx.getInitiatedBy() : "PAYOS");
            m.put("actorRole", "PAYOS");
            m.put("previousState", null);
            m.put("newState", tx.getStatus());
            m.put("reason", tx.getErrorMessage() != null ? tx.getErrorMessage() : tx.getPayosResponseDesc());
            m.put("reference", tx.getReferenceId() + (tx.getPayosPayoutId() != null ? " / " + tx.getPayosPayoutId() : ""));
            m.put("timestamp", tx.getSucceededAt() != null ? tx.getSucceededAt() : (tx.getFailedAt() != null ? tx.getFailedAt() : tx.getInitiatedAt()));
            events.add(m);
        }
        if (emailOutboxRepository != null) {
            for (EmailOutbox em : emailOutboxRepository.findByRefundRequestIdOrderByCreatedAtDescIdDesc(req.getId())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("category", "EMAIL");
                m.put("eventName", "EMAIL_" + em.getEmailType() + "_" + em.getStatus());
                m.put("actor", "EmailOutbox");
                m.put("actorRole", "SYSTEM");
                m.put("previousState", null);
                m.put("newState", em.getStatus());
                m.put("reason", em.getLastError() != null ? sanitizeLogMessage(em.getLastError()) : em.getSubject());
                m.put("reference", "Outbox #" + em.getId());
                m.put("timestamp", em.getSentAt() != null ? em.getSentAt() : em.getCreatedAt());
                events.add(m);
            }
        }
        for (RefundCommunication c : communicationRepository.findByRefundRequest_IdOrderByCreatedAtAsc(req.getId())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("category", "CUSTOMER".equalsIgnoreCase(c.getSenderType()) ? "CUSTOMER" : "OPERATOR");
            m.put("eventName", "MESSAGE_" + c.getSenderType());
            m.put("actor", c.getSenderName() != null ? c.getSenderName() : c.getSenderType());
            m.put("actorRole", c.getSenderType());
            m.put("previousState", null);
            m.put("newState", null);
            m.put("reason", c.getMessage());
            m.put("reference", c.getAttachmentUrl() != null ? "Attachment" : "Message");
            m.put("timestamp", c.getCreatedAt());
            events.add(m);
        }

        String catFilter = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category))
                ? category.trim().toUpperCase(Locale.ROOT)
                : null;
        String q = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;

        return events.stream()
                .filter(e -> catFilter == null || catFilter.equalsIgnoreCase(String.valueOf(e.get("category"))))
                .filter(e -> {
                    LocalDateTime ts = (LocalDateTime) e.get("timestamp");
                    if (fromDate != null && (ts == null || ts.isBefore(fromDate))) return false;
                    if (toDate != null && (ts == null || ts.isAfter(toDate))) return false;
                    return true;
                })
                .filter(e -> {
                    if (q == null) return true;
                    String blob = (String.valueOf(e.get("eventName")) + " " + String.valueOf(e.get("actor")) + " "
                            + String.valueOf(e.get("reason")) + " " + String.valueOf(e.get("reference"))).toLowerCase(Locale.ROOT);
                    return blob.contains(q);
                })
                .sorted((a, b) -> {
                    LocalDateTime ta = (LocalDateTime) a.get("timestamp");
                    LocalDateTime tb = (LocalDateTime) b.get("timestamp");
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .toList();
    }

    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Transactional(readOnly = true)
    public String exportRefundsCsv(
            Long cinemaId, String status, String payoutStatus,
            String reasonCategory, String verifier,
            BigDecimal minAmount, BigDecimal maxAmount,
            LocalDateTime fromDate, LocalDateTime toDate,
            String itemCategory, Boolean hasIncident,
            String refundMethod, String appealStatus,
            String sortBy, String sortDir,
            String search, Long actorUserId) {
        Page<RefundRequestDetailDto> page = listRefundRequestsFiltered(
                cinemaId, status, payoutStatus, reasonCategory, verifier,
                minAmount, maxAmount, fromDate, toDate, itemCategory, hasIncident,
                refundMethod, appealStatus, sortBy, sortDir, search, 0, 50, actorUserId);
        StringBuilder sb = new StringBuilder();
        sb.append("RefundCode,BookingCode,Customer,Email,Cinema,Reason,RequestedVND,ApprovedVND,RefundStatus,PayoutStatus,EmailStatus,Operator,CreatedAt\n");
        for (RefundRequestDetailDto d : page.getContent()) {
            sb.append(csvCell(d.getRequestCode())).append(',')
              .append(csvCell(d.getBookingCode())).append(',')
              .append(csvCell(d.getCustomerName())).append(',')
              .append(csvCell(d.getPurchaseEmail())).append(',')
              .append(csvCell(d.getCinemaName())).append(',')
              .append(csvCell(d.getReasonCategory())).append(',')
              .append(d.getRequestedCashTotal() != null ? PurchaseSnapshotService.toVndLong(d.getRequestedCashTotal()) : 0L).append(',')
              .append(d.getApprovedCashTotal() != null ? PurchaseSnapshotService.toVndLong(d.getApprovedCashTotal()) : 0L).append(',')
              .append(csvCell(d.getRequestStatus())).append(',')
              .append(csvCell(d.getPayoutStatus())).append(',')
              .append(csvCell(d.getEmailDeliveryStatus())).append(',')
              .append(csvCell(d.getCurrentOperationalOwner())).append(',')
              .append(csvCell(d.getCreatedAt() != null ? d.getCreatedAt().toString() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String val) {
        if (val == null) return "\"\"";
        String clean = val.replace("\r", " ").replace("\n", " ");
        if (!clean.isEmpty() && "=+-@\t".indexOf(clean.charAt(0)) >= 0) {
            clean = "'" + clean;
        }
        return "\"" + clean.replace("\"", "\"\"") + "\"";
    }

    private RefundRequestDetailDto.PayoutSummaryDto mapToPayoutSummaryDto(PayOsPayoutTransaction tx) {
        RefundRequestDetailDto.PayoutSummaryDto pdto = new RefundRequestDetailDto.PayoutSummaryDto();
        pdto.setId(tx.getId());
        pdto.setReferenceId(tx.getReferenceId());
        pdto.setBatchCode(tx.getBatchCode());
        pdto.setIdempotencyKey(tx.getIdempotencyKey());
        pdto.setPayosPayoutId(tx.getPayosPayoutId());
        pdto.setPayosTransactionId(tx.getPayosTransactionId());
        pdto.setProviderReference(tx.getProviderReference());
        pdto.setPayoutMode(tx.getPayoutMode());
        pdto.setAmount(tx.getAmount());
        pdto.setStatus(tx.getStatus());
        pdto.setApprovalState(tx.getApprovalState());
        pdto.setTransactionState(tx.getTransactionState());
        pdto.setPayosResponseCode(tx.getPayosResponseCode());
        pdto.setPayosResponseDesc(tx.getPayosResponseDesc());
        pdto.setAttemptCount(tx.getAttemptCount());
        pdto.setInitiatedBy(tx.getInitiatedBy());
        pdto.setToBin(tx.getToBin());
        pdto.setToAccountNumberMasked(tx.getToAccountNumberMasked());
        pdto.setErrorMessage(tx.getErrorMessage());
        pdto.setInitiatedAt(tx.getInitiatedAt());
        pdto.setLastReconciledAt(tx.getLastReconciledAt());
        pdto.setSucceededAt(tx.getSucceededAt());
        pdto.setFailedAt(tx.getFailedAt());
        pdto.setUnknownOutcome("PROCESSING".equalsIgnoreCase(tx.getStatus())
                && "UNKNOWN_OUTCOME".equalsIgnoreCase(tx.getTransactionState()));
        return pdto;
    }

    private PayoutTransactionDetailDto mapToPayoutTxDetailDto(PayOsPayoutTransaction tx) {
        PayoutTransactionDetailDto dto = new PayoutTransactionDetailDto();
        dto.setId(tx.getId());
        RefundRequest rr = tx.getRefundRequest();
        if (rr != null) {
            dto.setRefundRequestId(rr.getId());
            dto.setRequestCode(rr.getRequestCode());
            dto.setBookingCode(rr.getBooking() != null ? rr.getBooking().getBookingCode() : rr.getSubmittedOrderCode());
            dto.setCinemaName(rr.getCinema() != null ? rr.getCinema().getCinemaName() : null);
            dto.setCustomerName(rr.getCustomerName());
            dto.setPurchaseEmail(rr.getPurchaseEmail());
        }
        dto.setReferenceId(tx.getReferenceId());
        dto.setBatchCode(tx.getBatchCode());
        dto.setIdempotencyKey(tx.getIdempotencyKey());
        dto.setPayosPayoutId(tx.getPayosPayoutId());
        dto.setPayosTransactionId(tx.getPayosTransactionId());
        dto.setProviderReference(tx.getProviderReference());
        dto.setPayoutMode(tx.getPayoutMode());
        dto.setAmount(tx.getAmount());
        dto.setDescription(tx.getDescription());
        dto.setToBin(tx.getToBin());
        dto.setToAccountNumberMasked(tx.getToAccountNumberMasked());
        dto.setToAccountHolderName(tx.getToAccountHolderName());
        dto.setCategory(tx.getCategory());
        dto.setStatus(tx.getStatus());
        dto.setApprovalState(tx.getApprovalState());
        dto.setTransactionState(tx.getTransactionState());
        dto.setPayosResponseCode(tx.getPayosResponseCode());
        dto.setPayosResponseDesc(tx.getPayosResponseDesc());
        dto.setErrorMessage(tx.getErrorMessage());
        dto.setRawResponseSanitized(tx.getRawResponseSanitized());
        dto.setAttemptCount(tx.getAttemptCount());
        dto.setInitiatedBy(tx.getInitiatedBy());
        if (tx.getInitiatedBy() != null) {
            userRepository.findById(tx.getInitiatedBy()).ifPresent(u -> dto.setInitiatedByName(u.getFullName()));
        }
        dto.setInitiatedAt(tx.getInitiatedAt());
        dto.setLastReconciledAt(tx.getLastReconciledAt());
        dto.setSucceededAt(tx.getSucceededAt());
        dto.setFailedAt(tx.getFailedAt());
        boolean unknown = "PROCESSING".equalsIgnoreCase(tx.getStatus())
                && "UNKNOWN_OUTCOME".equalsIgnoreCase(tx.getTransactionState());
        dto.setUnknownOutcome(unknown);
        dto.setDisplayStage(PayoutEligibilityService.resolveDisplayStage(rr, tx));
        return dto;
    }
}
