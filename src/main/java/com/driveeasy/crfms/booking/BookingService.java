package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.billing.*;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.interfaces.IBookingOperations;
import com.driveeasy.crfms.driver.AssignmentStatus;
import com.driveeasy.crfms.driver.DriverAssignment;
import com.driveeasy.crfms.driver.DriverAssignmentRepository;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.*;
import com.driveeasy.crfms.vehicle.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService implements IBookingOperations {

    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final DriverAssignmentRepository driverAssignmentRepository;
    private final DocumentVerificationRepository verificationRepository;
    private final AgreementRepository agreementRepository;
    private final InspectionRepository inspectionRepository;
    private final VehicleSearchService searchService;
    private final DocumentVerifier documentVerifier;
    private final PricingService pricingService;
    private final BillingService billingService;
    private final NotificationService notificationService;

    @Transactional
    public Booking createBooking(Long customerId,
                                 Long vehicleId,
                                 Long pickupBranchId,
                                 Long returnBranchId,
                                 LocalDateTime startDate,
                                 LocalDateTime endDate,
                                 RentalMode requestedMode,
                                 String depositTxRef) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));
        Branch pickupBranch = branchRepository.findById(pickupBranchId)
                .orElseThrow(() -> new IllegalArgumentException("Pickup branch not found"));
        Branch returnBranch = branchRepository.findById(returnBranchId)
                .orElseThrow(() -> new IllegalArgumentException("Return branch not found"));

        if (documentVerifier.isBlacklisted(customer)) {
            throw new IllegalStateException("Customer is blacklisted and cannot place bookings.");
        }
        if (endDate == null || startDate == null || !endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("Return date/time must be after pickup date/time.");
        }
        if (!searchService.isAvailableForWindow(vehicle, startDate, endDate)) {
            throw new IllegalStateException("Selected vehicle is not available for the requested dates.");
        }

        // LSP enforcement: ChauffeurDrivenVehicle cannot be self-driven
        RentalMode effectiveMode = vehicle.isSelfDriveAllowed() ? requestedMode : RentalMode.WITH_DRIVER;
        if (effectiveMode == RentalMode.SELF_DRIVE) {
            String reason = documentVerifier.getSelfDriveIneligibilityReason(customer, startDate.toLocalDate());
            if (reason != null) {
                throw new IllegalStateException(reason);
            }
        }

        PricingRuleConfig rules = pricingService.getConfig();
        Booking booking = new Booking();
        booking.setBookingCode("BK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setPickupBranch(pickupBranch);
        booking.setReturnBranch(returnBranch);
        booking.setRentalMode(effectiveMode);
        booking.setStartDate(startDate);
        booking.setEndDate(endDate);

        int days = booking.getRentalDays();
        booking.setEstimatedRent(vehicle.calculateRent(days));
        booking.setCrossBranchFee(!pickupBranch.getId().equals(returnBranch.getId()) ? rules.getCrossBranchDropOffFee() : 0.0);
        booking.setDriverFee(effectiveMode == RentalMode.WITH_DRIVER && vehicle.isSelfDriveAllowed()
                ? days * rules.getDriverDailyFee() : 0.0);

        double deposit = (vehicle instanceof LuxuryCar luxury)
                ? luxury.getSecurityDeposit()
                : (vehicle instanceof LuxuryVan ? rules.getLuxurySecurityDeposit() : rules.getStandardSecurityDeposit());
        booking.setSecurityDepositPaid(deposit);
        booking.setDepositTransactionRef(depositTxRef != null && !depositTxRef.isBlank()
                ? depositTxRef
                : "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setDepositStatus(DepositStatus.HELD);

        if (effectiveMode == RentalMode.WITH_DRIVER) {
            booking.setStatus(BookingStatus.PENDING);
        } else {
            booking.setStatus(BookingStatus.BOOKED);
            vehicle.setStatus(VehicleStatus.BOOKED);
            vehicleRepository.save(vehicle);
        }

        Booking saved = bookingRepository.save(booking);
        createInitialAgreement(saved);

        notificationService.notifyUser(
                customer.getEmail(),
                "Booking " + saved.getBookingCode() + " created for " + vehicle.getFullName()
                        + " (" + effectiveMode + "). Deposit held: Rs. " + Math.round(deposit)
        );
        return saved;
    }

    private void createInitialAgreement(Booking booking) {
        RentalAgreement agreement = new RentalAgreement();
        agreement.setAgreementCode("AGR-" + booking.getBookingCode().replace("BK-", ""));
        agreement.setBooking(booking);
        agreement.setTermsText(buildTermsText(booking));
        agreementRepository.save(agreement);
        booking.setRentalAgreement(agreement);
    }

    private String buildTermsText(Booking b) {
        PricingRuleConfig rules = pricingService.getConfig();
        return "DRIVEEASY RENTALS — DIGITAL RENTAL AGREEMENT (" + b.getBookingCode() + ")\n"
                + "Customer: " + b.getCustomer().getName() + " | CNIC: " + b.getCustomer().getCnicNumber() + "\n"
                + "Vehicle: " + b.getVehicle().getFullName() + " (" + b.getVehicle().getLicensePlate() + ")\n"
                + "Pickup Branch: " + b.getPickupBranch().getName() + " | Return Branch: " + b.getReturnBranch().getName() + "\n"
                + "Period: " + b.getStartDate() + " to " + b.getEndDate() + " (" + b.getRentalDays() + " day(s))\n"
                + "Rental Mode: " + b.getRentalMode() + "\n"
                + "Security Deposit Held: Rs. " + Math.round(b.getSecurityDepositPaid()) + "\n"
                + "Free Daily Mileage: " + Math.round(rules.getFreeDailyKmAllowance()) + " km/day (Extra: Rs. "
                + Math.round(rules.getExtraMileageRatePerKm()) + "/km)\n"
                + "Late Return Penalty: Rs. " + Math.round(rules.getLateFinePerHour()) + "/hr after "
                + rules.getGracePeriodMinutes() + " min grace period.\n"
                + "Fuel Policy: Return with same fuel level as pickup; shortfall billed at Rs. "
                + Math.round(rules.getFuelShortfallRatePerLiter()) + "/liter.\n"
                + "Damage Policy: Any new damage assessed at return inspection is billed as Repair Cost x Severity Multiplier.";
    }

    @Transactional
    public void cancelBooking(Long bookingId, Long customerId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new SecurityException("You cannot cancel another customer's booking.");
        }
        if (booking.getStatus() == BookingStatus.RENTED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel an active or completed rental.");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setDepositStatus(DepositStatus.REFUNDED);

        Vehicle v = booking.getVehicle();
        if (v.getStatus() == VehicleStatus.BOOKED) {
            v.setStatus(VehicleStatus.AVAILABLE);
            vehicleRepository.save(v);
        }
        if (booking.getDriver() != null) {
            Driver d = booking.getDriver();
            d.setAvailable(true);
            d.setStatus(DriverStatus.AVAILABLE);
            driverRepository.save(d);
        }
        bookingRepository.save(booking);
        notificationService.notifyUser(
                booking.getCustomer().getEmail(),
                "Booking " + booking.getBookingCode() + " cancelled. Security deposit Rs. "
                        + Math.round(booking.getSecurityDepositPaid()) + " marked for refund."
        );
    }

    @Override
    @Transactional
    public void verifyCustomer(Long customerId, boolean approved, String reason, Long staffId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));
        User staff = userRepository.findById(staffId).orElse(null);

        VerificationStatus newStatus = approved ? VerificationStatus.APPROVED : VerificationStatus.REJECTED;
        customer.setVerificationStatus(newStatus);
        customer.setRejectionReason(approved ? null : reason);
        customerRepository.save(customer);

        DocumentVerification audit = new DocumentVerification();
        audit.setCustomer(customer);
        audit.setReviewedBy(staff);
        audit.setStatus(newStatus);
        audit.setNotes(reason);
        verificationRepository.save(audit);

        notificationService.notifyUser(
                customer.getEmail(),
                approved ? "Your CNIC & Driving License have been APPROVED! You can now book Self-Drive vehicles."
                        : "Your document verification was REJECTED. Reason: " + reason
        );
    }

    @Override
    @Transactional
    public void assignDriver(Long bookingId, Long driverId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new IllegalArgumentException("Driver not found"));
        if (!driver.isAvailable()) {
            throw new IllegalStateException("Driver is currently unavailable.");
        }

        booking.setDriver(driver);
        booking.setStatus(BookingStatus.BOOKED);
        booking.getVehicle().setStatus(VehicleStatus.BOOKED);
        vehicleRepository.save(booking.getVehicle());

        driver.setAvailable(false);
        driver.setStatus(DriverStatus.ON_TRIP);
        driverRepository.save(driver);

        DriverAssignment assignment = driverAssignmentRepository.findByBookingId(bookingId)
                .orElseGet(DriverAssignment::new);
        assignment.setBooking(booking);
        assignment.setDriver(driver);
        assignment.setStatus(AssignmentStatus.ASSIGNED);
        assignment.setAssignedAt(LocalDateTime.now());
        driverAssignmentRepository.save(assignment);

        bookingRepository.save(booking);
        notificationService.notifyUser(
                driver.getEmail(),
                "New trip assigned: " + booking.getBookingCode() + " (" + booking.getVehicle().getFullName()
                        + ") from " + booking.getPickupBranch().getName()
        );
        notificationService.notifyUser(
                booking.getCustomer().getEmail(),
                "Driver " + driver.getName() + " assigned to booking " + booking.getBookingCode() + "."
        );
    }

    @Transactional
    public void signAgreement(Long bookingId, String signatureName, String actor) {
        RentalAgreement agreement = agreementRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Rental agreement not found"));
        agreement.setSignedByCustomer(true);
        agreement.setSignedAt(LocalDateTime.now());
        agreement.setSignatureName(signatureName);
        agreement.setSignerIpOrUser(actor);
        agreementRepository.save(agreement);
    }

    @Transactional
    public void performPickupHandover(Long bookingId,
                                      double fuelLevel,
                                      double odometerKm,
                                      String notes,
                                      String photoPath,
                                      User staff,
                                      String customerSignature) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        if (customerSignature != null && !customerSignature.isBlank()) {
            signAgreement(bookingId, customerSignature, staff.getEmail());
        }
        RentalAgreement agreement = agreementRepository.findByBookingId(bookingId).orElse(null);
        if (agreement == null || !agreement.isSignedByCustomer()) {
            throw new IllegalStateException("Digital Rental Agreement must be signed before vehicle handover.");
        }

        Inspection pickup = new Inspection();
        pickup.setBooking(booking);
        pickup.setType(InspectionType.PICKUP);
        pickup.setFuelLevel(fuelLevel);
        pickup.setOdometerKm(odometerKm);
        pickup.setNotes(notes);
        pickup.setPhotoPath(photoPath);
        pickup.setInspectedBy(staff);
        inspectionRepository.save(pickup);

        booking.setStatus(BookingStatus.RENTED);
        Vehicle v = booking.getVehicle();
        v.setStatus(VehicleStatus.RENTED);
        v.setFuelLevel(fuelLevel);
        v.setCurrentOdometerKm(odometerKm);
        vehicleRepository.save(v);
        bookingRepository.save(booking);

        notificationService.notifyUser(
                booking.getCustomer().getEmail(),
                "Vehicle handed over for booking " + booking.getBookingCode() + ". Safe travels!"
        );
    }

    @Transactional
    public Invoice performReturnInspection(Long bookingId,
                                           LocalDateTime actualReturnDate,
                                           double fuelLevel,
                                           double odometerKm,
                                           int tollCount,
                                           boolean damageFlagged,
                                           double repairCost,
                                           double severityMultiplier,
                                           String notes,
                                           String photoPath,
                                           User staff) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        booking.setActualReturnDate(actualReturnDate != null ? actualReturnDate : LocalDateTime.now());

        Inspection ret = new Inspection();
        ret.setBooking(booking);
        ret.setType(InspectionType.RETURN);
        ret.setFuelLevel(fuelLevel);
        ret.setOdometerKm(odometerKm);
        ret.setTollCount(tollCount);
        ret.setDamageFlagged(damageFlagged);
        ret.setDamageRepairCost(damageFlagged ? repairCost : 0.0);
        ret.setDamageSeverityMultiplier(damageFlagged ? severityMultiplier : 1.0);
        ret.setNotes(notes);
        ret.setPhotoPath(photoPath);
        ret.setInspectedBy(staff);
        inspectionRepository.save(ret);

        Inspection pickup = inspectionRepository.findByBookingIdAndType(bookingId, InspectionType.PICKUP).orElse(null);
        Invoice invoice = billingService.generateReturnInvoice(booking, pickup, ret);

        booking.setStatus(BookingStatus.COMPLETED);
        Vehicle v = booking.getVehicle();
        v.setFuelLevel(fuelLevel);
        v.setCurrentOdometerKm(odometerKm);
        v.setBranch(booking.getReturnBranch());
        v.setGpsLocation(booking.getReturnBranch().getName() + " (" + booking.getReturnBranch().getCity() + ")");
        v.setStatus(damageFlagged ? VehicleStatus.UNDER_MAINTENANCE : VehicleStatus.AVAILABLE);
        vehicleRepository.save(v);

        if (booking.getDriver() != null) {
            Driver d = booking.getDriver();
            d.setAvailable(true);
            d.setStatus(DriverStatus.AVAILABLE);
            driverRepository.save(d);
            driverAssignmentRepository.findByBookingId(bookingId).ifPresent(a -> {
                a.setStatus(AssignmentStatus.COMPLETED);
                a.setEndedAt(LocalDateTime.now());
                driverAssignmentRepository.save(a);
            });
        }

        bookingRepository.save(booking);
        return invoice;
    }
}
