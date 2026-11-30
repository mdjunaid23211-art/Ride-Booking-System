package com.ridebooking.ui;

import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Passenger;
import com.ridebooking.model.Ride;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.BookingService;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.PassengerService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Interactive Ride Booking Panel with live dynamic FareCalculator preview,
 * full validation, automatic Driver assignment, and Queue<Ride> fallback.
 */
public class BookingPanel extends JPanel {
    private final BookingService bookingService;
    private final PassengerService passengerService;
    private final DriverService driverService;
    private final FareCalculator fareCalculator;
    private final Runnable onDataChanged;

    private final JComboBox<Passenger> passengerCombo;
    private final JTextField pickupField;
    private final JTextField destinationField;
    private final JTextField distanceField;
    private final JComboBox<VehicleType> vehicleCombo;

    private final JLabel fareValueLabel;
    private final JLabel fareBreakdownLabel;
    private final JLabel availabilityHintLabel;
    private final JPanel fleetAvailabilityPanel;
    private final JTextArea bookingReceiptArea;

    public BookingPanel(BookingService bookingService, PassengerService passengerService,
                        DriverService driverService, FareCalculator fareCalculator,
                        Runnable onDataChanged) {
        this.bookingService = bookingService;
        this.passengerService = passengerService;
        this.driverService = driverService;
        this.fareCalculator = fareCalculator;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(Theme.createPageHeader(
                "Book a New Ride",
                "Select passenger, enter trip details, preview live fare, and dispatch an available driver",
                null
        ), BorderLayout.NORTH);

        JPanel contentGrid = new JPanel(new GridLayout(1, 2, 18, 0));
        contentGrid.setOpaque(false);

        // LEFT CARD: Booking Form
        Theme.RoundedPanel formCard = new Theme.RoundedPanel(16);
        formCard.setLayout(new BorderLayout(0, 14));
        formCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel formTitle = new JLabel("Trip Details");
        formTitle.setFont(Theme.FONT_SECTION);
        formTitle.setForeground(Theme.TEXT_PRIMARY);
        formCard.add(formTitle, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        fieldsPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        passengerCombo = new JComboBox<>();
        Theme.styleComboBox(passengerCombo);

        pickupField = Theme.createTextField();
        destinationField = Theme.createTextField();
        distanceField = Theme.createTextField();
        distanceField.setText("10");

        vehicleCombo = new JComboBox<>(VehicleType.values());
        Theme.styleComboBox(vehicleCombo);

        int row = 0;
        addFormRow(fieldsPanel, gbc, row++, "Select Passenger", passengerCombo);
        addFormRow(fieldsPanel, gbc, row++, "Pickup Location", pickupField);
        addFormRow(fieldsPanel, gbc, row++, "Destination", destinationField);
        addFormRow(fieldsPanel, gbc, row++, "Distance (km)", distanceField);
        addFormRow(fieldsPanel, gbc, row++, "Vehicle Type", vehicleCombo);

        // Live Fare Preview Box
        Theme.RoundedPanel fareBox = new Theme.RoundedPanel(12, Theme.PRIMARY_SOFT, new Color(191, 219, 254));
        fareBox.setLayout(new BorderLayout(8, 4));
        fareBox.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel fareTitle = new JLabel("Estimated Fare");
        fareTitle.setFont(Theme.FONT_CARD_LABEL);
        fareTitle.setForeground(Theme.PRIMARY);

        fareValueLabel = new JLabel("₹0.00");
        fareValueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        fareValueLabel.setForeground(Theme.TEXT_PRIMARY);

        fareBreakdownLabel = new JLabel("Enter distance to calculate fare");
        fareBreakdownLabel.setFont(Theme.FONT_SMALL);
        fareBreakdownLabel.setForeground(Theme.TEXT_SECONDARY);

        availabilityHintLabel = new JLabel(" ");
        availabilityHintLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JPanel fareBottom = new JPanel(new GridLayout(2, 1, 0, 4));
        fareBottom.setOpaque(false);
        fareBottom.add(fareBreakdownLabel);
        fareBottom.add(availabilityHintLabel);

        fareBox.add(fareTitle, BorderLayout.NORTH);
        fareBox.add(fareValueLabel, BorderLayout.CENTER);
        fareBox.add(fareBottom, BorderLayout.SOUTH);

        gbc.gridy = row * 2;
        gbc.insets = new Insets(12, 0, 8, 0);
        fieldsPanel.add(fareBox, gbc);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnRow.setOpaque(false);
        JButton bookBtn = Theme.createPrimaryButton("Confirm & Book Ride");
        JButton clearBtn = Theme.createSecondaryButton("Clear Form");
        bookBtn.addActionListener(e -> handleBookRide());
        clearBtn.addActionListener(e -> clearForm());
        btnRow.add(bookBtn);
        btnRow.add(clearBtn);

        formCard.add(fieldsPanel, BorderLayout.CENTER);
        formCard.add(btnRow, BorderLayout.SOUTH);

        // RIGHT CARD: Fare Tariff, Driver Availability & Confirmation Receipt
        JPanel rightCol = new JPanel(new BorderLayout(0, 14));
        rightCol.setOpaque(false);

        Theme.RoundedPanel tariffCard = new Theme.RoundedPanel(16);
        tariffCard.setLayout(new BorderLayout(0, 12));
        tariffCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel tariffTitle = new JLabel("Fare Rates & Live Driver Availability");
        tariffTitle.setFont(Theme.FONT_SECTION);
        tariffTitle.setForeground(Theme.TEXT_PRIMARY);
        tariffCard.add(tariffTitle, BorderLayout.NORTH);

        fleetAvailabilityPanel = new JPanel(new GridLayout(4, 1, 0, 10));
        fleetAvailabilityPanel.setOpaque(false);
        tariffCard.add(fleetAvailabilityPanel, BorderLayout.CENTER);

        Theme.RoundedPanel receiptCard = new Theme.RoundedPanel(16);
        receiptCard.setLayout(new BorderLayout(0, 10));
        receiptCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel receiptTitle = new JLabel("Latest Booking Confirmation");
        receiptTitle.setFont(Theme.FONT_SECTION);
        receiptTitle.setForeground(Theme.TEXT_PRIMARY);

        bookingReceiptArea = new JTextArea(8, 25);
        bookingReceiptArea.setEditable(false);
        bookingReceiptArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        bookingReceiptArea.setForeground(Theme.TEXT_PRIMARY);
        bookingReceiptArea.setBackground(Theme.BG_INPUT);
        bookingReceiptArea.setLineWrap(true);
        bookingReceiptArea.setWrapStyleWord(true);
        bookingReceiptArea.setBorder(new EmptyBorder(12, 12, 12, 12));
        bookingReceiptArea.setText("Fill in the ride details on the left and click 'Confirm & Book Ride'.\n\n"
                + "• If an AVAILABLE driver for the chosen vehicle type exists, the ride is confirmed immediately (BOOKED).\n"
                + "• If all matching drivers are BUSY/OFFLINE, the ride is placed in the FIFO Pending Queue (PENDING).");

        JScrollPane receiptScroll = new JScrollPane(bookingReceiptArea);
        receiptScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        receiptCard.add(receiptTitle, BorderLayout.NORTH);
        receiptCard.add(receiptScroll, BorderLayout.CENTER);

        rightCol.add(tariffCard, BorderLayout.NORTH);
        rightCol.add(receiptCard, BorderLayout.CENTER);

        contentGrid.add(formCard);
        contentGrid.add(rightCol);

        add(contentGrid, BorderLayout.CENTER);

        // Listeners for automatic dynamic fare calculation
        distanceField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateFarePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateFarePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateFarePreview();
            }
        });
        vehicleCombo.addActionListener(e -> updateFarePreview());

        refreshData();
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, java.awt.Component comp) {
        gbc.gridy = row * 2;
        gbc.insets = new Insets(6, 0, 3, 0);
        panel.add(Theme.createFieldLabel(labelText), gbc);

        gbc.gridy = row * 2 + 1;
        gbc.insets = new Insets(0, 0, 8, 0);
        panel.add(comp, gbc);
    }

    public void refreshData() {
        Passenger selected = (Passenger) passengerCombo.getSelectedItem();
        String selectedId = selected != null ? selected.getPassengerId() : null;

        passengerCombo.removeAllItems();
        List<Passenger> passengers = passengerService.getAllPassengers();
        for (Passenger p : passengers) {
            passengerCombo.addItem(p);
            if (selectedId != null && p.getPassengerId().equals(selectedId)) {
                passengerCombo.setSelectedItem(p);
            }
        }

        rebuildFleetAvailabilityPanel();
        updateFarePreview();
    }

    private void rebuildFleetAvailabilityPanel() {
        fleetAvailabilityPanel.removeAll();
        for (VehicleType vt : VehicleType.values()) {
            int available = driverService.countAvailableByVehicleType(vt);
            Theme.RoundedPanel row = new Theme.RoundedPanel(10, Theme.BG_INPUT, Theme.BORDER);
            row.setLayout(new BorderLayout(8, 0));
            row.setBorder(new EmptyBorder(10, 14, 10, 14));

            JLabel nameLbl = new JLabel(vt.getDisplayName() + "  •  Base "
                    + FareCalculator.formatINR(vt.getBaseFare()) + " + "
                    + FareCalculator.formatINR(vt.getRatePerKm()) + "/km");
            nameLbl.setFont(Theme.FONT_BODY_BOLD);
            nameLbl.setForeground(Theme.TEXT_PRIMARY);

            JLabel availLbl = new JLabel(available > 0 ? available + " Available" : "0 Available (Will Queue)");
            availLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
            availLbl.setForeground(available > 0 ? Theme.SUCCESS : Theme.WARNING);

            row.add(nameLbl, BorderLayout.CENTER);
            row.add(availLbl, BorderLayout.EAST);
            fleetAvailabilityPanel.add(row);
        }
        fleetAvailabilityPanel.revalidate();
        fleetAvailabilityPanel.repaint();
    }

    private void updateFarePreview() {
        VehicleType selectedType = (VehicleType) vehicleCombo.getSelectedItem();
        String rawDist = distanceField.getText().trim();

        if (selectedType != null) {
            int avail = driverService.countAvailableByVehicleType(selectedType);
            if (avail > 0) {
                availabilityHintLabel.setText(avail + " " + selectedType.getDisplayName() + " driver(s) currently available.");
                availabilityHintLabel.setForeground(Theme.SUCCESS);
            } else {
                availabilityHintLabel.setText("No " + selectedType.getDisplayName() + " drivers available — ride will enter FIFO Queue.");
                availabilityHintLabel.setForeground(Theme.WARNING);
            }
        }

        if (rawDist.isEmpty()) {
            fareValueLabel.setText("₹0.00");
            fareBreakdownLabel.setText("Enter distance to calculate fare");
            return;
        }
        try {
            double dist = Double.parseDouble(rawDist);
            double fare = fareCalculator.calculateFare(selectedType, dist);
            fareValueLabel.setText(FareCalculator.formatINR(fare));
            fareBreakdownLabel.setText(fareCalculator.getFareBreakdown(selectedType, dist));
        } catch (NumberFormatException | ValidationException ex) {
            fareValueLabel.setText("Invalid");
            fareBreakdownLabel.setText("Enter a positive numeric distance (e.g., 10 or 12.5)");
        }
    }

    private void handleBookRide() {
        Passenger passenger = (Passenger) passengerCombo.getSelectedItem();
        if (passenger == null) {
            JOptionPane.showMessageDialog(this, "Please register/select a passenger first.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        double dist;
        try {
            String raw = distanceField.getText().trim();
            if (raw.isEmpty()) {
                throw new ValidationException("Distance cannot be empty.");
            }
            dist = Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Distance must be a valid number (e.g., 8.5).", "Invalid Distance", JOptionPane.ERROR_MESSAGE);
            return;
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        VehicleType vt = (VehicleType) vehicleCombo.getSelectedItem();

        try {
            BookingService.BookingResult result = bookingService.bookRide(
                    passenger.getPassengerId(),
                    pickupField.getText(),
                    destinationField.getText(),
                    dist,
                    vt
            );

            Ride ride = result.getRide();
            StringBuilder summary = new StringBuilder();
            summary.append("Ride ID: ").append(ride.getRideId()).append("\n");
            summary.append("Passenger: ").append(ride.getPassengerDisplayName()).append("\n");
            summary.append("Route: ").append(ride.getPickupLocation()).append(" -> ").append(ride.getDestination()).append("\n");
            summary.append("Vehicle: ").append(ride.getVehicleType().getDisplayName()).append("\n");
            summary.append("Distance: ").append(String.format("%.1f km", ride.getDistanceKm())).append("\n");
            summary.append("Total Fare: ").append(FareCalculator.formatINR(ride.getFare())).append("\n");
            summary.append("Status: ").append(ride.getStatus().getLabel()).append("\n");

            if (result.isQueued()) {
                summary.append("Driver: Waiting in Pending Queue (Position #").append(result.getQueuePosition()).append(")");
                bookingReceiptArea.setText(summary.toString());
                JOptionPane.showMessageDialog(
                        this,
                        "No " + vt.getDisplayName() + " driver is available right now.\n"
                                + "Ride " + ride.getRideId() + " has been placed in the Pending Queue at position #"
                                + result.getQueuePosition() + ".",
                        "Ride Added to Pending Queue",
                        JOptionPane.WARNING_MESSAGE
                );
            } else {
                summary.append("Assigned Driver: ").append(ride.getDriver().getName())
                        .append(" (").append(ride.getDriver().getVehicleNumber()).append(")");
                bookingReceiptArea.setText(summary.toString());
                JOptionPane.showMessageDialog(
                        this,
                        "Ride " + ride.getRideId() + " confirmed!\n"
                                + "Driver: " + ride.getDriver().getName() + " (" + ride.getDriver().getVehicleNumber() + ")\n"
                                + "Fare: " + FareCalculator.formatINR(ride.getFare()),
                        "Booking Confirmed",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }

            pickupField.setText("");
            destinationField.setText("");
            if (onDataChanged != null) {
                onDataChanged.run();
            }
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Booking Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        pickupField.setText("");
        destinationField.setText("");
        distanceField.setText("10");
        vehicleCombo.setSelectedIndex(0);
        updateFarePreview();
    }
}
