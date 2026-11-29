import java.util.List;
import java.util.Scanner;

/**
 * Entry point and interactive console menu for the Campus Event Tracker.
 */
public class Main {
    public static void main(String[] args) {
        Organizer naftoli = new Organizer(
                "ORG-001",
                "Naftoli Daniel Tesfaye",
                "naftoli@sit.edu",
                "Mechanical Engineering & Robotics Club"
        );
        Student thomas = new Student(
                "SIT-ST-2029-00185",
                "Thomas Hailemichael Gebreamlak",
                "thomas@sit.edu",
                "Mechanical Engineering"
        );
        Student bekama = new Student(
                "SIT-ST-2029-00040",
                "Bekama Regasa Negewo",
                "bekama@sit.edu",
                "Mechanical Engineering"
        );
        Student barnaf = new Student(
                "SIT-ST-2029-00007",
                "Barnaf Tariku Humnessa",
                "barnaf@sit.edu",
                "Mechanical Engineering"
        );

        EventManager manager = new EventManager();
        manager.createEvent(
                naftoli,
                "EVT-101",
                "SIT Robotics Prototyping Workshop",
                "Hands-on Arduino and servo control session.",
                "2026-12-05 14:00",
                "Lab Block B - Room 204",
                2
        );
        manager.createEvent(
                naftoli,
                "EVT-102",
                "Aviation & Mechanical Career Talk",
                "Industry Q&A on aerospace and mechanical engineering careers.",
                "2026-12-10 10:00",
                "Main Auditorium",
                50
        );

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n==========================================");
            System.out.println("       SIT CAMPUS EVENT TRACKER");
            System.out.println("==========================================");
            System.out.println("1. Run Full Demo Walkthrough (For Screenshots)");
            System.out.println("2. View All Campus Events");
            System.out.println("3. Create a New Event (Organizer)");
            System.out.println("4. Register a Student for an Event");
            System.out.println("5. Cancel a Student Registration");
            System.out.println("6. View Event Roster & Waitlist");
            System.out.println("7. Search Events by Keyword");
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    runAutomatedDemo(naftoli, thomas, bekama, barnaf);
                    break;
                case "2":
                    manager.printAllEvents();
                    break;
                case "3":
                    handleCreateEvent(scanner, manager, naftoli);
                    break;
                case "4":
                    handleRegister(scanner, manager, new Student[]{thomas, bekama, barnaf});
                    break;
                case "5":
                    handleCancel(scanner, manager);
                    break;
                case "6":
                    System.out.print("Enter Event ID (e.g., EVT-101): ");
                    String rosterId = scanner.nextLine().trim();
                    WaitlistManager wm = manager.getWaitlistManager(rosterId);
                    if (wm == null) {
                        System.out.println("Event not found.");
                    } else {
                        wm.printRoster();
                    }
                    break;
                case "7":
                    System.out.print("Enter search keyword: ");
                    String keyword = scanner.nextLine().trim();
                    List<Event> results = manager.searchEvents(keyword);
                    if (results.isEmpty()) {
                        System.out.println("No matching events found.");
                    } else {
                        System.out.println("Matching Events:");
                        for (Event e : results) {
                            System.out.println("  - " + e);
                        }
                    }
                    break;
                case "0":
                    running = false;
                    System.out.println("Exiting Campus Event Tracker. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Please choose 0-7.");
            }
        }
        scanner.close();
    }

    /**
     * Runs a clean end-to-end test covering permissions, registration, waitlist, and promotion.
     */
    private static void runAutomatedDemo(Organizer naftoli, Student thomas, Student bekama, Student barnaf) {
        System.out.println("\n========== AUTOMATED SYSTEM DEMO ==========");
        EventManager demoManager = new EventManager();

        // 1. Role-based permission check
        System.out.println("\n[Step 1] Testing Role-Based Access Control...");
        try {
            demoManager.createEvent(thomas, "EVT-999", "Unauthorized Event", "Test", "TBA", "TBA", 10);
        } catch (SecurityException e) {
            System.out.println("Blocked as expected -> " + e.getMessage());
        }

        // 2. Organizer creates an event with capacity = 2
        System.out.println("\n[Step 2] Organizer Creating 2-Seat Workshop...");
        Event workshop = demoManager.createEvent(
                naftoli,
                "EVT-201",
                "Mechatronics & CAD Bootcamp",
                "Limited-seat lab prototyping session.",
                "2026-12-08 15:00",
                "Engineering Lab 3",
                2
        );
        System.out.println("Created -> " + workshop);

        // 3. Register 2 students (fills capacity)
        System.out.println("\n[Step 3] Registering Thomas and Bekama (2 seats available)...");
        System.out.println(demoManager.registerStudent("EVT-201", thomas));
        System.out.println(demoManager.registerStudent("EVT-201", bekama));

        // 4. Duplicate registration check
        System.out.println("\n[Step 4] Testing Duplicate Registration Protection...");
        try {
            demoManager.registerStudent("EVT-201", thomas);
        } catch (IllegalStateException e) {
            System.out.println("Blocked as expected -> " + e.getMessage());
        }

        // 5. Register 3rd student (goes to FIFO waitlist)
        System.out.println("\n[Step 5] Registering Barnaf (Event Full -> Waitlist)...");
        System.out.println(demoManager.registerStudent("EVT-201", barnaf));
        demoManager.getWaitlistManager("EVT-201").printRoster();

        // 6. Cancel Thomas -> automatic promotion of Barnaf
        System.out.println("\n[Step 6] Cancelling Thomas's Registration (Triggering Auto-Promotion)...");
        Registration promoted = demoManager.cancelStudentRegistration("EVT-201", thomas.getUserId());
        if (promoted != null) {
            System.out.println("AUTO-PROMOTED FROM WAITLIST -> " + promoted);
        }
        demoManager.getWaitlistManager("EVT-201").printRoster();
        System.out.println("\n========== DEMO COMPLETE ==========");
    }

    private static void handleCreateEvent(Scanner scanner, EventManager manager, Organizer organizer) {
        try {
            System.out.print("Event ID (e.g., EVT-103): ");
            String id = scanner.nextLine().trim();
            System.out.print("Title: ");
            String title = scanner.nextLine().trim();
            System.out.print("Description: ");
            String desc = scanner.nextLine().trim();
            System.out.print("Date & Time (e.g., 2026-12-12 14:00): ");
            String dateTime = scanner.nextLine().trim();
            System.out.print("Location: ");
            String location = scanner.nextLine().trim();
            System.out.print("Seat Capacity: ");
            int capacity = Integer.parseInt(scanner.nextLine().trim());

            Event created = manager.createEvent(organizer, id, title, desc, dateTime, location, capacity);
            System.out.println("Event created successfully: " + created);
        } catch (NumberFormatException e) {
            System.out.println("Invalid capacity: please enter a whole number.");
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleRegister(Scanner scanner, EventManager manager, Student[] students) {
        manager.printAllEvents();
        System.out.print("\nEnter Event ID to register for: ");
        String eventId = scanner.nextLine().trim();

        System.out.println("Select Student:");
        for (int i = 0; i < students.length; i++) {
            System.out.println((i + 1) + ". " + students[i]);
        }
        System.out.print("Choice (1-" + students.length + "): ");
        try {
            int idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
            if (idx < 0 || idx >= students.length) {
                System.out.println("Invalid student selection.");
                return;
            }
            Registration reg = manager.registerStudent(eventId, students[idx]);
            System.out.println("Registration result: " + reg);
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleCancel(Scanner scanner, EventManager manager) {
        System.out.print("Enter Event ID: ");
        String eventId = scanner.nextLine().trim();
        System.out.print("Enter Student ID (e.g., SIT-ST-2029-00185): ");
        String studentId = scanner.nextLine().trim();

        try {
            Registration promoted = manager.cancelStudentRegistration(eventId, studentId);
            System.out.println("Registration cancelled for student " + studentId + ".");
            if (promoted != null) {
                System.out.println("Auto-promoted from waitlist: " + promoted);
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}