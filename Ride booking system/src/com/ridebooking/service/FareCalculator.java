package com.ridebooking.service;

import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.VehicleType;

import java.text.DecimalFormat;

/**
 * Dedicated FareCalculator service class.
 * Formula: Fare = Base Fare + (Distance * Rate per KM)
 */
public class FareCalculator {
    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("#,##0.00");

    /**
     * Calculates total ride fare for a given vehicle type and distance in kilometres.
     */
    public double calculateFare(VehicleType vehicleType, double distanceKm) throws ValidationException {
        if (vehicleType == null) {
            throw new ValidationException("Please select a valid vehicle type.");
        }
        if (Double.isNaN(distanceKm) || Double.isInfinite(distanceKm) || distanceKm <= 0) {
            throw new ValidationException("Distance must be greater than 0 km.");
        }
        double rawFare = vehicleType.getBaseFare() + (distanceKm * vehicleType.getRatePerKm());
        return Math.round(rawFare * 100.0) / 100.0;
    }

    /**
     * Formats an amount in Indian Rupees (e.g., ₹210.00).
     */
    public static String formatINR(double amount) {
        return "₹" + CURRENCY_FORMAT.format(amount);
    }

    /**
     * Builds a beginner-friendly breakdown text showing how the fare was computed.
     */
    public String getFareBreakdown(VehicleType vehicleType, double distanceKm) {
        if (vehicleType == null || distanceKm <= 0) {
            return "Enter valid distance to preview fare breakdown";
        }
        double total = vehicleType.getBaseFare() + (distanceKm * vehicleType.getRatePerKm());
        return String.format("Base %s + (%.1f km × ₹%.0f/km) = %s",
                formatINR(vehicleType.getBaseFare()),
                distanceKm,
                vehicleType.getRatePerKm(),
                formatINR(total));
    }
}
