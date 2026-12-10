package com.driveeasy.crfms.user;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Period;

/**
 * Automated Eligibility Guardrails (Assignment 5 Module 3).
 */
@Component
public class DocumentVerifier {

    public boolean isBlacklisted(Customer customer) {
        return customer != null && customer.isBlacklisted();
    }

    public int calculateAge(Customer customer, LocalDate referenceDate) {
        if (customer == null || customer.getDateOfBirth() == null || referenceDate == null) {
            return 0;
        }
        return Period.between(customer.getDateOfBirth(), referenceDate).getYears();
    }

    public boolean isLicenseValidOn(Customer customer, LocalDate pickupDate) {
        return customer != null
                && customer.getLicenseExpiryDate() != null
                && !customer.getLicenseExpiryDate().isBefore(pickupDate);
    }

    public boolean isEligibleForSelfDrive(Customer customer, LocalDate pickupDate) {
        return getSelfDriveIneligibilityReason(customer, pickupDate) == null;
    }

    public String getSelfDriveIneligibilityReason(Customer customer, LocalDate pickupDate) {
        if (customer == null) {
            return "Customer profile not found.";
        }
        if (customer.isBlacklisted()) {
            return "Account is blacklisted: " + (customer.getBlacklistReason() != null ? customer.getBlacklistReason() : "Policy violation");
        }
        if (customer.getVerificationStatus() != VerificationStatus.APPROVED) {
            return "Documents are not approved yet (current status: " + customer.getVerificationStatus() + "). Please upload CNIC & Driving License and wait for Branch Staff approval.";
        }
        int age = calculateAge(customer, pickupDate);
        if (age < 21) {
            return "Self-drive rentals require the driver to be at least 21 years old (your age at pickup: " + age + "). You may still book with a DriveEasy Chauffeur.";
        }
        if (!isLicenseValidOn(customer, pickupDate)) {
            return "Your driving license is expired or expires before the pickup date (" + customer.getLicenseExpiryDate() + "). Please renew your license or book With Driver.";
        }
        return null;
    }
}
