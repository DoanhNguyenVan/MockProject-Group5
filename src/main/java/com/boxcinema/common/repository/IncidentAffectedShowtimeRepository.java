package com.boxcinema.common.repository;

import com.boxcinema.common.entity.IncidentAffectedShowtime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidentAffectedShowtimeRepository extends JpaRepository<IncidentAffectedShowtime, Long> {
    List<IncidentAffectedShowtime> findByIncidentReport_IdOrderByScheduledStartAtAsc(Long incidentReportId);
    boolean existsByIncidentReport_IdAndShowtime_ShowtimeId(Long incidentReportId, Long showtimeId);
    List<IncidentAffectedShowtime> findByShowtime_ShowtimeId(Long showtimeId);
    void deleteByIncidentReport_Id(Long incidentReportId);
}
