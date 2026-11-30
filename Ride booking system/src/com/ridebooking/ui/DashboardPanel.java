package com.ridebooking.ui;

import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.PassengerService;
import com.ridebooking.service.RideService;
import com.ridebooking.store.DataStore;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Map;

/**
 * Dashboard view displaying 8 live KPI cards, Java2D bar charts, and recent rides table.
 */
public class DashboardPanel extends JPanel {
    private final DataStore dataStore;
    private final RideService rideService;
    private final DriverService driverService;
    private final PassengerService passengerService;
    private final Runnable onDataReset;
    private final Runnable onNavigateToAllRides;

    private final Theme.StatCard totalRidesCard;
    private final Theme.StatCard completedRidesCard;
    private final Theme.StatCard cancelledRidesCard;
    private final Theme.StatCard pendingRidesCard;
    private final Theme.StatCard availableDriversCard;
    private final Theme.StatCard busyDriversCard;
    private final Theme.StatCard totalPassengersCard;
    private final Theme.StatCard totalRevenueCard;

    private final StatusBarChart statusChart;
    private final VehicleBarChart vehicleChart;
    private final DefaultTableModel recentRidesModel;

    public DashboardPanel(DataStore dataStore, RideService rideService,
                          DriverService driverService, PassengerService passengerService,
                          Runnable onDataReset, Runnable onNavigateToAllRides) {
        this.dataStore = dataStore;
        this.rideService = rideService;
        this.driverService = driverService;
        this.passengerService = passengerService;
        this.onDataReset = onDataReset;
        this.onNavigateToAllRides = onNavigateToAllRides;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        // Top Header with Demo Badge + Reset/Refresh Controls
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JButton refreshBtn = Theme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());

        JButton resetDemoBtn = Theme.createSecondaryButton("Reset Demo Data");
        resetDemoBtn.addActionListener(e -> handleResetDemoData());

        actions.add(refreshBtn);
        actions.add(resetDemoBtn);

        add(Theme.createPageHeader(
                "Operations Dashboard",
                "Live ride statistics, fleet availability, and recent bookings (includes preloaded demo data)",
                actions
        ), BorderLayout.NORTH);

