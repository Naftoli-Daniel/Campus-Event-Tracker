package service;

import model.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages campus events, organizer permissions, searching, filtering, and registrations.
 */
public class EventManager {
    private final Map<String, Event> events;
    private final Map<String, WaitlistManager> waitlistManagers;
    private int registrationCounter;

    public EventManager() {
        this.events = new LinkedHashMap<>();
        this.waitlistManagers = new LinkedHashMap<>();
        this.registrationCounter = 1;
    }

    public Event createEvent(User user, String eventId, String title, String description,
                             String dateTime, String location, int capacity) {
        return createEvent(user, eventId, title, description, dateTime, location, capacity, EventCategory.OTHER);
    }

    public Event createEvent(User user, String eventId, String title, String description,
                             String dateTime, String location, int capacity, EventCategory category) {
        if (user == null || !user.canManageEvents() || !(user instanceof Organizer)) {
            throw new SecurityException("Access denied: only organizers can create events.");
        }
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Event ID cannot be empty.");
        }
        String cleanId = eventId.trim();
        if (events.containsKey(cleanId)) {
            throw new IllegalArgumentException("An event with ID '" + cleanId + "' already exists.");
        }

        Event event = new Event(cleanId, title, description, dateTime, location, capacity, (Organizer) user, category);
        events.put(cleanId, event);
        waitlistManagers.put(cleanId, new WaitlistManager(event));
        return event;
    }

    public void editEvent(User user, String eventId, String newTitle, String newDateTime,
                          String newLocation, int newCapacity, EventCategory newCategory) {
        if (user == null || !user.canManageEvents()) {
            throw new SecurityException("Access denied: only organizers can edit events.");
        }
        Event event = events.get(eventId);
        WaitlistManager wm = waitlistManagers.get(eventId);
        if (event == null || wm == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        if (newCapacity < wm.getConfirmedCount()) {
            throw new IllegalArgumentException(
                    "Capacity cannot be smaller than the " + wm.getConfirmedCount() + " already confirmed students.");
        }
        event.updateDetails(newTitle, newDateTime, newLocation, newCapacity, newCategory);
    }

    public void cancelEvent(User user, String eventId) {
        if (user == null || !user.canManageEvents()) {
            throw new SecurityException("Access denied: only organizers can cancel events.");
        }
        Event event = events.get(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        event.cancel();
    }

    public Event getEventById(String eventId) {
        return events.get(eventId);
    }

    public WaitlistManager getWaitlistManager(String eventId) {
        return waitlistManagers.get(eventId);
    }

    public List<Event> getAllEvents() {
        return new ArrayList<>(events.values());
    }

    public List<Event> searchEvents(String keyword) {
        List<Event> matches = new ArrayList<>();
        if (keyword == null || keyword.isBlank()) {
            return getAllEvents();
        }
        String lower = keyword.trim().toLowerCase();
        for (Event event : events.values()) {
            if (event.getTitle().toLowerCase().contains(lower)
                    || event.getDescription().toLowerCase().contains(lower)
                    || event.getLocation().toLowerCase().contains(lower)
                    || event.getEventId().toLowerCase().contains(lower)
                    || event.getCategory().getLabel().toLowerCase().contains(lower)) {
                matches.add(event);
            }
        }
        return matches;
    }

    public List<Event> filterByCategory(EventCategory category) {
        if (category == null) {
            return getAllEvents();
        }
        List<Event> matches = new ArrayList<>();
        for (Event event : events.values()) {
            if (event.getCategory() == category) {
                matches.add(event);
            }
        }
        return matches;
    }

    public Registration registerStudent(String eventId, Student student) {
        WaitlistManager manager = waitlistManagers.get(eventId);
        if (manager == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        String regId = String.format("REG-%03d", registrationCounter);
        Registration registration = manager.registerStudent(student, regId);
        registrationCounter++;
        return registration;
    }

    public Registration cancelStudentRegistration(String eventId, String studentId) {
        WaitlistManager manager = waitlistManagers.get(eventId);
        if (manager == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        return manager.cancelRegistration(studentId);
    }

    /**
     * Returns all active (confirmed or waitlisted) registrations for a specific student.
     */
    public List<Registration> getRegistrationsForStudent(String studentId) {
        List<Registration> results = new ArrayList<>();
        if (studentId == null || studentId.isBlank()) {
            return results;
        }
        for (WaitlistManager wm : waitlistManagers.values()) {
            for (Registration reg : wm.getConfirmedRegistrations()) {
                if (reg.getStudent().getUserId().equalsIgnoreCase(studentId.trim())) {
                    results.add(reg);
                }
            }
            for (Registration reg : wm.getWaitlistedRegistrations()) {
                if (reg.getStudent().getUserId().equalsIgnoreCase(studentId.trim())) {
                    results.add(reg);
                }
            }
        }
        return results;
    }

    /**
     * Suggests the next unused event ID such as EVT-104.
     */
    public String generateNextEventId() {
        int nextNum = 101;
        while (events.containsKey("EVT-" + nextNum)) {
            nextNum++;
        }
        return "EVT-" + nextNum;
    }

    public void printAllEvents() {
        if (events.isEmpty()) {
            System.out.println("No campus events scheduled yet.");
            return;
        }
        System.out.println("\n--- Campus Events ---");
        for (Event event : events.values()) {
            WaitlistManager manager = waitlistManagers.get(event.getEventId());
            System.out.println(event);
            System.out.printf("    Seats: %d/%d filled | Waitlist: %d%n",
                    manager.getConfirmedCount(), event.getCapacity(), manager.getWaitlistCount());
        }
    }
}