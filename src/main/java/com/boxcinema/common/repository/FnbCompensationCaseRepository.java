package com.boxcinema.common.repository;

import com.boxcinema.common.entity.FnbCompensationCase;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FnbCompensationCaseRepository extends JpaRepository<FnbCompensationCase, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM FnbCompensationCase c WHERE c.id = :id")
    Optional<FnbCompensationCase> findByIdForUpdate(@Param("id") Long id);

    Optional<FnbCompensationCase> findByCaseCode(String caseCode);

    List<FnbCompensationCase> findByCinemaIdOrderByCreatedAtDescIdDesc(Long cinemaId);

    List<FnbCompensationCase> findByBookingIdOrderByCreatedAtDescIdDesc(Long bookingId);

    List<FnbCompensationCase> findAllByOrderByCreatedAtDescIdDesc();
}