        // Main Scrollable Content
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);

        // 1. 8 KPI Cards (2 rows x 4 columns)
        JPanel cardsGrid = new JPanel(new GridLayout(2, 4, 14, 14));
        cardsGrid.setOpaque(false);

        totalRidesCard = new Theme.StatCard("Total Rides", "0", "All recorded trips", Theme.PRIMARY, Theme.PRIMARY_SOFT);
        completedRidesCard = new Theme.StatCard("Completed Rides", "0", "Finished trips", Theme.SUCCESS, Theme.SUCCESS_SOFT);
        cancelledRidesCard = new Theme.StatCard("Cancelled Rides", "0", "Cancelled bookings", Theme.DANGER, Theme.DANGER_SOFT);
        pendingRidesCard = new Theme.StatCard("Pending Rides", "0", "Waiting in FIFO Queue", Theme.WARNING, Theme.WARNING_SOFT);

        availableDriversCard = new Theme.StatCard("Available Drivers", "0", "Ready for dispatch", Theme.SUCCESS, Theme.SUCCESS_SOFT);
        busyDriversCard = new Theme.StatCard("Busy Drivers", "0", "On active rides", Theme.PURPLE, Theme.PURPLE_SOFT);
        totalPassengersCard = new Theme.StatCard("Total Passengers", "0", "Registered riders", Theme.TEAL, Theme.TEAL_SOFT);
        totalRevenueCard = new Theme.StatCard("Total Revenue", "₹0.00", "From completed rides", Theme.PRIMARY, Theme.PRIMARY_SOFT);

        cardsGrid.add(totalRidesCard);
        cardsGrid.add(completedRidesCard);
        cardsGrid.add(cancelledRidesCard);
        cardsGrid.add(pendingRidesCard);
        cardsGrid.add(availableDriversCard);
        cardsGrid.add(busyDriversCard);
        cardsGrid.add(totalPassengersCard);
        cardsGrid.add(totalRevenueCard);

        body.add(cardsGrid, BorderLayout.NORTH);

        // 2. Charts Row
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 14, 14));
        chartsRow.setOpaque(false);
        chartsRow.setPreferredSize(new Dimension(0, 230));

        statusChart = new StatusBarChart();
        vehicleChart = new VehicleBarChart();

        chartsRow.add(wrapChartCard("Ride Status Breakdown", statusChart));
        chartsRow.add(wrapChartCard("Rides by Vehicle Category", vehicleChart));

        // 3. Recent Rides Table Card
        Theme.RoundedPanel recentCard = new Theme.RoundedPanel(16);
        recentCard.setLayout(new BorderLayout(0, 10));
        recentCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel recentHeader = new JPanel(new BorderLayout());
        recentHeader.setOpaque(false);
        JLabel recentTitle = new JLabel("Recent Rides");
        recentTitle.setFont(Theme.FONT_SECTION);
        recentTitle.setForeground(Theme.TEXT_PRIMARY);

        JButton viewAllBtn = Theme.createSecondaryButton("Manage All Rides");
        viewAllBtn.addActionListener(e -> {
            if (onNavigateToAllRides != null) {
                onNavigateToAllRides.run();
            }
        });

        recentHeader.add(recentTitle, BorderLayout.WEST);
        recentHeader.add(viewAllBtn, BorderLayout.EAST);

        String[] cols = {"Ride ID", "Passenger", "Driver", "Route", "Distance", "Vehicle", "Fare", "Status"};
        recentRidesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable recentTable = new JTable(recentRidesModel);
        Theme.styleTable(recentTable);
        recentTable.getColumnModel().getColumn(7).setCellRenderer(new Theme.StatusBadgeRenderer());
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(85);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(210);
        recentTable.getColumnModel().getColumn(7).setPreferredWidth(115);

        JScrollPane tableScroll = new JScrollPane(recentTable);
        tableScroll.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.BORDER));
        tableScroll.setPreferredSize(new Dimension(0, 210));

        recentCard.add(recentHeader, BorderLayout.NORTH);
        recentCard.add(tableScroll, BorderLayout.CENTER);

        JPanel lowerPanel = new JPanel(new BorderLayout(0, 14));
        lowerPanel.setOpaque(false);
        lowerPanel.add(chartsRow, BorderLayout.NORTH);
        lowerPanel.add(recentCard, BorderLayout.CENTER);

        body.add(lowerPanel, BorderLayout.CENTER);

        JScrollPane mainScroll = new JScrollPane(body);
        mainScroll.setBorder(null);
        mainScroll.setOpaque(false);
        mainScroll.getViewport().setOpaque(false);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);

        add(mainScroll, BorderLayout.CENTER);
        refreshData();
    }

    private Theme.RoundedPanel wrapChartCard(String title, JPanel chart) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_SECTION);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private void handleResetDemoData() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Reset all passengers, drivers, and rides back to the initial Demo Data?",
                "Confirm Demo Reset",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            dataStore.resetDemoData();
            if (onDataReset != null) {
                onDataReset.run();
            }
            JOptionPane.showMessageDialog(this, "Demo data has been restored.", "Reset Complete", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * Recomputes all statistics, charts, and recent rides from live collections.
     */
    public void refreshData() {
        int total = rideService.getTotalRidesCount();
        int completed = rideService.getCountByStatus(RideStatus.COMPLETED);
        int cancelled = rideService.getCountByStatus(RideStatus.CANCELLED);
        int pending = rideService.getCountByStatus(RideStatus.PENDING);
        int active = rideService.getActiveRidesCount();

        int availDrivers = driverService.countByStatus(DriverStatus.AVAILABLE);
        int busyDrivers = driverService.countByStatus(DriverStatus.BUSY);
        int offlineDrivers = driverService.countByStatus(DriverStatus.OFFLINE);
        int totalPassengers = passengerService.getTotalPassengerCount();
        double revenue = rideService.getTotalCompletedRevenue();

        totalRidesCard.updateCard(String.valueOf(total), active + " active ride(s)");
        completedRidesCard.updateCard(String.valueOf(completed), "Completed trips");
        cancelledRidesCard.updateCard(String.valueOf(cancelled), "Cancelled trips");
        pendingRidesCard.updateCard(String.valueOf(pending), "In FIFO pending queue");

        availableDriversCard.updateCard(String.valueOf(availDrivers), offlineDrivers + " driver(s) offline");
        busyDriversCard.updateCard(String.valueOf(busyDrivers), "Utilization: " + rideService.getDriverUtilizationPercentage() + "%");
        totalPassengersCard.updateCard(String.valueOf(totalPassengers), "Stored in HashMap");
        totalRevenueCard.updateCard(FareCalculator.formatINR(revenue), "Avg: " + FareCalculator.formatINR(rideService.getAverageCompletedFare()));

        statusChart.updateCounts(
                rideService.getCountByStatus(RideStatus.BOOKED),
                rideService.getCountByStatus(RideStatus.IN_PROGRESS),
                completed,
                cancelled,
                pending
        );
        vehicleChart.updateCounts(rideService.getRideCountsByVehicleType());

        recentRidesModel.setRowCount(0);
        List<Ride> recent = rideService.getRecentRides(8);
        for (Ride r : recent) {
            String tag = r.isDemoData() ? " [Demo]" : "";
            recentRidesModel.addRow(new Object[]{
                    r.getRideId() + tag,
                    r.getPassenger() != null ? r.getPassenger().getFullName() : "-",
                    r.getDriver() != null ? r.getDriver().getName() : "Waiting in Queue",
                    r.getPickupLocation() + " -> " + r.getDestination(),
                    String.format("%.1f km", r.getDistanceKm()),
                    r.getVehicleType().getDisplayName(),
                    FareCalculator.formatINR(r.getFare()),
                    r.getStatus()
            });
        }
    }

    /**
     * Custom Java2D vertical bar chart for Ride Status Breakdown (no external libraries).
     */
    private static class StatusBarChart extends JPanel {
        private final int[] counts = new int[5];
        private final String[] labels = {"Booked", "Active", "Done", "Cancelled", "Pending"};
        private final Color[] colors = {Theme.PRIMARY, Theme.PURPLE, Theme.SUCCESS, Theme.DANGER, Theme.WARNING};

        StatusBarChart() {
            setOpaque(false);
        }

        void updateCounts(int booked, int inProgress, int completed, int cancelled, int pending) {
            counts[0] = booked;
            counts[1] = inProgress;
            counts[2] = completed;
            counts[3] = cancelled;
            counts[4] = pending;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int max = 1;
            for (int c : counts) {
                if (c > max) {
                    max = c;
                }
            }

            int padBottom = 28;
            int padTop = 24;
            int chartH = Math.max(40, h - padBottom - padTop);
            int slotW = Math.max(40, w / counts.length);
            int barW = Math.min(42, slotW - 18);

            g2.setColor(Theme.BORDER);
            g2.drawLine(10, h - padBottom, w - 10, h - padBottom);

            for (int i = 0; i < counts.length; i++) {
                int barH = (int) ((counts[i] / (double) max) * chartH);
                int x = i * slotW + (slotW - barW) / 2;
                int y = (h - padBottom) - barH;

                g2.setColor(colors[i]);
                g2.fillRoundRect(x, y, barW, Math.max(barH, 3), 8, 8);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(Theme.TEXT_PRIMARY);
                String valStr = String.valueOf(counts[i]);
                int valW = g2.getFontMetrics().stringWidth(valStr);
                g2.drawString(valStr, x + (barW - valW) / 2, y - 6);

                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                g2.setColor(Theme.TEXT_SECONDARY);
                int lblW = g2.getFontMetrics().stringWidth(labels[i]);
                g2.drawString(labels[i], x + (barW - lblW) / 2, h - 10);
            }
            g2.dispose();
        }
    }

    /**
     * Custom Java2D horizontal bar chart for Rides by VehicleType.
     */
    private static class VehicleBarChart extends JPanel {
        private Map<VehicleType, Integer> counts;
        private final Color[] palette = {Theme.TEAL, Theme.PRIMARY, Theme.PURPLE, Theme.WARNING};

        VehicleBarChart() {
            setOpaque(false);
        }

        void updateCounts(Map<VehicleType, Integer> counts) {
            this.counts = counts;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (counts == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            VehicleType[] types = VehicleType.values();
            int max = 1;
            for (VehicleType vt : types) {
                int val = counts.getOrDefault(vt, 0);
                if (val > max) {
                    max = val;
                }
            }

            int w = getWidth();
            int h = getHeight();
            int rowH = Math.max(28, (h - 16) / types.length);
            int labelW = 70;
            int rightPad = 45;
            int trackW = Math.max(60, w - labelW - rightPad);

            for (int i = 0; i < types.length; i++) {
                VehicleType vt = types[i];
                int val = counts.getOrDefault(vt, 0);
                int y = 10 + i * rowH;

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.drawString(vt.getDisplayName(), 6, y + 18);

                g2.setColor(Theme.BG_TABLE_HEADER);
                g2.fillRoundRect(labelW, y + 5, trackW, 18, 10, 10);

                int fillW = (int) ((val / (double) max) * trackW);
                if (val > 0) {
                    g2.setColor(palette[i % palette.length]);
                    g2.fillRoundRect(labelW, y + 5, Math.max(fillW, 12), 18, 10, 10);
                }

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(val + " ride" + (val == 1 ? "" : "s"), labelW + trackW + 8, y + 18);
            }
            g2.dispose();
        }
    }
}
