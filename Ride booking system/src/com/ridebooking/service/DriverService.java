package com.ridebooking.service;

import com.ridebooking.exception.InvalidRideStateException;
import com.ridebooking.exception.ValidationException;
import com.ridebooking.model.Driver;
import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;
import com.ridebooking.store.DataStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Business logic service for managing Drivers stored in HashMap<String, Driver>.
 */
public class DriverService {
    private final DataStore dataStore;

    public DriverService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Adds a new driver after validating all required fields and uniqueness.
     */
    public Driver addDriver(String name, String phone, String vehicleNumber,
                            VehicleType vehicleType, double rating, DriverStatus status)
            throws ValidationException {
        String cleanName = validateName(name);
        String cleanPhone = validatePhone(phone);
        String cleanVehicleNo = validateVehicleNumber(vehicleNumber);
        validateRating(rating);
        if (vehicleType == null) {
            throw new ValidationException("Please select a vehicle type.");
        }
        if (status == null) {
            throw new ValidationException("Please select a driver status.");
        }

        ensureUniquePhone(cleanPhone, null);
        ensureUniqueVehicleNumber(cleanVehicleNo, null);

        String id = dataStore.generateNextDriverId();
        Driver driver = new Driver(id, cleanName, cleanPhone, cleanVehicleNo, vehicleType, rating, status, false);
        dataStore.getDrivers().put(id, driver);
        dataStore.saveToFile();
        return driver;
    }

    /**
     * Updates an existing driver's details and availability status safely.
     */
    public Driver updateDriver(String driverId, String name, String phone, String vehicleNumber,
                               VehicleType vehicleType, double rating, DriverStatus newStatus)
            throws ValidationException, InvalidRideStateException {
        Driver existing = dataStore.getDrivers().get(driverId);
        if (existing == null) {
            throw new ValidationException("Driver not found: " + driverId);
        }

        String cleanName = validateName(name);
        String cleanPhone = validatePhone(phone);
        String cleanVehicleNo = validateVehicleNumber(vehicleNumber);
        validateRating(rating);
        if (vehicleType == null || newStatus == null) {
            throw new ValidationException("Vehicle type and status are required.");
        }

        ensureUniquePhone(cleanPhone, driverId);
        ensureUniqueVehicleNumber(cleanVehicleNo, driverId);

        // Guard: do not allow changing status away from BUSY or changing vehicle type while on an active ride
        if (hasActiveRide(driverId)) {
            if (newStatus != DriverStatus.BUSY) {
                throw new InvalidRideStateException(
                        "Cannot change status of " + existing.getName() + " while assigned to an active (BOOKED / IN_PROGRESS) ride.");
            }
            if (vehicleType != existing.getVehicleType()) {
                throw new InvalidRideStateException(
                        "Cannot change vehicle type while driver is assigned to an active ride.");
            }
        }

        existing.setName(cleanName);
        existing.setPhoneNumber(cleanPhone);
        existing.setVehicleNumber(cleanVehicleNo);
        existing.setVehicleType(vehicleType);
        existing.setRating(rating);
        existing.setStatus(newStatus);
        dataStore.saveToFile();
        return existing;
    }

    /**
     * Deletes a driver only when safe (not assigned to any active or historical ride).
     */
    public void deleteDriver(String driverId) throws ValidationException, InvalidRideStateException {
        Driver existing = dataStore.getDrivers().get(driverId);
        if (existing == null) {
            throw new ValidationException("Driver not found: " + driverId);
        }
        if (existing.getStatus() == DriverStatus.BUSY || hasActiveRide(driverId)) {
            throw new InvalidRideStateException(
                    "Cannot delete driver " + existing.getName() + " because they are currently BUSY on an active ride.");
        }
        int totalRides = getRideCountForDriver(driverId);
        if (totalRides > 0) {
            throw new InvalidRideStateException(
                    "Cannot delete driver " + existing.getName() + " because they have "
                            + totalRides + " ride(s) in ride history. Mark them OFFLINE instead.");
        }
        dataStore.getDrivers().remove(driverId);
        dataStore.saveToFile();
    }

