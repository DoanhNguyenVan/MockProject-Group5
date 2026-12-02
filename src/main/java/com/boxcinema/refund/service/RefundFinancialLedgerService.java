package com.boxcinema.refund.service;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.RefundFinancialLedgerEntry;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.RefundFinancialLedgerRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RefundFinancialLedgerService {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final RefundFinancialLedgerRepository ledgerRepository;

    @Autowired(required = false)
    private CinemaRepository cinemaRepository;

    public RefundFinancialLedgerService(RefundFinancialLedgerRepository ledgerRepository) {
        this.ledgerRepository = ledgerRepository;
    }

    @Transactional
    public RefundFinancialLedgerEntry recordEntry(String eventType,
                                                  String idempotencyKey,
                                                  Long cinemaId,
                                                  Long bookingId,
                                                  Long refundRequestId,
                                                  Long fnbCaseId,
                                                  Long payoutTransactionId,
                                                  Long voucherRecoveryId,
                                                  User actor,
                                                  long amountVnd,
                                                  long voucherValueVnd,
                                                  long feeVnd,
                                                  Map<String, ?> details) {
        if (ledgerRepository == null) {
            return null;
        }
        String key = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : (eventType + ":" + UUID.randomUUID());
        Optional<RefundFinancialLedgerEntry> existing = ledgerRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return existing.get();
        }
        RefundFinancialLedgerEntry entry = new RefundFinancialLedgerEntry();
        entry.setEntryCode("LDG-" + LocalDateTime.now().format(FMT) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        entry.setIdempotencyKey(key);
        entry.setEventType(eventType != null ? eventType.trim().toUpperCase(Locale.ROOT) : "UNKNOWN");
        entry.setCinemaId(cinemaId);
        entry.setBookingId(bookingId);
        entry.setRefundRequestId(refundRequestId);
        entry.setFnbCaseId(fnbCaseId);
        entry.setPayoutTransactionId(payoutTransactionId);
        entry.setVoucherRecoveryId(voucherRecoveryId);
        entry.setActorUserId(actor != null ? actor.getUserId() : null);
        entry.setActorRole(actor != null ? actor.getRole() : null);
        entry.setAmountVnd(amountVnd);
        entry.setVoucherValueVnd(voucherValueVnd);
        entry.setFeeVnd(feeVnd);
        entry.setCurrency("VND");
        entry.setDetailsJson(serializeJson(details));
        return ledgerRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> listLedger(Long cinemaId, Long refundRequestId, String eventType, int page, int size) {
        Map<Long, String> cinemaNames = cinemaRepository != null
                ? cinemaRepository.findAll().stream().collect(Collectors.toMap(Cinema::getCinemaId, Cinema::getCinemaName, (a, b) -> a))
                : Map.of();
        String cleanEvent = (eventType != null && !eventType.isBlank()) ? eventType.trim().toUpperCase(Locale.ROOT) : null;
        List<RefundFinancialLedgerEntry> source;
        if (refundRequestId != null) {
            source = ledgerRepository.findByRefundRequestIdOrderByCreatedAtAscIdAsc(refundRequestId);
        } else if (cinemaId != null) {
            source = ledgerRepository.findByCinemaIdOrderByCreatedAtDescIdDesc(cinemaId);
        } else {
            source = ledgerRepository.findAllByOrderByCreatedAtDescIdDesc();
        }
        List<Map<String, Object>> filtered = source.stream()
                .filter(e -> cinemaId == null || cinemaId.equals(e.getCinemaId()))
                .filter(e -> refundRequestId == null || refundRequestId.equals(e.getRefundRequestId()))
                .filter(e -> cleanEvent == null || cleanEvent.equalsIgnoreCase(e.getEventType()))
                .map(e -> toDto(e, cinemaNames))
                .toList();

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        int from = Math.min(safePage * safeSize, filtered.size());
        int to = Math.min(from + safeSize, filtered.size());
        return new PageImpl<>(filtered.subList(from, to), PageRequest.of(safePage, safeSize), filtered.size());
    }

    private Map<String, Object> toDto(RefundFinancialLedgerEntry e, Map<Long, String> cinemaNames) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("entryCode", e.getEntryCode());
        m.put("idempotencyKey", e.getIdempotencyKey());
        m.put("eventType", e.getEventType());
        m.put("cinemaId", e.getCinemaId());
        m.put("cinemaName", e.getCinemaId() != null ? cinemaNames.getOrDefault(e.getCinemaId(), "Cinema #" + e.getCinemaId()) : null);
        m.put("bookingId", e.getBookingId());
        m.put("refundRequestId", e.getRefundRequestId());
        m.put("fnbCaseId", e.getFnbCaseId());
        m.put("payoutTransactionId", e.getPayoutTransactionId());
        m.put("voucherRecoveryId", e.getVoucherRecoveryId());
        m.put("actorUserId", e.getActorUserId());
        m.put("actorRole", e.getActorRole());
        m.put("amountVnd", e.getAmountVnd());
        m.put("voucherValueVnd", e.getVoucherValueVnd());
        m.put("feeVnd", e.getFeeVnd());
        m.put("currency", e.getCurrency());
        m.put("detailsJson", e.getDetailsJson());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }

    private static String serializeJson(Map<String, ?> details) {
        if (details == null || details.isEmpty()) {
            return "{}";
        }
        try {
            return JSON.writeValueAsString(details);
        } catch (Exception ex) {
            return "{}";
        }
    }
}
