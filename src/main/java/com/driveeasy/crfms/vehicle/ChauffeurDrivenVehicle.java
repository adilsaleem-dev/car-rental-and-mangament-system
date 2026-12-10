package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.user.Driver;
import jakarta.persistence.Entity;

@Entity
public abstract class ChauffeurDrivenVehicle extends Vehicle {

    @Override
    public boolean isSelfDriveAllowed() {
        return false;
    }

    public void rentWithDriver(Driver driver) {
        if (driver == null || !driver.isAvailable()) {
            throw new IllegalStateException("Chauffeur-driven vehicle requires an available driver.");
        }
    }
}
