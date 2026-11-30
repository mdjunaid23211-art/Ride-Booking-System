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
import java.util.List;

/**
 * Automated verification test suite covering all functional requirements:
 * Fare calculation, Passenger/Driver CRUD & validation, Booking, FIFO Pending Queue,
 * Ride lifecycle transitions, Comparator sorting/filtering, and Swing frame construction.
 */
public class AppVerificationTest {

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("FAILED: " + msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("FAILED: " + msg + " | Expected=" + expected + ", Actual=" + actual);
        }
    }

    public static void main(String[] args) throws Exception {
        // Use isolated in-memory DataStore with demo data (without overwriting user file first)
        DataStore store = new DataStore();
        store.loadDemoData();

        FareCalculator fareCalc = new FareCalculator();
        PassengerService passengerService = new PassengerService(store);
        DriverService driverService = new DriverService(store);
        BookingService bookingService = new BookingService(store, fareCalc, driverService);
        RideService rideService = new RideService(store, driverService);

        // 1. Verify Demo Data consistency
        assertEquals(6, passengerService.getTotalPassengerCount(), "Demo passengers count");
        assertEquals(10, driverService.getTotalDriverCount(), "Demo drivers count");
        assertEquals(9, rideService.getTotalRidesCount(), "Demo rides count");
        assertEquals(1, rideService.getPendingRidesInFifoOrder().size(), "Demo pending ride in FIFO queue");

        // 2. Test FareCalculator exact formula
        assertEquals(100.0, fareCalc.calculateFare(VehicleType.BIKE, 10), "BIKE 10km fare");
        assertEquals(160.0, fareCalc.calculateFare(VehicleType.MINI, 10), "MINI 10km fare");
        assertEquals(210.0, fareCalc.calculateFare(VehicleType.SEDAN, 10), "SEDAN 10km fare");
        assertEquals(300.0, fareCalc.calculateFare(VehicleType.SUV, 10), "SUV 10km fare");

        // 3. Test Passenger validation & duplicate phone prevention & safe deletion
        boolean threwDuplicatePhone = false;
        try {
            passengerService.addPassenger("Test Duplicate", "9876543210");
        } catch (ValidationException e) {
            threwDuplicatePhone = true;
        }
        assertTrue(threwDuplicatePhone, "Duplicate passenger phone should throw ValidationException");

        Passenger newPass = passengerService.addPassenger("Meera Joshi", "9000011111");
        assertTrue(newPass.getPassengerId().startsWith("PASS-"), "Generated passenger ID");

        boolean blockedDeleteWithRides = false;
        try {
            passengerService.deletePassenger("PASS-1001");
        } catch (InvalidRideStateException e) {
            blockedDeleteWithRides = true;
        }
        assertTrue(blockedDeleteWithRides, "Deleting passenger with existing rides should be blocked");

        // Safe delete of passenger without rides
        passengerService.deletePassenger(newPass.getPassengerId());

        // 4. Test Ride Booking validation errors
        boolean threwSameLocation = false;
        try {
            bookingService.bookRide("PASS-1001", "Baner", "baner", 5.0, VehicleType.BIKE);
        } catch (ValidationException e) {
            threwSameLocation = true;
        }
        assertTrue(threwSameLocation, "Same pickup and destination must fail");

        boolean threwBadDist = false;
        try {
            bookingService.bookRide("PASS-1001", "Baner", "Wakad", -2.0, VehicleType.BIKE);
        } catch (ValidationException e) {
            threwBadDist = true;
        }
        assertTrue(threwBadDist, "Non-positive distance must fail");

        // 5. Test Successful Ride Booking & Driver assignment (SEDAN has available drivers)
        BookingService.BookingResult sedanBooking = bookingService.bookRide(
                "PASS-1001", "Pashan", "Viman Nagar", 15.0, VehicleType.SEDAN);
        assertTrue(!sedanBooking.isQueued(), "SEDAN ride should assign available driver");
        assertEquals(RideStatus.BOOKED, sedanBooking.getRide().getStatus(), "Booked ride status");
        assertEquals(DriverStatus.BUSY, sedanBooking.getRide().getDriver().getStatus(), "Assigned driver becomes BUSY");
        assertEquals(285.0, sedanBooking.getRide().getFare(), "SEDAN 15km fare = 60 + 225");

        // 6. Test Ride lifecycle transitions & invalid transition guards
        Ride bookedRide = sedanBooking.getRide();
        boolean blockedCompleteBeforeStart = false;
        try {
            rideService.completeRide(bookedRide.getRideId());
        } catch (InvalidRideStateException e) {
            blockedCompleteBeforeStart = true;
        }
        assertTrue(blockedCompleteBeforeStart, "Cannot complete a BOOKED ride before starting");

        rideService.startRide(bookedRide.getRideId());
        assertEquals(RideStatus.IN_PROGRESS, bookedRide.getStatus(), "Started ride is IN_PROGRESS");

        RideService.RideTransitionResult completedRes = rideService.completeRide(bookedRide.getRideId());
        assertEquals(RideStatus.COMPLETED, completedRes.getUpdatedRide().getStatus(), "Completed ride status");
        assertEquals(DriverStatus.AVAILABLE, bookedRide.getDriver().getStatus(), "Driver freed to AVAILABLE after completion");

        // Cannot start a COMPLETED ride
        boolean blockedStartCompleted = false;
        try {
            rideService.startRide(bookedRide.getRideId());
        } catch (InvalidRideStateException e) {
            blockedStartCompleted = true;
        }
        assertTrue(blockedStartCompleted, "Cannot start COMPLETED ride");

        // 7. Test FIFO Pending Queue when all SUV drivers are BUSY
        // Demo has 1 pending SUV ride (RIDE-5009). Book another SUV ride -> goes to queue position #2.
        BookingService.BookingResult queuedSuv2 = bookingService.bookRide(
                "PASS-1002", "Kothrud", "Airport", 20.0, VehicleType.SUV);
        assertTrue(queuedSuv2.isQueued(), "SUV ride should queue when all SUV drivers busy");
        assertEquals(2, queuedSuv2.getQueuePosition(), "Second SUV pending ride is at position #2");

        // Complete the active IN_PROGRESS SUV ride (RIDE-5005) -> Driver DRV-109 freed -> FIFO assigns RIDE-5009 first!
        RideService.RideTransitionResult suvComplete = rideService.completeRide("RIDE-5005");
        assertTrue(suvComplete.getAutoAssignedPendingRide() != null, "Pending SUV ride should be auto-assigned");
        assertEquals("RIDE-5009", suvComplete.getAutoAssignedPendingRide().getRideId(), "Oldest FIFO SUV ride RIDE-5009 assigned first");
        assertEquals(RideStatus.BOOKED, suvComplete.getAutoAssignedPendingRide().getStatus(), "Assigned pending ride becomes BOOKED");
        assertEquals(1, rideService.getPendingRidesInFifoOrder().size(), "1 SUV ride remains in pending queue");

        // Cancel the remaining BOOKED SUV ride (RIDE-5008) -> frees DRV-110 -> FIFO assigns queuedSuv2!
        RideService.RideTransitionResult cancelRes = rideService.cancelRide("RIDE-5008");
        assertEquals(RideStatus.CANCELLED, cancelRes.getUpdatedRide().getStatus(), "Cancelled ride status");
        assertTrue(cancelRes.getAutoAssignedPendingRide() != null, "Cancelling BOOKED ride frees driver for pending queue");
        assertEquals(queuedSuv2.getRide().getRideId(), cancelRes.getAutoAssignedPendingRide().getRideId(), "Remaining pending ride assigned");
        assertEquals(0, rideService.getPendingRidesInFifoOrder().size(), "Pending queue is now empty");

        // 8. Test Filtering & Comparator Sorting
        List<Ride> byFareDesc = rideService.getFilteredAndSortedRides("", null, null, RideService.SortOption.FARE_HIGH_TO_LOW);
        assertTrue(byFareDesc.size() >= 2 && byFareDesc.get(0).getFare() >= byFareDesc.get(1).getFare(),
                "Comparator FARE_HIGH_TO_LOW works");

        List<Ride> byDistAsc = rideService.getFilteredAndSortedRides("", null, null, RideService.SortOption.DISTANCE_LOW_TO_HIGH);
        assertTrue(byDistAsc.size() >= 2 && byDistAsc.get(0).getDistanceKm() <= byDistAsc.get(1).getDistanceKm(),
                "Comparator DISTANCE_LOW_TO_HIGH works");

        List<Ride> onlyBikes = rideService.getFilteredAndSortedRides("", null, VehicleType.BIKE, RideService.SortOption.NEWEST_FIRST);
        for (Ride r : onlyBikes) {
            assertEquals(VehicleType.BIKE, r.getVehicleType(), "VehicleType filter works");
        }

        // 9. Test Driver CRUD & Auto Queue on new AVAILABLE driver
        Driver extraDriver = driverService.addDriver("Vikash Verma", "9555512345", "MH-12-ZZ-9999",
                VehicleType.MINI, 4.9, DriverStatus.AVAILABLE);
        assertTrue(extraDriver.getDriverId().startsWith("DRV-"), "Generated Driver ID");

        // 10. Test MainFrame UI construction & navigation on EDT without throwing exceptions
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(store, fareCalc, passengerService, driverService, bookingService, rideService);
            frame.navigateTo(MainFrame.CARD_DASHBOARD);
            frame.navigateTo(MainFrame.CARD_BOOK_RIDE);
            frame.navigateTo(MainFrame.CARD_PASSENGERS);
            frame.navigateTo(MainFrame.CARD_DRIVERS);
            frame.navigateTo(MainFrame.CARD_ALL_RIDES);
            frame.navigateTo(MainFrame.CARD_PENDING_RIDES);
            frame.navigateTo(MainFrame.CARD_REPORTS);
            frame.navigateTo(MainFrame.CARD_ABOUT);
            frame.dispose();
        });

        System.out.println("ALL VERIFICATION TESTS PASSED SUCCESSFULLY!");
    }
}
