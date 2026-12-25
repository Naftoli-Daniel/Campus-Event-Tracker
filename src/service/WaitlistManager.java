package service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import model.*;

/**
 * Enforces seat capacity, prevents duplicate registrations, and handles FIFO waitlist promotion.
 */
public class WaitlistManager {
    private final Event event;
    private final List<Registration> confirmedRegistrations;
    private final Queue<Registration> waitlistQueue;

    public WaitlistManager(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null.");
        }
        this.event = event;
        this.confirmedRegistrations = new ArrayList<>();
        this.waitlistQueue = new LinkedList<>();
    }

    public Event getEvent() {
        return event;
    }

    public int getConfirmedCount() {
        return confirmedRegistrations.size();
    }

    public int getWaitlistCount() {
        return waitlistQueue.size();
    }

    public int getAvailableSeats() {
        return Math.max(0, event.getCapacity() - confirmedRegistrations.size());
    }

    public boolean isFull() {
        return confirmedRegistrations.size() >= event.getCapacity();
    }

    /**
     * Checks whether a student already has an active confirmed or waitlisted registration.
     */
    public boolean isStudentRegistered(String studentId) {
        for (Registration reg : confirmedRegistrations) {
            if (reg.getStudent().getUserId().equalsIgnoreCase(studentId)) {
                return true;
            }
        }
        for (Registration reg : waitlistQueue) {
            if (reg.getStudent().getUserId().equalsIgnoreCase(studentId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Registers a student as CONFIRMED if seats are available, or WAITLISTED if full.
     */
    public Registration registerStudent(Student student, String registrationId) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null.");
        }
        if (event.isCancelled()) {
            throw new IllegalStateException("Cannot register: event '" + event.getTitle() + "' is cancelled.");
        }
        if (isStudentRegistered(student.getUserId())) {
            throw new IllegalStateException(
                    student.getFullName() + " is already registered or waitlisted for this event.");
        }

        if (!isFull()) {
            Registration reg = new Registration(registrationId, student, event, Registration.Status.CONFIRMED);
            confirmedRegistrations.add(reg);
            return reg;
        } else {
            Registration reg = new Registration(registrationId, student, event, Registration.Status.WAITLISTED);
            waitlistQueue.offer(reg);
            return reg;
        }
    }

    /**
     * Cancels a student's registration. If a confirmed seat opens up, promotes the first
     * student in the FIFO waitlist and returns their promoted Registration (or null if none).
     */
    public Registration cancelRegistration(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID cannot be empty.");
        }

        // Check confirmed list first
        Iterator<Registration> confirmedIt = confirmedRegistrations.iterator();
        while (confirmedIt.hasNext()) {
            Registration reg = confirmedIt.next();
            if (reg.getStudent().getUserId().equalsIgnoreCase(studentId.trim())) {
                reg.cancel();
                confirmedIt.remove();

                if (!waitlistQueue.isEmpty() && !event.isCancelled()) {
                    Registration promoted = waitlistQueue.poll();
                    promoted.promoteToConfirmed();
                    confirmedRegistrations.add(promoted);
                    return promoted;
                }
                return null;
            }
        }

        // Check waitlist queue next
        Iterator<Registration> waitlistIt = waitlistQueue.iterator();
        while (waitlistIt.hasNext()) {
            Registration reg = waitlistIt.next();
            if (reg.getStudent().getUserId().equalsIgnoreCase(studentId.trim())) {
                reg.cancel();
                waitlistIt.remove();
                return null;
            }
        }

        throw new IllegalArgumentException("No active registration found for student ID: " + studentId);
    }

    public List<Registration> getConfirmedRegistrations() {
        return Collections.unmodifiableList(confirmedRegistrations);
    }

    public List<Registration> getWaitlistedRegistrations() {
        return Collections.unmodifiableList(new ArrayList<>(waitlistQueue));
    }

    /**
     * Prints the current confirmed roster and FIFO waitlist for this event.
     */
    public void printRoster() {
        System.out.printf("%n=== Roster for %s (%s) ===%n", event.getTitle(), event.getEventId());
        System.out.printf("Confirmed (%d/%d):%n", getConfirmedCount(), event.getCapacity());
        if (confirmedRegistrations.isEmpty()) {
            System.out.println("  (None)");
        } else {
            for (Registration reg : confirmedRegistrations) {
                System.out.println("  - " + reg);
            }
        }

        System.out.printf("Waitlist (%d):%n", getWaitlistCount());
        if (waitlistQueue.isEmpty()) {
            System.out.println("  (Empty)");
        } else {
            int pos = 1;
            for (Registration reg : waitlistQueue) {
                System.out.println("  " + pos + ". " + reg);
                pos++;
            }
        }
    }
}