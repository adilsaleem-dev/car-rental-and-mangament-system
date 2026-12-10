package com.driveeasy.crfms.vehicle;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("SUV")
@Getter
@Setter
@NoArgsConstructor
public class SUV extends SelfDriveVehicle {

    private boolean allWheelDrive = true;

    @Override
    public double calculateRent(int days) {
        int d = Math.max(1, days);
        // Includes 15% SUV insurance cover per Assignment 3 Task 7
        return (d * getBaseDailyRate()) * 1.15;
    }

    @Override
    public String getCategoryDisplayName() {
        return "SUV";
    }
}
