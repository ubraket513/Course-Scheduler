import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** UI state shared by all screens. Database work runs off the UI thread. */
class AppState(private val scope: CoroutineScope, val snackbar: SnackbarHostState) {
    var semesters by mutableStateOf(emptyList<String>())
        private set
    var currentSemester by mutableStateOf<String?>(null)
        private set
    var courses by mutableStateOf(emptyList<CourseEntry>())
        private set
    var students by mutableStateOf(emptyList<StudentEntry>())
        private set

    /** Bumped whenever registrations change, so schedule views reload. */
    var scheduleVersion by mutableIntStateOf(0)
        private set

    fun refreshAll() = scope.launch {
        loadSemesters()
        loadCourses()
        students = io { StudentQueries.getAllStudents() }
    }

    fun selectSemester(semester: String) = scope.launch {
        currentSemester = semester
        loadCourses()
    }

    fun addSemester(name: String, onSuccess: () -> Unit) = scope.launch {
        val semester = name.trim()
        if (semester.isEmpty()) return@launch notify("Enter a semester name.")
        if (!io { SemesterQueries.addSemester(semester) }) {
            return@launch notify("Could not add semester $semester (it may already exist).")
        }
        loadSemesters()
        if (currentSemester == null) {
            currentSemester = semester
            loadCourses()
        }
        onSuccess()
        notify("Added semester $semester.")
    }

    fun addCourse(code: String, description: String, seats: Int?, onSuccess: () -> Unit) = scope.launch {
        val semester = currentSemester ?: return@launch notify("Add a semester first.")
        val courseCode = code.trim()
        val desc = description.trim()
        if (courseCode.isEmpty() || desc.isEmpty()) return@launch notify("Enter a course code and description.")
        if (seats == null || seats < 0) return@launch notify("Seats must be a whole number of 0 or more.")
        if (!io { CourseQueries.addCourse(CourseEntry(semester, courseCode, desc, seats)) }) {
            return@launch notify("Could not add course $courseCode (it may already exist).")
        }
        loadCourses()
        onSuccess()
        notify("Added $courseCode to $semester.")
    }

    fun addStudent(id: String, firstName: String, lastName: String, onSuccess: () -> Unit) = scope.launch {
        val student = StudentEntry(id.trim(), firstName.trim(), lastName.trim())
        if (listOf(student.studentID, student.firstName, student.lastName).any { it.isNullOrEmpty() }) {
            return@launch notify("Enter a student ID, first name and last name.")
        }
        if (!io { StudentQueries.addStudent(student) }) {
            return@launch notify("Could not add student ${student.studentID} (the ID may already exist).")
        }
        students = io { StudentQueries.getAllStudents() }
        onSuccess()
        notify("Added ${student.displayName}.")
    }

    fun register(student: StudentEntry, courseCode: String) = scope.launch {
        val semester = currentSemester ?: return@launch notify("Add a semester first.")
        val studentID = student.studentID ?: return@launch
        val name = student.displayName
        val message = when (io { ScheduleQueries.scheduleStudent(semester, courseCode, studentID) }) {
            ScheduleResult.SCHEDULED -> "$name is scheduled for $courseCode."
            ScheduleResult.WAITLISTED -> "$courseCode is full. $name has been waitlisted."
            ScheduleResult.ALREADY_REGISTERED -> "$name is already registered for $courseCode."
            ScheduleResult.COURSE_NOT_FOUND -> "$courseCode no longer exists in $semester."
            ScheduleResult.FAILED -> "Could not register $name for $courseCode."
        }
        loadCourses()
        scheduleVersion++
        notify(message)
    }

    suspend fun scheduleFor(student: StudentEntry): List<ScheduleEntry> {
        val semester = currentSemester ?: return emptyList()
        val studentID = student.studentID ?: return emptyList()
        return io { ScheduleQueries.getScheduleByStudent(semester, studentID) }
    }

    private suspend fun loadSemesters() {
        semesters = io { SemesterQueries.getSemesterList() }
        if (currentSemester !in semesters) currentSemester = semesters.firstOrNull()
    }

    private suspend fun loadCourses() {
        val semester = currentSemester
        courses = if (semester == null) emptyList() else io { CourseQueries.getAllCourses(semester) }
    }

    private suspend fun notify(message: String) {
        snackbar.showSnackbar(message)
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }
}

val StudentEntry.displayName: String get() = "$firstName $lastName"
