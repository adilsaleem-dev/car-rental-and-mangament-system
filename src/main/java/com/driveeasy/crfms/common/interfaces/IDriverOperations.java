package com.driveeasy.crfms.common.interfaces;

import com.driveeasy.crfms.driver.DriverAssignment;

import java.util.List;

/**
 * ISP: Driver trip operations for Driver role.
 */
public interface IDriverOperations {
    List<DriverAssignment> viewAssignedTrips(Long driverId);
}
