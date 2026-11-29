package me.rerere.rikkahub

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.data.ai.models.ModelCatalogService
import me.rerere.rikkahub.data.ai.models.ModelMetadataResolver
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.ui.pages.setting.components.FALLBACK_PROVIDER_PRESETS
import me.rerere.rikkahub.ui.pages.setting.components.ProviderPreset
import me.rerere.rikkahub.ui.pages.setting.components.toProviderPresets
import me.rerere.rikkahub.ui.pages.setting.components.toProviderSetting

/**
 * A short way to connect one provider from the host's own setup flow: pick a provider, paste its key, and the models are loaded and a
 * chat model chosen. It writes to the same settings the chat's Providers and Models pages read, so nothing is kept twice.
 */
object AiQuickSetup {
    /** One provider the student can connect. [keyUrl] is where its key is made, when the catalog knows. */
    class Provider internal constructor(
        val name: String,
        val description: String,
        val keyUrl: String?,
        /** True for the "your own server" entry: it asks for a web address and needs no key. */
        val custom: Boolean,
        internal val preset: ProviderPreset,
    )

    /** One model of the connected provider, as the model picker shows it. */
    data class ModelOption(val id: String, val name: String)

    /** What is connected now: the provider, its models and the chat model chosen. */
    data class Connected(val provider: String, val model: String, val modelId: String, val models: List<ModelOption>)

    private inline fun <reified T : Any> get(): T = org.koin.core.context.GlobalContext.get().get<T>()

    /** The recommended hosted providers (the ones that work with just a key), most recommended first. */
    suspend fun providers(app: Application): List<Provider> = withContext(Dispatchers.IO) {
        AiApp.start(app)
        val catalog = get<ModelCatalogService>()
        val snapshot = catalog.snapshotOrNull() ?: withTimeoutOrNull(3_000) { catalog.snapshotFlow.first { it != null } }
        val presets = snapshot?.toProviderPresets().orEmpty().ifEmpty { FALLBACK_PROVIDER_PRESETS }
        val hosted = presets.filter {
            it.type == ProviderSetting.OpenAI::class || it.type == ProviderSetting.Claude::class || it.type == ProviderSetting.Google::class
        }
        val recommended = hosted.filter { it.setupRecommended }.sortedBy { it.setupOrder }
        val shown = (recommended.ifEmpty { hosted }).take(8).map { Provider(it.name, it.setupDescription ?: it.description, it.apiKeyUrl ?: it.signupUrl, false, it) }
        shown + Provider(
            name = "Your own server",
            description = "Ollama, LM Studio or any OpenAI-compatible address. Often needs no key.",
            keyUrl = null,
            custom = true,
            preset = ProviderPreset(
                name = "Your own server",
                description = "Any OpenAI-compatible address",
                type = ProviderSetting.OpenAI::class,
                baseUrl = "http://localhost:11434/v1",
            ),
        )
    }

    /**
     * Connects [provider] with [apiKey]: loads its models, keeps the recommended ones, makes one the chat model and saves.
     * Returns null on success, or a sentence saying what went wrong (nothing is saved then).
     */
    suspend fun connect(app: Application, provider: Provider, apiKey: String, baseUrl: String? = null): String? = withContext(Dispatchers.IO) {
        try {
            AiApp.start(app)
            val key = apiKey.trim()
            val address = baseUrl?.trim()?.trimEnd('/').orEmpty()
            if (provider.custom && address.isEmpty()) return@withContext "Enter the server address first."
            if (!provider.custom && key.isEmpty()) return@withContext "Paste your key first."
            val store = get<SettingsStore>()
            val manager = get<ProviderManager>()
            val resolver = get<ModelMetadataResolver>()
            val preset = provider.preset
            val keyed: ProviderSetting = when (val base = preset.toProviderSetting()) {
                is ProviderSetting.OpenAI -> base.copy(apiKey = key, baseUrl = if (provider.custom) address else base.baseUrl)
                is ProviderSetting.Google -> base.copy(apiKey = key)
                is ProviderSetting.Claude -> base.copy(apiKey = key)
                else -> return@withContext "That provider cannot be set up here. Use Providers and keys."
            }
            val models: List<Model> = manager.getProviderByType(keyed).listModels(keyed)
                .map { resolver.applyToModel(it, providerHint = keyed) }
                .sortedBy { it.displayName.ifBlank { it.modelId } }
            if (models.isEmpty()) return@withContext if (provider.custom) "No models came back. Check the address and that the server is running." else "No models came back. Check the key and your connection."
            val byApiId = models.associateBy { it.modelId }
            val recommended = preset.setupModelIds.mapNotNull(byApiId::get)
            val kept = recommended.ifEmpty { models }
            val configured = keyed.copyProvider(enabled = true, models = kept)
            val current = withTimeoutOrNull(4_000) { store.settingsFlow.first { !it.init } } ?: return@withContext "Absencium AI is still starting. Try again."
            fun idFor(apiId: String?) = apiId?.let(byApiId::get)?.takeIf { m -> kept.any { it.id == m.id } }?.id
            val defaults = preset.setupDefaults
            val chat = idFor(defaults?.chat) ?: kept.first().id
            store.update(
                current.copy(
                    providers = listOf(configured) + current.providers.filter { it.id != configured.id && it.name != configured.name },
                    chatModelId = chat,
                    titleModelId = idFor(defaults?.title) ?: chat,
                    summarizerModelId = idFor(defaults?.summarizer) ?: chat,
                    ocrModelId = idFor(defaults?.ocr) ?: current.ocrModelId,
                    setupCompleted = true,
                ),
            )
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            "Could not connect: ${e.message?.take(160) ?: e.javaClass.simpleName}"
        }
    }

    /** The provider and chat model that are connected now, kept up to date. */
    fun connected(app: Application): Flow<Connected?> {
        AiApp.start(app)
        return get<SettingsStore>().settingsFlow.map { s ->
            val model = s.findModelById(s.chatModelId)
            val provider = model?.let { m -> s.providers.firstOrNull { it.enabled && it.models.any { x -> x.id == m.id } } }
            if (model == null || provider == null) null else Connected(
                provider = provider.name,
                model = model.displayName.ifBlank { model.modelId },
                modelId = model.id.toString(),
                models = provider.models.map { ModelOption(it.id.toString(), it.displayName.ifBlank { it.modelId }) },
            )
        }.distinctUntilChanged()
    }

    /** Makes [modelId] (from [Connected.models]) the model the chat and the app's AI features use. */
    suspend fun setChatModel(app: Application, modelId: String) {
        withContext(Dispatchers.IO) {
            AiApp.start(app)
            val store = get<SettingsStore>()
            val current = withTimeoutOrNull(4_000) { store.settingsFlow.first { !it.init } } ?: return@withContext
            val model = current.providers.flatMap { it.models }.firstOrNull { it.id.toString() == modelId } ?: return@withContext
            store.update(current.copy(chatModelId = model.id))
            Unit
        }
    }
}
