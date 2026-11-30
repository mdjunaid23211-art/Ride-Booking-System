package com.ridebooking.ui;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Ride;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.RideService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/**
 * Pending Rides Panel powered by Queue<Ride> (LinkedList) in FIFO order.
 * Allows inspecting queued rides, processing the queue when drivers become available,
 * or cancelling a pending request.
 */
public class PendingRidePanel extends JPanel {
    private final RideService rideService;
    private final DriverService driverService;
    private final Runnable onDataChanged;

    private final JLabel queueSummaryLabel;
    private final JPanel driverAvailabilityStrip;
    private final DefaultTableModel tableModel;
    private final JTable table;

    public PendingRidePanel(RideService rideService, DriverService driverService, Runnable onDataChanged) {
        this.rideService = rideService;
        this.driverService = driverService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        queueSummaryLabel = new JLabel("0 rides in queue");
        queueSummaryLabel.setFont(Theme.FONT_BODY_BOLD);
        queueSummaryLabel.setForeground(Theme.WARNING);

        add(Theme.createPageHeader(
                "Pending Ride Queue (FIFO)",
                "Rides waiting for an available driver are stored in Queue<Ride> implemented using LinkedList",
                queueSummaryLabel
        ), BorderLayout.NORTH);

        // Info & Availability Strip
        Theme.RoundedPanel infoCard = new Theme.RoundedPanel(16);
        infoCard.setLayout(new BorderLayout(0, 10));
        infoCard.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel fifoNote = new JLabel("FIFO Rule: When a driver completes/cancels a ride or becomes AVAILABLE, the oldest compatible ride in the queue is assigned automatically.");
        fifoNote.setFont(Theme.FONT_BODY);
        fifoNote.setForeground(Theme.TEXT_SECONDARY);

        driverAvailabilityStrip = new JPanel(new GridLayout(1, 4, 12, 0));
        driverAvailabilityStrip.setOpaque(false);

        infoCard.add(fifoNote, BorderLayout.NORTH);
        infoCard.add(driverAvailabilityStrip, BorderLayout.CENTER);

        // Queue Table Card
        Theme.RoundedPanel tableCard = new Theme.RoundedPanel(16);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        String[] cols = {"Queue Pos", "Ride ID", "Passenger", "Pickup", "Destination", "Distance", "Vehicle Type", "Est. Fare", "Requested At"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actionBar.setOpaque(false);

        JButton processBtn = Theme.createPrimaryButton("Process Queue (Assign Available Drivers)");
        JButton cancelBtn = Theme.createDangerButton("Cancel Selected Pending Ride");

        processBtn.addActionListener(e -> handleProcessQueue());
        cancelBtn.addActionListener(e -> handleCancelPending());

        actionBar.add(processBtn);
        actionBar.add(cancelBtn);

        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(actionBar, BorderLayout.SOUTH);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 14));
        centerWrap.setOpaque(false);
        centerWrap.add(infoCard, BorderLayout.NORTH);
        centerWrap.add(tableCard, BorderLayout.CENTER);

        add(centerWrap, BorderLayout.CENTER);
        refreshData();
    }

    public void refreshData() {
        // Update driver availability pills
        driverAvailabilityStrip.removeAll();
        for (VehicleType vt : VehicleType.values()) {
            int avail = driverService.countAvailableByVehicleType(vt);
            Theme.RoundedPanel pill = new Theme.RoundedPanel(10,
                    avail > 0 ? Theme.SUCCESS_SOFT : Theme.WARNING_SOFT, Theme.BORDER);
            pill.setLayout(new BorderLayout());
            pill.setBorder(new EmptyBorder(8, 12, 8, 12));
            JLabel lbl = new JLabel(vt.getDisplayName() + ": " + avail + " Available");
            lbl.setFont(Theme.FONT_BODY_BOLD);
            lbl.setForeground(avail > 0 ? Theme.SUCCESS : Theme.WARNING);
            pill.add(lbl, BorderLayout.CENTER);
            driverAvailabilityStrip.add(pill);
        }
        driverAvailabilityStrip.revalidate();
        driverAvailabilityStrip.repaint();

        // Reload FIFO queue table
        tableModel.setRowCount(0);
        List<Ride> pending = rideService.getPendingRidesInFifoOrder();
        int pos = 1;
        for (Ride r : pending) {
            tableModel.addRow(new Object[]{
                    "#" + (pos++),
                    r.getRideId(),
                    r.getPassengerDisplayName(),
                    r.getPickupLocation(),
                    r.getDestination(),
                    String.format("%.1f km", r.getDistanceKm()),
                    r.getVehicleType().getDisplayName(),
                    FareCalculator.formatINR(r.getFare()),
                    r.getFormattedBookingTime()
            });
        }
        queueSummaryLabel.setText(pending.size() + " ride(s) in queue");
    }

    private void handleProcessQueue() {
        List<Ride> assigned = rideService.processPendingQueue();
        if (onDataChanged != null) {
            onDataChanged.run();
        }
        if (assigned.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "No pending rides could be assigned right now because no compatible drivers are AVAILABLE.\n"
                            + "Complete an active ride or mark a driver AVAILABLE in Driver Management.",
                    "Queue Processed",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } else {
            StringBuilder sb = new StringBuilder("Assigned ").append(assigned.size()).append(" pending ride(s) in FIFO order:\n\n");
            for (Ride r : assigned) {
                sb.append("• ").append(r.getRideId()).append(" -> Driver: ").append(r.getDriver().getName())
                        .append(" (").append(r.getVehicleType().getDisplayName()).append(")\n");
            }
            JOptionPane.showMessageDialog(this, sb.toString(), "Pending Rides Assigned", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void handleCancelPending() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a pending ride row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String rideId = tableModel.getValueAt(row, 1).toString();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove pending ride " + rideId + " from the queue and mark it CANCELLED?",
                "Confirm Cancellation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            rideService.cancelRide(rideId);
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Pending ride " + rideId + " cancelled and removed from queue.", "Cancelled", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
