package com.driveeasy.crfms.web;

import com.driveeasy.crfms.driver.DriverAssignment;
import com.driveeasy.crfms.driver.DriverService;
import com.driveeasy.crfms.user.Driver;
import com.driveeasy.crfms.user.DriverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/driver")
@RequiredArgsConstructor
public class DriverController {

    private final DriverRepository driverRepository;
    private final DriverService driverService;

    private Driver getLoggedDriver(Authentication auth) {
        return driverRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Driver profile not found"));
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        Driver driver = getLoggedDriver(auth);
        List<DriverAssignment> trips = driverService.viewAssignedTrips(driver.getId());
        model.addAttribute("driver", driver);
        model.addAttribute("trips", trips);
        return "driver/dashboard";
    }

    @PostMapping("/trips/{id}/accept")
    public String acceptTrip(Authentication auth, @PathVariable Long id, RedirectAttributes ra) {
        Driver d = getLoggedDriver(auth);
        driverService.acceptTrip(id, d.getId());
        ra.addFlashAttribute("success", "Trip accepted.");
        return "redirect:/driver/dashboard";
    }

    @PostMapping("/trips/{id}/decline")
    public String declineTrip(Authentication auth, @PathVariable Long id, RedirectAttributes ra) {
        Driver d = getLoggedDriver(auth);
        driverService.declineTrip(id, d.getId());
        ra.addFlashAttribute("success", "Trip declined and returned to dispatch.");
        return "redirect:/driver/dashboard";
    }

    @PostMapping("/trips/{id}/start")
    public String startTrip(Authentication auth, @PathVariable Long id, RedirectAttributes ra) {
        Driver d = getLoggedDriver(auth);
        driverService.startTrip(id, d.getId());
        ra.addFlashAttribute("success", "Trip started!");
        return "redirect:/driver/dashboard";
    }

    @PostMapping("/trips/{id}/end")
    public String endTrip(Authentication auth, @PathVariable Long id, RedirectAttributes ra) {
        Driver d = getLoggedDriver(auth);
        driverService.endTrip(id, d.getId());
        ra.addFlashAttribute("success", "Trip completed. You are now marked AVAILABLE.");
        return "redirect:/driver/dashboard";
    }

    @PostMapping("/trips/{id}/incident")
    public String reportIncident(Authentication auth,
                                 @PathVariable Long id,
                                 @RequestParam String incidentReport,
                                 RedirectAttributes ra) {
        Driver d = getLoggedDriver(auth);
        driverService.reportIncident(id, d.getId(), incidentReport);
        ra.addFlashAttribute("success", "Incident reported to Fleet Manager.");
        return "redirect:/driver/dashboard";
    }
}
