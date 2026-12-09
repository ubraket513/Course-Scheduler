import java.sql.SQLException

object CourseQueries {
    @JvmStatic
    fun getAllCourses(semester: String): ArrayList<CourseEntry> {
        val courses = ArrayList<CourseEntry>()
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT CourseCode, Description, Seats FROM app.course WHERE Semester = ? ORDER BY CourseCode"
            ).use { stmt ->
                stmt.setString(1, semester)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        courses.add(
                            CourseEntry(semester, rs.getString("CourseCode"), rs.getString("Description"), rs.getInt("Seats"))
                        )
                    }
                }
            }
        } catch (e: SQLException) {
            logError("Could not load courses for $semester", e)
        }
        return courses
    }

    /** Returns true if the course was inserted. */
    @JvmStatic
    fun addCourse(course: CourseEntry): Boolean = try {
        DBConnection.getConnection().prepareStatement(
            "INSERT INTO app.course (Semester, CourseCode, Description, Seats) VALUES (?, ?, ?, ?)"
        ).use {
            it.setString(1, course.semester)
            it.setString(2, course.courseCode)
            it.setString(3, course.courseDescription)
            it.setInt(4, course.seats)
            it.executeUpdate() == 1
        }
    } catch (e: SQLException) {
        logError("Could not add course ${course.courseCode}", e)
        false
    }

    @JvmStatic
    fun getAllCourseCodes(semester: String): ArrayList<String> {
        val courseCodes = ArrayList<String>()
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT CourseCode FROM app.course WHERE Semester = ? ORDER BY CourseCode"
            ).use { stmt ->
                stmt.setString(1, semester)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) courseCodes.add(rs.getString("CourseCode"))
                }
            }
        } catch (e: SQLException) {
            logError("Could not load course codes for $semester", e)
        }
        return courseCodes
    }

    /** Returns the open seats, or 0 if the course does not exist or the query fails. */
    @JvmStatic
    fun getCourseSeats(semester: String, courseCode: String): Int {
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT Seats FROM app.course WHERE Semester = ? AND CourseCode = ?"
            ).use { stmt ->
                stmt.setString(1, semester)
                stmt.setString(2, courseCode)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) return rs.getInt(1)
                }
            }
        } catch (e: SQLException) {
            logError("Could not load seats for $courseCode", e)
        }
        return 0
    }

    @JvmStatic
    fun dropCourse(semester: String, courseCode: String): Unit = TODO("dropCourse is not implemented yet")
}
