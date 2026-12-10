package com.driveeasy.crfms.feedback;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Complaint> findAllByOrderByCreatedAtDesc();
    List<Complaint> findByStatusNotOrderByCreatedAtDesc(ComplaintStatus status);
}
