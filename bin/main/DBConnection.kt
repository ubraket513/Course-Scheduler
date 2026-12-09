import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.util.logging.Level
import java.util.logging.Logger

internal val log: Logger = Logger.getLogger("CourseScheduler")

internal fun logError(message: String, e: Exception) = log.log(Level.SEVERE, message, e)

/**
 * Single shared JDBC connection. Settings can be overridden with the environment variables
 * COURSE_SCHEDULER_DB_URL, COURSE_SCHEDULER_DB_USER and COURSE_SCHEDULER_DB_PASSWORD
 * (as environment variables or -D system properties).
 */
object DBConnection {
    private val url = setting("COURSE_SCHEDULER_DB_URL", "jdbc:derby://localhost:1527/CourseSchedulerDBDohyoungKodzk5572")
    private val user = setting("COURSE_SCHEDULER_DB_USER", "java")
    private val password = setting("COURSE_SCHEDULER_DB_PASSWORD", "java")

    /** A JVM system property wins over an environment variable of the same name. */
    private fun setting(name: String, default: String) = System.getProperty(name) ?: System.getenv(name) ?: default

    private var connection: Connection? = null

    /** Returns the open connection, reconnecting if it was closed or dropped. */
    @JvmStatic
    @Synchronized
    @Throws(SQLException::class)
    fun getConnection(): Connection {
        connection?.let { if (it.isValid(VALIDATION_TIMEOUT_SECONDS)) return it }
        return DriverManager.getConnection(url, user, password).also { connection = it }
    }

    private const val VALIDATION_TIMEOUT_SECONDS = 2
}