    /**
     * Finds the best available driver matching the requested vehicle type (highest rating first).
     */
    public Driver findAvailableDriver(VehicleType vehicleType) {
        List<Driver> candidates = new ArrayList<>();
        for (Driver d : dataStore.getDrivers().values()) {
            if (d.getVehicleType() == vehicleType && d.getStatus() == DriverStatus.AVAILABLE) {
                candidates.add(d);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        // Prefer highest rated available driver using Comparator
        candidates.sort(Comparator.comparingDouble(Driver::getRating).reversed()
                .thenComparing(Driver::getDriverId));
        return candidates.get(0);
    }

    public boolean hasActiveRide(String driverId) {
        for (Ride r : dataStore.getRides()) {
            if (r.getDriver() != null && r.getDriver().getDriverId().equals(driverId)) {
                if (r.getStatus() == RideStatus.BOOKED || r.getStatus() == RideStatus.IN_PROGRESS) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getRideCountForDriver(String driverId) {
        int count = 0;
        for (Ride r : dataStore.getRides()) {
            if (r.getDriver() != null && r.getDriver().getDriverId().equals(driverId)) {
                count++;
            }
        }
        return count;
    }

    public List<Driver> getAllDrivers() {
        List<Driver> list = new ArrayList<>(dataStore.getDrivers().values());
        list.sort(Comparator.comparing(Driver::getDriverId));
        return list;
    }

    public List<Driver> searchDrivers(String query, DriverStatus statusFilter) {
        List<Driver> all = getAllDrivers();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Driver> filtered = new ArrayList<>();
        for (Driver d : all) {
            if (statusFilter != null && d.getStatus() != statusFilter) {
                continue;
            }
            if (!q.isEmpty()) {
                boolean matches = d.getDriverId().toLowerCase(Locale.ROOT).contains(q)
                        || d.getName().toLowerCase(Locale.ROOT).contains(q)
                        || d.getPhoneNumber().toLowerCase(Locale.ROOT).contains(q)
                        || d.getVehicleNumber().toLowerCase(Locale.ROOT).contains(q)
                        || d.getVehicleType().getDisplayName().toLowerCase(Locale.ROOT).contains(q);
                if (!matches) {
                    continue;
                }
            }
            filtered.add(d);
        }
        return filtered;
    }

    public int countByStatus(DriverStatus status) {
        int count = 0;
        for (Driver d : dataStore.getDrivers().values()) {
            if (d.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    public int countAvailableByVehicleType(VehicleType type) {
        int count = 0;
        for (Driver d : dataStore.getDrivers().values()) {
            if (d.getVehicleType() == type && d.getStatus() == DriverStatus.AVAILABLE) {
                count++;
            }
        }
        return count;
    }

    public int getTotalDriverCount() {
        return dataStore.getDrivers().size();
    }

    public Driver getDriverById(String driverId) {
        return dataStore.getDrivers().get(driverId);
    }

    private String validateName(String name) throws ValidationException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException("Driver name cannot be empty.");
        }
        String trimmed = name.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < 2) {
            throw new ValidationException("Driver name must be at least 2 characters long.");
        }
        if (!trimmed.matches("[A-Za-z .'-]+")) {
            throw new ValidationException("Driver name can only contain letters, spaces, dots, hyphens, or apostrophes.");
        }
        return trimmed;
    }

    private String validatePhone(String phone) throws ValidationException {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ValidationException("Driver phone number cannot be empty.");
        }
        String clean = phone.trim();
        if (!clean.matches("\\d{10}")) {
            throw new ValidationException("Driver phone number must be exactly 10 digits.");
        }
        return clean;
    }

    private String validateVehicleNumber(String vehicleNo) throws ValidationException {
        if (vehicleNo == null || vehicleNo.trim().isEmpty()) {
            throw new ValidationException("Vehicle number cannot be empty.");
        }
        String clean = vehicleNo.trim().toUpperCase(Locale.ROOT);
        if (clean.length() < 4 || !clean.matches("[A-Z0-9 -]+")) {
            throw new ValidationException("Enter a valid vehicle registration number (e.g., MH-12-AB-1234).");
        }
        return clean;
    }

    private void validateRating(double rating) throws ValidationException {
        if (Double.isNaN(rating) || rating < 1.0 || rating > 5.0) {
            throw new ValidationException("Driver rating must be between 1.0 and 5.0.");
        }
    }

    private void ensureUniquePhone(String phone, String excludeDriverId) throws ValidationException {
        for (Driver d : dataStore.getDrivers().values()) {
            if (d.getPhoneNumber().equals(phone) && !d.getDriverId().equals(excludeDriverId)) {
                throw new ValidationException("Phone number " + phone + " is already registered to driver " + d.getName() + ".");
            }
        }
    }

    private void ensureUniqueVehicleNumber(String vehicleNo, String excludeDriverId) throws ValidationException {
        for (Driver d : dataStore.getDrivers().values()) {
            if (d.getVehicleNumber().equalsIgnoreCase(vehicleNo) && !d.getDriverId().equals(excludeDriverId)) {
                throw new ValidationException("Vehicle number " + vehicleNo + " is already registered to driver " + d.getName() + ".");
            }
        }
    }
}
