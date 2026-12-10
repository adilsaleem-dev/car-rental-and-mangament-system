package com.driveeasy.crfms.vehicle;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("VAN")
@Getter
@Setter
@NoArgsConstructor
public class Van extends SelfDriveVehicle {

    private int passengerSeats = 10;

    private double perSeatCharge = 250.0;

    @Override
    public double calculateRent(int days) {
        int d = Math.max(1, days);
        return (d * getBaseDailyRate()) + (passengerSeats * perSeatCharge * d);
    }

    @Override
    public String getCategoryDisplayName() {
        return "Van";
    }
}
