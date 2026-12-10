package com.driveeasy.crfms.billing;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("DAMAGE")
@Getter
@Setter
@NoArgsConstructor
public class DamageCharge extends Charge {

    private double repairCost;
    private double severityMultiplier = 1.0;

    public DamageCharge(String chargeID, String description, double repairCost, double severityMultiplier) {
        setChargeID(chargeID);
        setDescription(description);
        this.repairCost = repairCost;
        this.severityMultiplier = severityMultiplier;
    }

    @Override
    public double calculate() {
        return Math.max(0.0, repairCost) * Math.max(1.0, severityMultiplier);
    }
}
