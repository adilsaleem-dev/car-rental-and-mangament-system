package com.driveeasy.crfms.web;

import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.booking.AgreementRepository;
import com.driveeasy.crfms.booking.DocumentExporter;
import com.driveeasy.crfms.booking.RentalAgreement;
import com.driveeasy.crfms.booking.VehicleSearchService;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.CustomerRepository;
import com.driveeasy.crfms.user.Role;
import com.driveeasy.crfms.user.UserRepository;
import com.driveeasy.crfms.user.VerificationStatus;
import com.driveeasy.crfms.vehicle.TransmissionType;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class HomeAuthController {

    private final BranchRepository branchRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleSearchService searchService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final AgreementRepository agreementRepository;
    private final InvoiceRepository invoiceRepository;
    private final DocumentExporter documentExporter;

    @GetMapping("/")
    public String landing(Model model) {
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        model.addAttribute("featuredVehicles", vehicleRepository.findAll().stream().limit(6).toList());
        return "index";
    }

    @GetMapping("/search")
    public String publicSearch(@RequestParam(required = false) String city,
                               @RequestParam(required = false) Long branchId,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
                               @RequestParam(required = false) String category,
                               @RequestParam(required = false) Double maxDailyPrice,
                               @RequestParam(required = false) TransmissionType transmission,
                               Model model) {
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        model.addAttribute("vehicles", searchService.searchAvailableVehicles(
                city, branchId, startDate, endDate, category, maxDailyPrice, transmission));
        model.addAttribute("city", city);
        model.addAttribute("branchId", branchId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("category", category);
        model.addAttribute("maxDailyPrice", maxDailyPrice);
        model.addAttribute("transmission", transmission);
        return "search";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(@RequestParam String name,
                                 @RequestParam String email,
                                 @RequestParam String phone,
                                 @RequestParam String password,
                                 RedirectAttributes ra) {
        String cleanEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(cleanEmail)) {
            ra.addFlashAttribute("error", "An account with this email already exists.");
            return "redirect:/register";
        }
        Customer c = new Customer();
        c.setUserID("CUS-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
        c.setName(name.trim());
        c.setEmail(cleanEmail);
        c.setPhone(phone.trim());
        c.setPasswordHash(passwordEncoder.encode(password));
        c.setRole(Role.CUSTOMER);
        c.setVerificationStatus(VerificationStatus.UNVERIFIED);
        c.register();
        customerRepository.save(c);

        notificationService.notifyInApp(cleanEmail, "Welcome to DriveEasy Rentals! Please upload your CNIC & Driving License to enable Self-Drive rentals.", "WELCOME");
        ra.addFlashAttribute("success", "Registration successful! Please sign in.");
        return "redirect:/login";
    }

    @PostMapping("/notifications/mark-read")
    public String markNotificationsRead(Authentication auth, HttpServletRequest request) {
        if (auth != null) {
            notificationService.markAllRead(auth.getName());
        }
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/");
    }

    @GetMapping("/documents/agreement/{bookingId}/pdf")
    public ResponseEntity<byte[]> downloadAgreementPdf(@PathVariable Long bookingId) {
        RentalAgreement agreement = agreementRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Agreement not found"));
        byte[] pdf = documentExporter.exportAgreementPdf(agreement);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + agreement.getAgreementCode() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/documents/invoice/{bookingId}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long bookingId) {
        Invoice invoice = invoiceRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        byte[] pdf = documentExporter.exportInvoicePdf(invoice);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + invoice.getInvoiceNumber() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
