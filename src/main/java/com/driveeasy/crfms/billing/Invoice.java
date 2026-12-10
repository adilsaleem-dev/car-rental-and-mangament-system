package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String invoiceNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    private double baseRent;
    private double driverCharges;
    private double crossBranchFee;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Charge> charges = new ArrayList<>();

    private double extraChargesTotal;
    private double totalBill;
    private double securityDepositHeld;
    private double depositConsumed;
    private double refundDue;
    private double balancePayable;

    @Column(nullable = false)
    private boolean paid = false;

    @Column(nullable = false)
    private LocalDateTime issuedAt = LocalDateTime.now();

    public void addCharge(Charge charge) {
        charge.setInvoice(this);
        this.charges.add(charge);
    }

    /**
     * OCP: Polymorphic calculation over Charge subclasses without if/else chains.
     */
    public void recalculateTotals() {
        double extras = 0.0;
        for (Charge charge : charges) {
            extras += charge.getEffectiveAmount();
        }
        this.extraChargesTotal = extras;
        this.totalBill = this.baseRent + this.driverCharges + this.crossBranchFee + extras;

        if (this.securityDepositHeld >= this.totalBill) {
            this.depositConsumed = this.totalBill;
            this.refundDue = this.securityDepositHeld - this.totalBill;
            this.balancePayable = 0.0;
        } else {
            this.depositConsumed = this.securityDepositHeld;
            this.refundDue = 0.0;
            this.balancePayable = this.totalBill - this.securityDepositHeld;
        }
    }
}
