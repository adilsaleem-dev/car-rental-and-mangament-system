package com.driveeasy.crfms.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceScheduleRepository extends JpaRepository<MaintenanceSchedule, Long> {
    List<MaintenanceSchedule> findAllByOrderByScheduledDateAsc();
    List<MaintenanceSchedule> findByVehicleIdOrderByScheduledDateDesc(Long vehicleId);
    List<MaintenanceSchedule> findByStatusNot(MaintenanceStatus status);
}
