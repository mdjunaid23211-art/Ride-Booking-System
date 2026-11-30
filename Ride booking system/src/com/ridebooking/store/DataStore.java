package com.ridebooking.store;

import com.ridebooking.model.Driver;
import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.Passenger;
import com.ridebooking.model.Ride;
import com.ridebooking.model.RideStatus;
import com.ridebooking.model.VehicleType;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;

/**
 * Central in-memory DataStore built on top of the Java Collection Framework.
 * Also provides simple local file persistence using Java Object Serialization
 * so data is preserved across application restarts without any database.
 */
public class DataStore implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final String DATA_DIR = "data";
    private static final String DATA_FILE = DATA_DIR + File.separator + "ride_booking_data.ser";

    // Core Java Collections required by the project
    private final HashMap<String, Passenger> passengers = new HashMap<>();
    private final HashMap<String, Driver> drivers = new HashMap<>();
    private final ArrayList<Ride> rides = new ArrayList<>();
    private final HashSet<String> rideIds = new HashSet<>();
    private final Queue<Ride> pendingQueue = new LinkedList<>();

    // Counters for auto-generating unique IDs
    private int passengerCounter = 1001;
    private int driverCounter = 101;
    private int rideCounter = 5001;

    public DataStore() {
    }

    public HashMap<String, Passenger> getPassengers() {
        return passengers;
    }

    public HashMap<String, Driver> getDrivers() {
        return drivers;
    }

    public ArrayList<Ride> getRides() {
        return rides;
    }

    public HashSet<String> getRideIds() {
        return rideIds;
    }

    public Queue<Ride> getPendingQueue() {
        return pendingQueue;
    }

    /**
     * Generates a unique Passenger ID (e.g., PASS-1001).
     */
    public String generateNextPassengerId() {
        String id;
        do {
            id = "PASS-" + (passengerCounter++);
        } while (passengers.containsKey(id));
        return id;
    }

    /**
     * Generates a unique Driver ID (e.g., DRV-101).
     */
    public String generateNextDriverId() {
        String id;
        do {
            id = "DRV-" + (driverCounter++);
        } while (drivers.containsKey(id));
        return id;
    }

    /**
     * Generates a unique Ride ID and verifies uniqueness using HashSet<String>.
     */
    public String generateNextRideId() {
        String id;
        do {
            id = "RIDE-" + (rideCounter++);
        } while (rideIds.contains(id));
        return id;
    }

    /**
     * Loads persisted data from local serialized file, or initializes sample demo data if none exists.
     */
    public static DataStore loadOrCreateDefault() {
        File file = new File(DATA_FILE);
        if (file.exists() && file.isFile()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                Object obj = ois.readObject();
                if (obj instanceof DataStore loaded) {
                    return loaded;
                }
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Could not read saved data file, loading fresh demo data: " + e.getMessage());
            }
        }
        DataStore store = new DataStore();
        store.loadDemoData();
        store.saveToFile();
        return store;
    }

    /**
     * Saves all in-memory collections to a local serialized file.
     */
    public synchronized void saveToFile() {
        File dir = new File(DATA_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(this);
        } catch (IOException e) {
            System.err.println("Failed to save application data: " + e.getMessage());
        }
    }

    /**
     * Clears all records and restores clean initial sample/demo data.
     */
    public void resetDemoData() {
        passengers.clear();
        drivers.clear();
        rides.clear();
        rideIds.clear();
        pendingQueue.clear();
        passengerCounter = 1001;
        driverCounter = 101;
        rideCounter = 5001;
        loadDemoData();
        saveToFile();
    }

    /**
     * Populates realistic demo data clearly tagged as demoData = true.
     * Ensures driver statuses and pending queue are 100% consistent with rides.
     */
    public void loadDemoData() {
        LocalDateTime now = LocalDateTime.now();

        // 1. Sample Passengers (6 records)
        Passenger p1 = addDemoPassenger("Aarav Sharma", "9876543210", now.minusDays(5));
        Passenger p2 = addDemoPassenger("Priya Nair", "9823456781", now.minusDays(4));
        Passenger p3 = addDemoPassenger("Rohan Kulkarni", "9765432109", now.minusDays(3));
        Passenger p4 = addDemoPassenger("Sneha Verma", "9890123456", now.minusDays(2));
        Passenger p5 = addDemoPassenger("Vikram Patel", "9811223344", now.minusDays(1));
        Passenger p6 = addDemoPassenger("Ananya Iyer", "9900112233", now.minusHours(8));

        // 2. Sample Drivers (10 records across BIKE, MINI, SEDAN, SUV)
        Driver d1 = addDemoDriver("Rahul Deshmukh", "9111111101", "MH-12-AB-1021", VehicleType.BIKE, 4.8, DriverStatus.AVAILABLE);
        Driver d2 = addDemoDriver("Suresh Yadav", "9111111102", "MH-12-CD-2045", VehicleType.BIKE, 4.5, DriverStatus.AVAILABLE);
        Driver d3 = addDemoDriver("Karan Singh", "9111111103", "MH-14-EF-3310", VehicleType.BIKE, 4.6, DriverStatus.BUSY);

        Driver d4 = addDemoDriver("Amit Joshi", "9111111104", "MH-12-GH-4402", VehicleType.MINI, 4.7, DriverStatus.AVAILABLE);
        Driver d5 = addDemoDriver("Deepak Gupta", "9111111105", "MH-12-IJ-5518", VehicleType.MINI, 4.4, DriverStatus.BUSY);
        Driver d6 = addDemoDriver("Manoj Tiwari", "9111111106", "MH-14-KL-6620", VehicleType.MINI, 4.2, DriverStatus.OFFLINE);

        Driver d7 = addDemoDriver("Nikhil Menon", "9111111107", "MH-12-MN-7709", VehicleType.SEDAN, 4.9, DriverStatus.AVAILABLE);
        Driver d8 = addDemoDriver("Arjun Kapoor", "9111111108", "MH-12-OP-8812", VehicleType.SEDAN, 4.7, DriverStatus.AVAILABLE);

        // Both SUV drivers start BUSY so the demo pending SUV ride waits in Queue<Ride>
        Driver d9 = addDemoDriver("Sanjay Rathore", "9111111109", "MH-12-QR-9901", VehicleType.SUV, 4.9, DriverStatus.BUSY);
        Driver d10 = addDemoDriver("Rajesh Pawar", "9111111110", "MH-14-ST-1199", VehicleType.SUV, 4.6, DriverStatus.BUSY);

        // 3. Sample Rides covering all statuses (COMPLETED, CANCELLED, IN_PROGRESS, BOOKED, PENDING)
        addDemoRide(p1, d7, "Shivajinagar", "Hinjewadi Phase 2", 16.0, VehicleType.SEDAN,
                RideStatus.COMPLETED, now.minusDays(2).minusHours(3), now.minusDays(2).minusHours(2).minusMinutes(50), now.minusDays(2).minusHours(2));

        addDemoRide(p2, d1, "Kothrud Stand", "FC Road", 6.0, VehicleType.BIKE,
                RideStatus.COMPLETED, now.minusDays(1).minusHours(5), now.minusDays(1).minusHours(4).minusMinutes(55), now.minusDays(1).minusHours(4).minusMinutes(35));

        addDemoRide(p3, d4, "Viman Nagar", "Pune Railway Station", 10.0, VehicleType.MINI,
                RideStatus.COMPLETED, now.minusHours(18), now.minusHours(17).minusMinutes(50), now.minusHours(17).minusMinutes(20));

        addDemoRide(p4, d8, "Baner", "Koregaon Park", 12.0, VehicleType.SEDAN,
                RideStatus.CANCELLED, now.minusHours(10), null, null);

        addDemoRide(p5, d9, "Pune Airport", "Magarpatta City", 14.0, VehicleType.SUV,
                RideStatus.IN_PROGRESS, now.minusMinutes(35), now.minusMinutes(25), null);

        addDemoRide(p6, d3, "Deccan Gymkhana", "Swargate", 4.5, VehicleType.BIKE,
                RideStatus.BOOKED, now.minusMinutes(20), null, null);

        addDemoRide(p1, d5, "Aundh", "Camp MG Road", 9.5, VehicleType.MINI,
                RideStatus.IN_PROGRESS, now.minusMinutes(15), now.minusMinutes(10), null);

        addDemoRide(p2, d10, "Kharadi IT Park", "Katraj", 18.0, VehicleType.SUV,
                RideStatus.BOOKED, now.minusMinutes(10), null, null);

        // Pending SUV ride placed in Queue<Ride> (FIFO) because d9 and d10 are BUSY
        Ride pendingSuv = addDemoRide(p3, null, "Wakad", "Pune Airport", 22.0, VehicleType.SUV,
                RideStatus.PENDING, now.minusMinutes(5), null, null);
        pendingQueue.offer(pendingSuv);
    }

    private Passenger addDemoPassenger(String name, String phone, LocalDateTime registeredAt) {
        String id = generateNextPassengerId();
        Passenger passenger = new Passenger(id, name, phone, true);
        passenger.setRegisteredAt(registeredAt);
        passengers.put(id, passenger);
        return passenger;
    }

    private Driver addDemoDriver(String name, String phone, String vehicleNo,
                                 VehicleType type, double rating, DriverStatus status) {
        String id = generateNextDriverId();
        Driver driver = new Driver(id, name, phone, vehicleNo, type, rating, status, true);
        drivers.put(id, driver);
        return driver;
    }

    private Ride addDemoRide(Passenger passenger, Driver driver, String pickup, String destination,
                             double distanceKm, VehicleType vehicleType, RideStatus status,
                             LocalDateTime bookingTime, LocalDateTime startTime, LocalDateTime completionTime) {
        String id = generateNextRideId();
        double fare = Math.round((vehicleType.getBaseFare() + (distanceKm * vehicleType.getRatePerKm())) * 100.0) / 100.0;
        Ride ride = new Ride(id, passenger, driver, pickup, destination, distanceKm,
                vehicleType, fare, status, bookingTime, true);
        ride.setStartTime(startTime);
        ride.setCompletionTime(completionTime);
        rides.add(ride);
        rideIds.add(id);
        return ride;
    }
}
