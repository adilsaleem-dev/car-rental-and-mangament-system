package com.driveeasy.crfms.reporting;

import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.booking.BookingStatus;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.CurrencyUtil;
import com.driveeasy.crfms.common.interfaces.IReportViewer;
import com.driveeasy.crfms.maintenance.MaintenanceScheduler;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportGenerator implements IReportViewer {

    private final InvoiceRepository invoiceRepository;
    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final MaintenanceScheduler maintenanceScheduler;

    @Override
    public Report viewBranchReport(Long branchId) {
        return generateExecutiveReport(null, null, branchId);
    }

    public Report generateExecutiveReport(LocalDate from, LocalDate to, Long branchId) {
        Report report = new Report();
        report.setTitle("DriveEasy Executive Fleet & Revenue Report");

        List<Invoice> invoices = invoiceRepository.findAll();
        List<Booking> bookings = bookingRepository.findAll();
        List<Vehicle> vehicles = vehicleRepository.findAll();
        List<Branch> branches = branchRepository.findAll();

        Map<String, Double> branchRev = new LinkedHashMap<>();
        for (Branch b : branches) {
            if (branchId == null || b.getId().equals(branchId)) {
                branchRev.put(b.getName(), 0.0);
            }
        }

        double totalRev = 0.0;
        for (Invoice inv : invoices) {
            LocalDate issuedDate = inv.getIssuedAt().toLocalDate();
            if (from != null && issuedDate.isBefore(from)) continue;
            if (to != null && issuedDate.isAfter(to)) continue;
            Branch b = inv.getBooking().getPickupBranch();
            if (branchId != null && !b.getId().equals(branchId)) continue;
            totalRev += inv.getTotalBill();
            branchRev.merge(b.getName(), inv.getTotalBill(), Double::sum);
        }

        long activeRentals = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.RENTED)
                .count();
        long overdueRentals = bookingRepository.findOverdueBookings(LocalDateTime.now()).size();
        long rentedOrBooked = vehicles.stream()
                .filter(v -> v.getStatus() == VehicleStatus.RENTED || v.getStatus() == VehicleStatus.BOOKED)
                .count();
        double utilization = vehicles.isEmpty() ? 0.0 : (rentedOrBooked * 100.0) / vehicles.size();

        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        for (Booking b : bookings) {
            if (b.getStatus() == BookingStatus.CANCELLED || b.getStatus() == BookingStatus.REJECTED) continue;
            String cat = b.getVehicle().getCategoryDisplayName();
            categoryCounts.merge(cat, 1L, Long::sum);
        }

        report.setTotalRevenue(totalRev);
        report.setActiveRentals(activeRentals);
        report.setOverdueRentals(overdueRentals);
        report.setFleetUtilizationPercent(Math.round(utilization * 10.0) / 10.0);
        report.setPendingMaintenanceCount(maintenanceScheduler.getVehiclesDueForMaintenance().size());
        report.setRevenueByBranch(branchRev);
        report.setRentalsByCategory(categoryCounts);
        return report;
    }

    public byte[] exportCsvReport(LocalDate from, LocalDate to) {
        Report r = generateExecutiveReport(from, to, null);
        StringBuilder sb = new StringBuilder();
        sb.append("Report,Total Revenue (PKR),Active Rentals,Overdue Rentals,Fleet Utilization %,Pending Maintenance\n");
        sb.append(String.format("\"%s\",%.0f,%d,%d,%.1f,%d\n\n",
                r.getTitle(), r.getTotalRevenue(), r.getActiveRentals(),
                r.getOverdueRentals(), r.getFleetUtilizationPercent(), r.getPendingMaintenanceCount()));
        sb.append("Branch Name,Revenue (PKR)\n");
        for (Map.Entry<String, Double> e : r.getRevenueByBranch().entrySet()) {
            sb.append(String.format("\"%s\",%.0f\n", e.getKey(), e.getValue()));
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportPdfReport(LocalDate from, LocalDate to) {
        Report r = generateExecutiveReport(from, to, null);
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 45, 92));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            doc.add(new Paragraph("DRIVEEASY RENTALS — EXECUTIVE ANALYTICS REPORT", titleFont));
            doc.add(new Paragraph("Generated: " + LocalDate.now()
                    + (from != null ? " | From: " + from : "")
                    + (to != null ? " | To: " + to : ""), bodyFont));
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Total Revenue: " + CurrencyUtil.formatPkr(r.getTotalRevenue()), boldFont));
            doc.add(new Paragraph("Active Rentals: " + r.getActiveRentals() + " | Overdue Rentals: " + r.getOverdueRentals(), bodyFont));
            doc.add(new Paragraph("Fleet Utilization: " + r.getFleetUtilizationPercent() + "% | Pending Maintenance Alerts: " + r.getPendingMaintenanceCount(), bodyFont));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            PdfPCell h1 = new PdfPCell(new Phrase("Branch", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE)));
            h1.setBackgroundColor(new Color(15, 45, 92));
            h1.setPadding(6);
            PdfPCell h2 = new PdfPCell(new Phrase("Revenue (PKR)", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE)));
            h2.setBackgroundColor(new Color(15, 45, 92));
            h2.setPadding(6);
            table.addCell(h1);
            table.addCell(h2);

            for (Map.Entry<String, Double> e : r.getRevenueByBranch().entrySet()) {
                table.addCell(new Phrase(e.getKey(), bodyFont));
                table.addCell(new Phrase(CurrencyUtil.formatPkr(e.getValue()), bodyFont));
            }
            doc.add(table);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate Report PDF", e);
        }
    }
}
