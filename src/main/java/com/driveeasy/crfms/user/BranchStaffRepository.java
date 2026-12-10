package com.driveeasy.crfms.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BranchStaffRepository extends JpaRepository<BranchStaff, Long> {
    Optional<BranchStaff> findByEmail(String email);
}
