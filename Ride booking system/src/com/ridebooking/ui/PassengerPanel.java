package com.ridebooking.ui;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Passenger;
import com.ridebooking.service.PassengerService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
 * Passenger Management panel backed by HashMap<String, Passenger>.
 * Supports auto ID generation, add, edit, safe deletion, and live search.
 */
public class PassengerPanel extends JPanel {
    private final PassengerService passengerService;
    private final Runnable onDataChanged;

    private final JTextField idField;
    private final JTextField nameField;
    private final JTextField phoneField;
    private final JTextField searchField;

    private final JButton addBtn;
    private final JButton updateBtn;
    private final JButton deleteBtn;

    private final DefaultTableModel tableModel;
    private final JTable table;

    public PassengerPanel(PassengerService passengerService, Runnable onDataChanged) {
        this.passengerService = passengerService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(Theme.createPageHeader(
                "Passenger Management",
                "Register, search, edit, and safely manage passengers stored in HashMap<String, Passenger>",
                null
        ), BorderLayout.NORTH);

        // Top Form Card
        Theme.RoundedPanel formCard = new Theme.RoundedPanel(16);
        formCard.setLayout(new BorderLayout(0, 10));
        formCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel formHeading = new JLabel("Passenger Details");
        formHeading.setFont(Theme.FONT_SECTION);
        formHeading.setForeground(Theme.TEXT_PRIMARY);
        formCard.add(formHeading, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        idField = Theme.createTextField();
        idField.setEditable(false);
        idField.setBackground(Theme.BG_INPUT);
        idField.setText("Auto-generated");

        nameField = Theme.createTextField();
        phoneField = Theme.createTextField();

        gbc.gridy = 0;
        gbc.gridx = 0;
        grid.add(Theme.createFieldLabel("Passenger ID"), gbc);
        gbc.gridx = 1;
        grid.add(Theme.createFieldLabel("Full Name"), gbc);
        gbc.gridx = 2;
        grid.add(Theme.createFieldLabel("Phone Number (10 digits)"), gbc);

        gbc.gridy = 1;
        gbc.gridx = 0;
        grid.add(idField, gbc);
        gbc.gridx = 1;
        grid.add(nameField, gbc);
        gbc.gridx = 2;
        grid.add(phoneField, gbc);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        btnBar.setOpaque(false);
        addBtn = Theme.createPrimaryButton("Add Passenger");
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

        // Bottom Table Card
        Theme.RoundedPanel tableCard = new Theme.RoundedPanel(16);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel searchRow = new JPanel(new BorderLayout(12, 0));
        searchRow.setOpaque(false);
        JLabel listTitle = new JLabel("Registered Passengers");
        listTitle.setFont(Theme.FONT_SECTION);
        listTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(Theme.createFieldLabel("Search (ID / Name / Phone):"));
        searchField = Theme.createTextField();
        searchField.setPreferredSize(new Dimension(240, 34));
        searchBox.add(searchField);

        searchRow.add(listTitle, BorderLayout.WEST);
        searchRow.add(searchBox, BorderLayout.EAST);

        String[] cols = {"Passenger ID", "Full Name", "Phone Number", "Registered At", "Rides", "Source"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);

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

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        tableCard.add(searchRow, BorderLayout.NORTH);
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
        List<Passenger> passengers = passengerService.searchPassengers(searchField.getText());
        for (Passenger p : passengers) {
            int rideCount = passengerService.getRideCountForPassenger(p.getPassengerId());
            tableModel.addRow(new Object[]{
                    p.getPassengerId(),
                    p.getFullName(),
                    p.getPhoneNumber(),
                    p.getFormattedRegisteredAt(),
                    rideCount,
                    p.isDemoData() ? "Demo Data" : "User Added"
            });
        }
    }

    private void populateFormFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        String id = tableModel.getValueAt(row, 0).toString();
        Passenger p = passengerService.getPassengerById(id);
        if (p != null) {
            idField.setText(p.getPassengerId());
            nameField.setText(p.getFullName());
            phoneField.setText(p.getPhoneNumber());
            addBtn.setEnabled(false);
            updateBtn.setEnabled(true);
            deleteBtn.setEnabled(true);
        }
    }

    private void handleAdd() {
        try {
            Passenger added = passengerService.addPassenger(nameField.getText(), phoneField.getText());
            clearForm();
            refreshData();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(
                    this,
                    "Passenger registered successfully!\nGenerated ID: " + added.getPassengerId(),
                    "Passenger Added",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdate() {
        String id = idField.getText().trim();
        if (id.isEmpty() || "Auto-generated".equals(id)) {
            JOptionPane.showMessageDialog(this, "Select a passenger row from the table first.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            passengerService.updatePassenger(id, nameField.getText(), phoneField.getText());
            clearForm();
            refreshData();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Passenger " + id + " updated successfully.", "Updated", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDelete() {
        String id = idField.getText().trim();
        if (id.isEmpty() || "Auto-generated".equals(id)) {
            JOptionPane.showMessageDialog(this, "Select a passenger row to delete.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete passenger " + nameField.getText() + " (" + id + ")?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            passengerService.deletePassenger(id);
            clearForm();
            refreshData();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Passenger deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | InvalidRideStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Delete Passenger", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        table.clearSelection();
        idField.setText("Auto-generated");
        nameField.setText("");
        phoneField.setText("");
        addBtn.setEnabled(true);
        updateBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
    }
}
