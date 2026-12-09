import java.sql.SQLException

object SemesterQueries {
    /** Returns true if the semester was inserted. */
    @JvmStatic
    fun addSemester(semester: String): Boolean = try {
        DBConnection.getConnection()
            .prepareStatement("INSERT INTO app.semester (Semester) VALUES (?)").use {
                it.setString(1, semester)
                it.executeUpdate() == 1
            }
    } catch (e: SQLException) {
        logError("Could not add semester '$semester'", e)
        false
    }

    @JvmStatic
    fun getSemesterList(): ArrayList<String> {
        val semesters = ArrayList<String>()
        try {
            DBConnection.getConnection()
                .prepareStatement("SELECT Semester FROM app.semester ORDER BY Semester").use { stmt ->
                    stmt.executeQuery().use { rs ->
                        while (rs.next()) semesters.add(rs.getString(1))
                    }
                }
        } catch (e: SQLException) {
            logError("Could not load semesters", e)
        }
        return semesters
    }
}
