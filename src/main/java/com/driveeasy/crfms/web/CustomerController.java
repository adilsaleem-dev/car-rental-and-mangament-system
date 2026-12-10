package com.driveeasy.crfms.web;

import com.driveeasy.crfms.billing.BillingService;
import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.FileStorageService;
import com.driveeasy.crfms.feedback.*;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.CustomerRepository;
import com.driveeasy.crfms.user.DocumentVerifier;
import com.driveeasy.crfms.user.VerificationStatus;
import com.driveeasy.crfms.vehicle.PricingService;
import com.driveeasy.crfms.vehicle.TransmissionType;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final VehicleSearchService searchService;
    private final BranchRepository branchRepository;
    private final PricingService pricingService;
    private final InvoiceRepository invoiceRepository;
    private final BillingService billingService;
    private final DocumentVerifier documentVerifier;
    private final FileStorageService fileStorageService;
    private final FeedbackRepository feedbackRepository;
    private final ComplaintRepository complaintRepository;

    private Customer getLoggedCustomer(Authentication auth) {
        return customerRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Customer profile not found"));
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        Customer customer = getLoggedCustomer(auth);
        List<Booking> bookings = bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        Booking activeBooking = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.RENTED || b.getStatus() == BookingStatus.BOOKED)
                .findFirst().orElse(null);

        model.addAttribute("customer", customer);
        model.addAttribute("bookings", bookings);
        model.addAttribute("activeBooking", activeBooking);
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        model.addAttribute("selfDriveReason", documentVerifier.getSelfDriveIneligibilityReason(customer, LocalDate.now()));
        return "customer/dashboard";
    }

    @GetMapping("/profile")
    public String profile(Authentication auth, Model model) {
        Customer customer = getLoggedCustomer(auth);
        model.addAttribute("customer", customer);
        model.addAttribute("selfDriveReason", documentVerifier.getSelfDriveIneligibilityReason(customer, LocalDate.now()));
        return "customer/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(Authentication auth,
                                @RequestParam String name,
                                @RequestParam String phone,
                                @RequestParam String cnicNumber,
                                @RequestParam String licenseNumber,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate licenseExpiryDate,
                                @RequestParam(required = false) MultipartFile cnicImage,
                                @RequestParam(required = false) MultipartFile licenseImage,
                                RedirectAttributes ra) {
        Customer c = getLoggedCustomer(auth);
        c.setName(name.trim());
        c.setPhone(phone.trim());
        c.setCnicNumber(cnicNumber.trim());
        c.setLicenseNumber(licenseNumber.trim());
        c.setDateOfBirth(dateOfBirth);
        c.setLicenseExpiryDate(licenseExpiryDate);

        if (cnicImage != null && !cnicImage.isEmpty()) {
            c.setCnicImagePath(fileStorageService.storeFile(cnicImage, "documents"));
        }
        if (licenseImage != null && !licenseImage.isEmpty()) {
            c.setLicenseImagePath(fileStorageService.storeFile(licenseImage, "documents"));
        }
        c.setVerificationStatus(VerificationStatus.PENDING);
        c.setRejectionReason(null);
        customerRepository.save(c);

        ra.addFlashAttribute("success", "Documents submitted for verification. Branch Staff will review them shortly.");
        return "redirect:/customer/profile";
    }

    @GetMapping("/search")
    public String search(Authentication auth,
                         @RequestParam(required = false) String city,
                         @RequestParam(required = false) Long branchId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
                         @RequestParam(required = false) String category,
                         @RequestParam(required = false) Double maxDailyPrice,
                         @RequestParam(required = false) TransmissionType transmission,
                         Model model) {
        Customer customer = getLoggedCustomer(auth);
        LocalDateTime effectiveStart = startDate != null ? startDate : LocalDateTime.now().plusHours(2);
        LocalDateTime effectiveEnd = endDate != null ? endDate : effectiveStart.plusDays(2);

        model.addAttribute("customer", customer);
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        model.addAttribute("vehicles", searchService.searchAvailableVehicles(
                city, branchId, effectiveStart, effectiveEnd, category, maxDailyPrice, transmission));
        model.addAttribute("pricing", pricingService.getConfig());
        model.addAttribute("city", city);
        model.addAttribute("branchId", branchId);
        model.addAttribute("startDate", effectiveStart);
        model.addAttribute("endDate", effectiveEnd);
        model.addAttribute("category", category);
        model.addAttribute("maxDailyPrice", maxDailyPrice);
        model.addAttribute("transmission", transmission);
        model.addAttribute("selfDriveReason", documentVerifier.getSelfDriveIneligibilityReason(customer, effectiveStart.toLocalDate()));
        return "customer/search";
    }

    @PostMapping("/book")
    public String createBooking(Authentication auth,
                                @RequestParam Long vehicleId,
                                @RequestParam Long pickupBranchId,
                                @RequestParam Long returnBranchId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
                                @RequestParam RentalMode rentalMode,
                                @RequestParam(required = false) String depositTxRef,
                                RedirectAttributes ra) {
        Customer customer = getLoggedCustomer(auth);
        try {
            Booking b = bookingService.createBooking(
                    customer.getId(), vehicleId, pickupBranchId, returnBranchId,
                    startDate, endDate, rentalMode, depositTxRef);
            ra.addFlashAttribute("success", "Booking " + b.getBookingCode() + " confirmed! Deposit Ref: " + b.getDepositTransactionRef());
            return "redirect:/customer/bookings";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/search";
        }
    }

    @GetMapping("/bookings")
    public String bookings(Authentication auth, Model model) {
        Customer customer = getLoggedCustomer(auth);
        List<Booking> list = bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        model.addAttribute("bookings", list);
        model.addAttribute("customer", customer);
        return "customer/bookings";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(Authentication auth, @PathVariable Long id, RedirectAttributes ra) {
        Customer customer = getLoggedCustomer(auth);
        try {
            bookingService.cancelBooking(id, customer.getId());
            ra.addFlashAttribute("success", "Booking cancelled and security deposit marked for refund.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/customer/bookings";
    }

    @PostMapping("/bookings/{id}/sign")
    public String signAgreement(Authentication auth,
                                @PathVariable Long id,
                                @RequestParam String signatureName,
                                RedirectAttributes ra) {
        bookingService.signAgreement(id, signatureName, auth.getName());
        ra.addFlashAttribute("success", "Digital Rental Agreement signed successfully!");
        return "redirect:/customer/bookings";
    }

    @GetMapping("/bookings/{id}/invoice")
    public String viewInvoice(Authentication auth, @PathVariable Long id, Model model, RedirectAttributes ra) {
        Invoice invoice = invoiceRepository.findByBookingId(id).orElse(null);
        if (invoice == null) {
            ra.addFlashAttribute("error", "Invoice is not generated until vehicle return inspection is completed.");
            return "redirect:/customer/bookings";
        }
        model.addAttribute("invoice", invoice);
        model.addAttribute("booking", invoice.getBooking());
        return "customer/invoice";
    }

    @PostMapping("/disputes")
    public String submitDispute(@RequestParam Long chargeId,
                                @RequestParam Long bookingId,
                                @RequestParam String reason,
                                RedirectAttributes ra) {
        billingService.submitChargeDispute(chargeId, reason);
        ra.addFlashAttribute("success", "Dispute submitted to Fleet Manager for review.");
        return "redirect:/customer/bookings/" + bookingId + "/invoice";
    }

    @GetMapping("/feedback")
    public String feedbackPage(Authentication auth, Model model) {
        Customer customer = getLoggedCustomer(auth);
        List<Booking> completedBookings = bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).toList();
        model.addAttribute("completedBookings", completedBookings);
        model.addAttribute("complaints", complaintRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId()));
        return "customer/feedback";
    }

    @PostMapping("/feedback")
    public String submitFeedback(Authentication auth,
                                 @RequestParam Long bookingId,
                                 @RequestParam int rating,
                                 @RequestParam String comments,
                                 RedirectAttributes ra) {
        Customer customer = getLoggedCustomer(auth);
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        Feedback fb = feedbackRepository.findByBookingId(bookingId).orElseGet(Feedback::new);
        fb.setBooking(booking);
        fb.setCustomer(customer);
        fb.setRating(Math.max(1, Math.min(5, rating)));
        fb.setComments(comments);
        feedbackRepository.save(fb);
        ra.addFlashAttribute("success", "Thank you for rating your trip!");
        return "redirect:/customer/feedback";
    }

    @PostMapping("/complaints")
    public String submitComplaint(Authentication auth,
                                  @RequestParam(required = false) Long bookingId,
                                  @RequestParam String category,
                                  @RequestParam String description,
                                  RedirectAttributes ra) {
        Customer customer = getLoggedCustomer(auth);
        Complaint c = new Complaint();
        c.setCustomer(customer);
        if (bookingId != null) {
            bookingRepository.findById(bookingId).ifPresent(c::setBooking);
        }
        c.setCategory(category);
        c.setDescription(description);
        complaintRepository.save(c);
        ra.addFlashAttribute("success", "Complaint logged. Branch Staff will follow up shortly.");
        return "redirect:/customer/feedback";
    }
}
