package com.ridebooking.model;

/**
 * Enum representing supported vehicle types along with their fare rates.
 * Demonstrating Java Enum with fields, constructor, and methods.
 */
public enum VehicleType {
    BIKE("Bike", 20.0, 8.0),
    MINI("Mini", 40.0, 12.0),
    SEDAN("Sedan", 60.0, 15.0),
    SUV("SUV", 100.0, 20.0);

    private final String displayName;
    private final double baseFare;
    private final double ratePerKm;

    VehicleType(String displayName, double baseFare, double ratePerKm) {
        this.displayName = displayName;
        this.baseFare = baseFare;
        this.ratePerKm = ratePerKm;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getBaseFare() {
        return baseFare;
    }

    public double getRatePerKm() {
        return ratePerKm;
    }

    @Override
    public String toString() {
        return displayName + " (Base ₹" + (int) baseFare + " + ₹" + (int) ratePerKm + "/km)";
    }
}
