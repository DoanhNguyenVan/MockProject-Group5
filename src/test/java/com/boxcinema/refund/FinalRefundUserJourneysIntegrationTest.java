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
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end verification of Final Refund UI, Navigation & Button Behavior Specification:
 * Journeys A–F + Customer Withdraw + Customer Appeal Detail + Manager 7 overview counters +
 * Admin 9 KPIs + Admin Replacement Queue + Explicit Admin Takeover + itemCategory & hasIncident filters.
 *
 * Uses mocked PayOS transport exclusively (ZERO real PayOS calls).
 */
@SpringBootTest
@AutoConfigureMockMvc
class FinalRefundUserJourneysIntegrationTest {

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
    @Autowired private IncidentReportRepository incidentRepository;
    @Autowired private RefundRequestRepository refundRequestRepository;
    @Autowired private RefundRequestItemRepository refundRequestItemRepository;
    @Autowired private UserNotificationRepository notificationRepository;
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
    private User customer2;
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
    private final List<Long> createdIncidentIds = new ArrayList<>();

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

        ownedCinema = createCinema("BOX Spec Owned " + tag, "Ha Noi");
        ownedRoom = createRoom(ownedCinema, "SPEC-R1-" + tag);

        otherCinema = createCinema("BOX Spec Other " + tag, "Ho Chi Minh");
        otherRoom = createRoom(otherCinema, "SPEC-R2-" + tag);

        managerlessCinema = createCinema("BOX Spec Mgl " + tag, "Da Nang");
        managerlessRoom = createRoom(managerlessCinema, "SPEC-R3-" + tag);

