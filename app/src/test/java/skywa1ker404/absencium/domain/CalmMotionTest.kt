package skywa1ker404.absencium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import skywa1ker404.absencium.data.settings.VisualQuality
import skywa1ker404.absencium.ui.theme.QualityProfile

class CalmMotionTest {
    @Test fun calmKeepsBlurButDropsBounceAndLoops() {
        val full = QualityProfile.of(VisualQuality.QUALITY)
        val calm = full.calm()
        assertTrue(full.decorativeMotion)
        assertFalse(calm.decorativeMotion)
        assertEquals(full.blurEnabled, calm.blurEnabled)
        assertEquals(1f, calm.spring<Float>(dampingRatio = 0.4f).dampingRatio, 0f)
    }
}
