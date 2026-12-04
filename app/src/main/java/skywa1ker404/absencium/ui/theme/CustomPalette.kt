package skywa1ker404.absencium.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** "#RGB", "RGB", "#RRGGBB" or "RRGGBB" as an opaque colour; null when it is not a hex colour. */
fun parseHexColor(text: String): Color? {
    var hex = text.trim().removePrefix("#")
    if (hex.length == 3) hex = hex.map { "$it$it" }.joinToString("")
    if (hex.length != 6 || !hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return Color(0xFF000000L or hex.toLong(16))
}

/** The colour as six upper-case hex digits, the form kept in the settings. */
fun Color.toHex(): String {
    val rgb = ((red * 255f + 0.5f).toInt() shl 16) or ((green * 255f + 0.5f).toInt() shl 8) or (blue * 255f + 0.5f).toInt()
    return String.format("%06X", rgb)
}

/** The student's own colours: a main colour, and two optional companions that are worked out from it when left empty. */
class CustomColors(val primary: Color, val secondary: Color, val tertiary: Color)

/** Reads the stored "primary,secondary,tertiary" text; null when the main colour is missing or wrong. */
fun parseCustomColors(stored: String): CustomColors? {
    val parts = stored.split(',')
    val primary = parseHexColor(parts.getOrElse(0) { "" }) ?: return null
    val secondary = parseHexColor(parts.getOrElse(1) { "" }) ?: lerp(primary, Color(0xFF808080), 0.4f)
    val tertiary = parseHexColor(parts.getOrElse(2) { "" }) ?: lerp(primary, Color.White, 0.35f)
    return CustomColors(primary, secondary, tertiary)
}

fun encodeCustomColors(primary: String, secondary: String, tertiary: String): String? {
    val p = parseHexColor(primary) ?: return null
    val s = if (secondary.isBlank()) null else (parseHexColor(secondary) ?: return null)
    val t = if (tertiary.isBlank()) null else (parseHexColor(tertiary) ?: return null)
    return listOf(p.toHex(), s?.toHex().orEmpty(), t?.toHex().orEmpty()).joinToString(",")
}

/**
 * One light or dark theme from the three colours. Surfaces and text take a faint tint of the main colour; [toColorScheme] then
 * keeps every accent readable against them, so any hex value gives a usable theme. It adds no work at draw time, so
 * Performance mode and reduced motion are unaffected.
 */
fun CustomColors.variant(isDark: Boolean): PaletteVariant =
    if (isDark) {
        PaletteVariant(
            background = lerp(Color(0xFF0E0E10), primary, 0.08f),
            text = lerp(Color(0xFFEDEDED), primary, 0.06f),
            primary = primary, secondary = secondary, tertiary = tertiary,
            error = Color(0xFFFFB4AB),
        )
    } else {
        PaletteVariant(
            background = lerp(Color(0xFFFFFFFF), primary, 0.05f),
            text = lerp(Color(0xFF1B1B1F), primary, 0.10f),
            primary = primary, secondary = secondary, tertiary = tertiary,
            error = Color(0xFFBA1A1A),
        )
    }
