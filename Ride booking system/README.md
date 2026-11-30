# Ride Booking System Using Java Collection Framework

A complete, interactive desktop-based **Ride Booking & Fleet Dispatch System** built with **Java 17+**, **Java Swing**, **Object-Oriented Programming (OOP)**, and the **Java Collection Framework**. Designed as a Semester Project-Based Learning (PBL) application that runs locally on Windows without any external database, internet connection, or paid APIs.

---

## Abstract

Urban ride-hailing platforms rely on fast in-memory data management to track passengers, match drivers with riders, compute dynamic fares, manage waiting queues when vehicles are busy, and summarize operational analytics. This project models those core operations in a clean, beginner-friendly Java desktop application using `ArrayList`, `HashMap`, `HashSet`, `Queue` (`LinkedList`), and `Comparator`, paired with a modern light-theme Java Swing dashboard.

---

## Problem Statement

Beginner Java learners often study Collections (`ArrayList`, `HashMap`, `HashSet`, `Queue`, `Comparator`) and OOP concepts in isolation without seeing how they collaborate inside a real-world application. There is a need for an end-to-end, database-free desktop application where every collection solves a concrete business problem—from unique ID enforcement and O(1) lookups to FIFO request queuing and multi-criteria sorting.

---

## Objectives

1. Build a fully functional desktop Ride Booking System using **Java 17+** and **Java Swing**.
2. Demonstrate practical, meaningful usage of **ArrayList**, **HashMap**, **HashSet**, **Queue (LinkedList)**, and **Comparator**.
3. Apply core OOP principles: **Encapsulation**, **Abstraction**, **Inheritance**, **Polymorphism**, and **Exception Handling**.
4. Implement real-time fare calculation, driver availability management, FIFO pending ride assignment, search/filter/sort operations, live dashboard charts, and local file persistence.

---

## Features

