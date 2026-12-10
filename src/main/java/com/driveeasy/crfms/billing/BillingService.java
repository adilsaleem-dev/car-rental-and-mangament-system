package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.DepositStatus;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.vehicle.PricingRuleConfig;
import com.driveeasy.crfms.vehicle.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final ChargeRepository chargeRepository;
    private final FineCalculator fineCalculator;
    private final PricingService pricingService;
    private final NotificationService notificationService;

    @Transactional
    public Invoice generateReturnInvoice(Booking booking, Inspection pickup, Inspection ret) {
        PricingRuleConfig rules = pricingService.getConfig();
        Invoice invoice = invoiceRepository.findByBookingId(booking.getId()).orElseGet(Invoice::new);

        if (invoice.getInvoiceNumber() == null) {
            invoice.setInvoiceNumber("INV-" + booking.getBookingCode().replace("BK-", ""));
        }
        invoice.setBooking(booking);
        invoice.setBaseRent(booking.getVehicle().calculateRent(booking.getRentalDays()));
        invoice.setDriverCharges(booking.getDriverFee());
        invoice.setCrossBranchFee(booking.getCrossBranchFee());
        invoice.setSecurityDepositHeld(booking.getSecurityDepositPaid());
        invoice.setIssuedAt(LocalDateTime.now());
        invoice.getCharges().clear();

        List<Charge> extraCharges = fineCalculator.calculateExtraCharges(booking, pickup, ret, rules);
        for (Charge c : extraCharges) {
            invoice.addCharge(c);
        }

        invoice.recalculateTotals();
        updateDepositStatus(booking, invoice);
        invoice.setPaid(invoice.getBalancePayable() == 0.0);

        Invoice saved = invoiceRepository.save(invoice);
        notificationService.notifyUser(
                booking.getCustomer().getEmail(),
                "Invoice " + saved.getInvoiceNumber() + " issued for booking " + booking.getBookingCode()
                        + ". Total Bill: Rs. " + Math.round(saved.getTotalBill())
                        + (saved.getRefundDue() > 0 ? " | Refund Due: Rs. " + Math.round(saved.getRefundDue())
                        : " | Balance Payable: Rs. " + Math.round(saved.getBalancePayable()))
        );
        return saved;
    }

    @Transactional
    public void submitChargeDispute(Long chargeId, String reason) {
        Charge charge = chargeRepository.findById(chargeId)
                .orElseThrow(() -> new IllegalArgumentException("Charge not found"));
        charge.setDisputed(true);
        charge.setDisputeReason(reason);
        charge.setDisputeStatus(DisputeStatus.PENDING);
        chargeRepository.save(charge);

        notificationService.notifyInApp(
                "fleet@driveeasy.pk",
                "Customer disputed charge " + charge.getChargeID() + " (" + charge.getDescription() + "): " + reason,
                "DISPUTE"
        );
    }

    @Transactional
    public void resolveChargeDispute(Long chargeId, DisputeStatus resolution, Double adjustedAmount, String notes) {
        Charge charge = chargeRepository.findById(chargeId)
                .orElseThrow(() -> new IllegalArgumentException("Charge not found"));
        charge.setDisputeStatus(resolution);
        charge.setAdjustedAmount(adjustedAmount);
        charge.setDisputeResolutionNotes(notes);
        chargeRepository.save(charge);

        Invoice invoice = charge.getInvoice();
        invoice.recalculateTotals();
        updateDepositStatus(invoice.getBooking(), invoice);
        invoice.setPaid(invoice.getBalancePayable() == 0.0);
        invoiceRepository.save(invoice);

        notificationService.notifyUser(
                invoice.getBooking().getCustomer().getEmail(),
                "Dispute on charge " + charge.getChargeID() + " resolved as " + resolution
                        + ". Updated Total Bill: Rs. " + Math.round(invoice.getTotalBill())
        );
    }

    private void updateDepositStatus(Booking booking, Invoice invoice) {
        if (invoice.getRefundDue() > 0 && invoice.getTotalBill() == 0) {
            booking.setDepositStatus(DepositStatus.REFUNDED);
        } else if (invoice.getRefundDue() > 0) {
            booking.setDepositStatus(DepositStatus.PARTIALLY_REFUNDED);
        } else {
            booking.setDepositStatus(DepositStatus.CONSUMED);
        }
    }
}
