package com.boxcinema.common.repository;

import com.boxcinema.common.entity.Inquiry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InquiryRepository extends JpaRepository<Inquiry, Long> {
    List<Inquiry> findByEmailOrderByCreatedAtDesc(String email);
    List<Inquiry> findByInquiryStatusOrderByCreatedAtDesc(String inquiryStatus);

    long countByInquiryStatus(String inquiryStatus);
    long countByCinema_CinemaId(Long cinemaId);
    long countByInquiryStatusAndCinema_CinemaId(String inquiryStatus, Long cinemaId);

    @Query(value = "SELECT i FROM Inquiry i LEFT JOIN FETCH i.cinema c WHERE " +
           "(:cinemaId IS NULL OR c.cinemaId = :cinemaId) AND " +
           "(:status IS NULL OR :status = '' OR i.inquiryStatus = :status) AND " +
           "(:topic IS NULL OR :topic = '' OR LOWER(i.inquiryTopic) = LOWER(:topic)) AND " +
           "(:search IS NULL OR :search = '' OR " +
           " LOWER(i.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(i.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(i.phone) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(i.message) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " CAST(i.inquiryId AS string) LIKE CONCAT('%', :search, '%')) " +
           "ORDER BY i.createdAt DESC",
           countQuery = "SELECT COUNT(i) FROM Inquiry i WHERE " +
           "(:cinemaId IS NULL OR i.cinema.cinemaId = :cinemaId) AND " +
           "(:status IS NULL OR :status = '' OR i.inquiryStatus = :status) AND " +
           "(:topic IS NULL OR :topic = '' OR LOWER(i.inquiryTopic) = LOWER(:topic)) AND " +
           "(:search IS NULL OR :search = '' OR " +
           " LOWER(i.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(i.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(i.phone) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(i.message) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " CAST(i.inquiryId AS string) LIKE CONCAT('%', :search, '%'))")
    Page<Inquiry> findWithFilters(@Param("cinemaId") Long cinemaId,
                                  @Param("status") String status,
                                  @Param("topic") String topic,
                                  @Param("search") String search,
                                  Pageable pageable);

    default Page<Inquiry> findWithFilters(String status, String topic, String search, Pageable pageable) {
        return findWithFilters(null, status, topic, search, pageable);
    }
}
