package skywa1ker404.absencium.data.ai

import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.domain.countsPresent
import skywa1ker404.absencium.domain.countsAbsent
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import skywa1ker404.absencium.AppContainer
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.NoteKind
import skywa1ker404.absencium.data.db.NoteStatus
import skywa1ker404.absencium.data.db.Priority
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.data.db.SyllabusNodeEntity
import skywa1ker404.absencium.data.db.SyllabusStatus
import skywa1ker404.absencium.data.syllabus.SyllabusTree
import skywa1ker404.absencium.logging.DebugLogger
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/**
 * What the embedded Absencium AI chat can do inside the app: look things up (subjects, timetable, exams, holidays, attendance, syllabus,
 * notes) and create, change or delete them. It goes through the same repositories the screens use, so a deleted item lands in the Trash
 * and everything can be undone the same way. Looking things up runs by itself; every change, and reading a whole note, waits for the
 * student to approve it in the chat. Each lookup by name must match exactly one thing, otherwise the tool says so instead of guessing.
 */
class ChatAppTools(private val container: AppContainer, private val chatId: String? = null) {

    companion object {
        /**
         * The approval card of an Absencium tool in plain words: a title and what it will do, so nothing is approved blind.
         * Null for tools that are not Absencium's.
         */
        /** The steps of a plan as one line each, so the approval card can offer a tick box per step. Null for anything but a plan. */
        fun planSteps(toolName: String, arguments: String): List<String>? {
            if (toolName != "apply_plan") return null
            val args = runCatching { parser.parseToJsonElement(arguments) as? JsonObject }.getOrNull() ?: return null
            return (args["changes"] as? JsonArray).orEmpty().mapIndexed { i, c ->
                val o = c as? JsonObject ?: return@mapIndexed "${i + 1}."
                val op = (o["op"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                val details = o.entries.filter { it.key != "op" }.mapNotNull { (it.value as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { v -> v.isNotEmpty() } }
                    .joinToString(" · ") { it.replace("\n", " ").take(80) }
                "${op.replace("_", " ").replaceFirstChar { it.uppercase() }}: $details"
            }
        }

        fun skipPlanSteps(toolName: String, arguments: String, skipped: Set<Int>) {
            if (toolName != "apply_plan") return
            val key = (runCatching { parser.parseToJsonElement(arguments) as? JsonObject }.getOrNull()?.get("summary") as? JsonPrimitive)?.contentOrNull ?: return
            AiContext.skipSteps(key, skipped)
        }

        fun describe(toolName: String, arguments: String): Pair<String, String>? {
            val known = toolName in KINDS || toolName == "apply_plan" || toolName.startsWith("delete_") || toolName == "read_note"
            if (!known) return null
            val args = runCatching { parser.parseToJsonElement(arguments) as? JsonObject }.getOrNull() ?: return null
            fun value(e: JsonElement?): String = when (e) {
                is JsonPrimitive -> e.contentOrNull.orEmpty()
                else -> e?.toString().orEmpty()
            }
            fun label(k: String) = k.replace("_", " ").replaceFirstChar { it.uppercase() }
            fun lines(o: JsonObject, skip: Set<String> = emptySet()) = o.entries.filter { it.key !in skip && value(it.value).isNotBlank() }
                .joinToString("\n") { (k, v) -> "${label(k)}: ${value(v).trim().take(500)}" }
            fun title(op: String) = op.replace("_", " ").replaceFirstChar { it.uppercase() }
            if (toolName != "apply_plan") return title(toolName) to lines(args)
            val steps = (args["changes"] as? JsonArray).orEmpty().mapIndexed { i, c ->
                val o = c as? JsonObject ?: return@mapIndexed "${i + 1}."
                val op = value(o["op"])
                val details = o.entries.filter { it.key != "op" && value(it.value).isNotBlank() }.joinToString(" · ") { value(it.value).trim().replace("\n", " ").take(80) }
                "${i + 1}. ${title(op)}: $details"
            }
            val summary = value(args["summary"]).trim()
            return "Plan with ${steps.size} changes" to (if (summary.isNotEmpty()) summary + "\n\n" else "") + steps.joinToString("\n")
        }

        private val parser = kotlinx.serialization.json.Json

        /** The tools that change something, with the category folder each is listed under; used to describe them on the approval card. */
        const val MATERIAL_CHUNK = 12_000

        val KINDS = mapOf(
            "add_subject" to "subjects", "rename_subject" to "subjects",
            "add_note" to "notes", "update_note" to "notes", "append_to_note" to "notes", "set_note_status" to "notes",
            "add_timetable_slot" to "timetable", "update_timetable_slot" to "timetable",
            "add_exam" to "exams", "update_exam" to "exams",
            "add_holiday" to "holidays", "update_holiday" to "holidays",
            "set_attendance" to "attendance",
            "add_syllabus" to "syllabus", "set_syllabus_status" to "syllabus",
        )
        private val ROUTES: List<Pair<Regex, List<String>>> = listOf(
            Regex("attend|present|absent|bunk|skip|miss|percent|%|75") to listOf("Attendance"),
            Regex("timetable|schedule|lecture|class|slot|period|room|monday|tuesday|wednesday|thursday|friday|saturday|sunday|today|tomorrow") to listOf("Timetable", "Attendance"),
            Regex("exam|test|mark|grade|cgpa|gpa|result|score|paper") to listOf("Exams", "Study"),
            Regex("holiday|vacation|day off|leave") to listOf("Holidays"),
            Regex("note|vault|write|summar|draft|attach|tag|homework|assignment|essay|explain|material|pdf|file|document|photo|recording|sketch|version") to listOf("Vault and notes", "Materials", "Subjects"),
            Regex("syllabus|unit|chapter|topic|course|curriculum") to listOf("Syllabus", "Subjects"),
            Regex("trash|restore|deleted|recycle") to listOf("Trash"),
            Regex("flashcard|quiz|study|goal|pomodoro|revise|revision|event|remind|birthday|trip|meeting|plan") to listOf("Study", "Exams"),
            Regex("subject|course name|rename") to listOf("Subjects"),
        )

        /** The categories a message needs, always with the overview and search; null (every tool) when the message names none of them. */
        fun routedCategories(hint: String): Set<String>? {
            val text = hint.lowercase()
            if (text.isBlank()) return null
            val hits = ROUTES.filter { (rx, _) -> rx.containsMatchIn(text) }.flatMap { it.second }.toSet()
            return if (hits.isEmpty()) null else hits + "Overview and search"
        }

        /** The category folder of every tool in the assistant's Tools page. */
        val CATEGORIES: Map<String, String> = buildMap {
            put("app_overview", "Overview and search"); put("search_app", "Overview and search")
            listOf("list_subjects", "add_subject", "rename_subject", "delete_subject").forEach { put(it, "Subjects") }
            listOf("search_notes", "list_vault", "list_attachments", "read_note", "add_note", "update_note", "append_to_note", "delete_note", "set_note_status").forEach { put(it, "Vault and notes") }
            listOf("get_timetable", "add_timetable_slot", "update_timetable_slot", "delete_timetable_slot").forEach { put(it, "Timetable") }
            listOf("list_exams", "add_exam", "update_exam", "delete_exam").forEach { put(it, "Exams") }
            listOf("list_holidays", "add_holiday", "update_holiday", "delete_holiday").forEach { put(it, "Holidays") }
            listOf("get_attendance", "set_attendance").forEach { put(it, "Attendance") }
            listOf("get_syllabus", "add_syllabus", "set_syllabus_status", "edit_syllabus_topic", "move_syllabus_topic", "delete_syllabus_topic").forEach { put(it, "Syllabus") }
            put("read_material", "Materials")
            put("list_trash", "Trash"); put("restore_from_trash", "Trash")
            put("calendar_view", "Overview and search")
            listOf("set_exam_marks", "get_grades").forEach { put(it, "Exams") }
            put("set_subject_goals", "Attendance")
            listOf("list_note_versions", "restore_note_version").forEach { put(it, "Vault and notes") }
            listOf("move_note", "bulk_move_notes", "bulk_delete_notes", "duplicate_note").forEach { put(it, "Vault and notes") }
            put("bulk_set_attendance", "Attendance")
            listOf("add_flashcards", "list_flashcards", "add_study_goal", "list_study_goals", "complete_study_goal", "add_event", "list_events").forEach { put(it, "Study") }
        }

        /** What one step of a plan may be: only adding and changing, never deleting. */
        val PLAN_OPS = listOf("add_subject", "add_note", "append_to_note", "add_timetable_slot", "add_exam", "add_holiday", "set_attendance", "add_syllabus", "set_syllabus_status", "set_note_status")

        val APP_PROMPT: String by lazy { """You are Absencium AI, the assistant built into Absencium, the student's offline college companion app (attendance, timetable, exams, holidays, notes, syllabus, Vault). The Vault is the student's notes and drafts, their attachments (photos, documents, recordings) and their study guides: use list_vault, search_notes, list_attachments and read_note for it.
You can look things up and change them with the app tools. Look the answer up with a tool instead of guessing, and never say something was added, changed or deleted unless the tool answered ok.
Rules for changes: (1) Today's date and weekday come from app_overview; work out every date from it and never guess one. Pass weekday along with a date when you know it. (2) Before adding anything, look it up first (list_subjects, get_timetable, list_exams, list_holidays, list_vault, get_syllabus) and do not add what already exists. (3) For two or more changes, or anything in bulk, use apply_plan once with a plain-words summary instead of many separate calls, so the student approves once. To delete several syllabus topics, call delete_syllabus_topic once with all their titles in topics (one per line); never one call per topic. Do each change once; if a tool answered ok, do not repeat it, and if it refused, read why instead of trying again. (4) A syllabus goes into add_syllabus, a lecture into the timetable, an exam into exams, a holiday into holidays. Never put a syllabus, timetable, exam list or study material into a note. Notes are only for text the student asked to keep as a note. (5) Study material and files can only be added by the student in the app. (6) When the request is unclear (which subject, which date, which time), ask the student instead of guessing.
A message may hold links the student attached from the Vault: [Vault note: title (id N)], [Vault syllabus: subject] or [Vault syllabus: subject › unit, chapter or topic] (only that part of the syllabus) and [Vault material: name, subject (id N)]. A link is only a reference, not the content: read a note with read_note, a syllabus with get_syllabus, and look a material up with list_vault only when the question needs it. Read a material's text with read_material (long ones in parts with offset) only when the question needs it.
How to work: think only as much as the request needs. A clear request (add, move, mark, list, explain) takes a few lines of thinking, then act: at most one look-up per area, then the change; do not re-check what a tool already told you, and do not list options when one reading is clearly meant. Ask only when something that changes the result is missing (which subject, which date or time, which year).
Know-how: "next Monday" is the first Monday after today, "this Friday" the coming Friday, "tomorrow" is today plus one; check the weekday you worked out against app_overview. A break such as "5 to 8 Nov" is ONE add_holiday with date and end_date, never one call per day. Attendance percentage is present / (present + absent); cancelled and excused are left out. Each subject has its own attendance goal (set_subject_goals; 0 goes back to the general goal); get_attendance and app_overview give goal, can_still_miss and must_attend_to_reach_goal, so use those numbers instead of working them out. Exams take notes (what they cover) and a priority; a holiday has an auto_skip switch (its lectures are marked skipped) and a priority. Lectures carry a teacher and a type (lecture, practical, lab, tutorial); get_timetable can search by subject, room, teacher or type. When the student pastes or photographs a timetable, an exam schedule or a holiday list, read every row and add them all in one apply_plan, asking only for what the text does not give. If some steps of a plan fail, say which and why in one line and never redo the ones that worked.
Changes wait for the student's approval in the chat. Deleted items go to the Trash and can be restored. Dates are YYYY-MM-DD and times HH:mm. Keep answers short and plain.""" + "\n" + NOTE_RULES }

        private val NOTE_RULES: String = """
Writing notes: put the whole note inside the tool call (add_note body, append_to_note text), never write it in the chat first, and afterwards tell the student what was saved from the tool's answer instead of writing a different version.
Finding the note: when the student says "add this to the note", "in my note" or names a note, search_notes first and use append_to_note on the match (or on recent_note from app_overview when they say "this note"). Create a new note only when the student asks for a new one or nothing matches. If two or more notes could be meant, or you are not sure which one, ask which.
${NotePrompts.STYLE_GUIDE}
${NotePrompts.EDITOR}
""".trimIndent()

    }

    /**
     * The tools for one request, as the assistant allows them: a tool it switched off is left out (and cannot be part of a plan either),
     * one it set to run by itself never asks, one it set to ask always asks, and every other tool keeps its own default.
     * Looking things up runs by itself and every change asks first, unless the assistant says otherwise.
     */
    fun tools(policy: me.rerere.rikkahub.AiHost.ToolPolicy = me.rerere.rikkahub.AiHost.ToolPolicy(), hint: String = ""): List<Tool> {
        // Only the tools for the subjects the message talks about are sent (every tool costs tokens on every request); a message that
        // names none of them, such as "yes, do it", keeps the whole list so a follow-up never loses a tool it needs.
        val routed = routedCategories(hint)
        val base = baseTools().filter { it.name !in policy.off && (routed == null || CATEGORIES[it.name] in routed) }
        fun effective(t: Tool) = when {
            policy.autoAll -> ToolApprovalMode.Auto
            t.name in policy.auto -> ToolApprovalMode.Auto
            t.name in policy.ask -> ToolApprovalMode.RequiresApproval
            else -> t.approvalMode
        }
        val byName = base.associateBy { it.name }
        val plan = planTool(byName)
        // A plan asks once, unless every kind of step it may hold has been set to run by itself.
        val planAuto = byName.filterKeys { it in PLAN_OPS }.values.all { effective(it) == ToolApprovalMode.Auto }
        return base.map { it.copy(approvalMode = effective(it)) } + plan.copy(approvalMode = if (planAuto) ToolApprovalMode.Auto else ToolApprovalMode.RequiresApproval)
    }

    /** Every tool with its category folder, for the assistant's Tools page. */
    fun catalog(): List<me.rerere.rikkahub.AiHost.ToolInfo> = baseTools().map { t ->
        me.rerere.rikkahub.AiHost.ToolInfo(
            name = t.name,
            title = t.name.replace("_", " ").replaceFirstChar { it.uppercase() },
            description = t.description.substringBefore(". ").trim().removeSuffix("."),
            category = CATEGORIES[t.name] ?: "Other",
            asksByDefault = t.approvalMode == ToolApprovalMode.RequiresApproval,
        )
    }

    private fun baseTools(): List<Tool> = listOf(
        // Looking things up
        read("app_overview", "Today's date, the subjects, the lectures today, upcoming exams and the attendance percentage per subject. Call this first when the question is about the student's college life.", emptyMap()) { overview() }.copy(systemPrompt = { _, _ -> APP_PROMPT }),
        read("list_subjects", "All subjects.", emptyMap()) { subjectsJson() },
        read("get_timetable", "The weekly timetable. Optional day (MONDAY..SUNDAY) to get one day only, an optional room to list only the lectures held there, and an optional search that matches the subject, room, teacher or type (LECTURE, PRACTICAL, LAB, TUTORIAL) like the search field in the app.", mapOf("day" to text("MONDAY..SUNDAY"), "room" to text("Room, optional"), "search" to text("Words from the subject, room, teacher or type, optional"))) { a -> timetable(a.str("day"), a.str("room"), a.str("search")) },
        read("list_exams", "Exams with dates and rooms. upcoming_only defaults to true.", mapOf("upcoming_only" to bool("Only exams from today on"))) { a -> exams(a.bool("upcoming_only") ?: true) },
        read("list_holidays", "Holidays from today on, or all of them when all is true.", mapOf("all" to bool("Include past holidays"))) { a -> holidays(a.bool("all") ?: false) },
        read("get_attendance", "Attendance counts (present, absent, cancelled, percentage) for one subject or all, and its last 15 marked days.", mapOf("subject" to text("Subject name; leave out for all"))) { a -> attendance(a.str("subject")) },
        read("get_syllabus", "The syllabus topics of one subject with their progress.", mapOf("subject" to text("Subject name")), required = listOf("subject")) { a -> syllabus(a.req("subject")) },
        read("search_notes", "Searches note titles, text, tags and attachment text. Returns id, subject, title and a short snippet.", mapOf("query" to text("Words to look for"), "subject" to text("Optional subject name")), required = listOf("query")) { a -> searchNotes(a.req("query"), a.str("subject")) },
        read("list_vault", "The Vault: the student's notes (with status ACTIVE, FINISHED or DRAFT, tags and how many attachments each has) and the study guides (question papers, syllabus files, answer banks) per subject. Optional subject and status filters.", mapOf("subject" to text("Optional subject name"), "status" to text("Optional ACTIVE, FINISHED or DRAFT"))) { a -> vault(a.str("subject"), a.str("status")) },
        read("list_attachments", "The photos, documents, recordings and sketches attached to one note, with the text read from them.", mapOf("note_id" to num("Note id from list_vault or search_notes")), required = listOf("note_id")) { a -> attachments(a.long("note_id")) },
        read("list_note_versions", "The earlier texts of a note (the newest 20), newest first, with their ids.", mapOf("note_id" to num("Note id")), required = listOf("note_id")) { a ->
            val versions = container.database.noteVersionDao().forNote(a.long("note_id") ?: return@read fail("note_id is missing."))
            buildJsonObject {
                put("versions", buildJsonArray {
                    versions.forEach { add(buildJsonObject { put("id", it.id); put("title", it.title); put("saved_at", java.time.Instant.ofEpochMilli(it.savedAt).toString()); put("characters", it.bodyText.length); put("start", it.bodyText.take(120)) }) }
                })
            }
        },
        read("get_grades", "Marks per subject from the exams that have marks: percentage, pass mark, pass or fail, and the overall percentage with CGPA on 10 and GPA on 4.", emptyMap()) { gradesJson() },
        read("list_trash", "Everything in the Trash (notes, exams, holidays, lectures) with the key to restore each.", emptyMap()) { trashJson() },
        read("calendar_view", "One month of the calendar: per day the holiday, the exams and the attendance marked. month is YYYY-MM (default this month).", mapOf("month" to text("YYYY-MM"))) { a -> calendarView(a.str("month")) },
        read("search_app", "Searches everything by words: subjects, notes, exams, holidays and syllabus topics.", mapOf("query" to text("Words to look for")), required = listOf("query")) { a -> searchApp(a.req("query")) },
        write("read_note", "Reads the whole text of one note (the student approves each time, because it is sent to the AI provider).", mapOf("note_id" to num("Note id from search_notes")), required = listOf("note_id"), needsApproval = true) { a -> readNote(a.long("note_id")) },

        // Creating and changing
        write("add_subject", "Adds a subject.", mapOf("name" to text("Subject name")), required = listOf("name")) { a -> subjectResult(container.subjectRepository.add(a.req("name")), "Added the subject.") },
        write("rename_subject", "Renames a subject.", mapOf("subject" to text("Current name"), "new_name" to text("New name")), required = listOf("subject", "new_name")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            subjectResult(container.subjectRepository.rename(s, a.req("new_name")), "Renamed.")
        },
        write("delete_subject", "Deletes a subject. It is refused while the subject still has entries.", mapOf("subject" to text("Subject name")), required = listOf("subject")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            subjectResult(container.subjectRepository.delete(s), "Deleted the subject.")
        },
        write("add_note", "Adds a text note to a subject's Vault, only when the student asked to keep something as a note. Never use it for a syllabus (use add_syllabus), a timetable, exams or study material.", mapOf("subject" to text("Subject name"), "title" to text("Note title"), "body" to text("Note text"), "kind" to text("TEXT (default), AI_NOTES for notes written by the AI, or HOMEWORK for a solved homework"), "date" to text("Day the note is for, YYYY-MM-DD, optional"), "syllabus_topic" to text("Title of the syllabus topic to file it under, optional")), required = listOf("subject", "title", "body")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val title = a.req("title").trim()
            if (Regex("syllabus|timetable|time table|exam schedule", RegexOption.IGNORE_CASE).containsMatchIn(title)) return@write fail("A syllabus belongs in add_syllabus and a timetable in add_timetable_slot, not in a note.")
            val existing = container.database.noteDao().observeAll().first().filter { it.subjectId == s.id && similarTitle(it.title, title) }
            if (existing.isNotEmpty()) return@write fail("${s.name} already has ${existing.joinToString { "\"${it.title}\" (id ${it.id})" }}. Add to that note with append_to_note, or ask the student which note they mean. Only create a new note when they asked for a new one.")
            val body = a.req("body")
            val kind = a.str("kind")?.let { k -> runCatching { NoteKind.valueOf(k.trim().uppercase()) }.getOrNull() } ?: NoteKind.TEXT
            val day = a.str("date")?.let { date(it) }
            val id = if (kind == NoteKind.TEXT && day == null) container.vaultRepository.saveNote(0, s.id, title, body, NoteStatus.ACTIVE)
            else container.vaultRepository.createEntry(s.id, title, kind, body, day, emptyList())
            a.str("syllabus_topic")?.let { t -> syllabusNode(s.id, t)?.let { container.database.noteDao().setSyllabusNode(id, it.id) } }
            saved("Added the note to ${s.name}.", id, title, body)
        },
        write("update_note", "Changes the title and/or text of a note. append_text is added to the end of the existing text.", mapOf("note_id" to num("Note id"), "title" to text("New title"), "body" to text("New full text (replaces the old text)"), "append_text" to text("Text to add at the end")), required = listOf("note_id")) { a ->
            val note = container.vaultRepository.getNote(a.long("note_id") ?: return@write fail("note_id is missing.")) ?: return@write fail("No such note.")
            val body = a.str("body") ?: (note.bodyText + (a.str("append_text")?.let { "\n$it" } ?: ""))
            val title = a.str("title") ?: note.title
            container.vaultRepository.saveNote(note.id, note.subjectId, title, body, note.status, note.tags)
            saved("Note updated.", note.id, title, body)
        },
        write("append_to_note", "Adds text at the end of an existing note. Use this, not add_note, whenever the student says to add something to a note. note_id is from search_notes, or \"recent\" for the note the student just had open.", mapOf("note_id" to text("Note id, or recent"), "text" to text("The text to add, in the note formatting")), required = listOf("note_id", "text")) { a ->
            val id = noteId(a.req("note_id")) ?: return@write fail("No note is meant by that. Use search_notes or ask the student which note.")
            val note = container.vaultRepository.getNote(id) ?: return@write fail("No such note.")
            val body = note.bodyText.trimEnd() + "\n\n" + a.req("text").trim()
            container.vaultRepository.saveNote(note.id, note.subjectId, note.title, body, note.status, note.tags)
            saved("Added to the note.", note.id, note.title, a.req("text").trim())
        },
        write("delete_note", "Moves a note to the Trash.", mapOf("note_id" to num("Note id")), required = listOf("note_id")) { a ->
            val note = container.vaultRepository.getNote(a.long("note_id") ?: return@write fail("note_id is missing.")) ?: return@write fail("No such note.")
            container.vaultRepository.deleteNote(note)
            ok("Moved the note to the Trash.")
        },
        write("set_note_status", "Moves a note between the Vault states: ACTIVE, FINISHED or DRAFT.", mapOf("note_id" to num("Note id"), "status" to text("ACTIVE, FINISHED or DRAFT")), required = listOf("note_id", "status")) { a ->
            val note = container.vaultRepository.getNote(a.long("note_id") ?: return@write fail("note_id is missing.")) ?: return@write fail("No such note.")
            val status = runCatching { NoteStatus.valueOf(a.req("status").trim().uppercase()) }.getOrNull() ?: return@write fail("Status must be ACTIVE, FINISHED or DRAFT.")
            container.vaultRepository.setNoteStatus(note, status)
            ok("Note is now ${status.name}.")
        },
        write("add_timetable_slot", "Adds a weekly lecture.", mapOf("subject" to text("Subject name"), "day" to text("MONDAY..SUNDAY"), "start" to text("HH:mm"), "end" to text("HH:mm"), "room" to text("Room, optional"), "teacher" to text("Teacher, optional"), "type" to text("LECTURE (default), PRACTICAL, LAB or TUTORIAL")), required = listOf("subject", "day", "start", "end")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val start = time(a.req("start")) ?: return@write fail("Start must look like 09:30.")
            val end = time(a.req("end")) ?: return@write fail("End must look like 10:30.")
            if (!end.isAfter(start)) return@write fail("The lecture must end after it starts.")
            val d = day(a.req("day")) ?: return@write fail("Unknown day.")
            val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
            container.database.timetableDao().observeAll().first()
                .firstOrNull { it.dayOfWeek == d && it.startTime < end && start < it.endTime && (it.subjectId == s.id || it.startTime == start) }
                ?.let { return@write fail("${d.name} already has ${names[it.subjectId].orEmpty()} at ${it.startTime}-${it.endTime}, which overlaps. Change that lecture with update_timetable_slot instead of adding another.") }
            container.calendarRepository.addSlot(d, s.id, start, end, a.str("room"), a.str("type")?.let { t -> runCatching { skywa1ker404.absencium.data.db.LectureType.valueOf(t.trim().uppercase()) }.getOrNull() } ?: skywa1ker404.absencium.data.db.LectureType.LECTURE, a.str("teacher"))
            ok("Added to the timetable.")
        },
        write("update_timetable_slot", "Moves or edits a lecture. Identify it by subject and day (and start when the subject has several that day).", mapOf("subject" to text("Subject name"), "day" to text("Current day"), "start" to text("Current start HH:mm, only if needed"), "new_day" to text("New day"), "new_start" to text("New start HH:mm"), "new_end" to text("New end HH:mm"), "room" to text("New room"), "teacher" to text("New teacher")), required = listOf("subject", "day")) { a ->
            val slot = slot(a) ?: return@write fail("No single lecture matches. Say the subject, day and start time.")
            val changed = slot.copy(
                dayOfWeek = a.str("new_day")?.let { day(it) } ?: slot.dayOfWeek,
                startTime = a.str("new_start")?.let { time(it) } ?: slot.startTime,
                endTime = a.str("new_end")?.let { time(it) } ?: slot.endTime,
                roomNumber = a.str("room") ?: slot.roomNumber,
                teacher = a.str("teacher") ?: slot.teacher,
            )
            if (!changed.endTime.isAfter(changed.startTime)) return@write fail("The lecture must end after it starts.")
            container.calendarRepository.updateSlot(changed)
            ok("Timetable changed.")
        },
        write("delete_timetable_slot", "Moves a lecture to the Trash.", mapOf("subject" to text("Subject name"), "day" to text("Day"), "start" to text("Start HH:mm, only if needed")), required = listOf("subject", "day")) { a ->
            val slot = slot(a) ?: return@write fail("No single lecture matches. Say the subject, day and start time.")
            container.calendarRepository.deleteSlot(slot)
            ok("Moved the lecture to the Trash.")
        },
        write("add_exam", "Adds an exam.", mapOf("subject" to text("Subject name"), "title" to text("Exam title"), "date" to text("YYYY-MM-DD"), "room" to text("Room"), "weightage" to num("Weightage percent"), "notes" to text("What the exam covers (syllabus notes), optional"), "priority" to text("HIGH, NORMAL or LOW"), "weekday" to text("Weekday of that date, to double-check it")), required = listOf("subject", "title", "date")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val d = date(a.req("date")) ?: return@write fail("Date must look like 2026-12-05.")
            dateProblem(d, a.str("weekday"), future = true)?.let { return@write fail(it) }
            val title = a.req("title").trim()
            container.database.examDao().observeAll().first()
                .firstOrNull { it.subjectId == s.id && (it.date == d || it.title.trim().equals(title, true)) }
                ?.let { return@write fail("${s.name} already has the exam \"${it.title}\" on ${it.date}. Use update_exam to change it instead of adding another.") }
            container.calendarRepository.addExam(s.id, d, title, a.dbl("weightage"), a.str("room"), a.str("notes")?.takeIf { it.isNotBlank() }, priorityOf(a.str("priority"), Priority.HIGH))
            ok("Exam added.")
        },
        write("update_exam", "Changes an exam found by words in its title or subject.", mapOf("match" to text("Words from the exam title or subject"), "title" to text("New title"), "date" to text("New date YYYY-MM-DD"), "room" to text("New room"), "subject" to text("Move the exam to this subject"), "weightage" to num("New weightage percent"), "notes" to text("New syllabus notes"), "priority" to text("HIGH, NORMAL or LOW")), required = listOf("match")) { a ->
            val exam = exam(a.req("match")) ?: return@write fail("No single exam matches \"${a.req("match")}\".")
            val newSubject = a.str("subject")?.takeIf { it.isNotBlank() }?.let { subject(it) ?: return@write missing(it) }
            val newDate = a.str("date")?.takeIf { it.isNotBlank() }?.let { date(it) ?: return@write fail("Date must look like 2026-12-05.") } ?: exam.date
            container.calendarRepository.updateExam(exam.copy(subjectId = newSubject?.id ?: exam.subjectId, title = a.str("title") ?: exam.title, date = newDate, room = a.str("room") ?: exam.room, weightage = a.dbl("weightage") ?: exam.weightage, syllabusNotes = a.str("notes") ?: exam.syllabusNotes, priority = priorityOf(a.str("priority"), exam.priority)))
            ok("Exam changed.")
        },
        write("delete_exam", "Moves an exam to the Trash.", mapOf("match" to text("Words from the exam title or subject")), required = listOf("match")) { a ->
            val exam = exam(a.req("match")) ?: return@write fail("No single exam matches \"${a.req("match")}\".")
            container.calendarRepository.deleteExam(exam)
            ok("Moved the exam to the Trash.")
        },
        write("add_holiday", "Adds a holiday on one day, or on every day from date to end_date (a break of several days, at most a year). Days that already have a holiday are left as they are.", mapOf("date" to text("YYYY-MM-DD, the first day"), "end_date" to text("YYYY-MM-DD, the last day, only for a break of several days"), "title" to text("Holiday name"), "auto_skip" to bool("Mark that day's lectures as skipped automatically (default true)"), "priority" to text("HIGH, NORMAL or LOW"), "weekday" to text("Weekday of the first date, to double-check it")), required = listOf("date", "title")) { a ->
            val d = date(a.req("date")) ?: return@write fail("Date must look like 2026-12-25.")
            dateProblem(d, a.str("weekday"), future = false)?.let { return@write fail(it) }
            val last = a.str("end_date")?.takeIf { it.isNotBlank() }?.let { date(it) ?: return@write fail("end_date must look like 2026-12-28.") } ?: d
            if (last.isBefore(d)) return@write fail("end_date ($last) is before date ($d).")
            dateProblem(last, null, future = false)?.let { return@write fail(it) }
            if (java.time.temporal.ChronoUnit.DAYS.between(d, last) >= 366) return@write fail("A break can be at most a year long. Split it.")
            val (added, skipped) = container.calendarRepository.addHolidayRange(d, last, a.req("title"), a.bool("auto_skip") ?: true, priorityOf(a.str("priority"), Priority.LOW))
            when {
                added == 0 -> fail(if (last == d) "That day already has a holiday." else "Every day from $d to $last already has a holiday.")
                last == d -> ok("Holiday added.")
                else -> ok("Holiday added on $added day${if (added == 1) "" else "s"}" + if (skipped > 0) " ($skipped already had one)." else ".")
            }
        },
        write("update_holiday", "Renames a holiday or moves it to another day. Identify it by its date.", mapOf("date" to text("YYYY-MM-DD, the holiday's current day"), "title" to text("New name"), "new_date" to text("YYYY-MM-DD, the new day"), "auto_skip" to bool("Mark that day's lectures as skipped automatically"), "priority" to text("HIGH, NORMAL or LOW")), required = listOf("date")) { a ->
            val h = container.database.holidayDao().getForDate(date(a.req("date")) ?: return@write fail("Date must look like 2026-12-25.")) ?: return@write fail("No holiday on that day.")
            val newDate = a.str("new_date")?.takeIf { it.isNotBlank() }?.let { date(it) ?: return@write fail("new_date must look like 2026-12-26.") } ?: h.date
            dateProblem(newDate, null, future = false)?.let { return@write fail(it) }
            val changed = h.copy(date = newDate, title = a.str("title")?.takeIf { it.isNotBlank() } ?: h.title, autoSkip = a.bool("auto_skip") ?: h.autoSkip, priority = priorityOf(a.str("priority"), h.priority))
            if (container.calendarRepository.updateHoliday(changed)) ok("Holiday changed.") else fail("$newDate already has a holiday.")
        },
        write("delete_holiday", "Moves the holiday on a date to the Trash, or every holiday from date to end_date.", mapOf("date" to text("YYYY-MM-DD"), "end_date" to text("YYYY-MM-DD, the last day, to remove a whole break")), required = listOf("date")) { a ->
            val first = date(a.req("date")) ?: return@write fail("Date must look like 2026-12-25.")
            val last = a.str("end_date")?.takeIf { it.isNotBlank() }?.let { date(it) ?: return@write fail("end_date must look like 2026-12-28.") } ?: first
            if (last.isBefore(first)) return@write fail("end_date ($last) is before date ($first).")
            var removed = 0
            var day = first
            while (!day.isAfter(last) && removed < 366) {
                container.database.holidayDao().getForDate(day)?.let { container.calendarRepository.deleteHoliday(it); removed++ }
                day = day.plusDays(1)
            }
            if (removed == 0) fail("No holiday on that day.") else ok(if (removed == 1) "Moved the holiday to the Trash." else "Moved $removed holiday days to the Trash.")
        },
        write("set_attendance", "Marks a subject PRESENT, ABSENT, CANCELLED, EXCUSED (a medical or approved absence, left out of the percentage like CANCELLED), BUNKED (skipped on purpose, counts as absent) or EXTRA (an extra class attended, counts as present) on a date that is today or earlier. Marking the same status again does nothing.", mapOf("subject" to text("Subject name"), "date" to text("YYYY-MM-DD"), "status" to text("PRESENT, ABSENT or CANCELLED"), "weekday" to text("Weekday of that date, to double-check it")), required = listOf("subject", "date", "status")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val status = runCatching { AttendanceStatus.valueOf(a.req("status").trim().uppercase()) }.getOrNull() ?: return@write fail("Status must be PRESENT, ABSENT, CANCELLED or EXCUSED.")
            val d = date(a.req("date")) ?: return@write fail("Date must look like 2026-12-05.")
            dateProblem(d, a.str("weekday"), future = false)?.let { return@write fail(it) }
            if (d.isAfter(AppClock.today())) return@write fail("Attendance can only be marked for today or an earlier day.")
            if (container.database.holidayDao().getForDate(d) != null) return@write fail("That day is a holiday.")
            if (container.database.timetableDao().observeAll().first().none { it.subjectId == s.id && it.dayOfWeek == d.dayOfWeek }) return@write fail("${s.name} has no lecture on ${d.dayOfWeek.name} in the timetable.")
            val current = container.database.attendanceDao().getFor(s.id, d)
            if (current?.status == status) return@write ok("Already marked ${status.name}.")
            container.calendarRepository.setAttendance(s.id, d, status)
            ok("Attendance marked.")
        },
        write("set_exam_marks", "Records the marks of an exam once the result is known.", mapOf("subject" to text("Subject name"), "title" to text("Exam title"), "marks_obtained" to num("Marks the student got"), "max_marks" to num("What the exam was out of")), required = listOf("subject", "title", "marks_obtained", "max_marks")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val exam = container.database.examDao().observeAll().first().filter { it.subjectId == s.id && it.title.contains(a.req("title").trim(), true) }.singleOrNull()
                ?: return@write fail("No single exam of ${s.name} matches \"${a.req("title")}\".")
            val got = a.dbl("marks_obtained") ?: return@write fail("marks_obtained is missing.")
            val max = a.dbl("max_marks") ?: return@write fail("max_marks is missing.")
            if (max <= 0 || got < 0 || got > max) return@write fail("Marks must be between 0 and the maximum.")
            container.database.examDao().update(exam.copy(marksObtained = got, maxMarks = max))
            ok("Saved ${trim(got)} out of ${trim(max)} for ${exam.title}.")
        },
        write("set_subject_goals", "Sets the pass mark (percent of marks) and/or the attendance goal (percent) of a subject.", mapOf("subject" to text("Subject name"), "pass_mark" to num("Percent needed to pass, 1 to 100"), "attendance_goal" to num("Attendance percent to keep for this subject, 1 to 100; 0 goes back to the general goal")), required = listOf("subject")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val pass = a.dbl("pass_mark")
            val goal = a.long("attendance_goal")
            if (pass == null && goal == null) return@write fail("Give a pass_mark or an attendance_goal.")
            if (pass != null && pass !in 1.0..100.0 || goal != null && goal !in 0L..100L) return@write fail("Percentages must be between 1 and 100 (0 for the general goal).")
            container.database.subjectDao().update(s.copy(passMark = pass ?: s.passMark, attendanceGoal = if (goal == null) s.attendanceGoal else goal.toInt().takeIf { it > 0 }))
            ok("Updated the goals of ${s.name}.")
        },
        write("restore_note_version", "Puts back an earlier text of a note (from list_note_versions). The current text is kept as a version first.", mapOf("version_id" to num("Version id")), required = listOf("version_id")) { a ->
            val v = container.database.noteVersionDao().getById(a.long("version_id") ?: return@write fail("version_id is missing.")) ?: return@write fail("There is no such version.")
            val note = container.vaultRepository.getNote(v.noteId) ?: return@write fail("The note no longer exists.")
            container.vaultRepository.saveNote(note.id, note.subjectId, v.title, v.bodyText, note.status, note.tags)
            ok("Restored the earlier text of \"${v.title}\".")
        },
        write("restore_from_trash", "Brings one item back from the Trash. key is from list_trash, like NOTE-12.", mapOf("key" to text("Key from list_trash")), required = listOf("key")) { a ->
            val item = container.trashRepository.items.first().firstOrNull { it.key.equals(a.req("key").trim(), true) } ?: return@write fail("Nothing in the Trash has that key.")
            container.trashRepository.restore(item)
            ok("Restored \"${item.title}\".")
        },
        write("move_note", "Moves a note to another subject.", mapOf("note_id" to num("Note id"), "subject" to text("Subject to move it to")), required = listOf("note_id", "subject")) { a ->
            val note = container.vaultRepository.getNote(a.long("note_id") ?: return@write fail("note_id is missing.")) ?: return@write fail("No such note.")
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            container.vaultRepository.saveNote(note.id, s.id, note.title, note.bodyText, note.status, note.tags)
            ok("Moved the note to ${s.name}.")
        },
        write("bulk_move_notes", "Moves several notes to another subject.", mapOf("note_ids" to text("Note ids separated by commas"), "subject" to text("Subject to move them to")), required = listOf("note_ids", "subject")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            var moved = 0
            for (id in a.req("note_ids").split(',', ' ', ';').mapNotNull { it.trim().toLongOrNull() }.distinct().take(50)) {
                val note = container.vaultRepository.getNote(id) ?: continue
                container.vaultRepository.saveNote(note.id, s.id, note.title, note.bodyText, note.status, note.tags)
                moved++
            }
            ok("Moved $moved notes to ${s.name}.")
        },
        write("bulk_delete_notes", "Moves several notes to the Trash.", mapOf("note_ids" to text("Note ids separated by commas")), required = listOf("note_ids")) { a ->
            var gone = 0
            for (id in a.req("note_ids").split(',', ' ', ';').mapNotNull { it.trim().toLongOrNull() }.distinct().take(50)) {
                val note = container.vaultRepository.getNote(id) ?: continue
                container.vaultRepository.deleteNote(note)
                gone++
            }
            ok("Moved $gone notes to the Trash.")
        },
        write("duplicate_note", "Makes a copy of a note's title and text in the same subject (attachments are not copied).", mapOf("note_id" to num("Note id")), required = listOf("note_id")) { a ->
            val note = container.vaultRepository.getNote(a.long("note_id") ?: return@write fail("note_id is missing.")) ?: return@write fail("No such note.")
            val title = note.title + " (copy)"
            val id = container.vaultRepository.saveNote(0, note.subjectId, title, note.bodyText, note.status, note.tags)
            saved("Duplicated the note.", id, title, note.bodyText)
        },
        write("add_flashcards", "Adds flashcards, one per line written as: question ||| answer. Short, single-fact cards; at most 40 at a time. Subject is optional.", mapOf("cards" to text("One card per line: question ||| answer"), "subject" to text("Subject name, optional")), required = listOf("cards"), needsApproval = false) { a ->
            val s = a.str("subject")?.let { subject(it) ?: return@write missing(it) }
            val dao = container.database.flashcardDao()
            var added = 0
            for (line in a.req("cards").lines().take(40)) {
                val parts = line.split("|||", limit = 2)
                if (parts.size < 2) continue
                val front = parts[0].trim()
                val back = parts[1].trim()
                if (front.isEmpty() || back.isEmpty()) continue
                dao.insert(skywa1ker404.absencium.data.db.FlashcardEntity(subjectId = s?.id, front = front.take(500), back = back.take(1500)))
                added++
            }
            if (added == 0) fail("No card was found. Write each card as: question ||| answer") else ok("Added $added flashcards${s?.let { " to ${it.name}" }.orEmpty()}.")
        },
        read("list_flashcards", "Lists how many flashcards there are and how many are due today, by subject, and the first questions so you can avoid duplicates.", emptyMap()) { _ ->
            val cards = container.database.flashcardDao().observeAll().first()
            val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
            val today = AppClock.today()
            buildJsonObject {
                put("total", cards.size)
                put("due_today", cards.count { !it.dueDate.isAfter(today) })
                put("questions", buildJsonArray { cards.take(60).forEach { add(JsonPrimitive("${names[it.subjectId] ?: "-"}: ${it.front}")) } })
            }
        },
        write("add_study_goal", "Adds a study goal or to-do (for example \"Revise unit 3\"), optionally for a subject and by a date.", mapOf("title" to text("What to do"), "subject" to text("Subject name, optional"), "date" to text("Do it by YYYY-MM-DD, optional"), "priority" to text("LOW, NORMAL or HIGH, optional")), required = listOf("title"), needsApproval = false) { a ->
            val s = a.str("subject")?.let { subject(it) ?: return@write missing(it) }
            val day = a.str("date")?.let { date(it) ?: return@write fail("The date must be YYYY-MM-DD.") }
            val id = container.database.studyGoalDao().insert(skywa1ker404.absencium.data.db.StudyGoalEntity(subjectId = s?.id, title = a.req("title").take(200), targetDate = day, priority = a.str("priority")?.let { p -> skywa1ker404.absencium.data.db.Priority.entries.firstOrNull { it.name.equals(p, true) } } ?: skywa1ker404.absencium.data.db.Priority.NORMAL))
            ok("Added the goal (id $id).")
        },
        read("list_study_goals", "Lists the study goals with their id, subject, date and whether they are done.", emptyMap()) { _ ->
            val goals = container.database.studyGoalDao().observeAll().first()
            val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
            buildJsonObject {
                put("goals", buildJsonArray {
                    goals.take(100).forEach {
                        add(buildJsonObject {
                            put("id", it.id); put("title", it.title); put("done", it.done)
                            it.subjectId?.let { id -> names[id]?.let { n -> put("subject", n) } }
                            it.targetDate?.let { d -> put("date", d.toString()) }
                        })
                    }
                })
            }
        },
        write("complete_study_goal", "Marks a study goal done (or not done).", mapOf("goal_id" to num("Goal id"), "done" to text("true or false, default true")), required = listOf("goal_id"), needsApproval = false) { a ->
            val dao = container.database.studyGoalDao()
            val goal = dao.getById(a.long("goal_id") ?: return@write fail("goal_id is missing.")) ?: return@write fail("No such goal.")
            dao.update(goal.copy(done = a.str("done")?.equals("false", ignoreCase = true) != true))
            ok("Updated the goal.")
        },
        write("add_event", "Adds an event the student sets themselves (assignment due, test, meeting, birthday, trip, or any label) to Upcoming.", mapOf("title" to text("Title"), "date" to text("Day YYYY-MM-DD"), "time" to text("Start time HH:mm, optional"), "end_time" to text("End time HH:mm, optional, after the start"), "category" to text("Assignment, Test, Event, Meeting, Birthday, Trip, or the student's own word"), "repeat" to text("NONE, DAILY, WEEKLY or MONTHLY"), "remind_minutes" to num("Minutes before to remind, optional"), "subject" to text("Subject name, optional"), "notes" to text("Notes, optional")), required = listOf("title", "date"), needsApproval = false) { a ->
            val day = date(a.req("date")) ?: return@write fail("The date must be YYYY-MM-DD.")
            val at = a.str("time")?.let { skywa1ker404.absencium.domain.parseTimeInput(it) ?: return@write fail("The time must be HH:mm.") }
            val until = a.str("end_time")?.let { skywa1ker404.absencium.domain.parseTimeInput(it) ?: return@write fail("The end time must be HH:mm.") }
            if (until != null && (at == null || !until.isAfter(at))) return@write fail("The end time needs a start time and must be after it.")
            val s = a.str("subject")?.let { subject(it) ?: return@write missing(it) }
            val repeat = a.str("repeat")?.let { r -> skywa1ker404.absencium.data.db.EventRepeat.entries.firstOrNull { it.name.equals(r, ignoreCase = true) } ?: return@write fail("repeat must be NONE, DAILY, WEEKLY or MONTHLY.") } ?: skywa1ker404.absencium.data.db.EventRepeat.NONE
            val id = container.database.eventDao().insert(
                skywa1ker404.absencium.data.db.EventEntity(
                    title = a.req("title").take(120), date = day, startTime = at, endTime = until, category = (a.str("category") ?: "Event").take(30), notes = a.str("notes")?.take(500),
                    subjectId = s?.id, repeat = repeat, remindMinutes = a.long("remind_minutes")?.toInt()?.coerceIn(0, 10080),
                ),
            )
            ok("Added the event (id $id).")
        },
        read("list_events", "Lists the student's own events with id, date, time, category and repeat.", emptyMap()) { _ ->
            val events = container.database.eventDao().observeAll().first()
            buildJsonObject {
                put("events", buildJsonArray {
                    events.take(100).forEach {
                        add(buildJsonObject {
                            put("id", it.id); put("title", it.title); put("date", it.date.toString()); put("category", it.category); put("repeat", it.repeat.name)
                            it.startTime?.let { t -> put("time", t.toString()) }
                        })
                    }
                })
            }
        },
        write("bulk_set_attendance", "Marks one subject on every lecture day between two dates (both included, today or earlier). Holidays and days without a lecture of that subject are skipped.", mapOf("subject" to text("Subject name"), "from" to text("First day YYYY-MM-DD"), "to" to text("Last day YYYY-MM-DD"), "status" to text("PRESENT, ABSENT, CANCELLED or EXCUSED")), required = listOf("subject", "from", "to", "status")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val status = runCatching { AttendanceStatus.valueOf(a.req("status").trim().uppercase()) }.getOrNull() ?: return@write fail("Status must be PRESENT, ABSENT, CANCELLED or EXCUSED.")
            val from = date(a.req("from")) ?: return@write fail("from must look like 2026-12-05.")
            val to = date(a.req("to")) ?: return@write fail("to must look like 2026-12-05.")
            if (to.isBefore(from)) return@write fail("to is before from.")
            if (java.time.temporal.ChronoUnit.DAYS.between(from, to) > 120) return@write fail("Mark at most 120 days at a time.")
            val lectureDays = container.database.timetableDao().observeAll().first().filter { it.subjectId == s.id }.map { it.dayOfWeek }.toSet()
            val today = AppClock.today()
            val holidays = container.database.holidayDao().observeAll().first().map { it.date }.toSet()
            var marked = 0
            var d = from
            while (!d.isAfter(to)) {
                if (!d.isAfter(today) && d.dayOfWeek in lectureDays && d !in holidays) {
                    if (container.database.attendanceDao().getFor(s.id, d)?.status != status) container.calendarRepository.setAttendance(s.id, d, status)
                    marked++
                }
                d = d.plusDays(1)
            }
            if (marked == 0) fail("No lecture days of ${s.name} fall between those dates.") else ok("Marked $marked days ${status.name}.")
        },
        write("add_syllabus", "Adds syllabus topics to a subject's Syllabus (not to notes). outline has one title per line, nested by two spaces of indentation per level (unit, chapter, topic, subtopic). Titles already in the syllabus are skipped.", mapOf("subject" to text("Subject name"), "outline" to text("One topic per line, indented to nest"), "under" to text("Optional existing topic to add below")), required = listOf("subject", "outline")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val items = SyllabusTree.parseOutline(a.req("outline"))
            if (items.isEmpty()) return@write fail("The outline has no topics.")
            val dao = container.database.syllabusDao()
            val nodes = dao.observeAll().first().filter { it.subjectId == s.id }
            val parent = a.str("under")?.trim()?.takeIf { it.isNotEmpty() }?.let { u ->
                val hits = nodes.filter { it.title.equals(u, true) }.ifEmpty { nodes.filter { it.title.contains(u, true) } }
                (hits.singleOrNull() ?: return@write fail(if (hits.isEmpty()) "No syllabus topic matches \"$u\"." else "Several topics match \"$u\".")).id
            }
            val added = SyllabusTree.insertOutline(dao, s.id, nodes, items, parentId = parent)
            ok(if (added == 0) "Everything in that outline is already in the syllabus." else "Added $added syllabus topics to ${s.name}.")
        },
        write("set_syllabus_status", "Marks a syllabus topic NOT_STARTED, IN_PROGRESS or COMPLETED.", mapOf("subject" to text("Subject name"), "topic" to text("Topic title"), "status" to text("NOT_STARTED, IN_PROGRESS or COMPLETED")), required = listOf("subject", "topic", "status")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val status = runCatching { SyllabusStatus.valueOf(a.req("status").trim().uppercase()) }.getOrNull() ?: return@write fail("Status must be NOT_STARTED, IN_PROGRESS or COMPLETED.")
            val nodes = container.database.syllabusDao().observeAll().first().filter { it.subjectId == s.id }
            val topic = a.req("topic").trim()
            val matches = nodes.filter { it.title.equals(topic, true) }.ifEmpty { nodes.filter { it.title.contains(topic, true) } }
            val node = matches.singleOrNull() ?: return@write fail(if (matches.isEmpty()) "No syllabus topic matches \"$topic\"." else "Several topics match \"$topic\".")
            container.database.syllabusDao().update(node.copy(status = status, updatedAt = AppClock.millis()))
            ok("Syllabus updated.")
        },
        write("edit_syllabus_topic", "Changes the title and/or the details (what it covers) of one syllabus topic.", mapOf("subject" to text("Subject name"), "topic" to text("Current topic title"), "new_title" to text("New title, optional"), "details" to text("New details, optional")), required = listOf("subject", "topic")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val node = syllabusNode(s.id, a.req("topic")) ?: return@write fail("No single syllabus topic matches \"${a.req("topic")}\".")
            val title = a.str("new_title")?.trim()?.takeIf { it.isNotEmpty() }
            val details = a.str("details")
            if (title == null && details == null) return@write fail("Give a new title or new details.")
            container.database.syllabusDao().update(node.copy(title = (title ?: node.title).take(120), details = if (details == null) node.details else details.trim().ifEmpty { null }, updatedAt = AppClock.millis()))
            ok("Syllabus topic updated.")
        },
        write("move_syllabus_topic", "Moves a syllabus topic under a different parent topic (or to the top level), and/or changes its place among its siblings.", mapOf("subject" to text("Subject name"), "topic" to text("Topic title"), "under" to text("New parent topic title, or TOP for the top level; leave out to keep the parent"), "position" to num("New place among its siblings, 1 is first; leave out to put it last when the parent changes")), required = listOf("subject", "topic")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val dao = container.database.syllabusDao()
            val all = dao.observeAll().first().filter { it.subjectId == s.id }
            val node = syllabusNode(s.id, a.req("topic")) ?: return@write fail("No single syllabus topic matches \"${a.req("topic")}\".")
            val under = a.str("under")?.trim()?.takeIf { it.isNotEmpty() }
            val newParent: Long? = when {
                under == null -> node.parentId
                under.equals("TOP", true) -> null
                else -> (syllabusNode(s.id, under) ?: return@write fail("No single syllabus topic matches \"$under\".")).id
            }
            if (newParent != null && newParent in SyllabusTree.withDescendants(all, node.id)) return@write fail("A topic cannot be moved inside itself.")
            val siblings = all.filter { it.parentId == newParent && it.id != node.id }.sortedWith(compareBy({ it.position }, { it.id })).toMutableList()
            val place = a.long("position")?.let { (it.toInt() - 1).coerceIn(0, siblings.size) } ?: if (newParent != node.parentId) siblings.size else all.filter { it.parentId == node.parentId }.sortedWith(compareBy({ it.position }, { it.id })).indexOfFirst { it.id == node.id }.coerceIn(0, siblings.size)
            siblings.add(place, node.copy(parentId = newParent))
            val now = AppClock.millis()
            siblings.forEachIndexed { index, n -> if (n.id == node.id || n.position != index) dao.update(n.copy(position = index, updatedAt = now)) }
            ok("Moved \"${node.title}\".")
        },
        write("delete_syllabus_topic", "Deletes syllabus topics and everything inside them. Notes and materials filed there are kept and become Uncategorized. To delete several topics, pass all their titles in topics (one per line) in ONE call, so the student approves once.", mapOf("subject" to text("Subject name"), "topic" to text("Topic title"), "topics" to text("Several topic titles, one per line")), required = listOf("subject")) { a ->
            val s = subject(a.req("subject")) ?: return@write missing(a.req("subject"))
            val titles = (listOfNotNull(a.str("topic")) + a.str("topics").orEmpty().lines()).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (titles.isEmpty()) return@write fail("topic is missing.")
            val deleted = mutableListOf<String>()
            val notFound = mutableListOf<String>()
            var inside = 0
            for (title in titles) {
                val all = container.database.syllabusDao().observeAll().first().filter { it.subjectId == s.id }
                val node = syllabusNode(s.id, title)
                if (node == null) { notFound += title; continue }
                val ids = SyllabusTree.withDescendants(all, node.id)
                container.database.noteDao().clearSyllabusNodes(ids)
                container.database.guideDao().clearSyllabusNodes(ids)
                container.database.syllabusDao().delete(node.id)
                deleted += node.title
                inside += ids.size - 1
            }
            if (deleted.isEmpty()) return@write fail("No single syllabus topic matches ${notFound.joinToString { "\"$it\"" }}.")
            ok("Deleted ${deleted.joinToString { "\"$it\"" }}${if (inside > 0) " and $inside items inside them" else ""}." + if (notFound.isNotEmpty()) " Not found, or already inside a deleted topic: ${notFound.joinToString { "\"$it\"" }}." else "")
        },
        write("read_material", "Reads the text of one study material (a PDF in the Vault: question paper, syllabus, answer bank or guide). The student approves each time, because the text is sent to the AI provider. Long materials are read in parts with offset.", mapOf("material_id" to num("Material id from list_vault or a [Vault material] link"), "offset" to num("Character to start from, default 0")), required = listOf("material_id")) { a ->
            val guide = container.database.guideDao().getById(a.long("material_id") ?: return@write fail("material_id is missing."))
                ?: return@write fail("There is no material with that id.")
            val cache = java.io.File(container.appContext.cacheDir, "guide-text-${guide.id}-${guide.updatedAt}.txt")
            val full = if (cache.isFile) cache.readText() else {
                val source = if (guide.localUri.startsWith("content://")) {
                    val tmp = java.io.File(container.appContext.cacheDir, "guide-${guide.id}.pdf")
                    container.appContext.contentResolver.openInputStream(android.net.Uri.parse(guide.localUri))?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                    tmp
                } else java.io.File(guide.localUri)
                when (val r = container.textExtractor.extract(source.absolutePath, "application/pdf", guide.fileName, tidy = false)) {
                    is skywa1ker404.absencium.data.ocr.Extracted.Text -> r.text.also { cache.writeText(it) }
                    is skywa1ker404.absencium.data.ocr.Extracted.Failed -> return@write fail(r.message)
                }
            }
            val from = (a.long("offset") ?: 0L).toInt().coerceIn(0, full.length)
            val part = full.substring(from, minOf(full.length, from + MATERIAL_CHUNK))
            buildJsonObject {
                put("ok", true)
                put("material", guide.title)
                put("offset", from)
                put("total_characters", full.length)
                put("more", from + part.length < full.length)
                put("text", part)
            }
        },
    )

