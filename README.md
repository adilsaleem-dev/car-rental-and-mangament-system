# DriveEasy Rentals — Car Rental & Fleet Management System (CRFMS)

## Academic & Project Metadata
* **Project:** Car Rental & Fleet Management System (CRFMS) — DriveEasy Rentals
* **Student Name:** M. Adil Saleem
* **Roll Number:** 25P-0638
* **Section:** BCS-3A
* **Course:** Software Design and Analysis (Assignment #05)
* **Instructor:** Sameed ur Rehman
* **Institution:** FAST-NUCES (National University of Computer & Emerging Sciences), Peshawar
* **Currency:** All monetary amounts, daily rates, security deposits, driver fees, fines, and invoices are formatted in **PKR (Rs.)**.

---

## Architecture & Technology Stack
* **Language:** Java 21 (JDK 21)
* **Build Tool:** Apache Maven (`pom.xml`)
* **Backend:** Spring Boot 3.4.2 (Web, Data JPA, Security, Validation, Thymeleaf + Spring Security 6 Extras)
* **PDF Generation:** OpenPDF `2.0.3` (Digital Rental Agreements, Tax/Settlement Invoices, Executive Reports)
* **Database:** MySQL 8.x (`driveeasy_crfms`, auto-created via `createDatabaseIfNotExist=true`)
* **Frontend:** Thymeleaf + Bootstrap 5.3 + Bootstrap Icons + Chart.js

### Package Structure (`com.driveeasy.crfms`)
1. `user` — `User` (`JOINED` inheritance), `Customer`, `BranchStaff`, `Driver`, `FleetManager`, `Administrator`, `DocumentVerification`, `DocumentVerifier`
2. `branch` — `Branch`
3. `vehicle` — `Vehicle` (`SINGLE_TABLE` inheritance), `SelfDriveVehicle`, `ChauffeurDrivenVehicle`, `EconomyCar`, `SedanCar`, `SUV`, `Van`, `LuxuryCar`, `LuxuryVan`, `PricingRuleConfig`, `PricingService`
4. `booking` — `Booking`, `RentalAgreement`, `BookingService`, `VehicleSearchService`, `AgreementRepository`, `DocumentExporter`
5. `driver` — `DriverAssignment`, `DriverService`
6. `billing` — `Inspection`, `Invoice`, `Charge` (abstract `@Entity`), `LateReturnCharge`, `FuelCharge`, `DamageCharge`, `ExtraMileageCharge`, `TollTaxCharge`, `FineCalculator`, `BillingService`
7. `maintenance` — `MaintenanceSchedule`, `MaintenanceRecord`, `MaintenanceScheduler`
8. `notification` — `Notifier` (DIP interface), `SMSNotifier`, `EmailNotifier`, `WhatsAppNotifier`, `InAppNotifier`, `InAppNotification`, `NotificationService`
9. `feedback` — `Feedback`, `Complaint`
10. `reporting` — `Report`, `ReportGenerator`
11. `security` — `SecurityConfig`, `CustomUserDetailsService`, `RoleBasedAuthSuccessHandler`
12. `config` — `WebConfig`, `DataSeeder`, `GlobalModelAttributes`
13. `web` — `HomeAuthController`, `CustomerController`, `StaffController`, `DriverController`, `FleetController`, `AdminController`

---

## Running in IntelliJ IDEA on Windows 11 with MySQL
1. **Start MySQL 8.x** on `localhost:3306` (default `root` user with empty password, or update `src/main/resources/application.properties` if your MySQL has a password).
2. **Open Project:** In IntelliJ IDEA, choose **File → Open** and select this root folder (`pom.xml`).
3. **Select JDK 21:** Ensure Project SDK is set to **Java 21** (`File → Project Structure → Project SDK`).
4. **Run Application:** Run `DriveEasyCrfmsApplication.main()`.
   * Hibernate automatically creates all tables (`ddl-auto=update`).
   * `DataSeeder` automatically populates 8 branches, 14 vehicles, all demo accounts, sample bookings across every lifecycle stage, and placeholder images in `./uploads/`.
5. **Open Browser:** Navigate to `http://localhost:8080`.

---

## Pre-Seeded Demo Login Credentials
Password for **all** accounts: `Pass@123` (also available via the **One-Click Demo Credential Helper** on `/login`).

| Role | Email | Password | Scenario / Purpose |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin@driveeasy.pk` | `Pass@123` | Executive analytics (Chart.js), CSV/PDF reports, branches, users, pricing |
| **FLEET_MANAGER** | `fleet@driveeasy.pk` | `Pass@123` | Fleet inventory, maintenance alerts, live GPS tracker, damage disputes |
| **BRANCH_STAFF** | `staff.psh@driveeasy.pk` | `Pass@123` | KYC verification queue, driver assignment, pickup handover, return & billing |
| **BRANCH_STAFF** | `staff.isb@driveeasy.pk` | `Pass@123` | Islamabad Blue Area staff desk |
| **DRIVER** | `driver1@driveeasy.pk` | `Pass@123` | Kamran Shah (Available) — Accept/Decline/Start/End trips, report incidents |
| **DRIVER** | `driver2@driveeasy.pk` | `Pass@123` | Tariq Mahmood (Available) |
| **DRIVER** | `driver3@driveeasy.pk` | `Pass@123` | Nadeem Abbas (On Trip — `BK-202604`) |
| **CUSTOMER** | `adil@student.nu.edu.pk` | `Pass@123` | Verified (Age 22, Valid License until 2029) — Instant Self-Drive & Chauffeur |
| **CUSTOMER** | `zainab@gmail.com` | `Pass@123` | Pending KYC Verification — ready for Staff Approve/Reject testing |
| **CUSTOMER** | `ali.young@gmail.com` | `Pass@123` | Verified, Age 19 — demonstrates Self-Drive age (< 21) guardrail |
| **CUSTOMER** | `omer.expired@gmail.com` | `Pass@123` | Verified, Expired License — demonstrates expired license Self-Drive guardrail |
