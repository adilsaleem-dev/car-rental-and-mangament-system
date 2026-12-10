package com.driveeasy.crfms.vehicle;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("LUXURY_VAN")
@Getter
@Setter
@NoArgsConstructor
public class LuxuryVan extends ChauffeurDrivenVehicle {

    private int passengerSeats = 7;

    private double chauffeurFeePerDay = 3000.0;

    @Override
    public double calculateRent(int days) {
        int d = Math.max(1, days);
        return ((d * getBaseDailyRate()) * 1.25) + (d * chauffeurFeePerDay);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Luxury Van (Chauffeur-Only)";
    }
}
