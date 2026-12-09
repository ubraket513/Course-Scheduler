import java.sql.Connection
import java.sql.SQLException
import java.sql.Timestamp

enum class ScheduleResult { SCHEDULED, WAITLISTED, ALREADY_REGISTERED, COURSE_NOT_FOUND, FAILED }

object ScheduleQueries {
    private const val STATUS_SCHEDULED = "S"
    private const val STATUS_WAITLISTED = "W"

    /**
     * Registers a student for a course in one transaction: takes a seat if one is open
     * (status "S"), otherwise waitlists the student (status "W"). The seat check and the
     * seat decrement are a single conditional UPDATE, so seats can never go negative.
     */
    @JvmStatic
    @Synchronized
    fun scheduleStudent(semester: String, courseCode: String, studentID: String): ScheduleResult {
        val connection = try {
            DBConnection.getConnection()
        } catch (e: SQLException) {
            logError("Could not connect to schedule $studentID in $courseCode", e)
            return ScheduleResult.FAILED
        }
        try {
            connection.autoCommit = false
            val result = scheduleInTransaction(connection, semester, courseCode, studentID)
            if (result == ScheduleResult.SCHEDULED || result == ScheduleResult.WAITLISTED) {
                connection.commit()
            } else {
                connection.rollback()
            }
            return result
        } catch (e: SQLException) {
            logError("Could not schedule $studentID in $courseCode", e)
            try {
                connection.rollback()
            } catch (rollbackError: SQLException) {
                logError("Rollback failed", rollbackError)
            }
            return ScheduleResult.FAILED
        } finally {
            try {
                connection.autoCommit = true
            } catch (e: SQLException) {
                logError("Could not restore auto-commit", e)
            }
        }
    }

    private fun scheduleInTransaction(
        connection: Connection, semester: String, courseCode: String, studentID: String,
    ): ScheduleResult {
        val courseExists = connection.prepareStatement(
            "SELECT 1 FROM app.course WHERE Semester = ? AND CourseCode = ?"
        ).use { stmt ->
            stmt.setString(1, semester)
            stmt.setString(2, courseCode)
            stmt.executeQuery().use { it.next() }
        }
        if (!courseExists) return ScheduleResult.COURSE_NOT_FOUND

        val alreadyRegistered = connection.prepareStatement(
            "SELECT 1 FROM app.schedule WHERE Semester = ? AND CourseCode = ? AND StudentID = ?"
        ).use { stmt ->
            stmt.setString(1, semester)
            stmt.setString(2, courseCode)
            stmt.setString(3, studentID)
            stmt.executeQuery().use { it.next() }
        }
        if (alreadyRegistered) return ScheduleResult.ALREADY_REGISTERED

        val gotSeat = connection.prepareStatement(
            "UPDATE app.course SET Seats = Seats - 1 WHERE Semester = ? AND CourseCode = ? AND Seats > 0"
        ).use {
            it.setString(1, semester)
            it.setString(2, courseCode)
            it.executeUpdate() == 1
        }

        connection.prepareStatement(
            "INSERT INTO app.schedule (Semester, CourseCode, StudentID, Status, Timestamp) VALUES (?, ?, ?, ?, ?)"
        ).use {
            it.setString(1, semester)
            it.setString(2, courseCode)
            it.setString(3, studentID)
            it.setString(4, if (gotSeat) STATUS_SCHEDULED else STATUS_WAITLISTED)
            it.setTimestamp(5, Timestamp(System.currentTimeMillis()))
            it.executeUpdate()
        }
        return if (gotSeat) ScheduleResult.SCHEDULED else ScheduleResult.WAITLISTED
    }

    @JvmStatic
    fun getScheduleByStudent(semester: String, studentID: String): ArrayList<ScheduleEntry> {
        val schedules = ArrayList<ScheduleEntry>()
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT CourseCode, Status, Timestamp FROM app.schedule WHERE Semester = ? AND StudentID = ? ORDER BY Timestamp"
            ).use { stmt ->
                stmt.setString(1, semester)
                stmt.setString(2, studentID)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        schedules.add(
                            ScheduleEntry(semester, rs.getString("CourseCode"), studentID, rs.getString("Status"), rs.getTimestamp("Timestamp"))
                        )
                    }
                }
            }
        } catch (e: SQLException) {
            logError("Could not load schedule for $studentID", e)
        }
        return schedules
    }

    @JvmStatic
    fun getScheduledStudentCount(semester: String, courseCode: String): Int {
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT COUNT(StudentID) FROM app.schedule WHERE Semester = ? AND CourseCode = ?"
            ).use { stmt ->
                stmt.setString(1, semester)
                stmt.setString(2, courseCode)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) return rs.getInt(1)
                }
            }
        } catch (e: SQLException) {
            logError("Could not count students in $courseCode", e)
        }
        return 0
    }

    @JvmStatic
    fun getScheduledStudentsByCourse(semester: String, courseCode: String): ArrayList<ScheduleEntry> =
        TODO("getScheduledStudentsByCourse is not implemented yet")

    @JvmStatic
    fun getWaitlistedStudentsByCourse(semester: String, courseCode: String): ArrayList<ScheduleEntry> =
        TODO("getWaitlistedStudentsByCourse is not implemented yet")

    @JvmStatic
    fun dropStudentScheduleByCourse(semester: String, studentID: String, courseCode: String): Unit =
        TODO("dropStudentScheduleByCourse is not implemented yet")

    @JvmStatic
    fun dropScheduleByCourse(semester: String, courseCode: String): Unit =
        TODO("dropScheduleByCourse is not implemented yet")

    @JvmStatic
    fun updateScheduleEntry(semester: String, entry: ScheduleEntry): Unit =
        TODO("updateScheduleEntry is not implemented yet")
}
