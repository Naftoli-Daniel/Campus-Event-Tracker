package model;

/**
 * Categories used to organize campus events at SIT.
 */
public enum EventCategory {
    WORKSHOP("Workshop"),
    SEMINAR("Seminar"),
    CLUB_MEETING("Club Meeting"),
    COMPETITION("Competition"),
    SPORTS("Sports"),
    OTHER("Other");

    private final String label;

    EventCategory(String label) {
        this.label = label;
    }

    /**
     * Gets the readable name of the category.
     *
     * @return category label
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}