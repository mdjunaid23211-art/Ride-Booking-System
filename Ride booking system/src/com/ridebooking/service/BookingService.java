package com.ridebooking.service;

import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Driver;
import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Passenger;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.store.DataStore;

/**
 * Business logic service for booking rides.
 * Coordinates Passenger lookup (HashMap), FareCalculator, Driver assignment,
 * unique Ride ID enforcement (HashSet), Ride storage (ArrayList),
 * and pending ride queuing (Queue<Ride> via LinkedList).
 */
public class BookingService {
    private final DataStore dataStore;
    private final FareCalculator fareCalculator;
    private final DriverService driverService;

    public BookingService(DataStore dataStore, FareCalculator fareCalculator, DriverService driverService) {
        this.dataStore = dataStore;
        this.fareCalculator = fareCalculator;
        this.driverService = driverService;
    }

    /**
     * Result object returning the newly created Ride and whether it was queued.
     */
    public static class BookingResult {
        private final Ride ride;
        private final boolean queued;
        private final int queuePosition;

        public BookingResult(Ride ride, boolean queued, int queuePosition) {
            this.ride = ride;
            this.queued = queued;
            this.queuePosition = queuePosition;
        }

        public Ride getRide() {
            return ride;
        }

        public boolean isQueued() {
            return queued;
        }

        public int getQueuePosition() {
            return queuePosition;
        }
    }

    /**
     * Validates inputs, calculates fare, assigns an available driver if present,
     * or places the ride into the FIFO pending Queue<Ride> when no driver is available.
     */
    public BookingResult bookRide(String passengerId, String pickupLocation, String destination,
                                  double distanceKm, VehicleType vehicleType) throws ValidationException {
        if (passengerId == null || passengerId.trim().isEmpty()) {
            throw new ValidationException("Please select a passenger.");
        }
        Passenger passenger = dataStore.getPassengers().get(passengerId);
        if (passenger == null) {
            throw new ValidationException("Selected passenger does not exist.");
        }

        String pickup = pickupLocation == null ? "" : pickupLocation.trim();
        String drop = destination == null ? "" : destination.trim();
        if (pickup.isEmpty()) {
            throw new ValidationException("Pickup location cannot be empty.");
        }
        if (drop.isEmpty()) {
            throw new ValidationException("Destination cannot be empty.");
        }
        if (pickup.equalsIgnoreCase(drop)) {
            throw new ValidationException("Pickup location and destination cannot be the same.");
        }
        if (Double.isNaN(distanceKm) || Double.isInfinite(distanceKm) || distanceKm <= 0) {
            throw new ValidationException("Distance must be greater than 0 km.");
        }
        if (distanceKm > 5000) {
            throw new ValidationException("Distance cannot exceed 5000 km for a single ride.");
        }
        if (vehicleType == null) {
            throw new ValidationException("Please select a vehicle type.");
        }

        double fare = fareCalculator.calculateFare(vehicleType, distanceKm);
        String rideId = dataStore.generateNextRideId();

        // Check HashSet explicitly before insertion to guarantee uniqueness
        if (!dataStore.getRideIds().add(rideId)) {
            throw new ValidationException("Duplicate Ride ID generated: " + rideId);
        }

        Driver assignedDriver = driverService.findAvailableDriver(vehicleType);
        Ride ride;
        boolean queued;
        int queuePosition = 0;

        if (assignedDriver != null) {
            assignedDriver.setStatus(DriverStatus.BUSY);
            ride = new Ride(rideId, passenger, assignedDriver, pickup, drop,
                    distanceKm, vehicleType, fare, RideStatus.BOOKED);
            dataStore.getRides().add(ride);
            queued = false;
        } else {
            ride = new Ride(rideId, passenger, null, pickup, drop,
                    distanceKm, vehicleType, fare, RideStatus.PENDING);
            dataStore.getRides().add(ride);
            dataStore.getPendingQueue().offer(ride);
            queued = true;
            queuePosition = dataStore.getPendingQueue().size();
        }

        dataStore.saveToFile();
        return new BookingResult(ride, queued, queuePosition);
    }
}
