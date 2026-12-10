package com.driveeasy.crfms.billing;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "charges")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "charge_type", discriminatorType = DiscriminatorType.STRING)
@Getter
@Setter
@NoArgsConstructor
public abstract class Charge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String chargeID;

    @Column(nullable = false, length = 255)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false)
    private boolean disputed = false;

    @Column(length = 400)
    private String disputeReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DisputeStatus disputeStatus = DisputeStatus.NONE;

    private Double adjustedAmount;

    @Column(length = 400)
    private String disputeResolutionNotes;

    public abstract double calculate();

    public double getEffectiveAmount() {
        if (disputeStatus == DisputeStatus.WAIVED) {
            return 0.0;
        }
        if (disputeStatus == DisputeStatus.REDUCED && adjustedAmount != null) {
            return Math.max(0.0, adjustedAmount);
        }
        return calculate();
    }

    public String getChargeCategory() {
        return this.getClass().getSimpleName();
    }
}