    // ---- lookups ----

    private suspend fun overview(): JsonElement {
        val data = container.calendarRepository.data.first()
        val today = AppClock.today()
        val names = data.subjects.associate { it.id to it.name }
        return buildJsonObject {
            put("today", today.toString())
            put("weekday", today.dayOfWeek.name)
            AiContext.recentNoteId()?.let { id ->
                container.vaultRepository.getNote(id)?.let { n -> put("recent_note", buildJsonObject { put("id", n.id); put("title", n.title); put("subject", names[n.subjectId].orEmpty()) }) }
            }
            put("subjects", JsonArray(data.subjects.map { JsonPrimitive(it.name) }))
            put("lectures_today", buildJsonArray {
                data.timetable.filter { it.dayOfWeek == today.dayOfWeek }.sortedBy { it.startTime }.forEach { add(slotJson(it, names)) }
            })
            put("upcoming_exams", buildJsonArray {
                data.exams.filter { !it.date.isBefore(today) }.sortedBy { it.date }.take(8).forEach { add(examJson(it, names)) }
            })
            val general = container.settingsState.value?.attendanceThresholdPercent ?: 75
            put("attendance", buildJsonArray {
                data.subjects.forEach { s -> add(attendanceJson(s, data.attendance.filter { it.subjectId == s.id }, general)) }
            })
        }
    }

