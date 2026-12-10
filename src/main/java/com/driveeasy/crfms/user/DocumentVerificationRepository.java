package com.driveeasy.crfms.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentVerificationRepository extends JpaRepository<DocumentVerification, Long> {
    List<DocumentVerification> findByCustomerIdOrderByReviewedAtDesc(Long customerId);
}
