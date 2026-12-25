# SIT Campus Event Tracker

A Java desktop application built for managing campus workshops, seminars, club meetings, and competitions at Shaggar Institute of Technology (SIT). It replaces manual sign-up sheets with role-based event management, automatic FIFO waitlist promotion, persistent CSV storage, and printable attendance reports.

## Key Features
- **Role-Based Access Control:** Switch between Organizer (create, edit, and cancel events) and Student (browse, register, cancel, and view personal schedule) views.
- **Seat Enforcement & FIFO Waitlist:** Prevents overbooking and duplicate sign-ups; automatically promotes the first student in line when a confirmed attendee cancels.
- **Desktop GUI (Java Swing):** Split-pane interface with live keyword search, category filtering, student onboarding, and real-time roster updates.
- **Persistent CSV Storage:** Automatically saves and reloads events, students, and waitlist order inside the `data/` folder.
- **Reports & Statistics:** Calculates campus-wide seat fill rates and exports printable `.txt` attendance sheets to `reports/`.
- **Automated Verification:** Includes a 10-test suite (`app.EventSystemTest`) covering permissions, edge cases, validation, persistence, and reporting.

## Project Package Structure
```text
src/
├── app/
│   ├── Main.java              # Application entry point (Swing GUI & --console mode)
│   └── EventSystemTest.java   # Automated 10-case unit and integration test suite
├── model/
│   ├── User.java              # Abstract base class for system users
│   ├── Student.java           # Student user subclass
│   ├── Organizer.java         # Organizer user subclass with management permissions
│   ├── Event.java             # Campus event model implementing Exportable
│   ├── EventCategory.java     # Enum for event categories
│   ├── Registration.java      # Links a Student to an Event with status tracking
│   └── Exportable.java        # Interface for CSV and report formatting
├── service/
│   ├── EventManager.java      # Core event CRUD, search, filtering, and access control
│   ├── WaitlistManager.java   # Seat limits, duplicate checks, and FIFO Queue promotion
│   └── ReportGenerator.java   # Occupancy statistics and .txt attendance sheet export
├── storage/
│   └── StorageManager.java    # CSV read/write persistence for events, users, and rosters
├── ui/
│   └── CampusEventGUI.java    # Java Swing desktop interface
└── util/
    ├── EventException.java    # Custom checked exception for domain/validation errors
    └── InputValidator.java    # Validation for emails, capacities, and future dates
```

## How to Run
1. Open the project in IntelliJ IDEA (JDK 17+).
2. **Launch the Desktop App:** Run `src/app/Main.java`.
   *(Pass `--console` as a program argument to run the terminal menu instead.)*
3. **Run Automated Tests:** Run `src/app/EventSystemTest.java` to verify all 10 checks pass.

## Team Members & Contributions
- **Naftoli Daniel Tesfaye** — Core architecture, `EventManager` integration, `CampusEventGUI`, `EventSystemTest`, package refactoring
- **Thomas Hailemichael Gebreamlak** (`SIT-ST-2029-00185`) — `StorageManager` CSV persistence, `Event` export implementation
- **Bekama Regasa Negewo** (`SIT-ST-2029-00040`) — Custom `EventException`, `InputValidator`
- **Barnaf Tariku Humnessa** (`SIT-ST-2029-00007`) — `Exportable` interface, `EventCategory` enum, `ReportGenerator`