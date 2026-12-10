package com.driveeasy.crfms.user;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "drivers")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class Driver extends User {

    @Column(nullable = false, length = 30)
    private String driverID;

    @Column(nullable = false, length = 30)
    private String licenseType; // LTV, HTV, PSV

    @Column(nullable = false)
    private boolean isAvailable = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DriverStatus status = DriverStatus.AVAILABLE;

    @Column(nullable = false)
    private double dailyAllowance = 2500.0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;
}
