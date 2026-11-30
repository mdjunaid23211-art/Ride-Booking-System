package com.ridebooking.exception;

/**
 * Exception thrown when user input or business validation fails
 * (e.g., empty fields, invalid phone number, duplicate phone, invalid distance).
 */
public class ValidationException extends BookingException {
    public ValidationException(String message) {
        super(message);
    }
}
