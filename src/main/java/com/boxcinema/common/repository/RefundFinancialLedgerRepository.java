package com.boxcinema.common.repository;

import com.boxcinema.common.entity.RefundFinancialLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RefundFinancialLedgerRepository extends JpaRepository<RefundFinancialLedgerEntry, Long> {

    Optional<RefundFinancialLedgerEntry> findByIdempotencyKey(String idempotencyKey);

    List<RefundFinancialLedgerEntry> findAllByOrderByCreatedAtDescIdDesc();

    List<RefundFinancialLedgerEntry> findByCinemaIdOrderByCreatedAtDescIdDesc(Long cinemaId);

    List<RefundFinancialLedgerEntry> findByRefundRequestIdOrderByCreatedAtAscIdAsc(Long refundRequestId);
}
