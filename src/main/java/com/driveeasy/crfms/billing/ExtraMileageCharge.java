package com.driveeasy.crfms.billing;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("EXTRA_MILEAGE")
@Getter
@Setter
@NoArgsConstructor
public class ExtraMileageCharge extends Charge {

    private double extraKm;
    private double ratePerKm;

    public ExtraMileageCharge(String chargeID, String description, double extraKm, double ratePerKm) {
        setChargeID(chargeID);
        setDescription(description);
        this.extraKm = extraKm;
        this.ratePerKm = ratePerKm;
    }

    @Override
    public double calculate() {
        return Math.max(0.0, extraKm) * ratePerKm;
    }
}
