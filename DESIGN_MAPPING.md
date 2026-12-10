# DESIGN MAPPING — Assignments 1–4 Traceability Matrix

**Project:** Car Rental & Fleet Management System (CRFMS) — DriveEasy Rentals  
**Student:** M. Adil Saleem | **Roll Number:** 25P-0638 | **Section:** BCS-3A  
**Course:** Software Design and Analysis (Assignment #05) | **Instructor:** Sameed ur Rehman | **FAST-NUCES Peshawar**

---

## 1. OOP & Architectural Principles (Assignments 3 & 4)

| Concept / Principle | Assignment Reference | Codebase Implementation |
| :--- | :--- | :--- |
| **Abstraction & Inheritance (Users)** | Assignment 3 Tasks 1 & 6; Assignment 4 Part A | `com.driveeasy.crfms.user.User` (abstract `@Entity` with `InheritanceType.JOINED`, `register()`, `login()`, `logout()`) extended by `Customer`, `BranchStaff`, `Driver`, `FleetManager`, `Administrator`. |
| **Modularization (High Cohesion, Low Coupling)** | Assignment 3 Task 2 | 12 cohesive domain packages: `user`, `branch`, `vehicle`, `booking`, `driver`, `billing`, `maintenance`, `notification`, `feedback`, `reporting`, `security`, `config`. |
| **Aggregation vs. Composition** | Assignment 3 Task 5 | **Aggregation:** `Branch` aggregates `BranchStaff` and `Vehicle` via `@ManyToOne` without `CascadeType.REMOVE`. **Composition:** `Booking` composes `RentalAgreement` (`@OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)`) and `Inspection` (`@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)`). |
| **Single Responsibility Principle (SRP)** | Assignment 4 Task 5 | `RentalAgreement` (contract entity), `AgreementRepository` (persistence wrapper), `BillingService` & `FineCalculator` (billing/fines), `NotificationService` (alerts), and `DocumentExporter` (OpenPDF generation). |
| **Open/Closed Principle (OCP) & Polymorphism** | Assignment 4 Tasks 4 & 6 | `com.driveeasy.crfms.billing.Charge` (abstract `@Entity` with `abstract double calculate()`) extended by `LateReturnCharge`, `FuelCharge`, `DamageCharge`, `ExtraMileageCharge`, and `TollTaxCharge`. `Invoice.recalculateTotals()` iterates polymorphically without `if/else` chains. |
| **Liskov Substitution Principle (LSP)** | Assignment 4 Task 7 | `Vehicle` -> `SelfDriveVehicle` (`EconomyCar`, `SedanCar`, `SUV`, `Van`) & `ChauffeurDrivenVehicle` (`LuxuryCar`, `LuxuryVan`). `isSelfDriveAllowed()` returns `false` on `ChauffeurDrivenVehicle`, enforced in `BookingService` and UI booking modal. |
| **Interface Segregation Principle (ISP)** | Assignment 4 Task 8 | Segregated interfaces in `com.driveeasy.crfms.common.interfaces`: `IBookingOperations` (`BookingService`), `IReportViewer` (`ReportGenerator`), `IFleetMaintenance` (`MaintenanceScheduler`), `IDriverOperations` (`DriverService`). |
| **Dependency Inversion Principle (DIP)** | Assignment 4 Task 9 | `com.driveeasy.crfms.notification.Notifier` interface implemented by `@Component` beans `SMSNotifier`, `EmailNotifier`, `WhatsAppNotifier`, and `InAppNotifier`. `NotificationService` depends on `List<Notifier>` via constructor injection. |

---

## 2. Use Case Traceability (`UC-01` through `UC-32`)

| Use Case ID | Use Case Name | Primary Actor(s) | Controller / Service / View |
| :--- | :--- | :--- | :--- |
| **UC-01** | Register Customer Account | Customer | `HomeAuthController.handleRegister()`, `templates/register.html` |
| **UC-02** | Login & Role-Based Redirect | All 5 Roles | `SecurityConfig`, `RoleBasedAuthSuccessHandler`, `templates/login.html` |
| **UC-03** | Logout | All 5 Roles | `SecurityConfig` (`/logout`), `fragments/layout.html` |
| **UC-04** | Upload CNIC & Driving License (KYC) | Customer | `CustomerController.updateProfile()`, `FileStorageService`, `customer/profile.html` |
| **UC-05** | Review & Approve/Reject Customer KYC | Branch Staff | `StaffController.reviewCustomer()`, `BookingService.verifyCustomer()`, `staff/verifications.html` |
| **UC-06** | Blacklist / Unblacklist Customer | Branch Staff | `StaffController.toggleBlacklist()`, `DocumentVerifier.isBlacklisted()` |
| **UC-07** | Enforce Age (>=21) & License Guardrails | System | `DocumentVerifier.getSelfDriveIneligibilityReason()`, `BookingService.createBooking()` |
| **UC-08** | Search Available Vehicles (Filters) | Public / Customer | `VehicleSearchService.searchAvailableVehicles()`, `search.html`, `customer/search.html` |
| **UC-09** | Zero Double-Booking Check | System | `BookingRepository.findOverlappingBookings()`, `VehicleSearchService.isAvailableForWindow()` |
| **UC-10** | Create Booking & Pay Security Deposit | Customer | `CustomerController.createBooking()`, `BookingService.createBooking()`, `customer/search.html` |
| **UC-11** | Cross-Branch One-Way Return Booking | Customer / Staff | `Booking.isCrossBranch()`, `PricingRuleConfig.crossBranchDropOffFee` |
| **UC-12** | Cancel Booking & Refund Deposit | Customer | `CustomerController.cancelBooking()`, `BookingService.cancelBooking()` |
| **UC-13** | Create Walk-In / Counter Booking | Branch Staff | `StaffController.createWalkIn()`, `staff/walk-in.html` |
| **UC-14** | Assign Available Driver to Booking | Branch Staff | `StaffController.assignDriver()`, `BookingService.assignDriver()`, `DriverAssignment` |
| **UC-15** | Accept / Decline Assigned Trip | Driver | `DriverController.acceptTrip()`, `DriverController.declineTrip()`, `DriverService` |
| **UC-16** | Start & End Chauffeur Trip | Driver | `DriverController.startTrip()`, `DriverController.endTrip()`, `driver/dashboard.html` |
| **UC-17** | Report Vehicle Incident During Trip | Driver | `DriverController.reportIncident()`, `DriverService.reportIncident()` |
| **UC-18** | Sign Digital Rental Agreement | Customer / Staff | `BookingService.signAgreement()`, `RentalAgreement`, `customer/bookings.html` |
| **UC-19** | Download Agreement PDF | Customer / Staff | `HomeAuthController.downloadAgreementPdf()`, `DocumentExporter.exportAgreementPdf()` |
| **UC-20** | Perform Pickup Handover Inspection | Branch Staff | `StaffController.submitHandover()`, `BookingService.performPickupHandover()`, `staff/handover.html` |
| **UC-21** | Perform Return Inspection & Damage Flag | Branch Staff | `StaffController.submitReturn()`, `BookingService.performReturnInspection()`, `staff/return.html` |
| **UC-22** | Polymorphic Fine & Invoice Generation | System | `FineCalculator`, `BillingService.generateReturnInvoice()`, `Invoice.recalculateTotals()` |
| **UC-23** | Security Deposit Settlement & Refund | System | `Invoice.recalculateTotals()`, `BillingService.updateDepositStatus()` |
| **UC-24** | Download Itemized Invoice PDF | Customer / Staff | `HomeAuthController.downloadInvoicePdf()`, `DocumentExporter.exportInvoicePdf()` |
| **UC-25** | Submit & Resolve Charge/Damage Dispute | Customer / Fleet Mgr | `CustomerController.submitDispute()`, `FleetController.resolveDispute()`, `BillingService` |
| **UC-26** | Add / Edit / Transfer / Delete Vehicles | Fleet Manager | `FleetController.addVehicle()`, `transferVehicle()`, `deleteVehicle()`, `fleet/vehicles.html` |
| **UC-27** | Schedule & Complete Vehicle Maintenance | Fleet Manager | `FleetController.scheduleMaintenance()`, `completeMaintenance()`, `MaintenanceScheduler` |
| **UC-28** | Automated Maintenance & Overdue Alerts | System (`@Scheduled`) | `MaintenanceScheduler.checkMaintenanceAndOverdueRentals()`, `NotificationService` |
| **UC-29** | View In-App Notification Bell Alerts | All Authenticated | `GlobalModelAttributes`, `NotificationService`, `fragments/layout.html` |
| **UC-30** | Submit 1–5 Star Trip Rating & Complaint | Customer | `CustomerController.submitFeedback()`, `submitComplaint()`, `customer/feedback.html` |
| **UC-31** | Resolve Customer Complaints | Branch Staff | `StaffController.resolveComplaint()`, `staff/complaints.html` |
| **UC-32** | Executive Analytics, Branches, Users, Pricing & Exports | Admin | `AdminController`, `ReportGenerator.exportCsvReport()`, `exportPdfReport()`, `admin/dashboard.html` |
