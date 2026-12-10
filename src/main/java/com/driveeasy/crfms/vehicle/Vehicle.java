package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "vehicles")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "vehicle_category", discriminatorType = DiscriminatorType.STRING)
@Getter
@Setter
@NoArgsConstructor
public abstract class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String vehicleID;

    @Column(nullable = false, length = 60)
    private String make;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false, unique = true, length = 30)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransmissionType transmission;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private VehicleStatus status = VehicleStatus.AVAILABLE;

    @Column(nullable = false)
    private double fuelLevel = 100.0;

    @Column(nullable = false)
    private double currentOdometerKm = 0.0;

    @Column(nullable = false)
    private double lastServiceOdometerKm = 0.0;

    @Column(nullable = false)
    private double nextServiceDueKm = 5000.0;

    private LocalDate nextServiceDueDate;

    @Column(length = 160)
    private String gpsLocation;

    @Column(nullable = false)
    private double baseDailyRate;

    @Column(length = 255)
    private String imageUrl;

    /**
     * Aggregation: deleting a Branch does not delete Vehicles.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    public abstract double calculateRent(int days);

    public abstract boolean isSelfDriveAllowed();

    public abstract String getCategoryDisplayName();

    public String getFullName() {
        return year + " " + make + " " + model;
    }

    public boolean isMaintenanceDueSoon() {
        boolean kmDue = currentOdometerKm >= (nextServiceDueKm - 500);
        boolean dateDue = nextServiceDueDate != null && !nextServiceDueDate.isAfter(LocalDate.now().plusDays(7));
        return kmDue || dateDue;
    }
}
