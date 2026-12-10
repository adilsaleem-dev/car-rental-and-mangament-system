package com.driveeasy.crfms.booking;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "rental_agreements")
@Getter
@Setter
@NoArgsConstructor
public class RentalAgreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String agreementCode;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Lob
    @Column(columnDefinition = "TEXT", nullable = false)
    private String termsText;

    @Column(nullable = false)
    private boolean signedByCustomer = false;

    private LocalDateTime signedAt;

    @Column(length = 120)
    private String signerIpOrUser;

    @Column(length = 120)
    private String signatureName;
}
