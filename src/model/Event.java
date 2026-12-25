package model;

import java.util.Objects;

/**
 * Represents a campus event with a category, fixed seat capacity, and organizer.
 */
public class Event implements Exportable {
    private String eventId;
    private String title;
    private String description;
    private String dateTime;
    private String location;
    private int capacity;
    private Organizer organizer;
    private EventCategory category;
    private boolean cancelled;

    public Event(String eventId, String title, String description, String dateTime,
                 String location, int capacity, Organizer organizer) {
        this(eventId, title, description, dateTime, location, capacity, organizer, EventCategory.OTHER);
    }

    public Event(String eventId, String title, String description, String dateTime,
                 String location, int capacity, Organizer organizer, EventCategory category) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Event ID cannot be empty.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Event title cannot be empty.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Event capacity must be greater than zero.");
        }
        if (organizer == null) {
            throw new IllegalArgumentException("Event must have a valid organizer.");
        }

        this.eventId = eventId.trim();
        this.title = title.trim();
        this.description = (description == null) ? "" : description.trim();
        this.dateTime = (dateTime == null || dateTime.isBlank()) ? "TBA" : dateTime.trim();
        this.location = (location == null || location.isBlank()) ? "TBA" : location.trim();
        this.capacity = capacity;
        this.organizer = organizer;
        this.category = (category == null) ? EventCategory.OTHER : category;
        this.cancelled = false;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getDateTime() {
        return dateTime;
    }

    public String getLocation() {
        return location;
    }

    public int getCapacity() {
        return capacity;
    }

    public Organizer getOrganizer() {
        return organizer;
    }

    public EventCategory getCategory() {
        return category;
    }

    public void setCategory(EventCategory category) {
        if (category != null) {
            this.category = category;
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void updateDetails(String newTitle, String newDateTime, String newLocation, int newCapacity) {
        updateDetails(newTitle, newDateTime, newLocation, newCapacity, this.category);
    }

    public void updateDetails(String newTitle, String newDateTime, String newLocation,
                              int newCapacity, EventCategory newCategory) {
        if (cancelled) {
            throw new IllegalStateException("Cannot edit a cancelled event.");
        }
        if (newTitle != null && !newTitle.isBlank()) {
            this.title = newTitle.trim();
        }
        if (newDateTime != null && !newDateTime.isBlank()) {
            this.dateTime = newDateTime.trim();
        }
        if (newLocation != null && !newLocation.isBlank()) {
            this.location = newLocation.trim();
        }
        if (newCapacity > 0) {
            this.capacity = newCapacity;
        }
        if (newCategory != null) {
            this.category = newCategory;
        }
    }

    public void cancel() {
        this.cancelled = true;
    }

    private String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(",", ";").replace("\n", " ").replace("\r", " ").trim();
    }

    @Override
    public String toCsvRow() {
        return clean(eventId) + ","
                + clean(title) + ","
                + clean(description) + ","
                + clean(dateTime) + ","
                + clean(location) + ","
                + capacity + ","
                + clean(organizer.getUserId()) + ","
                + clean(organizer.getFullName()) + ","
                + clean(organizer.getEmail()) + ","
                + clean(organizer.getOrganization()) + ","
                + category.name() + ","
                + cancelled;
    }

    @Override
    public String toReportLine() {
        String status = cancelled ? "CANCELLED" : "ACTIVE";
        return String.format("%-8s | %-32s | %-12s | %-16s | %s",
                eventId, title, category.getLabel(), dateTime, status);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Event)) {
            return false;
        }
        Event other = (Event) obj;
        return Objects.equals(eventId, other.eventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId);
    }

    @Override
    public String toString() {
        String status = cancelled ? "CANCELLED" : "ACTIVE";
        return String.format("[%s] %s (%s) | %s @ %s | Capacity: %d | Host: %s | Status: %s",
                eventId, title, category.getLabel(), dateTime, location, capacity, organizer.getFullName(), status);
    }
}