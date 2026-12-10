package com.driveeasy.crfms.billing;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("FUEL")
@Getter
@Setter
@NoArgsConstructor
public class FuelCharge extends Charge {

    private double missingLiters;
    private double pricePerLiter;

    public FuelCharge(String chargeID, String description, double missingLiters, double pricePerLiter) {
        setChargeID(chargeID);
        setDescription(description);
        this.missingLiters = missingLiters;
        this.pricePerLiter = pricePerLiter;
    }

    @Override
    public double calculate() {
        return Math.max(0.0, missingLiters) * pricePerLiter;
    }
}
