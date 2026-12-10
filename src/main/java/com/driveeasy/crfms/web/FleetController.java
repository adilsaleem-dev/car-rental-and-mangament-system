package com.driveeasy.crfms.web;

import com.driveeasy.crfms.billing.*;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.FileStorageService;
import com.driveeasy.crfms.maintenance.MaintenanceRecordRepository;
import com.driveeasy.crfms.maintenance.MaintenanceScheduleRepository;
import com.driveeasy.crfms.maintenance.MaintenanceScheduler;
import com.driveeasy.crfms.user.DriverRepository;
import com.driveeasy.crfms.vehicle.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/fleet")
@RequiredArgsConstructor
public class FleetController {

    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final DriverRepository driverRepository;
    private final MaintenanceScheduleRepository scheduleRepository;
    private final MaintenanceRecordRepository recordRepository;
    private final MaintenanceScheduler maintenanceScheduler;
    private final ChargeRepository chargeRepository;
    private final BillingService billingService;
    private final FileStorageService fileStorageService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Vehicle> all = vehicleRepository.findAll();
        long availableCount = all.stream().filter(v -> v.getStatus() == VehicleStatus.AVAILABLE).count();
        long bookedCount = all.stream().filter(v -> v.getStatus() == VehicleStatus.BOOKED).count();
        long rentedCount = all.stream().filter(v -> v.getStatus() == VehicleStatus.RENTED).count();
        long maintenanceCount = all.stream().filter(v -> v.getStatus() == VehicleStatus.UNDER_MAINTENANCE).count();

