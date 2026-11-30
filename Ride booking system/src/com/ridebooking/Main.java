package com.ridebooking;

import com.ridebooking.service.BookingService;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.PassengerService;
import com.ridebooking.service.RideService;
import com.ridebooking.store.DataStore;
import com.ridebooking.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;

/**
 * Application entry point for the Ride Booking System Using Java Collection Framework.
 * Launches the Swing GUI safely on the Event Dispatch Thread (EDT).
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            configureLookAndFeel();

            // 1. Initialize in-memory Java Collections DataStore (loads saved file or demo data)
            DataStore dataStore = DataStore.loadOrCreateDefault();

            // 2. Initialize Business Services
            FareCalculator fareCalculator = new FareCalculator();
            PassengerService passengerService = new PassengerService(dataStore);
            DriverService driverService = new DriverService(dataStore);
            BookingService bookingService = new BookingService(dataStore, fareCalculator, driverService);
            RideService rideService = new RideService(dataStore, driverService);

            // 3. Launch Main Application Frame
            MainFrame frame = new MainFrame(
                    dataStore,
                    fareCalculator,
                    passengerService,
                    driverService,
                    bookingService,
                    rideService
            );
            frame.setVisible(true);
        });
    }

    private static void configureLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing Look & Feel if system L&F is unavailable
        }
        Font defaultFont = new Font("Segoe UI", Font.PLAIN, 13);
        UIManager.put("OptionPane.messageFont", defaultFont);
        UIManager.put("OptionPane.buttonFont", new Font("Segoe UI", Font.BOLD, 12));
    }
}
