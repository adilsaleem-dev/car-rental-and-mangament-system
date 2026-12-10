package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.user.Driver;
import jakarta.persistence.Entity;

@Entity
public abstract class SelfDriveVehicle extends Vehicle {

    @Override
    public boolean isSelfDriveAllowed() {
        return true;
    }

    public void rentSelfDrive() {
        if (getStatus() != VehicleStatus.AVAILABLE && getStatus() != VehicleStatus.BOOKED) {
            throw new IllegalStateException("Vehicle is not available for self-drive rental.");
        }
    }

    public void rentWithDriver(Driver driver) {
        if (driver == null || !driver.isAvailable()) {
            throw new IllegalStateException("Assigned driver is not available.");
        }
    }
}
