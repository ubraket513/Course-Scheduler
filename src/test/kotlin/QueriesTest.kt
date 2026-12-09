import java.sql.DriverManager
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueriesTest {
    companion object {
        private const val URL = "jdbc:derby:memory:CourseSchedulerTest;create=true"

        init {
            System.setProperty("COURSE_SCHEDULER_DB_URL", URL)
            DriverManager.getConnection(URL, "java", "java").use { c ->
                c.createStatement().use { s ->
                    s.executeUpdate("CREATE TABLE app.semester (Semester VARCHAR(20) PRIMARY KEY)")
                    s.executeUpdate(
                        "CREATE TABLE app.course (Semester VARCHAR(20), CourseCode VARCHAR(20), " +
                            "Description VARCHAR(100), Seats INT, PRIMARY KEY (Semester, CourseCode))"
                    )
                    s.executeUpdate(
                        "CREATE TABLE app.student (StudentID VARCHAR(20) PRIMARY KEY, " +
                            "FirstName VARCHAR(50), LastName VARCHAR(50))"
                    )
                    s.executeUpdate(
                        "CREATE TABLE app.schedule (Semester VARCHAR(20), CourseCode VARCHAR(20), " +
                            "StudentID VARCHAR(20), Status CHAR(1), Timestamp TIMESTAMP)"
                    )
                }
            }
        }
    }

    @BeforeTest
    fun clearTables() {
        DBConnection.getConnection().createStatement().use { s ->
            listOf("schedule", "course", "student", "semester").forEach { s.executeUpdate("DELETE FROM app.$it") }
        }
    }

    @Test
    fun `duplicate inserts are reported as failures`() {
        assertTrue(SemesterQueries.addSemester("Fall 2026"))
        assertFalse(SemesterQueries.addSemester("Fall 2026"))
        assertEquals(listOf("Fall 2026"), SemesterQueries.getSemesterList())
    }

    @Test
    fun `getStudent returns the student or null`() {
        assertTrue(StudentQueries.addStudent(StudentEntry("s1", "Ada", "Lovelace")))
        assertEquals("Ada, Lovelace", StudentQueries.getStudent("s1").toString())
        assertNull(StudentQueries.getStudent("missing"))
    }

    @Test
    fun `scheduling takes seats then waitlists without going negative`() {
        CourseQueries.addCourse(CourseEntry("F26", "CS1", "Intro", 1))
        assertEquals(ScheduleResult.SCHEDULED, ScheduleQueries.scheduleStudent("F26", "CS1", "a"))
        assertEquals(ScheduleResult.WAITLISTED, ScheduleQueries.scheduleStudent("F26", "CS1", "b"))
        assertEquals(ScheduleResult.ALREADY_REGISTERED, ScheduleQueries.scheduleStudent("F26", "CS1", "a"))
        assertEquals(ScheduleResult.COURSE_NOT_FOUND, ScheduleQueries.scheduleStudent("F26", "NOPE", "a"))
        assertEquals(0, CourseQueries.getCourseSeats("F26", "CS1"))
        assertEquals(2, ScheduleQueries.getScheduledStudentCount("F26", "CS1"))
        assertEquals(listOf("S"), ScheduleQueries.getScheduleByStudent("F26", "a").map { it.status })
        assertEquals(listOf("W"), ScheduleQueries.getScheduleByStudent("F26", "b").map { it.status })
    }

    @Test
    fun `wildcard characters are matched literally`() {
        CourseQueries.addCourse(CourseEntry("F26", "CS1", "Intro", 3))
        assertEquals(0, CourseQueries.getCourseSeats("F26", "CS%"))
        assertTrue(CourseQueries.getAllCourseCodes("F%").isEmpty())
    }
}