        model.addAttribute("vehicles", all);
        model.addAttribute("availableCount", availableCount);
        model.addAttribute("bookedCount", bookedCount);
        model.addAttribute("rentedCount", rentedCount);
        model.addAttribute("maintenanceCount", maintenanceCount);
        model.addAttribute("dueMaintenance", maintenanceScheduler.getVehiclesDueForMaintenance());
        model.addAttribute("pendingDisputes", chargeRepository.findByDisputeStatus(DisputeStatus.PENDING));
        return "fleet/dashboard";
    }

    @GetMapping("/vehicles")
    public String vehicles(Model model) {
        model.addAttribute("vehicles", vehicleRepository.findAll());
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        return "fleet/vehicles";
    }

    @PostMapping("/vehicles/add")
    public String addVehicle(@RequestParam String category,
                             @RequestParam String make,
                             @RequestParam String modelName,
                             @RequestParam int year,
                             @RequestParam String licensePlate,
                             @RequestParam TransmissionType transmission,
                             @RequestParam double baseDailyRate,
                             @RequestParam double currentOdometerKm,
                             @RequestParam double nextServiceDueKm,
                             @RequestParam Long branchId,
                             @RequestParam(required = false) String gpsLocation,
                             @RequestParam(required = false) MultipartFile photo,
                             RedirectAttributes ra) {
        Branch branch = branchRepository.findById(branchId).orElseThrow();
        Vehicle v = switch (category.toUpperCase()) {
            case "ECONOMY" -> new EconomyCar();
            case "SEDAN" -> new SedanCar();
            case "SUV" -> new SUV();
            case "VAN" -> new Van();
            case "LUXURY_CAR" -> new LuxuryCar();
            case "LUXURY_VAN" -> new LuxuryVan();
            default -> throw new IllegalArgumentException("Invalid vehicle category: " + category);
        };
        v.setVehicleID("VEH-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
        v.setMake(make.trim());
        v.setModel(modelName.trim());
        v.setYear(year);
        v.setLicensePlate(licensePlate.trim().toUpperCase());
        v.setTransmission(transmission);
        v.setBaseDailyRate(baseDailyRate);
        v.setCurrentOdometerKm(currentOdometerKm);
        v.setNextServiceDueKm(nextServiceDueKm);
        v.setNextServiceDueDate(LocalDate.now().plusMonths(3));
        v.setBranch(branch);
        v.setGpsLocation(gpsLocation != null && !gpsLocation.isBlank()
                ? gpsLocation : branch.getName() + " (" + branch.getCity() + ")");
        String photoPath = fileStorageService.storeFile(photo, "vehicles");
        v.setImageUrl(photoPath != null ? photoPath : "/uploads/vehicles/default-car.svg");

        vehicleRepository.save(v);
        ra.addFlashAttribute("success", "Vehicle " + v.getFullName() + " added to " + branch.getName());
        return "redirect:/fleet/vehicles";
    }

    @PostMapping("/vehicles/{id}/transfer")
    public String transferVehicle(@PathVariable Long id,
                                  @RequestParam Long branchId,
                                  RedirectAttributes ra) {
        Vehicle v = vehicleRepository.findById(id).orElseThrow();
        Branch b = branchRepository.findById(branchId).orElseThrow();
        v.setBranch(b);
        v.setGpsLocation(b.getName() + " (" + b.getCity() + ")");
        vehicleRepository.save(v);
        ra.addFlashAttribute("success", v.getFullName() + " transferred to " + b.getName());
        return "redirect:/fleet/vehicles";
    }

    @PostMapping("/vehicles/{id}/delete")
    public String deleteVehicle(@PathVariable Long id, RedirectAttributes ra) {
        try {
            vehicleRepository.deleteById(id);
            ra.addFlashAttribute("success", "Vehicle removed from fleet.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Cannot delete a vehicle with existing booking history.");
        }
        return "redirect:/fleet/vehicles";
    }

    @GetMapping("/drivers")
    public String drivers(Model model) {
        model.addAttribute("drivers", driverRepository.findAll());
        return "fleet/drivers";
    }

    @GetMapping("/maintenance")
    public String maintenance(Model model) {
        model.addAttribute("vehicles", vehicleRepository.findAll());
        model.addAttribute("dueVehicles", maintenanceScheduler.getVehiclesDueForMaintenance());
        model.addAttribute("schedules", scheduleRepository.findAllByOrderByScheduledDateAsc());
        model.addAttribute("records", recordRepository.findAll());
        return "fleet/maintenance";
    }

    @PostMapping("/maintenance/schedule")
    public String scheduleMaintenance(@RequestParam Long vehicleId,
                                      @RequestParam String maintenanceType,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduledDate,
                                      @RequestParam(required = false) Double targetOdometerKm,
                                      @RequestParam(defaultValue = "0") double cost,
                                      @RequestParam(required = false) String notes,
                                      @RequestParam(defaultValue = "true") boolean startImmediately,
                                      RedirectAttributes ra) {
        maintenanceScheduler.scheduleMaintenance(vehicleId, maintenanceType, scheduledDate, targetOdometerKm, cost, notes, startImmediately);
        ra.addFlashAttribute("success", "Maintenance scheduled.");
        return "redirect:/fleet/maintenance";
    }

    @PostMapping("/maintenance/{id}/start")
    public String startMaintenance(@PathVariable Long id, RedirectAttributes ra) {
        maintenanceScheduler.startMaintenance(id);
        ra.addFlashAttribute("success", "Vehicle placed UNDER_MAINTENANCE.");
        return "redirect:/fleet/maintenance";
    }

    @PostMapping("/maintenance/{id}/complete")
    public String completeMaintenance(@PathVariable Long id, RedirectAttributes ra) {
        maintenanceScheduler.completeMaintenance(id);
        ra.addFlashAttribute("success", "Maintenance completed! Vehicle is now AVAILABLE.");
        return "redirect:/fleet/maintenance";
    }

    @GetMapping("/disputes")
    public String disputes(Model model) {
        model.addAttribute("disputedCharges", chargeRepository.findByDisputedTrueOrderByIdDesc());
        return "fleet/disputes";
    }

    @PostMapping("/disputes/{chargeId}/resolve")
    public String resolveDispute(@PathVariable Long chargeId,
                                 @RequestParam DisputeStatus resolution,
                                 @RequestParam(required = false) Double adjustedAmount,
                                 @RequestParam(required = false) String notes,
                                 RedirectAttributes ra) {
        billingService.resolveChargeDispute(chargeId, resolution, adjustedAmount, notes);
        ra.addFlashAttribute("success", "Dispute resolved as " + resolution + ". Invoice & deposit refund recalculated.");
        return "redirect:/fleet/disputes";
    }
}
