import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

/** Reads registration commands and writes their results for Phase 1 or Phase 2. */
public class Main {

    private static final StringHashTable<Student> studentsById = new StringHashTable<>();
    private static final StringHashTable<Course> coursesByCode = new StringHashTable<>();
    private static final ArrayList<Student> allStudents = new ArrayList<>();
    private static final ArrayList<Course> allCourses = new ArrayList<>();
    static final CampusGraph campusGraph = new CampusGraph();
    private static long nextApplicationOrder;
    public static void main(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: java Main 1 <input> <output>  |  java Main 2 <graph> <input> <output>");
            return;
        }

        int phase = Integer.parseInt(args[0]);
        String inputFile;
        String outputFile;

        if (phase == 2) {
            String graphFile = args[1];
            inputFile = args[2];
            outputFile = args[3];
            readGraph(graphFile);
        } else {
            inputFile = args[1];
            outputFile = args[2];
        }

        BufferedReader reader = new BufferedReader(new FileReader(inputFile));
        BufferedWriter writer = new BufferedWriter(new FileWriter(outputFile));

        String[] p = new String[8];
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            readWords(line, p);

            String result;
            switch (p[0]) {
                case "AddStudent":            // AddStudent <ID> <Name> <Surname> <Department> <Year> <GPA>
                    result = addStudent(p[1], p[2], p[3], p[4], p[5], p[6]);
                    break;
                case "AddCourse":             // AddCourse <Code> <Capacity> <MinGPA> <Day> <Start> <End> <Building>
                    result = addCourse(p[1], p[2], p[3], p[4], p[5], p[6], p[7]);
                    break;
                case "Apply":                 // Apply <StudentID> <CourseCode>
                    result = apply(phase, p[1], p[2]);
                    break;
                case "Drop":                  // Drop <StudentID> <CourseCode>
                    result = drop(p[1], p[2]);
                    break;
                case "GetRegistrationStatus": // GetRegistrationStatus <StudentID> <CourseCode>
                    result = getRegistrationStatus(p[1], p[2]);
                    break;
                case "GetStudent":            // GetStudent <StudentID>
                    result = getStudent(p[1]);
                    break;
                case "GetCourse":             // GetCourse <CourseCode>
                    result = getCourse(p[1]);
                    break;
                case "CourseOccupancy":       // CourseOccupancy
                    result = courseOccupancy();
                    break;
                case "StudentRegistration":   // StudentRegistration
                    result = studentRegistration();
                    break;
                case "Route":                 // Route <NodeA> <NodeB>
                    result = route(phase, p[1], p[2]);
                    break;
                default:
                    result = "ERROR";
            }

