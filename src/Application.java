final class Application {
    final Student student;
    final Course course;
    final int score;
    final long order;
    boolean enrolled;

    Application(Student student, Course course, long order) {
        this.student = student;
        this.course = course;
        this.order = order;
        int departmentBonus = student.department.equals(course.department) ? 325 : 0;
        this.score = departmentBonus + 125 * student.year + student.gpaHundredths;
    }

    boolean strongerThan(Application other) {
        return score > other.score || (score == other.score && order < other.order);
    }
}