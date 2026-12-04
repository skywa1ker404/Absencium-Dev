package skywa1ker404.absencium.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.PopupBody
import skywa1ker404.absencium.ui.components.PopupShell
import skywa1ker404.absencium.ui.theme.encodeCustomColors
import skywa1ker404.absencium.ui.theme.parseCustomColors
import skywa1ker404.absencium.ui.theme.parseHexColor
import skywa1ker404.absencium.ui.theme.variant

/** Three hex fields with a live preview. Only the main colour is needed; the others are worked out from it when left empty. */
@Composable
fun CustomColorsPopup(stored: String, isDark: Boolean, onApply: (String) -> Unit, onDismiss: () -> Unit) {
    val parts = stored.split(',')
    var primary by remember { mutableStateOf(parts.getOrElse(0) { "" }) }
    var secondary by remember { mutableStateOf(parts.getOrElse(1) { "" }) }
    var tertiary by remember { mutableStateOf(parts.getOrElse(2) { "" }) }
    val encoded = encodeCustomColors(primary, secondary, tertiary)
    val preview = encoded?.let { parseCustomColors(it) }
    PopupShell(onDismissRequest = onDismiss) {
        PopupBody(title = "Custom colours", onClose = onDismiss) {
            HexField("Main colour, for example 6750A4", primary) { primary = it }
            HexField("Second colour (optional)", secondary) { secondary = it }
            HexField("Third colour (optional)", tertiary) { tertiary = it }
            if (preview != null) {
                val v = preview.variant(isDark)
                Row(
                    modifier = Modifier.fillMaxWidth().height(56.dp).clip(MaterialTheme.shapes.large).background(v.background),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(v.primary, v.secondary, v.tertiary, v.text).forEach { Box(Modifier.size(28.dp).background(it, CircleShape)) }
                }
            } else {
                HintText("Type a hex colour such as #6750A4. The preview follows the light or dark mode you are in.")
            }
            PillButton(text = "Use these colours", enabled = encoded != null, onClick = { encoded?.let(onApply) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun HexField(label: String, value: String, onChange: (String) -> Unit) {
    val bad = value.isNotBlank() && parseHexColor(value) == null
    AppTextField(
        value = value,
        onValueChange = { onChange(it.take(7)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = bad,
    )
}
