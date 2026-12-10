package com.driveeasy.crfms.vehicle;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("LUXURY_CAR")
@Getter
@Setter
@NoArgsConstructor
public class LuxuryCar extends ChauffeurDrivenVehicle {

    private double securityDeposit = 50000.0;

    private double chauffeurFeePerDay = 3000.0;

    @Override
    public double calculateRent(int days) {
        int d = Math.max(1, days);
        // 25% premium cover + chauffeur fee per Assignment 3 Task 7
        return ((d * getBaseDailyRate()) * 1.25) + (d * chauffeurFeePerDay);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Luxury Car (Chauffeur-Only)";
    }
}