    private suspend fun subjectsJson(): JsonElement = buildJsonObject {
        put("subjects", buildJsonArray {
            container.database.subjectDao().observeAll().first().forEach { s ->
                add(buildJsonObject { put("name", s.name); put("active", s.isActive); put("muted", s.isMuted) })
            }
        })
    }

    private suspend fun timetable(dayName: String?, room: String? = null, search: String? = null): JsonElement {
        val data = container.calendarRepository.data.first()
        val names = data.subjects.associate { it.id to it.name }
        val wanted = dayName?.let { day(it) ?: return fail("Unknown day.") }
        return buildJsonObject {
            put("lectures", buildJsonArray {
                data.timetable.filter { (wanted == null || it.dayOfWeek == wanted) && (room == null || it.roomNumber.orEmpty().contains(room.trim(), true)) &&
                        (search.isNullOrBlank() || (names[it.subjectId].orEmpty() + " " + it.roomNumber.orEmpty() + " " + it.teacher.orEmpty() + " " + it.type.name).contains(search.trim(), true)) }
                    .sortedWith(compareBy({ it.dayOfWeek }, { it.startTime })).forEach { add(slotJson(it, names)) }
            })
        }
    }

    /**
     * Chips for an empty chat, worked out on the phone from the student's own data (nothing is sent anywhere): the next exam, the subject
     * furthest under the attendance target, today's lectures and the note last opened.
     */
    suspend fun suggestions(): List<String> {
        val data = container.calendarRepository.data.first()
        val names = data.subjects.associate { it.id to it.name }
        val today = AppClock.today()
        val out = ArrayList<String>()
        data.exams.filter { !it.date.isBefore(today) && it.date.isBefore(today.plusDays(15)) }.minByOrNull { it.date }?.let { e ->
            val days = java.time.temporal.ChronoUnit.DAYS.between(today, e.date)
            out += "Make a revision plan for ${names[e.subjectId].orEmpty()} ${e.title.ifBlank { "exam" }} (${if (days == 0L) "today" else if (days == 1L) "tomorrow" else "in $days days"})"
        }
        val target = container.settingsState.value?.attendanceThresholdPercent ?: 75
        data.subjects.mapNotNull { s ->
            val rows = data.attendance.filter { it.subjectId == s.id }
            val present = rows.count { it.status.countsPresent() }
            val counted = present + rows.count { it.status.countsAbsent() }
            if (counted >= 3 && present * 100.0 / counted < target) s.name to present * 100.0 / counted else null
        }.minByOrNull { it.second }?.let { (name, _) -> out += "How many lectures can I miss in $name?" }
        if (data.timetable.any { it.dayOfWeek == today.dayOfWeek }) out += "What lectures do I have today?"
        AiContext.recentNoteId()?.let { id -> container.vaultRepository.getNote(id)?.let { out += "Summarise my note \"${it.title.take(40)}\"" } }
        if (data.exams.any { !it.date.isBefore(today) }) out += "What exams are coming up?"
        out += "What should I study today?"
        return out.distinct().take(5)
    }

