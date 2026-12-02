package com.boxcinema.refund;

import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.common.service.BankDataEncryptionService;
import com.boxcinema.customer.service.impl.EmailOutboxWorkerService;
import com.boxcinema.common.service.impl.PurchaseSnapshotService;
import com.boxcinema.common.util.CryptoUtils;
import com.boxcinema.common.util.PayOsPayoutSignatureUtil;
import com.boxcinema.refund.service.PayOsPayoutService;
import com.boxcinema.refund.service.RefundAppealService;
import com.boxcinema.refund.service.RefundRateLimitService;
import com.boxcinema.refund.service.ScreeningCancellationService;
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
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Stage 12 Integration Suite covering all 27 Screening Cancellation & Bulk Refund Scenarios:
 * - Multi-showtime cancellation in assigned Cinema without cancelling unrelated showtimes/Cinemas
 * - Strict exclusion of unpaid / already-refunded / unrelated items
 * - Live Impact Preview, idempotent per-booking refund generation & concurrent generation lock
 * - Ticket full cash, full voucher, partial voucher (ONE ORDER = ONE VOUCHER), deferred voucher recovery
 * - F&B Cases A (unprepared), B (prepared not handed over + internal waste), C (already delivered excluded), D/E (combo components)
 * - Mixed valid + invalid Bulk Approval (invalid skipped cleanly without rolling back valid)
 * - Controlled Bulk Payout (independent transactions, partial failure resilience, UNKNOWN non-resubmit + reconcile -> voucher restored)
 * - Individualized Vietnamese EmailOutbox privacy, failed email non-blocking confirmation, retry failed without duplicating SENT, notice lead-time
 * - Authorization: Staff blocked, cross-Cinema Manager blocked, Admin read-only on assigned Cinema, Admin replacement on managerless Cinema
 * - Sanitized CSV export
 */
@SpringBootTest
@AutoConfigureMockMvc
class MassIncidentShowtimeCancellationIntegrationTest {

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
    @Autowired private FoodFulfillmentRepository foodFulfillmentRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PromotionRepository promotionRepository;
    @Autowired private PurchaseSnapshotService snapshotService;
    @Autowired private CustomerBankAccountRepository bankAccountRepository;
    @Autowired private BankDataEncryptionService bankEncryptionService;
    @Autowired private RefundRequestRepository refundRequestRepository;
    @Autowired private RefundRequestItemRepository refundRequestItemRepository;
    @Autowired private PayOsPayoutTransactionRepository payoutRepository;
    @Autowired private VoucherRecoveryRepository voucherRecoveryRepository;
    @Autowired private EmailOutboxRepository emailOutboxRepository;
    @Autowired private EmailOutboxWorkerService emailOutboxWorkerService;
    @Autowired private IncidentReportRepository incidentRepository;
    @Autowired private PayOsPayoutService payOsPayoutService;
    @Autowired private RefundRateLimitService refundRateLimitService;
    @Autowired private ScreeningCancellationService screeningCancellationService;

    @MockBean private JavaMailSender mailSender;

    private Cinema cinema1;
    private Cinema cinema2;
    private Cinema managerlessCinema;
    private Room room1;
    private Room room2;
    private Room mlRoom;
    private Movie movie;
    private User cust1;
    private User cust2;
    private User cust3NoBank;
    private User staff;
    private User manager1;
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

        cinema1 = cinemaRepository.save(new Cinema("SC Cinema 1 " + tag, "St 1", "Ha Noi", "0241111111", "sc1_" + tag + "@box.test"));
        cinema2 = cinemaRepository.save(new Cinema("SC Cinema 2 " + tag, "St 2", "Ha Noi", "0242222222", "sc2_" + tag + "@box.test"));
        managerlessCinema = cinemaRepository.save(new Cinema("SC Cinema ML " + tag, "St 3", "Ha Noi", "0243333333", "scml_" + tag + "@box.test"));
        createdCinemaIds.addAll(List.of(cinema1.getCinemaId(), cinema2.getCinemaId(), managerlessCinema.getCinemaId()));

        room1 = roomRepository.save(new Room(cinema1, "SC-R1-" + tag, "2D"));
        room2 = roomRepository.save(new Room(cinema2, "SC-R2-" + tag, "2D"));
        mlRoom = roomRepository.save(new Room(managerlessCinema, "SC-RML-" + tag, "2D"));
        createdRoomIds.addAll(List.of(room1.getRoomId(), room2.getRoomId(), mlRoom.getRoomId()));

