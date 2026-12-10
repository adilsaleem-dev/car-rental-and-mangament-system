package com.driveeasy.crfms.branch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    Optional<Branch> findByBranchCode(String branchCode);
    List<Branch> findByActiveTrueOrderByCityAscNameAsc();
    List<Branch> findByCityAndActiveTrue(String city);
}
