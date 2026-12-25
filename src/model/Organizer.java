package model;

/**
 * Represents an event organizer who can create, update, and cancel campus events.
 */
public class Organizer extends User {
    private String organization;

    /**
     * Initializes a new organizer account for a club or department.
     */
    public Organizer(String organizerId, String fullName, String email, String organization) {
        super(organizerId, fullName, email);
        this.organization = (organization == null || organization.isBlank()) ? "SIT Campus" : organization.trim();
    }

    public String getOrganization() {
        return organization;
    }

    @Override
    public String getRole() {
        return "Organizer";
    }

    @Override
    public boolean canManageEvents() {
        return true;
    }

    @Override
    public String toString() {
        return super.toString() + " - Org: " + organization;
    }
}