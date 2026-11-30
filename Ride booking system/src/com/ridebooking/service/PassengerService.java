package com.ridebooking.service;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Passenger;
import com.ridebooking.model.Ride;
import com.ridebooking.store.DataStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Business logic service for managing Passengers stored in HashMap<String, Passenger>.
 */
public class PassengerService {
    private final DataStore dataStore;

    public PassengerService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Registers a new passenger after validating name, phone format, and uniqueness.
     */
    public Passenger addPassenger(String fullName, String phoneNumber) throws ValidationException {
        String cleanName = validateName(fullName);
        String cleanPhone = validatePhone(phoneNumber);
        ensureUniquePhone(cleanPhone, null);

        String id = dataStore.generateNextPassengerId();
        Passenger passenger = new Passenger(id, cleanName, cleanPhone, false);
        dataStore.getPassengers().put(id, passenger);
        dataStore.saveToFile();
        return passenger;
    }

    /**
     * Updates an existing passenger record.
     */
    public Passenger updatePassenger(String passengerId, String fullName, String phoneNumber)
            throws ValidationException {
        Passenger existing = dataStore.getPassengers().get(passengerId);
        if (existing == null) {
            throw new ValidationException("Passenger with ID " + passengerId + " was not found.");
        }
        String cleanName = validateName(fullName);
        String cleanPhone = validatePhone(phoneNumber);
        ensureUniquePhone(cleanPhone, passengerId);

        existing.setFullName(cleanName);
        existing.setPhoneNumber(cleanPhone);
        dataStore.saveToFile();
        return existing;
    }

    /**
     * Deletes a passenger only if they have no existing rides in history.
     */
    public void deletePassenger(String passengerId) throws ValidationException, InvalidRideStateException {
        Passenger existing = dataStore.getPassengers().get(passengerId);
        if (existing == null) {
            throw new ValidationException("Passenger not found: " + passengerId);
        }
        int rideCount = getRideCountForPassenger(passengerId);
        if (rideCount > 0) {
            throw new InvalidRideStateException(
                    "Cannot delete " + existing.getFullName() + " (" + passengerId + ") because they have "
                            + rideCount + " existing ride(s) in the system.");
        }
        dataStore.getPassengers().remove(passengerId);
        dataStore.saveToFile();
    }

    /**
     * Counts how many rides are linked to a given passenger ID.
     */
    public int getRideCountForPassenger(String passengerId) {
        int count = 0;
        for (Ride ride : dataStore.getRides()) {
            if (ride.getPassenger() != null && ride.getPassenger().getPassengerId().equals(passengerId)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns all passengers sorted by Passenger ID.
     */
    public List<Passenger> getAllPassengers() {
        List<Passenger> list = new ArrayList<>(dataStore.getPassengers().values());
        list.sort(Comparator.comparing(Passenger::getPassengerId));
        return list;
    }

    /**
     * Searches passengers by Passenger ID, Full Name, or Phone Number.
     */
    public List<Passenger> searchPassengers(String query) {
        List<Passenger> all = getAllPassengers();
        if (query == null || query.trim().isEmpty()) {
            return all;
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Passenger> result = new ArrayList<>();
        for (Passenger p : all) {
            if (p.getPassengerId().toLowerCase(Locale.ROOT).contains(q)
                    || p.getFullName().toLowerCase(Locale.ROOT).contains(q)
                    || p.getPhoneNumber().toLowerCase(Locale.ROOT).contains(q)) {
                result.add(p);
            }
        }
        return result;
    }

    public Passenger getPassengerById(String passengerId) {
        return dataStore.getPassengers().get(passengerId);
    }

    public int getTotalPassengerCount() {
        return dataStore.getPassengers().size();
    }

    private String validateName(String name) throws ValidationException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException("Full name cannot be empty.");
        }
        String trimmed = name.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < 2) {
            throw new ValidationException("Full name must be at least 2 characters long.");
        }
        if (!trimmed.matches("[A-Za-z .'-]+")) {
            throw new ValidationException("Full name can only contain letters, spaces, dots, hyphens, or apostrophes.");
        }
        return trimmed;
    }

    private String validatePhone(String phone) throws ValidationException {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ValidationException("Phone number cannot be empty.");
        }
        String clean = phone.trim();
        if (!clean.matches("\\d{10}")) {
            throw new ValidationException("Phone number must be exactly 10 digits (e.g., 9876543210).");
        }
        return clean;
    }

    private void ensureUniquePhone(String phone, String excludePassengerId) throws ValidationException {
        for (Passenger p : dataStore.getPassengers().values()) {
            if (p.getPhoneNumber().equals(phone) && !p.getPassengerId().equals(excludePassengerId)) {
                throw new ValidationException(
                        "Phone number " + phone + " is already registered to " + p.getFullName() + " (" + p.getPassengerId() + ").");
            }
        }
    }
}
