package com.driveeasy.crfms.vehicle;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("SEDAN")
@Getter
@Setter
@NoArgsConstructor
public class SedanCar extends SelfDriveVehicle {

    private int trunkCapacityLiters = 470;

    private double comfortChargePerDay = 500.0;

    @Override
    public double calculateRent(int days) {
        int d = Math.max(1, days);
        return (d * getBaseDailyRate()) + (d * comfortChargePerDay);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Sedan Car";
    }
}
