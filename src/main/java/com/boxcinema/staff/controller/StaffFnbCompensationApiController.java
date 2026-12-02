package com.boxcinema.staff.controller;

import com.boxcinema.common.util.SecurityContextUtils;
import com.boxcinema.refund.service.FnbCompensationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/staff/fnb-compensation")
@PreAuthorize("hasAnyRole('STAFF', 'MANAGER', 'ADMIN')")
public class StaffFnbCompensationApiController {

    private final FnbCompensationService fnbCompensationService;

    public StaffFnbCompensationApiController(FnbCompensationService fnbCompensationService) {
        this.fnbCompensationService = fnbCompensationService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listCases(@RequestParam(required = false) String status) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        return ResponseEntity.ok(fnbCompensationService.listCasesForActor(userId, status));
    }

    @PostMapping("/report")
    public ResponseEntity<Map<String, Object>> reportIssue(@RequestBody Map<String, Object> body) {
        Long userId = SecurityContextUtils.resolveCurrentUserId();
        String bookingCode = body != null && body.get("bookingCode") != null ? String.valueOf(body.get("bookingCode")) : null;
        Long bookingFoodItemId = toLong(body != null ? body.get("bookingFoodItemId") : null);
        Long compId = toLong(body != null ? body.get("bookingFoodItemComponentId") : null);
        int qty = body != null && body.get("quantity") != null ? Integer.parseInt(String.valueOf(body.get("quantity"))) : 1;
        String issueType = body != null && body.get("issueType") != null ? String.valueOf(body.get("issueType")) : "PAID_BUT_UNAVAILABLE";
        String note = body != null && body.get("note") != null ? String.valueOf(body.get("note")) : null;
        boolean foodSafety = body != null && Boolean.TRUE.equals(body.get("foodSafetyAlert"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fnbCompensationService.reportIssue(bookingCode, bookingFoodItemId, compId, qty, issueType, note, foodSafety, userId));
    }

    private static Long toLong(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() || "null".equalsIgnoreCase(s) ? null : Long.parseLong(s);
    }
}
