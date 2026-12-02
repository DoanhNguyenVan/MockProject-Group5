package com.boxcinema.refund;

import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import com.boxcinema.common.util.CryptoUtils;
import com.boxcinema.common.util.PayOsPayoutSignatureUtil;
import com.boxcinema.refund.service.PayOsPayoutService;
import com.boxcinema.refund.service.RefundAppealService;
import com.boxcinema.refund.service.RefundDeadlineService;
import com.boxcinema.refund.service.RefundRateLimitService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Stage 11 Master Integration Suite covering:
 * 1. Voucher restoration timing (deferred until PayOS Payout SUCCEEDED when cash > 0; blocked if payout failed; inherits scope & idempotency).
 * 2. F&B Paid-But-Unavailable mandatory refund enforcement (409 on denial), voluntary substitute offer & Customer Accept/Decline, replacement duplicate-protection (409 DUPLICATE_COMPENSATION_FORBIDDEN), wrong/missing/quality + food safety auto-incident, combo component pricing, F&B deadline bypass & Admin window policy.
 * 3. Strict Staff Error & Official Incident accountability (Staff report + explanation, 403 on Staff conclude, UNCONFIRMED conclusion, STAFF_ERROR snapshot, Conflict-of-Interest block & audit, non-blocking Customer remedy when HR accountability is OPEN).
 * 4. Immutable Financial Ledger entries + duplicate/concurrent item lock protection.
 * Uses mocked PayOS transport exclusively (ZERO real PayOS calls).
 */
@SpringBootTest
@AutoConfigureMockMvc
class MasterRefundFnbIncidentLedgerIntegrationTest {

    private static final String TEST_CHECKSUM_KEY = "test_payout_checksum_key_box_cinema_2026_deterministic_0123456789";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private CinemaRepository cinemaRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private MovieRepository movieRepository;
    @Autowired private ShowtimeRepository showtimeRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private BookingSeatRepository bookingSeatRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private BookingFoodItemRepository bookingFoodItemRepository;
    @Autowired private BookingFoodItemComponentRepository componentRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PromotionRepository promotionRepository;
    @Autowired private PurchaseSnapshotService snapshotService;
    @Autowired private RefundRequestRepository refundRequestRepository;
    @Autowired private RefundRequestItemRepository refundRequestItemRepository;
    @Autowired private VoucherRecoveryRepository voucherRecoveryRepository;
    @Autowired private PayOsPayoutService payOsPayoutService;
    @Autowired private RefundRateLimitService refundRateLimitService;
    @Autowired private RefundFinancialLedgerRepository ledgerRepository;
    @Autowired private FnbCompensationCaseRepository fnbCaseRepository;
    @Autowired private IncidentReportRepository incidentRepository;

    @MockBean private JavaMailSender mailSender;

    private Cinema cinema;
    private Room room;
    private Movie movie;
    private User customer;
    private User otherCustomer;
    private User staff;
    private User manager;
    private User manager2;
    private User admin;

    private Object origMode;
    private Object origChecksumKey;
    private Object origAdminGate;

    private final List<Long> createdBookingIds = new ArrayList<>();
    private final List<Long> createdShowtimeIds = new ArrayList<>();
    private final List<Long> createdRoomIds = new ArrayList<>();
    private final List<Long> createdCinemaIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdPromoIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        reset(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        refundRateLimitService.resetForTesting();

        origMode = ReflectionTestUtils.getField(payOsPayoutService, "mode");
        origChecksumKey = ReflectionTestUtils.getField(payOsPayoutService, "checksumKey");
        origAdminGate = ReflectionTestUtils.getField(payOsPayoutService, "enforceAdminGateWithCustomTransport");
        ReflectionTestUtils.setField(payOsPayoutService, "mode", "LIVE");
        ReflectionTestUtils.setField(payOsPayoutService, "checksumKey", TEST_CHECKSUM_KEY);
        ReflectionTestUtils.setField(payOsPayoutService, "enforceAdminGateWithCustomTransport", false);
        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(false);
        payOsPayoutService.setCustomTransportExecutor(null);

        movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        String tag = String.valueOf(System.nanoTime());

        cinema = cinemaRepository.save(new Cinema("MST Cinema " + tag, "Test St", "Ha Noi", "0241111111", "mst_" + tag + "@box.test"));
        createdCinemaIds.add(cinema.getCinemaId());
        room = roomRepository.save(new Room(cinema, "MST-R-" + tag, "2D"));
        createdRoomIds.add(room.getRoomId());

        customer = createUser("mst_cust1_" + tag + "@box.test", "CUSTOMER", null);
        otherCustomer = createUser("mst_cust2_" + tag + "@box.test", "CUSTOMER", null);
        staff = createUser("mst_staff_" + tag + "@box.test", "STAFF", cinema.getCinemaId());
        manager = createUser("mst_mgr1_" + tag + "@box.test", "MANAGER", cinema.getCinemaId());
        manager2 = createUser("mst_mgr2_" + tag + "@box.test", "MANAGER", cinema.getCinemaId());
        admin = createUser("mst_adm_" + tag + "@box.test", "ADMIN", null);
    }

