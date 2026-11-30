package com.ridebooking.ui;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Driver;
import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Ride;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.DriverService;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Driver Management panel backed by HashMap<String, Driver>.
 * Adding an AVAILABLE driver or marking a driver AVAILABLE triggers FIFO pending queue assignment.
 */
public class DriverPanel extends JPanel {
    private final DriverService driverService;
    private final RideService rideService;
    private final Runnable onDataChanged;

    private final JTextField idField;
    private final JTextField nameField;
    private final JTextField phoneField;
    private final JTextField vehicleNoField;
    private final JComboBox<VehicleType> vehicleTypeCombo;
    private final JTextField ratingField;
    private final JComboBox<DriverStatus> statusCombo;

    private final JTextField searchField;
    private final JComboBox<String> statusFilterCombo;

    private final JButton addBtn;
    private final JButton updateBtn;
    private final JButton deleteBtn;

    private final DefaultTableModel tableModel;
    private final JTable table;

    public DriverPanel(DriverService driverService, RideService rideService, Runnable onDataChanged) {
        this.driverService = driverService;
        this.rideService = rideService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(Theme.createPageHeader(
                "Driver Management",
                "Manage drivers, vehicle assignments, and availability status in HashMap<String, Driver>",
                null
        ), BorderLayout.NORTH);

        // Top Form Card
        Theme.RoundedPanel formCard = new Theme.RoundedPanel(16);
        formCard.setLayout(new BorderLayout(0, 10));
        formCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel formHeading = new JLabel("Driver Profile & Vehicle");
        formHeading.setFont(Theme.FONT_SECTION);
        formHeading.setForeground(Theme.TEXT_PRIMARY);
        formCard.add(formHeading, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        idField = Theme.createTextField();
        idField.setEditable(false);
        idField.setBackground(Theme.BG_INPUT);
        idField.setText("Auto-generated");

        nameField = Theme.createTextField();
        phoneField = Theme.createTextField();
        vehicleNoField = Theme.createTextField();

        vehicleTypeCombo = new JComboBox<>(VehicleType.values());
        Theme.styleComboBox(vehicleTypeCombo);

        ratingField = Theme.createTextField();
        ratingField.setText("4.5");

        statusCombo = new JComboBox<>(DriverStatus.values());
        Theme.styleComboBox(statusCombo);

        gbc.gridy = 0;
        gbc.gridx = 0;
        grid.add(Theme.createFieldLabel("Driver ID"), gbc);
        gbc.gridx = 1;
        grid.add(Theme.createFieldLabel("Driver Name"), gbc);
        gbc.gridx = 2;
        grid.add(Theme.createFieldLabel("Phone Number"), gbc);
        gbc.gridx = 3;
        grid.add(Theme.createFieldLabel("Vehicle Number"), gbc);

        gbc.gridy = 1;
        gbc.gridx = 0;
        grid.add(idField, gbc);
        gbc.gridx = 1;
        grid.add(nameField, gbc);
        gbc.gridx = 2;
        grid.add(phoneField, gbc);
        gbc.gridx = 3;
        grid.add(vehicleNoField, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        grid.add(Theme.createFieldLabel("Vehicle Type"), gbc);
        gbc.gridx = 1;
        grid.add(Theme.createFieldLabel("Rating (1.0 - 5.0)"), gbc);
        gbc.gridx = 2;
        grid.add(Theme.createFieldLabel("Availability Status"), gbc);

        gbc.gridy = 3;
        gbc.gridx = 0;
        grid.add(vehicleTypeCombo, gbc);
        gbc.gridx = 1;
        grid.add(ratingField, gbc);
        gbc.gridx = 2;
        grid.add(statusCombo, gbc);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        btnBar.setOpaque(false);
        addBtn = Theme.createPrimaryButton("Add Driver");
        updateBtn = Theme.createSuccessButton("Update Selected");
        deleteBtn = Theme.createDangerButton("Delete Selected");
        JButton clearBtn = Theme.createSecondaryButton("Clear");

        updateBtn.setEnabled(false);
        deleteBtn.setEnabled(false);

        addBtn.addActionListener(e -> handleAdd());
        updateBtn.addActionListener(e -> handleUpdate());
        deleteBtn.addActionListener(e -> handleDelete());
        clearBtn.addActionListener(e -> clearForm());

        btnBar.add(addBtn);
        btnBar.add(updateBtn);
        btnBar.add(deleteBtn);
        btnBar.add(clearBtn);

        formCard.add(grid, BorderLayout.CENTER);
        formCard.add(btnBar, BorderLayout.SOUTH);

        // Table Card
        Theme.RoundedPanel tableCard = new Theme.RoundedPanel(16);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel filterBar = new JPanel(new BorderLayout(12, 0));
        filterBar.setOpaque(false);

        JLabel listTitle = new JLabel("Driver Directory");
        listTitle.setFont(Theme.FONT_SECTION);
        listTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(Theme.createFieldLabel("Search:"));
        searchField = Theme.createTextField();
        searchField.setPreferredSize(new Dimension(210, 34));
        controls.add(searchField);

        controls.add(Theme.createFieldLabel("Status:"));
        statusFilterCombo = new JComboBox<>(new String[]{"All Statuses", "AVAILABLE", "BUSY", "OFFLINE"});
        Theme.styleComboBox(statusFilterCombo);
        statusFilterCombo.setPreferredSize(new Dimension(145, 34));
        controls.add(statusFilterCombo);

        filterBar.add(listTitle, BorderLayout.WEST);
        filterBar.add(controls, BorderLayout.EAST);

        String[] cols = {"Driver ID", "Name", "Phone", "Vehicle No", "Vehicle Type", "Rating", "Status", "Rides", "Source"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(6).setCellRenderer(new Theme.StatusBadgeRenderer());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelection();
            }
        });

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

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        tableCard.add(filterBar, BorderLayout.NORTH);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 14));
        centerWrap.setOpaque(false);
        centerWrap.add(formCard, BorderLayout.NORTH);
        centerWrap.add(tableCard, BorderLayout.CENTER);

        add(centerWrap, BorderLayout.CENTER);
        refreshData();
    }

    public void refreshData() {
        reloadTable();
    }

    private void reloadTable() {
        tableModel.setRowCount(0);
        String selectedFilter = (String) statusFilterCombo.getSelectedItem();
        DriverStatus filter = null;
        if (selectedFilter != null && !"All Statuses".equals(selectedFilter)) {
            filter = DriverStatus.valueOf(selectedFilter);
        }

        List<Driver> drivers = driverService.searchDrivers(searchField.getText(), filter);
        for (Driver d : drivers) {
            tableModel.addRow(new Object[]{
                    d.getDriverId(),
                    d.getName(),
                    d.getPhoneNumber(),
                    d.getVehicleNumber(),
                    d.getVehicleType().getDisplayName(),
                    String.format("%.1f ★", d.getRating()),
                    d.getStatus(),
                    driverService.getRideCountForDriver(d.getDriverId()),
                    d.isDemoData() ? "Demo Data" : "User Added"
            });
        }
    }

    private void populateFormFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        String id = tableModel.getValueAt(row, 0).toString();
        Driver d = driverService.getDriverById(id);
        if (d != null) {
            idField.setText(d.getDriverId());
            nameField.setText(d.getName());
            phoneField.setText(d.getPhoneNumber());
            vehicleNoField.setText(d.getVehicleNumber());
            vehicleTypeCombo.setSelectedItem(d.getVehicleType());
            ratingField.setText(String.valueOf(d.getRating()));
            statusCombo.setSelectedItem(d.getStatus());

            addBtn.setEnabled(false);
            updateBtn.setEnabled(true);
            deleteBtn.setEnabled(true);
        }
    }

    private double parseRating() throws ValidationException {
        try {
            String raw = ratingField.getText().trim();
            if (raw.isEmpty()) {
                throw new ValidationException("Driver rating cannot be empty.");
            }
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new ValidationException("Driver rating must be a numeric value between 1.0 and 5.0.");
        }
    }

    private void handleAdd() {
        try {
            double rating = parseRating();
            Driver added = driverService.addDriver(
                    nameField.getText(),
                    phoneField.getText(),
                    vehicleNoField.getText(),
                    (VehicleType) vehicleTypeCombo.getSelectedItem(),
                    rating,
                    (DriverStatus) statusCombo.getSelectedItem()
            );

            // If newly added driver is AVAILABLE, check FIFO pending queue automatically
            Ride assigned = rideService.tryAssignPendingRideToDriver(added);

            clearForm();
            refreshData();
            if (onDataChanged != null) {
                onDataChanged.run();
            }

            String msg = "Driver added successfully! ID: " + added.getDriverId();
            if (assigned != null) {
                msg += "\n\nPending Queue Match: Driver was automatically assigned to pending ride "
                        + assigned.getRideId() + " (" + assigned.getPickupLocation() + " -> " + assigned.getDestination() + ").";
            }
            JOptionPane.showMessageDialog(this, msg, "Driver Added", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdate() {
        String id = idField.getText().trim();
        if (id.isEmpty() || "Auto-generated".equals(id)) {
            JOptionPane.showMessageDialog(this, "Select a driver from the table first.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double rating = parseRating();
            Driver updated = driverService.updateDriver(
                    id,
                    nameField.getText(),
                    phoneField.getText(),
                    vehicleNoField.getText(),
                    (VehicleType) vehicleTypeCombo.getSelectedItem(),
                    rating,
                    (DriverStatus) statusCombo.getSelectedItem()
            );

            Ride assigned = null;
            if (updated.getStatus() == DriverStatus.AVAILABLE) {
                assigned = rideService.tryAssignPendingRideToDriver(updated);
            }

            clearForm();
            refreshData();
            if (onDataChanged != null) {
                onDataChanged.run();
            }

            String msg = "Driver " + id + " updated successfully.";
            if (assigned != null) {
                msg += "\n\nPending Queue Match: Driver was automatically assigned to pending ride "
                        + assigned.getRideId() + "!";
            }
            JOptionPane.showMessageDialog(this, msg, "Driver Updated", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Update Driver", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDelete() {
        String id = idField.getText().trim();
        if (id.isEmpty() || "Auto-generated".equals(id)) {
            JOptionPane.showMessageDialog(this, "Select a driver to delete.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete driver " + nameField.getText() + " (" + id + ")?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            driverService.deleteDriver(id);
            clearForm();
            refreshData();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Driver deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Delete Driver", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        table.clearSelection();
        idField.setText("Auto-generated");
        nameField.setText("");
        phoneField.setText("");
        vehicleNoField.setText("");
        vehicleTypeCombo.setSelectedIndex(0);
        ratingField.setText("4.5");
        statusCombo.setSelectedItem(DriverStatus.AVAILABLE);
        addBtn.setEnabled(true);
        updateBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
    }
}
