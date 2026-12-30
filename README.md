# Course Registration System

A Java command-line simulator for course enrollment, ranked waiting lists and campus travel times. It runs the same registration requests in two modes. Phase 1 checks academic eligibility and timetable conflicts. Phase 2 also checks whether students can walk between consecutive classes.

## Try it

Run these commands from the repository root with JDK 21. No external libraries are required.

```sh
mkdir build
javac -d build -sourcepath src src/Main.java
java -cp build Main 1 examples/registration.txt build/phase1.txt
java -cp build Main 2 examples/campus.txt examples/registration.txt build/phase2.txt
```

Compare the results with the expected outputs for [Phase 1](examples/phase1-expected.txt) and [Phase 2](examples/phase2-expected.txt).

### Why the same request gets two different answers

In the [example](examples/registration.txt), S1 finishes CS101 at North at 10:00. EE201 starts at South at 10:10. The [campus map](examples/campus.txt) offers two routes.

| Route | Walking time |
| --- | ---: |
| North → South | 18 min |
| North → Library → South | 5 + 7 = 12 min |

Phase 1 accepts the request because the classes do not overlap. Phase 2 rejects it because even the shortest walk takes two minutes longer than the break. To test the boundary, change the second class to start at 10:12 and rerun Phase 2.

## Seat allocation

Each eligible application receives a score based on GPA, year of study and department. A GPA of 3.70 contributes 370 points. Each year adds 125 points, and a matching department adds 325. Earlier applications win ties.

In the example, S1 scores 620 and S2 scores 915 for CS101. S2 takes the only seat, moving S1 to the waiting list. When S2 drops the course, S1 automatically moves back into the class. Both enrolled and waitlisted courses occupy time in a student's schedule.

## Input format

Use one command per line, single-token names, two decimal places for GPA, and 24-hour times. Phase 2 takes a separate map file with one undirected path per line in the form `buildingA buildingB minutes`. Include every course building in the map and use nonnegative walking times.

| Command | Purpose |
| --- | --- |
| `AddStudent id first last department year gpa` | Register a student. |
| `AddCourse code capacity minGpa day start end building` | Create a course. Use Mon through Fri. |
| `Apply id code` | Request a seat. |
| `Drop id code` | Withdraw an application and fill any vacancy. |
| `GetRegistrationStatus id code` | Check an application. |
| `GetStudent id` / `GetCourse code` | Inspect a student or course. |
| `CourseOccupancy` / `StudentRegistration` | Generate enrollment reports. |
| `Route buildingA buildingB` | Query the shortest walk in Phase 2. |

## Implementation

- [Main](src/Main.java) uses binary search to locate a course in a sorted schedule. Checking the adjacent courses detects conflicts. Inserting into the array-backed list can still take linear time.
- [Application](src/Application.java) defines the ranking used by both the roster and waiting list. [StringHashTable](src/StringHashTable.java) indexes students, courses and campus locations.
- [CampusGraph](src/CampusGraph.java) stores adjacency lists and runs Dijkstra’s algorithm with a custom [indexed min-heap](src/VertexMinHeap.java). A new search costs O((V + E) log V). A cached distance lookup takes O(1) once both vertex indices are known. The cache can reuse a row from either endpoint and budgets 64 MiB for distance values.
- [MergeSort](src/MergeSort.java) sorts report snapshots in O(n log n) time with O(n) auxiliary space.

Developed as a data structures coursework project using a supplied command-line starter. The example students, courses and campus map are fictional.
