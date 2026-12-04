package skywa1ker404.absencium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SemesterArchiveTest {
    private val a = ArchivedSemester("Sem 1", "2026-01-05", "2026-05-30", "2026-06-01", listOf(ArchivedSubject("Maths", 40, 50), ArchivedSubject("Physics", 30, 50)))
    private val b = ArchivedSemester("Sem\t2", "", "", "2026-12-01", listOf(ArchivedSubject("Chem", 45, 50)))

    @Test fun roundTripKeepsEverything() {
        val back = decodeArchive(encodeArchive(listOf(a, b)))
        assertEquals(2, back.size)
        assertEquals(a, back[0])
        assertEquals("Sem 2", back[1].name)
        assertEquals(listOf(ArchivedSubject("Chem", 45, 50)), back[1].subjects)
    }

    @Test fun emptyTextHasNoSemesters() = assertEquals(emptyList<ArchivedSemester>(), decodeArchive(""))

    @Test fun totalsAndPercent() {
        assertEquals(70, a.present)
        assertEquals(100, a.held)
        assertEquals(70.0, a.percent!!, 0.001)
        assertNull(ArchivedSemester("x", "", "", "", emptyList()).percent)
    }

    @Test fun changesCompareWithThePreviousSemester() {
        val c = archiveChanges(listOf(a, b))
        assertNull(c[0])
        assertEquals(20.0, c[1]!!, 0.001)
    }
}
