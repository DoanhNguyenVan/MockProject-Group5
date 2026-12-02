package com.boxcinema.refund;

import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.common.util.CryptoUtils;
import com.boxcinema.refund.dto.RefundRequestDetailDto;
import com.boxcinema.refund.service.PayoutEligibilityService;
import com.boxcinema.refund.service.RefundAppealService;
import com.boxcinema.refund.service.RefundRateLimitService;
import com.boxcinema.refund.service.RefundService;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Regression tests covering Section 10 Financial Defect (excluding current request from
 * Previously Refunded & separating active reservations) + Modal context APIs + RBAC isolation +
 * Dedicated detail HTML routes. Never invokes real PayOS transport.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RefundFinancialCalculationAndModalApiTest {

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
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private RefundRequestRepository refundRequestRepository;
    @Autowired private RefundRequestItemRepository refundRequestItemRepository;
    @Autowired private PayOsPayoutTransactionRepository payoutRepository;
    @Autowired private PayoutEligibilityService payoutEligibilityService;
    @Autowired private RefundService refundService;
    @Autowired private RefundRateLimitService refundRateLimitService;

    @MockBean private JavaMailSender mailSender;

    private Cinema ownedCinema;
    private Cinema otherCinema;
    private Room ownedRoom;
    private Movie movie;
    private User customer;
    private User ownedManager;
    private User otherManager;
    private User admin;

    private final List<Long> createdBookingIds = new ArrayList<>();
    private final List<Long> createdShowtimeIds = new ArrayList<>();
    private final List<Long> createdRoomIds = new ArrayList<>();
    private final List<Long> createdCinemaIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        reset(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        refundRateLimitService.resetForTesting();
        movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        String tag = String.valueOf(System.nanoTime());

        ownedCinema = cinemaRepository.save(new Cinema("FinAudit Cinema " + tag, "Addr", "Ha Noi", "0249999999", "fin1_" + tag + "@box.test"));
        createdCinemaIds.add(ownedCinema.getCinemaId());
        ownedRoom = roomRepository.save(new Room(ownedCinema, "FIN-R1-" + tag, "2D"));
        createdRoomIds.add(ownedRoom.getRoomId());

        otherCinema = cinemaRepository.save(new Cinema("FinAudit Other " + tag, "Addr", "HCM", "0289999999", "fin2_" + tag + "@box.test"));
        createdCinemaIds.add(otherCinema.getCinemaId());

        customer = createUser("fincust_" + tag + "@box.test", "CUSTOMER", null);
        ownedManager = createUser("finmgr1_" + tag + "@box.test", "MANAGER", ownedCinema.getCinemaId());
        otherManager = createUser("finmgr2_" + tag + "@box.test", "MANAGER", otherCinema.getCinemaId());
        admin = createUser("finadmin_" + tag + "@box.test", "ADMIN", null);
    }

    @AfterEach
    void tearDown() {
        for (Long bid : createdBookingIds) {
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
                jdbcTemplate.update("DELETE FROM refund_financial_ledger WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payout_reconciliation_logs WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payout_fee_assessments WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM user_notifications WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_appeal_history WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_appeals WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_communications WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_approval_history WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM email_outbox WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM payos_payout_transactions WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_request_items WHERE refund_request_id = ?", rrId);
            }
            jdbcTemplate.update("DELETE FROM refund_requests WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM tickets WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_seats WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM payments WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM bookings WHERE booking_id = ?", bid);
        }
        for (Long stId : createdShowtimeIds) jdbcTemplate.update("DELETE FROM showtimes WHERE showtime_id = ?", stId);
        for (Long rId : createdRoomIds) jdbcTemplate.update("DELETE FROM rooms WHERE room_id = ?", rId);
        for (Long uId : createdUserIds) jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", uId);
        for (Long cId : createdCinemaIds) jdbcTemplate.update("DELETE FROM cinemas WHERE cinema_id = ?", cId);
        SecurityContextHolder.clearContext();
    }

    @Test
    void section10_singleCompletedRefundDoesNotCountItselfAsPreviouslyRefunded() throws Exception {
        BookingWithTickets bt = createPaidBooking(39_000L, 1);
        Long rrId = submitPublicRefund(bt.booking.getBookingCode(), List.of(bt.tickets.get(0).getTicketId()));
        RefundRequest rr = refundRequestRepository.findById(rrId).orElseThrow();
        rr.setApprovedCashTotal(BigDecimal.valueOf(39_000).setScale(2, RoundingMode.HALF_UP));
        rr.setRequestStatus("COMPLETED");
        rr.setPayoutStatus("SUCCEEDED");
        rr = refundRequestRepository.save(rr);

        PayOsPayoutTransaction tx = new PayOsPayoutTransaction();
        tx.setRefundRequest(rr);
        tx.setAttemptCount(1);
        tx.setReferenceId("RF-" + rr.getId() + "-A1");
        tx.setIdempotencyKey("IDEMP-" + UUID.randomUUID());
        tx.setAmount(39_000L);
        tx.setDescription("BOX Cinema refund payout test");
        tx.setToBin("970415");
        tx.setToAccountNumberMasked("****6789");
        tx.setToAccountHolderName("TEST CUSTOMER");
        tx.setStatus("SUCCEEDED");
        tx.setApprovalState("SUCCEEDED");
        tx.setTransactionState("SUCCEEDED");
        tx.setPayosPayoutId("batch_test_39k");
        tx.setSucceededAt(LocalDateTime.now());
        payoutRepository.save(tx);

        // Verify direct service summary and DTO output
        long committedExcludingSelf = payoutEligibilityService.computeCommittedOrApprovedAmountExcluding(bt.booking.getBookingId(), rr.getId());
        assertEquals(0L, committedExcludingSelf, "Completed refund must NOT count itself in previouslyRefundedCashVnd");

        authenticateAs(ownedManager);
        RefundRequestDetailDto detail = refundService.getRefundDetailForStaffOrManager(rr.getId(), ownedManager.getUserId());
        assertEquals(39_000L, detail.getOriginalSettledAmountVnd());
        assertEquals(0L, detail.getPreviouslyRefundedCashVnd(), "First completed refund has 0 VND prior refunds");
        assertEquals(0L, detail.getActiveReservationsCashVnd());
        assertEquals(39_000L, detail.getRemainingRefundableBeforeCurrentVnd(), "Before this payout, 39,000 VND was available");
        assertEquals(0L, detail.getRemainingRefundableAfterCurrentVnd(), "After this 39,000 VND payout, remaining booking cap is 0 VND");
        assertEquals(0L, detail.getMaxRefundableCashVnd());
        assertEquals(39_000L, detail.getCurrentPayoutAmountVnd());
    }

    @Test
    void multiRefundBookingSeparatesSucceededFromPendingReservations() throws Exception {
        BookingWithTickets bt = createPaidBooking(120_000L, 3); // 3 tickets * 40,000 VND
        Long req1Id = submitPublicRefund(bt.booking.getBookingCode(), List.of(bt.tickets.get(0).getTicketId()));
        Long req2Id = submitPublicRefund(bt.booking.getBookingCode(), List.of(bt.tickets.get(1).getTicketId()));
        Long req3Id = submitPublicRefund(bt.booking.getBookingCode(), List.of(bt.tickets.get(2).getTicketId()));

        RefundRequest r1 = refundRequestRepository.findById(req1Id).orElseThrow();
        r1.setApprovedCashTotal(BigDecimal.valueOf(40_000).setScale(2, RoundingMode.HALF_UP));
        r1.setRequestStatus("COMPLETED");
        r1.setPayoutStatus("SUCCEEDED");
        r1 = refundRequestRepository.save(r1);
        PayOsPayoutTransaction tx1 = new PayOsPayoutTransaction();
        tx1.setRefundRequest(r1);
        tx1.setAttemptCount(1);
        tx1.setReferenceId("RF-" + r1.getId() + "-A1");
        tx1.setIdempotencyKey("IDEMP-" + UUID.randomUUID());
        tx1.setAmount(40_000L);
        tx1.setDescription("BOX Cinema refund payout test 1");
        tx1.setToBin("970415");
        tx1.setToAccountNumberMasked("****6789");
        tx1.setToAccountHolderName("TEST CUSTOMER");
        tx1.setStatus("SUCCEEDED");
        tx1.setSucceededAt(LocalDateTime.now());
        payoutRepository.save(tx1);

        RefundRequest r2 = refundRequestRepository.findById(req2Id).orElseThrow();
        r2.setApprovedCashTotal(BigDecimal.valueOf(40_000).setScale(2, RoundingMode.HALF_UP));
        r2.setRequestStatus("PAYOUT_PROCESSING");
        r2.setPayoutStatus("PROCESSING");
        r2 = refundRequestRepository.save(r2);
        PayOsPayoutTransaction tx2 = new PayOsPayoutTransaction();
        tx2.setRefundRequest(r2);
        tx2.setAttemptCount(1);
        tx2.setReferenceId("RF-" + r2.getId() + "-A1");
        tx2.setIdempotencyKey("IDEMP-" + UUID.randomUUID());
        tx2.setAmount(40_000L);
        tx2.setDescription("BOX Cinema refund payout test 2");
        tx2.setToBin("970415");
        tx2.setToAccountNumberMasked("****6789");
        tx2.setToAccountHolderName("TEST CUSTOMER");
        tx2.setStatus("PROCESSING");
        payoutRepository.save(tx2);

        authenticateAs(ownedManager);
        RefundRequestDetailDto d3 = refundService.getRefundDetailForStaffOrManager(req3Id, ownedManager.getUserId());
        assertEquals(120_000L, d3.getOriginalSettledAmountVnd());
        assertEquals(40_000L, d3.getPreviouslyRefundedCashVnd(), "Only r1 SUCCEEDED counts as previously refunded");
        assertEquals(40_000L, d3.getActiveReservationsCashVnd(), "Only r2 PROCESSING counts as active reservation");
        assertEquals(40_000L, d3.getRemainingRefundableBeforeCurrentVnd());
        assertEquals(40_000L, d3.getRemainingRefundableAfterCurrentVnd());
    }

    @Test
    void modalEndpointsAndDetailRoutesEnforceRbacAndCinemaIsolation() throws Exception {
        BookingWithTickets bt = createPaidBooking(39_000L, 1);
        Long rrId = submitPublicRefund(bt.booking.getBookingCode(), List.of(bt.tickets.get(0).getTicketId()));

        // Assigned Manager gets 200 on all modal context APIs & CSV export & detail page
        mockMvc.perform(get("/api/manager/refunds/" + rrId + "/customer-profile").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(customer.getEmail()));

        mockMvc.perform(get("/api/manager/refunds/" + rrId + "/booking-details").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingCode").value(bt.booking.getBookingCode()))
                .andExpect(jsonPath("$.tickets", hasSize(1)));

        mockMvc.perform(get("/api/manager/refunds/" + rrId + "/activity").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())));

        mockMvc.perform(get("/api/manager/refunds/export.csv").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RefundCode,BookingCode")));

        mockMvc.perform(get("/manager/refunds/" + rrId).with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(view().name("manager/refund-detail"));

        // Admin gets 200
        mockMvc.perform(get("/api/admin/refunds/" + rrId + "/customer-profile").with(authOf(admin)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/refunds/" + rrId).with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/refund-detail"));

        // Cross-cinema Manager gets 403
        mockMvc.perform(get("/api/manager/refunds/" + rrId + "/customer-profile").with(authOf(otherManager)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/manager/refunds/" + rrId + "/booking-details").with(authOf(otherManager)))
                .andExpect(status().isForbidden());

        // Customer gets 403 on operator endpoints
        mockMvc.perform(get("/api/manager/refunds/" + rrId + "/customer-profile").with(authOf(customer)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/refunds/export.csv").with(authOf(customer)))
                .andExpect(status().isForbidden());
    }

    private User createUser(String email, String role, Long cinemaId) {
        User u = new User("Fin Test " + role, email, "09" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000), "hash", role);
        u.setCinemaId(cinemaId);
        u.setAccountStatus("ACTIVE");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    private RequestPostProcessor authOf(User user) {
        BoxCinemaUserDetails details = new BoxCinemaUserDetails(user);
        return SecurityMockMvcRequestPostProcessors.user(details);
    }

    private void authenticateAs(User user) {
        BoxCinemaUserDetails details = new BoxCinemaUserDetails(user);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                details, null, details.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private record BookingWithTickets(Booking booking, List<Ticket> tickets) {}

    private BookingWithTickets createPaidBooking(long totalAmountVnd, int seatCount) {
        long unitVnd = totalAmountVnd / Math.max(1, seatCount);
        LocalDateTime startAt = LocalDateTime.now().plusDays(2);
        Showtime st = new Showtime(movie, ownedRoom, startAt, startAt.plusHours(2), BigDecimal.valueOf(unitVnd));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());

        BigDecimal total = BigDecimal.valueOf(totalAmountVnd).setScale(2, RoundingMode.HALF_UP);
        BigDecimal unit = BigDecimal.valueOf(unitVnd).setScale(2, RoundingMode.HALF_UP);
        Booking b = new Booking();
        b.setBookingCode("BOX-FIN-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
        b.setShowtime(st);
        b.setCinema(ownedCinema);
        b.setUser(customer);
        b.setOrderType("TICKET_ONLY");
        b.setGuestName(customer.getFullName());
        b.setGuestEmail(customer.getEmail());
        b.setGuestPhone("0901234567");
        b.setTicketSubtotal(total);
        b.setFoodSubtotal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setSubtotal(total);
        b.setDiscountAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setServiceFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setTotalAmount(total);
        b.setBookingStatus("CONFIRMED");
        b.setConfirmedAt(LocalDateTime.now(RefundAppealService.VN_ZONE));
        b = bookingRepository.save(b);
        createdBookingIds.add(b.getBookingId());

        List<Ticket> tickets = new ArrayList<>();
        for (int i = 0; i < seatCount; i++) {
            BookingSeat bs = bookingSeatRepository.save(new BookingSeat(b, (long) (i + 1), unit, "A" + (i + 1), "BOOKED"));
            Ticket t = new Ticket();
            t.setBooking(b);
            t.setBookingSeatId(bs.getBookingSeatId());
            t.setShowtimeId(st.getShowtimeId());
            t.setTicketCode("TCK-FIN-" + UUID.randomUUID().toString().substring(0, 8));
            t.setQrTokenHash(CryptoUtils.sha256(t.getTicketCode()));
            t.setPrice(unit);
            t.setGrossPrice(unit);
            t.setDiscountAllocated(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            t.setNetPaidAmount(unit);
            t.setTicketStatus("VALID");
            tickets.add(ticketRepository.save(t));
        }

        Payment p = new Payment();
        p.setBooking(b);
        p.setOrderCode(Math.abs(UUID.randomUUID().getMostSignificantBits()) % 8_000_000_000L + 100_000L);
        p.setIdempotencyKey("IDEMP-FIN-" + UUID.randomUUID());
        p.setPaymentProvider("PAYOS");
        p.setPaymentMethod("PAYOS_VIETQR");
        p.setProviderTransactionId("TXFIN_" + UUID.randomUUID().toString().substring(0, 8));
        p.setPaymentLinkId("plink_" + UUID.randomUUID().toString().substring(0, 8));
        p.setAmount(total);
        p.setCurrency("VND");
        p.setPaymentStatus("PAID");
        p.setPaidAt(LocalDateTime.now(RefundAppealService.VN_ZONE).minusMinutes(10));
        paymentRepository.save(p);

        return new BookingWithTickets(b, tickets);
    }

    private Long submitPublicRefund(String bookingCode, List<Long> ticketIds) throws Exception {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Long tid : ticketIds) {
            items.add(Map.of("itemKind", "TICKET", "targetId", tid, "quantity", 1));
        }
        MvcResult res = mockMvc.perform(post("/api/refunds/public").with(csrf()).with(authOf(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderCode", bookingCode,
                                "purchaseEmail", customer.getEmail(),
                                "reasonCategory", "CINEMA_INCIDENT",
                                "description", "Financial audit test case",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "FIN TEST CUSTOMER",
                                "items", items
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("id").asLong();
    }
}
