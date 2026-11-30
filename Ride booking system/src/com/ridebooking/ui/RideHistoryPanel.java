package com.ridebooking.ui;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.RideService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * All Rides & Ride History Panel.
 * Displays rides from ArrayList<Ride>, supports search, status/vehicle filtering,
 * Comparator-based sorting, and lifecycle transitions (BOOKED -> IN_PROGRESS -> COMPLETED / CANCELLED).
 */
public class RideHistoryPanel extends JPanel {
    private final RideService rideService;
    private final Runnable onDataChanged;

    private final JTextField searchField;
    private final JComboBox<String> statusFilterCombo;
    private final JComboBox<String> vehicleFilterCombo;
    private final JComboBox<RideService.SortOption> sortCombo;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JLabel countLabel;

    public RideHistoryPanel(RideService rideService, Runnable onDataChanged) {
        this.rideService = rideService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        countLabel = new JLabel("0 rides");
        countLabel.setFont(Theme.FONT_BODY_BOLD);
        countLabel.setForeground(Theme.PRIMARY);

        add(Theme.createPageHeader(
                "All Rides & History",
                "Search, filter, sort with Comparator<Ride>, and manage ride status transitions",
                countLabel
        ), BorderLayout.NORTH);

        // Toolbar Card (Search, Filter, Sort)
        Theme.RoundedPanel toolbarCard = new Theme.RoundedPanel(16);
        toolbarCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbarCard.setBorder(new EmptyBorder(8, 14, 8, 14));

        searchField = Theme.createTextField();
        searchField.setPreferredSize(new Dimension(210, 34));

        statusFilterCombo = new JComboBox<>(new String[]{
                "All Rides",
                "Active (Booked + In Progress)",
                "BOOKED",
                "IN_PROGRESS",
                "COMPLETED",
                "CANCELLED",
                "PENDING"
        });
        Theme.styleComboBox(statusFilterCombo);
        statusFilterCombo.setPreferredSize(new Dimension(195, 34));

        vehicleFilterCombo = new JComboBox<>(new String[]{
                "All Vehicles", "BIKE", "MINI", "SEDAN", "SUV"
        });
        Theme.styleComboBox(vehicleFilterCombo);
        vehicleFilterCombo.setPreferredSize(new Dimension(130, 34));

        sortCombo = new JComboBox<>(RideService.SortOption.values());
        Theme.styleComboBox(sortCombo);
        sortCombo.setPreferredSize(new Dimension(180, 34));

        JButton clearFiltersBtn = Theme.createSecondaryButton("Reset Filters");
        clearFiltersBtn.addActionListener(e -> {
            searchField.setText("");
            statusFilterCombo.setSelectedIndex(0);
            vehicleFilterCombo.setSelectedIndex(0);
            sortCombo.setSelectedIndex(0);
            reloadTable();
        });

        toolbarCard.add(Theme.createFieldLabel("Search:"));
        toolbarCard.add(searchField);
        toolbarCard.add(Theme.createFieldLabel("Status:"));
        toolbarCard.add(statusFilterCombo);
        toolbarCard.add(Theme.createFieldLabel("Vehicle:"));
        toolbarCard.add(vehicleFilterCombo);
        toolbarCard.add(Theme.createFieldLabel("Sort:"));
        toolbarCard.add(sortCombo);
        toolbarCard.add(clearFiltersBtn);

        // Table Card
        Theme.RoundedPanel tableCard = new Theme.RoundedPanel(16);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        String[] cols = {"Ride ID", "Passenger", "Driver", "Pickup", "Destination", "Distance", "Vehicle", "Fare", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(8).setCellRenderer(new Theme.StatusBadgeRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(85);
        table.getColumnModel().getColumn(8).setPreferredWidth(115);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        // Action Bar
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actionBar.setOpaque(false);

        JButton startBtn = Theme.createPrimaryButton("Start Ride");
        JButton completeBtn = Theme.createSuccessButton("Complete Ride");
        JButton cancelBtn = Theme.createDangerButton("Cancel Ride");
        JButton detailsBtn = Theme.createSecondaryButton("View Details");

        startBtn.addActionListener(e -> handleStartRide());
        completeBtn.addActionListener(e -> handleCompleteRide());
        cancelBtn.addActionListener(e -> handleCancelRide());
        detailsBtn.addActionListener(e -> handleViewDetails());

        actionBar.add(startBtn);
        actionBar.add(completeBtn);
        actionBar.add(cancelBtn);
        actionBar.add(detailsBtn);

        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(actionBar, BorderLayout.SOUTH);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 14));
        centerWrap.setOpaque(false);
        centerWrap.add(toolbarCard, BorderLayout.NORTH);
        centerWrap.add(tableCard, BorderLayout.CENTER);

        add(centerWrap, BorderLayout.CENTER);

        // Listeners
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                reloadTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                reloadTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                reloadTable();
            }
        });
        statusFilterCombo.addActionListener(e -> reloadTable());
        vehicleFilterCombo.addActionListener(e -> reloadTable());
        sortCombo.addActionListener(e -> reloadTable());

        refreshData();
    }

    public void refreshData() {
        reloadTable();
    }

    private void reloadTable() {
        tableModel.setRowCount(0);
        String statusSel = (String) statusFilterCombo.getSelectedItem();
        RideStatus statusFilter = null;
        boolean activeOnly = false;
        if ("Active (Booked + In Progress)".equals(statusSel)) {
            activeOnly = true;
        } else if (statusSel != null && !"All Rides".equals(statusSel)) {
            statusFilter = RideStatus.valueOf(statusSel);
        }

        String vehicleSel = (String) vehicleFilterCombo.getSelectedItem();
        VehicleType vehicleFilter = null;
        if (vehicleSel != null && !"All Vehicles".equals(vehicleSel)) {
            vehicleFilter = VehicleType.valueOf(vehicleSel);
        }

        RideService.SortOption sortOption = (RideService.SortOption) sortCombo.getSelectedItem();
        List<Ride> rides = rideService.getFilteredAndSortedRides(searchField.getText(), statusFilter, vehicleFilter, sortOption);

        if (activeOnly) {
            List<Ride> active = new ArrayList<>();
            for (Ride r : rides) {
                if (r.getStatus() == RideStatus.BOOKED || r.getStatus() == RideStatus.IN_PROGRESS) {
                    active.add(r);
                }
            }
            rides = active;
        }

        for (Ride r : rides) {
            tableModel.addRow(new Object[]{
                    r.getRideId(),
                    r.getPassengerDisplayName(),
                    r.getDriverDisplayName(),
                    r.getPickupLocation(),
                    r.getDestination(),
                    String.format("%.1f km", r.getDistanceKm()),
                    r.getVehicleType().getDisplayName(),
                    FareCalculator.formatINR(r.getFare()),
                    r.getStatus()
            });
        }
        countLabel.setText("Showing " + rides.size() + " ride(s)");
    }

    private String getSelectedRideId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return tableModel.getValueAt(row, 0).toString();
    }

    private void handleStartRide() {
        String rideId = getSelectedRideId();
        if (rideId == null) {
            JOptionPane.showMessageDialog(this, "Please select a ride from the table first.", "No Ride Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Ride started = rideService.startRide(rideId);
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(
                    this,
                    "Ride " + started.getRideId() + " is now IN PROGRESS!",
                    "Ride Started",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Operation", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCompleteRide() {
        String rideId = getSelectedRideId();
        if (rideId == null) {
            JOptionPane.showMessageDialog(this, "Please select a ride from the table first.", "No Ride Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            RideService.RideTransitionResult res = rideService.completeRide(rideId);
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            StringBuilder msg = new StringBuilder();
            msg.append("Ride ").append(res.getUpdatedRide().getRideId()).append(" marked as COMPLETED.\n");
            msg.append("Revenue Recorded: ").append(FareCalculator.formatINR(res.getUpdatedRide().getFare()));
            if (res.getAutoAssignedPendingRide() != null) {
                Ride next = res.getAutoAssignedPendingRide();
                msg.append("\n\nFIFO Pending Queue Update:\nDriver ")
                        .append(next.getDriver().getName())
                        .append(" is now assigned to pending ride ")
                        .append(next.getRideId())
                        .append(" (").append(next.getPickupLocation()).append(" -> ").append(next.getDestination()).append(")!");
            }
            JOptionPane.showMessageDialog(this, msg.toString(), "Ride Completed", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Operation", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCancelRide() {
        String rideId = getSelectedRideId();
        if (rideId == null) {
            JOptionPane.showMessageDialog(this, "Please select a ride from the table first.", "No Ride Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to cancel ride " + rideId + "?",
                "Confirm Ride Cancellation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            RideService.RideTransitionResult res = rideService.cancelRide(rideId);
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            StringBuilder msg = new StringBuilder();
            msg.append("Ride ").append(res.getUpdatedRide().getRideId()).append(" has been CANCELLED.");
            if (res.getAutoAssignedPendingRide() != null) {
                Ride next = res.getAutoAssignedPendingRide();
                msg.append("\n\nFIFO Pending Queue Update:\nFreed driver ")
                        .append(next.getDriver().getName())
                        .append(" was automatically assigned to pending ride ")
                        .append(next.getRideId()).append("!");
            }
            JOptionPane.showMessageDialog(this, msg.toString(), "Ride Cancelled", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Cancel Ride", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleViewDetails() {
        String rideId = getSelectedRideId();
        if (rideId == null) {
            JOptionPane.showMessageDialog(this, "Select a ride row to view full details.", "No Ride Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<Ride> all = rideService.getFilteredAndSortedRides(rideId, null, null, RideService.SortOption.NEWEST_FIRST);
        for (Ride r : all) {
            if (r.getRideId().equals(rideId)) {
                String details = "Ride ID: " + r.getRideId() + (r.isDemoData() ? " [Demo Data]" : "") + "\n"
                        + "Status: " + r.getStatus().getLabel() + "\n"
                        + "Passenger: " + r.getPassengerDisplayName() + "\n"
                        + "Driver: " + r.getDriverDisplayName() + "\n"
                        + "Pickup: " + r.getPickupLocation() + "\n"
                        + "Destination: " + r.getDestination() + "\n"
                        + "Distance: " + String.format("%.1f km", r.getDistanceKm()) + "\n"
                        + "Vehicle Type: " + r.getVehicleType().getDisplayName() + "\n"
                        + "Fare: " + FareCalculator.formatINR(r.getFare()) + "\n"
                        + "Booked At: " + r.getFormattedBookingTime();
                JOptionPane.showMessageDialog(this, details, "Ride Details - " + rideId, JOptionPane.INFORMATION_MESSAGE);
                return;
            }
        }
    }
}
