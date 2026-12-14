package skywa1ker404.absencium.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import skywa1ker404.absencium.domain.ReminderKind

/**
 * One notification channel per purpose, so each kind of reminder can be silenced or changed on its own in the phone's settings.
 * Creating a channel that exists does nothing, so this is safe to call every time.
 */
object NotificationChannels {
    const val LECTURES = "lectures"
    const val EXAMS = "exams"
    const val EVENTS = "events"
    const val ATTENDANCE = "attendance"
    const val TODOS = "todos"
    private const val OLD_COMBINED = "reminders"

    fun forKind(kind: ReminderKind): String = when (kind) {
        ReminderKind.LECTURE -> LECTURES
        ReminderKind.EXAM -> EXAMS
        ReminderKind.EVENT -> EVENTS
        ReminderKind.LOW_ATTENDANCE -> ATTENDANCE
        ReminderKind.TODO -> TODOS
    }

    fun ensure(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_COMBINED)
        listOf(
            Triple(LECTURES, "Lecture reminders", "Shortly before a lecture starts."),
            Triple(EXAMS, "Exam reminders", "Days before an exam."),
            Triple(EVENTS, "Event reminders", "For the events you add yourself."),
            Triple(ATTENDANCE, "Attendance alerts", "When attendance falls under your goal."),
            Triple(TODOS, "To-do reminders", "For the to-dos you set a reminder on."),
        ).forEach { (id, name, description) ->
            manager.createNotificationChannel(
                NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT).apply { this.description = description },
            )
        }
    }
}
