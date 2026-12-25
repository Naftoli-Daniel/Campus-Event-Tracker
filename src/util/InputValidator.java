package util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Helper class for checking user input before creating events or accounts.
 */
public class InputValidator {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Checks that a text field is not null or blank.
     *
     * @param value     text entered by the user
     * @param fieldName label used in the error message
     * @throws EventException if the text is empty
     */
    public static void validateNotEmpty(String value, String fieldName) throws EventException {
        if (value == null || value.trim().isEmpty()) {
            throw new EventException(fieldName + " cannot be empty.");
        }
    }

    /**
     * Basic check to make sure an email address looks valid.
     *
     * @param email email string to check
     * @throws EventException if the email format is invalid
     */
    public static void validateEmail(String email) throws EventException {
        validateNotEmpty(email, "Email");
        String cleaned = email.trim();
        int atPos = cleaned.indexOf('@');
        int dotPos = cleaned.lastIndexOf('.');

        if (atPos <= 0 || dotPos <= atPos + 1 || dotPos == cleaned.length() - 1 || cleaned.contains(" ")) {
            throw new EventException("Invalid email address: " + email);
        }
    }

    /**
     * Makes sure seat capacity is a reasonable positive number.
     *
     * @param capacity maximum number of seats
     * @throws EventException if capacity is out of range
     */
    public static void validateCapacity(int capacity) throws EventException {
        if (capacity < 1 || capacity > 500) {
            throw new EventException("Event capacity must be between 1 and 500 seats.");
        }
    }

    /**
     * Validates that a date/time matches yyyy-MM-dd HH:mm and is not in the past.
     *
     * @param dateTimeText date string such as 2026-12-30 14:30
     * @return parsed LocalDateTime object
     * @throws EventException if the format is wrong or the date already passed
     */
    public static LocalDateTime validateFutureDateTime(String dateTimeText) throws EventException {
        validateNotEmpty(dateTimeText, "Event date and time");
        try {
            LocalDateTime parsed = LocalDateTime.parse(dateTimeText.trim(), DATE_FORMAT);
            if (parsed.isBefore(LocalDateTime.now())) {
                throw new EventException("Event date cannot be in the past.");
            }
            return parsed;
        } catch (DateTimeParseException e) {
            throw new EventException("Use the format yyyy-MM-dd HH:mm (example: 2026-12-30 14:30).", e);
        }
    }
}