package com.boxcinema.refund;

import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.*;
import com.boxcinema.common.repository.*;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.refund.service.RefundAppealService;
import com.boxcinema.refund.service.RefundRateLimitService;
import com.boxcinema.refund.service.UserNotificationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive integration tests for Refund Rejection, Customer Appeal Lifecycle,
 * Persistent Notification Center, Transactional Email Outbox, Evidence Security,
 * Concurrency, and Cinema/Role Authorization.
 *
 * Runs strictly on box_cinema_test with mocked mail transport and zero live PayOS calls.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RefundRejectionAppealNotificationIntegrationTest {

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
    @Autowired private RefundAppealRepository refundAppealRepository;
    @Autowired private UserNotificationRepository notificationRepository;
    @Autowired private EmailOutboxRepository emailOutboxRepository;
    @Autowired private PayOsPayoutTransactionRepository payoutRepository;
    @Autowired private RefundAppealService refundAppealService;
    @Autowired private UserNotificationService userNotificationService;
    @Autowired private RefundRateLimitService refundRateLimitService;

    @MockBean private JavaMailSender mailSender;

    private Cinema cinema1;
    private Cinema cinema2;
    private Room room1;
    private Movie movie;

    private User customer1;
    private User customer2;
    private User staff1;
    private User manager1;
    private User manager2;
    private User admin1;

    private final List<Long> createdBookingIds = new ArrayList<>();
    private final List<Long> createdShowtimeIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        refundRateLimitService.resetForTesting();
        refundAppealService.setClock(Clock.system(RefundAppealService.VN_ZONE));

        List<Cinema> cinemas = cinemaRepository.findAll();
        assertTrue(cinemas.size() >= 2, "Need at least 2 cinemas in box_cinema_test");
        cinema1 = cinemas.get(0);
        cinema2 = cinemas.get(1);
        room1 = roomRepository.findAll().stream()
                .filter(r -> r.getCinema() != null && cinema1.getCinemaId().equals(r.getCinema().getCinemaId()))
                .findFirst().orElseThrow();
        movie = movieRepository.findAll().stream().findFirst().orElseThrow();

        String u = String.valueOf(System.nanoTime());
        customer1 = createUser("rja_c1_" + u + "@box.test", "CUSTOMER", null);
        customer2 = createUser("rja_c2_" + u + "@box.test", "CUSTOMER", null);
        staff1 = createUser("rja_st1_" + u + "@box.test", "STAFF", cinema1.getCinemaId());
        manager1 = createUser("rja_m1_" + u + "@box.test", "MANAGER", cinema1.getCinemaId());
        manager2 = createUser("rja_m2_" + u + "@box.test", "MANAGER", cinema2.getCinemaId());
        admin1 = createUser("rja_adm_" + u + "@box.test", "ADMIN", null);
    }

    @AfterEach
    void tearDown() {
        refundAppealService.setClock(Clock.system(RefundAppealService.VN_ZONE));
        for (Long bid : createdBookingIds) {
            List<Long> rrIds = jdbcTemplate.queryForList("SELECT id FROM refund_requests WHERE booking_id = ?", Long.class, bid);
            for (Long rrId : rrIds) {
                jdbcTemplate.update("DELETE FROM user_notifications WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_appeal_history WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_appeals WHERE refund_request_id = ?", rrId);
                jdbcTemplate.update("DELETE FROM refund_evidence_files WHERE refund_request_id = ?", rrId);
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
        for (Long uid : createdUserIds) {
            jdbcTemplate.update("DELETE FROM user_notifications WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", uid);
        }
        createdBookingIds.clear();
        createdShowtimeIds.clear();
        createdUserIds.clear();
    }

    @Test
    void rejection_RequiresReason_CreatesSingleNotificationAndEmail_HidesInternalNote_AndEnforcesNotificationIsolation() throws Exception {
        Long rrId = createSubmittedRefundRequest(customer1, cinema1, 100_000L);
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();

        // 1. Rejection without any reason -> 400 REJECTION_REASON_REQUIRED and ZERO notifications/outbox committed (rollback safety)
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", "   ",
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "REJECTED", "approvedQuantity", 0, "reason", ""))
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("REJECTION_REASON_REQUIRED"));

        assertEquals(0, notificationRepository.countByUserIdAndReadFalse(customer1.getUserId()));
        assertTrue(emailOutboxRepository.findAll().stream()
                .noneMatch(e -> rrId.equals(e.getRefundRequestId()) && "REFUND_REJECTED".equals(e.getEmailType())));

        // 2. Valid rejection with separate customer-visible reason and internal administrative note
        String visibleReason = "Vé đã qua giờ chiếu theo quy định hoàn vé.";
        String secretInternal = "INTERNAL_ADMIN_ONLY_FLAG_991";
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", visibleReason,
                                "internalNote", secretInternal,
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "REJECTED", "approvedQuantity", 0, "reason", visibleReason))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("REJECTED"))
                .andExpect(jsonPath("$.workflowStatus").value("REJECTED"))
                .andExpect(jsonPath("$.appealDeadlineAt").isNotEmpty())
                .andExpect(jsonPath("$.internalNote").value(secretInternal));

        // 3. Exactly ONE persistent customer notification, containing visible reason & link, NEVER leaking internalNote
        List<UserNotification> custNotifs = notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(customer1.getUserId());
        assertEquals(1, custNotifs.size());
        UserNotification notif = custNotifs.get(0);
        assertEquals("REFUND_REJECTED", notif.getEventType());
        assertTrue(notif.getMessage().contains(visibleReason));
        assertFalse(notif.getMessage().contains(secretInternal), "Internal note must NEVER leak to customer notification");
        assertTrue(notif.getTargetUrl().contains("/my-refunds/"));

        // 4. Exactly ONE queued email outbox row; duplicate dedup call does NOT duplicate
        long rejectedEmails = emailOutboxRepository.findAll().stream()
                .filter(e -> rrId.equals(e.getRefundRequestId()) && "REFUND_REJECTED".equals(e.getEmailType()))
                .count();
        assertEquals(1, rejectedEmails);
        RefundRequest rr = refundRequestRepository.findById(rrId).orElseThrow();
        userNotificationService.createDeduplicated(customer1.getUserId(), "REFUND_REJECTED", notif.getDedupKey(),
                notif.getTitle(), notif.getMessage(), notif.getTargetUrl(), rrId, null);
        assertEquals(1, notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(customer1.getUserId()).size());

        // 5. Customer APIs: my-refunds hides internalNote; Notification Center unread count, read, read-all, isolation
        String myRefundsJson = mockMvc.perform(get("/api/refunds/public/my-refunds?rejectedOnly=true").with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].appealEligible").value(true))
                .andReturn().getResponse().getContentAsString();
        assertFalse(myRefundsJson.contains(secretInternal), "Internal note must NEVER leak to customer my-refunds");

        mockMvc.perform(get("/api/notifications/unread-count").with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Another customer CANNOT read or mark customer1's notification
        mockMvc.perform(get("/api/notifications/" + notif.getId()).with(authOf(customer2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("NOTIFICATION_ACCESS_DENIED"));
        mockMvc.perform(patch("/api/notifications/" + notif.getId() + "/read").with(csrf()).with(authOf(customer2)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/notifications/unread-count").with(authOf(customer2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        // Customer1 marks read -> unread count becomes 0
        mockMvc.perform(patch("/api/notifications/" + notif.getId() + "/read").with(csrf()).with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
        mockMvc.perform(get("/api/notifications/unread-count").with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    void appealLifecycle_DeadlineExpiry_Ownership_Concurrency_StateMachine_AcceptanceAndRejection_Authorization_AndEvidence() throws Exception {
        // --- A. Expired appeal deadline -> 409 APPEAL_DEADLINE_EXPIRED ---
        Long expiredRrId = createRejectedRefundRequest(customer1, cinema1, 80_000L, "Lý do từ chối ban đầu");
        refundAppealService.setClock(Clock.fixed(
                Instant.now().plusSeconds(8L * 24 * 3600), RefundAppealService.VN_ZONE));
        mockMvc.perform(post("/api/refunds/public/" + expiredRrId + "/appeals").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealReason\":\"Gửi khiếu nại quá hạn\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("APPEAL_DEADLINE_EXPIRED"));
        refundAppealService.setClock(Clock.system(RefundAppealService.VN_ZONE));

        // --- B. Ownership check: customer2 cannot appeal customer1's refund ---
        Long rrId = createRejectedRefundRequest(customer1, cinema1, 120_000L, "Không khớp thông tin rạp");
        mockMvc.perform(post("/api/refunds/public/" + rrId + "/appeals").with(csrf()).with(authOf(customer2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealReason\":\"Cố gắng khiếu nại đơn người khác\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("APPEAL_ACCESS_DENIED"));

        // --- C. Evidence upload security: reject double extension, accept valid PNG, enforce download auth ---
        MockMultipartFile badFile = new MockMultipartFile("file", "evil.php.jpg", "image/jpeg", "not-an-image".getBytes());
        mockMvc.perform(multipart("/api/refunds/evidence/upload").file(badFile).param("refundRequestId", String.valueOf(rrId))
                        .with(csrf()).with(authOf(customer1)))
                .andExpect(status().isBadRequest());

        byte[] minimalPng = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
                0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
                0x08, 0x02, 0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE,
                0x00, 0x00, 0x00, 0x0C, 0x49, 0x44, 0x41, 0x54,
                0x08, (byte) 0xD7, 0x63, (byte) 0xF8, (byte) 0xCF, (byte) 0xC0, 0x00, 0x00,
                0x03, 0x01, 0x01, 0x00, 0x18, (byte) 0xDD, (byte) 0x8D, (byte) 0xB0,
                0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
                (byte) 0xAE, 0x42, 0x60, (byte) 0x82
        };
        MockMultipartFile goodPng = new MockMultipartFile("file", "receipt.png", "image/png", minimalPng);
        MvcResult upRes = mockMvc.perform(multipart("/api/refunds/evidence/upload").file(goodPng)
                        .param("refundRequestId", String.valueOf(rrId))
                        .with(csrf()).with(authOf(customer1)))
                .andExpect(status().isOk())
                .andReturn();
        String evidenceUrl = objectMapper.readTree(upRes.getResponse().getContentAsString()).path("url").asText();
        assertTrue(evidenceUrl.startsWith("/api/refunds/evidence/"));

        // Owner, same-cinema Manager, Admin can download; customer2 & cross-cinema Manager2 are blocked (403)
        mockMvc.perform(get(evidenceUrl).with(authOf(customer1))).andExpect(status().isOk());
        mockMvc.perform(get(evidenceUrl).with(authOf(manager1))).andExpect(status().isOk());
        mockMvc.perform(get(evidenceUrl).with(authOf(admin1))).andExpect(status().isOk());
        mockMvc.perform(get(evidenceUrl).with(authOf(customer2))).andExpect(status().isForbidden());
        mockMvc.perform(get(evidenceUrl).with(authOf(manager2))).andExpect(status().isForbidden());

        // --- D. Concurrent appeal submissions: exactly ONE succeeds, all others fail with 409 APPEAL_ALREADY_OPEN ---
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger(0);
        AtomicInteger conflicted = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(5, TimeUnit.SECONDS);
                    int status = mockMvc.perform(post("/api/refunds/public/" + rrId + "/appeals").with(csrf()).with(authOf(customer1))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(Map.of(
                                            "appealReason", "Giải trình khiếu nại #" + idx,
                                            "evidenceUrl", evidenceUrl
                                    ))))
                            .andReturn().getResponse().getStatus();
                    if (status == 201) succeeded.incrementAndGet();
                    else if (status == 409) conflicted.incrementAndGet();
                } catch (Exception ignored) {}
            }));
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        for (Future<?> f : futures) f.get(15, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertEquals(1, succeeded.get(), "Exactly one concurrent appeal submission must succeed");
        assertEquals(threads - 1, conflicted.get(), "All duplicate concurrent submissions must return 409");

        RefundAppeal appeal = refundAppealRepository.findByRefundRequestIdOrderBySubmittedAtDesc(rrId).get(0);
        assertEquals("APPEAL_SUBMITTED", appeal.getStatus());

        // --- E. Authorization: Staff cannot access/decide appeals; Manager2 (other cinema) is blocked 403 ---
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/start-review").with(csrf()).with(authOf(staff1)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/decide").with(csrf()).with(authOf(staff1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"decisionNote\":\"Staff bypass attempt\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/manager/refunds/appeals/" + appeal.getId()).with(authOf(manager2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CROSS_CINEMA_APPEAL_FORBIDDEN"));
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/decide").with(csrf()).with(authOf(manager2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"decisionNote\":\"Cross cinema attempt\"}"))
                .andExpect(status().isForbidden());

        // Admin has system-wide access with search filter
        mockMvc.perform(get("/api/admin/refunds/appeals?search=" + appeal.getAppealCode()).with(authOf(admin1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].appealCode").value(appeal.getAppealCode()));

        // --- F. State machine: APPEAL_SUBMITTED -> APPEAL_UNDER_REVIEW -> APPEAL_ACCEPTED ---
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/start-review").with(csrf()).with(authOf(manager1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPEAL_UNDER_REVIEW"));

        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/decide").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "ACCEPT",
                                "decisionNote", "Bằng chứng hợp lệ, mở lại thẩm định.",
                                "internalNote", "PRIVATE_APPEAL_NOTE_777"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPEAL_ACCEPTED"))
                .andExpect(jsonPath("$.refundWorkflowStatus").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.internalNote").value("PRIVATE_APPEAL_NOTE_777"));

        // Invalid transition: deciding or starting review on already-decided appeal -> 409 APPEAL_ALREADY_DECIDED
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/start-review").with(csrf()).with(authOf(manager1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("APPEAL_ALREADY_DECIDED"));
        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal.getId() + "/decide").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"decisionNote\":\"Late change\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("APPEAL_ALREADY_DECIDED"));

        // Critical financial safety: APPEAL_ACCEPTED returns refund to UNDER_REVIEW, ZERO auto-approval, ZERO payouts!
        RefundRequest reopened = refundRequestRepository.findById(rrId).orElseThrow();
        assertEquals("UNDER_REVIEW", reopened.getWorkflowStatus());
        assertEquals("UNDER_VERIFICATION", reopened.getRequestStatus());
        assertEquals("NOT_REQUIRED", reopened.getPayoutStatus());
        assertTrue(payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrId).isEmpty(),
                "Accepting an appeal must NEVER auto-create a payout transaction");

        // Customer notifications must contain APPEAL_SUBMITTED, APPEAL_UNDER_REVIEW, APPEAL_ACCEPTED and NEVER leak internalNote
        List<UserNotification> custEvents = notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(customer1.getUserId());
        Set<String> eventTypes = new HashSet<>();
        for (UserNotification n : custEvents) {
            eventTypes.add(n.getEventType());
            assertFalse(n.getMessage().contains("PRIVATE_APPEAL_NOTE_777"));
        }
        assertTrue(eventTypes.contains("APPEAL_SUBMITTED"));
        assertTrue(eventTypes.contains("APPEAL_UNDER_REVIEW"));
        assertTrue(eventTypes.contains("APPEAL_ACCEPTED"));

        // Manager/Admin notified of REFUND_REOPENED_FOR_REVIEW
        assertTrue(notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(manager1.getUserId()).stream()
                .anyMatch(n -> "REFUND_REOPENED_FOR_REVIEW".equals(n.getEventType())));

        // --- G. APPEAL_REJECTED preserves original REJECTED state and creates zero payouts ---
        // Also proves Admin cannot decide appeal when cinema1 has an active assigned Manager (403 MANAGER_OWNS_CINEMA_OPERATIONS)
        refundRateLimitService.resetForTesting();
        Long rrId2 = createRejectedRefundRequest(customer1, cinema1, 90_000L, "Từ chối lần 1");
        MvcResult ap2Res = mockMvc.perform(post("/api/refunds/public/" + rrId2 + "/appeals").with(csrf()).with(authOf(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealReason\":\"Xin xem xét lại lần 2\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long appeal2Id = objectMapper.readTree(ap2Res.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(post("/api/admin/refunds/appeals/" + appeal2Id + "/decide").with(csrf()).with(authOf(admin1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"decisionNote\":\"Admin attempt while manager1 active\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("MANAGER_OWNS_CINEMA_OPERATIONS"));

        mockMvc.perform(post("/api/manager/refunds/appeals/" + appeal2Id + "/decide").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"decisionNote\":\"Không có bằng chứng mới\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPEAL_REJECTED"))
                .andExpect(jsonPath("$.refundWorkflowStatus").value("REJECTED"));

        RefundRequest stillRejected = refundRequestRepository.findById(rrId2).orElseThrow();
        assertEquals("REJECTED", stillRejected.getWorkflowStatus());
        assertTrue(payoutRepository.findByRefundRequest_IdOrderByAttemptCountDesc(rrId2).isEmpty());
        assertTrue(notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(customer1.getUserId()).stream()
                .anyMatch(n -> "APPEAL_REJECTED".equals(n.getEventType()) && appeal2Id.equals(n.getAppealId())));
    }

    @Test
    void navigationRoutes_RbacEnforcement_CustomerOwnDetailAndAppeals_AndMoreInfoNotification() throws Exception {
        Long rrId = createSubmittedRefundRequest(customer1, cinema1, 95_000L);
        RefundRequest rr = refundRequestRepository.findById(rrId).orElseThrow();
        String code = rr.getRequestCode();

        // 1. Customer page routes: anonymous -> 302 login; STAFF -> 403; CUSTOMER -> 200
        mockMvc.perform(get("/my-refunds")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/my-refunds").with(authOf(staff1))).andExpect(status().isForbidden());
        mockMvc.perform(get("/my-refunds").with(authOf(customer1))).andExpect(status().isOk());
        mockMvc.perform(get("/my-refunds/" + code).with(authOf(customer1))).andExpect(status().isOk());
        mockMvc.perform(get("/my-refunds/" + code + "/appeal").with(authOf(customer1))).andExpect(status().isOk());

        // 2. Customer data API ownership: owner 200, other customer 403
        mockMvc.perform(get("/api/refunds/public/my-refunds/" + code).with(authOf(customer1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestCode").value(code));
        mockMvc.perform(get("/api/refunds/public/my-refunds/" + code).with(authOf(customer2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("REFUND_ACCESS_DENIED"));
        mockMvc.perform(get("/api/refunds/public/my-appeals").with(authOf(customer1)))
                .andExpect(status().isOk());

        // 3. Manager & Admin page routes RBAC
        mockMvc.perform(get("/manager/appeals").with(authOf(customer1))).andExpect(status().isForbidden());
        mockMvc.perform(get("/manager/appeals").with(authOf(staff1))).andExpect(status().isForbidden());
        mockMvc.perform(get("/manager/appeals").with(authOf(manager1))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/appeals").with(authOf(manager1))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/appeals").with(authOf(admin1))).andExpect(status().isOk());

        // 4. Manager REQUEST_MORE_INFO -> persistent REFUND_MORE_INFO notification linking to /my-refunds/{code}
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "REQUEST_MORE_INFO",
                                "note", "Vui lòng bổ sung ảnh chụp vé điện tử rõ mã QR."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("MORE_INFO_REQUIRED"));

        List<UserNotification> notifs = notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(customer1.getUserId());
        assertTrue(notifs.stream().anyMatch(n ->
                "REFUND_MORE_INFO".equals(n.getEventType())
                        && ("/my-refunds/" + code).equals(n.getTargetUrl())));
    }

    // ------------------------------------------------------------------ Helpers

    private RequestPostProcessor authOf(User u) {
        BoxCinemaUserDetails details = new BoxCinemaUserDetails(u);
        UserSummaryDto summary = new UserSummaryDto(u.getUserId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole());
        RequestPostProcessor userProc = SecurityMockMvcRequestPostProcessors.user(details);
        return request -> {
            Objects.requireNonNull(request.getSession(true)).setAttribute("currentUser", summary);
            return userProc.postProcessRequest(request);
        };
    }

    private User createUser(String email, String role, Long cinemaId) {
        User u = new User("Test " + role, email,
                "09" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000), "hash", role);
        u.setCinemaId(cinemaId);
        u.setAccountStatus("ACTIVE");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    private Long createSubmittedRefundRequest(User owner, Cinema cinema, long amountVnd) throws Exception {
        LocalDateTime startAt = LocalDateTime.now().plusDays(2);
        Showtime st = new Showtime(movie, room1, startAt, startAt.plusHours(2), BigDecimal.valueOf(amountVnd));
        st.setStatus("ACTIVE");
        st = showtimeRepository.save(st);
        createdShowtimeIds.add(st.getShowtimeId());

        BigDecimal amt = BigDecimal.valueOf(amountVnd).setScale(2, RoundingMode.HALF_UP);
        Booking b = new Booking();
        b.setBookingCode("BOX-RJA-" + (100_000 + ThreadLocalRandom.current().nextInt(900_000)));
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
        t.setTicketCode("TCK-RJA-" + UUID.randomUUID().toString().substring(0, 8));
        t.setQrTokenHash(com.boxcinema.common.util.CryptoUtils.sha256(t.getTicketCode()));
        t.setPrice(amt);
        t.setGrossPrice(amt);
        t.setDiscountAllocated(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        t.setNetPaidAmount(amt);
        t.setTicketStatus("VALID");
        t = ticketRepository.save(t);

        Payment p = new Payment();
        p.setBooking(b);
        p.setOrderCode(Math.abs(UUID.randomUUID().getMostSignificantBits()) % 8_000_000_000L + 100_000L);
        p.setIdempotencyKey("IDEMP-RJA-" + UUID.randomUUID());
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
                                "description", "Xin hoàn vé test",
                                "toBin", "970436",
                                "toAccountNumber", "0123456789",
                                "confirmAccountNumber", "0123456789",
                                "bankAccountName", "TEST CUSTOMER",
                                "items", List.of(Map.of("itemKind", "TICKET", "targetId", t.getTicketId(), "quantity", 1))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.path("id").asLong();
    }

    private Long createRejectedRefundRequest(User owner, Cinema cinema, long amountVnd, String reason) throws Exception {
        Long rrId = createSubmittedRefundRequest(owner, cinema, amountVnd);
        Long itemId = refundRequestItemRepository.findByRefundRequest_IdOrderByIdAsc(rrId).get(0).getId();
        mockMvc.perform(post("/api/manager/refunds/" + rrId + "/review").with(csrf()).with(authOf(manager1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "action", "DECIDE_ITEMS",
                                "note", reason,
                                "itemDecisions", List.of(Map.of("itemId", itemId, "decision", "REJECTED", "approvedQuantity", 0, "reason", reason))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("REJECTED"));
        return rrId;
    }
}
