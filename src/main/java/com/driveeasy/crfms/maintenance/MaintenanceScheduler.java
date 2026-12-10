package com.driveeasy.crfms.maintenance;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.common.interfaces.IFleetMaintenance;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaintenanceScheduler implements IFleetMaintenance {

    private final MaintenanceScheduleRepository scheduleRepository;
    private final MaintenanceRecordRepository recordRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public void inspectVehicle(Long vehicleId, String notes) {
        Vehicle v = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));
        MaintenanceRecord rec = new MaintenanceRecord();
        rec.setVehicle(v);
        rec.setServiceType("Fleet Inspection");
        rec.setServiceDate(LocalDate.now());
        rec.setOdometerAtServiceKm(v.getCurrentOdometerKm());
        rec.setCost(0.0);
        rec.setNotes(notes);
        recordRepository.save(rec);
    }

    @Override
    @Transactional
    public void scheduleMaintenance(Long vehicleId, String maintenanceType, double cost, String notes) {
        scheduleMaintenance(vehicleId, maintenanceType, LocalDate.now(), null, cost, notes, true);
    }

    @Transactional
    public MaintenanceSchedule scheduleMaintenance(Long vehicleId,
                                                   String maintenanceType,
                                                   LocalDate scheduledDate,
                                                   Double targetOdometerKm,
                                                   double cost,
                                                   String notes,
                                                   boolean startImmediately) {
        Vehicle v = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));

        MaintenanceSchedule ms = new MaintenanceSchedule();
        ms.setVehicle(v);
        ms.setMaintenanceType(maintenanceType);
        ms.setScheduledDate(scheduledDate != null ? scheduledDate : LocalDate.now());
        ms.setTargetOdometerKm(targetOdometerKm);
        ms.setCost(cost);
        ms.setNotes(notes);
        ms.setStatus(startImmediately ? MaintenanceStatus.IN_SERVICING : MaintenanceStatus.SCHEDULED);

        if (startImmediately) {
            v.setStatus(VehicleStatus.UNDER_MAINTENANCE);
            vehicleRepository.save(v);
        }
        return scheduleRepository.save(ms);
    }

    @Transactional
    public void startMaintenance(Long scheduleId) {
        MaintenanceSchedule ms = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found"));
        ms.setStatus(MaintenanceStatus.IN_SERVICING);
        Vehicle v = ms.getVehicle();
        v.setStatus(VehicleStatus.UNDER_MAINTENANCE);
        vehicleRepository.save(v);
        scheduleRepository.save(ms);
    }

    @Transactional
    public void completeMaintenance(Long scheduleId) {
        MaintenanceSchedule ms = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found"));
        ms.setStatus(MaintenanceStatus.COMPLETED);
        ms.setCompletedDate(LocalDate.now());
        scheduleRepository.save(ms);

        Vehicle v = ms.getVehicle();
        v.setStatus(VehicleStatus.AVAILABLE);
        v.setLastServiceOdometerKm(v.getCurrentOdometerKm());
        v.setNextServiceDueKm(v.getCurrentOdometerKm() + 5000.0);
        v.setNextServiceDueDate(LocalDate.now().plusMonths(3));
        vehicleRepository.save(v);

        MaintenanceRecord rec = new MaintenanceRecord();
        rec.setVehicle(v);
        rec.setServiceType(ms.getMaintenanceType());
        rec.setServiceDate(LocalDate.now());
        rec.setOdometerAtServiceKm(v.getCurrentOdometerKm());
        rec.setCost(ms.getCost());
        rec.setNotes(ms.getNotes());
        recordRepository.save(rec);
    }

    public List<Vehicle> getVehiclesDueForMaintenance() {
        return vehicleRepository.findAll().stream()
                .filter(Vehicle::isMaintenanceDueSoon)
                .toList();
    }

    @Scheduled(fixedRate = 3600000) // every hour
    public void checkMaintenanceAndOverdueRentals() {
        for (Vehicle v : getVehiclesDueForMaintenance()) {
            notificationService.notifyInApp(
                    "fleet@driveeasy.pk",
                    "Maintenance Alert: " + v.getFullName() + " (" + v.getLicensePlate()
                            + ") at " + Math.round(v.getCurrentOdometerKm()) + " km (Due: "
                            + Math.round(v.getNextServiceDueKm()) + " km / " + v.getNextServiceDueDate() + ").",
                    "MAINTENANCE"
            );
        }
        List<Booking> overdue = bookingRepository.findOverdueBookings(LocalDateTime.now());
        for (Booking b : overdue) {
            notificationService.notifyInApp(
                    "admin@driveeasy.pk",
                    "Overdue Rental: " + b.getBookingCode() + " (" + b.getVehicle().getFullName()
                            + ") was due at " + b.getEndDate() + ".",
                    "OVERDUE"
            );
        }
    }
}