        customer1 = createUser("spec_c1_" + tag + "@box.test", "CUSTOMER", null);
        customer2 = createUser("spec_c2_" + tag + "@box.test", "CUSTOMER", null);
        ownedManager = createUser("spec_m1_" + tag + "@box.test", "MANAGER", ownedCinema.getCinemaId());
        otherManager = createUser("spec_m2_" + tag + "@box.test", "MANAGER", otherCinema.getCinemaId());
        admin1 = createUser("spec_adm_" + tag + "@box.test", "ADMIN", null);
    }

    @AfterEach
    void tearDown() {
        payOsPayoutService.setCustomTransportExecutor(null);
        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(false);
        ReflectionTestUtils.setField(payOsPayoutService, "mode", origMode);
        ReflectionTestUtils.setField(payOsPayoutService, "checksumKey", origChecksumKey);
        ReflectionTestUtils.setField(payOsPayoutService, "enforceAdminGateWithCustomTransport", origAdminGate);

        for (Long incId : createdIncidentIds) {
            jdbcTemplate.update("DELETE FROM incident_reports WHERE id = ?", incId);
        }
        for (Long bid : createdBookingIds) {
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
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
        createdIncidentIds.clear();
        createdBookingIds.clear();
        createdShowtimeIds.clear();
        createdRoomIds.clear();
        createdCinemaIds.clear();
        createdUserIds.clear();
    }

    @Test
    void journeyA_and_E_ManagerVerifiesApprovesWithoutAutoPayoutThenExecutesPayoutAndEmitsCustomerNotification() throws Exception {
        SubmittedReq req = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 240_000L);

        // Manager overview returns exact 7 counters
        mockMvc.perform(get("/api/manager/refunds/overview").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newRequests").isNumber())
                .andExpect(jsonPath("$.underVerification").isNumber())
                .andExpect(jsonPath("$.waitingCustomerInfo").isNumber())
                .andExpect(jsonPath("$.approvedPendingPayout").isNumber())
                .andExpect(jsonPath("$.payoutProcessing").isNumber())
                .andExpect(jsonPath("$.newAppeals").isNumber())
                .andExpect(jsonPath("$.completedRefunds").isNumber());

        // Customer detail includes enriched movie/room/seat fields & withdrawable=true before approval
        mockMvc.perform(get("/api/refunds/public/my-refunds/" + req.requestCode()).with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movieTitle").value(movie.getTitle()))
                .andExpect(jsonPath("$.roomName").value(ownedRoom.getRoomName()))
                .andExpect(jsonPath("$.seatLabels[0]").value("A1"))
                .andExpect(jsonPath("$.withdrawable").value(true));

        // Journey E: Cross-cinema Manager blocked & Admin blocked on Manager-owned Cinema
        mockMvc.perform(get("/api/manager/refunds/" + req.id()).with(authOf(otherManager)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/refunds/" + req.id() + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_VERIFICATION\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));

        // Journey A Step 1 & 2: Start Verification -> Mark Verified -> Approve Business (ZERO PayOS calls)
        AtomicInteger postCount = new AtomicInteger(0);
        installSignedMockTransport(240_000L, "0123456789", 5_000_000L, postCount);

        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_VERIFICATION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("UNDER_VERIFICATION"));

        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"MARK_VERIFIED\",\"note\":\"Verified showtime & ticket\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("VERIFIED"));

        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Phê duyệt hoàn tiền vé",
                                "itemDecisions", List.of(Map.of("itemId", req.itemId(), "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("AWAITING_PAYOUT_APPROVAL"))
                .andExpect(jsonPath("$.withdrawable").value(false));
        assertEquals(0, postCount.get(), "Business approval MUST NOT automatically trigger PayOS payout");

        // Journey A Step 3: Manager executes PayOS payout -> SUCCEEDED + Customer payout notification
        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/payout/approve").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Manager confirmed 11 payout fields\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"));
        assertEquals(1, postCount.get());

        List<UserNotification> custNotifs = notificationRepository.findAll().stream()
                .filter(n -> customer1.getUserId().equals(n.getUserId()) && req.id().equals(n.getRefundRequestId()))
                .toList();
        assertTrue(custNotifs.stream().anyMatch(n -> "REFUND_PAYOUT_SUCCEEDED".equals(n.getEventType())),
                "PayOS SUCCEEDED payout must persist a REFUND_PAYOUT_SUCCEEDED notification for Customer");
    }

    @Test
    void journeyB_MoreInfoLoopAndCustomerResponseResumesVerification() throws Exception {
        SubmittedReq req = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 120_000L);

        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"REQUEST_MORE_INFO\",\"note\":\"Vui lòng cung cấp ảnh biên lai chuyển khoản.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("MORE_INFO_REQUIRED"));

        mockMvc.perform(post("/api/refunds/public/" + req.requestCode() + "/respond").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "purchaseEmail", customer1.getEmail(),
                                "message", "Tôi đã bổ sung thông tin biên lai."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.workflowStatus").value("REQUESTED"));

        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_VERIFICATION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("UNDER_VERIFICATION"));
    }

    @Test
    void journeyC_RejectionHidesInternalNote_CustomerViewsAppealDetail_AndAppealReopensWithoutAutoPayout() throws Exception {
        SubmittedReq req = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 180_000L);

        mockMvc.perform(post("/api/manager/refunds/" + req.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "MARK_INELIGIBLE",
                                "note", "Vé đã check-in trước suất chiếu.",
                                "internalNote", "SECRET_STAFF_NOTE_DO_NOT_LEAK"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("INELIGIBLE"))
                .andExpect(jsonPath("$.workflowStatus").value("REJECTED"));

        // Customer detail hides internalNote and enables appeal
        mockMvc.perform(get("/api/refunds/public/my-refunds/" + req.requestCode()).with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decisionNote").value("Vé đã check-in trước suất chiếu."))
                .andExpect(jsonPath("$.internalNote").doesNotExist())
                .andExpect(jsonPath("$.appealEligible").value(true));

        // Submit Appeal -> fetch Appeal Detail page & API (internalNote never exposed; customer2 blocked 403)
        MvcResult appealRes = mockMvc.perform(post("/api/refunds/public/" + req.requestCode() + "/appeals").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealReason\":\"Lỗi thiết bị quét QR tại rạp khiến hệ thống ghi nhầm.\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String appealCode = objectMapper.readTree(appealRes.getResponse().getContentAsString()).path("appealCode").asText();
        Long appealId = objectMapper.readTree(appealRes.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(get("/my-refunds/appeals/" + appealCode).with(authOf(customer1)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/refunds/public/my-appeals/" + appealCode).with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appealCode").value(appealCode))
                .andExpect(jsonPath("$.refundRequestCode").value(req.requestCode()))
                .andExpect(jsonPath("$.originalRejectionReason").value("Vé đã check-in trước suất chiếu."))
                .andExpect(jsonPath("$.internalNote").doesNotExist());

        mockMvc.perform(get("/api/refunds/public/my-appeals/" + appealCode).with(authOf(customer2)))
                .andExpect(status().isForbidden());

        // Manager accepts Appeal -> reopens to UNDER_REVIEW with ZERO payouts
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appealId + "/decide").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPEAL_ACCEPTED\",\"decisionNote\":\"Chấp nhận mở lại xem xét camera cửa rạp.\",\"internalNote\":\"PRIVATE_APPEAL_NOTE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPEAL_ACCEPTED"))
                .andExpect(jsonPath("$.refundWorkflowStatus").value("UNDER_REVIEW"));
    }

    @Test
    void journeyD_CustomerWithdrawsBeforeApprovalButBlockedAfterApproval() throws Exception {
        SubmittedReq eligibleReq = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 95_000L);

        mockMvc.perform(post("/api/refunds/public/my-refunds/" + eligibleReq.requestCode() + "/withdraw").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Khách đổi ý vẫn đi xem phim\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.payoutStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.withdrawable").value(false));

        // After business approval -> withdrawal MUST be blocked 409 REFUND_WITHDRAW_NOT_ALLOWED
        SubmittedReq approvedReq = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 110_000L);
        mockMvc.perform(post("/api/manager/refunds/" + approvedReq.id() + "/review").with(csrf()).with(authOf(ownedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Approve before withdraw check",
                                "itemDecisions", List.of(Map.of("itemId", approvedReq.itemId(), "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/refunds/public/my-refunds/" + approvedReq.requestCode() + "/withdraw").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Too late\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("REFUND_WITHDRAW_NOT_ALLOWED"));
    }

    @Test
    void journeyF_AdminReplacementQueue_ExplicitTakeover_HandoffBack_Overview9KPIs_AndFilters() throws Exception {
        SubmittedReq mglReq = createSubmittedRefundRequest(customer1, managerlessCinema, managerlessRoom, 320_000L);
        SubmittedReq incReq = createSubmittedRefundRequest(customer1, ownedCinema, ownedRoom, 150_000L);

        // Link a VERIFIED incident to incReq's booking to test hasIncident=true/false & itemCategory=TICKET filters
        Booking incBooking = bookingRepository.findById(incReq.bookingId()).orElseThrow();
        IncidentReport ir = new IncidentReport();
        ir.setIncidentCode("INC-SPEC-" + System.nanoTime());
        ir.setCinema(ownedCinema);
        ir.setBooking(incBooking);
        ir.setIncidentGroup("CINEMA_INCIDENT");
        ir.setIncidentType("PROJECTOR_FAILURE");
        ir.setSeverity("HIGH");
        ir.setTitle("Projector lamp down");
        ir.setDescription("Test incident filter");
        ir.setStatus("VERIFIED");
        ir.setReportedByStaff(ownedManager);
        ir.setManagerVerifiedBy(ownedManager);
        ir = incidentRepository.save(ir);
        createdIncidentIds.add(ir.getId());

        mockMvc.perform(get("/api/manager/refunds?itemCategory=TICKET&hasIncident=true").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(incReq.id().intValue())));

        mockMvc.perform(get("/api/manager/refunds?hasIncident=false").with(authOf(ownedManager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem(incReq.id().intValue()))));

        // Admin Overview 9 KPIs & Replacement Queue
        mockMvc.perform(get("/api/admin/refunds/overview").with(authOf(admin1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").isNumber())
                .andExpect(jsonPath("$.totalRequestedAmountVnd").isNumber())
                .andExpect(jsonPath("$.totalApprovedAmountVnd").isNumber())
                .andExpect(jsonPath("$.pendingPayoutAmountVnd").isNumber())
                .andExpect(jsonPath("$.processingPayoutCount").isNumber())
                .andExpect(jsonPath("$.completedRefundCount").isNumber())
                .andExpect(jsonPath("$.failedOrUnknownPayoutCount").isNumber())
                .andExpect(jsonPath("$.newAppealCount").isNumber())
                .andExpect(jsonPath("$.cinemasWithoutActiveManagerCount", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.cinemaReports").isArray());

        mockMvc.perform(get("/api/admin/refunds/replacement-queue").with(authOf(admin1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(mglReq.id().intValue())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(incReq.id().intValue()))));

        // Admin blocked 409 ADMIN_TAKEOVER_REQUIRED before explicit takeover; empty reason rejected 400
        mockMvc.perform(post("/api/admin/refunds/" + mglReq.id() + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_VERIFICATION\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_TAKEOVER_REQUIRED"));

        mockMvc.perform(post("/api/admin/refunds/" + mglReq.id() + "/take-over").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"ok\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("TAKEOVER_REASON_REQUIRED"));

        // Explicit Takeover confirmed -> Admin operates replacement workflow
        mockMvc.perform(post("/api/admin/refunds/" + mglReq.id() + "/take-over").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Rạp chưa có Quản lý hoạt động — Admin tiếp quản xử lý\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.takeover.active").value(true))
                .andExpect(jsonPath("$.detail.adminTakeoverActive").value(true));

        mockMvc.perform(post("/api/admin/refunds/" + mglReq.id() + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_VERIFICATION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("UNDER_VERIFICATION"));

        // Re-assigning an active Manager hands future operational ownership back to Manager
        createUser("spec_new_mgr_" + System.nanoTime() + "@box.test", "MANAGER", managerlessCinema.getCinemaId());

        mockMvc.perform(post("/api/admin/refunds/" + mglReq.id() + "/review").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"MARK_VERIFIED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));

        List<RefundAuditLog> takeoverLogs = auditLogRepository.findByEntityTypeAndCinemaIdAndEventTypeOrderByCreatedAtDesc(
                CinemaRefundAuthorityService.ENTITY_OPERATIONAL_TAKEOVER,
                managerlessCinema.getCinemaId(),
                CinemaRefundAuthorityService.EVENT_ADMIN_TAKEOVER_CONFIRMED);
        assertFalse(takeoverLogs.isEmpty(), "Historical Admin takeover audit log MUST be preserved after Manager assignment");
    }

    // ------------------------------------------------------------------ Helpers

    private record SubmittedReq(Long id, String requestCode, Long bookingId, Long itemId) {}

    private void installSignedMockTransport(long expectedAmountVnd,
                                            String toAccount,
                                            long walletBalanceVnd,
                                            AtomicInteger postCounter) {
        payOsPayoutService.setCustomTransportExecutor(new PayOsPayoutService.TransportExecutor() {
            @Override
            public PayOsPayoutService.HttpOutcome postPayout(String url, org.springframework.http.HttpHeaders headers, Map<String, Object> bodyMap) {
                postCounter.incrementAndGet();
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
                return getBalance(url, headers);
            }

            @Override
            public PayOsPayoutService.HttpOutcome getBalance(String url, org.springframework.http.HttpHeaders headers) {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("accountNumber", "0999888777");
                data.put("accountName", "BOX CINEMA PAYOUT");
                data.put("currency", "VND");
                data.put("balance", String.valueOf(walletBalanceVnd));
                return signedResponse(data);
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
        User u = new User("SPEC " + role, email,
                "09" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000), "hash", role);
        u.setCinemaId(cinemaId);
        u.setAccountStatus("ACTIVE");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    private SubmittedReq createSubmittedRefundRequest(User owner, Cinema cinema, Room room, long amountVnd) throws Exception {
        LocalDateTime startAt = LocalDateTime.now().plusDays(2);
        Showtime st = new Showtime(movie, room, startAt, startAt.plusHours(2), BigDecimal.valueOf(amountVnd));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());

        BigDecimal amt = BigDecimal.valueOf(amountVnd).setScale(2, RoundingMode.HALF_UP);
        Booking b = new Booking();
        b.setBookingCode("BOX-SPEC-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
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
        t.setTicketCode("TCK-SPEC-" + UUID.randomUUID().toString().substring(0, 8));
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
        p.setIdempotencyKey("IDEMP-SPEC-" + UUID.randomUUID());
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
                                "description", "Final spec journey test",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "TEST CUSTOMER",
                                "items", List.of(Map.of("itemKind", "TICKET", "targetId", t.getTicketId(), "quantity", 1))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        var root = objectMapper.readTree(res.getResponse().getContentAsString());
        Long id = root.path("id").asLong();
        String reqCode = root.path("requestCode").asText();
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(id).get(0).getId();
        return new SubmittedReq(id, reqCode, b.getBookingId(), itemId);
    }
}
