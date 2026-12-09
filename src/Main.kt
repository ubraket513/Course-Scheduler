import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.SQLException

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Course Scheduler",
        state = rememberWindowState(size = DpSize(1180.dp, 760.dp)),
    ) {
        window.minimumSize = java.awt.Dimension(960, 600)
        SchedulerTheme {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                ConnectionGate { App() }
            }
        }
    }
}

/** Shows the app only once the database is reachable, with a retry on failure. */
@Composable
private fun ConnectionGate(content: @Composable () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var connected by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        error = try {
            withContext(Dispatchers.IO) { DBConnection.getConnection() }
            connected = true
            null
        } catch (e: SQLException) {
            logError("Could not open database", e)
            e.message ?: "Unknown error"
        }
    }

    when {
        connected -> content()
        error != null -> Column(
            Modifier.fillMaxSize().padding(48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Can't reach the database", style = MaterialTheme.typography.headlineSmall)
            Text(error!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { error = null; attempt++ }) { Text("Try again") }
        }
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

private enum class Destination(val label: String, val icon: ImageVector) {
    Courses("Courses", Icons.AutoMirrored.Filled.List),
    Students("Students", Icons.Default.Person),
    Schedule("Schedule", Icons.Default.DateRange),
    Semesters("Semesters", Icons.Default.Settings),
}

@Composable
private fun App() {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val state = remember { AppState(scope, snackbar) }
    var destination by remember { mutableStateOf(Destination.Courses) }

    LaunchedEffect(Unit) { state.refreshAll() }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                Spacer(Modifier.padding(top = 8.dp))
                Destination.entries.forEach {
                    NavigationRailItem(
                        selected = destination == it,
                        onClick = { destination = it },
                        icon = { Icon(it.icon, contentDescription = null) },
                        label = { Text(it.label) },
                    )
                }
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.fillMaxSize()) {
                TopBar(state)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxSize().padding(28.dp)) {
                    when (destination) {
                        Destination.Courses -> CoursesScreen(state)
                        Destination.Students -> StudentsScreen(state)
                        Destination.Schedule -> ScheduleScreen(state)
                        Destination.Semesters -> SemestersScreen(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(state: AppState) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Course Scheduler", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Picker(
            label = "Semester",
            items = state.semesters,
            selected = state.currentSemester,
            itemLabel = { it },
            onSelect = { state.selectSemester(it) },
            modifier = Modifier.width(240.dp),
            placeholder = "No semesters",
        )
    }
}