    @AfterEach
    void tearDown() {
        payOsPayoutService.setCustomTransportExecutor(null);
        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(false);
        ReflectionTestUtils.setField(payOsPayoutService, "mode", origMode);
        ReflectionTestUtils.setField(payOsPayoutService, "checksumKey", origChecksumKey);
        ReflectionTestUtils.setField(payOsPayoutService, "enforceAdminGateWithCustomTransport", origAdminGate);

        for (Long cid : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM refund_financial_ledger WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM fnb_compensation_cases WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM staff_error_logs WHERE cinema_id = ?", cid);
            List<Long> incIds = jdbcTemplate.queryForList("SELECT id FROM incident_reports WHERE cinema_id = ?", Long.class, cid);
            for (Long incId : incIds) {
                jdbcTemplate.update("DELETE FROM incident_verifications WHERE incident_report_id = ?", incId);
            }
            jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE cinema_id = ?", cid);
        }

        for (Long bid : createdBookingIds) {
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
                List<Long> vrPromoIds = jdbcTemplate.queryForList("SELECT new_promotion_id FROM voucher_recoveries WHERE refund_request_id = ? AND new_promotion_id IS NOT NULL", Long.class, rrId);
                createdPromoIds.addAll(vrPromoIds);
                jdbcTemplate.update("DELETE FROM voucher_recoveries WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payout_reconciliation_logs WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payout_fee_assessments WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM user_notifications WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_appeal_history WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_appeals WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_approval_history WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM email_outbox WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payos_payout_transactions WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_request_items WHERE refund_request_id = ?", rrId);
            }
            jdbcTemplate.update("DELETE FROM refund_requests WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM order_voucher_allocations WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM order_voucher_redemptions WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_food_item_component WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_food_item WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM tickets WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_seats WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM payments WHERE booking_id = ?", bid);
        }

