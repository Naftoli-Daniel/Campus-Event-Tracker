package model;

import java.util.Objects;

/**
 * Base class representing a user in the Campus Event Tracker system.
 */
public abstract class User {
    private String userId;
    private String fullName;
    private String email;

    /**
     * Initializes a new user with an ID, full name, and email address.
     */
    public User(String userId, String fullName, String email) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be empty.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name cannot be empty.");
        }
        this.userId = userId.trim();
        this.fullName = fullName.trim();
        this.email = (email == null) ? "" : email.trim();
    }

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    /**
     * Returns the role label for this user.
     */
    public abstract String getRole();

    /**
     * Returns true if this user has permission to create, edit, or cancel events.
     */
    public abstract boolean canManageEvents();

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof User)) {
            return false;
        }
        User other = (User) obj;
        return Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }

    @Override
    public String toString() {
        return "[" + getRole() + "] " + fullName + " (" + userId + ")";
    }
}
