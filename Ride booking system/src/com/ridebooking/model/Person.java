package com.ridebooking.model;

import java.io.Serializable;

/**
 * Abstract base class representing a person in the Ride Booking System.
 * Demonstrates OOP Abstraction, Inheritance, and Encapsulation.
 * Both Passenger and Driver inherit common fields (id, name, phoneNumber)
 * and override abstract polymorphic methods.
 */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;

    // Encapsulated private fields
    private String id;
    private String name;
    private String phoneNumber;
    private boolean demoData;

    protected Person(String id, String name, String phoneNumber, boolean demoData) {
        this.id = id;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.demoData = demoData;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public boolean isDemoData() {
        return demoData;
    }

    public void setDemoData(boolean demoData) {
        this.demoData = demoData;
    }

    /**
     * Polymorphic method implemented differently by Passenger and Driver.
     */
    public abstract String getRoleLabel();

    /**
     * Polymorphic summary text for UI display and logging.
     */
    public abstract String getProfileSummary();
}
