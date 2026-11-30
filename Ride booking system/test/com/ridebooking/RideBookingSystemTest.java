package com.ridebooking;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Driver;
import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Passenger;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.service.BookingService;
import com.ridebooking.service.DriverService;
import com.ridebooking.service.FareCalculator;
import com.ridebooking.service.PassengerService;
import com.ridebooking.service.RideService;
import com.ridebooking.store.DataStore;
import com.ridebooking.ui.MainFrame;

import javax.swing.SwingUtilities;
import java.io.File;
import java.util.List;

/**
 * Comprehensive automated test suite verifying all core business logic,
 * collections, validation, FIFO pending queue, sorting, persistence, and Swing UI initialization.
 */
public class RideBookingSystemTest {

    public static void main(String[] args) throws Exception {
        // Backup existing data file if any so tests stay clean
        File dataFile = new File("data" + File.separator + "ride_booking_data.ser");
        File backupFile = new File("data" + File.separator + "ride_booking_data.ser.bak");
        boolean hadDataFile = dataFile.exists();
        if (hadDataFile) {
            dataFile.renameTo(backupFile);
        }

        try {
            runAllTests();
            System.out.println("ALL TESTS PASSED SUCCESSFULLY!");
        } finally {
            // Restore workspace data file state
            if (dataFile.exists()) {
                dataFile.delete();
            }
            if (hadDataFile && backupFile.exists()) {
                backupFile.renameTo(dataFile);
            } else {
                File dataDir = new File("data");
                if (dataDir.exists() && dataDir.list() != null && dataDir.list().length == 0) {
                    dataDir.delete();
                }
            }
        }
    }

