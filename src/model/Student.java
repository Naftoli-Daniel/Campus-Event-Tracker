package model;

/**
 * Represents a student who can browse events and register using their SIT student ID.
 */
public class Student extends User {
    private String department;

    /**
     * Initializes a new student account.
     */
    public Student(String studentId, String fullName, String email, String department) {
        super(studentId, fullName, email);
        this.department = (department == null || department.isBlank()) ? "General" : department.trim();
    }

    public String getDepartment() {
        return department;
    }

    @Override
    public String getRole() {
        return "Student";
    }

    @Override
    public boolean canManageEvents() {
        return false;
    }

    @Override
    public String toString() {
        return super.toString() + " - Dept: " + department;
    }
}