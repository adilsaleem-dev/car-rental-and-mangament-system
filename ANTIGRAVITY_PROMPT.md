# ANTIGRAVITY MASTER BUILD PROMPT: DriveEasy Rentals — Car Rental & Fleet Management System (CRFMS)

## 0. MISSION & CONTEXT
Build a complete, production-grade, end-to-end working full-stack prototype of the **Car Rental & Fleet Management System (CRFMS)** for **DriveEasy Rentals** (operating across 8 branches in 3 cities in Pakistan) in a single, clean Maven project that opens and runs immediately inside **IntelliJ IDEA** on **Windows 11**.

### Student & Academic Metadata (Embed in `README.md`, `DESIGN_MAPPING.md`, and UI Footer)
* **Project:** Car Rental & Fleet Management System (CRFMS) — DriveEasy Rentals
* **Student Name:** M. Adil Saleem
* **Roll Number:** 25P-0638
* **Section:** BCS-3A
* **Course:** Software Design and Analysis (Assignment #05)
* **Instructor:** Sameed ur Rehman
* **Institution:** FAST-NUCES (National University of Computer & Emerging Sciences), Peshawar
* **Currency:** All monetary amounts, daily rates, security deposits, driver fees, fines, and invoices MUST be formatted in **PKR (Rs.)** (e.g., `Rs. 5,500`).

---

## 1. TECHNOLOGY STACK & ENVIRONMENT (WINDOWS 11 + INTELLIJ IDEA)
* **Language:** Java 21 (JDK 21)
* **Build Tool:** Apache Maven (`pom.xml` with Maven Wrapper `mvnw.cmd`)
* **Backend Framework:** Spring Boot 3.4.x
  * `spring-boot-starter-web`
  * `spring-boot-starter-data-jpa`
  * `spring-boot-starter-security`
  * `spring-boot-starter-thymeleaf` + `thymeleaf-extras-springsecurity6`
  * `spring-boot-starter-validation`
  * `mysql-connector-j`
  * `lombok`
  * `openpdf` (`com.github.librepdf:openpdf:2.0.3`) or `itextpdf` for downloadable PDF Rental Agreements, Invoices, and Admin/Fleet Reports (plus CSV export endpoints).
* **Database:** MySQL 8.x
  * Configure `src/main/resources/application.properties`:
    ```properties
    spring.application.name=driveeasy-crfms
    server.port=8080

    spring.datasource.url=jdbc:mysql://localhost:3306/driveeasy_crfms?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Karachi
    spring.datasource.username=root
    spring.datasource.password=
    spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

    spring.jpa.hibernate.ddl-auto=update
    spring.jpa.show-sql=false
    spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

    spring.servlet.multipart.enabled=true
    spring.servlet.multipart.max-file-size=10MB
    spring.servlet.multipart.max-request-size=25MB
    app.upload.dir=./uploads
    ```
* **Frontend:** Thymeleaf + Bootstrap 5.3 (CDN) + Bootstrap Icons + Chart.js (CDN) + Custom clean modern CSS/JS.
  * Serve `./uploads/**` statically via `WebMvcConfigurer` (`ResourceHandlerRegistry`) so uploaded CNIC/License images and pickup/return condition photos render cleanly in browser previews.
  * Ensure `./uploads/documents`, `./uploads/vehicles`, and `./uploads/inspections` are auto-created on startup, and seed placeholder vehicle/document images so nothing ever renders as a broken image link.

---

## 2. MANDATORY ARCHITECTURAL, OOP & SOLID DESIGN RULES (FROM ASSIGNMENTS 1–4)
Every class, hierarchy, and service below comes directly from the student's Assignments 1–4 SRS and UML models and **MUST** be preserved in the Java package structure (`com.driveeasy.crfms`) and documented in `DESIGN_MAPPING.md`:

### A. Package & Module Structure (Assignment 3 Task 2 — High Cohesion, Low Coupling)
1. `com.driveeasy.crfms.user` — `User` (abstract `@Entity` with `@Inheritance(strategy = InheritanceType.JOINED)`), `Customer`, `BranchStaff`, `Driver`, `FleetManager`, `Administrator`, `DocumentVerification`, `DocumentVerifier`
2. `com.driveeasy.crfms.branch` — `Branch`
3. `com.driveeasy.crfms.vehicle` — `Vehicle` (abstract `@Entity` with `@Inheritance(strategy = InheritanceType.SINGLE_TABLE)` or `JOINED`), `SelfDriveVehicle` (abstract), `ChauffeurDrivenVehicle` (abstract), `EconomyCar`, `SedanCar`, `SUV`, `Van`, `LuxuryCar`, `LuxuryVan`, `PricingRuleConfig`
4. `com.driveeasy.crfms.booking` — `Booking`, `RentalAgreement`, `BookingService`, `VehicleSearchService`, `AgreementRepository` (wrapping JPA repo per Assignment 4 SRP), `DocumentExporter` (PDF generator)
5. `com.driveeasy.crfms.driver` — `DriverAssignment`
6. `com.driveeasy.crfms.billing` — `Inspection`, `Invoice`, `Charge` (abstract `@Entity` with polymorphic `calculate()`), `LateReturnCharge`, `FuelCharge`, `DamageCharge`, `ExtraMileageCharge`, `TollTaxCharge`, `FineCalculator`, `BillingService`
7. `com.driveeasy.crfms.maintenance` — `MaintenanceSchedule` (and `MaintenanceRecord`), `MaintenanceScheduler`
8. `com.driveeasy.crfms.notification` — `Notifier` (interface), `SMSNotifier`, `EmailNotifier`, `WhatsAppNotifier`, `InAppNotification` (entity), `NotificationService`
9. `com.driveeasy.crfms.feedback` — `Feedback`, `Complaint`
10. `com.driveeasy.crfms.reporting` — `Report`, `ReportGenerator`
11. `com.driveeasy.crfms.security` — `SecurityConfig`, `CustomUserDetailsService`, role-based login success redirect handler
12. `com.driveeasy.crfms.config` — `WebConfig`, `DataSeeder` (`CommandLineRunner`)

### B. Exact OOP & SOLID Implementations Required
1. **Abstraction & Inheritance (Assignment 3 Tasks 1 & 6; Assignment 4 Part A):**
   * `abstract class User`: `userID` (String UUID/code like `USR-001`), `name`, `email` (unique), `phone`, `passwordHash`, `active` (boolean), plus domain methods `register()`, `login()`, `logout()`.
   * Subclasses of `User`:
     * `Customer`: `cnicNumber`, `licenseNumber`, `dateOfBirth` (`LocalDate`), `licenseExpiryDate` (`LocalDate`), `cnicImagePath`, `licenseImagePath`, `verificationStatus` (`UNVERIFIED`, `PENDING`, `APPROVED`, `REJECTED`), `rejectionReason`, `blacklisted` (boolean), `blacklistReason`, `creditCardInfo` (masked/simulated).
     * `BranchStaff`: `employeeID`, `branch` (`@ManyToOne Branch` — Aggregation: deleting a branch does not delete staff).
     * `Driver`: `driverID`, `licenseType` (e.g., `LTV`, `HTV`, `PSV`), `isAvailable` (boolean), `status` (`AVAILABLE`, `ON_TRIP`, `OFF_DUTY`), `dailyAllowance` (`double`, e.g., `Rs. 2,500/day`).
     * `FleetManager`: `managerID`.
     * `Administrator`: `adminID`.
2. **Liskov Substitution Principle — LSP (Assignment 4 Task 7):**
   * `abstract class Vehicle`: `vehicleID`, `make`, `model`, `year`, `licensePlate` (unique), `transmission` (`AUTOMATIC` / `MANUAL`), `status` (`AVAILABLE`, `BOOKED`, `RENTED`, `UNDER_MAINTENANCE`), `fuelLevel` (`double`, 0–100%), `currentOdometerKm` (`double`), `lastServiceOdometerKm` (`double`), `nextServiceDueKm` (`double`), `nextServiceDueDate` (`LocalDate`), `gpsLocation` (e.g., `"34.0151° N, 71.5249° E — Peshawar Cantt"`), `baseDailyRate` (`double`), `imageUrl`, `branch` (`@ManyToOne Branch` — Aggregation).
   * `abstract class SelfDriveVehicle extends Vehicle`: exposes `rentSelfDrive()` and `rentWithDriver(Driver)`. Subclasses:
     * `EconomyCar`: `fuelEfficiencyKmpl` (`double`) -> `calculateRent(int days)` = `days * baseDailyRate`
     * `SedanCar`: `trunkCapacityLiters` (`int`), `comfortChargePerDay` (`double`) -> `calculateRent(int days)` = `days * baseDailyRate + (days * comfortChargePerDay)`
     * `SUV`: `allWheelDrive` (`boolean`) -> `calculateRent(int days)` = `(days * baseDailyRate) * 1.15` (includes 15% insurance per Assignment 3 Task 7)
     * `Van`: `passengerSeats` (`int`), `perSeatCharge` (`double`) -> `calculateRent(int days)` = `days * baseDailyRate + (passengerSeats * perSeatCharge * days)`
   * `abstract class ChauffeurDrivenVehicle extends Vehicle`: **ONLY** supports chauffeur-driven bookings (`rentWithDriver(Driver)`); calling self-drive is prevented at domain & UI level (`isSelfDriveAllowed()` returns `false`). Subclasses:
     * `LuxuryCar`: `securityDeposit` (`double`), `chauffeurFeePerDay` (`double`) -> `calculateRent(int days)` = `(days * baseDailyRate) * 1.25 + (days * chauffeurFeePerDay)` (25% premium cover + chauffeur fee per Assignment 3 Task 7)
     * `LuxuryVan`: `passengerSeats` (`int`), `chauffeurFeePerDay` (`double`) -> `calculateRent(int days)` = `(days * baseDailyRate) * 1.25 + (days * chauffeurFeePerDay)`
3. **Open/Closed Principle — OCP & Polymorphism (Assignment 4 Tasks 4 & 6):**
   * `abstract class Charge`: `chargeID`, `description`, `abstract double calculate()`.
   * Concrete `@Entity` subclasses:
     * `LateReturnCharge`: `lateHours` (`int`), `hourlyRate` (`double`) -> `return lateHours * hourlyRate;`
     * `FuelCharge`: `missingLiters` (`double`), `pricePerLiter` (`double`) -> `return missingLiters * pricePerLiter;`
     * `DamageCharge`: `repairCost` (`double`), `severityMultiplier` (`double`) -> `return repairCost * severityMultiplier;`
     * `ExtraMileageCharge`: `extraKm` (`double`), `ratePerKm` (`double`) -> `return extraKm * ratePerKm;`
     * `TollTaxCharge`: `tollCount` (`int`), `ratePerToll` (`double`) -> `return tollCount * ratePerToll;`
   * `Invoice` holds `@OneToMany(cascade = CascadeType.ALL) List<Charge> charges` and loops over `charge.calculate()` polymorphically without `if/else` chains.
4. **Single Responsibility Principle — SRP (Assignment 4 Task 5):**
   * Separate `RentalAgreement` (contract entity & signing state), `BillingService` (bill & deposit settlement), `NotificationService` (alerts), `DocumentExporter` (PDF contract & invoice generation), and `AgreementRepository` (persistence).
5. **Interface Segregation Principle — ISP (Assignment 4 Task 8):**
   * Segregated interfaces implemented by service/domain adapters:
     * `IBookingOperations`: `verifyCustomer(...)`, `assignDriver(...)`
     * `IReportViewer`: `viewBranchReport(...)`
     * `IFleetMaintenance`: `inspectVehicle(...)`, `scheduleMaintenance(...)`
     * `IDriverOperations`: `viewAssignedTrips(...)`
6. **Dependency Inversion Principle — DIP (Assignment 4 Task 9):**
   * `Notifier` interface (`void send(String recipient, String message);`) implemented by `@Component` beans `SMSNotifier`, `EmailNotifier`, `WhatsAppNotifier`, and `InAppNotifier` (which persists alerts to MySQL `in_app_notifications` so users see them live in the navbar bell dropdown!).
   * `BookingService` receives `List<Notifier>` / `Notifier` via constructor injection.
7. **Aggregation vs. Composition (Assignment 3 Task 5):**
   * **Aggregation:** `Branch` aggregates `Vehicle` and `BranchStaff` (no `CascadeType.REMOVE`).
   * **Composition:** `Booking` composes `RentalAgreement` and `Inspection` (`orphanRemoval = true`, `CascadeType.ALL`).

---

## 3. END-TO-END FUNCTIONAL REQUIREMENTS (ALL 12 ASSIGNMENT 5 MODULES)

Implement every single workflow below so that a user can test the complete lifecycle in one sitting:

### 1. Authentication & Role-Based Access Control (5 Roles)
* Public Landing Page (`/`), Sign Up (`/register` for new Customers), Login (`/login`), and Logout (`/logout`).
* Include a **One-Click Demo Credential Helper Card** on the Login page showing all 5 seeded role accounts so evaluators/instructors can log in with 1 click or copy-paste.
* Strict Spring Security URL & method authorization for:
  * `ROLE_CUSTOMER` -> `/customer/**`
  * `ROLE_BRANCH_STAFF` -> `/staff/**`
  * `ROLE_DRIVER` -> `/driver/**`
  * `ROLE_FLEET_MANAGER` -> `/fleet/**`
  * `ROLE_ADMIN` -> `/admin/**`

### 2. Admin Module (`/admin/**`)
* **Branch Management:** Add new branches, edit existing branches, activate/close branches (8 branches across 3 cities: **Peshawar**, **Islamabad**, **Lahore**).
* **User & Role Management:** Create staff/driver/fleet manager/admin accounts, edit roles, activate/deactivate accounts, or delete users.
* **Vehicle Categories & Pricing/Penalty Rules (`PricingRuleConfig`):** Configure default daily rates per category, driver daily fee, cross-branch one-way drop-off fee (e.g., `Rs. 3,000`), security deposit amount (e.g., `Rs. 15,000`), free daily km allowance (e.g., `200 km/day`), late fine per hour (e.g., `Rs. 500/hr`), fuel shortfall rate per liter (e.g., `Rs. 280/L`), extra mileage rate per km (e.g., `Rs. 35/km`), toll tax rate, and grace period (e.g., `30 mins`).

### 3. Customer Verification & Blacklisting (`/customer/profile`, `/staff/verifications`)
* Customers upload **CNIC front/back image** and **Driving License image**, along with CNIC number, License number, **Date of Birth**, and **License Expiry Date**.
* **Automated Eligibility Guardrails (`DocumentVerifier`):**
  * **Blacklisted check:** Blacklisted customers cannot create any booking.
  * **Age & License Expiry check for Self-Drive:** Customers **under 21 years old** OR with an **expired driving license** (`licenseExpiryDate < pickupDate`) OR unapproved documents are strictly blocked from booking `SELF_DRIVE` rentals (with clear explanation messages in UI and backend validation).
* **Branch Staff Verification Queue:** View uploaded CNIC/License images side-by-side, check age/expiry badges, **Approve** or **Reject** (with reason), and **Blacklist / Unblacklist** customers with a recorded reason.

### 4. Fleet Management & Automated Vehicle Status (`/fleet/vehicles`)
* Fleet Manager (and Admin) can Add, Edit, Transfer between branches, and Remove vehicles (selecting concrete subclass: `EconomyCar`, `SedanCar`, `SUV`, `Van`, `LuxuryCar`, `LuxuryVan`, branch, daily rate, transmission, fuel level, odometer, GPS coordinates, and photo upload).
* **Automatic State Transitions:**
  * `AVAILABLE` -> `BOOKED` when a booking is confirmed.
  * `BOOKED` -> `RENTED` upon pickup handover inspection.
  * `RENTED` -> `AVAILABLE` upon clean return inspection (or `UNDER_MAINTENANCE` if return inspection flags damage/service needed).
  * `AVAILABLE` -> `UNDER_MAINTENANCE` when maintenance is scheduled/started, and back to `AVAILABLE` when maintenance is marked completed.

### 5. Search & Booking Engine (`/customer/search`, `/customer/bookings`, `/staff/walk-in`)
* **Live Search Filters:** Filter by **City**, **Pickup Branch**, **Pickup Date/Time**, **Return Date/Time**, **Vehicle Category**, **Max Daily Price (PKR)**, and **Transmission** (`AUTOMATIC` / `MANUAL`).
* **Zero Double-Booking Guarantee:** Backend query checks overlapping active/confirmed/rented bookings (`startDate < requestedEndDate && endDate > requestedStartDate` where status is not `CANCELLED` or `REJECTED`) AND excludes `UNDER_MAINTENANCE` vehicles.
* **Rental Options:**
  * **Self-Drive** vs. **With Driver** (automatically locked to *With Driver* for `LuxuryCar` and `LuxuryVan` per LSP!).
  * **Cross-Branch Return:** Optional selection of a different **Return Branch**, dynamically adding the configured one-way relocation fee in PKR.
  * **Interactive Security Deposit Payment Modal:** Simulated card/Raast/bank payment gateway where customer enters simulated payment details, pays the security deposit (`Rs. 15,000` or Luxury deposit), and receives a transaction reference.
  * **Walk-in / Phone Booking:** Branch staff can also create bookings on behalf of verified customers at the counter.
  * **Modify / Cancel Booking:** Customers can cancel bookings prior to pickup (triggering deposit refund status and releasing the vehicle).

### 6. Driver Management (`/fleet/drivers`, `/staff/bookings`, `/driver/dashboard`)
* Fleet Manager / Branch Staff view available drivers (`isAvailable == true`) and assign a driver to `WITH_DRIVER` bookings (`DriverAssignment`).
* Drivers log in to their dedicated portal to view assigned trips, **Accept / Decline** trip requests, **Start Trip**, **End Trip**, and **Report Vehicle Incident/Issue** (which immediately alerts the Fleet Manager).

### 7. Pickup Handover & Digital Rental Agreement (`/staff/handover/{bookingId}`)
* Branch Staff record **Pickup Inspection**: pickup condition photos (upload), starting fuel level (`%`), starting odometer (`km`), and existing scratches/notes.
* **Digital Rental Agreement (`RentalAgreement`):** Displays itemized terms, vehicle details, driver info (if any), deposit paid, and fine rules. Customer clicks **"Sign & Accept Digital Agreement"** (or signs on-screen at counter with timestamp & IP/user stamp) before vehicle status flips to `RENTED`. Customer can download the PDF agreement anytime.

### 8. Return Inspection, Polymorphic Billing & Deposit Settlement (`/staff/return/{bookingId}`)
* Branch Staff enter **Return Inspection**: actual return date/time, return condition photos, ending fuel level (`%`), ending odometer (`km`), toll count, and any new damage repair estimate + severity multiplier (`1.0x` minor, `1.5x` moderate, `2.0x` severe).
* **Polymorphic Charge Engine (`BillingService` + `Charge` subclasses):**
  1. Base Vehicle Rent via `vehicle.calculateRent(days)` (polymorphic per vehicle type!)
  2. Driver Charges (if `WITH_DRIVER`: `days * driverDailyAllowance`)
  3. Cross-Branch Drop-Off Fee (if `returnBranch != pickupBranch`)
  4. `LateReturnCharge` (hours past `endDate` + grace period × hourly rate)
  5. `FuelCharge` (if `returnFuelLevel < pickupFuelLevel`, calculated in liters × fuel rate)
  6. `ExtraMileageCharge` (if `(returnOdometer - pickupOdometer) > (days * freeKmPerDay)`)
  7. `DamageCharge` (`repairCost * severityMultiplier`)
  8. `TollTaxCharge` (`tollCount * ratePerToll`)
* **Deposit Deduction & Refund Calculation:**
  * Displays clear breakdown: `Total Bill` vs. `Security Deposit Held`.
  * If `Deposit >= Total Bill`: shows **`Refund Due to Customer = Deposit - Total Bill`** and `Net Balance Payable = Rs. 0`.
  * If `Total Bill > Deposit`: shows **`Deposit Consumed = Deposit`** and **`Additional Balance Payable by Customer = Total Bill - Deposit`**.
* **Invoice & Dispute Workflow:** Generates itemized `Invoice` (viewable in browser + downloadable PDF). Customer can raise a **Charge/Damage Dispute** from their booking history; Fleet Manager can review pickup vs. return photos and **Confirm, Reduce, or Waive** the disputed damage charge, recalculating the invoice & deposit refund automatically!

### 9. Preventive & Corrective Maintenance (`/fleet/maintenance`)
* Schedule maintenance by **target date** or **odometer km threshold**, and log maintenance history (`maintenanceType`, `cost` in PKR, `notes`, `status`: `SCHEDULED`, `IN_SERVICING`, `COMPLETED`).
* **Automated Maintenance Alerts (`@Scheduled` + startup check):** Flags vehicles whose `currentOdometerKm >= nextServiceDueKm` or `nextServiceDueDate <= LocalDate.now().plusDays(7)` and sends in-app alerts to the Fleet Manager.
* Vehicles in `UNDER_MAINTENANCE` cannot appear in customer search results or be booked.

### 10. In-App Notifications & Multi-Channel Notifier (`Notifier` DIP)
* Navbar **Notification Bell** with unread count badge and dropdown list for all logged-in users.
* Automatic alerts generated on: Booking Created/Confirmed, Document Approved/Rejected, Driver Assigned, Pickup Handover, Return & Invoice Issued, Maintenance Due, and **Overdue Rental Flagging** (scheduled task checks active `RENTED` bookings past `endDate` and sends overdue alerts).

### 11. Feedback & Complaints (`/customer/feedback`, `/staff/complaints`)
* After a booking is `COMPLETED`, the customer can submit a **1–5 Star Rating** and review, or file a **Complaint** (category, description).
* Branch Staff / Admin can view open complaints, add resolution notes, and mark them `RESOLVED`.

### 12. Role-Specific Dashboards & Exportable Reports
* **Customer Dashboard:** Active booking status tracker, live GPS location badge, verification status banner, quick search widget, past rentals & invoices.
* **Branch Staff Dashboard:** Pending document verifications, today's scheduled pickups, active rentals & expected returns, walk-in booking shortcut, open complaints.
* **Driver Dashboard:** Pending trip requests (Accept/Decline), active trip controls (Start/End Trip), incident reporting, completed trip history.
* **Fleet Manager Dashboard:** Fleet status breakdown chart (Available, Booked, Rented, Under Maintenance), **Pending Maintenance Alerts**, **Most Rented Vehicles**, vehicle GPS map/tracker table, open damage disputes.
* **Admin Dashboard (Executive Analytics + Exports):**
  * KPI Cards: Total Revenue (PKR), Active Rentals, Overdue Rentals, Total Fleet Utilization %, Pending Maintenance Count.
  * Interactive **Chart.js** charts: **Revenue per Branch** (bar chart) and **Most Rented Vehicles / Category Split** (doughnut chart).
  * **One-Click Report Exports:** Download **CSV** and **PDF** reports (Branch Revenue Report, Fleet Utilization Report, Overdue & Maintenance Report) filtered by date range.

---

## 4. AUTO-SEEDED DEMO DATA ON STARTUP (`DataSeeder.java`)
On application startup (only if database is empty), populate rich, realistic Pakistani demo data so every workflow works out of the box:

1. **8 Branches across 3 Cities:**
   * **Peshawar (3):** `Peshawar Cantt HQ` (Saddar Road), `Hayatabad Phase 3 Branch` (Bagh-e-Naran), `Peshawar Airport Desk` (Bacha Khan Intl Airport)
   * **Islamabad (3):** `Islamabad Blue Area Branch` (Jinnah Avenue), `F-7 Markaz Branch` (Jinnah Super), `Islamabad Intl Airport Desk`
   * **Lahore (2):** `Lahore Gulberg III Branch` (MM Alam Road), `DHA Phase 5 Branch` (CCA)
2. **Pre-Seeded Demo Accounts (Password for all: `Pass@123`):**
   * **Admin:** `admin@driveeasy.pk` (Bilal Ahmad — System Admin)
   * **Fleet Manager:** `fleet@driveeasy.pk` (Usman Tariq — Chief Fleet Manager)
   * **Branch Staff (Peshawar):** `staff.psh@driveeasy.pk` (Sara Khan — Peshawar Cantt HQ)
   * **Branch Staff (Islamabad):** `staff.isb@driveeasy.pk` (Hamza Malik — Islamabad Blue Area)
   * **Drivers (3):**
     * `driver1@driveeasy.pk` (Kamran Shah — LTV/HTV, Available)
     * `driver2@driveeasy.pk` (Tariq Mahmood — LTV/PSV, Available)
     * `driver3@driveeasy.pk` (Nadeem Abbas — LTV, On Trip)
   * **Customers (4 covering all verification edge cases!):**
     * `adil@student.nu.edu.pk` (M. Adil Saleem — **Verified**, Age 22, Valid License until 2029 — ready for instant self-drive or chauffeur booking)
     * `zainab@gmail.com` (Zainab Bibi — **Pending Verification**, uploaded sample CNIC/License — ready for Staff to test Approve/Reject)
     * `ali.young@gmail.com` (Ali Raza — **Verified but Under 21** (Age 19) — demonstrates self-drive age restriction rule!)
     * `omer.expired@gmail.com` (Omer Farooq — **Verified but Expired License** — demonstrates expired license self-drive block!)
3. **14 Vehicles across all 6 Subclasses & 8 Branches:**
   * `EconomyCar`: Suzuki Alto VXR (`Rs. 4,500/day`), Toyota Yaris GLI (`Rs. 6,000/day`), Suzuki Cultus VXL (`Rs. 5,000/day`)
   * `SedanCar`: Honda Civic Oriel (`Rs. 9,500/day`), Toyota Corolla Altis Grande (`Rs. 9,000/day`), Hyundai Elantra (`Rs. 10,000/day`)
   * `SUV`: Kia Sportage AWD (`Rs. 14,500/day`), Toyota Fortuner Sigma 4 (`Rs. 22,000/day`), Haval H6 HEV (`Rs. 16,500/day`)
   * `Van`: Toyota HiAce Grand Cabin (`Rs. 15,000/day`), Suzuki APV (`Rs. 8,500/day`)
   * `LuxuryCar` *(Chauffeur-Only LSP)*: Mercedes-Benz E-Class (`Rs. 35,000/day`), Audi A6 (`Rs. 32,000/day`)
   * `LuxuryVan` *(Chauffeur-Only LSP)*: Kia Carnival Executive (`Rs. 28,000/day`)
   * Set 1 vehicle to `UNDER_MAINTENANCE` and 1 vehicle near its `nextServiceDueKm` threshold so maintenance alerts appear immediately on the Fleet Manager dashboard!
4. **Sample Bookings Across Every Lifecycle Stage:**
   * 2 `COMPLETED` bookings with paid `Invoice`s (including polymorphic charges) and `Feedback` ratings (populates revenue charts immediately).
   * 1 `RENTED` (active) booking with signed `RentalAgreement` and `PICKUP` inspection — ready for Staff to test the **Return & Billing** flow right away!
   * 1 `RENTED` **overdue** booking (past `endDate` by 5 hours) — ready to demonstrate automatic **LateReturnCharge** calculation and overdue alerts!
   * 1 `BOOKED` (confirmed) booking — ready for Staff to test the **Pickup Handover** flow right away!
   * 1 `PENDING` booking awaiting driver assignment.

---

## 5. REQUIRED DOCUMENTATION FILES TO GENERATE IN PROJECT ROOT
1. **`README.md`:**
   * Project title, student credentials (`M. Adil Saleem | 25P-0638 | BCS-3A | Course: Software Design and Analysis | Instructor: Sameed ur Rehman | FAST-NUCES Peshawar`), architecture overview, exact step-by-step instructions to run in IntelliJ IDEA on Windows 11 with MySQL, and a table of all seeded demo login credentials.
2. **`DESIGN_MAPPING.md`:**
   * Explicit traceability matrix mapping every Assignment 1–4 artifact (Use Cases `UC-01` through `UC-32`, Abstraction, Modularization, Association/Aggregation/Composition, Inheritance, Polymorphism, Cohesion, Coupling, and all 5 SOLID principles: SRP, OCP, LSP, ISP, DIP) to exact Java packages, classes, interfaces, and line-level design decisions in the codebase.

---

## 6. EXECUTION CHECKLIST FOR ANTIGRAVITY
1. Generate the complete Maven project structure (`pom.xml`, `application.properties`, Java domain/repository/service/controller/security/config classes, and Thymeleaf HTML templates).
2. Ensure zero compilation errors on **Java 21** and clean Hibernate/MySQL table generation (`ddl-auto=update`).
3. Verify all Thymeleaf templates use valid Bootstrap 5 markup, display all prices in **PKR (Rs.)**, include the student credit footer, and handle null-safe expressions gracefully.
4. Run `mvn clean compile` (or `mvn test-compile`) to verify 100% build success before finishing.