    private suspend fun exams(upcomingOnly: Boolean): JsonElement {
        val data = container.calendarRepository.data.first()
        val names = data.subjects.associate { it.id to it.name }
        val today = AppClock.today()
        return buildJsonObject {
            put("exams", buildJsonArray {
                data.exams.filter { !upcomingOnly || !it.date.isBefore(today) }.sortedBy { it.date }.forEach { add(examJson(it, names)) }
            })
        }
    }

    private suspend fun holidays(all: Boolean): JsonElement {
        val today = AppClock.today()
        val rows = container.calendarRepository.data.first().holidays.filter { all || !it.date.isBefore(today) }.sortedBy { it.date }
        // Days next to each other with the same name are one break, listed once with its first and last day.
        val breaks = mutableListOf<Triple<String, LocalDate, LocalDate>>()
        rows.forEach { h ->
            val prev = breaks.lastOrNull()
            if (prev != null && prev.first == h.title && prev.third.plusDays(1) == h.date) breaks[breaks.size - 1] = Triple(prev.first, prev.second, h.date)
            else breaks.add(Triple(h.title, h.date, h.date))
        }
        return buildJsonObject {
            put("holidays", buildJsonArray {
                breaks.forEach { (title, from, to) ->
                    add(buildJsonObject {
                        put("title", title)
                        put("date", from.toString())
                        put("weekday", from.dayOfWeek.name)
                        rows.firstOrNull { it.date == from }?.let { h -> put("auto_skip", h.autoSkip); put("priority", h.priority.name) }
                        if (to != from) {
                            put("end_date", to.toString())
                            put("days", java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1)
                        }
                    })
                }
            })
        }
    }

