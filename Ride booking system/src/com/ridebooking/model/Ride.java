package com.ridebooking.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing a Ride booking record.
 * Encapsulates passenger, assigned driver (optional when PENDING), route,
 * distance, vehicle type, calculated fare, timestamps, and current status.
 */
public class Ride implements Serializable {
    private static final long serialVersionUID = 1L;

    private String rideId;
    private Passenger passenger;
    private Driver driver; // null when ride is waiting in the PENDING queue
    private String pickupLocation;
    private String destination;
    private double distanceKm;
    private VehicleType vehicleType;
    private double fare;
    private RideStatus status;
    private LocalDateTime bookingTime;
    private LocalDateTime startTime;
    private LocalDateTime completionTime;
    private boolean demoData;

    public Ride(String rideId, Passenger passenger, Driver driver,
                String pickupLocation, String destination,
                double distanceKm, VehicleType vehicleType,
                double fare, RideStatus status) {
        this(rideId, passenger, driver, pickupLocation, destination,
                distanceKm, vehicleType, fare, status, LocalDateTime.now(), false);
    }

    public Ride(String rideId, Passenger passenger, Driver driver,
                String pickupLocation, String destination,
                double distanceKm, VehicleType vehicleType,
                double fare, RideStatus status,
                LocalDateTime bookingTime, boolean demoData) {
        this.rideId = rideId;
        this.passenger = passenger;
        this.driver = driver;
        this.pickupLocation = pickupLocation;
        this.destination = destination;
        this.distanceKm = distanceKm;
        this.vehicleType = vehicleType;
        this.fare = fare;
        this.status = status;
        this.bookingTime = bookingTime;
        this.demoData = demoData;
    }

    public String getRideId() {
        return rideId;
    }

    public void setRideId(String rideId) {
        this.rideId = rideId;
    }

    public Passenger getPassenger() {
        return passenger;
    }

    public void setPassenger(Passenger passenger) {
        this.passenger = passenger;
    }

    public Driver getDriver() {
        return driver;
    }

    public void setDriver(Driver driver) {
        this.driver = driver;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public double getFare() {
        return fare;
    }

    public void setFare(double fare) {
        this.fare = fare;
    }

    public RideStatus getStatus() {
        return status;
    }

    public void setStatus(RideStatus status) {
        this.status = status;
    }

    public LocalDateTime getBookingTime() {
        return bookingTime;
    }

    public void setBookingTime(LocalDateTime bookingTime) {
        this.bookingTime = bookingTime;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getCompletionTime() {
        return completionTime;
    }

    public void setCompletionTime(LocalDateTime completionTime) {
        this.completionTime = completionTime;
    }

    public boolean isDemoData() {
        return demoData;
    }

    public void setDemoData(boolean demoData) {
        this.demoData = demoData;
    }

    public String getFormattedBookingTime() {
        if (bookingTime == null) {
            return "-";
        }
        return bookingTime.format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a"));
    }

    public String getPassengerDisplayName() {
        return passenger != null ? passenger.getFullName() + " (" + passenger.getPassengerId() + ")" : "Unknown";
    }

    public String getDriverDisplayName() {
        return driver != null ? driver.getName() + " (" + driver.getDriverId() + ")" : "Unassigned (Queue)";
    }

    @Override
    public String toString() {
        return rideId + " [" + status + "] " + pickupLocation + " -> " + destination;
    }
}
