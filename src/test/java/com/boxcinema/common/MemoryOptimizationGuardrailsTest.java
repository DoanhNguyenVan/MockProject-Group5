package com.boxcinema.common;

import com.boxcinema.admin.service.UserActivityLogService;
import com.boxcinema.auth.service.AuthRateLimitService;
import com.boxcinema.common.config.AsyncConfig;
import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.security.ActivityLogInterceptor;
import com.boxcinema.common.security.BoxCinemaUserDetails;
import com.boxcinema.common.util.ImageUploadSupport;
import com.boxcinema.customer.service.SeatRealtimePushService;
import com.boxcinema.refund.service.RefundRateLimitService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MemoryOptimizationGuardrailsTest {

    @AfterEach
    void cleanUpSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @SuppressWarnings("unchecked")
    void activityLogInterceptorSkipsGuestAndAnonymousButLogsAuthenticatedUsers() {
        UserActivityLogService logService = mock(UserActivityLogService.class);
        ObjectProvider<UserActivityLogService> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(logService);

        ActivityLogInterceptor interceptor = new ActivityLogInterceptor(provider);
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);

        // 1. No authentication context -> skipped
        SecurityContextHolder.clearContext();
        MockHttpServletRequest guestReq = new MockHttpServletRequest("GET", "/");
        interceptor.afterCompletion(guestReq, response, new Object(), null);
        verify(logService, never()).logActivityAsync(any(), any(), any(), any(), any(), any(), any(), any(), any());

        // 2. AnonymousAuthenticationToken -> skipped
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken("key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"))
        );
        interceptor.afterCompletion(guestReq, response, new Object(), null);
        verify(logService, never()).logActivityAsync(any(), any(), any(), any(), any(), any(), any(), any(), any());

        // 3. Authenticated BoxCinemaUserDetails -> logged
        UserSummaryDto summary = new UserSummaryDto(42L, "Test User", "user@boxcinema.vn", "+84901234567", "CUSTOMER");
        BoxCinemaUserDetails userDetails = new BoxCinemaUserDetails(summary);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities())
        );
        MockHttpServletRequest authReq = new MockHttpServletRequest("GET", "/movies/1");
        authReq.addHeader("User-Agent", "Mozilla/5.0 Chrome/120.0");

        interceptor.afterCompletion(authReq, response, new Object(), null);

        verify(logService, times(1)).logActivityAsync(
                eq(42L),
                eq("user@boxcinema.vn"),
                eq("CUSTOMER"),
                eq("PAGE_VIEW"),
                eq("/movies/1"),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void authRateLimitServicePrunesExpiredBucketsWhileKeepingActiveBucketsEnforced() {
        AuthRateLimitService service = new AuthRateLimitService();

        // Populate exactly 512 immediately-expired buckets (size <= PRUNE_THRESHOLD, no prune yet)
        for (int i = 0; i < 512; i++) {
            service.checkBucket("STALE_TEST", "10.0.0." + i, 5, 0L);
        }

        // 513th bucket is active (60s window); prune check runs before insert so size becomes 513
        service.checkBucket("ACTIVE_TEST", "192.168.1.99", 1, 60L);

        Map<?, ?> countersBefore = (Map<?, ?>) ReflectionTestUtils.getField(service, "counters");
        assertNotNull(countersBefore);
        assertEquals(513, countersBefore.size(), "Expected 513 buckets right before prune trigger");

        // Next call sees counters.size() > 512 and prunes all 512 expired buckets
        service.checkBucket("TRIGGER_TEST", "10.10.10.10", 5, 60L);

        Map<?, ?> countersAfter = (Map<?, ?>) ReflectionTestUtils.getField(service, "counters");
        assertNotNull(countersAfter);
        assertEquals(2, countersAfter.size(), "Expected only ACTIVE_TEST and TRIGGER_TEST buckets remaining");
        assertTrue(countersAfter.containsKey("ACTIVE_TEST:192.168.1.99"));

        // Active bucket must still enforce rate limit
        assertThrows(
                AuthRateLimitService.RateLimitExceededException.class,
                () -> service.checkBucket("ACTIVE_TEST", "192.168.1.99", 1, 60L)
        );
    }

    @Test
    void refundRateLimitServicePrunesExpiredBucketsWhileKeepingActiveLimitsEnforced() {
        AtomicReference<Instant> currentInstant = new AtomicReference<>(Instant.parse("2026-12-10T10:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return currentInstant.get();
            }
        };

        RefundRateLimitService service = new RefundRateLimitService();
        service.setClock(mutableClock);

        // Insert >512 distinct buckets (260 calls * 2 buckets = 520 buckets)
        for (int i = 0; i < 260; i++) {
            service.checkRefundCreateLimit(1000L + i, "10.1.0." + i);
        }

        Map<?, ?> bucketsBefore = (Map<?, ?>) ReflectionTestUtils.getField(service, "slidingBuckets");
        assertNotNull(bucketsBefore);
        assertEquals(520, bucketsBefore.size());

        // Advance clock by 2 hours so all previous buckets are expired (> 3600s IP window)
        currentInstant.set(Instant.parse("2026-12-10T12:00:00Z"));

        // Trigger prune and consume 5 requests for active customer 9999 (max=5)
        for (int j = 0; j < 5; j++) {
            service.checkRefundCreateLimit(9999L, "172.16.0.1");
        }

        Map<?, ?> bucketsAfter = (Map<?, ?>) ReflectionTestUtils.getField(service, "slidingBuckets");
        assertNotNull(bucketsAfter);
        assertEquals(2, bucketsAfter.size(), "Expected only active customer & IP buckets after pruning");

        // 6th call for active customer 9999 must be rate-limited
        assertThrows(
                RefundRateLimitService.RateLimitExceededException.class,
                () -> service.checkRefundCreateLimit(9999L, "172.16.0.1")
        );
    }

    @Test
    void seatRealtimePushServiceUsesFiveMinuteSseTimeout() {
        SeatRealtimePushService pushService = new SeatRealtimePushService();
        SseEmitter emitter = pushService.subscribe(101L);
        try {
            assertNotNull(emitter);
            assertEquals(5 * 60 * 1000L, emitter.getTimeout());
        } finally {
            emitter.complete();
        }
    }

    @Test
    void asyncConfigExecutorsUseRightSizedPools() {
        AsyncConfig config = new AsyncConfig();
        ThreadPoolTaskExecutor emailExec = (ThreadPoolTaskExecutor) config.emailTaskExecutor();
        ThreadPoolTaskExecutor auditExec = (ThreadPoolTaskExecutor) config.activityLogExecutor();
        try {
            assertEquals(1, emailExec.getCorePoolSize());
            assertEquals(2, emailExec.getMaxPoolSize());
            assertEquals(1, auditExec.getCorePoolSize());
            assertEquals(2, auditExec.getMaxPoolSize());
        } finally {
            emailExec.shutdown();
            auditExec.shutdown();
        }
    }

    @Test
    void imageUploadSupportAcceptsSmallPngAndRejectsOversizedDimensions() throws Exception {
        BufferedImage small = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream smallOut = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(small, "png", smallOut));
        assertEquals("png", ImageUploadSupport.detectAndVerifyImageFormat(smallOut.toByteArray()));

        byte[] hugePngHeader = buildMinimalPngHeader(7000, 7000);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> ImageUploadSupport.detectAndVerifyImageFormat(hugePngHeader)
        );
        assertTrue(ex.getMessage().contains("too large"));
    }

    private static byte[] buildMinimalPngHeader(int width, int height) {
        ByteBuffer buf = ByteBuffer.allocate(33);
        // PNG signature (8 bytes)
        buf.put(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        // IHDR length = 13
        buf.putInt(13);
        byte[] ihdrData = new byte[17];
        ByteBuffer ihdrBuf = ByteBuffer.wrap(ihdrData);
        ihdrBuf.put(new byte[]{'I', 'H', 'D', 'R'});
        ihdrBuf.putInt(width);
        ihdrBuf.putInt(height);
        ihdrBuf.put((byte) 8); // bit depth
        ihdrBuf.put((byte) 2); // color type RGB
        ihdrBuf.put((byte) 0); // compression
        ihdrBuf.put((byte) 0); // filter
        ihdrBuf.put((byte) 0); // interlace
        CRC32 crc = new CRC32();
        crc.update(ihdrData);
        buf.put(ihdrData);
        buf.putInt((int) crc.getValue());
        return buf.array();
    }
}