    private suspend fun attendance(subjectName: String?): JsonElement {
        val data = container.calendarRepository.data.first()
        val chosen = if (subjectName == null) data.subjects else listOf(subject(subjectName) ?: return missing(subjectName))
        val general = container.settingsState.value?.attendanceThresholdPercent ?: 75
        return buildJsonObject {
            put("attendance", buildJsonArray {
                chosen.forEach { s ->
                    val rows = data.attendance.filter { it.subjectId == s.id }
                    add(buildJsonObject {
                        attendanceJson(s, rows, general).forEach { (k, v) -> put(k, v) }
                        put("recent", buildJsonArray {
                            rows.sortedByDescending { it.date }.take(15).forEach { r -> add(buildJsonObject { put("date", r.date.toString()); put("status", r.status.name) }) }
                        })
                    })
                }
            })
        }
    }

    private suspend fun syllabus(subjectName: String): JsonElement {
        val s = subject(subjectName) ?: return missing(subjectName)
        val nodes = container.database.syllabusDao().observeAll().first().filter { it.subjectId == s.id }
        val byId = nodes.associateBy { it.id }
        return buildJsonObject {
            put("subject", s.name)
            put("topics", buildJsonArray {
                nodes.sortedWith(compareBy({ it.parentId ?: 0L }, { it.position })).forEach { n ->
                    add(buildJsonObject {
                        put("title", n.title)
                        put("status", n.status.name)
                        n.parentId?.let { byId[it]?.title }?.let { put("under", it) }
                    })
                }
            })
        }
    }

