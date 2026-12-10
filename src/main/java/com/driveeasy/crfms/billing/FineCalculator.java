package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.vehicle.PricingRuleConfig;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * SRP: Calculates polymorphic Charge subclasses from pickup/return inspections & PricingRuleConfig.
 */
@Component
public class FineCalculator {

    public List<Charge> calculateExtraCharges(Booking booking,
                                              Inspection pickup,
                                              Inspection ret,
                                              PricingRuleConfig rules) {
        List<Charge> charges = new ArrayList<>();
        LocalDateTime actualReturn = booking.getActualReturnDate() != null
                ? booking.getActualReturnDate()
                : LocalDateTime.now();

        // 1. Late Return Charge (beyond endDate + gracePeriodMinutes)
        LocalDateTime graceDeadline = booking.getEndDate().plusMinutes(rules.getGracePeriodMinutes());
        if (actualReturn.isAfter(graceDeadline)) {
            long lateMinutes = Duration.between(booking.getEndDate(), actualReturn).toMinutes();
            int lateHours = (int) Math.ceil(lateMinutes / 60.0);
            if (lateHours > 0) {
                charges.add(new LateReturnCharge(
                        nextChargeId("LATE"),
                        "Late return (" + lateHours + " hr(s) past scheduled return)",
                        lateHours,
                        rules.getLateFinePerHour()
                ));
            }
        }

        // 2. Fuel Shortfall Charge (assume 50L tank standard)
        if (pickup != null && ret != null && ret.getFuelLevel() < pickup.getFuelLevel()) {
            double missingPercent = pickup.getFuelLevel() - ret.getFuelLevel();
            double missingLiters = Math.round((missingPercent / 100.0) * 50.0 * 10.0) / 10.0;
            if (missingLiters > 0.5) {
                charges.add(new FuelCharge(
                        nextChargeId("FUEL"),
                        String.format("Fuel shortfall (%.1f L missing vs pickup %.0f%%)", missingLiters, pickup.getFuelLevel()),
                        missingLiters,
                        rules.getFuelShortfallRatePerLiter()
                ));
            }
        }

        // 3. Extra Mileage Charge
        if (pickup != null && ret != null && ret.getOdometerKm() > pickup.getOdometerKm()) {
            double drivenKm = ret.getOdometerKm() - pickup.getOdometerKm();
            double allowedKm = booking.getRentalDays() * rules.getFreeDailyKmAllowance();
            if (drivenKm > allowedKm) {
                double extraKm = drivenKm - allowedKm;
                charges.add(new ExtraMileageCharge(
                        nextChargeId("KM"),
                        String.format("Extra mileage (%.0f km over %.0f km allowance)", extraKm, allowedKm),
                        extraKm,
                        rules.getExtraMileageRatePerKm()
                ));
            }
        }

        // 4. Damage Charge
        if (ret != null && ret.isDamageFlagged() && ret.getDamageRepairCost() > 0) {
            charges.add(new DamageCharge(
                    nextChargeId("DMG"),
                    "Vehicle damage (" + (ret.getNotes() != null && !ret.getNotes().isBlank() ? ret.getNotes() : "Return inspection") + ")",
                    ret.getDamageRepairCost(),
                    ret.getDamageSeverityMultiplier()
            ));
        }

        // 5. Toll Tax Charge
        if (ret != null && ret.getTollCount() > 0) {
            charges.add(new TollTaxCharge(
                    nextChargeId("TOLL"),
                    "Motorway / Highway tolls (" + ret.getTollCount() + " crossings)",
                    ret.getTollCount(),
                    rules.getTollTaxRate()
            ));
        }

        return charges;
    }

    private String nextChargeId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
