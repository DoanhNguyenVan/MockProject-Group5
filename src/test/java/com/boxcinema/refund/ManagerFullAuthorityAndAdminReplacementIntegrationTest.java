package com.boxcinema.refund;

import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.common.util.CryptoUtils;
import com.boxcinema.common.util.PayOsPayoutSignatureUtil;
import com.boxcinema.refund.service.CinemaRefundAuthorityService;
import com.boxcinema.refund.service.PayOsPayoutService;
import com.boxcinema.refund.service.RefundAppealService;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive integration test suite proving the Final Business Rule Update:
 * 1. Assigned Manager has full operational & PayOS payout authority per assigned Cinema.
 * 2. The 4 former internal limits (500k / 2M / 5M / 10M) no longer block Manager approvals or payouts.
 * 3. Cross-cinema Manager access is strictly blocked (403 CROSS_CINEMA_OPERATION_FORBIDDEN).
 * 4. Admin acts ONLY as Replacement Operator when a Cinema has NO active assigned Manager, with durable
 *    ADMIN_REPLACEMENT_OPERATOR_ACTION audit logs; Admin is blocked (403 MANAGER_OWNS_CINEMA_OPERATIONS) when an
 *    active Manager is assigned.
 * 5. Real financial safeguards (settled payment cap, source wallet balance, duplicate locks, UNKNOWN reconciliation)
 *    remain strictly enforced.
 *
 * Uses mocked customTransportExecutor exclusively: ZERO real PayOS payout calls.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ManagerFullAuthorityAndAdminReplacementIntegrationTest {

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
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private RefundRequestRepository refundRequestRepository;
    @Autowired private RefundRequestItemRepository refundRequestItemRepository;
    @Autowired private PayOsPayoutTransactionRepository payoutRepository;
    @Autowired private RefundAuditLogRepository auditLogRepository;
    @Autowired private PayOsPayoutService payOsPayoutService;
    @Autowired private RefundRateLimitService refundRateLimitService;

    @MockBean private JavaMailSender mailSender;

    private Cinema ownedCinema;
    private Cinema otherCinema;
    private Cinema managerlessCinema;
    private Room ownedRoom;
    private Room otherRoom;
    private Room managerlessRoom;
    private Movie movie;

    private User customer1;
    private User ownedManager;
    private User otherManager;
    private User admin1;

    private Object origMode;
    private Object origChecksumKey;
    private Object origAdminGate;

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

        ownedCinema = createCinema("BOX Owned Test " + tag, "Ha Noi");
        ownedRoom = createRoom(ownedCinema, "R-OWN-" + tag);

        otherCinema = createCinema("BOX Other Test " + tag, "Ho Chi Minh");
        otherRoom = createRoom(otherCinema, "R-OTH-" + tag);

        managerlessCinema = createCinema("BOX Managerless Test " + tag, "Da Nang");
        managerlessRoom = createRoom(managerlessCinema, "R-MGL-" + tag);

        customer1 = createUser("mfa_cust_" + tag + "@box.test", "CUSTOMER", null);
        ownedManager = createUser("mfa_mgr1_" + tag + "@box.test", "MANAGER", ownedCinema.getCinemaId());
        otherManager = createUser("mfa_mgr2_" + tag + "@box.test", "MANAGER", otherCinema.getCinemaId());
        admin1 = createUser("mfa_adm_" + tag + "@box.test", "ADMIN", null);
    }

    @AfterEach
    void tearDown() {
        payOsPayoutService.setCustomTransportExecutor(null);
        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(false);
        ReflectionTestUtils.setField(payOsPayoutService, "mode", origMode);
        ReflectionTestUtils.setField(payOsPayoutService, "checksumKey", origChecksumKey);
        ReflectionTestUtils.setField(payOsPayoutService, "enforceAdminGateWithCustomTransport", origAdminGate);

        for (Long bid : createdBookingIds) {
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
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
            jdbcTemplate.update("DELETE FROM tickets WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM booking_seats WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM payments WHERE booking_id = ?", bid);
            jdbcTemplate.update("DELETE FROM bookings WHERE booking_id = ?", bid);
        }
        for (Long cinId : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE cinema_id = ?", cinId);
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
            jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE actor_user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM user_notifications WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", uid);
        }
        createdBookingIds.clear();
        createdShowtimeIds.clear();
        createdRoomIds.clear();
        createdCinemaIds.clear();
        createdUserIds.clear();
    }

    @Test
    void criterion1_2_3_8_9_ManagerFullAuthorityAboveAll4OldLimits_PayoutExecution_CrossCinemaBlock_DuplicateLock_AndUnknownReconcile() throws Exception {
        // Refund of 12,000,000 VND exceeds ALL 4 old thresholds (500k per-req, 2M mgr/day, 5M cinema/day, 10M incident)!
        long bigAmountVnd = 12_000_000L;
        Long rrId = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, bigAmountVnd);
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();

        // Criterion 3: Cross-cinema Manager is strictly blocked (403 CROSS_CINEMA_OPERATION_FORBIDDEN)
        mockMvc.perform(get("/api/manager/refunds/" + rrId).with(authOf(otherManager)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(otherManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Cross cinema",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CROSS_CINEMA_OPERATION_FORBIDDEN"));

        // Criterion 1: Owned Manager approves 12,000,000 VND without any 500k/2M/5M/10M limit error or Admin escalation
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Duyệt toàn bộ 12,000,000 VND theo thẩm quyền Quản lý rạp",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("AWAITING_PAYOUT_APPROVAL"))
                .andExpect(jsonPath("$.approvedCashTotal").value(bigAmountVnd));

        // Simulate timeout on initial POST -> UNKNOWN_OUTCOME, then safe reconcile on ORIGINAL referenceId -> SUCCEEDED
        AtomicBoolean simulateTimeout = new AtomicBoolean(true);
        AtomicInteger postCount = new AtomicInteger(0);
        installSignedMockTransport(bigAmountVnd, "0123456789", 50_000_000L, simulateTimeout, postCount);

        // Criterion 2 & 9: Owned Manager executes payout without Admin approval; timeout enters UNKNOWN/PROCESSING
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/payout/approve").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Manager executes PayOS payout\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("PROCESSING"))
                .andExpect(jsonPath("$.workflowStatus").value("UNKNOWN"));

        assertEquals(1, postCount.get());
        List<PayOsPayoutTransaction> txsAfterTimeout = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrId);
        assertEquals(1, txsAfterTimeout.size());
        PayOsPayoutTransaction unknownTx = txsAfterTimeout.get(0);
        String originalRef = unknownTx.getReferenceId();
        assertEquals("UNKNOWN_OUTCOME", unknownTx.getTransactionState());

        // Cross-cinema Manager cannot view or reconcile ownedCinema's payout tx
        mockMvc.perform(get("/api/manager/payouts/" + unknownTx.getId()).with(authOf(otherManager)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CROSS_CINEMA_OPERATION_FORBIDDEN"));
        mockMvc.perform(post("/api/manager/payouts/" + unknownTx.getId() + "/reconcile").with(csrf()).with(authOf(otherManager)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CROSS_CINEMA_OPERATION_FORBIDDEN"));

        // Owned Manager reconciles UNKNOWN transaction on the SAME original reference -> SUCCEEDED without creating a 2nd tx!
        simulateTimeout.set(false);
        mockMvc.perform(post("/api/manager/payouts/" + unknownTx.getId() + "/reconcile").with(csrf()).with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.referenceId").value(originalRef));

        assertEquals(1, postCount.get(), "Reconciliation MUST NOT dispatch a duplicate POST /v1/payouts");
        assertEquals(1, payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrId).size(),
                "Exactly 1 payout transaction must exist");

        // Criterion 8: Duplicate payout retry/approve cannot create a second payout transaction
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/retry-payout").with(csrf()).with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"));
        assertEquals(1, postCount.get());
        assertEquals(1, payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrId).size());

        // Owned Manager sees payout in cinema-scoped /api/manager/payouts; otherManager sees 0 of ownedCinema's payouts
        mockMvc.perform(get("/api/manager/payouts?search=" + originalRef).with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].referenceId").value(originalRef));
        mockMvc.perform(get("/api/manager/payouts?search=" + originalRef).with(authOf(otherManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void criterion4_5_6_AdminBlockedWhenActiveManagerAssigned_ReplacementOperatorOnlyWhenNoActiveManager_AndDynamicReevaluation() throws Exception {
        // 1. Owned cinema has active ownedManager -> Admin can MONITOR, CANNOT approve/appeal/payout (403 MANAGER_OWNS_CINEMA_OPERATIONS)
        Long ownedRrId = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 800_000L);
        Long ownedItemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(ownedRrId).get(0).getId();

        mockMvc.perform(get("/api/admin/refunds/cinema-authority-overview").with(authOf(admin1)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/refunds/" + ownedRrId).with(authOf(admin1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/refunds/" + ownedRrId + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Admin attempt on managed cinema",
                                "itemDecisions", List.of(Map.of("itemId", ownedItemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));

        // Owned Manager approves Step 1 -> Admin STILL blocked from Step 2 payout when active Manager is assigned
        mockMvc.perform(post("/api/manager/refunds/" + ownedRrId + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Manager approves",
                                "itemDecisions", List.of(Map.of("itemId", ownedItemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/refunds/" + ownedRrId + "/payout/approve").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Admin payout bypass attempt\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));
        assertTrue(payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(ownedRrId).isEmpty());

        // Dynamic re-evaluation: deactivate ownedManager -> Admin must confirm explicit Take Over BEFORE operating!
        ownedManager.setAccountStatus("INACTIVE");
        ownedManager = userRepository.save(ownedManager);
        installSignedMockTransport(800_000L, "0123456789", 20_000_000L, new AtomicBoolean(false), new AtomicInteger(0));

        mockMvc.perform(post("/api/admin/refunds/" + ownedRrId + "/payout/approve").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Attempt payout before takeover\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_TAKEOVER_REQUIRED"));

        mockMvc.perform(post("/api/admin/refunds/" + ownedRrId + "/take-over").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Quản lý tạm ngưng hoạt động — Admin xác nhận tiếp quản vận hành hoàn tiền\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.takeover.active").value(true));

        mockMvc.perform(post("/api/admin/refunds/" + ownedRrId + "/payout/approve").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Manager inactive - replacement payout\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"));

        // Re-activate ownedManager -> Admin blocked again on new operations while succeeded payout stays untouched!
        ownedManager.setAccountStatus("ACTIVE");
        ownedManager = userRepository.save(ownedManager);
        Long ownedAfterReactivateId = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 100_000L);
        Long itemAfterId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(ownedAfterReactivateId).get(0).getId();
        mockMvc.perform(post("/api/admin/refunds/" + ownedAfterReactivateId + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Should be blocked again",
                                "itemDecisions", List.of(Map.of("itemId", itemAfterId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));

        // 2. Cinema with NO active assigned Manager -> requires explicit Take Over before Admin performs lifecycle
        Long mglRrId = createSubmittedRefundRequest(customer1, managerlessCinema, managerlessRoom, 1_500_000L);
        Long mglItemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(mglRrId).get(0).getId();

        mockMvc.perform(post("/api/admin/refunds/" + mglRrId + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Attempt without takeover",
                                "itemDecisions", List.of(Map.of("itemId", mglItemId, "decision", "REJECTED", "approvedQuantity", 0, "reason", "Thiếu thông tin"))
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_TAKEOVER_REQUIRED"));

        mockMvc.perform(post("/api/admin/refunds/" + mglRrId + "/take-over").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Rạp chưa có Quản lý hoạt động — Admin tiếp quản xử lý thay thế\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.takeover.active").value(true));

        // Replacement Admin rejects -> Appeal submitted -> Replacement Admin accepts appeal -> approves refund -> executes PayOS payout
        mockMvc.perform(post("/api/admin/refunds/" + mglRrId + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Thiếu thông tin rạp ban đầu",
                                "itemDecisions", List.of(Map.of("itemId", mglItemId, "decision", "REJECTED", "approvedQuantity", 0, "reason", "Thiếu thông tin"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("REJECTED"));

        MvcResult appealRes = mockMvc.perform(post("/api/refunds/public/" + mglRrId + "/appeals").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealReason\":\"Đã bổ sung chứng từ hợp lệ\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long mglAppealId = objectMapper.readTree(appealRes.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(post("/api/admin/refunds/appeals/" + mglAppealId + "/decide").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"decisionNote\":\"Mở lại xem xét theo thẩm quyền thay thế\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPEAL_ACCEPTED"))
                .andExpect(jsonPath("$.refundWorkflowStatus").value("UNDER_REVIEW"));

        mockMvc.perform(post("/api/admin/refunds/" + mglRrId + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Admin replacement approves business refund",
                                "itemDecisions", List.of(Map.of("itemId", mglItemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("AWAITING_PAYOUT_APPROVAL"));

        installSignedMockTransport(1_500_000L, "0123456789", 20_000_000L, new AtomicBoolean(false), new AtomicInteger(0));
        mockMvc.perform(post("/api/admin/refunds/" + mglRrId + "/payout/approve").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Admin replacement executes PayOS payout\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"));

        // Criterion 5: Durable ADMIN_REPLACEMENT_OPERATOR_ACTION audit logs recorded for review, appeal decision, and payout
        List<RefundAuditLog> replacementAudits = auditLogRepository.findByRefundRequestIdOrderByCreatedAtDesc(mglRrId).stream()
                .filter(a -> CinemaRefundAuthorityService.EVENT_ADMIN_REPLACEMENT_OPERATOR_ACTION.equals(a.getEventType()))
                .toList();
        assertTrue(replacementAudits.size() >= 3,
                "Expected ADMIN_REPLACEMENT_OPERATOR_ACTION audit logs for review, appeal, and payout; found " + replacementAudits.size());
        assertTrue(replacementAudits.stream().allMatch(a ->
                admin1.getUserId().equals(a.getActorUserId())
                        && managerlessCinema.getCinemaId().equals(a.getCinemaId())
                        && a.getDetailsJson() != null
                        && a.getDetailsJson().contains(CinemaRefundAuthorityService.REASON_NO_ACTIVE_ASSIGNED_MANAGER)));
    }

    @Test
    void criterion7_SettledPaymentCapAndInsufficientSourceWalletBalanceStillBlockPayouts() throws Exception {
        // Part A: Insufficient PayOS source wallet balance -> 409 INSUFFICIENT_PAYOUT_BALANCE, ZERO payout tx created
        long reqAmt = 200_000L;
        Long rrId = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, reqAmt);
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Approve for balance check test",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk());

        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(true);
        AtomicInteger postCount = new AtomicInteger(0);
        installSignedMockTransport(reqAmt, "0123456789", 50_000L, new AtomicBoolean(false), postCount);

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/payout/approve").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Attempt payout with insufficient balance\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INSUFFICIENT_PAYOUT_BALANCE"));

        assertEquals(0, postCount.get(), "Insufficient wallet balance must block before POST /v1/payouts");
        assertTrue(payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrId).isEmpty(),
                "Zero payout transactions must be created when wallet balance is insufficient");

        // Part B: Settled payment cap exceeded -> blocked (PAYOUT_CAP_EXCEEDED / PAYOUT_INELIGIBLE), ZERO payout tx created
        Long rrCapId = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 150_000L);
        RefundRequest rrCap = refundRequestRepository.findById(rrCapId).orElseThrow();
        rrCap.setApprovedCashTotal(BigDecimal.valueOf(300_000L).setScale(2, RoundingMode.HALF_UP));
        rrCap.setRequestStatus("AWAITING_PAYOUT_APPROVAL");
        rrCap.setPayoutStatus("AWAITING_APPROVAL");
        rrCap.setReviewedBy(ownedManager);
        rrCap.setReviewedAt(LocalDateTime.now());
        RefundRequestItem capItem = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrCapId).get(0);
        capItem.setItemStatus("APPROVED");
        capItem.setApprovedQuantity(1);
        capItem.setApprovedCashAmount(BigDecimal.valueOf(300_000L).setScale(2, RoundingMode.HALF_UP));
        refundRequestItemRepository.save(capItem);
        refundRequestRepository.save(rrCap);

        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(false);
        mockMvc.perform(post("/api/manager/refunds/" + rrCapId + "/payout/approve").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Exceeding settled cap\"}"))
                .andExpect(status().isConflict());
        assertTrue(payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrCapId).isEmpty());
    }

    // ------------------------------------------------------------------ Helpers

    private void installSignedMockTransport(long expectedAmountVnd,
                                            String toAccount,
                                            long walletBalanceVnd,
                                            AtomicBoolean simulateTimeout,
                                            AtomicInteger postCounter) {
        AtomicLong balanceRef = new AtomicLong(walletBalanceVnd);
        payOsPayoutService.setCustomTransportExecutor(new PayOsPayoutService.TransportExecutor() {
            @Override
            public PayOsPayoutService.HttpOutcome postPayout(String url, org.springframework.http.HttpHeaders headers, Map<String, Object> bodyMap) {
                postCounter.incrementAndGet();
                if (simulateTimeout.get()) {
                    return new PayOsPayoutService.HttpOutcome(0, null, null, true, "Simulated network timeout");
                }
                return signedPayoutEnvelope(String.valueOf(bodyMap.get("referenceId")), expectedAmountVnd, toAccount);
            }

            @Override
            public PayOsPayoutService.HttpOutcome getPayout(String url, org.springframework.http.HttpHeaders headers) {
                if (url.contains("payouts-account/balance")) {
                    return getBalance(url, headers);
                }
                String ref = "";
                int idx = url.indexOf("referenceId=");
                if (idx >= 0) {
                    ref = url.substring(idx + "referenceId=".length());
                    int amp = ref.indexOf('&');
                    if (amp >= 0) ref = ref.substring(0, amp);
                } else {
                    int slash = url.lastIndexOf('/');
                    if (slash >= 0) ref = "RFD-MOCK-" + url.substring(slash + 1);
                }
                if (url.contains("referenceId=")) {
                    Map<String, Object> tx = new LinkedHashMap<>();
                    tx.put("id", "payos_txn_" + ref);
                    tx.put("referenceId", ref);
                    tx.put("amount", expectedAmountVnd);
                    tx.put("toBin", "970436");
                    tx.put("toAccountNumber", toAccount);
                    tx.put("state", "SUCCEEDED");
                    Map<String, Object> po = new LinkedHashMap<>();
                    po.put("id", "payos_po_" + ref);
                    po.put("referenceId", ref);
                    po.put("approvalState", "COMPLETED");
                    po.put("transactions", List.of(tx));
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("payouts", List.of(po));
                    return signedResponse(data);
                }
                return signedPayoutEnvelope(ref, expectedAmountVnd, toAccount);
            }

            @Override
            public PayOsPayoutService.HttpOutcome getBalance(String url, org.springframework.http.HttpHeaders headers) {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("accountNumber", "0999888777");
                data.put("accountName", "BOX CINEMA PAYOUT");
                data.put("currency", "VND");
                data.put("balance", String.valueOf(balanceRef.get()));
                return signedResponse(data);
            }
        });
    }

    private PayOsPayoutService.HttpOutcome signedPayoutEnvelope(String referenceId, long amountVnd, String toAccount) {
        Map<String, Object> tx = new LinkedHashMap<>();
        tx.put("id", "payos_txn_" + referenceId);
        tx.put("referenceId", referenceId);
        tx.put("amount", amountVnd);
        tx.put("toBin", "970436");
        tx.put("toAccountNumber", toAccount);
        tx.put("state", "SUCCEEDED");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", "payos_po_" + referenceId);
        data.put("referenceId", referenceId);
        data.put("approvalState", "COMPLETED");
        data.put("transactions", List.of(tx));
        return signedResponse(data);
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

    private RequestPostProcessor authOf(User u) {
        BoxCinemaUserDetails details = new BoxCinemaUserDetails(u);
        UserSummaryDto summary = new UserSummaryDto(u.getUserId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole());
        RequestPostProcessor userProc = SecurityMockMvcRequestPostProcessors.user(details);
        return request -> {
            Objects.requireNonNull(request.getSession(true)).setAttribute("currentUser", summary);
            return userProc.postProcessRequest(request);
        };
    }

    private Cinema createCinema(String name, String city) {
        Cinema c = cinemaRepository.save(new Cinema(name, "Test Addr", city, "0241234567", "c" + System.nanoTime() + "@box.test"));
        createdCinemaIds.add(c.getCinemaId());
        return c;
    }

    private Room createRoom(Cinema cinema, String name) {
        Room r = roomRepository.save(new Room(cinema, name, "2D"));
        createdRoomIds.add(r.getRoomId());
        return r;
    }

    private User createUser(String email, String role, Long cinemaId) {
        User u = new User("MFA " + role, email,
                "09" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000), "hash", role);
        u.setCinemaId(cinemaId);
        u.setAccountStatus("ACTIVE");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    private Long createSubmittedRefundRequest(User owner, Cinema cinema, Room room, long amountVnd) throws Exception {
        LocalDateTime startAt = LocalDateTime.now().plusDays(2);
        Showtime st = new Showtime(movie, room, startAt, startAt.plusHours(2), BigDecimal.valueOf(amountVnd));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());

        BigDecimal amt = BigDecimal.valueOf(amountVnd).setScale(2, RoundingMode.HALF_UP);
        Booking b = new Booking();
        b.setBookingCode("BOX-MFA-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
        b.setShowtime(st);
        b.setCinema(cinema);
        b.setUser(owner);
        b.setOrderType("TICKET_ONLY");
        b.setGuestName(owner.getFullName());
        b.setGuestEmail(owner.getEmail());
        b.setGuestPhone("0901234567");
        b.setTicketSubtotal(amt);
        b.setFoodSubtotal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setSubtotal(amt);
        b.setDiscountAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setServiceFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        b.setTotalAmount(amt);
        b.setBookingStatus("CONFIRMED");
        b.setConfirmedAt(LocalDateTime.now(RefundAppealService.VN_ZONE));
        b = bookingRepository.save(b);
        createdBookingIds.add(b.getBookingId());

        BookingSeat bs = bookingSeatRepository.save(new BookingSeat(b, 1L, amt, "A1", "BOOKED"));
        Ticket t = new Ticket();
        t.setBooking(b);
        t.setBookingSeatId(bs.getBookingSeatId());
        t.setShowtimeId(st.getShowtimeId());
        t.setTicketCode("TCK-MFA-" + UUID.randomUUID().toString().substring(0, 8));
        t.setQrTokenHash(CryptoUtils.sha256(t.getTicketCode()));
        t.setPrice(amt);
        t.setGrossPrice(amt);
        t.setDiscountAllocated(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        t.setNetPaidAmount(amt);
        t.setTicketStatus("VALID");
        t = ticketRepository.save(t);

        Payment p = new Payment();
        p.setBooking(b);
        p.setOrderCode(Math.abs(UUID.randomUUID().getMostSignificantBits()) % 8_000_000_000L + 100_000L);
        p.setIdempotencyKey("IDEMP-MFA-" + UUID.randomUUID());
        p.setPaymentProvider("PAYOS");
        p.setPaymentMethod("PAYOS_VIETQR");
        p.setProviderTransactionId("TXREF_" + UUID.randomUUID().toString().substring(0, 8));
        p.setPaymentLinkId("plink_" + UUID.randomUUID().toString().substring(0, 8));
        p.setAmount(amt);
        p.setCurrency("VND");
        p.setPaymentStatus("PAID");
        p.setPaidAt(LocalDateTime.now(RefundAppealService.VN_ZONE).minusMinutes(5));
        paymentRepository.save(p);

        MvcResult res = mockMvc.perform(post("/api/refunds/public").with(csrf()).with(authOf(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderCode", b.getBookingCode(),
                                "purchaseEmail", owner.getEmail(),
                                "reasonCategory", "CINEMA_INCIDENT",
                                "description", "Xin hoàn vé test full authority",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "TEST CUSTOMER",
                                "items", List.of(Map.of("itemKind", "TICKET", "targetId", t.getTicketId(), "quantity", 1))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("id").asLong();
    }
}
