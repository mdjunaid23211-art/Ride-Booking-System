package com.ridebooking.ui;

import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.RideService;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.Map;

/**
 * Analytics and Summary Reports panel displaying revenue, averages,
 * vehicle usage breakdown, driver utilization, status table, and Java2D revenue chart.
 */
public class ReportsPanel extends JPanel {
    private final RideService rideService;
    private final DriverService driverService;

    private final Theme.StatCard totalRidesCard;
    private final Theme.StatCard completedRevenueCard;
    private final Theme.StatCard averageFareCard;
    private final Theme.StatCard topVehicleCard;
    private final Theme.StatCard driverUtilCard;
    private final Theme.StatCard pendingCancelledCard;

    private final DefaultTableModel statusReportModel;
    private final DefaultTableModel vehicleReportModel;
    private final RevenueChart revenueChart;

    public ReportsPanel(RideService rideService, DriverService driverService) {
        this.rideService = rideService;
        this.driverService = driverService;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(Theme.createPageHeader(
                "Reports & Analytics",
                "Real-time financial summary, ride status breakdown, and fleet utilization metrics",
                null
        ), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);

        // 1. Summary KPI Row (2x3)
        JPanel kpiGrid = new JPanel(new GridLayout(2, 3, 14, 14));
        kpiGrid.setOpaque(false);

        totalRidesCard = new Theme.StatCard("Total Recorded Rides", "0", "Across all statuses", Theme.PRIMARY, Theme.PRIMARY_SOFT);
        completedRevenueCard = new Theme.StatCard("Completed Ride Revenue", "₹0.00", "Earned from completed trips", Theme.SUCCESS, Theme.SUCCESS_SOFT);
        averageFareCard = new Theme.StatCard("Average Completed Fare", "₹0.00", "Mean fare per finished ride", Theme.PURPLE, Theme.PURPLE_SOFT);
        topVehicleCard = new Theme.StatCard("Most Used Vehicle Type", "-", "Highest booking volume", Theme.TEAL, Theme.TEAL_SOFT);
        driverUtilCard = new Theme.StatCard("Driver Utilization", "0%", "Busy vs Total drivers", Theme.WARNING, Theme.WARNING_SOFT);
        pendingCancelledCard = new Theme.StatCard("Pending / Cancelled", "0 / 0", "Queue vs Cancelled count", Theme.DANGER, Theme.DANGER_SOFT);

        kpiGrid.add(totalRidesCard);
        kpiGrid.add(completedRevenueCard);
        kpiGrid.add(averageFareCard);
        kpiGrid.add(topVehicleCard);
        kpiGrid.add(driverUtilCard);
        kpiGrid.add(pendingCancelledCard);

        body.add(kpiGrid, BorderLayout.NORTH);

        // 2. Tables Row
        JPanel tablesRow = new JPanel(new GridLayout(1, 2, 14, 0));
        tablesRow.setOpaque(false);

        statusReportModel = new DefaultTableModel(new String[]{"Ride Status", "Count", "Share (%)"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable statusTable = new JTable(statusReportModel);
        Theme.styleTable(statusTable);

        vehicleReportModel = new DefaultTableModel(new String[]{"Vehicle", "Base", "Per KM", "Rides", "Completed Revenue"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable vehicleTable = new JTable(vehicleReportModel);
        Theme.styleTable(vehicleTable);

        tablesRow.add(wrapTableCard("Ride Counts by Status", statusTable));
        tablesRow.add(wrapTableCard("Vehicle Category Performance", vehicleTable));

        // 3. Visual Revenue Chart Card
        Theme.RoundedPanel chartCard = new Theme.RoundedPanel(16);
        chartCard.setLayout(new BorderLayout(0, 8));
        chartCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        chartCard.setPreferredSize(new Dimension(0, 220));
        JLabel chartTitle = new JLabel("Completed Revenue by Vehicle Type (₹)");
        chartTitle.setFont(Theme.FONT_SECTION);
        chartTitle.setForeground(Theme.TEXT_PRIMARY);
        revenueChart = new RevenueChart();
        chartCard.add(chartTitle, BorderLayout.NORTH);
        chartCard.add(revenueChart, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(0, 14));
        lower.setOpaque(false);
        lower.add(tablesRow, BorderLayout.CENTER);
        lower.add(chartCard, BorderLayout.SOUTH);

        body.add(lower, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(scroll, BorderLayout.CENTER);
        refreshData();
    }

    private Theme.RoundedPanel wrapTableCard(String title, JTable table) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setPreferredSize(new Dimension(0, 230));

        JLabel lbl = new JLabel(title);
        lbl.setFont(Theme.FONT_SECTION);
        lbl.setForeground(Theme.TEXT_PRIMARY);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        card.add(lbl, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void refreshData() {
        int totalRides = rideService.getTotalRidesCount();
        int completed = rideService.getCountByStatus(RideStatus.COMPLETED);
        int cancelled = rideService.getCountByStatus(RideStatus.CANCELLED);
        int pending = rideService.getCountByStatus(RideStatus.PENDING);
        double revenue = rideService.getTotalCompletedRevenue();
        double avgFare = rideService.getAverageCompletedFare();
        VehicleType topVehicle = rideService.getMostFrequentVehicleType();

        int busy = driverService.countByStatus(DriverStatus.BUSY);
        int totalDrivers = driverService.getTotalDriverCount();
        double util = rideService.getDriverUtilizationPercentage();

        totalRidesCard.updateCard(String.valueOf(totalRides), completed + " completed, " + rideService.getActiveRidesCount() + " active");
        completedRevenueCard.updateCard(FareCalculator.formatINR(revenue), "From " + completed + " completed ride(s)");
        averageFareCard.updateCard(FareCalculator.formatINR(avgFare), "Completed ride average");
        topVehicleCard.updateCard(topVehicle != null ? topVehicle.getDisplayName() : "N/A", "Most booked category");
        driverUtilCard.updateCard(util + "%", busy + " of " + totalDrivers + " driver(s) currently busy");
        pendingCancelledCard.updateCard(pending + " / " + cancelled, "Pending Queue / Cancelled");

        // Status report table
        statusReportModel.setRowCount(0);
        for (RideStatus st : RideStatus.values()) {
            int c = rideService.getCountByStatus(st);
            double pct = totalRides == 0 ? 0.0 : (c * 100.0) / totalRides;
            statusReportModel.addRow(new Object[]{
                    st.getLabel(),
                    c,
                    String.format("%.1f%%", pct)
            });
        }

        // Vehicle report table
        Map<VehicleType, Integer> vCounts = rideService.getRideCountsByVehicleType();
        Map<VehicleType, Double> vRevenue = rideService.getCompletedRevenueByVehicleType();
        vehicleReportModel.setRowCount(0);
        for (VehicleType vt : VehicleType.values()) {
            vehicleReportModel.addRow(new Object[]{
                    vt.getDisplayName(),
                    FareCalculator.formatINR(vt.getBaseFare()),
                    FareCalculator.formatINR(vt.getRatePerKm()),
                    vCounts.getOrDefault(vt, 0),
                    FareCalculator.formatINR(vRevenue.getOrDefault(vt, 0.0))
            });
        }

        revenueChart.updateData(vRevenue);
    }

    private static class RevenueChart extends JPanel {
        private Map<VehicleType, Double> revenueMap;
        private final Color[] colors = {Theme.TEAL, Theme.PRIMARY, Theme.PURPLE, Theme.SUCCESS};

        RevenueChart() {
            setOpaque(false);
        }

        void updateData(Map<VehicleType, Double> map) {
            this.revenueMap = map;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (revenueMap == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            VehicleType[] types = VehicleType.values();
            double max = 1.0;
            for (VehicleType vt : types) {
                double val = revenueMap.getOrDefault(vt, 0.0);
                if (val > max) {
                    max = val;
                }
            }

            int w = getWidth();
            int h = getHeight();
            int padBottom = 28;
            int padTop = 26;
            int chartH = Math.max(40, h - padBottom - padTop);
            int slotW = Math.max(80, w / types.length);
            int barW = Math.min(72, slotW - 36);

            g2.setColor(Theme.BORDER);
            g2.drawLine(16, h - padBottom, w - 16, h - padBottom);

            for (int i = 0; i < types.length; i++) {
                VehicleType vt = types[i];
                double val = revenueMap.getOrDefault(vt, 0.0);
                int barH = (int) ((val / max) * chartH);
                int x = i * slotW + (slotW - barW) / 2;
                int y = (h - padBottom) - barH;

                g2.setColor(colors[i % colors.length]);
                g2.fillRoundRect(x, y, barW, Math.max(barH, 4), 10, 10);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(Theme.TEXT_PRIMARY);
                String valText = FareCalculator.formatINR(val);
                int vw = g2.getFontMetrics().stringWidth(valText);
                g2.drawString(valText, x + (barW - vw) / 2, y - 6);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(Theme.TEXT_SECONDARY);
                String lbl = vt.getDisplayName();
                int lw = g2.getFontMetrics().stringWidth(lbl);
                g2.drawString(lbl, x + (barW - lw) / 2, h - 10);
            }
            g2.dispose();
        }
    }
}
