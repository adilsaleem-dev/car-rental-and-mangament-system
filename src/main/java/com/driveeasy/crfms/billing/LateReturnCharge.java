package com.driveeasy.crfms.billing;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("LATE_RETURN")
@Getter
@Setter
@NoArgsConstructor
public class LateReturnCharge extends Charge {

    private int lateHours;
    private double hourlyRate;

    public LateReturnCharge(String chargeID, String description, int lateHours, double hourlyRate) {
        setChargeID(chargeID);
        setDescription(description);
        this.lateHours = lateHours;
        this.hourlyRate = hourlyRate;
    }

    @Override
    public double calculate() {
        return Math.max(0, lateHours) * hourlyRate;
    }
}
