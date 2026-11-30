package com.ridebooking.model;

/**
 * Enum representing the lifecycle states of a Ride.
 * Standard workflow: BOOKED -> IN_PROGRESS -> COMPLETED.
 * A ride with no available driver starts as PENDING until assigned.
 */
public enum RideStatus {
    BOOKED("Booked"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    PENDING("Pending");

    private final String label;

    RideStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
