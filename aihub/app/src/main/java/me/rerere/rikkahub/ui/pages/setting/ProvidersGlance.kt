package me.rerere.rikkahub.ui.pages.setting

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.AiApp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.components.ui.ProviderIcon
import me.rerere.rikkahub.ui.components.ui.Tag
import me.rerere.rikkahub.ui.components.ui.TagType
import me.rerere.rikkahub.ui.theme.LocalDarkMode

/**
 * The providers already set up, drawn the way the Model Providers page draws them (the provider's logo, its name and a "N models"
 * tag on a rounded card), so the host's setup flow can show what is connected without a second design. Tapping a card calls
 * [onOpen], which the host points at the real Model Providers page (search, add, import and edit live there).
 * Shows [empty] text when no provider has been added yet.
 */
@Composable
fun ProvidersGlance(application: Application, empty: String, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val store by produceState<SettingsStore?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                AiApp.start(application)
                org.koin.core.context.GlobalContext.get().get<SettingsStore>()
            }.getOrNull()
        }
    }
    val flow = remember(store) { store?.settingsFlow ?: emptyFlow() }
    val settings by flow.collectAsStateWithLifecycle(initialValue = null)
    val shape = RoundedCornerShape(26.dp)
    val card = if (LocalDarkMode.current) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh
    val providers = settings?.takeIf { !it.init }?.providers.orEmpty()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (providers.isEmpty()) {
            Text(
                text = if (settings == null || settings?.init == true) "Loading providers…" else empty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(shape).background(card).clickable(onClick = onOpen).fillMaxWidth().padding(20.dp),
            )
        }
        providers.forEach { provider ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(shape).background(card).clickable(onClick = onOpen).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProviderIcon(provider = provider, modifier = Modifier.size(40.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = provider.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!provider.enabled) Tag(type = TagType.DEFAULT) { Text(stringResource(R.string.setting_provider_page_disabled)) }
                        Tag(type = TagType.INFO) { Text(stringResource(R.string.setting_provider_page_model_count, provider.models.size)) }
                    }
                }
            }
        }
    }
}
