package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.billing.Inspection;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.Driver;
import com.driveeasy.crfms.vehicle.Vehicle;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String bookingCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pickup_branch_id", nullable = false)
    private Branch pickupBranch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_branch_id", nullable = false)
    private Branch returnBranch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RentalMode rentalMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private LocalDateTime endDate;

    private LocalDateTime actualReturnDate;

    private double estimatedRent;
    private double crossBranchFee;
    private double driverFee;
    private double securityDepositPaid;

    @Column(length = 80)
    private String depositTransactionRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private DepositStatus depositStatus = DepositStatus.HELD;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * Composition: Booking owns RentalAgreement lifecycle.
     */
    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private RentalAgreement rentalAgreement;

    /**
     * Composition: Booking owns Inspection lifecycle.
     */
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Inspection> inspections = new ArrayList<>();

    public int getRentalDays() {
        long hours = Math.max(1, Duration.between(startDate, endDate).toHours());
        return (int) Math.max(1, Math.ceil(hours / 24.0));
    }

    public boolean isOverdue() {
        return status == BookingStatus.RENTED && LocalDateTime.now().isAfter(endDate);
    }

    public boolean isCrossBranch() {
        return pickupBranch != null && returnBranch != null
                && !pickupBranch.getId().equals(returnBranch.getId());
    }
}
