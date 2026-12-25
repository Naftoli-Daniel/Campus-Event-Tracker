package storage;

import model.*;
import service.EventManager;
import service.WaitlistManager;
import util.EventException;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles saving and loading events, students, and registrations using CSV files.
 */
public class StorageManager {
    private final File dataDir;

    public StorageManager() {
        this("data");
    }

    public StorageManager(String folderName) {
        this.dataDir = new File(folderName);
    }

    /**
     * Saves all events, students, and registrations into CSV files.
     */
    public void saveAll(EventManager manager, List<Student> students) throws EventException {
        if (!dataDir.exists() && !dataDir.mkdirs()) {
            throw new EventException("Could not create data folder: " + dataDir.getPath());
        }

        try {
            saveEvents(manager);
            saveStudents(students);
            saveRegistrations(manager);
        } catch (IOException e) {
            throw new EventException("Failed to save project data: " + e.getMessage(), e);
        }
    }

    /**
     * Loads saved data back into the EventManager and student list.
     * Returns true if saved files were found and loaded, or false on first run.
     */
    public boolean loadAll(EventManager manager, List<Student> students) throws EventException {
        File eventsFile = new File(dataDir, "events.csv");
        if (!eventsFile.exists()) {
            return false;
        }

        try {
            loadStudents(students);
            Set<String> cancelledIds = loadEvents(manager);
            loadRegistrations(manager, students);

            // Re-apply cancelled status after registrations are restored
            for (String eventId : cancelledIds) {
                Event event = manager.getEventById(eventId);
                if (event != null) {
                    event.cancel();
                }
            }
            return true;
        } catch (IOException e) {
            throw new EventException("Failed to load saved data: " + e.getMessage(), e);
        }
    }

    private void saveEvents(EventManager manager) throws IOException {
        File file = new File(dataDir, "events.csv");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("eventId,title,description,dateTime,location,capacity,orgId,orgName,orgEmail,orgClub,category,cancelled");
            writer.newLine();
            for (Event event : manager.getAllEvents()) {
                writer.write(event.toCsvRow());
                writer.newLine();
            }
        }
    }

    private void saveStudents(List<Student> students) throws IOException {
        File file = new File(dataDir, "students.csv");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("studentId,fullName,email,department");
            writer.newLine();
            for (Student s : students) {
                writer.write(clean(s.getUserId()) + ","
                        + clean(s.getFullName()) + ","
                        + clean(s.getEmail()) + ","
                        + clean(s.getDepartment()));
                writer.newLine();
            }
        }
    }

    private void saveRegistrations(EventManager manager) throws IOException {
        File file = new File(dataDir, "registrations.csv");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("eventId,studentId,status");
            writer.newLine();

            for (Event event : manager.getAllEvents()) {
                WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
                if (wm == null) {
                    continue;
                }
                // Write confirmed students first, then waitlisted students in FIFO order
                for (Registration reg : wm.getConfirmedRegistrations()) {
                    writer.write(clean(event.getEventId()) + ","
                            + clean(reg.getStudent().getUserId()) + ",CONFIRMED");
                    writer.newLine();
                }
                for (Registration reg : wm.getWaitlistedRegistrations()) {
                    writer.write(clean(event.getEventId()) + ","
                            + clean(reg.getStudent().getUserId()) + ",WAITLISTED");
                    writer.newLine();
                }
            }
        }
    }

    private void loadStudents(List<Student> students) throws IOException {
        File file = new File(dataDir, "students.csv");
        if (!file.exists()) {
            return;
        }

        Set<String> existingIds = new HashSet<>();
        for (Student s : students) {
            existingIds.add(s.getUserId().toLowerCase());
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine(); // skip header
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 4) {
                    continue;
                }
                String id = parts[0].trim();
                if (!existingIds.contains(id.toLowerCase())) {
                    students.add(new Student(id, parts[1].trim(), parts[2].trim(), parts[3].trim()));
                    existingIds.add(id.toLowerCase());
                }
            }
        }
    }

    private Set<String> loadEvents(EventManager manager) throws IOException {
        Set<String> cancelledIds = new HashSet<>();
        File file = new File(dataDir, "events.csv");

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine(); // skip header
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 12) {
                    continue;
                }

                String eventId = parts[0].trim();
                String title = parts[1].trim();
                String description = parts[2].trim();
                String dateTime = parts[3].trim();
                String location = parts[4].trim();
                int capacity = Integer.parseInt(parts[5].trim());

                Organizer organizer = new Organizer(
                        parts[6].trim(),
                        parts[7].trim(),
                        parts[8].trim(),
                        parts[9].trim()
                );

                EventCategory category;
                try {
                    category = EventCategory.valueOf(parts[10].trim());
                } catch (IllegalArgumentException e) {
                    category = EventCategory.OTHER;
                }

                boolean cancelled = Boolean.parseBoolean(parts[11].trim());
                if (manager.getEventById(eventId) == null) {
                    manager.createEvent(organizer, eventId, title, description, dateTime, location, capacity, category);
                }
                if (cancelled) {
                    cancelledIds.add(eventId);
                }
            }
        }
        return cancelledIds;
    }

    private void loadRegistrations(EventManager manager, List<Student> students) throws IOException {
        File file = new File(dataDir, "registrations.csv");
        if (!file.exists()) {
            return;
        }

        Map<String, Student> studentMap = new HashMap<>();
        for (Student s : students) {
            studentMap.put(s.getUserId().toLowerCase(), s);
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine(); // skip header
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 2) {
                    continue;
                }
                String eventId = parts[0].trim();
                String studentId = parts[1].trim().toLowerCase();
                Student student = studentMap.get(studentId);

                if (student != null && manager.getEventById(eventId) != null) {
                    WaitlistManager wm = manager.getWaitlistManager(eventId);
                    if (wm != null && !wm.isStudentRegistered(student.getUserId())) {
                        manager.registerStudent(eventId, student);
                    }
                }
            }
        }
    }

    private String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(",", ";").replace("\n", " ").replace("\r", " ").trim();
    }
}