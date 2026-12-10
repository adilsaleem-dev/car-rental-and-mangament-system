package com.driveeasy.crfms.driver;

import com.driveeasy.crfms.common.interfaces.IDriverOperations;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.Driver;
import com.driveeasy.crfms.user.DriverRepository;
import com.driveeasy.crfms.user.DriverStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DriverService implements IDriverOperations {

    private final DriverAssignmentRepository assignmentRepository;
    private final DriverRepository driverRepository;
    private final NotificationService notificationService;

    @Override
    public List<DriverAssignment> viewAssignedTrips(Long driverId) {
        return assignmentRepository.findByDriverIdOrderByAssignedAtDesc(driverId);
    }

    @Transactional
    public void acceptTrip(Long assignmentId, Long driverId) {
        DriverAssignment a = getOwnedAssignment(assignmentId, driverId);
        a.setStatus(AssignmentStatus.ACCEPTED);
        a.setAcceptedAt(LocalDateTime.now());
        assignmentRepository.save(a);
    }

    @Transactional
    public void declineTrip(Long assignmentId, Long driverId) {
        DriverAssignment a = getOwnedAssignment(assignmentId, driverId);
        a.setStatus(AssignmentStatus.DECLINED);
        Driver d = a.getDriver();
        d.setAvailable(true);
        d.setStatus(DriverStatus.AVAILABLE);
        driverRepository.save(d);
        assignmentRepository.save(a);
        notificationService.notifyInApp(
                "staff.psh@driveeasy.pk",
                "Driver " + d.getName() + " declined trip " + a.getBooking().getBookingCode() + ". Please reassign.",
                "DRIVER"
        );
    }

    @Transactional
    public void startTrip(Long assignmentId, Long driverId) {
        DriverAssignment a = getOwnedAssignment(assignmentId, driverId);
        a.setStatus(AssignmentStatus.IN_PROGRESS);
        a.setStartedAt(LocalDateTime.now());
        assignmentRepository.save(a);
    }

    @Transactional
    public void endTrip(Long assignmentId, Long driverId) {
        DriverAssignment a = getOwnedAssignment(assignmentId, driverId);
        a.setStatus(AssignmentStatus.COMPLETED);
        a.setEndedAt(LocalDateTime.now());
        Driver d = a.getDriver();
        d.setAvailable(true);
        d.setStatus(DriverStatus.AVAILABLE);
        driverRepository.save(d);
        assignmentRepository.save(a);
    }

    @Transactional
    public void reportIncident(Long assignmentId, Long driverId, String incidentReport) {
        DriverAssignment a = getOwnedAssignment(assignmentId, driverId);
        a.setIncidentReport(incidentReport);
        assignmentRepository.save(a);
        notificationService.notifyInApp(
                "fleet@driveeasy.pk",
                "Driver Incident Report on " + a.getBooking().getBookingCode()
                        + " (" + a.getBooking().getVehicle().getLicensePlate() + "): " + incidentReport,
                "INCIDENT"
        );
    }

    private DriverAssignment getOwnedAssignment(Long assignmentId, Long driverId) {
        DriverAssignment a = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
        if (!a.getDriver().getId().equals(driverId)) {
            throw new SecurityException("Unauthorized trip access");
        }
        return a;
    }
}
