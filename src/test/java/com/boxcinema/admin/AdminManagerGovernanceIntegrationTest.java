package com.boxcinema.admin;

import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.common.util.CryptoUtils;
import com.boxcinema.common.util.PayOsPayoutSignatureUtil;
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

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end integration verification of Stage 10: Admin Manager Governance,
 * Cinema Assignment, Handover, Replacement Operations, Monitoring & Anomaly Alerts.
 * Uses mocked PayOS transport exclusively (ZERO real PayOS calls).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminManagerGovernanceIntegrationTest {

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
    @Autowired private ManagerCinemaAssignmentRepository assignmentRepository;
    @Autowired private ManagerHandoverRepository handoverRepository;
    @Autowired private OperationalAnomalyAlertRepository alertRepository;
    @Autowired private PayOsPayoutService payOsPayoutService;
    @Autowired private RefundRateLimitService refundRateLimitService;

    @MockBean private JavaMailSender mailSender;

    private Cinema cinemaA;
    private Cinema cinemaB;
    private Cinema managerlessCinema;
    private Room roomA;
    private Room roomB;
    private Room roomManagerless;
    private Movie movie;

    private User customer;
    private User mgrB;
    private User admin;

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

        cinemaA = createCinema("GOV Cinema A " + tag, "Ha Noi");
        roomA = createRoom(cinemaA, "GOV-RA-" + tag);

        cinemaB = createCinema("GOV Cinema B " + tag, "Ho Chi Minh");
        roomB = createRoom(cinemaB, "GOV-RB-" + tag);

        managerlessCinema = createCinema("GOV Managerless " + tag, "Da Nang");
        roomManagerless = createRoom(managerlessCinema, "GOV-RM-" + tag);

        customer = createUser("gov_cust_" + tag + "@box.test", "CUSTOMER", null);
        mgrB = createUser("gov_mgrb_" + tag + "@box.test", "MANAGER", cinemaB.getCinemaId());
        admin = createUser("gov_adm_" + tag + "@box.test", "ADMIN", null);
    }

    @AfterEach
    void tearDown() {
        payOsPayoutService.setCustomTransportExecutor(null);
        payOsPayoutService.setEnforceBalanceCheckWithCustomTransport(false);
        ReflectionTestUtils.setField(payOsPayoutService, "mode", origMode);
        ReflectionTestUtils.setField(payOsPayoutService, "checksumKey", origChecksumKey);
        ReflectionTestUtils.setField(payOsPayoutService, "enforceAdminGateWithCustomTransport", origAdminGate);

        for (Long cid : createdCinemaIds) {
            jdbcTemplate.update("DELETE FROM operational_anomaly_alerts WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM manager_handovers WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM manager_cinema_assignments WHERE cinema_id = ?", cid);
            jdbcTemplate.update("DELETE FROM refund_audit_logs WHERE cinema_id = ?", cid);
        }
        for (Long uid : createdUserIds) {
            jdbcTemplate.update("DELETE FROM operational_anomaly_alerts WHERE manager_user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM manager_handovers WHERE outgoing_manager_id = ? OR incoming_manager_id = ? OR performed_by_admin_id = ? OR incoming_admin_id = ?", uid, uid, uid, uid);
            jdbcTemplate.update("DELETE FROM manager_cinema_assignments WHERE manager_user_id = ? OR assigned_by_admin_id = ?", uid, uid);
            jdbcTemplate.update("DELETE FROM user_notifications WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM email_outbox WHERE recipient_email = (SELECT email FROM users WHERE user_id = ?)", uid);
        }

        for (Long bid : createdBookingIds) {
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
                jdbcTemplate.update("DELETE FROM operational_anomaly_alerts WHERE refund_request_id = ?", rrId);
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
            jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", uid);
        }

        createdBookingIds.clear();
        createdShowtimeIds.clear();
        createdRoomIds.clear();
        createdCinemaIds.clear();
        createdUserIds.clear();
    }

    @Test
    void test1_summary_directory_create_assign_profile_and_full_12M_manager_authority() throws Exception {
        // 1. Summary & Directory endpoints return real data
        mockMvc.perform(get("/api/admin/managers/summary").with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalManagers").isNumber())
                .andExpect(jsonPath("$.activeManagers").isNumber())
                .andExpect(jsonPath("$.cinemasWithoutActiveManager").isNumber())
                .andExpect(jsonPath("$.managersWithOpenAlerts").isNumber());

        // 2. Admin creates an unassigned Manager account
        String newEmail = "gov_newmgr_" + System.nanoTime() + "@box.test";
        MvcResult createRes = mockMvc.perform(post("/api/admin/managers").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Nguyen Quan Ly Moi",
                                "email", newEmail,
                                "phone", "0912345678",
                                "password", "ManagerPass#2026"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.email").value(newEmail))
                .andExpect(jsonPath("$.account.accountStatus").value("ACTIVE"))
                .andReturn();

        long createdMgrId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("account").path("userId").asLong();
        createdUserIds.add(createdMgrId);

        // 3. Admin assigns the new Manager to cinemaA
        MvcResult assignRes = mockMvc.perform(post("/api/admin/managers/assign").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "managerId", createdMgrId,
                                "cinemaId", cinemaA.getCinemaId(),
                                "reason", "Phan cong van hanh toan quyen rap A",
                                "replaceExisting", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handoverType").value("MANAGER_RETURNED"))
                .andExpect(jsonPath("$.cinemaId").value(cinemaA.getCinemaId()))
                .andReturn();
        String hoCode = objectMapper.readTree(assignRes.getResponse().getContentAsString()).path("handoverCode").asText();
        assertTrue(hoCode.startsWith("HO-"));

        // 4. Verify Directory & 5-Section Manager Profile
        mockMvc.perform(get("/api/admin/managers?search=" + newEmail).with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value(newEmail))
                .andExpect(jsonPath("$.content[0].assignedCinemaId").value(cinemaA.getCinemaId()))
                .andExpect(jsonPath("$.content[0].assignmentStatus").value("ACTIVE"));

        mockMvc.perform(get("/api/admin/managers/" + createdMgrId).with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.account.userId").value(createdMgrId))
                .andExpect(jsonPath("$.assignments[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.performance").isMap())
                .andExpect(jsonPath("$.financial").isMap())
                .andExpect(jsonPath("$.auditAndAlerts.handovers[0].handoverCode").value(hoCode));

        // 5. Newly assigned Manager has FULL 12,000,000 VND authority (proves legacy 500k/2M/5M/10M limits are gone!)
        User assignedManager = userRepository.findById(createdMgrId).orElseThrow();
        long bigVnd = 12_000_000L;
        Long rrId = createSubmittedRefundRequest(customer, cinemaA, roomA, bigVnd);
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(assignedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Duyet 12M VND khong gioi han cu",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("AWAITING_PAYOUT_APPROVAL"))
                .andExpect(jsonPath("$.approvedCashTotal").value(bigVnd));

        AtomicBoolean timeoutFlag = new AtomicBoolean(false);
        AtomicInteger postCount = new AtomicInteger(0);
        installSignedMockTransport(bigVnd, "0123456789", 50_000_000L, timeoutFlag, postCount);

        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/payout/approve").with(csrf()).with(authOf(assignedManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Manager executes 12M mocked PayOS payout\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutStatus").value("SUCCEEDED"));
        assertEquals(1, postCount.get());
    }

    @Test
    void test2_rbac_crossCinemaBlock_adminMonitoringOnly_and_unauthorizedAccessAnomalySignalOnly() throws Exception {
        User mgrA = createUser("gov_mgra_" + System.nanoTime() + "@box.test", "MANAGER", cinemaA.getCinemaId());

        // 1. Non-admin strictly blocked (403) from /api/admin/managers/** & /admin/managers
        mockMvc.perform(get("/api/admin/managers/summary").with(authOf(mgrA))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/managers/assign").with(csrf()).with(authOf(mgrA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"managerId\":1,\"cinemaId\":1,\"reason\":\"hack\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/managers").with(authOf(customer))).andExpect(status().isForbidden());

        // 2. Cross-cinema attempt logs UNAUTHORIZED_ACCESS_ATTEMPT anomaly (signal-only!) without revoking mgrB's authority
        Long rrCinemaA = createSubmittedRefundRequest(customer, cinemaA, roomA, 400_000L);
        Long itemA = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrCinemaA).get(0).getId();

        mockMvc.perform(post("/api/manager/refunds/" + rrCinemaA + "/review").with(csrf()).with(authOf(mgrB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Unauthorized cross cinema attempt",
                                "itemDecisions", List.of(Map.of("itemId", itemA, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CROSS_CINEMA_OPERATION_FORBIDDEN"));

        mockMvc.perform(get("/api/admin/managers/alerts?alertType=UNAUTHORIZED_ACCESS_ATTEMPT").with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].managerUserId", hasItem(mgrB.getUserId().intValue())))
                .andExpect(jsonPath("$[*].status", hasItem("OPEN")));

        // Verify signal-only: mgrB retains ACTIVE account and cinemaB authority
        assertEquals("ACTIVE", userRepository.findById(mgrB.getUserId()).orElseThrow().getAccountStatus());
        assertEquals(cinemaB.getCinemaId(), userRepository.findById(mgrB.getUserId()).orElseThrow().getCinemaId());

        // 3. Active Manager owns cinemaA -> Admin can monitor via /monitoring, blocked on direct refund approval
        mockMvc.perform(get("/api/admin/managers/monitoring?cinemaId=" + cinemaA.getCinemaId()).with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.refundActivityTotal", greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/admin/refunds/" + rrCinemaA + "/review").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Admin attempt on managed cinema",
                                "itemDecisions", List.of(Map.of("itemId", itemA, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));
    }

    @Test
    void test3_changeManagerHandover_preservesInFlightReferenceIdAndPriorAudit() throws Exception {
        User mgrOld = createUser("gov_mgrold_" + System.nanoTime() + "@box.test", "MANAGER", cinemaA.getCinemaId());
        User mgrNew = createUser("gov_mgrnew_" + System.nanoTime() + "@box.test", "MANAGER", null);

        Long rrInFlight = createSubmittedRefundRequest(customer, cinemaA, roomA, 600_000L);
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrInFlight).get(0).getId();

        mockMvc.perform(post("/api/manager/refunds/" + rrInFlight + "/review").with(csrf()).with(authOf(mgrOld))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "mgrOld approved before handover",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk());

        // Timeout creates UNKNOWN_OUTCOME transaction with originalRef
        AtomicBoolean simulateTimeout = new AtomicBoolean(true);
        AtomicInteger postCount = new AtomicInteger(0);
        installSignedMockTransport(600_000L, "0123456789", 20_000_000L, simulateTimeout, postCount);

        mockMvc.perform(post("/api/manager/refunds/" + rrInFlight + "/payout/approve").with(csrf()).with(authOf(mgrOld))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Execute before handover\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStatus").value("UNKNOWN"));

        PayOsPayoutTransaction tx = payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrInFlight).get(0);
        String originalRef = tx.getReferenceId();

        // Preview shows originalRef in preservedPayoutReferences
        mockMvc.perform(get("/api/admin/managers/handover-preview?cinemaId=" + cinemaA.getCinemaId()).with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workload.unknownPayouts").value(1))
                .andExpect(jsonPath("$.preservedPayoutReferences", hasItem(originalRef)));

        // Perform Change Manager handover
        MvcResult changeRes = mockMvc.perform(post("/api/admin/managers/change").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cinemaId", cinemaA.getCinemaId(),
                                "managerId", mgrNew.getUserId(),
                                "reason", "Dieu chuyen quan ly dinh ky Q4"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handoverType").value("MANAGER_CHANGE"))
                .andExpect(jsonPath("$.preservedPayoutReferences", hasItem(originalRef)))
                .andReturn();
        String hoCode = objectMapper.readTree(changeRes.getResponse().getContentAsString()).path("handoverCode").asText();

        // Outgoing manager immediately loses access (session invalidated -> 401/403); incoming reconciles SAME originalRef -> zero duplicate POST!
        mockMvc.perform(post("/api/manager/payouts/" + tx.getId() + "/reconcile").with(csrf()).with(authOf(mgrOld)))
                .andExpect(status().is4xxClientError());

        simulateTimeout.set(false);
        mockMvc.perform(post("/api/manager/payouts/" + tx.getId() + "/reconcile").with(csrf()).with(authOf(mgrNew)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.referenceId").value(originalRef));
        assertEquals(1, postCount.get());

        // Prior audit from mgrOld preserved
        long oldMgrAuditCount = auditLogRepository.findByRefundRequestIdOrderByCreatedAtDesc(rrInFlight).stream()
                .filter(l -> mgrOld.getUserId().equals(l.getActorUserId()))
                .count();
        assertTrue(oldMgrAuditCount >= 1);

        // Handover recorded & deduplicated email outbox exists
        assertTrue(handoverRepository.findByCinemaIdOrderByEffectiveAtDescIdDesc(cinemaA.getCinemaId()).stream()
                .anyMatch(h -> hoCode.equals(h.getHandoverCode()) && "MANAGER_CHANGE".equals(h.getHandoverType())));
        long emailCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM email_outbox WHERE dedup_key = ?",
                Long.class, "EMAIL:HO_IN:" + hoCode + ":" + mgrNew.getUserId());
        assertEquals(1L, emailCount);
    }

    @Test
    void test4_replacementTakeover_suspend_reactivateStaleCleanup_and_supersededTakeover() throws Exception {
        Long rrMgrless = createSubmittedRefundRequest(customer, managerlessCinema, roomManagerless, 500_000L);
        Long itemMgrless = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrMgrless).get(0).getId();

        // 1. Replacement cinema appears with adminTakeoverActive = false
        mockMvc.perform(get("/api/admin/managers/replacement-cinemas").with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.cinemaId == " + managerlessCinema.getCinemaId() + ")].adminTakeoverActive", hasItem(false)));

        // Direct refund op before takeover -> 409 ADMIN_TAKEOVER_REQUIRED
        mockMvc.perform(post("/api/admin/refunds/" + rrMgrless + "/review").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Before takeover",
                                "itemDecisions", List.of(Map.of("itemId", itemMgrless, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_TAKEOVER_REQUIRED"));

        // 2. Cinema-level Take Over Operations unlocks Admin workflow
        mockMvc.perform(post("/api/admin/managers/replacement-cinemas/" + managerlessCinema.getCinemaId() + "/take-over")
                        .with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Rap chua co Quan ly — Admin tiep quan\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.takeover.active").value(true));

        mockMvc.perform(post("/api/admin/refunds/" + rrMgrless + "/review").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "Admin replacement approved",
                                "itemDecisions", List.of(Map.of("itemId", itemMgrless, "decision", "APPROVED", "approvedQuantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("AWAITING_PAYOUT_APPROVAL"));

        // 3. Assign tempManager to managerlessCinema -> then Suspend tempManager -> prior takeover MUST be superseded!
        User tempMgr = createUser("gov_temp_" + System.nanoTime() + "@box.test", "MANAGER", null);
        mockMvc.perform(post("/api/admin/managers/assign").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "managerId", tempMgr.getUserId(),
                                "cinemaId", managerlessCinema.getCinemaId(),
                                "reason", "Phan cong Quan ly moi tiep nhan rap"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/managers/" + tempMgr.getUserId() + "/suspend").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Dinh chi de kiem tra van hanh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("SUSPENDED"))
                .andExpect(jsonPath("$.cinemaEnteredReplacement").value(true));

        mockMvc.perform(get("/api/admin/managers/replacement-cinemas").with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.cinemaId == " + managerlessCinema.getCinemaId() + ")].adminTakeoverActive", hasItem(false)));

        // 4. Stale assignment cleanup on Reactivate if cinema already gained an active manager
        User staleMgr = createUser("gov_stale_" + System.nanoTime() + "@box.test", "MANAGER", cinemaB.getCinemaId());
        jdbcTemplate.update("UPDATE users SET account_status = 'SUSPENDED' WHERE user_id = ?", staleMgr.getUserId());
        mockMvc.perform(post("/api/admin/managers/" + staleMgr.getUserId() + "/reactivate").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Khoi phuc tai khoan Quan ly\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.clearedStaleAssignment").value(true))
                .andExpect(jsonPath("$.assignedCinemaId").value(0));
        assertNull(userRepository.findById(staleMgr.getUserId()).orElseThrow().getCinemaId());
    }

    @Test
    void test5_anomalyScan_monitoringFilters_and_alertResolution() throws Exception {
        // Seed repeated beneficiary change audit events (>= 2) on a refund for managerlessCinema + 3 assignment changes on cinemaA
        Long rrId = createSubmittedRefundRequest(customer, managerlessCinema, roomManagerless, 6_000_000L);
        for (int i = 0; i < 2; i++) {
            RefundAuditLog bankLog = new RefundAuditLog();
            bankLog.setRefundRequestId(rrId);
            bankLog.setCinemaId(managerlessCinema.getCinemaId());
            bankLog.setEntityType("REFUND_REQUEST");
            bankLog.setEntityId(rrId);
            bankLog.setEventType("BANK_ACCOUNT_UPDATED");
            bankLog.setActorUserId(customer.getUserId());
            bankLog.setActorRole("CUSTOMER");
            bankLog.setDetailsJson("{\"attempt\":" + (i + 1) + "}");
            auditLogRepository.save(bankLog);
        }

        MvcResult scanRes = mockMvc.perform(post("/api/admin/managers/alerts/scan").with(csrf()).with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", greaterThanOrEqualTo(1)))
                .andReturn();

        JsonNode alerts = objectMapper.readTree(scanRes.getResponse().getContentAsString()).path("alerts");
        long targetAlertId = -1L;
        for (JsonNode n : alerts) {
            if (rrId.equals(n.path("refundRequestId").asLong())) {
                targetAlertId = n.path("id").asLong();
                break;
            }
        }
        assertTrue(targetAlertId > 0, "Expected anomaly alert UNUSUAL_BENEFICIARY_CHANGE for rrId");

        // Resolve alert
        mockMvc.perform(post("/api/admin/managers/alerts/" + targetAlertId + "/resolve").with(csrf()).with(authOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"resolutionNote\":\"Admin da kiem tra hop le\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Admin da kiem tra hop le"));

        // Monitoring with date & cinema filters
        mockMvc.perform(get("/api/admin/managers/monitoring")
                        .param("cinemaId", String.valueOf(managerlessCinema.getCinemaId()))
                        .param("fromDate", LocalDateTime.now().minusDays(1).toLocalDate().toString())
                        .param("toDate", LocalDateTime.now().plusDays(1).toLocalDate().toString())
                        .with(authOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.refundWorkload", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.refunds[0].targetUrl", containsString("/admin/refunds")));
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
                    return new PayOsPayoutService.HttpOutcome(0, null, null, true, "Simulated timeout");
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
                }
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
                return signedResponse(Map.of("payouts", List.of(po)));
            }

            @Override
            public PayOsPayoutService.HttpOutcome getBalance(String url, org.springframework.http.HttpHeaders headers) {
                return signedResponse(Map.of(
                        "accountNumber", "0999888777",
                        "accountName", "BOX CINEMA PAYOUT",
                        "currency", "VND",
                        "balance", String.valueOf(balanceRef.get())
                ));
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
        User u = new User("GOV " + role, email,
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
        b.setBookingCode("BOX-GOV-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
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
        t.setTicketCode("TCK-GOV-" + UUID.randomUUID().toString().substring(0, 8));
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
        p.setIdempotencyKey("IDEMP-GOV-" + UUID.randomUUID());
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
                                "description", "Xin hoan ve test admin manager governance",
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
