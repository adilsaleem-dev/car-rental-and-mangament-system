package com.driveeasy.crfms.reporting;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Setter
public class Report {
    private String title;
    private double totalRevenue;
    private long activeRentals;
    private long overdueRentals;
    private double fleetUtilizationPercent;
    private long pendingMaintenanceCount;
    private Map<String, Double> revenueByBranch = new LinkedHashMap<>();
    private Map<String, Long> rentalsByCategory = new LinkedHashMap<>();
}
