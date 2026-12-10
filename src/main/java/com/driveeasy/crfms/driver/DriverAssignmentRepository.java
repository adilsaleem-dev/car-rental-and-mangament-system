package com.driveeasy.crfms.driver;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {
    List<DriverAssignment> findByDriverIdOrderByAssignedAtDesc(Long driverId);
    Optional<DriverAssignment> findByBookingId(Long bookingId);
}