    private suspend fun searchNotes(query: String, subjectName: String?): JsonElement {
        val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
        val only = subjectName?.let { (subject(it) ?: return missing(it)).id }
        val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        return buildJsonObject {
            put("notes", buildJsonArray {
                val fileText = container.database.attachmentDao().observeAll().first().groupBy({ it.noteId }, { (it.displayName + " " + it.extractedText).lowercase() })
                container.database.noteDao().observeAll().first()
                    .filter { only == null || it.subjectId == only }
                    .filter { n -> words.all { w -> n.title.lowercase().contains(w) || n.bodyText.lowercase().contains(w) || n.tags.lowercase().contains(w) || fileText[n.id].orEmpty().any { t -> t.contains(w) } } }
                    .take(15).forEach { n ->
                        add(buildJsonObject {
                            put("id", n.id)
                            put("subject", names[n.subjectId].orEmpty())
                            put("title", n.title)
                            put("snippet", n.bodyText.replace(Regex("\\s+"), " ").take(140))
                        })
                    }
            })
        }
    }

    private suspend fun vault(subjectName: String?, statusName: String?): JsonElement {
        val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
        val only = subjectName?.let { (subject(it) ?: return missing(it)).id }
        val status = statusName?.let { n -> runCatching { NoteStatus.valueOf(n.trim().uppercase()) }.getOrNull() ?: return fail("Status must be ACTIVE, FINISHED or DRAFT.") }
        val files = container.database.attachmentDao().observeAll().first().groupingBy { it.noteId }.eachCount()
        val notes = container.database.noteDao().observeAll().first().filter { (only == null || it.subjectId == only) && (status == null || it.status == status) }
        return buildJsonObject {
            put("note_count", notes.size)
            put("notes", buildJsonArray {
                notes.sortedByDescending { it.updatedAt }.take(40).forEach { n ->
                    add(buildJsonObject {
                        put("id", n.id)
                        put("subject", names[n.subjectId].orEmpty())
                        put("title", n.title)
                        put("status", n.status.name)
                        if (n.tags.isNotBlank()) put("tags", n.tags)
                        put("attachments", files[n.id] ?: 0)
                    })
                }
            })
            put("guides", buildJsonArray {
                container.database.guideDao().observeAll().first().filter { only == null || it.subjectId == only }.take(40).forEach { g ->
                    add(buildJsonObject {
                        put("subject", names[g.subjectId].orEmpty())
                        put("file", g.title)
                        put("type", g.guideType.name)
                    })
                }
            })
        }
    }

    private suspend fun attachments(id: Long?): JsonElement {
        val note = container.vaultRepository.getNote(id ?: return fail("note_id is missing.")) ?: return fail("No such note.")
        return buildJsonObject {
            put("note", note.title)
            put("attachments", buildJsonArray {
                container.vaultRepository.attachmentsFor(note.id).forEach { f ->
                    add(buildJsonObject {
                        put("name", f.displayName)
                        put("kind", f.kind.name)
                        put("type", f.mimeType)
                        if (f.extractedText.isNotBlank()) put("text", f.extractedText.take(3_000))
                    })
                }
            })
        }
    }

    private suspend fun searchApp(query: String): JsonElement {
        val q = query.trim().lowercase()
        val data = container.calendarRepository.data.first()
        val names = data.subjects.associate { it.id to it.name }
        return buildJsonObject {
            put("subjects", JsonArray(data.subjects.filter { it.name.lowercase().contains(q) }.map { JsonPrimitive(it.name) }))
            put("exams", buildJsonArray { data.exams.filter { it.title.lowercase().contains(q) || names[it.subjectId].orEmpty().lowercase().contains(q) }.forEach { add(examJson(it, names)) } })
            put("holidays", buildJsonArray { data.holidays.filter { it.title.lowercase().contains(q) }.forEach { h -> add(buildJsonObject { put("date", h.date.toString()); put("title", h.title) }) } })
            put("syllabus_topics", buildJsonArray {
                container.database.syllabusDao().observeAll().first().filter { it.title.lowercase().contains(q) }.take(15)
                    .forEach { n -> add(buildJsonObject { put("subject", names[n.subjectId].orEmpty()); put("title", n.title); put("status", n.status.name) }) }
            })
            put("notes", (searchNotes(query, null) as JsonObject)["notes"] ?: JsonArray(emptyList()))
        }
    }

