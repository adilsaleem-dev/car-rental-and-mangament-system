package com.driveeasy.crfms.web;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.reporting.Report;
import com.driveeasy.crfms.reporting.ReportGenerator;
import com.driveeasy.crfms.user.*;
import com.driveeasy.crfms.vehicle.PricingRuleConfig;
import com.driveeasy.crfms.vehicle.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final ReportGenerator reportGenerator;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final PricingService pricingService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                            Model model) {
        Report report = reportGenerator.generateExecutiveReport(from, to, null);
        model.addAttribute("report", report);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("branchLabels", report.getRevenueByBranch().keySet());
        model.addAttribute("branchValues", report.getRevenueByBranch().values());
        model.addAttribute("categoryLabels", report.getRentalsByCategory().keySet());
        model.addAttribute("categoryValues", report.getRentalsByCategory().values());
        return "admin/dashboard";
    }

    @GetMapping("/reports/csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] csv = reportGenerator.exportCsvReport(from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=driveeasy-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/reports/pdf")
    public ResponseEntity<byte[]> exportPdf(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] pdf = reportGenerator.exportPdfReport(from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=driveeasy-report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/branches")
    public String branches(Model model) {
        model.addAttribute("branches", branchRepository.findAll());
        return "admin/branches";
    }

    @PostMapping("/branches/save")
    public String saveBranch(@RequestParam(required = false) Long id,
                             @RequestParam String branchCode,
                             @RequestParam String name,
                             @RequestParam String city,
                             @RequestParam String address,
                             @RequestParam String phone,
                             @RequestParam(defaultValue = "true") boolean active,
                             RedirectAttributes ra) {
        Branch b = id != null ? branchRepository.findById(id).orElseGet(Branch::new) : new Branch();
        b.setBranchCode(branchCode.trim().toUpperCase());
        b.setName(name.trim());
        b.setCity(city.trim());
        b.setAddress(address.trim());
        b.setPhone(phone.trim());
        b.setActive(active);
        branchRepository.save(b);
        ra.addFlashAttribute("success", "Branch saved successfully.");
        return "redirect:/admin/branches";
    }

    @PostMapping("/branches/{id}/toggle")
    public String toggleBranch(@PathVariable Long id, RedirectAttributes ra) {
        Branch b = branchRepository.findById(id).orElseThrow();
        b.setActive(!b.isActive());
        branchRepository.save(b);
        ra.addFlashAttribute("success", "Branch status updated.");
        return "redirect:/admin/branches";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByCityAscNameAsc());
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/users/create")
    public String createUser(@RequestParam String name,
                             @RequestParam String email,
                             @RequestParam String phone,
                             @RequestParam String password,
                             @RequestParam Role role,
                             @RequestParam(required = false) Long branchId,
                             @RequestParam(defaultValue = "LTV") String licenseType,
                             RedirectAttributes ra) {
        String cleanEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(cleanEmail)) {
            ra.addFlashAttribute("error", "Email already exists.");
            return "redirect:/admin/users";
        }
        Branch branch = branchId != null ? branchRepository.findById(branchId).orElse(null) : null;
        User u;
        switch (role) {
            case BRANCH_STAFF -> {
                BranchStaff bs = new BranchStaff();
                bs.setEmployeeID("EMP-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
                bs.setBranch(branch);
                u = bs;
            }
            case DRIVER -> {
                Driver d = new Driver();
                d.setDriverID("DRV-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
                d.setLicenseType(licenseType);
                d.setBranch(branch);
                u = d;
            }
            case FLEET_MANAGER -> {
                FleetManager fm = new FleetManager();
                fm.setManagerID("FM-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
                u = fm;
            }
            case ADMIN -> {
                Administrator adm = new Administrator();
                adm.setAdminID("ADM-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
                u = adm;
            }
            default -> {
                Customer c = new Customer();
                c.setVerificationStatus(VerificationStatus.APPROVED);
                u = c;
            }
        }
        u.setUserID("USR-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
        u.setName(name.trim());
        u.setEmail(cleanEmail);
        u.setPhone(phone.trim());
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRole(role);
        u.setActive(true);
        userRepository.save(u);
        ra.addFlashAttribute("success", role + " account created for " + name);
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, RedirectAttributes ra) {
        User u = userRepository.findById(id).orElseThrow();
        u.setActive(!u.isActive());
        userRepository.save(u);
        ra.addFlashAttribute("success", "User account status updated.");
        return "redirect:/admin/users";
    }

    @GetMapping("/pricing")
    public String pricing(Model model) {
        model.addAttribute("pricing", pricingService.getConfig());
        return "admin/pricing";
    }

    @PostMapping("/pricing")
    public String savePricing(@ModelAttribute PricingRuleConfig config, RedirectAttributes ra) {
        PricingRuleConfig existing = pricingService.getConfig();
        config.setId(existing.getId());
        pricingService.save(config);
        ra.addFlashAttribute("success", "Pricing & Penalty Rules updated.");
        return "redirect:/admin/pricing";
    }
}
