package skywa1ker404.absencium.domain

import java.time.LocalDate
import skywa1ker404.absencium.data.calendar.CalendarData

/** One subject's final count in an archived semester. */
data class ArchivedSubject(val name: String, val present: Int, val held: Int) {
    val percent: Double? get() = if (held == 0) null else present * 100.0 / held
}

/** A finished semester kept as a snapshot: the counts as they stood on [archivedOn]. The timetable and marks themselves are not touched. */
data class ArchivedSemester(
    val name: String,
    val start: String,
    val end: String,
    val archivedOn: String,
    val subjects: List<ArchivedSubject>,
) {
    val present: Int get() = subjects.sumOf { it.present }
    val held: Int get() = subjects.sumOf { it.held }
    val percent: Double? get() = if (held == 0) null else present * 100.0 / held
}

private fun clean(text: String) = text.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

/** One semester per line, fields split by tabs: name, start, end, archived on, then name, present and held for each subject. */
fun encodeArchive(list: List<ArchivedSemester>): String = list.joinToString("\n") { s ->
    (listOf(clean(s.name), s.start, s.end, s.archivedOn) + s.subjects.flatMap { listOf(clean(it.name), it.present.toString(), it.held.toString()) })
        .joinToString("\t")
}

fun decodeArchive(text: String): List<ArchivedSemester> = text.lines().mapNotNull { line ->
    val f = line.split('\t')
    if (f.size < 4) return@mapNotNull null
    val subjects = f.drop(4).chunked(3).filter { it.size == 3 }.mapNotNull { (name, present, held) ->
        val p = present.toIntOrNull() ?: return@mapNotNull null
        val h = held.toIntOrNull() ?: return@mapNotNull null
        ArchivedSubject(name, p, h)
    }
    ArchivedSemester(f[0], f[1], f[2], f[3], subjects)
}

/** The counts as they stand now (inside the semester dates when those are set); null when nothing has been held yet. */
fun archiveSemester(data: CalendarData, name: String, today: LocalDate): ArchivedSemester? {
    val subjects = data.subjectAttendance().filter { it.held > 0 }.map { ArchivedSubject(it.subject.name, it.present, it.held) }
    if (subjects.isEmpty()) return null
    return ArchivedSemester(
        name = clean(name).ifBlank { "Semester ending $today" },
        start = data.semesterStart?.toString().orEmpty(),
        end = data.semesterEnd?.toString().orEmpty(),
        archivedOn = today.toString(),
        subjects = subjects,
    )
}

/** For each semester (oldest first), the change in the overall percentage since the one before it; null for the first or when a figure is missing. */
fun archiveChanges(list: List<ArchivedSemester>): List<Double?> = list.mapIndexed { i, s ->
    val now = s.percent
    val before = list.getOrNull(i - 1)?.percent
    if (now == null || before == null) null else now - before
}
