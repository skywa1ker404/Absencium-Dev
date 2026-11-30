package skywa1ker404.absencium.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class IntervalShortTest {
    @Test
    fun readsDaysMonthsYears() {
        assertEquals("Today", intervalShort(0))
        assertEquals("1 d", intervalShort(1))
        assertEquals("29 d", intervalShort(29))
        assertEquals("1 mo", intervalShort(30))
        assertEquals("11 mo", intervalShort(364))
        assertEquals("1 y", intervalShort(365))
    }
}
