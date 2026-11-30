package com.ridebooking.model;

/**
 * Model class representing a Driver.
 * Extends Person and adds vehicle details, rating, and availability status.
 */
public class Driver extends Person {
    private static final long serialVersionUID = 1L;

    private String vehicleNumber;
    private VehicleType vehicleType;
    private double rating;
    private DriverStatus status;

    public Driver(String driverId, String name, String phoneNumber,
                  String vehicleNumber, VehicleType vehicleType,
                  double rating, DriverStatus status) {
        this(driverId, name, phoneNumber, vehicleNumber, vehicleType, rating, status, false);
    }

    public Driver(String driverId, String name, String phoneNumber,
                  String vehicleNumber, VehicleType vehicleType,
                  double rating, DriverStatus status, boolean demoData) {
        super(driverId, name, phoneNumber, demoData);
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
        this.rating = rating;
        this.status = status;
    }

    public String getDriverId() {
        return getId();
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public DriverStatus getStatus() {
        return status;
    }

    public void setStatus(DriverStatus status) {
        this.status = status;
    }

    @Override
    public String getRoleLabel() {
        return "Driver (" + vehicleType.getDisplayName() + ")";
    }

    @Override
    public String getProfileSummary() {
        return getDriverId() + " - " + getName() + " | " + vehicleType.getDisplayName()
                + " (" + vehicleNumber + ") | Rating: " + String.format("%.1f", rating);
    }

    @Override
    public String toString() {
        String tag = isDemoData() ? " [Demo]" : "";
        return getDriverId() + " - " + getName() + " (" + vehicleType.getDisplayName() + " - " + vehicleNumber + ")" + tag;
    }
}
