package com.boxcinema.refund.controller;

import com.boxcinema.common.util.SecurityContextUtils;
import com.boxcinema.refund.dto.UserNotificationDto;
import com.boxcinema.refund.service.UserNotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Authenticated persistent Notification Center API (/api/notifications/**).
 * Strictly scoped to the authenticated user's own notifications.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationApiController {

    private final UserNotificationService notificationService;

    public NotificationApiController(UserNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<Page<UserNotificationDto>> listMyNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(notificationService.listForUser(userId, unreadOnly, page, size));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Object>> getUnreadCount() {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        long count = notificationService.countUnread(userId);
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserNotificationDto> getNotification(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(notificationService.getByIdForUser(id, userId));
    }

    @RequestMapping(value = "/{id}/read", method = {RequestMethod.PATCH, RequestMethod.POST})
    public ResponseEntity<UserNotificationDto> markAsRead(@PathVariable Long id) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(notificationService.markAsRead(id, userId));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Map<String, Object>> markAllAsRead() {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        int updated = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("markedRead", updated, "unreadCount", 0));
    }
}
