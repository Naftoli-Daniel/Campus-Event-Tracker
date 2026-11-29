/**
 * Entry point for the Campus Event Tracker application.
 */
public class Main {
    public static void main(String[] args) {
        Organizer organizer = new Organizer(
                "ORG-001",
                "Naftoli Daniel Tesfaye",
                "naftoli@sit.edu",
                "Mechanical Engineering & Robotics Club"
        );
        Student student1 = new Student(
                "SIT-ST-2029-00185",
                "Thomas Hailemichael Gebreamlak",
                "thomas@sit.edu",
                "Mechanical Engineering"
        );
        Student student2 = new Student(
                "SIT-ST-2029-00040",
                "Bekama Regasa Negewo",
                "bekama@sit.edu",
                "Mechanical Engineering"
        );
        Student student3 = new Student(
                "SIT-ST-2029-00007",
                "Barnaf Tariku Humnessa",
                "barnaf@sit.edu",
                "Mechanical Engineering"
        );

        User[] users = { organizer, student1, student2, student3 };

        System.out.println("=== Campus Event Tracker ===");
        for (User user : users) {
            System.out.println(user + " | Can manage events: " + user.canManageEvents());
        }
    }
}