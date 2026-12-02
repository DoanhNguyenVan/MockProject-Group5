package com.boxcinema.common.repository;

import com.boxcinema.common.entity.RefundRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefundRequestRepository extends JpaRepository<RefundRequest, Long> {
    Optional<RefundRequest> findByRequestCodeIgnoreCase(String requestCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rr FROM RefundRequest rr WHERE rr.id = :id")
    Optional<RefundRequest> findByIdForUpdate(@Param("id") Long id);

    List<RefundRequest> findByIdIn(Collection<Long> ids);

    List<RefundRequest> findByCustomerUser_UserIdOrderByCreatedAtDesc(Long userId);

    List<RefundRequest> findByPurchaseEmailIgnoreCaseOrderByCreatedAtDesc(String purchaseEmail);

    @Query("""
            SELECT rr FROM RefundRequest rr
            WHERE (:cinemaId IS NULL OR rr.cinema.cinemaId = :cinemaId)
              AND (:status IS NULL OR rr.requestStatus = :status)
              AND (:payoutStatus IS NULL OR rr.payoutStatus = :payoutStatus)
              AND (:search IS NULL OR LOWER(rr.requestCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.purchaseEmail) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.submittedOrderCode) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY rr.createdAt DESC
            """)
    Page<RefundRequest> searchRefundRequests(@Param("cinemaId") Long cinemaId,
                                             @Param("status") String status,
                                             @Param("payoutStatus") String payoutStatus,
                                             @Param("search") String search,
                                             Pageable pageable);

    @Query("""
            SELECT rr FROM RefundRequest rr
            LEFT JOIN rr.reviewedBy rev
            WHERE (:cinemaId IS NULL OR rr.cinema.cinemaId = :cinemaId)
              AND (:applyStatuses = false
                   OR UPPER(rr.requestStatus) IN :statuses
                   OR UPPER(COALESCE(rr.workflowStatus, '')) IN :statuses)
              AND (:payoutStatus IS NULL
                   OR UPPER(COALESCE(rr.payoutStatus, '')) = UPPER(:payoutStatus)
                   OR UPPER(COALESCE(rr.workflowStatus, '')) = UPPER(:payoutStatus)
                   OR (UPPER(:payoutStatus) = 'SUCCESS' AND UPPER(COALESCE(rr.payoutStatus, '')) = 'SUCCEEDED')
                   OR (UPPER(:payoutStatus) = 'SUCCEEDED' AND UPPER(COALESCE(rr.workflowStatus, '')) = 'SUCCESS')
                   OR (UPPER(:payoutStatus) = 'PAYOUT_PENDING' AND UPPER(COALESCE(rr.payoutStatus, '')) = 'AWAITING_APPROVAL'))
              AND (:reasonCategory IS NULL OR UPPER(rr.reasonCategory) = UPPER(:reasonCategory))
              AND (:verifierId IS NULL OR rev.userId = :verifierId)
              AND (:verifierSearch IS NULL
                   OR LOWER(COALESCE(rev.fullName, '')) LIKE LOWER(CONCAT('%', :verifierSearch, '%'))
                   OR LOWER(COALESCE(rev.email, '')) LIKE LOWER(CONCAT('%', :verifierSearch, '%')))
              AND (:minAmount IS NULL OR (CASE WHEN rr.approvedCashTotal > 0 THEN rr.approvedCashTotal ELSE rr.requestedCashTotal END) >= :minAmount)
              AND (:maxAmount IS NULL OR (CASE WHEN rr.approvedCashTotal > 0 THEN rr.approvedCashTotal ELSE rr.requestedCashTotal END) <= :maxAmount)
              AND (:fromDate IS NULL OR rr.createdAt >= :fromDate)
              AND (:toDate IS NULL OR rr.createdAt <= :toDate)
              AND (:itemCategory IS NULL
                   OR EXISTS (SELECT rri FROM RefundRequestItem rri
                              WHERE rri.refundRequest = rr
                                AND ((UPPER(:itemCategory) = 'TICKET' AND rri.itemKind = 'TICKET')
                                     OR (UPPER(:itemCategory) = 'FOOD' AND rri.itemKind = 'FOOD_ITEM')
                                     OR (UPPER(:itemCategory) = 'COMBO' AND rri.itemKind IN ('FOOD_ITEM', 'COMBO_COMPONENT'))
                                     OR UPPER(rri.itemKind) = UPPER(:itemCategory))))
              AND (:hasIncident IS NULL
                   OR (:hasIncident = true AND EXISTS (
                       SELECT ir FROM IncidentReport ir
                       WHERE ir.status = 'VERIFIED'
                         AND (ir.booking = rr.booking OR (rr.booking.showtime IS NOT NULL AND ir.showtime = rr.booking.showtime))
                   ))
                   OR (:hasIncident = false AND NOT EXISTS (
                       SELECT ir FROM IncidentReport ir
                       WHERE ir.status = 'VERIFIED'
                         AND (ir.booking = rr.booking OR (rr.booking.showtime IS NOT NULL AND ir.showtime = rr.booking.showtime))
                   )))
              AND (:search IS NULL
                   OR LOWER(rr.requestCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.purchaseEmail) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.submittedOrderCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.booking.bookingCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(rr.customerName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY rr.createdAt DESC
            """)
    Page<RefundRequest> searchRefundRequestsFiltered(@Param("cinemaId") Long cinemaId,
                                                     @Param("applyStatuses") boolean applyStatuses,
                                                     @Param("statuses") Collection<String> statuses,
                                                     @Param("payoutStatus") String payoutStatus,
                                                     @Param("reasonCategory") String reasonCategory,
                                                     @Param("verifierId") Long verifierId,
                                                     @Param("verifierSearch") String verifierSearch,
                                                     @Param("minAmount") BigDecimal minAmount,
                                                     @Param("maxAmount") BigDecimal maxAmount,
                                                     @Param("fromDate") LocalDateTime fromDate,
                                                     @Param("toDate") LocalDateTime toDate,
                                                     @Param("itemCategory") String itemCategory,
                                                     @Param("hasIncident") Boolean hasIncident,
                                                     @Param("search") String search,
                                                     Pageable pageable);

    default Page<RefundRequest> searchRefundRequestsFiltered(Long cinemaId,
                                                             boolean applyStatuses,
                                                             Collection<String> statuses,
                                                             String payoutStatus,
                                                             String reasonCategory,
                                                             Long verifierId,
                                                             String verifierSearch,
                                                             BigDecimal minAmount,
                                                             BigDecimal maxAmount,
                                                             LocalDateTime fromDate,
                                                             LocalDateTime toDate,
                                                             String search,
                                                             Pageable pageable) {
        return searchRefundRequestsFiltered(cinemaId, applyStatuses, statuses, payoutStatus, reasonCategory,
                verifierId, verifierSearch, minAmount, maxAmount, fromDate, toDate, null, null, search, pageable);
    }

    @Query("""
            SELECT rr FROM RefundRequest rr
            LEFT JOIN rr.reviewedBy rev
            WHERE (:cinemaId IS NULL OR rr.cinema.cinemaId = :cinemaId)
              AND (:applyStatuses = false
                   OR UPPER(rr.requestStatus) IN :statuses
                   OR UPPER(COALESCE(rr.workflowStatus, '')) IN :statuses)
              AND (:payoutStatus IS NULL
                   OR UPPER(COALESCE(rr.payoutStatus, '')) = UPPER(:payoutStatus)
                   OR UPPER(COALESCE(rr.workflowStatus, '')) = UPPER(:payoutStatus)
                   OR (UPPER(:payoutStatus) = 'SUCCESS' AND UPPER(COALESCE(rr.payoutStatus, '')) = 'SUCCEEDED')
                   OR (UPPER(:payoutStatus) = 'SUCCEEDED' AND UPPER(COALESCE(rr.workflowStatus, '')) = 'SUCCESS')
                   OR (UPPER(:payoutStatus) = 'PAYOUT_PENDING' AND UPPER(COALESCE(rr.payoutStatus, '')) = 'AWAITING_APPROVAL'))
              AND (:reasonCategory IS NULL OR UPPER(rr.reasonCategory) = UPPER(:reasonCategory))
              AND (:refundMethod IS NULL OR UPPER(COALESCE(rr.refundMethod, '')) = UPPER(:refundMethod))
              AND (:appealStatus IS NULL
                   OR EXISTS (SELECT ra FROM RefundAppeal ra
                              WHERE ra.refundRequest = rr
                                AND UPPER(ra.status) = UPPER(:appealStatus)))
              AND (:verifierId IS NULL OR rev.userId = :verifierId)
              AND (:verifierSearch IS NULL
                   OR LOWER(COALESCE(rev.fullName, '')) LIKE LOWER(CONCAT('%', :verifierSearch, '%'))
                   OR LOWER(COALESCE(rev.email, '')) LIKE LOWER(CONCAT('%', :verifierSearch, '%')))
              AND (:minAmount IS NULL OR (CASE WHEN rr.approvedCashTotal > 0 THEN rr.approvedCashTotal ELSE rr.requestedCashTotal END) >= :minAmount)
              AND (:maxAmount IS NULL OR (CASE WHEN rr.approvedCashTotal > 0 THEN rr.approvedCashTotal ELSE rr.requestedCashTotal END) <= :maxAmount)
              AND (:fromDate IS NULL OR rr.createdAt >= :fromDate)
              AND (:toDate IS NULL OR rr.createdAt <= :toDate)
              AND (:itemCategory IS NULL
                   OR EXISTS (SELECT rri FROM RefundRequestItem rri
                              WHERE rri.refundRequest = rr
                                AND ((UPPER(:itemCategory) = 'TICKET' AND rri.itemKind = 'TICKET')
                                     OR (UPPER(:itemCategory) = 'FOOD' AND rri.itemKind = 'FOOD_ITEM')
                                     OR (UPPER(:itemCategory) = 'COMBO' AND rri.itemKind IN ('FOOD_ITEM', 'COMBO_COMPONENT'))
                                     OR UPPER(rri.itemKind) = UPPER(:itemCategory))))
              AND (:hasIncident IS NULL
                   OR (:hasIncident = true AND EXISTS (
                       SELECT ir FROM IncidentReport ir
                       WHERE ir.status = 'VERIFIED'
                         AND (ir.booking = rr.booking OR (rr.booking.showtime IS NOT NULL AND ir.showtime = rr.booking.showtime))
                   ))
                   OR (:hasIncident = false AND NOT EXISTS (
                       SELECT ir FROM IncidentReport ir
                       WHERE ir.status = 'VERIFIED'
                         AND (ir.booking = rr.booking OR (rr.booking.showtime IS NOT NULL AND ir.showtime = rr.booking.showtime))
                   )))
              AND (:search IS NULL
                   OR LOWER(rr.requestCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.purchaseEmail) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.submittedOrderCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rr.booking.bookingCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(rr.customerName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR EXISTS (SELECT ptx FROM PayOsPayoutTransaction ptx
                              WHERE ptx.refundRequest = rr
                                AND (LOWER(ptx.referenceId) LIKE LOWER(CONCAT('%', :search, '%'))
                                     OR LOWER(COALESCE(ptx.payosPayoutId, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                     OR LOWER(COALESCE(ptx.payosTransactionId, '')) LIKE LOWER(CONCAT('%', :search, '%')))))
            """)
    Page<RefundRequest> searchRefundRequestsAdvanced(@Param("cinemaId") Long cinemaId,
                                                     @Param("applyStatuses") boolean applyStatuses,
                                                     @Param("statuses") Collection<String> statuses,
                                                     @Param("payoutStatus") String payoutStatus,
                                                     @Param("reasonCategory") String reasonCategory,
                                                     @Param("refundMethod") String refundMethod,
                                                     @Param("appealStatus") String appealStatus,
                                                     @Param("verifierId") Long verifierId,
                                                     @Param("verifierSearch") String verifierSearch,
                                                     @Param("minAmount") BigDecimal minAmount,
                                                     @Param("maxAmount") BigDecimal maxAmount,
                                                     @Param("fromDate") LocalDateTime fromDate,
                                                     @Param("toDate") LocalDateTime toDate,
                                                     @Param("itemCategory") String itemCategory,
                                                     @Param("hasIncident") Boolean hasIncident,
                                                     @Param("search") String search,
                                                     Pageable pageable);

    List<RefundRequest> findByBooking_BookingIdOrderByCreatedAtDesc(Long bookingId);

    List<RefundRequest> findByIncidentReport_IdOrderByCreatedAtDesc(Long incidentId);
}
