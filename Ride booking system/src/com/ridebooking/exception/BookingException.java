package com.ridebooking.exception;

/**
 * Base custom checked exception for domain errors in the Ride Booking System.
 * Demonstrates Exception Handling and custom exception hierarchy.
 */
public class BookingException extends Exception {
    public BookingException(String message) {
        super(message);
    }

    public BookingException(String message, Throwable cause) {
        super(message, cause);
    }
}
