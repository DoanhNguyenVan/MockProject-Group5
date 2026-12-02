package com.boxcinema.common.repository;

import com.boxcinema.common.entity.IncidentAffectedBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IncidentAffectedBookingRepository extends JpaRepository<IncidentAffectedBooking, Long> {
    List<IncidentAffectedBooking> findByIncidentReport_IdOrderByIdAsc(Long incidentReportId);
    Optional<IncidentAffectedBooking> findByIncidentReport_IdAndBooking_BookingId(Long incidentReportId, Long bookingId);
    List<IncidentAffectedBooking> findByRefundRequest_Id(Long refundRequestId);
    void deleteByIncidentReport_Id(Long incidentReportId);
}
