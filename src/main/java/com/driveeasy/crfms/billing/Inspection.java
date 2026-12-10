package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "inspections")
@Getter
@Setter
@NoArgsConstructor
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InspectionType type;

    private double fuelLevel;
    private double odometerKm;

    @Column(length = 255)
    private String photoPath;

    @Column(length = 600)
    private String notes;

    private boolean damageFlagged = false;
    private double damageRepairCost = 0.0;
    private double damageSeverityMultiplier = 1.0;
    private int tollCount = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspected_by_id")
    private User inspectedBy;

    @Column(nullable = false)
    private LocalDateTime inspectedAt = LocalDateTime.now();
}
