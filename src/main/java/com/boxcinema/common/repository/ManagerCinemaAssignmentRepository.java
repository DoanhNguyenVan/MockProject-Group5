package com.boxcinema.common.repository;

import com.boxcinema.common.entity.ManagerCinemaAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ManagerCinemaAssignmentRepository extends JpaRepository<ManagerCinemaAssignment, Long> {

    List<ManagerCinemaAssignment> findByManagerUserIdOrderByEffectiveStartAtDescIdDesc(Long managerUserId);

    List<ManagerCinemaAssignment> findByCinemaIdOrderByEffectiveStartAtDescIdDesc(Long cinemaId);

    List<ManagerCinemaAssignment> findByCinemaIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(Long cinemaId, String status);

    List<ManagerCinemaAssignment> findByManagerUserIdAndStatusIgnoreCaseOrderByEffectiveStartAtDescIdDesc(Long managerUserId, String status);

    Optional<ManagerCinemaAssignment> findFirstByManagerUserIdAndCinemaIdAndStatusIgnoreCase(Long managerUserId, Long cinemaId, String status);

    List<ManagerCinemaAssignment> findByStatusIgnoreCase(String status);

    long countByCinemaIdAndCreatedAtAfter(Long cinemaId, LocalDateTime after);
}
