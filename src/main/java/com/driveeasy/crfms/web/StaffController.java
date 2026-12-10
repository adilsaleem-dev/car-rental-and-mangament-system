package com.driveeasy.crfms.web;

import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.FileStorageService;
import com.driveeasy.crfms.feedback.Complaint;
import com.driveeasy.crfms.feedback.ComplaintRepository;
import com.driveeasy.crfms.feedback.ComplaintStatus;
import com.driveeasy.crfms.user.*;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/staff")
@RequiredArgsConstructor
public class StaffController {

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final DriverRepository driverRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final VehicleRepository vehicleRepository;
    private final ComplaintRepository complaintRepository;
    private final FileStorageService fileStorageService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("pendingVerifications", customerRepository.findByVerificationStatusOrderByIdDesc(VerificationStatus.PENDING));
        model.addAttribute("pendingDriverBookings", bookingRepository.findByStatusOrderByStartDateAsc(BookingStatus.PENDING));
        model.addAttribute("bookedPickups", bookingRepository.findByStatusOrderByStartDateAsc(BookingStatus.BOOKED));
        model.addAttribute("activeRentals", bookingRepository.findByStatusOrderByStartDateAsc(BookingStatus.RENTED));
        model.addAttribute("openComplaints", complaintRepository.findByStatusNotOrderByCreatedAtDesc(ComplaintStatus.RESOLVED));
        model.addAttribute("availableDrivers", driverRepository.findByIsAvailableTrueAndActiveTrue());
        return "staff/dashboard";
    }

    @GetMapping("/verifications")
    public String verifications(Model model) {
        model.addAttribute("customers", customerRepository.findAll());
        return "staff/verifications";
    }

    @PostMapping("/verifications/{customerId}/review")
    public String reviewCustomer(@PathVariable Long customerId,
                                 @RequestParam boolean approved,
                                 @RequestParam(required = false) String reason,
                                 Authentication auth,
                                 RedirectAttributes ra) {
        User staff = userRepository.findByEmail(auth.getName()).orElseThrow();
        bookingService.verifyCustomer(customerId, approved, reason, staff.getId());
        ra.addFlashAttribute("success", approved ? "Customer documents approved." : "Customer documents rejected.");
        return "redirect:/staff/verifications";
    }

    @PostMapping("/verifications/{customerId}/blacklist")
    public String toggleBlacklist(@PathVariable Long customerId,
                                  @RequestParam boolean blacklist,
                                  @RequestParam(required = false) String reason,
                                  RedirectAttributes ra) {
        Customer c = customerRepository.findById(customerId).orElseThrow();
        c.setBlacklisted(blacklist);
        c.setBlacklistReason(blacklist ? reason : null);
        customerRepository.save(c);
        ra.addFlashAttribute("success", blacklist ? "Customer blacklisted." : "Customer removed from blacklist.");
        return "redirect:/staff/verifications";
    }

    @GetMapping("/bookings")
    public String bookings(Model model) {
        model.addAttribute("bookings", bookingRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("availableDrivers", driverRepository.findByIsAvailableTrueAndActiveTrue());
        return "staff/bookings";
    }

    @PostMapping("/bookings/{id}/assign-driver")
    public String assignDriver(@PathVariable Long id,
                               @RequestParam Long driverId,
                               RedirectAttributes ra) {
        try {
            bookingService.assignDriver(id, driverId);
            ra.addFlashAttribute("success", "Driver assigned and booking confirmed.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/staff/bookings";
    }

    @GetMapping("/walk-in")
    public String walkInPage(Model model) {
        model.addAttribute("customers", customerRepository.findAll().stream().filter(c -> !c.isBlacklisted()).toList());
        model.addAttribute("vehicles", vehicleRepository.findByStatus(VehicleStatus.AVAILABLE));
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        return "staff/walk-in";
    }

    @PostMapping("/walk-in")
    public String createWalkIn(@RequestParam Long customerId,
                               @RequestParam Long vehicleId,
                               @RequestParam Long pickupBranchId,
                               @RequestParam Long returnBranchId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
                               @RequestParam RentalMode rentalMode,
                               RedirectAttributes ra) {
        try {
            Booking b = bookingService.createBooking(customerId, vehicleId, pickupBranchId, returnBranchId,
                    startDate, endDate, rentalMode, "COUNTER-CASH");
            ra.addFlashAttribute("success", "Walk-in booking " + b.getBookingCode() + " created!");
            return "redirect:/staff/bookings";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/staff/walk-in";
        }
    }

    @GetMapping("/handover/{bookingId}")
    public String handoverPage(@PathVariable Long bookingId, Model model) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        model.addAttribute("booking", booking);
        return "staff/handover";
    }

    @PostMapping("/handover/{bookingId}")
    public String submitHandover(@PathVariable Long bookingId,
                                 @RequestParam double fuelLevel,
                                 @RequestParam double odometerKm,
                                 @RequestParam(required = false) String notes,
                                 @RequestParam(required = false) String customerSignature,
                                 @RequestParam(required = false) MultipartFile photo,
                                 Authentication auth,
                                 RedirectAttributes ra) {
        try {
            User staff = userRepository.findByEmail(auth.getName()).orElseThrow();
            String photoPath = fileStorageService.storeFile(photo, "inspections");
            bookingService.performPickupHandover(bookingId, fuelLevel, odometerKm, notes, photoPath, staff, customerSignature);
            ra.addFlashAttribute("success", "Pickup handover completed! Vehicle is now RENTED.");
            return "redirect:/staff/dashboard";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/staff/handover/" + bookingId;
        }
    }

    @GetMapping("/return/{bookingId}")
    public String returnPage(@PathVariable Long bookingId, Model model) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        model.addAttribute("booking", booking);
        model.addAttribute("now", LocalDateTime.now());
        return "staff/return";
    }

    @PostMapping("/return/{bookingId}")
    public String submitReturn(@PathVariable Long bookingId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime actualReturnDate,
                               @RequestParam double fuelLevel,
                               @RequestParam double odometerKm,
                               @RequestParam(defaultValue = "0") int tollCount,
                               @RequestParam(defaultValue = "false") boolean damageFlagged,
                               @RequestParam(defaultValue = "0") double repairCost,
                               @RequestParam(defaultValue = "1.0") double severityMultiplier,
                               @RequestParam(required = false) String notes,
                               @RequestParam(required = false) MultipartFile photo,
                               Authentication auth,
                               RedirectAttributes ra) {
        User staff = userRepository.findByEmail(auth.getName()).orElseThrow();
        String photoPath = fileStorageService.storeFile(photo, "inspections");
        Invoice inv = bookingService.performReturnInspection(
                bookingId, actualReturnDate, fuelLevel, odometerKm, tollCount,
                damageFlagged, repairCost, severityMultiplier, notes, photoPath, staff);
        ra.addFlashAttribute("success", "Return processed! Invoice " + inv.getInvoiceNumber() + " generated.");
        return "redirect:/staff/bookings";
    }

    @GetMapping("/complaints")
    public String complaints(Model model) {
        model.addAttribute("complaints", complaintRepository.findAllByOrderByCreatedAtDesc());
        return "staff/complaints";
    }

    @PostMapping("/complaints/{id}/resolve")
    public String resolveComplaint(@PathVariable Long id,
                                   @RequestParam String resolutionNotes,
                                   RedirectAttributes ra) {
        Complaint c = complaintRepository.findById(id).orElseThrow();
        c.setStatus(ComplaintStatus.RESOLVED);
        c.setResolutionNotes(resolutionNotes);
        c.setResolvedAt(LocalDateTime.now());
        complaintRepository.save(c);
        ra.addFlashAttribute("success", "Complaint marked as RESOLVED.");
        return "redirect:/staff/complaints";
    }
}