    /**
     * What the chat's Vault option offers: notes, subjects that have a syllabus, and materials. Each carries the one-line reference that
     * goes into the message; only that line is sent, the content is read through the tools if the question needs it.
     */
    suspend fun vaultLinks(): List<me.rerere.rikkahub.AiHost.VaultLink> {
        val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
        val notes = container.database.noteDao().observeAll().first().sortedByDescending { it.updatedAt }.map {
            me.rerere.rikkahub.AiHost.VaultLink("Notes", it.title.ifBlank { "Untitled note" }, names[it.subjectId].orEmpty(), "[Vault note: ${it.title.ifBlank { "Untitled" }} (id ${it.id})]", names[it.subjectId].orEmpty())
        }
        val syllabus = container.database.syllabusDao().observeAll().first().groupBy { it.subjectId }.mapNotNull { (subjectId, nodes) ->
            val name = names[subjectId] ?: return@mapNotNull null
            me.rerere.rikkahub.AiHost.VaultLink("Syllabus", name, "${nodes.size} topics", "[Vault syllabus: $name]", name)
        }.sortedBy { it.title.lowercase() }
        val materials = container.database.guideDao().observeAll().first().map {
            val subject = names[it.subjectId].orEmpty()
            me.rerere.rikkahub.AiHost.VaultLink("Materials", it.title, listOf(it.guideType.name.lowercase().replace('_', ' '), subject).filter { p -> p.isNotBlank() }.joinToString(" · "), "[Vault material: ${it.fileName}${if (subject.isNotBlank()) ", $subject" else ""} (id ${it.id})]", subject)
        }
        return notes + syllabus + materials
    }

    /** The syllabus of the subject called [name] as the shared tree rows, for the chat's Vault link. */
    suspend fun syllabusTopics(name: String): List<me.rerere.rikkahub.ui.components.chat.TopicNode> {
        val subject = container.database.subjectDao().observeAll().first().firstOrNull { it.name == name } ?: return emptyList()
        val nodes = container.database.syllabusDao().observeAll().first().filter { it.subjectId == subject.id }
        return skywa1ker404.absencium.data.ai.SyllabusPath.choices(nodes).map {
            me.rerere.rikkahub.ui.components.chat.TopicNode(it.id, it.label.substringAfterLast(" › "), it.depth)
        }
    }

    private suspend fun readNote(id: Long?): JsonElement {
        val note = container.vaultRepository.getNote(id ?: return fail("note_id is missing.")) ?: return fail("No such note.")
        return buildJsonObject { put("title", note.title); put("text", note.bodyText.take(20_000)) }
    }

    // ---- helpers ----

    /** What the AI is told after a note was saved: exactly the text that went in, so what it says in the chat is what is in the note. */
    private fun saved(message: String, id: Long, title: String, text: String): JsonElement = buildJsonObject {
        put("ok", true)
        put("message", message)
        put("note_id", id)
        put("title", title)
        put("saved_text", text.take(6_000))
    }