    private static void runAllTests() throws Exception {
        DataStore store = new DataStore();
        store.loadDemoData();

        FareCalculator fareCalc = new FareCalculator();
        PassengerService passengerService = new PassengerService(store);
        DriverService driverService = new DriverService(store);
        BookingService bookingService = new BookingService(store, fareCalc, driverService);
        RideService rideService = new RideService(store, driverService);

        // 1. Verify Demo Data & Initial Dashboard Metrics
        assertEquals(6, passengerService.getTotalPassengerCount(), "Initial demo passengers");
        assertEquals(10, driverService.getTotalDriverCount(), "Initial demo drivers");
        assertEquals(9, rideService.getTotalRidesCount(), "Initial demo rides");
        assertEquals(1, store.getPendingQueue().size(), "Initial demo pending queue");
        assertEquals(5, driverService.countByStatus(DriverStatus.AVAILABLE), "Initial available drivers");
        assertEquals(4, driverService.countByStatus(DriverStatus.BUSY), "Initial busy drivers");
        assertEquals(1, driverService.countByStatus(DriverStatus.OFFLINE), "Initial offline drivers");

        // 2. Fare Calculator tests
        assertApprox(100.0, fareCalc.calculateFare(VehicleType.BIKE, 10.0), "Bike 10km fare");
        assertApprox(160.0, fareCalc.calculateFare(VehicleType.MINI, 10.0), "Mini 10km fare");
        assertApprox(210.0, fareCalc.calculateFare(VehicleType.SEDAN, 10.0), "Sedan 10km fare");
        assertApprox(300.0, fareCalc.calculateFare(VehicleType.SUV, 10.0), "SUV 10km fare");

        // 3. Passenger validation, duplicate phone, add, edit, safe delete
        expectThrows(ValidationException.class, () -> passengerService.addPassenger("", "9998887776"), "Empty passenger name");
        expectThrows(ValidationException.class, () -> passengerService.addPassenger("Test User", "12345"), "Invalid phone");
        expectThrows(ValidationException.class, () -> passengerService.addPassenger("Dup Phone", "9876543210"), "Duplicate phone");
        // Safe delete blocked for PASS-1001 who has demo rides
        expectThrows(InvalidRideStateException.class, () -> passengerService.deletePassenger("PASS-1001"), "Block unsafe passenger delete");

        Passenger newPass = passengerService.addPassenger("Kavya Mehta", "9000011111");
        assertTrue(newPass.getPassengerId().startsWith("PASS-"), "Generated passenger ID");
        passengerService.updatePassenger(newPass.getPassengerId(), "Kavya Sharma", "9000011112");
        assertEquals("Kavya Sharma", passengerService.getPassengerById(newPass.getPassengerId()).getFullName(), "Updated passenger name");
        assertEquals(1, passengerService.searchPassengers("9000011112").size(), "Search passenger by phone");

        // 4. Booking validation errors
        expectThrows(ValidationException.class, () -> bookingService.bookRide(newPass.getPassengerId(), "A", "A", 5, VehicleType.MINI), "Same pickup and destination");
        expectThrows(ValidationException.class, () -> bookingService.bookRide(newPass.getPassengerId(), "A", "B", 0, VehicleType.MINI), "Zero distance");
        expectThrows(ValidationException.class, () -> bookingService.bookRide("PASS-9999", "A", "B", 5, VehicleType.MINI), "Missing passenger");

        // 5. Book a ride when SEDAN driver is available -> BOOKED & driver becomes BUSY
        BookingService.BookingResult sedanBooking = bookingService.bookRide(
                newPass.getPassengerId(), "MG Road", "Airport", 10.0, VehicleType.SEDAN);
        assertFalse(sedanBooking.isQueued(), "Sedan booking should assign driver immediately");
        assertEquals(RideStatus.BOOKED, sedanBooking.getRide().getStatus(), "Booked status");
        assertApprox(210.0, sedanBooking.getRide().getFare(), "Sedan booking fare");
        assertEquals(DriverStatus.BUSY, sedanBooking.getRide().getDriver().getStatus(), "Assigned driver becomes BUSY");
        assertTrue(store.getRideIds().contains(sedanBooking.getRide().getRideId()), "HashSet tracks ride ID");

        // 6. Pending Ride Queue (FIFO): Both SUV drivers are BUSY, book 2 more SUV rides and verify FIFO order
        BookingService.BookingResult suvPending2 = bookingService.bookRide(
                newPass.getPassengerId(), "Baner", "Station", 12.0, VehicleType.SUV);
        assertTrue(suvPending2.isQueued(), "SUV ride should go to pending queue");
        assertEquals(RideStatus.PENDING, suvPending2.getRide().getStatus(), "Pending status");
        assertEquals(2, store.getPendingQueue().size(), "Pending queue now has 2 SUV rides (RIDE-5009 then suvPending2)");

        // 7. Invalid ride transitions
        // Cannot complete a BOOKED ride directly
        expectThrows(InvalidRideStateException.class, () -> rideService.completeRide(sedanBooking.getRide().getRideId()), "Cannot complete unstarted ride");
        // Cannot start a PENDING ride
        expectThrows(InvalidRideStateException.class, () -> rideService.startRide(suvPending2.getRide().getRideId()), "Cannot start pending ride");

        // 8. Start and Complete RIDE-5005 (IN_PROGRESS SUV ride with DRV-109) -> DRV-109 must auto-assign oldest pending SUV ride (RIDE-5009)!
        RideService.RideTransitionResult completeRes = rideService.completeRide("RIDE-5005");
        assertEquals(RideStatus.COMPLETED, completeRes.getUpdatedRide().getStatus(), "Completed RIDE-5005");
        assertTrue(completeRes.getAutoAssignedPendingRide() != null, "Oldest pending SUV ride should auto-assign");
        assertEquals("RIDE-5009", completeRes.getAutoAssignedPendingRide().getRideId(), "FIFO order picked RIDE-5009 first");
        assertEquals(RideStatus.BOOKED, completeRes.getAutoAssignedPendingRide().getStatus(), "RIDE-5009 is now BOOKED");
        assertEquals(1, store.getPendingQueue().size(), "Queue now has 1 remaining ride");

        // 9. Start then Complete the newly booked sedan ride
        rideService.startRide(sedanBooking.getRide().getRideId());
        assertEquals(RideStatus.IN_PROGRESS, sedanBooking.getRide().getStatus(), "Sedan ride IN_PROGRESS");
        // Cannot cancel an IN_PROGRESS ride
        expectThrows(InvalidRideStateException.class, () -> rideService.cancelRide(sedanBooking.getRide().getRideId()), "Cannot cancel in-progress ride");
        rideService.completeRide(sedanBooking.getRide().getRideId());
        assertEquals(RideStatus.COMPLETED, sedanBooking.getRide().getStatus(), "Sedan ride COMPLETED");
        assertEquals(DriverStatus.AVAILABLE, sedanBooking.getRide().getDriver().getStatus(), "Driver returned to AVAILABLE");

        // 10. Cancel BOOKED SUV ride RIDE-5008 -> frees DRV-110 -> auto-assigns suvPending2 from Queue!
        RideService.RideTransitionResult cancelRes = rideService.cancelRide("RIDE-5008");
        assertEquals(RideStatus.CANCELLED, cancelRes.getUpdatedRide().getStatus(), "Cancelled RIDE-5008");
        assertTrue(cancelRes.getAutoAssignedPendingRide() != null, "Freed SUV driver picks up suvPending2");
        assertEquals(suvPending2.getRide().getRideId(), cancelRes.getAutoAssignedPendingRide().getRideId(), "FIFO picked suvPending2");
        assertEquals(0, store.getPendingQueue().size(), "Pending queue now empty");

        // 11. Comparator sorting & filtering tests
        List<Ride> byFareAsc = rideService.getFilteredAndSortedRides("", null, null, RideService.SortOption.FARE_LOW_TO_HIGH);
        for (int i = 1; i < byFareAsc.size(); i++) {
            assertTrue(byFareAsc.get(i - 1).getFare() <= byFareAsc.get(i).getFare(), "Sorted by fare ASC");
        }
        List<Ride> byDistDesc = rideService.getFilteredAndSortedRides("", null, null, RideService.SortOption.DISTANCE_HIGH_TO_LOW);
        for (int i = 1; i < byDistDesc.size(); i++) {
            assertTrue(byDistDesc.get(i - 1).getDistanceKm() >= byDistDesc.get(i).getDistanceKm(), "Sorted by distance DESC");
        }
        List<Ride> filteredCompletedSedan = rideService.getFilteredAndSortedRides("", RideStatus.COMPLETED, VehicleType.SEDAN, RideService.SortOption.NEWEST_FIRST);
        assertTrue(filteredCompletedSedan.size() >= 2, "Filtered completed sedans");

        // 12. Driver add/edit/delete validation
        Driver addedDriver = driverService.addDriver("Sagar More", "9333344444", "MH-12-ZZ-9090", VehicleType.MINI, 4.8, DriverStatus.AVAILABLE);
        assertTrue(addedDriver.getDriverId().startsWith("DRV-"), "Driver ID generated");
        driverService.deleteDriver(addedDriver.getDriverId());
        assertTrue(driverService.getDriverById(addedDriver.getDriverId()) == null, "Unused driver deleted safely");
        // Cannot delete driver with ride history
        expectThrows(InvalidRideStateException.class, () -> driverService.deleteDriver("DRV-101"), "Cannot delete driver with ride history");

        // 13. Persistence save & reload test
        store.saveToFile();
        DataStore reloaded = DataStore.loadOrCreateDefault();
        assertEquals(store.getRides().size(), reloaded.getRides().size(), "Persisted rides count matches");
        assertEquals(store.getPassengers().size(), reloaded.getPassengers().size(), "Persisted passengers count matches");

        // 14. Swing GUI instantiation & navigation smoke test on EDT
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(store, fareCalc, passengerService, driverService, bookingService, rideService);
            frame.navigateTo(MainFrame.CARD_BOOK_RIDE);
            frame.navigateTo(MainFrame.CARD_PASSENGERS);
            frame.navigateTo(MainFrame.CARD_DRIVERS);
            frame.navigateTo(MainFrame.CARD_ALL_RIDES);
            frame.navigateTo(MainFrame.CARD_PENDING_RIDES);
            frame.navigateTo(MainFrame.CARD_REPORTS);
            frame.navigateTo(MainFrame.CARD_ABOUT);
            frame.navigateTo(MainFrame.CARD_DASHBOARD);
            frame.dispose();
        });
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }

    private static void assertFalse(boolean condition, String msg) {
        if (condition) {
            throw new AssertionError("Assertion failed (expected false): " + msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + " -> expected: " + expected + ", actual: " + actual);
        }
    }

    private static void assertApprox(double expected, double actual, String msg) {
        if (Math.abs(expected - actual) > 0.01) {
            throw new AssertionError(msg + " -> expected: " + expected + ", actual: " + actual);
        }
    }

    @FunctionalInterface
    interface ThrowingAction {
        void run() throws Exception;
    }

    private static void expectThrows(Class<? extends Throwable> expectedType, ThrowingAction action, String msg) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return;
            }
            throw new AssertionError(msg + " -> expected " + expectedType.getSimpleName() + " but got " + t.getClass().getSimpleName(), t);
        }
        throw new AssertionError(msg + " -> expected " + expectedType.getSimpleName() + " but no exception was thrown");
    }
}