- **Operations Dashboard**: 8 live KPI cards (Total, Completed, Cancelled, Pending Rides, Available/Busy Drivers, Total Passengers, Total Revenue), two custom Java2D bar charts, Recent Rides table, and one-click Demo Data reset.
- **Book a Ride**: Dynamic live fare calculation as distance or vehicle type changes, full input validation, automatic highest-rated driver assignment, and automatic fallback to the FIFO Pending Queue when no compatible driver is free.
- **Passenger Management**: Auto-generated Passenger IDs (`PASS-1001`), duplicate phone prevention, search by ID/name/phone, edit records, and safe deletion protection if the passenger has existing rides.
- **Driver Management**: Auto-generated Driver IDs (`DRV-101`), `AVAILABLE` / `BUSY` / `OFFLINE` status tracking, status filter, search, add/edit/delete validation, and automatic pending-queue dispatch when a driver becomes `AVAILABLE`.
- **All Rides & Ride History**: Search by Ride ID/passenger/driver/location, filter by status (`BOOKED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `PENDING`, or `Active`), filter by vehicle type, sort with `Comparator<Ride>`, and execute validated lifecycle transitions (`Start Ride`, `Complete Ride`, `Cancel Ride`).
- **Pending Rides (FIFO Queue)**: View queued rides in exact First-In, First-Out order, inspect available drivers per category, process the queue, or cancel pending requests.
- **Reports & Analytics**: Revenue summary, average completed fare, most frequently used vehicle type, driver utilization percentage, status breakdown table, vehicle performance table, and Java2D revenue chart.
- **Local Persistence**: Automatically saves and reloads all collections using Java Serialization (`data/ride_booking_data.ser`).

---

## Technologies Used

| Technology | Purpose |
|---|---|
| **Java 17+ (SE)** | Core programming language |
| **Java Swing & AWT / Java2D** | Modern desktop GUI, `CardLayout`, `JTable`, custom rounded cards & charts |
| **Java Collection Framework** | In-memory storage, lookups, uniqueness checks, FIFO queuing, sorting |
| **Java Object Serialization** | Zero-setup local file persistence (`data/ride_booking_data.ser`) |

---

## Java Collection Framework Usage

| Collection | Where Used | Why It Was Chosen |
|---|---|---|
| `ArrayList<Ride>` | `DataStore.rides`, `RideService`, `RideHistoryPanel` | Maintains an ordered, dynamically resizable list of all rides for history display, filtering, iteration, and `Comparator` sorting. Unlike fixed-size arrays, it grows automatically as new rides are booked. |
| `HashMap<String, Passenger>` | `DataStore.passengers`, `PassengerService` | Maps each unique `passengerId` (key) to its `Passenger` object (value) for fast **O(1)** retrieval, updates, and existence checks during ride booking. |
| `HashMap<String, Driver>` | `DataStore.drivers`, `DriverService` | Maps each `driverId` to its `Driver` object for fast **O(1)** lookup and instant status updates (`AVAILABLE` ↔ `BUSY` ↔ `OFFLINE`). |
| `HashSet<String>` | `DataStore.rideIds`, `BookingService` | Stores all issued Ride IDs to guarantee uniqueness in **O(1)** average time and prevent duplicate ride IDs from ever entering the system. |
| `Queue<Ride>` (`LinkedList<Ride>`) | `DataStore.pendingQueue`, `BookingService`, `RideService`, `PendingRidePanel` | Stores unfulfilled ride requests when all drivers of a vehicle type are busy, ensuring fair **FIFO (First-In, First-Out)** assignment when a compatible driver becomes free. |
| `Comparator<Ride>` | `RideService` (`BY_NEWEST`, `BY_FARE_ASC`, `BY_FARE_DESC`, `BY_DISTANCE_ASC`, `BY_DISTANCE_DESC`) | Provides flexible, reusable sorting strategies for ride history without altering the natural ordering of `Ride`. Also used in `DriverService` to pick the highest-rated available driver. |

---

## OOP Concepts Demonstrated

- **Encapsulation**: All model fields in `Person`, `Passenger`, `Driver`, and `Ride` are `private`, accessed and modified through constructors, getters, and setters with service-layer validation.
- **Abstraction**: `Person` is an `abstract` class defining common identity fields and abstract behavioral contracts (`getRoleLabel()`, `getProfileSummary()`). Business logic is abstracted into dedicated service classes (`BookingService`, `RideService`, `DriverService`, `PassengerService`, `FareCalculator`).
- **Inheritance**: `Passenger` and `Driver` extend `Person`; `ValidationException` and `InvalidRideStateException` extend `BookingException`, which extends `Exception`.
- **Polymorphism**:
  - Method overriding: `Passenger` and `Driver` override `getRoleLabel()`, `getProfileSummary()`, and `toString()`.
  - Interface polymorphism: Multiple `Comparator<Ride>` implementations sort the same `List<Ride>` dynamically.
  - Swing rendering polymorphism: `RoundedPanel` and charts override `paintComponent(Graphics)`, and `StatusBadgeRenderer` overrides `getTableCellRendererComponent(...)`.
- **Exception Handling**: Custom checked exceptions (`BookingException`, `ValidationException`, `InvalidRideStateException`) plus `NumberFormatException` and `IOException` handling prevent crashes and display clear `JOptionPane` messages.

---

## System Architecture

```text
+---------------------------------------------------------------+
|                     Presentation Layer (UI)                   |
|  MainFrame, DashboardPanel, BookingPanel, PassengerPanel,     |
|  DriverPanel, RideHistoryPanel, PendingRidePanel, ReportsPanel|
+------------------------------+--------------------------------+
                               | calls methods / catches exceptions
                               v
+---------------------------------------------------------------+
|                     Service Layer (Logic)                     |
|  BookingService, RideService, DriverService,                  |
|  PassengerService, FareCalculator                             |
+------------------------------+--------------------------------+
                               | reads & mutates collections
                               v
+---------------------------------------------------------------+
|                  Data & Domain Layer (State)                  |
|  DataStore (ArrayList, HashMap, HashSet, Queue<LinkedList>)   |
|  Models: Person, Passenger, Driver, Ride, VehicleType,        |
|          RideStatus, DriverStatus                             |
+---------------------------------------------------------------+
```

---

## Project Folder Structure

```text
Ride booking system/
├── run.bat                                      # Windows 1-click compile & launch script
├── README.md                                    # Full project documentation
├── src/
│   └── com/ridebooking/
│       ├── Main.java                            # Entry point (Swing EDT)
│       ├── exception/
│       │   ├── BookingException.java            # Base custom exception
│       │   ├── ValidationException.java         # Input & duplicate validation errors
│       │   └── InvalidRideStateException.java   # Invalid status transitions & unsafe deletes
│       ├── model/
│       │   ├── Person.java                      # Abstract base class
│       │   ├── Passenger.java                   # Passenger entity
│       │   ├── Driver.java                      # Driver entity
│       │   ├── Ride.java                        # Ride entity
│       │   ├── VehicleType.java                 # Enum with base fare & per-km rates
│       │   ├── RideStatus.java                  # BOOKED, IN_PROGRESS, COMPLETED, CANCELLED, PENDING
│       │   └── DriverStatus.java                # AVAILABLE, BUSY, OFFLINE
│       ├── store/
│       │   └── DataStore.java                   # Central collections, demo data & serialization
│       ├── service/
│       │   ├── FareCalculator.java              # Fare calculation & INR formatting
│       │   ├── PassengerService.java            # Passenger CRUD & search
│       │   ├── DriverService.java               # Driver CRUD, filter & matching
│       │   ├── BookingService.java              # Ride booking & queue fallback
│       │   └── RideService.java                 # Transitions, FIFO dispatch, Comparator sort & reports
│       └── ui/
│           ├── Theme.java                       # Colors, fonts, RoundedPanel, StatCard, badges
│           ├── MainFrame.java                   # Sidebar navigation & CardLayout container
│           ├── DashboardPanel.java              # KPI cards, Java2D charts & recent rides
│           ├── BookingPanel.java                # Ride booking form & live fare preview
│           ├── PassengerPanel.java              # Passenger management UI
│           ├── DriverPanel.java                 # Driver management UI
│           ├── RideHistoryPanel.java            # All Rides search/filter/sort/actions
│           ├── PendingRidePanel.java            # FIFO pending queue UI
│           ├── ReportsPanel.java                # Analytics tables & revenue chart
│           └── AboutPanel.java                  # PBL project overview page
└── test/
    └── com/ridebooking/
        └── RideBookingSystemTest.java           # Automated verification suite
```

---

## Fare Calculation Formula

$$\text{Fare} = \text{Base Fare} + (\text{Distance in km} \times \text{Rate per km})$$

| Vehicle Type | Base Fare | Rate per KM | Example (10 km) |
|---|---:|---:|---:|
| **BIKE** | ₹20 | ₹8/km | ₹20 + (10 × ₹8) = **₹100** |
| **MINI** | ₹40 | ₹12/km | ₹40 + (10 × ₹12) = **₹160** |
| **SEDAN** | ₹60 | ₹15/km | ₹60 + (10 × ₹15) = **₹210** |
| **SUV** | ₹100 | ₹20/km | ₹100 + (10 × ₹20) = **₹300** |

---

## Ride Workflow

```text
[Book Ride]
    ├── Compatible AVAILABLE driver found ──> [BOOKED] (Driver = BUSY)
    │                                             ├── Start Ride ──> [IN_PROGRESS] ──> Complete Ride ──> [COMPLETED]
    │                                             │                                                        (Driver = AVAILABLE -> checks FIFO Queue)
    │                                             └── Cancel Ride ─> [CANCELLED]
    │                                                                (Driver = AVAILABLE -> checks FIFO Queue)
    └── No AVAILABLE driver found ──────────> [PENDING] (Added to Queue<Ride>)
                                                  ├── Compatible driver freed ──> [BOOKED] (Removed from Queue)
                                                  └── Cancel Pending Ride ──────> [CANCELLED] (Removed from Queue)
```

---

## How to Run the Application (Windows)

### Option 1: One-Click Batch Script
Double-click `run.bat` or run in Command Prompt / PowerShell:
```bat
run.bat
```

### Option 2: Manual Command Line (PowerShell)
```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
javac --release 17 -encoding UTF-8 -d out $files
java -cp out com.ridebooking.Main
```

> **Note:** Requires Java Development Kit (**JDK 17 or newer**) installed and added to `PATH`.

---

## Screenshots

*(Run the application locally to capture screenshots for your PBL report/presentation:)*
1. **Dashboard**: Summary KPI cards, Ride Status & Vehicle Category charts, and Recent Rides table.
2. **Book a Ride**: Live fare calculator, vehicle availability indicators, and confirmation receipt.
3. **Passengers & Drivers**: Searchable tables with status badges and add/edit/delete forms.
4. **All Rides & Pending Queue**: Multi-filter table, `Comparator` sorting, and FIFO queue processor.
5. **Reports**: Revenue metrics, breakdown tables, and revenue bar chart.

---

## Limitations

- Uses local serialized file storage (`data/ride_booking_data.ser`) instead of a relational database (by design for beginner portability).
- Distances are entered manually rather than fetched from live GPS/map APIs.
- Single-user desktop application without multi-device network sync.

---

## Future Enhancements

- Integrate JDBC with SQLite/MySQL for relational database storage.
- Add CSV/PDF receipt and report export.
- Support promo codes, surge pricing, and driver rating updates after ride completion.
- Add role-based login for Admin, Driver, and Passenger views.

---

## Viva Questions and Answers

1. **Why did you use `ArrayList<Ride>` instead of a normal array (`Ride[]`)?**
   Arrays have a fixed size once created, whereas `ArrayList<Ride>` resizes dynamically as new rides are booked and works seamlessly with `Collections` and `Comparator.sort()`.
2. **Why store passengers and drivers in `HashMap<String, ...>`?**
   `HashMap` stores key-value pairs (`ID -> Object`) and provides **O(1)** average-time lookup by ID without looping through every record.
3. **What is the role of `HashSet<String>` in your project?**
   `HashSet` enforces uniqueness of Ride IDs (`rideIds.add(id)` returns `false` if an ID already exists), preventing duplicate ride IDs.
4. **Why is `Queue<Ride>` implemented using `LinkedList`?**
   `LinkedList` implements Java's `Queue` interface and supports **FIFO (First-In, First-Out)** insertion (`offer`) and removal (`poll` / iterator removal) efficiently when drivers are busy.
5. **How does `Comparator` work in your Ride History panel?**
   `Comparator<Ride>` defines custom comparison rules (`BY_FARE_ASC`, `BY_FARE_DESC`, `BY_DISTANCE_ASC`, `BY_NEWEST`) passed to `list.sort(comparator)` so the user can sort rides dynamically.
6. **Where is Inheritance and Abstraction used?**
   `Person` is an `abstract` class holding shared fields (`id`, `name`, `phoneNumber`) and abstract methods (`getRoleLabel()`, `getProfileSummary()`), which `Passenger` and `Driver` inherit and override.
7. **Where is Polymorphism demonstrated?**
   `Passenger` and `Driver` override `Person` methods differently; `Comparator<Ride>` implementations swap sorting behavior at runtime; custom Swing panels override `paintComponent(Graphics)`.
8. **How do you prevent invalid ride status transitions?**
   `RideService` checks the current `RideStatus` before transitioning (`BOOKED -> IN_PROGRESS -> COMPLETED`) and throws `InvalidRideStateException` if an invalid step is attempted (e.g., completing a `BOOKED` ride without starting it).
9. **What happens if a passenger with past rides is deleted?**
   `PassengerService.deletePassenger()` checks `ArrayList<Ride>` for any rides belonging to that passenger and throws `InvalidRideStateException` to protect referential integrity.
10. **Why is GUI logic separated from Service classes?**
    Keeping validation and collection logic inside `service/` classes makes the code modular, testable without a GUI, and easy to maintain.
