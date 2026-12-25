package app;

import model.*;
import service.EventManager;
import service.ReportGenerator;
import service.WaitlistManager;
import storage.StorageManager;
import ui.CampusEventGUI;
import util.EventException;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Entry point for the SIT Campus Event Tracker.
 * Launches the desktop Swing app by default, or the console menu with --console.
 */
public class Main {
    public static void main(String[] args) {
        Organizer naftoli = new Organizer(
                "ORG-001",
                "Naftoli Daniel Tesfaye",
                "naftoli@sit.edu",
                "Mechanical Engineering & Robotics Club"
        );

        List<Student> students = new ArrayList<>();
        students.add(new Student(
                "SIT-ST-2029-00185",
                "Thomas Hailemichael Gebreamlak",
                "thomas@sit.edu",
                "Mechanical Engineering"
        ));
        students.add(new Student(
                "SIT-ST-2029-00040",
                "Bekama Regasa Negewo",
                "bekama@sit.edu",
                "Mechanical Engineering"
        ));
        students.add(new Student(
                "SIT-ST-2029-00007",
                "Barnaf Tariku Humnessa",
                "barnaf@sit.edu",
                "Mechanical Engineering"
        ));

        EventManager manager = new EventManager();
        StorageManager storage = new StorageManager();

        boolean loaded = false;
        try {
            loaded = storage.loadAll(manager, students);
        } catch (EventException e) {
            System.out.println("Note: could not load previous data (" + e.getMessage() + "). Starting fresh.");
        }

        if (!loaded) {
            seedDefaultEvents(manager, naftoli);
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("--console")) {
            runConsoleMode(manager, storage, naftoli, students);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception ignored) {
                // Fall back to default Swing theme if Nimbus is unavailable
            }
            CampusEventGUI gui = new CampusEventGUI(manager, storage, naftoli, students);
            gui.setVisible(true);
        });
    }

    private static void seedDefaultEvents(EventManager manager, Organizer naftoli) {
        manager.createEvent(
                naftoli,
                "EVT-101",
                "SIT Robotics Prototyping Workshop",
                "Hands-on Arduino and servo control session.",
                "2027-01-15 14:00",
                "Lab Block B - Room 204",
                2,
                EventCategory.WORKSHOP
        );
        manager.createEvent(
                naftoli,
                "EVT-102",
                "Aviation & Mechanical Career Talk",
                "Industry Q&A on aerospace and mechanical engineering careers.",
                "2027-01-20 10:00",
                "Main Auditorium",
                50,
                EventCategory.SEMINAR
        );
        manager.createEvent(
                naftoli,
                "EVT-103",
                "SIT CAD Design Challenge",
                "Team competition to model a compact mechanical gripper.",
                "2027-01-25 15:30",
                "Engineering Lab 3",
                15,
                EventCategory.COMPETITION
        );
    }

    private static void runConsoleMode(EventManager manager, StorageManager storage,
                                       Organizer naftoli, List<Student> students) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n==========================================");
            System.out.println("    SIT CAMPUS EVENT TRACKER (CONSOLE)    ");
            System.out.println("==========================================");
            System.out.println("1. View All Campus Events");
            System.out.println("2. Register a Student");
            System.out.println("3. Cancel a Registration");
            System.out.println("4. View Event Roster & Waitlist");
            System.out.println("5. View Campus Summary Stats");
            System.out.println("0. Save & Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    manager.printAllEvents();
                    break;
                case "2":
                    manager.printAllEvents();
                    System.out.print("Event ID: ");
                    String regEventId = scanner.nextLine().trim();
                    for (int i = 0; i < students.size(); i++) {
                        System.out.println((i + 1) + ". " + students.get(i));
                    }
                    System.out.print("Select student number: ");
                    try {
                        int idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
                        Registration reg = manager.registerStudent(regEventId, students.get(idx));
                        System.out.println("Result: " + reg);
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    break;
                case "3":
                    System.out.print("Event ID: ");
                    String cancelEventId = scanner.nextLine().trim();
                    System.out.print("Student ID: ");
                    String studentId = scanner.nextLine().trim();
                    try {
                        Registration promoted = manager.cancelStudentRegistration(cancelEventId, studentId);
                        System.out.println("Registration cancelled.");
                        if (promoted != null) {
                            System.out.println("Auto-promoted: " + promoted);
                        }
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    break;
                case "4":
                    System.out.print("Event ID: ");
                    WaitlistManager wm = manager.getWaitlistManager(scanner.nextLine().trim());
                    if (wm == null) {
                        System.out.println("Event not found.");
                    } else {
                        wm.printRoster();
                    }
                    break;
                case "5":
                    System.out.println(new ReportGenerator(manager).buildCampusSummary());
                    break;
                case "0":
                    try {
                        storage.saveAll(manager, students);
                        System.out.println("Data saved. Goodbye!");
                    } catch (EventException e) {
                        System.out.println("Warning: " + e.getMessage());
                    }
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }
}