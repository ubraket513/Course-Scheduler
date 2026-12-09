import java.sql.Timestamp

/** A course offered in a semester. */
class CourseEntry(
    val semester: String?,
    val courseCode: String?,
    val courseDescription: String?,
    val seats: Int,
)

/** A student's registration in a course for a semester. */
class ScheduleEntry(
    val semester: String?,
    val courseCode: String?,
    val studentID: String?,
    val status: String?,
    val timestamp: Timestamp?,
)

class StudentEntry(
    val studentID: String?,
    val firstName: String?,
    val lastName: String?,
) {
    override fun toString(): String = "$firstName, $lastName"
}

class Semester(private val semester: String)