    private fun similarTitle(a: String, b: String): Boolean {
        fun words(t: String) = t.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 1 }.toSet()
        val x = words(a)
        val y = words(b)
        if (x.isEmpty() || y.isEmpty()) return a.trim().equals(b.trim(), true)
        val shared = x.intersect(y).size.toDouble()
        return shared / x.union(y).size >= 0.6 || x.containsAll(y) || y.containsAll(x)
    }

    private suspend fun noteId(text: String): Long? {
        val t = text.trim()
        if (t.equals("recent", true) || t.equals("open", true) || t.equals("this", true)) return AiContext.recentNoteId()
        return t.toLongOrNull()
    }

    /** Every field any plan operation takes, read from the operations' own definitions so a step never loses one (type, teacher, end_date...). */
    private fun planFields(byName: Map<String, Tool>): JsonObject = buildJsonObject {
        put("op", buildJsonObject { put("type", "string") })
        val seen = mutableSetOf("op")
        PLAN_OPS.forEach { op ->
            (byName[op]?.parameters?.invoke() as? InputSchema.Obj)?.properties?.forEach { (key, def) ->
                if (seen.add(key)) put(key, buildJsonObject { put("type", ((def as? JsonObject)?.get("type") as? JsonPrimitive)?.contentOrNull ?: "string") })
            }
        }
    }

    /** One step of a plan: the same tool the AI would have called alone, so every guard and duplicate check still applies. */
    private fun planTool(byName: Map<String, Tool>): Tool {
        return Tool(
            name = "apply_plan",
            description = "Makes several additions or changes after ONE approval from the student. Use it whenever you would call two or more of the add and set tools, or anything in bulk. summary is a short list in plain words of everything the plan does, which the student reads before approving. Each change has an op (${PLAN_OPS.joinToString(", ")}) and the same fields that tool takes. Deleting is not allowed here.",
            parameters = {
                InputSchema.Obj(
                    properties = buildJsonObject {
                        put("summary", buildJsonObject { put("type", "string"); put("description", "Plain-words list of everything this plan will do, one line each") })
                        put("changes", buildJsonObject {
                            put("type", "array")
                            put("description", "The changes, in the order to make them (a subject must be added before things that use it)")
                            put("items", buildJsonObject {
                                put("type", "object")
                                put("properties", planFields(byName))
                                put("required", JsonArray(listOf(JsonPrimitive("op"))))
                            })
                        })
                    },
                    required = listOf("summary", "changes"),
                )
            },
            approvalMode = ToolApprovalMode.RequiresApproval,
            execute = { input ->
                val changes = ((input as? JsonObject)?.get("changes") as? JsonArray).orEmpty()
                if (changes.isEmpty()) fail("The plan has no changes.")
                else if (changes.size > 100) fail("A plan can hold at most 100 changes. Split it.")
                else buildJsonObject {
                    val skipped = AiContext.takeSkippedSteps((input.jsonObject["summary"] as? JsonPrimitive)?.contentOrNull.orEmpty())
                    var done = 0
                    var ran = 0
                    put("results", buildJsonArray {
                        changes.forEachIndexed { index, c ->
                            if (index in skipped) return@forEachIndexed
                            ran++
                            val obj = c as? JsonObject ?: return@forEachIndexed
                            val op = (obj["op"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                            val tool = byName[op]?.takeIf { op in PLAN_OPS }
                            val result = tool?.execute?.invoke(JsonObject(obj.filterKeys { it != "op" })) ?: fail("\"$op\" cannot be part of a plan.")
                            if ((result as? JsonObject)?.get("ok")?.let { (it as? JsonPrimitive)?.booleanOrNull } == true) done++
                            add(buildJsonObject { put("op", op); put("result", result) })
                        }
                    })
                    put("ok", done == ran)
                    put("message", "$done of $ran changes done." + if (skipped.isNotEmpty()) " The student skipped ${skipped.size}: ${skipped.sorted().joinToString { "step ${it + 1}" }}. Do not redo them." else "")
                }
            },
        )
    }

    private fun priorityOf(name: String?, fallback: Priority): Priority =
        name?.trim()?.uppercase()?.let { n -> Priority.entries.firstOrNull { it.name == n } } ?: fallback

    private fun attendanceJson(s: SubjectEntity, rows: List<skywa1ker404.absencium.data.db.AttendanceEntity>, general: Int): JsonObject {
        val present = rows.count { it.status.countsPresent() }
        val absent = rows.count { it.status.countsAbsent() }
        val cancelled = rows.count { it.status == AttendanceStatus.CANCELLED }
        val excused = rows.count { it.status == AttendanceStatus.EXCUSED }
        val counted = present + absent
        return buildJsonObject {
            put("subject", s.name)
            put("present", present)
            put("absent", absent)
            put("cancelled", cancelled)
            put("excused", excused)
            put("percentage", if (counted == 0) JsonPrimitive("no classes counted yet") else JsonPrimitive(String.format(Locale.US, "%.1f", present * 100.0 / counted)))
            val goal = s.attendanceGoal ?: general
            put("goal", goal)
            put("goal_is_own", s.attendanceGoal != null)
            if (counted > 0) {
                val margin = skywa1ker404.absencium.domain.attendanceMargin(present, counted, goal)
                put("can_still_miss", margin.canSkip)
                put("must_attend_to_reach_goal", margin.mustAttend)
            }
        }
    }

    private fun slotJson(t: skywa1ker404.absencium.data.db.TimetableEntity, names: Map<Long, String>) = buildJsonObject {
        put("subject", names[t.subjectId].orEmpty())
        put("day", t.dayOfWeek.name)
        put("start", t.startTime.toString())
        put("end", t.endTime.toString())
        t.roomNumber?.let { put("room", it) }
        t.teacher?.takeIf { it.isNotBlank() }?.let { put("teacher", it) }
        put("type", t.type.name)
    }

    private suspend fun gradesJson(): JsonElement {
        val subjects = container.database.subjectDao().observeAll().first()
        val exams = container.database.examDao().observeAll().first().filter { it.marksObtained != null && (it.maxMarks ?: 0.0) > 0 }
        val percents = mutableListOf<Double>()
        return buildJsonObject {
            put("subjects", buildJsonArray {
                for (s in subjects) {
                    val mine = exams.filter { it.subjectId == s.id }
                    if (mine.isEmpty()) continue
                    val got = mine.sumOf { it.marksObtained!! }
                    val max = mine.sumOf { it.maxMarks!! }
                    val pct = got / max * 100
                    percents += pct
                    add(buildJsonObject {
                        put("subject", s.name); put("marks_obtained", got); put("max_marks", max)
                        put("percentage", Math.round(pct * 10) / 10.0); put("pass_mark", s.passMark); put("result", if (pct >= s.passMark) "PASS" else "FAIL")
                        put("exams", mine.size)
                    })
                }
            })
            if (percents.isNotEmpty()) {
                val avg = percents.average()
                put("overall_percentage", Math.round(avg * 10) / 10.0)
                put("cgpa_10", Math.round(avg / 9.5 * 100) / 100.0)
                put("gpa_4", Math.round(percents.map { when { it >= 90 -> 4.0; it >= 80 -> 3.0; it >= 70 -> 2.0; it >= 60 -> 1.0; else -> 0.0 } }.average() * 100) / 100.0)
            } else put("note", "No exam has marks yet. Use set_exam_marks.")
        }
    }

    private suspend fun trashJson(): JsonElement {
        val items = container.trashRepository.items.first()
        return buildJsonObject {
            put("items", buildJsonArray {
                items.forEach { add(buildJsonObject { put("key", it.key); put("kind", it.kind.label); put("title", it.title); put("detail", it.detail) }) }
            })
        }
    }

    private suspend fun calendarView(month: String?): JsonElement {
        val ym = runCatching { month?.trim()?.takeIf { it.isNotEmpty() }?.let { java.time.YearMonth.parse(it) } }.getOrNull() ?: if (month.isNullOrBlank()) java.time.YearMonth.from(AppClock.today()) else return fail("month must look like 2026-12.")
        val data = container.calendarRepository.data.first()
        val names = data.subjects.associate { it.id to it.name }
        return buildJsonObject {
            put("month", ym.toString())
            put("days", buildJsonArray {
                for (day in 1..ym.lengthOfMonth()) {
                    val d = ym.atDay(day)
                    val holiday = data.holidays.firstOrNull { it.date == d }
                    val exams = data.exams.filter { it.date == d }
                    val marks = data.attendance.filter { it.date == d }
                    val lectures = data.timetable.count { it.dayOfWeek == d.dayOfWeek }
                    if (holiday == null && exams.isEmpty() && marks.isEmpty() && lectures == 0) continue
                    add(buildJsonObject {
                        put("date", d.toString())
                        put("weekday", d.dayOfWeek.name)
                        put("lectures", if (holiday != null) 0 else lectures)
                        holiday?.let { put("holiday", it.title) }
                        if (exams.isNotEmpty()) put("exams", buildJsonArray { exams.forEach { add(JsonPrimitive("${names[it.subjectId].orEmpty()}: ${it.title}")) } })
                        if (marks.isNotEmpty()) put("attendance", buildJsonArray { marks.forEach { add(JsonPrimitive("${names[it.subjectId].orEmpty()}: ${it.status.name}")) } })
                    })
                }
            })
        }
    }

    private fun examJson(e: skywa1ker404.absencium.data.db.ExamEntity, names: Map<Long, String>) = buildJsonObject {
        put("subject", names[e.subjectId].orEmpty())
        put("title", e.title)
        put("date", e.date.toString())
        e.room?.let { put("room", it) }
        e.weightage?.let { put("weightage", it) }
        e.syllabusNotes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("priority", e.priority.name)
        put("days_left", java.time.temporal.ChronoUnit.DAYS.between(AppClock.today(), e.date))
        e.marksObtained?.let { put("marks_obtained", it) }
        e.maxMarks?.let { put("max_marks", it) }
    }

    private suspend fun subject(name: String): SubjectEntity? {
        val all = container.database.subjectDao().observeAll().first()
        return all.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
            ?: all.filter { it.name.contains(name.trim(), ignoreCase = true) }.singleOrNull()
    }

    private suspend fun slot(a: JsonObject): skywa1ker404.absencium.data.db.TimetableEntity? {
        val s = subject(a.req("subject")) ?: return null
        val d = day(a.req("day")) ?: return null
        val start = a.str("start")?.let { time(it) }
        return container.database.timetableDao().observeAll().first()
            .filter { it.subjectId == s.id && it.dayOfWeek == d && (start == null || it.startTime == start) }.singleOrNull()
    }

    private suspend fun exam(match: String): skywa1ker404.absencium.data.db.ExamEntity? {
        val names = container.database.subjectDao().observeAll().first().associate { it.id to it.name }
        return container.database.examDao().observeAll().first()
            .filter { it.title.contains(match, true) || names[it.subjectId].orEmpty().contains(match, true) }.singleOrNull()
    }

    /** Catches a date the model worked out wrongly: its weekday must match when one is given, and it must be a sensible distance from today. */
    private fun dateProblem(d: LocalDate, weekday: String?, future: Boolean): String? {
        val today = AppClock.today()
        weekday?.takeIf { it.isNotBlank() }?.let { w ->
            val given = day(w) ?: return "Unknown weekday \"$w\"."
            if (given != d.dayOfWeek) return "$d is a ${d.dayOfWeek.name}, not ${given.name}. Today is $today (${today.dayOfWeek.name}); work the date out again."
        }
        if (d.isBefore(today.minusYears(3)) || d.isAfter(today.plusYears(2))) return "$d is too far from today ($today). Check the date."
        if (future && d.isBefore(today)) return "$d is in the past (today is $today). Check the date."
        return null
    }

    private fun day(text: String): DayOfWeek? {
        val t = text.trim().lowercase()
        return DayOfWeek.entries.firstOrNull { it.name.lowercase() == t || it.name.lowercase().startsWith(t.take(3)) && t.length >= 3 }
    }

    private fun time(text: String): LocalTime? = runCatching { LocalTime.parse(text.trim().let { if (it.length == 4 && it[1] == ':') "0$it" else it }) }.getOrNull()
    private fun date(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim()) }.getOrNull()

    private fun ok(message: String): JsonElement = buildJsonObject { put("ok", true); put("message", message) }
    private fun fail(message: String): JsonElement = buildJsonObject { put("ok", false); put("message", message) }
    private fun missing(name: String): JsonElement = fail("There is no single subject called \"$name\". Add it first or use list_subjects.")
    private fun subjectResult(error: String?, success: String): JsonElement = if (error == null) ok(success) else fail(error)

    private class Prop(val type: String, val description: String)

    private fun text(description: String) = Prop("string", description)
    private fun num(description: String) = Prop("number", description)
    private fun bool(description: String) = Prop("boolean", description)

    private fun schema(props: Map<String, Prop>, required: List<String>) = InputSchema.Obj(
        properties = buildJsonObject {
            props.forEach { (name, p) -> put(name, buildJsonObject { put("type", p.type); put("description", p.description) }) }
        },
        required = required.ifEmpty { null },
    )

    private fun read(name: String, description: String, props: Map<String, Prop>, required: List<String> = emptyList(), run: suspend (JsonObject) -> JsonElement) =
        build(name, description, props, required, ToolApprovalMode.Auto, run)

    private fun write(name: String, description: String, props: Map<String, Prop>, required: List<String> = emptyList(), needsApproval: Boolean = true, run: suspend (JsonObject) -> JsonElement) =
        build(name, description, props, required, if (needsApproval) ToolApprovalMode.RequiresApproval else ToolApprovalMode.Auto, run, log = name !in setOf("read_note", "read_material"))

    private fun build(name: String, description: String, props: Map<String, Prop>, required: List<String>, mode: ToolApprovalMode, run: suspend (JsonObject) -> JsonElement, log: Boolean = false) = Tool(
        name = name,
        description = description,
        parameters = { schema(props, required) },
        approvalMode = mode,
        execute = { input ->
            val args = input as? JsonObject ?: JsonObject(emptyMap())
            val result = try {
                run(args)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                fail(e.message ?: "A value is missing.")
            } catch (e: Exception) {
                DebugLogger.e("ChatTools", "Tool $name failed", e)
                fail("That could not be done.")
            }
            if (log) record(name, args, result)
            result
        },
    )

    /** Adds one line to the AI actions folder: what the student approved and what came of it. Never breaks the tool call. */
    private suspend fun record(name: String, args: JsonObject, result: JsonElement) {
        try {
            val answer = result as? JsonObject
            val ok = (answer?.get("ok") as? JsonPrimitive)?.booleanOrNull == true
            val message = (answer?.get("message") as? JsonPrimitive)?.contentOrNull
            fun shown(e: JsonElement) = (e as? JsonPrimitive)?.contentOrNull ?: e.toString()
            val longText = setOf("body", "text", "append_text", "outline")
            val fields = args.entries.filter { it.key !in longText && it.key != "note_id" }
                .map { (k, v) -> k.replace("_", " ").replaceFirstChar { c -> c.uppercase() } to shown(v) }
            val preview = longText.firstNotNullOfOrNull { k -> args.str(k) }
            val title = listOf("title", "name", "new_name", "match", "subject", "date").firstNotNullOfOrNull { k -> args.str(k) }
                ?: (answer?.get("title") as? JsonPrimitive)?.contentOrNull.orEmpty()
            val (type, id) = if (ok) target(name, args, answer) else null to 0L
            container.aiActionLog.add(
                action = ACTION_LABELS[name] ?: name.replace("_", " ").replaceFirstChar { it.uppercase() },
                title = title,
                fields = fields,
                ok = ok,
                preview = preview,
                error = if (ok) null else message,
                targetType = type,
                targetId = id,
                chatId = chatId,
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            DebugLogger.e("ChatTools", "The AI action could not be recorded", e)
        }
    }

    /** The place in the app where the outcome of a change can be seen, for the Open button of the AI actions folder. */
    private suspend fun target(name: String, args: JsonObject, answer: JsonObject?): Pair<AiTargetType?, Long> = when {
        name == "delete_syllabus_topic" || name == "edit_syllabus_topic" || name == "move_syllabus_topic" ->
            subject(args.str("subject").orEmpty())?.let { AiTargetType.SYLLABUS to it.id } ?: (null to 0L)
        name.startsWith("delete_") || name == "bulk_delete_notes" || name == "restore_from_trash" -> AiTargetType.TRASH to 0L
        name == "bulk_move_notes" -> subject(args.str("subject").orEmpty())?.let { AiTargetType.SUBJECT to it.id } ?: (null to 0L)
        name in setOf("add_note", "update_note", "append_to_note", "set_note_status", "duplicate_note", "move_note") ->
            AiTargetType.NOTE to ((answer?.get("note_id") as? JsonPrimitive)?.longOrNull ?: args.long("note_id") ?: noteId(args.str("note_id").orEmpty()) ?: 0L)
        name == "add_subject" || name == "rename_subject" ->
            subject(args.str("new_name") ?: args.str("name").orEmpty())?.let { AiTargetType.SUBJECT to it.id } ?: (null to 0L)
        name == "add_syllabus" || name == "set_syllabus_status" ->
            subject(args.str("subject").orEmpty())?.let { AiTargetType.SYLLABUS to it.id } ?: (null to 0L)
        else -> AiTargetType.ATTENDANCE to 0L
    }

    private val ACTION_LABELS = mapOf(
        "add_subject" to "Added a subject", "rename_subject" to "Renamed a subject", "delete_subject" to "Deleted a subject",
        "add_note" to "Added a note", "update_note" to "Edited a note", "append_to_note" to "Added to a note",
        "delete_note" to "Moved a note to the Trash", "set_note_status" to "Changed a note's status",
        "add_timetable_slot" to "Added a lecture", "update_timetable_slot" to "Edited a lecture", "delete_timetable_slot" to "Moved a lecture to the Trash",
        "add_exam" to "Added an exam", "update_exam" to "Edited an exam", "delete_exam" to "Moved an exam to the Trash",
        "add_holiday" to "Added a holiday", "delete_holiday" to "Moved a holiday to the Trash",
        "set_attendance" to "Marked attendance", "add_syllabus" to "Added syllabus topics", "edit_syllabus_topic" to "Edited a syllabus topic", "restore_from_trash" to "Restored from the Trash", "set_exam_marks" to "Saved exam marks", "set_subject_goals" to "Set subject goals", "restore_note_version" to "Restored an earlier note text", "move_note" to "Moved a note", "bulk_move_notes" to "Moved notes", "bulk_delete_notes" to "Moved notes to the Trash", "duplicate_note" to "Duplicated a note", "bulk_set_attendance" to "Marked attendance", "add_flashcards" to "Added flashcards", "add_study_goal" to "Added a study goal", "add_event" to "Added an event", "complete_study_goal" to "Updated a study goal", "move_syllabus_topic" to "Moved a syllabus topic", "delete_syllabus_topic" to "Deleted a syllabus topic", "set_syllabus_status" to "Changed a syllabus topic",
    )

    /** The one syllabus topic of a subject matching [title] (exact first, then partly), or null when none or several do. */
    private suspend fun syllabusNode(subjectId: Long, title: String): SyllabusNodeEntity? {
        val nodes = container.database.syllabusDao().observeAll().first().filter { it.subjectId == subjectId }
        val t = title.trim()
        return nodes.filter { it.title.equals(t, true) }.ifEmpty { nodes.filter { it.title.contains(t, true) } }.singleOrNull()
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    private fun JsonObject.req(key: String): String = str(key) ?: throw IllegalArgumentException("$key is missing.")
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
    private fun JsonObject.dbl(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull
    private fun trim(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
