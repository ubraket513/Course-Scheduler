import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val FormWidth = 340.dp

/** Main content on the left, a form card on the right. */
@Composable
private fun ListWithForm(list: @Composable (Modifier) -> Unit, form: @Composable () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        list(Modifier.weight(1f).fillMaxSize())
        Column(Modifier.width(FormWidth)) { form() }
    }
}

@Composable
private fun TextInput(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(value, onChange, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
}

@Composable
fun CoursesScreen(state: AppState) {
    ScreenHeader("Courses", state.currentSemester?.let { "Courses offered in $it" } ?: "Add a semester to start adding courses")
    var code by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var seats by remember { mutableStateOf("30") }

    ListWithForm(
        list = { modifier ->
            DataTable(
                columns = listOf(
                    TableColumn("Code", 1f) { Text(it.courseCode.orEmpty(), fontWeight = FontWeight.Medium) },
                    TableColumn("Description", 3f) { Text(it.courseDescription.orEmpty()) },
                    TableColumn<CourseEntry>("Open seats", 1f) { SeatsBadge(it.seats) },
                ),
                rows = state.courses,
                emptyMessage = "No courses yet",
                modifier = modifier,
            )
        },
        form = {
            SectionCard("Add course") {
                TextInput(code, { code = it }, "Course code")
                TextInput(description, { description = it }, "Description")
                TextInput(seats, { input -> seats = input.filter(Char::isDigit).take(4) }, "Seats")
                Button(
                    onClick = {
                        state.addCourse(code, description, seats.toIntOrNull()) {
                            code = ""; description = ""
                        }
                    },
                    enabled = state.currentSemester != null && code.isNotBlank() && description.isNotBlank() && seats.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add course") }
            }
        },
    )
}

@Composable
private fun SeatsBadge(seats: Int) {
    val colors = MaterialTheme.colorScheme
    if (seats > 0) {
        Badge("$seats open", colors.primaryContainer, colors.onPrimaryContainer)
    } else {
        Badge("Full", colors.tertiaryContainer, colors.onTertiaryContainer)
    }
}

@Composable
fun StudentsScreen(state: AppState) {
    ScreenHeader("Students", "${state.students.size} registered students")
    var id by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }

    ListWithForm(
        list = { modifier ->
            DataTable(
                columns = listOf(
                    TableColumn("Student ID", 1f) { Text(it.studentID.orEmpty(), fontWeight = FontWeight.Medium) },
                    TableColumn("First name", 1.5f) { Text(it.firstName.orEmpty()) },
                    TableColumn<StudentEntry>("Last name", 1.5f) { Text(it.lastName.orEmpty()) },
                ),
                rows = state.students,
                emptyMessage = "No students yet",
                modifier = modifier,
            )
        },
        form = {
            SectionCard("Add student") {
                TextInput(id, { id = it }, "Student ID")
                TextInput(first, { first = it }, "First name")
                TextInput(last, { last = it }, "Last name")
                Button(
                    onClick = { state.addStudent(id, first, last) { id = ""; first = ""; last = "" } },
                    enabled = id.isNotBlank() && first.isNotBlank() && last.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add student") }
            }
        },
    )
}

@Composable
fun ScheduleScreen(state: AppState) {
    ScreenHeader("Schedule", state.currentSemester?.let { "Register students for $it" } ?: "Add a semester first")
    var student by remember { mutableStateOf<StudentEntry?>(null) }
    var courseCode by remember { mutableStateOf<String?>(null) }
    var schedule by remember { mutableStateOf(emptyList<ScheduleEntry>()) }

    // Drop selections that no longer exist (e.g. after switching semesters).
    if (student != null && state.students.none { it.studentID == student?.studentID }) student = null
    if (courseCode != null && state.courses.none { it.courseCode == courseCode }) courseCode = null

    LaunchedEffect(student, state.currentSemester, state.scheduleVersion) {
        schedule = student?.let { state.scheduleFor(it) } ?: emptyList()
    }

    ListWithForm(
        list = { modifier ->
            DataTable(
                title = student?.let { "Courses for ${it.displayName}" } ?: "Select a student to see their courses",
                columns = listOf(
                    TableColumn("Course", 1f) { Text(it.courseCode.orEmpty(), fontWeight = FontWeight.Medium) },
                    TableColumn("Status", 1f) { StatusBadge(it.status) },
                    TableColumn<ScheduleEntry>("Registered", 2f) {
                        Text(it.timestamp?.toLocalDateTime()?.let(::formatTimestamp).orEmpty())
                    },
                ),
                rows = schedule,
                emptyMessage = if (student == null) "No student selected" else "No courses this semester",
                modifier = modifier,
            )
        },
        form = {
            SectionCard("Register") {
                Picker("Student", state.students, student, { "${it.displayName} (${it.studentID})" }, { student = it })
                Picker(
                    "Course",
                    state.courses,
                    state.courses.find { it.courseCode == courseCode },
                    { "${it.courseCode} · ${if (it.seats > 0) "${it.seats} open" else "full, waitlist"}" },
                    { courseCode = it.courseCode },
                )
                Button(
                    onClick = { state.register(student!!, courseCode!!) },
                    enabled = student != null && courseCode != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Register") }
            }
        },
    )
}

@Composable
private fun StatusBadge(status: String?) {
    val colors = MaterialTheme.colorScheme
    when (status) {
        "S" -> Badge("Scheduled", colors.primaryContainer, colors.onPrimaryContainer)
        "W" -> Badge("Waitlisted", colors.tertiaryContainer, colors.onTertiaryContainer)
        else -> Text(status.orEmpty())
    }
}

private val timestampFormat = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a")

private fun formatTimestamp(time: java.time.LocalDateTime): String = time.format(timestampFormat)

@Composable
fun SemestersScreen(state: AppState) {
    ScreenHeader("Semesters", "Choose the active semester from the top bar")
    var name by remember { mutableStateOf("") }

    ListWithForm(
        list = { modifier ->
            DataTable(
                columns = listOf(
                    TableColumn("Semester", 3f) { Text(it, fontWeight = FontWeight.Medium) },
                    TableColumn<String>("", 1f) {
                        if (it == state.currentSemester) {
                            Badge("Active", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    },
                ),
                rows = state.semesters,
                emptyMessage = "No semesters yet",
                modifier = modifier,
            )
        },
        form = {
            SectionCard("Add semester") {
                TextInput(name, { name = it }, "Name, e.g. Fall 2026")
                Button(
                    onClick = { state.addSemester(name) { name = "" } },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add semester") }
            }
        },
    )
}
