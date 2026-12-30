import java.util.ArrayList;

final class Student {
    final ArrayList<Application> schedule = new ArrayList<>();
    final String id;
    final String name;
    final String surname;
    final String department;
    final int year;
    final int gpaHundredths;

    Student(String id, String name, String surname, String department,
            int year, int gpaHundredths) {
        this.id = id;
        this.name = name;
        this.surname = surname;
        this.department = department;
        this.year = year;
        this.gpaHundredths = gpaHundredths;
    }
}