package com.ridebooking.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing a Passenger.
 * Inherits common identity attributes from Person (Inheritance & Encapsulation).
 */
public class Passenger extends Person {
    private static final long serialVersionUID = 1L;

    private LocalDateTime registeredAt;

    public Passenger(String passengerId, String fullName, String phoneNumber) {
        this(passengerId, fullName, phoneNumber, false);
    }

    public Passenger(String passengerId, String fullName, String phoneNumber, boolean demoData) {
        super(passengerId, fullName, phoneNumber, demoData);
        this.registeredAt = LocalDateTime.now();
    }

    public String getPassengerId() {
        return getId();
    }

    public String getFullName() {
        return getName();
    }

    public void setFullName(String fullName) {
        setName(fullName);
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    public String getFormattedRegisteredAt() {
        if (registeredAt == null) {
            return "-";
        }
        return registeredAt.format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
    }

    @Override
    public String getRoleLabel() {
        return "Passenger";
    }

    @Override
    public String getProfileSummary() {
        return getPassengerId() + " - " + getFullName() + " (" + getPhoneNumber() + ")";
    }

    @Override
    public String toString() {
        String tag = isDemoData() ? " [Demo]" : "";
        return getPassengerId() + " - " + getFullName() + " (" + getPhoneNumber() + ")" + tag;
    }
}
