package com.driveeasy.crfms.common.interfaces;

/**
 * ISP: Booking & verification operations used by Branch Staff.
 */
public interface IBookingOperations {
    void verifyCustomer(Long customerId, boolean approved, String reason, Long staffId);
    void assignDriver(Long bookingId, Long driverId);
}