            // A result may span several lines; separate them with '\n' inside the string.
            writer.write(result);
            writer.write('\n');
        }

        reader.close();
        writer.close();
    }

    // ------------------------------------------------------------------ Phase 2 input

    /** Reads the campus map. Every line of the file is "<NodeA> <NodeB> <Minutes>". */
    static void readGraph(String graphFile) throws IOException {
        String[] parts = new String[3];
        try (BufferedReader reader = new BufferedReader(new FileReader(graphFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                readWords(line, parts);
                campusGraph.addPath(parts[0], parts[1], Integer.parseInt(parts[2]));
            }
        }
    }

    /** Reads the command or graph fields into a reusable array. */
    private static void readWords(String line, String[] words) {
        int index = 0;
        int length = line.length();

        for (int field = 0; field < words.length; field++) {
            while (index < length && line.charAt(index) <= ' ') {
                index++;
            }
            if (index == length) {
                break;
            }

            int start = index;
            while (index < length && line.charAt(index) > ' ') {
                index++;
            }
            words[field] = line.substring(start, index);
        }
    }

    // ------------------------------------------------------------------ commands
    // Each method returns exactly the text that must be printed for the command
    // (see the description for the formats). All arguments are given as they appear
    // in the input; convert them (numbers, GPA, times) as you need.

    static String addStudent(String id, String name, String surname,
                            String department, String year, String gpa) {
        if (studentsById.get(id) != null) {
            return "Student " + id + " already exists.";
        }

        Student student = new Student(id, name, surname, department,
                Integer.parseInt(year), parseGpaHundredths(gpa));
        studentsById.put(id, student);
        allStudents.add(student);

        return "Student " + name + " " + surname + " (" + id + ") added.";
    }

    private static int parseGpaHundredths(String gpa) {
        int dot = gpa.indexOf('.');
        return 100 * Integer.parseInt(gpa.substring(0, dot))
                + Integer.parseInt(gpa.substring(dot + 1));
    }

    static String addCourse(String code, String capacity, String minGpa,
                            String day, String start, String end, String building) {
        if (coursesByCode.get(code) != null) {
            return "Course " + code + " already exists.";
        }

        Course course = new Course(code, Integer.parseInt(capacity),
                parseGpaHundredths(minGpa), day, start, end, building);
        coursesByCode.put(code, course);
        allCourses.add(course);

        return "Course " + code + " added.";
    }

    /** Checks eligibility, then adds the application to the schedule and the appropriate course roster. */
    static String apply(int phase, String studentId, String courseCode) {
        Student student = studentsById.get(studentId);
        Course course = coursesByCode.get(courseCode);
        if (student == null || course == null) {
            return "ERROR";
        }

        int index = schedulePosition(student.schedule, course);
        Application next = index < student.schedule.size()
                ? student.schedule.get(index) : null;
        String rejected = studentId + " rejected from " + courseCode + ": ";

        if (next != null && next.course == course) {
            return rejected + "already applied.";
        }
        if (student.gpaHundredths < course.minGpaHundredths) {
            return rejected + "insufficient GPA.";
        }

        Course previous = index > 0 ? student.schedule.get(index - 1).course : null;
        Course following = next == null ? null : next.course;

        if (previous != null && previous.day.equals(course.day)
                && previous.endMinutes > course.startMinutes) {
            return rejected + "time conflict with " + previous.code + ".";
        }
        if (following != null && following.day.equals(course.day)
                && course.endMinutes > following.startMinutes) {
            return rejected + "time conflict with " + following.code + ".";
        }

        if (phase == 2 && (!canWalkBetween(previous, course)
                || !canWalkBetween(course, following))) {
            return rejected + "cannot reach on time.";
        }

        Application application = new Application(student, course, nextApplicationOrder++);
        student.schedule.add(index, application);

        if (course.enrolled.size() < course.capacity) {
            application.enrolled = true;
            addByStrength(course.enrolled, application);
            return studentId + " enrolled in " + courseCode + ".";
        }

        int last = course.enrolled.size() - 1;
        Application weakest = course.enrolled.get(last);
        if (application.strongerThan(weakest)) {
            course.enrolled.remove(last);
            weakest.enrolled = false;
            addByStrength(course.waiting, weakest);

            application.enrolled = true;
            addByStrength(course.enrolled, application);
            return studentId + " enrolled in " + courseCode + ", "
                    + weakest.student.id + " moved to waiting list.";
        }

        addByStrength(course.waiting, application);
        return studentId + " added to waiting list of " + courseCode + ".";
    }

    /** Checks the walking time between two consecutive same-day courses. */
    private static boolean canWalkBetween(Course earlier, Course later) {
        if (earlier == null || later == null || !earlier.day.equals(later.day)) {
            return true;
        }

        int gap = later.startMinutes - earlier.endMinutes;
        int from = campusGraph.indexOf(earlier.building);
        int to = campusGraph.indexOf(later.building);
        return campusGraph.walkingMinutes(from, to) <= gap;
    }

    /** Finds the first schedule entry starting at or after the new course. */
    private static int schedulePosition(ArrayList<Application> schedule, Course course) {
        int low = 0;
        int high = schedule.size();
        while (low < high) {
            int middle = low + (high - low) / 2;
            if (schedule.get(middle).course.weeklyStart < course.weeklyStart) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    /** Inserts an application into a roster ordered strongest first. */
    private static void addByStrength(ArrayList<Application> roster, Application application) {
        int low = 0;
        int high = roster.size();
        while (low < high) {
            int middle = low + (high - low) / 2;
            if (roster.get(middle).strongerThan(application)) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        roster.add(low, application);
    }

    /** Removes the application and promotes the strongest waiter when a seat opens. */
    static String drop(String studentId, String courseCode) {
        Student student = studentsById.get(studentId);
        Course course = coursesByCode.get(courseCode);
        if (student == null || course == null) {
            return "ERROR";
        }

        int index = schedulePosition(student.schedule, course);
        if (index == student.schedule.size()
                || student.schedule.get(index).course != course) {
            return studentId + " is not registered or waiting for " + courseCode + ".";
        }

        Application application = student.schedule.remove(index);
        if (!application.enrolled) {
            course.waiting.remove(application);
            return studentId + " removed from waiting list of " + courseCode + ".";
        }

        course.enrolled.remove(application);
        if (course.waiting.isEmpty()) {
            return studentId + " dropped " + courseCode + ".";
        }

        Application promoted = course.waiting.remove(0);
        promoted.enrolled = true;
        addByStrength(course.enrolled, promoted);

        return studentId + " dropped " + courseCode + ", "
                + promoted.student.id + " promoted from waiting list.";
    }

    static String getRegistrationStatus(String studentId, String courseCode) {
        Course course = coursesByCode.get(courseCode);
        if (course == null) {
            return "ERROR";
        }

        Student student = studentsById.get(studentId);
        if (student != null) {
            int index = schedulePosition(student.schedule, course);
            if (index < student.schedule.size()) {
                Application application = student.schedule.get(index);
                if (application.course == course) {
                    if (application.enrolled) {
                        return studentId + " is enrolled in " + courseCode + ".";
                    }
                    return studentId + " is on the waiting list of " + courseCode + ".";
                }
            }
        }
        return studentId + " has no application for " + courseCode + ".";
    }

    static String getStudent(String studentId) {
        Student student = studentsById.get(studentId);
        if (student == null) {
            return "ERROR";
        }

        StringBuilder result = new StringBuilder("Schedule of ");
        result.append(student.id).append(" (").append(student.name).append(' ')
                .append(student.surname).append("):");
        if (student.schedule.isEmpty()) {
            return result.append(" empty.").toString();
        }

        for (Application application : student.schedule) {
            Course course = application.course;
            result.append("\n- ").append(course.code).append(" (")
                    .append(course.day).append(' ').append(course.start).append('-')
                    .append(course.end).append(", ").append(course.building)
                    .append("): ").append(application.enrolled ? "ENROLLED" : "WAITING");
        }
        return result.toString();
    }

    static String getCourse(String courseCode) {
        Course course = coursesByCode.get(courseCode);
        if (course == null) {
            return "ERROR";
        }

        StringBuilder result = new StringBuilder("Roster for ");
        result.append(course.code).append(" (").append(course.enrolled.size())
                .append('/').append(course.capacity).append("):\nEnrolled: ");
        appendRoster(result, course.enrolled);
        result.append("\nWaiting: ");
        appendRoster(result, course.waiting);
        return result.toString();
    }

    private static void appendRoster(StringBuilder result, ArrayList<Application> roster) {
        if (roster.isEmpty()) {
            result.append("none");
            return;
        }

        for (int i = 0; i < roster.size(); i++) {
            if (i > 0) {
                result.append(", ");
            }
            Application application = roster.get(i);
            result.append(application.student.id).append(" (")
                    .append(application.score).append(')');
        }
    }

    static String courseOccupancy() {
        Course[] courses = allCourses.toArray(new Course[0]);
        MergeSort.sort(courses, Main::compareOccupancy);

        StringBuilder result = new StringBuilder("Course occupancy:");
        for (Course course : courses) {
            result.append("\n- ").append(course.code).append(": ")
                    .append(course.enrolled.size()).append('/').append(course.capacity)
                    .append(" (waiting: ").append(course.waiting.size()).append(')');
        }
        return result.toString();
    }

    /** Orders courses by descending fill ratio using exact cross-products, then by course code. */
    private static int compareOccupancy(Course first, Course second) {
        long firstProduct = (long) first.enrolled.size() * second.capacity;
        long secondProduct = (long) second.enrolled.size() * first.capacity;

        int byRatio = Long.compare(secondProduct, firstProduct);
        if (byRatio != 0) {
            return byRatio;
        }
        return first.code.compareTo(second.code);
    }

    static String studentRegistration() {
        Student[] students = allStudents.toArray(new Student[0]);
        MergeSort.sort(students, (first, second) -> first.id.compareTo(second.id));

        StringBuilder result = new StringBuilder("Student registrations:");
        for (Student student : students) {
            result.append("\n- ").append(student.id).append(": ");
            if (student.schedule.isEmpty()) {
                result.append("none");
                continue;
            }

            for (int i = 0; i < student.schedule.size(); i++) {
                if (i > 0) {
                    result.append(", ");
                }
                Application application = student.schedule.get(i);
                result.append(application.course.code).append(" (")
                        .append(application.enrolled ? "ENROLLED" : "WAITING").append(')');
            }
        }
        return result.toString();
    }

    static String route(int phase, String nodeA, String nodeB) {
        if (phase == 1) {
            return "ERROR";
        }

        int from = campusGraph.indexOf(nodeA);
        int to = campusGraph.indexOf(nodeB);
        if (from < 0 || to < 0) {
            return "Cannot reach " + nodeB + " from " + nodeA + ".";
        }

        int minutes = campusGraph.walkingMinutes(from, to);
        if (minutes == CampusGraph.UNREACHABLE) {
            return "Cannot reach " + nodeB + " from " + nodeA + ".";
        }

        return "Shortest walk from " + nodeA + " to " + nodeB
                + " is " + minutes + " minutes.";
    }
}
