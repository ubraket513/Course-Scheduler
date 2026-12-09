import java.sql.SQLException

object StudentQueries {
    /** Returns true if the student was inserted. */
    @JvmStatic
    fun addStudent(student: StudentEntry): Boolean = try {
        DBConnection.getConnection().prepareStatement(
            "INSERT INTO app.student (StudentID, FirstName, LastName) VALUES (?, ?, ?)"
        ).use {
            it.setString(1, student.studentID)
            it.setString(2, student.firstName)
            it.setString(3, student.lastName)
            it.executeUpdate() == 1
        }
    } catch (e: SQLException) {
        logError("Could not add student ${student.studentID}", e)
        false
    }

    @JvmStatic
    fun getAllStudents(): ArrayList<StudentEntry> {
        val students = ArrayList<StudentEntry>()
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT StudentID, FirstName, LastName FROM app.student ORDER BY StudentID"
            ).use { stmt ->
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        students.add(StudentEntry(rs.getString("StudentID"), rs.getString("FirstName"), rs.getString("LastName")))
                    }
                }
            }
        } catch (e: SQLException) {
            logError("Could not load students", e)
        }
        return students
    }

    /** Returns the student, or null if not found or the query fails. */
    @JvmStatic
    fun getStudent(studentID: String): StudentEntry? {
        try {
            DBConnection.getConnection().prepareStatement(
                "SELECT StudentID, FirstName, LastName FROM app.student WHERE StudentID = ?"
            ).use { stmt ->
                stmt.setString(1, studentID)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        return StudentEntry(rs.getString("StudentID"), rs.getString("FirstName"), rs.getString("LastName"))
                    }
                }
            }
        } catch (e: SQLException) {
            logError("Could not load student $studentID", e)
        }
        return null
    }

    @JvmStatic
    fun dropStudent(studentID: String): Unit = TODO("dropStudent is not implemented yet")
}
