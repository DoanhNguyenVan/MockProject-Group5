package com.boxcinema.common.repository;

import com.boxcinema.common.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {

    Optional<Promotion> findByVoucherCodeIgnoreCase(String voucherCode);

    List<Promotion> findByCinema_CinemaIdOrderByPromotionIdDesc(Long cinemaId);

    boolean existsByVoucherCodeIgnoreCase(String voucherCode);

    boolean existsByVoucherCodeIgnoreCaseAndPromotionIdNot(String voucherCode, Long promotionId);

    /** All ACTIVE promotions whose window covers now and match optional cinemaId (null cinema = global). */
    @Query("SELECT p FROM Promotion p WHERE p.status = 'ACTIVE' " +
           "AND (p.startAt IS NULL OR p.startAt <= :now) " +
           "AND (p.endAt IS NULL OR p.endAt >= :now) " +
           "AND (p.minOrderAmount IS NULL OR p.minOrderAmount <= :orderAmount) " +
           "AND (:cinemaId IS NULL OR p.cinema IS NULL OR p.cinema.cinemaId = :cinemaId) " +
           "ORDER BY p.discountValue DESC")
    List<Promotion> findAvailableForOrder(@Param("now") LocalDateTime now,
                                          @Param("orderAmount") BigDecimal orderAmount,
                                          @Param("cinemaId") Long cinemaId);

    default List<Promotion> findAvailableForOrder(LocalDateTime now, BigDecimal orderAmount) {
        return findAvailableForOrder(now, orderAmount, null);
    }

    /** Count how many times a user has used a specific promotion via bookings. */
    @Query(value = "SELECT COUNT(*) FROM bookings b WHERE b.promotion_id = :promotionId AND b.user_id = :userId " +
                   "AND b.booking_status NOT IN ('CANCELLED', 'DRAFT')", nativeQuery = true)
    long countUsageByUser(@Param("promotionId") Long promotionId, @Param("userId") Long userId);

    /** Count total usage of a promotion. */
    @Query(value = "SELECT COUNT(*) FROM bookings b WHERE b.promotion_id = :promotionId " +
                   "AND b.booking_status NOT IN ('CANCELLED', 'DRAFT')", nativeQuery = true)
    long countTotalUsage(@Param("promotionId") Long promotionId);
}
