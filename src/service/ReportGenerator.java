package service;

import model.Event;
import util.EventException;
import model.Registration;
import model.Student;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates campus event statistics and exports printable attendance sheets to text files.
 */
public class ReportGenerator {
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter READABLE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final EventManager manager;
    private final File reportsDir;

    public ReportGenerator(EventManager manager) {
        this(manager, "reports");
    }

    public ReportGenerator(EventManager manager, String folderName) {
        this.manager = manager;
        this.reportsDir = new File(folderName);
    }

    /**
     * Calculates overall seat occupancy percentage across all active events.
     */
    public double getOverallFillRate() {
        int totalCapacity = 0;
        int totalConfirmed = 0;

        for (Event event : manager.getAllEvents()) {
            if (!event.isCancelled()) {
                WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
                totalCapacity += event.getCapacity();
                if (wm != null) {
                    totalConfirmed += wm.getConfirmedCount();
                }
            }
        }

        if (totalCapacity == 0) {
            return 0.0;
        }
        return (totalConfirmed * 100.0) / totalCapacity;
    }

    /**
     * Builds a formatted summary of all campus events and attendance statistics.
     */
    public String buildCampusSummary() {
        List<Event> events = manager.getAllEvents();
        int activeCount = 0;
        int cancelledCount = 0;
        int totalConfirmed = 0;
        int totalWaitlisted = 0;

        Event mostPopular = null;
        int highestDemand = -1;

        for (Event event : events) {
            if (event.isCancelled()) {
                cancelledCount++;
            } else {
                activeCount++;
            }

            WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
            int confirmed = (wm == null) ? 0 : wm.getConfirmedCount();
            int waitlisted = (wm == null) ? 0 : wm.getWaitlistCount();
            totalConfirmed += confirmed;
            totalWaitlisted += waitlisted;

            int demand = confirmed + waitlisted;
            if (demand > highestDemand) {
                highestDemand = demand;
                mostPopular = event;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("==================================================================\n");
        sb.append("              SIT CAMPUS EVENT TRACKER - SUMMARY REPORT           \n");
        sb.append("==================================================================\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(READABLE_TIME)).append("\n\n");
        sb.append("Total Events:          ").append(events.size()).append("\n");
        sb.append("Active Events:         ").append(activeCount).append("\n");
        sb.append("Cancelled Events:      ").append(cancelledCount).append("\n");
        sb.append("Confirmed Seats Used:  ").append(totalConfirmed).append("\n");
        sb.append("Students on Waitlists: ").append(totalWaitlisted).append("\n");
        sb.append(String.format("Active Seat Fill Rate: %.1f%%%n", getOverallFillRate()));

        if (mostPopular != null && highestDemand > 0) {
            sb.append("Most Popular Event:    ").append(mostPopular.getTitle())
                    .append(" (").append(highestDemand).append(" total sign-ups)\n");
        } else {
            sb.append("Most Popular Event:    None yet\n");
        }

        sb.append("\n--- Event Breakdown ---\n");
        if (events.isEmpty()) {
            sb.append("No events scheduled.\n");
        } else {
            for (Event event : events) {
                WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
                int confirmed = (wm == null) ? 0 : wm.getConfirmedCount();
                int waitlisted = (wm == null) ? 0 : wm.getWaitlistCount();
                sb.append(event.toReportLine())
                        .append(String.format(" | Seats: %d/%d | Waitlist: %d%n",
                                confirmed, event.getCapacity(), waitlisted));
            }
        }
        return sb.toString();
    }

    /**
     * Builds a printable attendance check-in sheet for one specific event.
     */
    public String buildEventAttendanceSheet(String eventId) throws EventException {
        Event event = manager.getEventById(eventId);
        WaitlistManager wm = manager.getWaitlistManager(eventId);

        if (event == null || wm == null) {
            throw new EventException("Cannot build report: event '" + eventId + "' was not found.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("==============================================================\n");
        sb.append("                  EVENT ATTENDANCE SHEET                      \n");
        sb.append("==============================================================\n");
        sb.append("Event:     ").append(event.getTitle()).append(" (").append(event.getEventId()).append(")\n");
        sb.append("Category:  ").append(event.getCategory().getLabel()).append("\n");
        sb.append("Date/Time: ").append(event.getDateTime()).append("\n");
        sb.append("Location:  ").append(event.getLocation()).append("\n");
        sb.append("Host:      ").append(event.getOrganizer().getFullName())
                .append(" - ").append(event.getOrganizer().getOrganization()).append("\n");
        sb.append("Status:    ").append(event.isCancelled() ? "CANCELLED" : "ACTIVE").append("\n");
        sb.append("Capacity:  ").append(wm.getConfirmedCount()).append("/")
                .append(event.getCapacity()).append(" confirmed\n\n");

        sb.append("--- Confirmed Attendees (Check-In) ---\n");
        List<Registration> confirmed = wm.getConfirmedRegistrations();
        if (confirmed.isEmpty()) {
            sb.append("  (No confirmed students yet)\n");
        } else {
            int num = 1;
            for (Registration reg : confirmed) {
                Student s = reg.getStudent();
                sb.append(String.format("  [ ] %d. %-32s | %-18s | %s%n",
                        num++, s.getFullName(), s.getUserId(), s.getDepartment()));
            }
        }

        sb.append("\n--- Waitlist Queue (FIFO Order) ---\n");
        List<Registration> waitlist = wm.getWaitlistedRegistrations();
        if (waitlist.isEmpty()) {
            sb.append("  (Waitlist is empty)\n");
        } else {
            int pos = 1;
            for (Registration reg : waitlist) {
                Student s = reg.getStudent();
                sb.append(String.format("  %d. %-32s | %-18s | %s%n",
                        pos++, s.getFullName(), s.getUserId(), s.getDepartment()));
            }
        }

        sb.append("\nExported on: ").append(LocalDateTime.now().format(READABLE_TIME)).append("\n");
        return sb.toString();
    }

    public File exportCampusSummary() throws EventException {
        String content = buildCampusSummary();
        String fileName = "campus_summary_" + LocalDateTime.now().format(FILE_TIME) + ".txt";
        return writeReportFile(fileName, content);
    }

    public File exportAttendanceSheet(String eventId) throws EventException {
        String content = buildEventAttendanceSheet(eventId);
        String safeId = eventId.replaceAll("[^a-zA-Z0-9_-]", "_");
        String fileName = "attendance_" + safeId + ".txt";
        return writeReportFile(fileName, content);
    }

    private File writeReportFile(String fileName, String content) throws EventException {
        if (!reportsDir.exists() && !reportsDir.mkdirs()) {
            throw new EventException("Could not create reports directory.");
        }
        File outFile = new File(reportsDir, fileName);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outFile))) {
            writer.write(content);
            return outFile;
        } catch (IOException e) {
            throw new EventException("Could not write report file: " + e.getMessage(), e);
        }
    }
}