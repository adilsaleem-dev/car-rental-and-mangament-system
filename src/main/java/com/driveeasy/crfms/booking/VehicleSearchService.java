package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.vehicle.TransmissionType;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VehicleSearchService {

    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;

    public List<Vehicle> searchAvailableVehicles(String city,
                                                 Long branchId,
                                                 LocalDateTime startDate,
                                                 LocalDateTime endDate,
                                                 String category,
                                                 Double maxDailyPrice,
                                                 TransmissionType transmission) {
        List<Vehicle> candidates = vehicleRepository.findByStatusNot(VehicleStatus.UNDER_MAINTENANCE);

        return candidates.stream()
                .filter(v -> v.getBranch() != null && v.getBranch().isActive())
                .filter(v -> city == null || city.isBlank() || v.getBranch().getCity().equalsIgnoreCase(city.trim()))
                .filter(v -> branchId == null || v.getBranch().getId().equals(branchId))
                .filter(v -> category == null || category.isBlank() || matchesCategory(v, category))
                .filter(v -> maxDailyPrice == null || v.getBaseDailyRate() <= maxDailyPrice)
                .filter(v -> transmission == null || v.getTransmission() == transmission)
                .filter(v -> isAvailableForWindow(v, startDate, endDate))
                .collect(Collectors.toList());
    }

    public boolean isAvailableForWindow(Vehicle vehicle, LocalDateTime startDate, LocalDateTime endDate) {
        if (vehicle.getStatus() == VehicleStatus.UNDER_MAINTENANCE) {
            return false;
        }
        if (startDate == null || endDate == null) {
            return vehicle.getStatus() == VehicleStatus.AVAILABLE;
        }
        return bookingRepository.findOverlappingBookings(vehicle.getId(), startDate, endDate).isEmpty();
    }

    private boolean matchesCategory(Vehicle v, String category) {
        return v.getClass().getSimpleName().equalsIgnoreCase(category.trim());
    }
}
