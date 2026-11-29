import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages campus events, organizer permissions, searching, and registration routing.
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

    /**
     * Creates and stores a new event if the user has organizer permissions.
     */
    public Event createEvent(User user, String eventId, String title, String description,
                             String dateTime, String location, int capacity) {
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

        Event event = new Event(cleanId, title, description, dateTime, location, capacity, (Organizer) user);
        events.put(cleanId, event);
        waitlistManagers.put(cleanId, new WaitlistManager(event));
        return event;
    }

    /**
     * Cancels an existing event if the user has organizer permissions.
     */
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

    /**
     * Searches events by keyword across title, description, and location.
     */
    public List<Event> searchEvents(String keyword) {
        List<Event> matches = new ArrayList<>();
        if (keyword == null || keyword.isBlank()) {
            return matches;
        }
        String lower = keyword.trim().toLowerCase();
        for (Event event : events.values()) {
            if (event.getTitle().toLowerCase().contains(lower)
                    || event.getDescription().toLowerCase().contains(lower)
                    || event.getLocation().toLowerCase().contains(lower)) {
                matches.add(event);
            }
        }
        return matches;
    }

    /**
     * Registers a student for the given event (confirmed or waitlisted automatically).
     */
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

    /**
     * Cancels a student's registration and returns any waitlisted registration that was promoted.
     */
    public Registration cancelStudentRegistration(String eventId, String studentId) {
        WaitlistManager manager = waitlistManagers.get(eventId);
        if (manager == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        return manager.cancelRegistration(studentId);
    }

    /**
     * Prints all campus events with live seat and waitlist counts.
     */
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