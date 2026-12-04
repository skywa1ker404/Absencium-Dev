package skywa1ker404.absencium.domain

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import skywa1ker404.absencium.ui.theme.encodeCustomColors
import skywa1ker404.absencium.ui.theme.parseCustomColors
import skywa1ker404.absencium.ui.theme.parseHexColor
import skywa1ker404.absencium.ui.theme.toHex

class CustomPaletteTest {
    @Test fun hexFormatsAreAccepted() {
        assertEquals(Color(0xFF6750A4), parseHexColor("#6750A4"))
        assertEquals(Color(0xFF6750A4), parseHexColor("6750a4"))
        assertEquals(Color(0xFFAABBCC), parseHexColor("#ABC"))
        assertNull(parseHexColor("#12345"))
        assertNull(parseHexColor("zzzzzz"))
        assertNull(parseHexColor(""))
    }

    @Test fun hexRoundTrips() {
        assertEquals("6750A4", Color(0xFF6750A4).toHex())
        assertEquals("000000", Color.Black.toHex())
        assertEquals("FFFFFF", Color.White.toHex())
    }

    @Test fun onlyTheMainColourIsRequired() {
        assertEquals("6750A4,,", encodeCustomColors("#6750a4", "", ""))
        assertNull(encodeCustomColors("", "#fff", ""))
        assertNull(encodeCustomColors("#6750A4", "nope", ""))
        val colors = parseCustomColors("6750A4,,")
        assertNotNull(colors)
        assertEquals(Color(0xFF6750A4), colors!!.primary)
    }

    @Test fun missingMainColourGivesNoPalette() = assertNull(parseCustomColors(""))
}
