package com.ridebooking.service;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Driver;
import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.store.DataStore;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business logic service for Ride lifecycle management, FIFO Pending Queue processing,
 * Comparator-based sorting, filtering, and analytics/reporting.
 */
public class RideService {
    private final DataStore dataStore;
    private final DriverService driverService;

    /**
     * Sort modes implemented via Java Comparator<Ride>.
     */
    public enum SortOption {
        NEWEST_FIRST("Newest Ride First"),
        FARE_HIGH_TO_LOW("Fare: High to Low"),
        FARE_LOW_TO_HIGH("Fare: Low to High"),
        DISTANCE_HIGH_TO_LOW("Distance: High to Low"),
        DISTANCE_LOW_TO_HIGH("Distance: Low to High");

        private final String label;

        SortOption(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // Reusable Comparators demonstrating Comparator usage
    public static final Comparator<Ride> BY_NEWEST =
            (r1, r2) -> r2.getBookingTime().compareTo(r1.getBookingTime());
    public static final Comparator<Ride> BY_FARE_ASC =
            Comparator.comparingDouble(Ride::getFare);
    public static final Comparator<Ride> BY_FARE_DESC =
            Comparator.comparingDouble(Ride::getFare).reversed();
    public static final Comparator<Ride> BY_DISTANCE_ASC =
            Comparator.comparingDouble(Ride::getDistanceKm);
    public static final Comparator<Ride> BY_DISTANCE_DESC =
            Comparator.comparingDouble(Ride::getDistanceKm).reversed();

    /**
     * Outcome returned when a ride changes status or frees a driver.
     */
    public static class RideTransitionResult {
        private final Ride updatedRide;
        private final Ride autoAssignedPendingRide;

        public RideTransitionResult(Ride updatedRide, Ride autoAssignedPendingRide) {
            this.updatedRide = updatedRide;
            this.autoAssignedPendingRide = autoAssignedPendingRide;
        }

        public Ride getUpdatedRide() {
            return updatedRide;
        }

        public Ride getAutoAssignedPendingRide() {
            return autoAssignedPendingRide;
        }
    }

    public RideService(DataStore dataStore, DriverService driverService) {
        this.dataStore = dataStore;
        this.driverService = driverService;
    }

    /**
     * Starts a BOOKED ride: BOOKED -> IN_PROGRESS.
     */
    public Ride startRide(String rideId) throws ValidationException, InvalidRideStateException {
        Ride ride = findRideByIdOrThrow(rideId);
        if (ride.getStatus() != RideStatus.BOOKED) {
            throw new InvalidRideStateException(
                    "Cannot start ride " + rideId + " because its current status is " + ride.getStatus().getLabel()
                            + ". Only BOOKED rides can be started.");
        }
        if (ride.getDriver() == null) {
            throw new InvalidRideStateException("Cannot start ride " + rideId + " without an assigned driver.");
        }
        ride.setStatus(RideStatus.IN_PROGRESS);
        ride.setStartTime(LocalDateTime.now());
        ride.getDriver().setStatus(DriverStatus.BUSY);
        dataStore.saveToFile();
        return ride;
    }

    /**
     * Completes an IN_PROGRESS ride: IN_PROGRESS -> COMPLETED.
     * Frees the driver and automatically checks the FIFO pending queue for compatible rides.
     */
    public RideTransitionResult completeRide(String rideId)
            throws ValidationException, InvalidRideStateException {
        Ride ride = findRideByIdOrThrow(rideId);
        if (ride.getStatus() != RideStatus.IN_PROGRESS) {
            throw new InvalidRideStateException(
                    "Cannot complete ride " + rideId + " because its current status is "
                            + ride.getStatus().getLabel() + ". A ride must be IN_PROGRESS before it can be completed.");
        }

        ride.setStatus(RideStatus.COMPLETED);
        ride.setCompletionTime(LocalDateTime.now());

        Ride autoAssigned = null;
        Driver driver = ride.getDriver();
        if (driver != null) {
            driver.setStatus(DriverStatus.AVAILABLE);
            autoAssigned = tryAssignPendingRideToDriver(driver);
        }

        dataStore.saveToFile();
        return new RideTransitionResult(ride, autoAssigned);
    }

    /**
     * Cancels a BOOKED or PENDING ride.
     * Prevents cancelling COMPLETED, CANCELLED, or already IN_PROGRESS rides.
     */
    public RideTransitionResult cancelRide(String rideId)
            throws ValidationException, InvalidRideStateException {
        Ride ride = findRideByIdOrThrow(rideId);
        if (ride.getStatus() == RideStatus.COMPLETED) {
            throw new InvalidRideStateException("Cannot cancel ride " + rideId + " because it is already COMPLETED.");
        }
        if (ride.getStatus() == RideStatus.CANCELLED) {
            throw new InvalidRideStateException("Ride " + rideId + " is already CANCELLED.");
        }
        if (ride.getStatus() == RideStatus.IN_PROGRESS) {
            throw new InvalidRideStateException("Cannot cancel ride " + rideId + " while it is IN_PROGRESS. Complete it instead.");
        }

        RideStatus previousStatus = ride.getStatus();
        ride.setStatus(RideStatus.CANCELLED);

        Ride autoAssigned = null;
        if (previousStatus == RideStatus.PENDING) {
            dataStore.getPendingQueue().remove(ride);
        } else if (previousStatus == RideStatus.BOOKED && ride.getDriver() != null) {
            Driver driver = ride.getDriver();
            driver.setStatus(DriverStatus.AVAILABLE);
            autoAssigned = tryAssignPendingRideToDriver(driver);
        }

        dataStore.saveToFile();
        return new RideTransitionResult(ride, autoAssigned);
    }

    /**
     * Checks the Queue<Ride> in FIFO order for the oldest pending ride matching the driver's VehicleType.
     * If found, assigns the driver, removes the ride from the queue, and sets status to BOOKED.
     */
    public Ride tryAssignPendingRideToDriver(Driver driver) {
        if (driver == null || driver.getStatus() != DriverStatus.AVAILABLE) {
            return null;
        }
        Iterator<Ride> iterator = dataStore.getPendingQueue().iterator();
        while (iterator.hasNext()) {
            Ride pendingRide = iterator.next();
            if (pendingRide.getStatus() == RideStatus.PENDING
                    && pendingRide.getVehicleType() == driver.getVehicleType()) {
                iterator.remove();
                pendingRide.setDriver(driver);
                pendingRide.setStatus(RideStatus.BOOKED);
                driver.setStatus(DriverStatus.BUSY);
                dataStore.saveToFile();
                return pendingRide;
            }
        }
        return null;
    }

    /**
     * Scans the FIFO pending queue and assigns any available compatible drivers.
     */
    public List<Ride> processPendingQueue() {
        List<Ride> newlyAssigned = new ArrayList<>();
        Iterator<Ride> iterator = dataStore.getPendingQueue().iterator();
        while (iterator.hasNext()) {
            Ride pendingRide = iterator.next();
            Driver availableDriver = driverService.findAvailableDriver(pendingRide.getVehicleType());
            if (availableDriver != null) {
                iterator.remove();
                pendingRide.setDriver(availableDriver);
                pendingRide.setStatus(RideStatus.BOOKED);
                availableDriver.setStatus(DriverStatus.BUSY);
                newlyAssigned.add(pendingRide);
            }
        }
        if (!newlyAssigned.isEmpty()) {
            dataStore.saveToFile();
        }
        return newlyAssigned;
    }

    public List<Ride> getPendingRidesInFifoOrder() {
        return new ArrayList<>(dataStore.getPendingQueue());
    }

    /**
     * Filters and sorts rides from ArrayList<Ride> using Comparator.
     */
    public List<Ride> getFilteredAndSortedRides(String searchQuery, RideStatus statusFilter,
                                                VehicleType vehicleFilter, SortOption sortOption) {
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        List<Ride> result = new ArrayList<>();

        for (Ride r : dataStore.getRides()) {
            if (statusFilter != null && r.getStatus() != statusFilter) {
                continue;
            }
            if (vehicleFilter != null && r.getVehicleType() != vehicleFilter) {
                continue;
            }
            if (!q.isEmpty()) {
                String passengerName = r.getPassenger() != null ? r.getPassenger().getFullName().toLowerCase(Locale.ROOT) : "";
                String passengerId = r.getPassenger() != null ? r.getPassenger().getPassengerId().toLowerCase(Locale.ROOT) : "";
                String driverName = r.getDriver() != null ? r.getDriver().getName().toLowerCase(Locale.ROOT) : "";
                boolean match = r.getRideId().toLowerCase(Locale.ROOT).contains(q)
                        || passengerName.contains(q)
                        || passengerId.contains(q)
                        || driverName.contains(q)
                        || r.getPickupLocation().toLowerCase(Locale.ROOT).contains(q)
                        || r.getDestination().toLowerCase(Locale.ROOT).contains(q);
                if (!match) {
                    continue;
                }
            }
            result.add(r);
        }

        Comparator<Ride> comparator = switch (sortOption == null ? SortOption.NEWEST_FIRST : sortOption) {
            case FARE_HIGH_TO_LOW -> BY_FARE_DESC;
            case FARE_LOW_TO_HIGH -> BY_FARE_ASC;
            case DISTANCE_HIGH_TO_LOW -> BY_DISTANCE_DESC;
            case DISTANCE_LOW_TO_HIGH -> BY_DISTANCE_ASC;
            case NEWEST_FIRST -> BY_NEWEST;
        };
        result.sort(comparator);
        return result;
    }

    public List<Ride> getRecentRides(int limit) {
        List<Ride> all = getFilteredAndSortedRides("", null, null, SortOption.NEWEST_FIRST);
        if (all.size() <= limit) {
            return all;
        }
        return new ArrayList<>(all.subList(0, limit));
    }

    public int getTotalRidesCount() {
        return dataStore.getRides().size();
    }

    public int getCountByStatus(RideStatus status) {
        int count = 0;
        for (Ride r : dataStore.getRides()) {
            if (r.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    public int getActiveRidesCount() {
        return getCountByStatus(RideStatus.BOOKED) + getCountByStatus(RideStatus.IN_PROGRESS);
    }

    public double getTotalCompletedRevenue() {
        double total = 0.0;
        for (Ride r : dataStore.getRides()) {
            if (r.getStatus() == RideStatus.COMPLETED) {
                total += r.getFare();
            }
        }
        return Math.round(total * 100.0) / 100.0;
    }

    public double getAverageCompletedFare() {
        int completed = 0;
        double sum = 0.0;
        for (Ride r : dataStore.getRides()) {
            if (r.getStatus() == RideStatus.COMPLETED) {
                completed++;
                sum += r.getFare();
            }
        }
        if (completed == 0) {
            return 0.0;
        }
        return Math.round((sum / completed) * 100.0) / 100.0;
    }

    public VehicleType getMostFrequentVehicleType() {
        Map<VehicleType, Integer> counts = getRideCountsByVehicleType();
        VehicleType best = null;
        int max = 0;
        for (Map.Entry<VehicleType, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > max) {
                max = entry.getValue();
                best = entry.getKey();
            }
        }
        return best;
    }

    public Map<VehicleType, Integer> getRideCountsByVehicleType() {
        Map<VehicleType, Integer> counts = new EnumMap<>(VehicleType.class);
        for (VehicleType vt : VehicleType.values()) {
            counts.put(vt, 0);
        }
        for (Ride r : dataStore.getRides()) {
            counts.put(r.getVehicleType(), counts.get(r.getVehicleType()) + 1);
        }
        return counts;
    }

    public Map<VehicleType, Double> getCompletedRevenueByVehicleType() {
        Map<VehicleType, Double> revenues = new EnumMap<>(VehicleType.class);
        for (VehicleType vt : VehicleType.values()) {
            revenues.put(vt, 0.0);
        }
        for (Ride r : dataStore.getRides()) {
            if (r.getStatus() == RideStatus.COMPLETED) {
                revenues.put(r.getVehicleType(), revenues.get(r.getVehicleType()) + r.getFare());
            }
        }
        return revenues;
    }

    public double getDriverUtilizationPercentage() {
        int totalDrivers = driverService.getTotalDriverCount();
        if (totalDrivers == 0) {
            return 0.0;
        }
        int busy = driverService.countByStatus(DriverStatus.BUSY);
        return Math.round(((busy * 100.0) / totalDrivers) * 10.0) / 10.0;
    }

    private Ride findRideByIdOrThrow(String rideId) throws ValidationException {
        if (rideId == null || rideId.trim().isEmpty()) {
            throw new ValidationException("Please select a ride first.");
        }
        for (Ride r : dataStore.getRides()) {
            if (r.getRideId().equals(rideId)) {
                return r;
            }
        }
        throw new ValidationException("Ride not found: " + rideId);
    }
}