        for (Long cid : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM incident_reports WHERE cinema_id = ?", cid);
        }
        for (Long bid : createdBookingIds) {
            jdbcTemplate.update("DELETE FROM bookings WHERE booking_id = ?", bid);
        }
        for (Long pid : new LinkedHashSet<>(createdPromoIds)) {
            jdbcTemplate.update("DELETE FROM promotions WHERE promotion_id = ?", pid);
        }
        for (Long stId : createdShowtimeIds) {
            jdbcTemplate.update("DELETE FROM showtimes WHERE showtime_id = ?", stId);
        }
        for (Long rid : createdRoomIds) {
            jdbcTemplate.update("DELETE FROM rooms WHERE room_id = ?", rid);
        }
        for (Long cid : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM cinemas WHERE cinema_id = ?", cid);
        }
        for (Long uid : createdUserIds) {
            jdbcTemplate.update("DELETE FROM user_notifications WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM email_outbox WHERE recipient_email = (SELECT email FROM users WHERE user_id = ?)", uid);
            jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE actor_user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", uid);
        }
        createdBookingIds.clear();
        createdShowtimeIds.clear();
        createdRoomIds.clear();
        createdCinemaIds.clear();
        createdUserIds.clear();
        createdPromoIds.clear();
    }

    @Test
    void test1_voucherTimingDeferredUntilCashPayoutSucceeded_inheritsScope_and_blockedOnFailedPayout() throws Exception {
        Promotion promo = createPromotion("SCOPE-TKT-" + System.nanoTime(), "FIXED", 20_000L, "TICKET_ONLY");
        Booking b = createPaidTicketBooking(100_000L, promo, LocalDateTime.now(RefundAppealService.VN_ZONE).plusDays(1));
        Ticket t = ticketRepository.findByBooking_BookingId(b.getBookingId()).get(0);

        MvcResult subRes = mockMvc.perform(post("/api/refunds/public").with(csrf()).with(authOf(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderCode", b.getBookingCode(),
                                "purchaseEmail", customer.getEmail(),
                                "reasonCategory", "SCHEDULE_CHANGE",
                                "description", "Test deferred voucher restoration timing",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "CUST ONE",
                                "items", List.of(Map.of("itemKind", "TICKET", "targetId", t.getTicketId(), "quantity", 1))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long rrId = objectMapper.readTree(subRes.getResponse().getContentAsString()).path("id").asLong();
        long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();

        // Duplicate concurrent refund attempt on the exact same ticket MUST fail with 409 DUPLICATE_REFUND_REQUEST
        mockMvc.perform(post("/api/refunds/public").with(csrf()).with(authOf(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderCode", b.getBookingCode(),
                                "purchaseEmail", customer.getEmail(),
                                "reasonCategory", "SCHEDULE_CHANGE",
                                "description", "Duplicate attempt",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "CUST ONE",
                                "items", List.of(Map.of("itemKind", "TICKET", "targetId", t.getTicketId(), "quantity", 1))
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_REFUND_REQUEST"));

        // 1. Business approval creates AWAITING_PAYOUT_APPROVAL with cash=80k, voucher=20k, voucherStatus MUST remain PENDING!
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Approve items",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedCashTotal").value(80000))
                .andExpect(jsonPath("$.approvedVoucherTotal").value(20000))
                .andExpect(jsonPath("$.voucherStatus").value("PENDING"));

        assertTrue(voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rrId).isEmpty(),
                "Voucher MUST NOT be generated at approval while cash payout is still pending");

        // Trying retry-voucher before cash payout succeeds MUST fail (409 CASH_PAYOUT_NOT_COMPLETED)
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/retry-voucher").with(csrf()).with(authOf(manager)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CASH_PAYOUT_NOT_COMPLETED"));

        // 2. Simulate PayOS FAIL -> payout FAILED -> voucher STILL NOT generated!
        AtomicBoolean forceFail = new AtomicBoolean(true);
        AtomicInteger postCount = new AtomicInteger(0);
        installMockPayOsTransport(80_000L, "0123456789", 5_000_000L, forceFail, postCount);

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/payout/approve").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"First attempt fails\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("FAILED"))
                .andExpect(jsonPath("$.voucherStatus").value("PENDING"));
        assertTrue(voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rrId).isEmpty());

        // 3. Retry payout with PayOS SUCCEEDED -> voucher AUTOMATICALLY generated ONCE & inherits TICKET_ONLY scope!
        forceFail.set(false);
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/retry-payout").with(csrf()).with(authOf(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.voucherStatus").value("GENERATED"))
                .andExpect(jsonPath("$.requestStatus").value("COMPLETED"));

        List<VoucherRecovery> recoveries = voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rrId);
        assertEquals(1, recoveries.size());
        Promotion restoredPromo = promotionRepository.findById(recoveries.get(0).getNewPromotionId()).orElseThrow();
        assertEquals("TICKET_ONLY", restoredPromo.getApplicableScope());
        assertEquals(1, restoredPromo.getUsageLimit());

        // 4. Ledger contains REFUND_RESERVATION, PAYOUT_FAILED, PAYOUT_SUCCEEDED, and VOUCHER_RESTORATION
        mockMvc.perform(get("/api/manager/refunds/ledger?refundRequestId=" + rrId).with(authOf(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].eventType", hasItems("REFUND_RESERVATION", "PAYOUT_FAILED", "PAYOUT_SUCCEEDED", "VOUCHER_RESTORATION")));
    }

    @Test
    void test2_fnbPaidButUnavailable_mandatoryRefundEnforcement_voluntarySubstitute_and_deadlineBypass() throws Exception {
        // Past showtime (> 72h ago) so ticket refund deadline is expired, proving F&B unavailable bypasses show-end delay!
        LocalDateTime pastStart = LocalDateTime.now(RefundAppealService.VN_ZONE).minusDays(10);
        Booking b = createFoodOrder(pastStart, "Popcorn Cheese", 65_000L, 2, true);
        List<BookingFoodItem> foodItems = bookingFoodItemRepository.findByBooking_BookingId(b.getBookingId());
        BookingFoodItem popItem = foodItems.get(0);
        List<BookingFoodItemComponent> comps = componentRepository.findByBookingFoodItem_Id(popItem.getId());
        BookingFoodItemComponent drinkComp = comps.get(0); // 25,000 VND component

        // Flow A: Paid-but-unavailable food item (qty 1) -> Customer voluntarily accepts substitute -> Replacement completed -> Duplicate cash refund blocked!
        MvcResult rep1 = mockMvc.perform(post("/api/staff/fnb-compensation/report").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingCode", b.getBookingCode(),
                                "bookingFoodItemId", popItem.getId(),
                                "quantity", 1,
                                "issueType", "PAID_BUT_UNAVAILABLE",
                                "note", "Het bap pho mai tai quay"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REPORTED"))
                .andReturn();
        long caseA = objectMapper.readTree(rep1.getResponse().getContentAsString()).path("id").asLong();

        // Manager verifies
        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseA + "/verify").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Da kiem tra het nguyen lieu\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED_UNAVAILABLE"));

        // Manager CANNOT reject paid-but-unavailable item (409 MANDATORY_REFUND_UNAVAILABLE_ITEM)
        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseA + "/reject").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Khong hoan tien\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("MANDATORY_REFUND_UNAVAILABLE_ITEM"));

        // Manager cannot force schedule replacement before voluntary acceptance!
        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseA + "/schedule-replacement").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Ep doi mon\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SUBSTITUTE_ACCEPTANCE_REQUIRED"));

        // Offer substitute -> IDOR check on otherCustomer -> Customer voluntarily accepts -> confirm replacement
        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseA + "/offer-substitute").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"substituteDescription\":\"Bap Caramel size L mien phi doi\",\"note\":\"Xin loi quy khach\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBSTITUTE_OFFERED"));

        mockMvc.perform(post("/api/refunds/public/fnb-compensation/" + caseA + "/decision").with(csrf()).with(authOf(otherCustomer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"acceptSubstitute\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/refunds/public/fnb-compensation/" + caseA + "/decision").with(csrf()).with(authOf(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"acceptSubstitute\":true,\"note\":\"Dong y doi sang caramel\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBSTITUTE_ACCEPTED"));

        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseA + "/confirm-replacement").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Da giao bap Caramel cho khach\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLACEMENT_COMPLETED"))
                .andExpect(jsonPath("$.compensationType").value("REPLACEMENT_OR_REDELIVERY"));

        // Duplicate cash refund after replacement completed MUST be blocked (409 DUPLICATE_COMPENSATION_FORBIDDEN)!
        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseA + "/trigger-refund").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"toBin\":\"970436\",\"toAccountNumber\":\"0123456789\",\"bankAccountName\":\"CUST ONE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_COMPENSATION_FORBIDDEN"));

        // Flow B: Combo component unavailable -> Customer DECLINES substitute -> Mandatory refund created bypassing 72h ticket deadline!
        MvcResult repB = mockMvc.perform(post("/api/staff/fnb-compensation/report").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingCode", b.getBookingCode(),
                                "bookingFoodItemComponentId", drinkComp.getId(),
                                "quantity", 1,
                                "issueType", "PAID_BUT_UNAVAILABLE",
                                "note", "Het Pepsi trong combo"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long caseB = objectMapper.readTree(repB.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseB + "/verify").with(csrf()).with(authOf(manager)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/manager/fnb-compensation/" + caseB + "/offer-substitute").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"substituteDescription\":\"7Up\"}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/refunds/public/fnb-compensation/" + caseB + "/decision").with(csrf()).with(authOf(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"acceptSubstitute\":false}")).andExpect(status().isOk());

        MvcResult trigRes = mockMvc.perform(post("/api/manager/fnb-compensation/" + caseB + "/trigger-refund").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"toBin\":\"970436\",\"toAccountNumber\":\"0123456789\",\"bankAccountName\":\"CUST ONE\",\"note\":\"Khach chon hoan tien\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MANDATORY_REFUND_CREATED"))
                .andExpect(jsonPath("$.refundRequest.deadlineBasis").value(RefundDeadlineService.BASIS_FNB_UNAVAILABLE_IMMEDIATE))
                .andExpect(jsonPath("$.refundRequest.deadlineExceeded").value(false))
                .andReturn();

        long compRefundId = objectMapper.readTree(trigRes.getResponse().getContentAsString()).path("refundRequest").path("id").asLong();
        assertTrue(compRefundId > 0);

        // Flow C: Faulty quality with foodSafetyAlert=true auto-creates IncidentReport; Admin F&B policy PUT works
        mockMvc.perform(post("/api/staff/fnb-compensation/report").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingCode", b.getBookingCode(),
                                "bookingFoodItemId", popItem.getId(),
                                "quantity", 1,
                                "issueType", "FAULTY_PRODUCT_QUALITY",
                                "foodSafetyAlert", true,
                                "note", "Phat hien san pham qua han"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.foodSafetyAlert").value(true))
                .andExpect(jsonPath("$.linkedIncidentId", notNullValue()));

        mockMvc.perform(put("/api/admin/refunds/fnb-policy").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"complaintWindowHours\":48}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complaintWindowHours").value(48));
    }

    @Test
    void test3_staffAccountability_incidentConclude_conflictOfInterest_and_nonBlockingCustomerRemedy() throws Exception {
        Booking b = createPaidTicketBooking(120_000L, null, LocalDateTime.now(RefundAppealService.VN_ZONE).plusDays(2));

        // 1. Staff submits STAFF_ERROR incident implicating manager2 (maker-checker conflict!)
        MvcResult incRes = mockMvc.perform(post("/api/staff/incidents").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingCode", b.getBookingCode(),
                                "incidentGroup", "STAFF_ERROR",
                                "incidentType", "WRONG_SEAT_OR_HANDLING",
                                "severity", "MEDIUM",
                                "title", "Nghi van thao tac sai",
                                "description", "Bao cao quy trinh thu cong",
                                "staffErrorUserId", manager2.getUserId(),
                                "shiftInfo", "Ca Toi 18h-22h"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hrAccountabilityStatus").value("OPEN"))
                .andExpect(jsonPath("$.implicatedStaffNameSnapshot").isNotEmpty())
                .andReturn();
        long incId = objectMapper.readTree(incRes.getResponse().getContentAsString()).path("id").asLong();

        // Staff CANNOT conclude or verify incident (403 Forbidden)
        mockMvc.perform(post("/api/manager/incidents/" + incId + "/conclude").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        // 2. Conflict-of-interest: manager2 is implicated -> blocked (403 CONFLICT_OF_INTEREST_FORBIDDEN) + audit rerouted
        mockMvc.perform(post("/api/manager/incidents/" + incId + "/conclude").with(csrf()).with(authOf(manager2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNCONFIRMED\",\"causeClassification\":\"UNDETERMINED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CONFLICT_OF_INTEREST_FORBIDDEN"));

        // 3. Customer submits refund on same booking while HR accountability is still OPEN -> Customer refund proceeds UNBLOCKED!
        Ticket t = ticketRepository.findByBooking_BookingId(b.getBookingId()).get(0);
        MvcResult rrSub = mockMvc.perform(post("/api/refunds/public").with(csrf()).with(authOf(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderCode", b.getBookingCode(),
                                "purchaseEmail", customer.getEmail(),
                                "reasonCategory", "STAFF_ERROR",
                                "description", "Hoan ve khach hang khong bi chan boi dieu tra noi bo",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "CUST ONE",
                                "items", List.of(Map.of("itemKind", "TICKET", "targetId", t.getTicketId(), "quantity", 1))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long rrId = objectMapper.readTree(rrSub.getResponse().getContentAsString()).path("id").asLong();
        long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();

        // Independent manager1 approves & pays customer refund while HR accountability is STILL OPEN!
        AtomicBoolean fail = new AtomicBoolean(false);
        AtomicInteger postCount = new AtomicInteger(0);
        installMockPayOsTransport(120_000L, "0123456789", 5_000_000L, fail, postCount);

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Approved promptly regardless of internal HR investigation",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("AWAITING_PAYOUT_APPROVAL"));

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/payout/approve").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Customer refunded immediately\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"));

        // 4. Independent manager1 requests staff explanation -> staff submits explanation -> manager1 concludes UNCONFIRMED
        mockMvc.perform(post("/api/manager/incidents/" + incId + "/request-explanation").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"prompt\":\"Vui long giai trinh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING_FOR_INFORMATION"));

        mockMvc.perform(post("/api/staff/incidents/" + incId + "/explanation").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"explanation\":\"Da kiem tra nhat ky ca lam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        mockMvc.perform(post("/api/manager/incidents/" + incId + "/conclude").with(csrf()).with(authOf(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "UNCONFIRMED",
                                "causeClassification", "CINEMA_OPERATION_ERROR",
                                "managerFindings", "Khong du bang chung loi ca nhan nhan vien",
                                "compensationDecision", "CASH_REFUND",
                                "missingEvidenceNotes", "Camera quay khu vuc bao tri",
                                "hrAccountabilityStatus", "CLOSED_NO_FAULT"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNCONFIRMED"))
                .andExpect(jsonPath("$.causeClassification").value("CINEMA_OPERATION_ERROR"))
                .andExpect(jsonPath("$.hrAccountabilityStatus").value("CLOSED_NO_FAULT"));
    }

    // ------------------------------------------------------------------ Helpers

    private Promotion createPromotion(String code, String type, long val, String scope) {
        Promotion p = new Promotion();
        p.setPromotionName("MST " + code);
        p.setVoucherCode(code);
        p.setDiscountType(type);
        p.setDiscountValue(BigDecimal.valueOf(val));
        p.setMinOrderAmount(BigDecimal.ZERO);
        p.setApplicableScope(scope);
        p.setStartAt(LocalDateTime.of(2025, 1, 1, 0, 0));
        p.setEndAt(LocalDateTime.of(2028, 12, 31, 23, 59));
        p.setStatus("ACTIVE");
        p.setPublic(true);
        p = promotionRepository.save(p);
        createdPromoIds.add(p.getPromotionId());
        return p;
    }

    private Booking createPaidTicketBooking(long ticketPrice, Promotion promo, LocalDateTime startAt) {
        Showtime st = new Showtime(movie, room, startAt, startAt.plusHours(2), BigDecimal.valueOf(ticketPrice));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());

        long disc = promo != null ? PurchaseSnapshotService.computeConfiguredVoucherDiscountVnd(promo, ticketPrice) : 0L;
        long net = ticketPrice - disc;
        Booking b = new Booking();
        b.setBookingCode("BOX-MST-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
        b.setShowtime(st);
        b.setCinema(cinema);
        b.setUser(customer);
        b.setOrderType("TICKET_ONLY");
        b.setGuestName(customer.getFullName());
        b.setGuestEmail(customer.getEmail());
        b.setGuestPhone("0901234567");
        b.setTicketSubtotal(BigDecimal.valueOf(ticketPrice).setScale(2, RoundingMode.HALF_UP));
        b.setFoodSubtotal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setSubtotal(BigDecimal.valueOf(ticketPrice).setScale(2, RoundingMode.HALF_UP));
        b.setDiscountAmount(BigDecimal.valueOf(disc).setScale(2, RoundingMode.HALF_UP));
        b.setServiceFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setTotalAmount(BigDecimal.valueOf(net).setScale(2, RoundingMode.HALF_UP));
        b.setBookingStatus("CONFIRMED");
        b.setConfirmedAt(LocalDateTime.now(RefundAppealService.VN_ZONE));
        if (promo != null) {
            b.setPromotion(promo);
            b.setVoucherCodeSnapshot(promo.getVoucherCode());
        }
        b = bookingRepository.save(b);
        createdBookingIds.add(b.getBookingId());
        savePaidPayment(b, BigDecimal.valueOf(net));

        BookingSeat bs = bookingSeatRepository.save(new BookingSeat(b, 1L, BigDecimal.valueOf(ticketPrice), "M1", "BOOKED"));
        Ticket t = new Ticket();
        t.setBooking(b);
        t.setBookingSeatId(bs.getBookingSeatId());
        t.setShowtimeId(st.getShowtimeId());
        t.setTicketCode("TCK-MST-" + UUID.randomUUID().toString().substring(0, 8));
        t.setQrTokenHash(CryptoUtils.sha256(t.getTicketCode()));
        t.setPrice(BigDecimal.valueOf(ticketPrice));
        t.setGrossPrice(BigDecimal.valueOf(ticketPrice));
        t.setDiscountAllocated(BigDecimal.valueOf(disc).setScale(2, RoundingMode.HALF_UP));
        t.setNetPaidAmount(BigDecimal.valueOf(net).setScale(2, RoundingMode.HALF_UP));
        t.setTicketStatus("VALID");
        t = ticketRepository.save(t);

        snapshotService.allocateOrderSnapshot(b, BigDecimal.valueOf(net), List.of(t));
        ticketRepository.save(t);
        return bookingRepository.save(b);
    }

    private Booking createFoodOrder(LocalDateTime startAt, String foodName, long foodTotal, int qty, boolean withComboComp) {
        Showtime st = new Showtime(movie, room, startAt, startAt.plusHours(2), BigDecimal.valueOf(foodTotal));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());

        Booking b = new Booking();
        b.setBookingCode("BOX-FNB-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
        b.setShowtime(st);
        b.setCinema(cinema);
        b.setUser(customer);
        b.setOrderType("FOOD_ONLY");
        b.setGuestName(customer.getFullName());
        b.setGuestEmail(customer.getEmail());
        b.setGuestPhone("0901234567");
        b.setTicketSubtotal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setFoodSubtotal(BigDecimal.valueOf(foodTotal * qty).setScale(2, RoundingMode.HALF_UP));
        b.setSubtotal(BigDecimal.valueOf(foodTotal * qty).setScale(2, RoundingMode.HALF_UP));
        b.setDiscountAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setServiceFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setTotalAmount(BigDecimal.valueOf(foodTotal * qty).setScale(2, RoundingMode.HALF_UP));
        b.setBookingStatus("CONFIRMED");
        b.setConfirmedAt(startAt);
        b = bookingRepository.save(b);
        createdBookingIds.add(b.getBookingId());
        savePaidPayment(b, BigDecimal.valueOf(foodTotal * qty));

        BookingFoodItem bfi = new BookingFoodItem();
        bfi.setBooking(b);
        bfi.setItemType(withComboComp ? "COMBO" : "FOOD");
        bfi.setProductNameSnapshot(foodName);
        bfi.setQuantity(qty);
        bfi.setUnitPriceSnapshot(BigDecimal.valueOf(foodTotal).setScale(2, RoundingMode.HALF_UP));
        bfi.setSubtotal(BigDecimal.valueOf(foodTotal * qty).setScale(2, RoundingMode.HALF_UP));
        bfi.setDiscountAllocated(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        bfi.setNetPaidAmount(BigDecimal.valueOf(foodTotal * qty).setScale(2, RoundingMode.HALF_UP));
        bfi = bookingFoodItemRepository.save(bfi);

        if (withComboComp) {
            BookingFoodItemComponent comp = new BookingFoodItemComponent();
            comp.setBookingFoodItem(bfi);
            comp.setBooking(b);
            comp.setComponentNameSnapshot("Pepsi Large");
            comp.setQuantityPerCombo(1);
            comp.setTotalQuantity(qty);
            comp.setCatalogUnitPriceSnapshot(BigDecimal.valueOf(25_000).setScale(2, RoundingMode.HALF_UP));
            comp.setAllocatedUnitPrice(BigDecimal.valueOf(25_000).setScale(2, RoundingMode.HALF_UP));
            comp.setAllocatedSubtotal(BigDecimal.valueOf(25_000L * qty).setScale(2, RoundingMode.HALF_UP));
            comp.setDiscountAllocated(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            comp.setNetPaidAmount(BigDecimal.valueOf(25_000L * qty).setScale(2, RoundingMode.HALF_UP));
            componentRepository.save(comp);
        }
        return b;
    }

    private void savePaidPayment(Booking b, BigDecimal amount) {
        Payment p = new Payment();
        p.setBooking(b);
        p.setOrderCode(Math.abs(UUID.randomUUID().getMostSignificantBits()) % 8_000_000_000L + 100_000L);
        p.setIdempotencyKey("IDEMP-MST-" + UUID.randomUUID());
        p.setPaymentProvider("PAYOS");
        p.setPaymentMethod("PAYOS_VIETQR");
        p.setProviderTransactionId("TXREF_" + UUID.randomUUID().toString().substring(0, 8));
        p.setPaymentLinkId("plink_" + UUID.randomUUID().toString().substring(0, 8));
        p.setAmount(amount);
        p.setCurrency("VND");
        p.setPaymentStatus("PAID");
        p.setPaidAt(LocalDateTime.now(RefundAppealService.VN_ZONE).minusMinutes(5));
        paymentRepository.save(p);
    }

    private User createUser(String email, String role, Long cinemaId) {
        User u = new User("MST " + role, email,
                "09" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000), "hash", role);
        u.setCinemaId(cinemaId);
        u.setAccountStatus("ACTIVE");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    private RequestPostProcessor authOf(User u) {
        BoxCinemaUserDetails details = new BoxCinemaUserDetails(u);
        UserSummaryDto summary = new UserSummaryDto(u.getUserId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole());
        RequestPostProcessor userProc = SecurityMockMvcRequestPostProcessors.user(details);
        return request -> {
            Objects.requireNonNull(request.getSession(true)).setAttribute("currentUser", summary);
            return userProc.postProcessRequest(request);
        };
    }

    private void installMockPayOsTransport(long expectedAmountVnd, String toAccount, long balanceVnd,
                                           AtomicBoolean forceFailure, AtomicInteger postCounter) {
        AtomicLong bal = new AtomicLong(balanceVnd);
        payOsPayoutService.setCustomTransportExecutor(new PayOsPayoutService.TransportExecutor() {
            @Override
            public PayOsPayoutService.HttpOutcome postPayout(String url, org.springframework.http.HttpHeaders headers, Map<String, Object> bodyMap) {
                postCounter.incrementAndGet();
                if (forceFailure.get()) {
                    return new PayOsPayoutService.HttpOutcome(400, "{\"code\":\"605\",\"desc\":\"Simulated provider failure\"}", null, false, "Simulated failure");
                }
                String ref = String.valueOf(bodyMap.get("referenceId"));
                Map<String, Object> tx = new LinkedHashMap<>();
                tx.put("id", "payos_txn_" + ref);
                tx.put("referenceId", ref);
                tx.put("amount", expectedAmountVnd);
                tx.put("toBin", "970436");
                tx.put("toAccountNumber", toAccount);
                tx.put("state", "SUCCEEDED");
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("id", "payos_po_" + ref);
                data.put("referenceId", ref);
                data.put("approvalState", "COMPLETED");
                data.put("transactions", List.of(tx));
                return signedResponse(data);
            }

            @Override
            public PayOsPayoutService.HttpOutcome getPayout(String url, org.springframework.http.HttpHeaders headers) {
                if (url.contains("payouts-account/balance")) return getBalance(url, headers);
                return signedResponse(Map.of("payouts", List.of()));
            }

            @Override
            public PayOsPayoutService.HttpOutcome getBalance(String url, org.springframework.http.HttpHeaders headers) {
                return signedResponse(Map.of("accountNumber", "0999888777", "accountName", "BOX CINEMA", "currency", "VND", "balance", String.valueOf(bal.get())));
            }
        });
    }

    private PayOsPayoutService.HttpOutcome signedResponse(Map<String, Object> data) {
        try {
            String sig = PayOsPayoutSignatureUtil.signPayload(data, TEST_CHECKSUM_KEY);
            String json = objectMapper.writeValueAsString(Map.of("code", "00", "desc", "success", "data", data));
            return new PayOsPayoutService.HttpOutcome(200, json, sig, false, null);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
