package com.driveeasy.crfms.billing;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("TOLL_TAX")
@Getter
@Setter
@NoArgsConstructor
public class TollTaxCharge extends Charge {

    private int tollCount;
    private double ratePerToll;

    public TollTaxCharge(String chargeID, String description, int tollCount, double ratePerToll) {
        setChargeID(chargeID);
        setDescription(description);
        this.tollCount = tollCount;
        this.ratePerToll = ratePerToll;
    }

    @Override
    public double calculate() {
        return Math.max(0, tollCount) * ratePerToll;
    }
}
