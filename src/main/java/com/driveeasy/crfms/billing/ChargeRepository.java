package com.driveeasy.crfms.billing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChargeRepository extends JpaRepository<Charge, Long> {
    List<Charge> findByDisputeStatus(DisputeStatus status);
    List<Charge> findByDisputedTrueOrderByIdDesc();
}
