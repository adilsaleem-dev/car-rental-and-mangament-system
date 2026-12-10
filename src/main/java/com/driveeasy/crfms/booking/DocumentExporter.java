package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.billing.Charge;
import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.common.CurrencyUtil;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

/**
 * SRP (Assignment 4 Task 5): Dedicated PDF generator for Rental Agreements and Invoices.
 */
@Service
public class DocumentExporter {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    public byte[] exportAgreementPdf(RentalAgreement agreement) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 45, 92));
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.DARK_GRAY);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            doc.add(new Paragraph("DRIVEEASY RENTALS — DIGITAL RENTAL AGREEMENT", titleFont));
            doc.add(new Paragraph("Agreement Code: " + agreement.getAgreementCode() + " | Booking: "
                    + agreement.getBooking().getBookingCode(), subFont));
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph(agreement.getTermsText(), bodyFont));
            doc.add(Chunk.NEWLINE);

            Paragraph sig = new Paragraph(
                    agreement.isSignedByCustomer()
                            ? "SIGNED DIGITALLY BY: " + agreement.getSignatureName()
                            + "\nSigned At: " + agreement.getSignedAt().format(DT_FMT)
                            + "\nRecorded By: " + agreement.getSignerIpOrUser()
                            : "STATUS: PENDING CUSTOMER SIGNATURE",
                    subFont
            );
            doc.add(sig);
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("DriveEasy Rentals (Peshawar | Islamabad | Lahore) — FAST-NUCES SDA Project", bodyFont));

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate Agreement PDF", e);
        }
    }

    public byte[] exportInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 45, 92));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            Booking b = invoice.getBooking();
            doc.add(new Paragraph("DRIVEEASY RENTALS — TAX & SETTLEMENT INVOICE", titleFont));
            doc.add(new Paragraph("Invoice #: " + invoice.getInvoiceNumber() + "   |   Booking: " + b.getBookingCode(), boldFont));
            doc.add(new Paragraph("Customer: " + b.getCustomer().getName() + " (" + b.getCustomer().getEmail() + ")", bodyFont));
            doc.add(new Paragraph("Vehicle: " + b.getVehicle().getFullName() + " [" + b.getVehicle().getLicensePlate() + "]", bodyFont));
            doc.add(new Paragraph("Issued: " + invoice.getIssuedAt().format(DT_FMT), bodyFont));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(3);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2.5f, 4.5f, 2.0f});

            addHeaderCell(table, "Item");
            addHeaderCell(table, "Description");
            addHeaderCell(table, "Amount (PKR)");

            addRow(table, "Base Vehicle Rent", b.getVehicle().getCategoryDisplayName() + " (" + b.getRentalDays() + " day(s))",
                    CurrencyUtil.formatPkr(invoice.getBaseRent()), bodyFont);
            if (invoice.getDriverCharges() > 0) {
                addRow(table, "Driver Allowance", "Chauffeur service for " + b.getRentalDays() + " day(s)",
                        CurrencyUtil.formatPkr(invoice.getDriverCharges()), bodyFont);
            }
            if (invoice.getCrossBranchFee() > 0) {
                addRow(table, "Cross-Branch Drop-Off", b.getPickupBranch().getName() + " -> " + b.getReturnBranch().getName(),
                        CurrencyUtil.formatPkr(invoice.getCrossBranchFee()), bodyFont);
            }
            for (Charge c : invoice.getCharges()) {
                addRow(table, c.getChargeCategory(), c.getDescription() + " [" + c.getDisputeStatus() + "]",
                        CurrencyUtil.formatPkr(c.getEffectiveAmount()), bodyFont);
            }

            doc.add(table);
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Total Bill: " + CurrencyUtil.formatPkr(invoice.getTotalBill()), boldFont));
            doc.add(new Paragraph("Security Deposit Held: " + CurrencyUtil.formatPkr(invoice.getSecurityDepositHeld()), bodyFont));
            doc.add(new Paragraph("Refund Due to Customer: " + CurrencyUtil.formatPkr(invoice.getRefundDue()), boldFont));
            doc.add(new Paragraph("Additional Balance Payable: " + CurrencyUtil.formatPkr(invoice.getBalancePayable()), boldFont));

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate Invoice PDF", e);
        }
    }

    private void addHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE)));
        cell.setBackgroundColor(new Color(15, 45, 92));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addRow(PdfPTable table, String col1, String col2, String col3, Font font) {
        table.addCell(new PdfPCell(new Phrase(col1, font)));
        table.addCell(new PdfPCell(new Phrase(col2, font)));
        PdfPCell amt = new PdfPCell(new Phrase(col3, font));
        amt.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(amt);
    }
}
