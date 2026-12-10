package com.driveeasy.crfms.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByLicensePlate(String licensePlate);
    List<Vehicle> findByStatus(VehicleStatus status);
    List<Vehicle> findByStatusNot(VehicleStatus status);
    List<Vehicle> findByBranchId(Long branchId);
}
