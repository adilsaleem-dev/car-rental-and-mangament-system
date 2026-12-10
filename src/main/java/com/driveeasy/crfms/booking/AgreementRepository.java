package com.driveeasy.crfms.booking;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * SRP (Assignment 4 Task 5): Dedicated repository wrapper for RentalAgreement persistence.
 */
@Repository
@RequiredArgsConstructor
public class AgreementRepository {

    private final RentalAgreementRepository jpaRepository;

    public RentalAgreement save(RentalAgreement agreement) {
        return jpaRepository.save(agreement);
    }

    public Optional<RentalAgreement> findByBookingId(Long bookingId) {
        return jpaRepository.findByBookingId(bookingId);
    }

    public Optional<RentalAgreement> findById(Long id) {
        return jpaRepository.findById(id);
    }
}
