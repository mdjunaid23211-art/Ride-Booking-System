package com.ridebooking.exception;

/**
 * Exception thrown when an invalid ride status transition or unsafe deletion is attempted
 * (e.g., completing a ride that has not started, or cancelling an already completed ride).
 */
public class InvalidRideStateException extends BookingException {
    public InvalidRideStateException(String message) {
        super(message);
    }
}
