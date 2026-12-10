package com.driveeasy.crfms.vehicle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pricing_rule_config")
@Getter
@Setter
@NoArgsConstructor
public class PricingRuleConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private double economyDefaultRate = 4500.0;
    private double sedanDefaultRate = 9500.0;
    private double suvDefaultRate = 15000.0;
    private double vanDefaultRate = 12000.0;
    private double luxuryCarDefaultRate = 35000.0;
    private double luxuryVanDefaultRate = 28000.0;

    private double driverDailyFee = 2500.0;
    private double crossBranchDropOffFee = 3000.0;
    private double standardSecurityDeposit = 15000.0;
    private double luxurySecurityDeposit = 50000.0;

    private double freeDailyKmAllowance = 200.0;
    private double lateFinePerHour = 500.0;
    private double fuelShortfallRatePerLiter = 280.0;
    private double extraMileageRatePerKm = 35.0;
    private double tollTaxRate = 150.0;
    private int gracePeriodMinutes = 30;
}
