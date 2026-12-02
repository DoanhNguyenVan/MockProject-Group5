package com.boxcinema.common.repository;

import com.boxcinema.common.entity.OperationalAnomalyAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OperationalAnomalyAlertRepository extends JpaRepository<OperationalAnomalyAlert, Long> {

    Optional<OperationalAnomalyAlert> findByDedupKey(String dedupKey);

    List<OperationalAnomalyAlert> findAllByOrderByDetectedAtDescIdDesc();

    List<OperationalAnomalyAlert> findByManagerUserIdOrderByDetectedAtDescIdDesc(Long managerUserId);

    List<OperationalAnomalyAlert> findByCinemaIdOrderByDetectedAtDescIdDesc(Long cinemaId);

    long countByStatusIgnoreCase(String status);
}