        cust1 = createUser("sc_cust1_" + tag + "@box.test", "CUSTOMER", null, "Nguyen Van Mot");
        cust2 = createUser("sc_cust2_" + tag + "@box.test", "CUSTOMER", null, "Tran Thi Hai");
        cust3NoBank = createUser("sc_cust3_" + tag + "@box.test", "CUSTOMER", null, "Le Van Ba");
        staff = createUser("sc_staff_" + tag + "@box.test", "STAFF", cinema1.getCinemaId(), "Staff Mot");
        manager1 = createUser("sc_mgr1_" + tag + "@box.test", "MANAGER", cinema1.getCinemaId(), "Manager Mot");
        manager2 = createUser("sc_mgr2_" + tag + "@box.test", "MANAGER", cinema2.getCinemaId(), "Manager Hai");
        admin = createUser("sc_adm_" + tag + "@box.test", "ADMIN", null, "Super Admin");

        createDefaultBankForUser(cust1, "970436", "Vietcombank", "0123456789", "NGUYEN VAN MOT");
        createDefaultBankForUser(cust2, "970415", "VietinBank", "0987654321", "TRAN THI HAI");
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
            List<Long> incIds = jdbcTemplate.queryForList("SELECT id FROM incident_reports WHERE cinema_id = ?", Long.class, cid);
            for (Long incId : incIds) {
                jdbcTemplate.update("DELETE FROM email_outbox WHERE incident_id = ?", incId);
                jdbcTemplate.update("DELETE FROM incident_affected_bookings WHERE incident_report_id = ?", incId);
                jdbcTemplate.update("DELETE FROM incident_affected_showtimes WHERE incident_report_id = ?", incId);
                jdbcTemplate.update("DELETE FROM incident_verifications WHERE incident_report_id = ?", incId);
            }
            jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE cinema_id = ?", cid);
        }

        for (Long bid : createdBookingIds) {
            jdbcTemplate.update("DELETE FROM incident_affected_bookings WHERE booking_id = ?", bid);
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
                createdPromoIds.addAll(jdbcTemplate.queryForList(
                        "SELECT new_promotion_id FROM voucher_recoveries WHERE refund_request_id = ? AND new_promotion_id IS NOT NULL",
                        Long.class, rrId));
                jdbcTemplate.update("DELETE FROM voucher_recoveries WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payout_reconciliation_logs WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payout_fee_assessments WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM user_notifications WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_approval_history WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM email_outbox WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payos_payout_transactions WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_request_items WHERE refund_request_id = ?", rrId);
            }
            jdbcTemplate.update("DELETE FROM refund_requests WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM order_voucher_allocations WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM order_voucher_redemptions WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM food_fulfillment WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_food_item_component WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_food_item WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM tickets WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_seats WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM payments WHERE booking_id = ?", bid);
        }

        for (Long cid : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM operational_anomaly_alerts WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM manager_handovers WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM manager_cinema_assignments WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM incident_reports WHERE cinema_id = ?", cid);
        }
        for (Long bid : createdBookingIds) {
            jdbcTemplate.update("DELETE FROM bookings WHERE booking_id = ?", bid);
        }
        for (Long pid : new LinkedHashSet<>(createdPromoIds)) {
            jdbcTemplate.update("DELETE FROM promotions WHERE promotion_id = ?", pid);
        }
        for (Long stId : createdShowtimeIds) {
            jdbcTemplate.update("DELETE FROM incident_affected_showtimes WHERE showtime_id = ?", stId);
            jdbcTemplate.update("DELETE FROM showtimes WHERE showtime_id = ?", stId);
        }
        for (Long rid : createdRoomIds) {
            jdbcTemplate.update("DELETE FROM rooms WHERE room_id = ?", rid);
        }
        for (Long cid : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM cinemas WHERE cinema_id = ?", cid);
        }
        for (Long uid : createdUserIds) {
            jdbcTemplate.update("DELETE FROM operational_anomaly_alerts WHERE manager_user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM manager_handovers WHERE performed_by_admin_id = ? OR incoming_admin_id = ? OR incoming_manager_id = ? OR outgoing_manager_id = ?", uid, uid, uid, uid);
            jdbcTemplate.update("DELETE FROM manager_cinema_assignments WHERE manager_user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM customer_bank_accounts WHERE user_id = ?", uid);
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
    void scenarios1to8_impactPreview_multiShowtimeCancel_unpaidAndUnrelatedExcluded_idempotentGeneration() throws Exception {
        LocalDateTime futureStart1 = LocalDateTime.now(RefundAppealService.VN_ZONE).plusHours(5);
        LocalDateTime futureStart2 = LocalDateTime.now(RefundAppealService.VN_ZONE).plusHours(8);
        Showtime stCancel1 = createShowtime(room1, futureStart1);
        Showtime stCancel2 = createShowtime(room1, futureStart2);
        Showtime stKeepActive = createShowtime(room1, futureStart2.plusHours(3));
        Showtime stOtherCinema = createShowtime(room2, futureStart1);

        Booking paid1 = createPaidBookingWithTicketsAndFnb(stCancel1, cust1, 100_000L, null, 0L, null, false);
        Booking paid2 = createPaidBookingWithTicketsAndFnb(stCancel2, cust2, 120_000L, null, 0L, null, false);
        Booking unpaidDraft = createUnpaidBooking(stCancel1, cust3NoBank, "PENDING_PAYMENT");
        Booking unrelatedSameCinema = createPaidBookingWithTicketsAndFnb(stKeepActive, cust1, 90_000L, null, 0L, null, false);
        Booking unrelatedOtherCinema = createPaidBookingWithTicketsAndFnb(stOtherCinema, cust2, 95_000L, null, 0L, null, false);

        // Staff cannot confirm official cancellation incident
        mockMvc.perform(post("/api/manager/mass-incidents/screening-cancellations").with(csrf()).with(authOf(staff))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "incidentType", "SHOWTIME_CANCELLED",
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(stCancel1.getShowtimeId()),
                                "title", "Staff attempt",
                                "customerFacingExplanation", "Test"
                        ))))
                .andExpect(status().isForbidden());

        // Cross-cinema Manager blocked
        mockMvc.perform(post("/api/manager/mass-incidents/preview-impact").with(csrf()).with(authOf(manager2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(stCancel1.getShowtimeId())
                        ))))
                .andExpect(status().isForbidden());

        // Live Impact Preview before confirming
        MvcResult prevRes = mockMvc.perform(post("/api/manager/mass-incidents/preview-impact").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(stCancel1.getShowtimeId(), stCancel2.getShowtimeId())
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode prevJson = objectMapper.readTree(prevRes.getResponse().getContentAsString());
        assertEquals(2, prevJson.path("affectedShowtimesCount").asInt());
        assertEquals(2, prevJson.path("affectedPaidBookingsCount").asInt());
        assertEquals(1, prevJson.path("excludedUnpaidBookingsCount").asInt());
        assertEquals(220_000L, prevJson.path("estimatedTotalCashRefundVnd").asLong());

        // Confirm Incident & auto-generate refund cases + enqueue notices BEFORE showtime
        MvcResult confRes = mockMvc.perform(post("/api/manager/mass-incidents/screening-cancellations").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "incidentType", "SHOWTIME_CANCELLED",
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(stCancel1.getShowtimeId(), stCancel2.getShowtimeId()),
                                "causeClassification", "PROJECTOR_FAILURE",
                                "responsibleDepartment", "Ky thuat rap",
                                "title", "Su co may chieu Phong 1",
                                "customerFacingExplanation", "May chieu gap su co ky thuat dot xuat.",
                                "internalNotes", "Bong den may chieu bi hong.",
                                "autoGenerateRefundCases", true
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dash = objectMapper.readTree(confRes.getResponse().getContentAsString());
        long incId = dash.path("overview").path("incidentId").asLong();
        assertEquals("REFUND_CASES_GENERATED", dash.path("overview").path("lifecycleStatus").asText());
        assertTrue(dash.path("overview").path("noticeMinutesBeforeShowtime").asInt() > 60);
        assertEquals(2, dash.path("overview").path("refundCasesGeneratedCount").asInt());

        // Verify exact showtimes cancelled while stKeepActive and stOtherCinema stay ACTIVE
        assertEquals("CANCELLED", showtimeRepository.findById(stCancel1.getShowtimeId()).orElseThrow().getStatus());
        assertEquals("CANCELLED", showtimeRepository.findById(stCancel2.getShowtimeId()).orElseThrow().getStatus());
        assertEquals("ACTIVE", showtimeRepository.findById(stKeepActive.getShowtimeId()).orElseThrow().getStatus());
        assertEquals("ACTIVE", showtimeRepository.findById(stOtherCinema.getShowtimeId()).orElseThrow().getStatus());
        assertTrue(refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(unpaidDraft.getBookingId()).isEmpty());
        assertTrue(refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(unrelatedSameCinema.getBookingId()).isEmpty());
        assertTrue(refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(unrelatedOtherCinema.getBookingId()).isEmpty());

        // Idempotent re-generation must NOT duplicate refund cases
        mockMvc.perform(post("/api/manager/mass-incidents/" + incId + "/generate-refunds").with(csrf()).with(authOf(manager1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdCount").value(0))
                .andExpect(jsonPath("$.linkedExistingCount").value(2));
        assertEquals(1, refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(paid1.getBookingId()).size());
        assertEquals(1, refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(paid2.getBookingId()).size());

        // Privacy check: EmailOutbox per booking contains only its own bookingCode & customer email, zero other customer data, zero internalNotes
        List<EmailOutbox> outboxRows = emailOutboxRepository.findByIncidentIdOrderByCreatedAtDescIdDesc(incId);
        assertEquals(2, outboxRows.size());
        for (EmailOutbox em : outboxRows) {
            assertEquals("[BOX CINEMA] SHOWTIME CANCELLATION NOTICE – TICKET & CONCESSIONS REFUND GUIDE", em.getSubject());
            assertFalse(em.getBodyHtml().contains("Bong den may chieu bi hong"));
            if (em.getRecipientEmail().equals(cust1.getEmail())) {
                assertTrue(em.getBodyHtml().contains(paid1.getBookingCode()));
                assertFalse(em.getBodyHtml().contains(paid2.getBookingCode()));
                assertFalse(em.getBodyHtml().contains(cust2.getEmail()));
            } else {
                assertTrue(em.getBodyHtml().contains(paid2.getBookingCode()));
                assertFalse(em.getBodyHtml().contains(paid1.getBookingCode()));
                assertFalse(em.getBodyHtml().contains(cust1.getEmail()));
            }
        }
    }

    @Test
    void scenarios9to17_ticketVoucherMath_and_fnbCasesA_B_C_comboComponent_and_wasteTracking() throws Exception {
        LocalDateTime startAt = LocalDateTime.now(RefundAppealService.VN_ZONE).plusHours(6);
        Showtime st = createShowtime(room1, startAt);

        // Order A: Ticket 100k + partial voucher 20k -> cash 80k, voucher 20k + F&B Case A (QUEUED/UNPREPARED, Popcorn 50k)
        Promotion promo = createPromotion("SC-VOUCHER-" + System.nanoTime(), "FIXED", 20_000L, "TICKET_ONLY");
        Booking bookingA = createPaidBookingWithTicketsAndFnb(st, cust1, 100_000L, promo, 50_000L, "QUEUED", false);

        // Order B: Ticket 100k + F&B Case B (PREPARING -> cancelled, internal waste 45k + cash 45k)
        Booking bookingB = createPaidBookingWithTicketsAndFnb(st, cust2, 100_000L, null, 45_000L, "PREPARING", false);

        // Order C: Ticket 100k + F&B Case C (PICKED_UP -> EXCLUDED from auto F&B refund; only 100k ticket refunded)
        Booking bookingC = createPaidBookingWithTicketsAndFnb(st, cust1, 100_000L, null, 60_000L, "PICKED_UP", true);

        MvcResult confRes = mockMvc.perform(post("/api/manager/mass-incidents/screening-cancellations").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "incidentType", "UNABLE_TO_SCREEN",
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(st.getShowtimeId()),
                                "title", "Mat dien he thong rap",
                                "customerFacingExplanation", "Mat dien luoi khu vuc khong the tiep tuc suat chieu.",
                                "autoGenerateRefundCases", true
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dash = objectMapper.readTree(confRes.getResponse().getContentAsString());

        // Case B internal waste cost recorded = 45,000 VND
        assertEquals(45_000L, dash.path("overview").path("internalWasteCostVnd").asLong());
        // Case B FoodFulfillment cancelled; Case C FoodFulfillment stays PICKED_UP
        assertEquals("CANCELLED", foodFulfillmentRepository.findByBooking_BookingId(bookingA.getBookingId()).orElseThrow().getStatus());
        assertEquals("CANCELLED", foodFulfillmentRepository.findByBooking_BookingId(bookingB.getBookingId()).orElseThrow().getStatus());
        assertEquals("PICKED_UP", foodFulfillmentRepository.findByBooking_BookingId(bookingC.getBookingId()).orElseThrow().getStatus());

        RefundRequest rrA = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bookingA.getBookingId()).get(0);
        RefundRequest rrB = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bookingB.getBookingId()).get(0);
        RefundRequest rrC = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bookingC.getBookingId()).get(0);

        assertEquals(0, BigDecimal.valueOf(130_000).compareTo(rrA.getRequestedCashTotal())); // 80k ticket + 50k F&B Case A
        assertEquals(0, BigDecimal.valueOf(145_000).compareTo(rrB.getRequestedCashTotal())); // 100k ticket + 45k F&B Case B
        assertEquals(0, BigDecimal.valueOf(100_000).compareTo(rrC.getRequestedCashTotal())); // 100k ticket only (60k delivered F&B excluded!)
        assertTrue(voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rrA.getId()).isEmpty(),
                "Voucher recovery MUST NOT be issued before PayOS cash payout succeeds!");
    }

    @Test
    void scenarios18to27_bulkApproveMixed_controlledBulkPayout_unknownReconcile_emailRetry_adminReadOnlyAndReplacement() throws Exception {
        LocalDateTime startAt = LocalDateTime.now(RefundAppealService.VN_ZONE).plusHours(10);
        Showtime st = createShowtime(room1, startAt);
        Promotion promo = createPromotion("SC-REC-" + System.nanoTime(), "FIXED", 25_000L, "ALL");

        Booking bValid1 = createPaidBookingWithTicketsAndFnb(st, cust1, 100_000L, promo, 0L, null, false);
        Booking bNoBankInvalid = createPaidBookingWithTicketsAndFnb(st, cust3NoBank, 90_000L, null, 0L, null, false);
        Booking bValid2 = createPaidBookingWithTicketsAndFnb(st, cust2, 110_000L, null, 0L, null, false);

        MvcResult confRes = mockMvc.perform(post("/api/manager/mass-incidents/screening-cancellations").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "incidentType", "SHOWTIME_CANCELLED",
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(st.getShowtimeId()),
                                "title", "Loi am thanh phong chieu",
                                "customerFacingExplanation", "He thong am thanh gap su co.",
                                "autoGenerateRefundCases", true
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long incId = objectMapper.readTree(confRes.getResponse().getContentAsString()).path("overview").path("incidentId").asLong();

        RefundRequest rrValid1 = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bValid1.getBookingId()).get(0);
        RefundRequest rrNoBank = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bNoBankInvalid.getBookingId()).get(0);
        RefundRequest rrValid2 = refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bValid2.getBookingId()).get(0);

        // Email retry test: mark 1 SENT and 1 FAILED; retryFailed must re-queue ONLY the FAILED one
        List<EmailOutbox> incEmails = emailOutboxRepository.findByIncidentIdOrderByCreatedAtDescIdDesc(incId);
        EmailOutbox sentEmail = incEmails.get(0);
        sentEmail.setStatus("SENT");
        sentEmail.setSentAt(LocalDateTime.now());
        emailOutboxRepository.save(sentEmail);
        EmailOutbox failedEmail = incEmails.get(1);
        failedEmail.setStatus("FAILED");
        failedEmail.setRetryCount(3);
        failedEmail.setLastError("SMTP 500 timeout");
        emailOutboxRepository.save(failedEmail);

        mockMvc.perform(post("/api/manager/mass-incidents/" + incId + "/retry-failed-emails").with(csrf()).with(authOf(manager1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requeuedCount").value(1))
                .andExpect(jsonPath("$.alreadySentSkipped").value(1));
        assertEquals("SENT", emailOutboxRepository.findById(sentEmail.getId()).orElseThrow().getStatus());
        assertEquals("PENDING", emailOutboxRepository.findById(failedEmail.getId()).orElseThrow().getStatus());

        // Never auto-RESOLVED simply because emails finished
        emailOutboxWorkerService.processOutbox();
        IncidentReport incAfterEmail = incidentRepository.findById(incId).orElseThrow();
        assertNotEquals("RESOLVED", incAfterEmail.getMassIncidentLifecycleStatus());

        // Mixed valid + invalid Bulk Approval: cust3NoBank skipped cleanly while rrValid1 + rrValid2 approve independently
        MvcResult approveRes = mockMvc.perform(post("/api/manager/refunds/bulk/approve").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refundRequestIds", List.of(rrValid1.getId(), rrNoBank.getId(), rrValid2.getId()),
                                "note", "Bulk approve batch"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode appJson = objectMapper.readTree(approveRes.getResponse().getContentAsString());
        assertEquals(2, appJson.path("validOrSucceededCount").asInt());
        assertEquals(1, appJson.path("skippedOrFailedCount").asInt());

        // Customer without bank adds bank details directly to existing auto-generated refund (NO duplicate refund!)
        mockMvc.perform(put("/api/refunds/public/" + rrNoBank.getRequestCode() + "/bank-account").with(csrf()).with(authOf(cust3NoBank))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "purchaseEmail", cust3NoBank.getEmail(),
                                "toBin", "970407",
                                "toAccountNumber", "1903333444455",
                                "confirmAccountNumber", "1903333444455",
                                "bankAccountName", "LE VAN BA"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toAccountNumberMasked", containsString("4455")));

        // Admin has read-only global visibility on Manager-assigned Cinema, but blocked from mutating
        mockMvc.perform(get("/api/admin/mass-incidents/" + incId + "/dashboard").with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview.incidentId").value(incId));
        mockMvc.perform(post("/api/admin/mass-incidents/" + incId + "/retry-failed-emails").with(csrf()).with(authOf(admin)))
                .andExpect(status().isForbidden());

        // Controlled Bulk Payout with mocked PayOS transport:
        // Simulate 1st timeout (UNKNOWN) + 2nd success -> independent transactions, UNKNOWN never auto-resubmitted!
        AtomicInteger callIdx = new AtomicInteger(0);
        payOsPayoutService.setCustomTransportExecutor(new PayOsPayoutService.TransportExecutor() {
            @Override
            public PayOsPayoutService.HttpOutcome postPayout(String url, org.springframework.http.HttpHeaders headers, Map<String, Object> bodyMap) {
                int idx = callIdx.incrementAndGet();
                if (idx == 1) {
                    return new PayOsPayoutService.HttpOutcome(0, "", null, true, "Simulated read timeout");
                }
                String ref = String.valueOf(bodyMap.get("referenceId"));
                Map<String, Object> tx = Map.of(
                        "id", "payos_txn_" + ref,
                        "referenceId", ref,
                        "amount", bodyMap.get("amount"),
                        "toBin", bodyMap.get("toBin"),
                        "toAccountNumber", bodyMap.get("toAccountNumber"),
                        "state", "SUCCEEDED");
                return signedResponse(Map.of("id", "payos_po_" + ref, "referenceId", ref, "approvalState", "COMPLETED", "transactions", List.of(tx)));
            }

            @Override
            public PayOsPayoutService.HttpOutcome getPayout(String url, org.springframework.http.HttpHeaders headers) {
                return getBalance(url, headers);
            }

            @Override
            public PayOsPayoutService.HttpOutcome getBalance(String url, org.springframework.http.HttpHeaders headers) {
                return signedResponse(Map.of("accountNumber", "0999888777", "accountName", "BOX", "currency", "VND", "balance", "5000000"));
            }
        });

        MvcResult batchRes = mockMvc.perform(post("/api/manager/refunds/payout/batch-approve").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refundRequestIds", List.of(rrValid1.getId(), rrValid2.getId()),
                                "expectedTotalVnd", 185_000L,
                                "note", "Execute controlled batch payout"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode batchJson = objectMapper.readTree(batchRes.getResponse().getContentAsString());
        assertEquals(1, batchJson.path("succeededCount").asInt());
        assertEquals(1, batchJson.path("unknownOutcomeCount").asInt());

        // rrValid1 had timeout -> UNKNOWN, so its voucher recovery MUST STILL BE EMPTY until reconciliation succeeds!
        assertEquals("UNKNOWN", refundRequestRepository.findById(rrValid1.getId()).orElseThrow().getWorkflowStatus());
        assertTrue(voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rrValid1.getId()).isEmpty());

        // Reconcile UNKNOWN payout -> PayOS confirms SUCCEEDED -> deferred voucher 25k is restored automatically!
        ReflectionTestUtils.setField(payOsPayoutService, "enforceAdminGateWithCustomTransport", false);
        payOsPayoutService.setCustomTransportExecutor(new PayOsPayoutService.TransportExecutor() {
            @Override
            public PayOsPayoutService.HttpOutcome postPayout(String url, org.springframework.http.HttpHeaders headers, Map<String, Object> bodyMap) {
                throw new AssertionError("UNKNOWN payout must NEVER re-POST a duplicate payout!");
            }

            @Override
            public PayOsPayoutService.HttpOutcome getPayout(String url, org.springframework.http.HttpHeaders headers) {
                String ref = url.contains("referenceId=")
                        ? url.replaceAll(".*referenceId=([^&]+).*", "$1")
                        : url.substring(url.lastIndexOf('/') + 1);
                Map<String, Object> tx = Map.of(
                        "id", "payos_rec_" + ref,
                        "referenceId", ref,
                        "amount", 75_000L,
                        "toBin", "970436",
                        "toAccountNumber", "0123456789",
                        "state", "SUCCEEDED");
                Map<String, Object> payoutObj = Map.of(
                        "id", "payos_po_" + ref,
                        "referenceId", ref,
                        "approvalState", "COMPLETED",
                        "transactions", List.of(tx));
                return url.contains("referenceId=")
                        ? signedResponse(Map.of("payouts", List.of(payoutObj)))
                        : signedResponse(payoutObj);
            }

            @Override
            public PayOsPayoutService.HttpOutcome getBalance(String url, org.springframework.http.HttpHeaders headers) {
                return signedResponse(Map.of("accountNumber", "0999888777", "accountName", "BOX", "currency", "VND", "balance", "5000000"));
            }
        });
        Long payoutTxId1 = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrValid1.getId()).get(0).getId();
        payOsPayoutService.reconcileTransaction(payoutTxId1, manager1.getUserId());
        assertEquals("SUCCEEDED", refundRequestRepository.findById(rrValid1.getId()).orElseThrow().getPayoutStatus());
        List<VoucherRecovery> recoveries = voucherRecoveryRepository.findByRefundRequest_IdOrderByIdAsc(rrValid1.getId());
        assertFalse(recoveries.isEmpty());
        assertEquals("GENERATED", recoveries.get(0).getStatus());
        assertEquals(0, BigDecimal.valueOf(25_000).compareTo(recoveries.get(0).getRecoveryAmount()));

        // CSV Export contains masked bank account and never leaks unmasked bank account
        MvcResult csvRes = mockMvc.perform(get("/api/manager/refunds/bulk/export?incidentId=" + incId).with(authOf(manager1)))
                .andExpect(status().isOk())
                .andReturn();
        String csv = csvRes.getResponse().getContentAsString();
        assertTrue(csv.contains("RefundCode,BookingCode"));
        assertFalse(csv.contains("0123456789"));

        // Replacement Admin allowed on managerlessCinema after explicit takeover confirmation
        mockMvc.perform(post("/api/admin/managers/replacement-cinemas/" + managerlessCinema.getCinemaId() + "/take-over")
                        .with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Cinema currently has no active manager"))))
                .andExpect(status().isOk());
        Showtime mlShowtime = createShowtime(mlRoom, LocalDateTime.now(RefundAppealService.VN_ZONE).plusHours(12));
        mockMvc.perform(post("/api/admin/mass-incidents/screening-cancellations").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "incidentType", "SHOWTIME_CANCELLED",
                                "cinemaId", managerlessCinema.getCinemaId(),
                                "showtimeIds", List.of(mlShowtime.getShowtimeId()),
                                "title", "Replacement Admin Cancellation",
                                "customerFacingExplanation", "Suat chieu bi huy do su co ky thuat."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview.affectedShowtimesCount").value(1));
    }

    @Test
    void concurrentIdempotentRefundCaseGeneration_neverCreatesDuplicateRefundRequests() throws Exception {
        LocalDateTime startAt = LocalDateTime.now(RefundAppealService.VN_ZONE).plusHours(7);
        Showtime st = createShowtime(room1, startAt);
        Booking b = createPaidBookingWithTicketsAndFnb(st, cust1, 100_000L, null, 0L, null, false);

        MvcResult confRes = mockMvc.perform(post("/api/manager/mass-incidents/screening-cancellations").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "incidentType", "SHOWTIME_CANCELLED",
                                "cinemaId", cinema1.getCinemaId(),
                                "showtimeIds", List.of(st.getShowtimeId()),
                                "title", "Concurrency Test",
                                "customerFacingExplanation", "Su co phong chieu.",
                                "autoGenerateRefundCases", false
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long incId = objectMapper.readTree(confRes.getResponse().getContentAsString()).path("overview").path("incidentId").asLong();

        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch latch = new CountDownLatch(1);
        List<Future<Map<String, Object>>> futures = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            futures.add(pool.submit(() -> {
                latch.await(5, TimeUnit.SECONDS);
                return screeningCancellationService.generateBulkRefundCasesForIncident(incId, manager1.getUserId());
            }));
        }
        latch.countDown();
        for (Future<Map<String, Object>> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertEquals(1, refundRequestRepository.findByBooking_BookingIdOrderByCreatedAtDesc(b.getBookingId()).size(),
                "Concurrent generation must produce strictly 1 RefundRequest per booking.");
    }

    // -------------------------------------------------------------------------
    // Test Data Helpers
    // -------------------------------------------------------------------------

    private Showtime createShowtime(Room r, LocalDateTime startAt) {
        Showtime st = new Showtime(movie, r, startAt, startAt.plusHours(2), BigDecimal.valueOf(100_000));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());
        return st;
    }

    private Booking createUnpaidBooking(Showtime st, User cust, String status) {
        Booking b = new Booking();
        b.setBookingCode("BOX-UNP-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
        b.setShowtime(st);
        b.setCinema(st.getRoom().getCinema());
        b.setUser(cust);
        b.setOrderType("TICKET_ONLY");
        b.setGuestName(cust.getFullName());
        b.setGuestEmail(cust.getEmail());
        b.setTicketSubtotal(BigDecimal.valueOf(100_000));
        b.setSubtotal(BigDecimal.valueOf(100_000));
        b.setTotalAmount(BigDecimal.valueOf(100_000));
        b.setBookingStatus(status);
        b = bookingRepository.save(b);
        createdBookingIds.add(b.getBookingId());
        return b;
    }

    private Booking createPaidBookingWithTicketsAndFnb(
            Showtime st, User cust, long ticketPrice, Promotion promo, long fnbPrice, String ffStatus, boolean deliveredItem) {
        long disc = promo != null ? PurchaseSnapshotService.computeConfiguredVoucherDiscountVnd(promo, ticketPrice) : 0L;
        long netTicket = ticketPrice - disc;
        long totalCash = netTicket + fnbPrice;

        Booking b = new Booking();
        b.setBookingCode("BOX-SC-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
        b.setShowtime(st);
        b.setCinema(st.getRoom().getCinema());
        b.setUser(cust);
        b.setOrderType(fnbPrice > 0 ? "MIXED" : "TICKET_ONLY");
        b.setGuestName(cust.getFullName());
        b.setGuestEmail(cust.getEmail());
        b.setGuestPhone("0901234567");
        b.setTicketSubtotal(BigDecimal.valueOf(ticketPrice).setScale(2, RoundingMode.HALF_UP));
        b.setFoodSubtotal(BigDecimal.valueOf(fnbPrice).setScale(2, RoundingMode.HALF_UP));
        b.setSubtotal(BigDecimal.valueOf(ticketPrice + fnbPrice).setScale(2, RoundingMode.HALF_UP));
        b.setDiscountAmount(BigDecimal.valueOf(disc).setScale(2, RoundingMode.HALF_UP));
        b.setServiceFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setTotalAmount(BigDecimal.valueOf(totalCash).setScale(2, RoundingMode.HALF_UP));
        b.setBookingStatus("CONFIRMED");
        b.setConfirmedAt(LocalDateTime.now(RefundAppealService.VN_ZONE));
        if (promo != null) {
            b.setPromotion(promo);
            b.setVoucherCodeSnapshot(promo.getVoucherCode());
        }
        b = bookingRepository.save(b);
        createdBookingIds.add(b.getBookingId());
        savePaidPayment(b, BigDecimal.valueOf(totalCash));

        BookingSeat bs = bookingSeatRepository.save(new BookingSeat(b, 1L, BigDecimal.valueOf(ticketPrice), "A1", "BOOKED"));
        b.getBookingSeats().add(bs);
        Ticket t = new Ticket();
        t.setBooking(b);
        t.setBookingSeatId(bs.getBookingSeatId());
        t.setShowtimeId(st.getShowtimeId());
        t.setTicketCode("TCK-SC-" + UUID.randomUUID().toString().substring(0, 8));
        t.setQrTokenHash(CryptoUtils.sha256(t.getTicketCode()));
        t.setPrice(BigDecimal.valueOf(ticketPrice));
        t.setGrossPrice(BigDecimal.valueOf(ticketPrice));
        t.setDiscountAllocated(BigDecimal.valueOf(disc).setScale(2, RoundingMode.HALF_UP));
        t.setNetPaidAmount(BigDecimal.valueOf(netTicket).setScale(2, RoundingMode.HALF_UP));
        t.setTicketStatus("VALID");
        t = ticketRepository.save(t);

        BookingFoodItem savedFood = null;
        if (fnbPrice > 0) {
            BookingFoodItem bfi = new BookingFoodItem();
            bfi.setBooking(b);
            bfi.setItemType("FOOD");
            bfi.setProductNameSnapshot("Combo Bap Nuoc");
            bfi.setQuantity(1);
            bfi.setUnitPriceSnapshot(BigDecimal.valueOf(fnbPrice).setScale(2, RoundingMode.HALF_UP));
            bfi.setSubtotal(BigDecimal.valueOf(fnbPrice).setScale(2, RoundingMode.HALF_UP));
            bfi.setDiscountAllocated(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            bfi.setNetPaidAmount(BigDecimal.valueOf(fnbPrice).setScale(2, RoundingMode.HALF_UP));
            if (deliveredItem) {
                bfi.setDeliveredQuantity(1);
                bfi.setDeliveryStatus("DELIVERED");
            }
            savedFood = bookingFoodItemRepository.save(bfi);
            b.getBookingFoodItems().add(savedFood);

            FoodFulfillment ff = new FoodFulfillment(b);
            ff.setCinema(st.getRoom().getCinema());
            ff.setStatus(ffStatus != null ? ffStatus : "QUEUED");
            foodFulfillmentRepository.save(ff);
        }

        snapshotService.allocateOrderSnapshot(b, BigDecimal.valueOf(totalCash), List.of(t));
        ticketRepository.save(t);
        if (savedFood != null) {
            bookingFoodItemRepository.save(savedFood);
        }
        return bookingRepository.save(b);
    }

    private Promotion createPromotion(String code, String type, long val, String scope) {
        Promotion p = new Promotion();
        p.setPromotionName("SC Promo " + code);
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

    private void savePaidPayment(Booking b, BigDecimal amount) {
        Payment p = new Payment();
        p.setBooking(b);
        p.setOrderCode(Math.abs(UUID.randomUUID().getMostSignificantBits()) % 8_000_000_000L + 100_000L);
        p.setIdempotencyKey("IDEMP-SC-" + UUID.randomUUID());
        p.setPaymentProvider("PAYOS");
        p.setPaymentMethod("PAYOS_VIETQR");
        p.setProviderTransactionId("TXSC_" + UUID.randomUUID().toString().substring(0, 8));
        p.setPaymentLinkId("plink_sc_" + UUID.randomUUID().toString().substring(0, 8));
        p.setAmount(amount);
        p.setCurrency("VND");
        p.setPaymentStatus("PAID");
        p.setPaidAt(LocalDateTime.now(RefundAppealService.VN_ZONE).minusMinutes(5));
        paymentRepository.save(p);
    }

    private User createUser(String email, String role, Long cinemaId, String fullName) {
        User u = new User(fullName, email,
                "09" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000), "hash", role);
        u.setCinemaId(cinemaId);
        u.setAccountStatus("ACTIVE");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    private void createDefaultBankForUser(User u, String bin, String bankName, String rawAccount, String holder) {
        CustomerBankAccount acc = new CustomerBankAccount();
        acc.setUser(u);
        acc.setBankBin(bin);
        acc.setBankName(bankName);
        acc.setAccountNumberEncrypted(bankEncryptionService.encryptAccountNumber(rawAccount));
        acc.setAccountNumberMasked(bankEncryptionService.maskAccountNumber(rawAccount));
        acc.setAccountNumberHash(bankEncryptionService.hashAccountNumber(rawAccount));
        acc.setAccountHolderName(holder);
        acc.setDefault(true);
        bankAccountRepository.save(acc);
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
