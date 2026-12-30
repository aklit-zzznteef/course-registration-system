import java.util.ArrayList;

final class Course {
    final ArrayList<Application> enrolled = new ArrayList<>();
    final ArrayList<Application> waiting = new ArrayList<>();
    final int weeklyStart;
    final String code;
    final String department;
    final int capacity;
    final int minGpaHundredths;
    final String day;
    final String start;
    final String end;
    final int startMinutes;
    final int endMinutes;
    final String building;

    Course(String code, int capacity, int minGpaHundredths,
           String day, String start, String end, String building) {
        this.code = code;
        this.capacity = capacity;
        this.minGpaHundredths = minGpaHundredths;
        this.day = day;
        this.start = start;
        this.end = end;
        this.building = building;

        int firstDigit = 0;
        while (firstDigit < code.length()
                && code.charAt(firstDigit) >= 'A'
                && code.charAt(firstDigit) <= 'Z') {
            firstDigit++;
        }
        this.department = code.substring(0, firstDigit);

        this.startMinutes = minutesSinceMidnight(start);
        this.endMinutes = minutesSinceMidnight(end);

        int dayIndex = switch (day) {
            case "Mon" -> 0;
            case "Tue" -> 1;
            case "Wed" -> 2;
            case "Thu" -> 3;
            case "Fri" -> 4;
            default -> throw new IllegalArgumentException("Unknown day: " + day);
        };
        this.weeklyStart = dayIndex * 1440 + startMinutes;
    }

    private static int minutesSinceMidnight(String time) {
        int hours = Integer.parseInt(time.substring(0, 2));
        int minutes = Integer.parseInt(time.substring(3));
        return 60 * hours + minutes;
    }
}