package com.driveeasy.crfms.config;

import com.driveeasy.crfms.billing.*;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.driver.AssignmentStatus;
import com.driveeasy.crfms.driver.DriverAssignment;
import com.driveeasy.crfms.driver.DriverAssignmentRepository;
import com.driveeasy.crfms.feedback.Feedback;
import com.driveeasy.crfms.feedback.FeedbackRepository;
import com.driveeasy.crfms.maintenance.MaintenanceSchedule;
import com.driveeasy.crfms.maintenance.MaintenanceScheduleRepository;
import com.driveeasy.crfms.maintenance.MaintenanceStatus;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.*;
import com.driveeasy.crfms.vehicle.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final PricingRuleConfigRepository pricingRepository;
    private final BookingRepository bookingRepository;
    private final RentalAgreementRepository agreementRepository;
    private final InspectionRepository inspectionRepository;
    private final InvoiceRepository invoiceRepository;
    private final DriverAssignmentRepository driverAssignmentRepository;
    private final MaintenanceScheduleRepository maintenanceRepository;
    private final FeedbackRepository feedbackRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Override
    @Transactional
    public void run(String... args) {
        seedPlaceholderImages();

        if (branchRepository.count() > 0) {
            updateExistingVehicleImages();
            return;

        }

        pricingRepository.save(new PricingRuleConfig());

        // 1. 8 Branches across 3 Cities
        Branch pshHq = branchRepository.save(new Branch("PSH-HQ", "Peshawar Cantt HQ", "Peshawar", "Saddar Road, Peshawar Cantt", "091-5271001", true));
        Branch pshHayat = branchRepository.save(new Branch("PSH-H3", "Hayatabad Phase 3 Branch", "Peshawar", "Bagh-e-Naran, Hayatabad", "091-5812202", true));
        Branch pshApt = branchRepository.save(new Branch("PSH-AP", "Peshawar Airport Desk", "Peshawar", "Bacha Khan Intl Airport", "091-9211500", true));

        Branch isbBlue = branchRepository.save(new Branch("ISB-BA", "Islamabad Blue Area Branch", "Islamabad", "Jinnah Avenue, Blue Area", "051-2274400", true));
        Branch isbF7 = branchRepository.save(new Branch("ISB-F7", "F-7 Markaz Branch", "Islamabad", "Jinnah Super Market, F-7", "051-2650900", true));
        Branch isbApt = branchRepository.save(new Branch("ISB-AP", "Islamabad Intl Airport Desk", "Islamabad", "New Islamabad Intl Airport", "051-9555100", true));

        Branch lhrGul = branchRepository.save(new Branch("LHR-G3", "Lahore Gulberg III Branch", "Lahore", "MM Alam Road, Gulberg III", "042-35758800", true));
        Branch lhrDha = branchRepository.save(new Branch("LHR-D5", "DHA Phase 5 Branch", "Lahore", "CCA Commercial, DHA Phase 5", "042-37184400", true));

        String pass = passwordEncoder.encode("Pass@123");

        // 2. Demo Accounts
        Administrator admin = new Administrator();
        admin.setUserID("USR-ADM1");
        admin.setAdminID("ADM-001");
        admin.setName("Bilal Ahmad");
        admin.setEmail("admin@driveeasy.pk");
        admin.setPhone("0300-9100001");
        admin.setPasswordHash(pass);
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        FleetManager fleet = new FleetManager();
        fleet.setUserID("USR-FM1");
        fleet.setManagerID("FM-001");
        fleet.setName("Usman Tariq");
        fleet.setEmail("fleet@driveeasy.pk");
        fleet.setPhone("0300-9100002");
        fleet.setPasswordHash(pass);
        fleet.setRole(Role.FLEET_MANAGER);
        userRepository.save(fleet);

        BranchStaff staffPsh = new BranchStaff();
        staffPsh.setUserID("USR-ST1");
        staffPsh.setEmployeeID("EMP-PSH01");
        staffPsh.setName("Sara Khan");
        staffPsh.setEmail("staff.psh@driveeasy.pk");
        staffPsh.setPhone("0333-9100003");
        staffPsh.setPasswordHash(pass);
        staffPsh.setRole(Role.BRANCH_STAFF);
        staffPsh.setBranch(pshHq);
        userRepository.save(staffPsh);

        BranchStaff staffIsb = new BranchStaff();
        staffIsb.setUserID("USR-ST2");
        staffIsb.setEmployeeID("EMP-ISB01");
        staffIsb.setName("Hamza Malik");
        staffIsb.setEmail("staff.isb@driveeasy.pk");
        staffIsb.setPhone("0333-9100004");
        staffIsb.setPasswordHash(pass);
        staffIsb.setRole(Role.BRANCH_STAFF);
        staffIsb.setBranch(isbBlue);
        userRepository.save(staffIsb);

        Driver d1 = createDriver("USR-D1", "DRV-01", "Kamran Shah", "driver1@driveeasy.pk", "0301-5551101", "LTV/HTV", true, DriverStatus.AVAILABLE, pshHq, pass);
        Driver d2 = createDriver("USR-D2", "DRV-02", "Tariq Mahmood", "driver2@driveeasy.pk", "0301-5551102", "LTV/PSV", true, DriverStatus.AVAILABLE, isbBlue, pass);
        Driver d3 = createDriver("USR-D3", "DRV-03", "Nadeem Abbas", "driver3@driveeasy.pk", "0301-5551103", "LTV", false, DriverStatus.ON_TRIP, lhrGul, pass);
        userRepository.saveAll(List.of(d1, d2, d3));

        // 4 Customers covering all verification edge cases
        Customer adil = createCustomer("USR-C1", "M. Adil Saleem", "adil@student.nu.edu.pk", "0312-9001122",
                "17301-4589123-1", "PSH-DL-998811", LocalDate.of(2004, 5, 14), LocalDate.of(2029, 8, 20),
                VerificationStatus.APPROVED, "/uploads/documents/sample-cnic.svg", "/uploads/documents/sample-license.svg", pass);

        Customer zainab = createCustomer("USR-C2", "Zainab Bibi", "zainab@gmail.com", "0315-8822334",
                "17301-9988776-2", "PSH-DL-445566", LocalDate.of(1998, 3, 10), LocalDate.of(2028, 11, 15),
                VerificationStatus.PENDING, "/uploads/documents/sample-cnic.svg", "/uploads/documents/sample-license.svg", pass);

        Customer aliYoung = createCustomer("USR-C3", "Ali Raza", "ali.young@gmail.com", "0345-1122334",
                "61101-7766554-3", "ISB-DL-112233", LocalDate.now().minusYears(19), LocalDate.of(2028, 6, 1),
                VerificationStatus.APPROVED, "/uploads/documents/sample-cnic.svg", "/uploads/documents/sample-license.svg", pass);

        Customer omerExpired = createCustomer("USR-C4", "Omer Farooq", "omer.expired@gmail.com", "0321-4433221",
                "35202-3344556-5", "LHR-DL-009988", LocalDate.of(1995, 1, 20), LocalDate.now().minusMonths(3),
                VerificationStatus.APPROVED, "/uploads/documents/sample-cnic.svg", "/uploads/documents/sample-license.svg", pass);

        userRepository.saveAll(List.of(adil, zainab, aliYoung, omerExpired));

        // 3. 14 Vehicles across all 6 Subclasses & 8 Branches
        EconomyCar alto = new EconomyCar();
        initVehicle(alto, "VEH-01", "Suzuki", "Alto VXR", 2024, "PSH-410", TransmissionType.MANUAL, 4500, 12400, 15000, pshHq, "/uploads/vehicles/economy.svg");
        EconomyCar yaris = new EconomyCar();
        initVehicle(yaris, "VEH-02", "Toyota", "Yaris GLI", 2024, "ISB-205", TransmissionType.AUTOMATIC, 6000, 18200, 20000, isbBlue, "/uploads/vehicles/economy.svg");
        EconomyCar cultus = new EconomyCar();
        initVehicle(cultus, "VEH-03", "Suzuki", "Cultus VXL", 2023, "LHR-778", TransmissionType.MANUAL, 5000, 24800, 25000, lhrDha, "/uploads/vehicles/economy.svg"); // near service due!

        SedanCar civic = new SedanCar();
        initVehicle(civic, "VEH-04", "Honda", "Civic Oriel", 2024, "PSH-900", TransmissionType.AUTOMATIC, 9500, 14500, 20000, pshHq, "/uploads/vehicles/sedan.svg");
        SedanCar corolla = new SedanCar();
        initVehicle(corolla, "VEH-05", "Toyota", "Corolla Altis Grande", 2024, "ISB-311", TransmissionType.AUTOMATIC, 9000, 21000, 25000, isbF7, "/uploads/vehicles/sedan.svg");
        SedanCar elantra = new SedanCar();
        initVehicle(elantra, "VEH-06", "Hyundai", "Elantra GLS", 2023, "LHR-512", TransmissionType.AUTOMATIC, 10000, 16000, 20000, lhrGul, "/uploads/vehicles/sedan.svg");

        SUV sportage = new SUV();
        initVehicle(sportage, "VEH-07", "Kia", "Sportage AWD", 2024, "PSH-801", TransmissionType.AUTOMATIC, 14500, 11000, 15000, pshHayat, "/uploads/vehicles/suv.svg");
        SUV fortuner = new SUV();
        initVehicle(fortuner, "VEH-08", "Toyota", "Fortuner Sigma 4", 2024, "ISB-007", TransmissionType.AUTOMATIC, 22000, 9500, 15000, isbApt, "/uploads/vehicles/suv.svg");
        SUV haval = new SUV();
        initVehicle(haval, "VEH-09", "Haval", "H6 HEV", 2024, "LHR-606", TransmissionType.AUTOMATIC, 16500, 7200, 12000, lhrGul, "/uploads/vehicles/suv.svg");
        haval.setStatus(VehicleStatus.UNDER_MAINTENANCE); // 1 vehicle UNDER_MAINTENANCE

        Van hiace = new Van();
        initVehicle(hiace, "VEH-10", "Toyota", "HiAce Grand Cabin", 2023, "PSH-119", TransmissionType.MANUAL, 15000, 32000, 35000, pshApt, "/uploads/vehicles/van.svg");
        Van apv = new Van();
        initVehicle(apv, "VEH-11", "Suzuki", "APV GLX", 2023, "ISB-442", TransmissionType.MANUAL, 8500, 27500, 30000, isbBlue, "/uploads/vehicles/van.svg");

        LuxuryCar merc = new LuxuryCar();
        initVehicle(merc, "VEH-12", "Mercedes-Benz", "E-Class E200", 2024, "ISB-001", TransmissionType.AUTOMATIC, 35000, 5400, 10000, isbBlue, "/uploads/vehicles/luxury.svg");
        LuxuryCar audi = new LuxuryCar();
        initVehicle(audi, "VEH-13", "Audi", "A6 S-Line", 2024, "LHR-002", TransmissionType.AUTOMATIC, 32000, 6100, 10000, lhrDha, "/uploads/vehicles/luxury.svg");

        LuxuryVan carnival = new LuxuryVan();
        initVehicle(carnival, "VEH-14", "Kia", "Carnival Executive", 2024, "PSH-005", TransmissionType.AUTOMATIC, 28000, 8800, 15000, pshHq, "/uploads/vehicles/luxury.svg");

        vehicleRepository.saveAll(List.of(alto, yaris, cultus, civic, corolla, elantra, sportage, fortuner, haval, hiace, apv, merc, audi, carnival));

        // Seed Maintenance Schedule for Haval
        MaintenanceSchedule ms = new MaintenanceSchedule();
        ms.setVehicle(haval);
        ms.setMaintenanceType("Hybrid Battery & Brake Service");
        ms.setScheduledDate(LocalDate.now());
        ms.setCost(18500);
        ms.setNotes("Routine 7,500 km hybrid inspection");
        ms.setStatus(MaintenanceStatus.IN_SERVICING);
        maintenanceRepository.save(ms);

        // 4. Sample Bookings Across Every Lifecycle Stage
        // A. Completed Booking #1 (Civic, Peshawar)
        Booking bComp1 = createSeedBooking("BK-202601", adil, civic, pshHq, pshHq, null, RentalMode.SELF_DRIVE,
                BookingStatus.COMPLETED, LocalDateTime.now().minusDays(10), LocalDateTime.now().minusDays(7), 15000, 0, 0);
        bComp1.setActualReturnDate(LocalDateTime.now().minusDays(7));
        bComp1.setDepositStatus(DepositStatus.CONSUMED);
        bookingRepository.save(bComp1);
        saveAgreement(bComp1, true, adil.getName());
        saveInvoice(bComp1, 0, 0, 0);
        Feedback fb1 = new Feedback();
        fb1.setBooking(bComp1);
        fb1.setCustomer(adil);
        fb1.setRating(5);
        fb1.setComments("Super clean Civic Oriel and smooth handover at Peshawar Cantt HQ!");
        feedbackRepository.save(fb1);

        // B. Completed Booking #2 (Mercedes Luxury, Islamabad)
        Booking bComp2 = createSeedBooking("BK-202602", adil, merc, isbBlue, isbBlue, d2, RentalMode.WITH_DRIVER,
                BookingStatus.COMPLETED, LocalDateTime.now().minusDays(6), LocalDateTime.now().minusDays(4), 50000, 0, 0);
        bComp2.setActualReturnDate(LocalDateTime.now().minusDays(4));
        bComp2.setDepositStatus(DepositStatus.CONSUMED);
        bookingRepository.save(bComp2);
        saveAgreement(bComp2, true, adil.getName());
        saveInvoice(bComp2, 0, 3, 0);

        // C. Active RENTED Booking (Corolla, Islamabad — ready for Return & Billing test)
        corolla.setStatus(VehicleStatus.RENTED);
        vehicleRepository.save(corolla);
        Booking bRented = createSeedBooking("BK-202603", adil, corolla, isbF7, isbBlue, null, RentalMode.SELF_DRIVE,
                BookingStatus.RENTED, LocalDateTime.now().minusDays(2), LocalDateTime.now().plusDays(1), 15000, 3000, 0);
        bookingRepository.save(bRented);
        saveAgreement(bRented, true, adil.getName());
        savePickupInspection(bRented, 90.0, 20600.0, staffIsb);

        // D. Active OVERDUE RENTED Booking (Elantra, Lahore — 5 hours past endDate!)
        elantra.setStatus(VehicleStatus.RENTED);
        vehicleRepository.save(elantra);
        Booking bOverdue = createSeedBooking("BK-202604", adil, elantra, lhrGul, lhrGul, d3, RentalMode.WITH_DRIVER,
                BookingStatus.RENTED, LocalDateTime.now().minusDays(3), LocalDateTime.now().minusHours(5), 15000, 0, 7500);
        bookingRepository.save(bOverdue);
        saveAgreement(bOverdue, true, adil.getName());
        savePickupInspection(bOverdue, 100.0, 15500.0, staffPsh);
        DriverAssignment da3 = new DriverAssignment();
        da3.setBooking(bOverdue);
        da3.setDriver(d3);
        da3.setStatus(AssignmentStatus.IN_PROGRESS);
        da3.setStartedAt(LocalDateTime.now().minusDays(3));
        driverAssignmentRepository.save(da3);

        // E. BOOKED Booking (Alto, Peshawar — ready for Pickup Handover!)
        alto.setStatus(VehicleStatus.BOOKED);
        vehicleRepository.save(alto);
        Booking bBooked = createSeedBooking("BK-202605", adil, alto, pshHq, pshHq, null, RentalMode.SELF_DRIVE,
                BookingStatus.BOOKED, LocalDateTime.now().plusHours(1), LocalDateTime.now().plusDays(2), 15000, 0, 0);
        bookingRepository.save(bBooked);
        saveAgreement(bBooked, false, null);

        // F. PENDING Booking (Sportage WITH_DRIVER — awaiting driver assignment!)
        Booking bPending = createSeedBooking("BK-202606", aliYoung, sportage, pshHayat, pshHq, null, RentalMode.WITH_DRIVER,
                BookingStatus.PENDING, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3), 15000, 3000, 5000);
        bookingRepository.save(bPending);
        saveAgreement(bPending, false, null);

        // Seed Initial Notifications
        notificationService.notifyInApp("fleet@driveeasy.pk", "Suzuki Cultus VXL (LHR-778) is at 24,800 km — Service due at 25,000 km.", "MAINTENANCE");
        notificationService.notifyInApp("admin@driveeasy.pk", "Booking BK-202604 (Hyundai Elantra) is currently OVERDUE by 5 hours.", "OVERDUE");
        notificationService.notifyInApp("staff.psh@driveeasy.pk", "Customer Zainab Bibi submitted CNIC & Driving License for review.", "VERIFICATION");
    }

    private Driver createDriver(String userID, String driverID, String name, String email, String phone,
                                String licenseType, boolean avail, DriverStatus status, Branch branch, String pass) {
        Driver d = new Driver();
        d.setUserID(userID);
        d.setDriverID(driverID);
        d.setName(name);
        d.setEmail(email);
        d.setPhone(phone);
        d.setLicenseType(licenseType);
        d.setAvailable(avail);
        d.setStatus(status);
        d.setBranch(branch);
        d.setPasswordHash(pass);
        d.setRole(Role.DRIVER);
        return d;
    }

    private Customer createCustomer(String userID, String name, String email, String phone,
                                    String cnic, String license, LocalDate dob, LocalDate exp,
                                    VerificationStatus status, String cnicImg, String licImg, String pass) {
        Customer c = new Customer();
        c.setUserID(userID);
        c.setName(name);
        c.setEmail(email);
        c.setPhone(phone);
        c.setCnicNumber(cnic);
        c.setLicenseNumber(license);
        c.setDateOfBirth(dob);
        c.setLicenseExpiryDate(exp);
        c.setVerificationStatus(status);
        c.setCnicImagePath(cnicImg);
        c.setLicenseImagePath(licImg);
        c.setPasswordHash(pass);
        c.setRole(Role.CUSTOMER);
        return c;
    }

    private void initVehicle(Vehicle v, String vid, String make, String model, int year, String plate,
                             TransmissionType trans, double rate, double odo, double nextDue, Branch branch, String img) {
        v.setVehicleID(vid);
        v.setMake(make);
        v.setModel(model);
        v.setYear(year);
        v.setLicensePlate(plate);
        v.setTransmission(trans);
        v.setBaseDailyRate(rate);
        v.setCurrentOdometerKm(odo);
        v.setNextServiceDueKm(nextDue);
        v.setNextServiceDueDate(LocalDate.now().plusDays(25));
        v.setBranch(branch);
        v.setGpsLocation(branch.getName() + " (" + branch.getCity() + ")");
        v.setImageUrl(img);
    }

    private Booking createSeedBooking(String code, Customer c, Vehicle v, Branch pickup, Branch ret, Driver d,
                                    RentalMode mode, BookingStatus status, LocalDateTime start, LocalDateTime end,
                                    double deposit, double crossFee, double driverFee) {
        Booking b = new Booking();
        b.setBookingCode(code);
        b.setCustomer(c);
        b.setVehicle(v);
        b.setPickupBranch(pickup);
        b.setReturnBranch(ret);
        b.setDriver(d);
        b.setRentalMode(mode);
        b.setStatus(status);
        b.setStartDate(start);
        b.setEndDate(end);
        b.setEstimatedRent(v.calculateRent(b.getRentalDays()));
        b.setCrossBranchFee(crossFee);
        b.setDriverFee(driverFee);
        b.setSecurityDepositPaid(deposit);
        b.setDepositTransactionRef("TXN-" + code);
        return b;
    }

    private void saveAgreement(Booking b, boolean signed, String signer) {
        RentalAgreement agr = new RentalAgreement();
        agr.setAgreementCode("AGR-" + b.getBookingCode().replace("BK-", ""));
        agr.setBooking(b);
        agr.setTermsText("DriveEasy Rentals Standard Terms for " + b.getBookingCode() + " (" + b.getVehicle().getFullName() + ").");
        agr.setSignedByCustomer(signed);
        if (signed) {
            agr.setSignedAt(b.getStartDate());
            agr.setSignatureName(signer);
            agr.setSignerIpOrUser(b.getCustomer().getEmail());
        }
        agreementRepository.save(agr);
    }

    private void savePickupInspection(Booking b, double fuel, double odo, User staff) {
        Inspection ins = new Inspection();
        ins.setBooking(b);
        ins.setType(InspectionType.PICKUP);
        ins.setFuelLevel(fuel);
        ins.setOdometerKm(odo);
        ins.setNotes("Clean exterior, spare tire & toolkit verified.");
        ins.setInspectedBy(staff);
        inspectionRepository.save(ins);
    }

    private void saveInvoice(Booking b, int lateHours, int tolls, double fuelLiters) {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-" + b.getBookingCode().replace("BK-", ""));
        inv.setBooking(b);
        inv.setBaseRent(b.getEstimatedRent());
        inv.setDriverCharges(b.getDriverFee());
        inv.setCrossBranchFee(b.getCrossBranchFee());
        inv.setSecurityDepositHeld(b.getSecurityDepositPaid());
        if (lateHours > 0) {
            inv.addCharge(new LateReturnCharge("LATE-1", "Late return", lateHours, 500));
        }
        if (tolls > 0) {
            inv.addCharge(new TollTaxCharge("TOLL-1", "Motorway tolls (" + tolls + ")", tolls, 150));
        }
        if (fuelLiters > 0) {
            inv.addCharge(new FuelCharge("FUEL-1", "Fuel shortfall", fuelLiters, 280));
        }
        inv.recalculateTotals();
        inv.setPaid(true);
        invoiceRepository.save(inv);
    }

    private void seedPlaceholderImages() {
        try {
            Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(base.resolve("vehicles"));
            Files.createDirectories(base.resolve("documents"));
            Files.createDirectories(base.resolve("inspections"));

            writeSvgIfMissing(base.resolve("vehicles/default-car.svg"), "DriveEasy Vehicle", "#0f2d5c");
            writeSvgIfMissing(base.resolve("vehicles/economy.svg"), "Economy Car", "#198754");
            writeSvgIfMissing(base.resolve("vehicles/sedan.svg"), "Executive Sedan", "#0d6efd");
            writeSvgIfMissing(base.resolve("vehicles/suv.svg"), "All-Wheel SUV", "#6f42c1");
            writeSvgIfMissing(base.resolve("vehicles/van.svg"), "Passenger Van", "#fd7e14");
            writeSvgIfMissing(base.resolve("vehicles/luxury.svg"), "Luxury Chauffeur", "#212529");
            writeSvgIfMissing(base.resolve("documents/sample-cnic.svg"), "Sample CNIC Front/Back", "#0f5132");
            writeSvgIfMissing(base.resolve("documents/sample-license.svg"), "Sample Driving License", "#084298");
        } catch (IOException ignored) {
        }
    }

    private void writeSvgIfMissing(Path path, String label, String bgColor) throws IOException {
        if (Files.exists(path)) return;
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='600' height='360' viewBox='0 0 600 360'>"
                + "<rect width='600' height='360' rx='18' fill='" + bgColor + "'/>"
                + "<text x='50%' y='48%' dominant-baseline='middle' text-anchor='middle' fill='#ffffff' "
                + "font-family='Segoe UI, Arial, sans-serif' font-size='28' font-weight='bold'>" + label + "</text>"
                + "<text x='50%' y='60%' dominant-baseline='middle' text-anchor='middle' fill='#dce7ff' "
                + "font-family='Segoe UI, Arial, sans-serif' font-size='15'>DriveEasy Rentals Pakistan</text>"
                + "</svg>";
        Files.writeString(path, svg, StandardCharsets.UTF_8);
    }

    private void updateExistingVehicleImages() {
        updateVehicleImage("VEH-01", "/images/alto.jpg.jfif");
        updateVehicleImage("VEH-02", "/images/yaris.jpg.jfif");
        updateVehicleImage("VEH-03", "/images/cultus.jpg.jfif");
        updateVehicleImage("VEH-04", "/images/civic.jpg.jfif");
        updateVehicleImage("VEH-05", "/images/grande.jpg.jfif");
        updateVehicleImage("VEH-06", "/images/elantra.jpg.jfif");
    }

    private void updateVehicleImage(String vehicleID, String imagePath) {
        vehicleRepository.findAll().stream()
                .filter(v -> v.getVehicleID().equals(vehicleID))
                .findFirst()
                .ifPresent(v -> {
                    v.setImageUrl(imagePath);
                    vehicleRepository.save(v);
                });
    }

}
