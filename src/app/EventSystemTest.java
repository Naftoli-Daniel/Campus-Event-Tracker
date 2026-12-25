package app;
import model.*;
import service.*;
import storage.*;
import util.*;
import service.WaitlistManager;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Automated unit and integration test runner for the Campus Event Tracker.
 * Run this class directly to verify all core features and edge cases.
 */
public class EventSystemTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== Running Campus Event Tracker Test Suite ===\n");

        testRoleBasedAccessControl();
        testEventCategoryAndExportable();
        testCapacityAndWaitlistAutoPromotion();
        testDuplicateRegistrationBlocked();
        testCancelledEventBlocksSignups();
        testEditEventProtectsConfirmedSeats();
        testInputValidatorExceptions();
        testSearchAndCategoryFilter();
        testStorageSaveAndReload();
        testReportGeneratorStats();

        System.out.println("\n===============================================");
        System.out.printf("Results: %d passed, %d failed (Total: %d)%n",
                passed, failed, passed + failed);
        System.out.println("===============================================");
    }

    private static void check(String testName, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            System.out.println("[FAIL] " + testName);
        }
    }

    private static Organizer sampleOrganizer() {
        return new Organizer("ORG-001", "Naftoli Daniel Tesfaye", "naftoli@sit.edu", "Robotics Club");
    }

    private static Student sampleStudent(String id, String name) {
        return new Student(id, name, id.toLowerCase() + "@sit.edu", "Mechanical Engineering");
    }

    private static void testRoleBasedAccessControl() {
        EventManager manager = new EventManager();
        Student student = sampleStudent("SIT-001", "Thomas");
        boolean blocked = false;
        try {
            manager.createEvent(student, "EVT-900", "Unauthorized", "Desc", "2027-01-10 10:00", "Hall", 10);
        } catch (SecurityException e) {
            blocked = true;
        }
        check("Role-based access blocks students from creating events", blocked);
    }

    private static void testEventCategoryAndExportable() {
        Event event = new Event("EVT-101", "CAD Lab", "SolidWorks intro", "2027-01-15 14:00",
                "Lab 3", 20, sampleOrganizer(), EventCategory.WORKSHOP);
        boolean ok = event.getCategory() == EventCategory.WORKSHOP
                && event.toCsvRow().contains("WORKSHOP")
                && event.toReportLine().contains("EVT-101");
        check("EventCategory and Exportable formatting", ok);
    }

    private static void testCapacityAndWaitlistAutoPromotion() {
        EventManager manager = new EventManager();
        manager.createEvent(sampleOrganizer(), "EVT-201", "2-Seat Lab", "Desc", "2027-01-12 15:00", "Lab 1", 2);

        Student s1 = sampleStudent("SIT-1", "Thomas");
        Student s2 = sampleStudent("SIT-2", "Bekama");
        Student s3 = sampleStudent("SIT-3", "Barnaf");

        Registration r1 = manager.registerStudent("EVT-201", s1);
        Registration r2 = manager.registerStudent("EVT-201", s2);
        Registration r3 = manager.registerStudent("EVT-201", s3);

        boolean initialOk = r1.getStatus() == Registration.Status.CONFIRMED
                && r2.getStatus() == Registration.Status.CONFIRMED
                && r3.getStatus() == Registration.Status.WAITLISTED;

        Registration promoted = manager.cancelStudentRegistration("EVT-201", s1.getUserId());
        WaitlistManager wm = manager.getWaitlistManager("EVT-201");

        boolean promotedOk = promoted != null
                && promoted.getStudent().equals(s3)
                && promoted.getStatus() == Registration.Status.CONFIRMED
                && wm.getConfirmedCount() == 2
                && wm.getWaitlistCount() == 0;

        check("Capacity enforcement and FIFO waitlist auto-promotion", initialOk && promotedOk);
    }

    private static void testDuplicateRegistrationBlocked() {
        EventManager manager = new EventManager();
        manager.createEvent(sampleOrganizer(), "EVT-202", "Seminar", "Desc", "2027-01-14 10:00", "Hall A", 10);
        Student s1 = sampleStudent("SIT-1", "Thomas");
        manager.registerStudent("EVT-202", s1);

        boolean blocked = false;
        try {
            manager.registerStudent("EVT-202", s1);
        } catch (IllegalStateException e) {
            blocked = true;
        }
        check("Duplicate registration is blocked", blocked);
    }

    private static void testCancelledEventBlocksSignups() {
        EventManager manager = new EventManager();
        Organizer org = sampleOrganizer();
        manager.createEvent(org, "EVT-203", "Sports Day", "Desc", "2027-01-20 09:00", "Field", 50);
        manager.cancelEvent(org, "EVT-203");

        boolean blocked = false;
        try {
            manager.registerStudent("EVT-203", sampleStudent("SIT-1", "Bekama"));
        } catch (IllegalStateException e) {
            blocked = true;
        }
        check("Cancelled event rejects new student registrations", blocked);
    }

    private static void testEditEventProtectsConfirmedSeats() {
        EventManager manager = new EventManager();
        Organizer org = sampleOrganizer();
        manager.createEvent(org, "EVT-204", "Workshop", "Desc", "2027-01-22 13:00", "Room 102", 3);
        manager.registerStudent("EVT-204", sampleStudent("SIT-1", "Thomas"));
        manager.registerStudent("EVT-204", sampleStudent("SIT-2", "Bekama"));

        boolean blocked = false;
        try {
            manager.editEvent(org, "EVT-204", "Workshop", "2027-01-22 13:00", "Room 102", 1, EventCategory.WORKSHOP);
        } catch (IllegalArgumentException e) {
            blocked = true;
        }
        check("Editing capacity below confirmed count is rejected", blocked);
    }

    private static void testInputValidatorExceptions() {
        int caught = 0;
        try { InputValidator.validateNotEmpty("   ", "Title"); } catch (EventException e) { caught++; }
        try { InputValidator.validateEmail("not-an-email"); } catch (EventException e) { caught++; }
        try { InputValidator.validateCapacity(0); } catch (EventException e) { caught++; }
        try { InputValidator.validateFutureDateTime("2020-01-01 10:00"); } catch (EventException e) { caught++; }
        check("InputValidator throws EventException on invalid input", caught == 4);
    }

    private static void testSearchAndCategoryFilter() {
        EventManager manager = new EventManager();
        Organizer org = sampleOrganizer();
        manager.createEvent(org, "EVT-301", "Arduino Robotics", "Build bots", "2027-01-18 14:00", "Lab B", 15, EventCategory.WORKSHOP);
        manager.createEvent(org, "EVT-302", "Inter-Dept Football", "Match", "2027-01-19 16:00", "Stadium", 30, EventCategory.SPORTS);

        boolean ok = manager.searchEvents("arduino").size() == 1
                && manager.filterByCategory(EventCategory.SPORTS).size() == 1;
        check("Keyword search and category filtering", ok);
    }

    private static void testStorageSaveAndReload() {
        String testFolder = "test_data_tmp";
        try {
            EventManager original = new EventManager();
            Organizer org = sampleOrganizer();
            List<Student> students = new ArrayList<>();
            Student s1 = sampleStudent("SIT-10", "Thomas");
            Student s2 = sampleStudent("SIT-20", "Barnaf");
            students.add(s1);
            students.add(s2);

            original.createEvent(org, "EVT-401", "Java Hackathon", "Coding sprint",
                    "2027-02-01 09:00", "Innovation Hub", 1, EventCategory.COMPETITION);
            original.registerStudent("EVT-401", s1);
            original.registerStudent("EVT-401", s2);

            StorageManager storage = new StorageManager(testFolder);
            storage.saveAll(original, students);

            EventManager reloaded = new EventManager();
            List<Student> reloadedStudents = new ArrayList<>();
            boolean loaded = storage.loadAll(reloaded, reloadedStudents);
            WaitlistManager wm = reloaded.getWaitlistManager("EVT-401");

            boolean ok = loaded
                    && reloaded.getEventById("EVT-401") != null
                    && reloaded.getEventById("EVT-401").getCategory() == EventCategory.COMPETITION
                    && wm.getConfirmedCount() == 1
                    && wm.getWaitlistCount() == 1
                    && reloadedStudents.size() == 2;
            check("CSV StorageManager save and reload preserves events and waitlist", ok);
        } catch (Exception e) {
            check("CSV StorageManager save and reload preserves events and waitlist", false);
        } finally {
            deleteFolder(new File(testFolder));
        }
    }

    private static void testReportGeneratorStats() {
        EventManager manager = new EventManager();
        manager.createEvent(sampleOrganizer(), "EVT-501", "AI Talk", "Desc",
                "2027-02-05 11:00", "Auditorium", 4, EventCategory.SEMINAR);
        manager.registerStudent("EVT-501", sampleStudent("SIT-1", "Bekama"));
        manager.registerStudent("EVT-501", sampleStudent("SIT-2", "Barnaf"));

        ReportGenerator generator = new ReportGenerator(manager, "test_reports_tmp");
        try {
            String sheet = generator.buildEventAttendanceSheet("EVT-501");
            boolean ok = Math.abs(generator.getOverallFillRate() - 50.0) < 0.01
                    && sheet.contains("Bekama")
                    && sheet.contains("AI Talk");
            check("ReportGenerator fill rate calculation and attendance sheet", ok);
        } catch (EventException e) {
            check("ReportGenerator fill rate calculation and attendance sheet", false);
        } finally {
            deleteFolder(new File("test_reports_tmp"));
        }
    }

    private static void deleteFolder(File folder) {
        if (!folder.exists()) {
            return;
        }
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
        folder.delete();
    }
}