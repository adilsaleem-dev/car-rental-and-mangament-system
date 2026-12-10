package com.driveeasy.crfms.common.interfaces;

/**
 * ISP: Fleet inspection & maintenance operations for Fleet Manager.
 */
public interface IFleetMaintenance {
    void inspectVehicle(Long vehicleId, String notes);
    void scheduleMaintenance(Long vehicleId, String maintenanceType, double cost, String notes);
}
