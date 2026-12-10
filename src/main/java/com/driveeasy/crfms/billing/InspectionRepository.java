package com.driveeasy.crfms.billing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {
    List<Inspection> findByBookingIdOrderByInspectedAtAsc(Long bookingId);
    Optional<Inspection> findByBookingIdAndType(Long bookingId, InspectionType type);
}
