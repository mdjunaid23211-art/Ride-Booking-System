package com.ridebooking.ui;

import com.ridebooking.service.BookingService;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.PassengerService;
import com.ridebooking.service.RideService;
import com.ridebooking.store.DataStore;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main Application Frame containing the reusable sidebar navigation
 * and CardLayout panel switcher for all 8 sections.
 */
public class MainFrame extends JFrame {
    public static final String CARD_DASHBOARD = "Dashboard";
    public static final String CARD_BOOK_RIDE = "Book a Ride";
    public static final String CARD_PASSENGERS = "Passengers";
    public static final String CARD_DRIVERS = "Drivers";
    public static final String CARD_ALL_RIDES = "All Rides";
    public static final String CARD_PENDING_RIDES = "Pending Rides";
    public static final String CARD_REPORTS = "Reports";
    public static final String CARD_ABOUT = "About Project";

    private final DataStore dataStore;
    private final CardLayout cardLayout;
    private final JPanel contentPanel;

    private final DashboardPanel dashboardPanel;
    private final BookingPanel bookingPanel;
    private final PassengerPanel passengerPanel;
    private final DriverPanel driverPanel;
    private final RideHistoryPanel rideHistoryPanel;
    private final PendingRidePanel pendingRidePanel;
    private final ReportsPanel reportsPanel;
    private final AboutPanel aboutPanel;

    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private String activeCard = CARD_DASHBOARD;

    public MainFrame(DataStore dataStore,
                     FareCalculator fareCalculator,
                     PassengerService passengerService,
                     DriverService driverService,
                     BookingService bookingService,
                     RideService rideService) {
        this.dataStore = dataStore;

        setTitle("RideFlow — Ride Booking System (Java Collection Framework)");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1040, 680));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG_APP);

        // Save data cleanly when closing window
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dataStore.saveToFile();
                dispose();
                System.exit(0);
            }
        });

        // Build Panels
        Runnable refreshCallback = this::refreshAllViews;

        dashboardPanel = new DashboardPanel(dataStore, rideService, driverService, passengerService,
                refreshCallback, () -> navigateTo(CARD_ALL_RIDES));
        bookingPanel = new BookingPanel(bookingService, passengerService, driverService, fareCalculator, refreshCallback);
        passengerPanel = new PassengerPanel(passengerService, refreshCallback);
        driverPanel = new DriverPanel(driverService, rideService, refreshCallback);
        rideHistoryPanel = new RideHistoryPanel(rideService, refreshCallback);
        pendingRidePanel = new PendingRidePanel(rideService, driverService, refreshCallback);
        reportsPanel = new ReportsPanel(rideService, driverService);
        aboutPanel = new AboutPanel();

        // Sidebar
        add(buildSidebar(), BorderLayout.WEST);

        // CardLayout Content Area
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Theme.BG_APP);

        contentPanel.add(dashboardPanel, CARD_DASHBOARD);
        contentPanel.add(bookingPanel, CARD_BOOK_RIDE);
        contentPanel.add(passengerPanel, CARD_PASSENGERS);
        contentPanel.add(driverPanel, CARD_DRIVERS);
        contentPanel.add(rideHistoryPanel, CARD_ALL_RIDES);
        contentPanel.add(pendingRidePanel, CARD_PENDING_RIDES);
        contentPanel.add(reportsPanel, CARD_REPORTS);
        contentPanel.add(aboutPanel, CARD_ABOUT);

        add(contentPanel, BorderLayout.CENTER);
        navigateTo(CARD_DASHBOARD);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(Theme.BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        // Brand Header
        JPanel brand = new JPanel(new BorderLayout(0, 4));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(22, 20, 18, 20));

        JLabel appName = new JLabel("RideFlow");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 22));
        appName.setForeground(Theme.PRIMARY);

        JLabel tagline = new JLabel("Java Collections Edition");
        tagline.setFont(Theme.FONT_SMALL);
        tagline.setForeground(Theme.TEXT_SECONDARY);

        brand.add(appName, BorderLayout.NORTH);
        brand.add(tagline, BorderLayout.SOUTH);

        // Nav Menu Items
        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);
        menu.setBorder(new EmptyBorder(6, 12, 12, 12));

        addNavItem(menu, CARD_DASHBOARD, "dashboard");
        addNavItem(menu, CARD_BOOK_RIDE, "book");
        addNavItem(menu, CARD_PASSENGERS, "passengers");
        addNavItem(menu, CARD_DRIVERS, "drivers");
        addNavItem(menu, CARD_ALL_RIDES, "rides");
        addNavItem(menu, CARD_PENDING_RIDES, "pending");
        addNavItem(menu, CARD_REPORTS, "reports");
        menu.add(Box.createVerticalStrut(10));
        addNavItem(menu, CARD_ABOUT, "about");

        // Footer Info Card
        JPanel footerWrap = new JPanel(new BorderLayout());
        footerWrap.setOpaque(false);
        footerWrap.setBorder(new EmptyBorder(12, 14, 16, 14));

        Theme.RoundedPanel footerCard = new Theme.RoundedPanel(12, Theme.BG_INPUT, Theme.BORDER);
        footerCard.setLayout(new BorderLayout(0, 3));
        footerCard.setBorder(new EmptyBorder(10, 12, 10, 12));
        JLabel fTitle = new JLabel("Local In-Memory Store");
        fTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        fTitle.setForeground(Theme.TEXT_PRIMARY);
        JLabel fSub = new JLabel("Auto-saved to local file");
        fSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        fSub.setForeground(Theme.TEXT_SECONDARY);
        footerCard.add(fTitle, BorderLayout.NORTH);
        footerCard.add(fSub, BorderLayout.SOUTH);
        footerWrap.add(footerCard, BorderLayout.CENTER);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(menu, BorderLayout.CENTER);
        sidebar.add(footerWrap, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavItem(JPanel menu, String title, String iconKind) {
        NavButton btn = new NavButton(title, iconKind);
        btn.addActionListener(e -> navigateTo(title));
        navButtons.put(title, btn);
        menu.add(btn);
        menu.add(Box.createVerticalStrut(4));
    }

    public void navigateTo(String cardName) {
        this.activeCard = cardName;
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(cardName));
        }
        refreshAllViews();
        cardLayout.show(contentPanel, cardName);
    }

    /**
     * Refreshes all panels so statistics, dropdowns, tables, and pending queue stay in sync.
     */
    public void refreshAllViews() {
        dashboardPanel.refreshData();
        bookingPanel.refreshData();
        passengerPanel.refreshData();
        driverPanel.refreshData();
        rideHistoryPanel.refreshData();
        pendingRidePanel.refreshData();
        reportsPanel.refreshData();
    }

    /**
     * Custom styled sidebar navigation button with active state indicator.
     */
    private static class NavButton extends JButton {
        private final String iconKind;
        private boolean active;

        NavButton(String text, String iconKind) {
            super(text);
            this.iconKind = iconKind;
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(12);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 14, 10, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(215, 42));
            setActive(false);
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? Theme.PRIMARY : Theme.TEXT_SECONDARY);
            setIcon(Theme.createNavIcon(iconKind, active ? Theme.PRIMARY : Theme.TEXT_SECONDARY));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(Theme.PRIMARY_SOFT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(Theme.PRIMARY);
                g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4);
            } else if (getModel().isRollover()) {
                g2.setColor(Theme.BG_INPUT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
