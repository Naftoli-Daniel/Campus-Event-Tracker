package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Links a student to a campus event and tracks their registration status.
 */
public class Registration {
    public enum Status {
        CONFIRMED,
        WAITLISTED,
        CANCELLED
    }

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String registrationId;
    private final Student student;
    private final Event event;
    private Status status;
    private final LocalDateTime timestamp;

    /**
     * Creates a registration record for a student and event.
     */
    public Registration(String registrationId, Student student, Event event, Status status) {
        if (registrationId == null || registrationId.isBlank()) {
            throw new IllegalArgumentException("Registration ID cannot be empty.");
        }
        if (student == null || event == null || status == null) {
            throw new IllegalArgumentException("Student, event, and status cannot be null.");
        }

        this.registrationId = registrationId.trim();
        this.student = student;
        this.event = event;
        this.status = status;
        this.timestamp = LocalDateTime.now();
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public Student getStudent() {
        return student;
    }

    public Event getEvent() {
        return event;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    /**
     * Promotes a waitlisted registration to confirmed when a seat opens up.
     */
    public void promoteToConfirmed() {
        if (this.status == Status.WAITLISTED) {
            this.status = Status.CONFIRMED;
        }
    }

    /**
     * Marks this registration as cancelled.
     */
    public void cancel() {
        this.status = Status.CANCELLED;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Registration)) {
            return false;
        }
        Registration other = (Registration) obj;
        return Objects.equals(registrationId, other.registrationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(registrationId);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) -> %s | Status: %s | Time: %s",
                registrationId,
                student.getFullName(),
                student.getUserId(),
                event.getTitle(),
                status,
                timestamp.format(FORMATTER));
    }
}