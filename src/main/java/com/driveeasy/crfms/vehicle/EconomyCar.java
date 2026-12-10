package com.driveeasy.crfms.vehicle;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("ECONOMY")
@Getter
@Setter
@NoArgsConstructor
public class EconomyCar extends SelfDriveVehicle {

    private double fuelEfficiencyKmpl = 18.5;

    @Override
    public double calculateRent(int days) {
        return Math.max(1, days) * getBaseDailyRate();
    }

    @Override
    public String getCategoryDisplayName() {
        return "Economy Car";
    }
}
