package com.driveeasy.crfms.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "customers")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class Customer extends User {

    @Column(length = 30)
    private String cnicNumber;

    @Column(length = 40)
    private String licenseNumber;

    private LocalDate dateOfBirth;

    private LocalDate licenseExpiryDate;

    @Column(length = 255)
    private String cnicImagePath;

    @Column(length = 255)
    private String licenseImagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerificationStatus verificationStatus = VerificationStatus.UNVERIFIED;

    @Column(length = 255)
    private String rejectionReason;

    @Column(nullable = false)
    private boolean blacklisted = false;

    @Column(length = 255)
    private String blacklistReason;

    @Column(length = 60)
    private String creditCardInfo;
}
