package skywa1ker404.absencium.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import skywa1ker404.absencium.AppContainer
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.data.ai.AiProvider
import skywa1ker404.absencium.data.ai.ApiStyle
import skywa1ker404.absencium.data.settings.AppSettings
import skywa1ker404.absencium.data.settings.AppStyle
import skywa1ker404.absencium.data.settings.AvatarShape
import skywa1ker404.absencium.data.settings.DisplaySize
import skywa1ker404.absencium.data.settings.ColorEngine
import skywa1ker404.absencium.data.settings.SettingsRepository
import skywa1ker404.absencium.data.settings.ThemeMode
import skywa1ker404.absencium.data.settings.ThemePreset
import skywa1ker404.absencium.data.settings.VisualQuality
import skywa1ker404.absencium.logging.DebugLogger
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setDisplayName(value: String) = launch { repository.setDisplayName(value) }
    fun setProfileDepartment(value: String) = launch { repository.setProfileDepartment(value) }
    fun setProfileDetails(course: String, year: String, college: String) = launch { repository.setProfileDetails(course, year, college) }

    fun setProfileAvatar(fileName: String) = launch { repository.setProfileAvatar(fileName) }

    fun setRemindLectureMinutes(minutes: Int) = launch { repository.setRemindLectureMinutes(minutes) }

    fun setRemindExamDays(days: Int) = launch { repository.setRemindExamDays(days) }

    fun setRemindLowAttendance(value: Boolean) = launch { repository.setRemindLowAttendance(value) }

    fun setSemesterDates(start: String, end: String) = launch { repository.setSemesterDates(start, end) }
    fun setCustomColors(value: String) = launch { repository.setCustomColors(value) }
    fun setSemesterArchive(value: String) = launch { repository.setSemesterArchive(value) }

    fun setPracticalWeight(weight: Int) = launch { repository.setPracticalWeight(weight) }

    fun setAttendanceUnitMinutes(minutes: Int) = launch { repository.setAttendanceUnitMinutes(minutes) }

    fun setExactReminders(value: Boolean) = launch { repository.setExactReminders(value) }

    fun setRemindExamHour(hour: Int) = launch { repository.setRemindExamHour(hour) }

    fun setRemindLowAttendanceHour(hour: Int) = launch { repository.setRemindLowAttendanceHour(hour) }

    fun setOfflineMode(value: Boolean) = launch { repository.setOfflineMode(value) }

    /** Starts Quiet Mode for [minutes], or until turned off when [minutes] is null; 0 ends it. */
    fun setQuiet(minutes: Int?) = launch {
        repository.setQuietUntil(
            when {
                minutes == null -> Long.MAX_VALUE
                minutes <= 0 -> 0L
                else -> System.currentTimeMillis() + minutes * 60_000L
            },
        )
    }

    fun toggleQuietEssential(kind: skywa1ker404.absencium.domain.ReminderKind, current: String) = launch {
        val set = current.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (!set.add(kind.name)) set.remove(kind.name)
        repository.setQuietEssential(set.joinToString(","))
    }
    fun setThemeMode(mode: ThemeMode) = launch { repository.setThemeMode(mode) }

    fun setMarksScale(scale: skywa1ker404.absencium.data.settings.MarksScale) = launch { repository.setMarksScale(scale) }

    fun setColorEngine(engine: ColorEngine) = launch { repository.setColorEngine(engine) }

    fun setThemePreset(preset: ThemePreset) = launch {
        repository.setThemePreset(preset)
        DebugLogger.i("Theme", "Theme preset set to ${preset.name}")
    }

    fun setIntroSeen() = launch { repository.setIntroSeen(true) }

    fun setLiquidGlass(value: Boolean) = launch { repository.setLiquidGlass(value) }

    fun setAppStyle(value: AppStyle) = launch { repository.setAppStyle(value) }

    fun setFrostedOverlays(value: Boolean) = launch { repository.setFrostedOverlays(value) }

    fun setGlassBlur(dp: Int) = launch { repository.setGlassBlur(dp) }

    fun setVisualQuality(value: VisualQuality) = launch {
        repository.setVisualQuality(value)
        DebugLogger.i("Quality", "Visual quality set to ${value.name}")
    }

    fun setPureBlack(value: Boolean) = launch { repository.setPureBlack(value) }

    fun setDisplaySize(value: DisplaySize) = launch { repository.setDisplaySize(value) }

    fun setCornerRadius(dp: Int) = launch { repository.setCornerRadius(dp) }

    fun setAvatarShape(value: AvatarShape) = launch { repository.setAvatarShape(value) }

    fun setAvatarFrame(value: Boolean) = launch { repository.setAvatarFrame(value) }
    fun setAiActionsKeepDays(days: Int) = launch { repository.setAiActionsKeepDays(days) }
    fun setHapticsEnabled(value: Boolean) = launch { repository.setHapticsEnabled(value) }
    fun setReduceMotion(value: Boolean) = launch { repository.setReduceMotion(value) }
    fun setWeekStart(value: String) = launch { repository.setWeekStart(value) }
    fun setSubtleHaptics(value: Boolean) = launch { repository.setSubtleHaptics(value) }
    fun setBottomBarAnchored(value: Boolean) = launch { repository.setBottomBarAnchored(value) }
    fun setBottomBarLabels(value: Boolean) = launch { repository.setBottomBarLabels(value) }

    fun setAttendanceThreshold(percent: Int) = launch { repository.setAttendanceThreshold(percent) }

    fun setFocusGraceMinutes(minutes: Int) = launch { repository.setFocusGraceMinutes(minutes) }

    fun setFocusMinutes(minutes: Int) = launch { repository.setFocusMinutes(minutes) }

    fun setShortBreakMinutes(minutes: Int) = launch { repository.setShortBreakMinutes(minutes) }

    fun setExamModeAutoSilence(value: Boolean) = launch { repository.setExamModeAutoSilence(value) }


    fun setSaturdayHoliday(value: Boolean) = launch { repository.setSaturdayHoliday(value) }

    fun setSundayHoliday(value: Boolean) = launch { repository.setSundayHoliday(value) }

    fun setAskAiEnabled(value: Boolean) = launch { repository.setAskAiEnabled(value) }


    fun setSearchImagesEnabled(value: Boolean) = launch { repository.setSearchImagesEnabled(value) }

    fun setGenerateImagesEnabled(value: Boolean) = launch { repository.setGenerateImagesEnabled(value) }

    fun setAiConnection(provider: AiProvider, baseUrl: String, model: String, style: ApiStyle) = launch {
        repository.setAiConnection(provider, baseUrl, model, style)
        DebugLogger.i("AI", "AI connection saved: provider=${provider.name} url=$baseUrl model=$model style=${style.name}")
    }

    fun setMomentumTrackerEnabled(value: Boolean) = launch { repository.setMomentumTrackerEnabled(value) }

    fun setSemesterManagerEnabled(value: Boolean) = launch { repository.setSemesterManagerEnabled(value) }

    fun setLowStorageCompressorEnabled(value: Boolean) =
        launch { repository.setLowStorageCompressorEnabled(value) }

    fun completeOnboarding() = launch {
        repository.setOnboardingComplete(true)
        DebugLogger.i("Onboarding", "Onboarding finished")
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}

private class SettingsViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        SettingsViewModel(container.settingsRepository) as T
}

@Composable
fun rememberSettingsViewModel(): SettingsViewModel {
    val container = LocalContext.current.appContainer
    return viewModel(factory = SettingsViewModelFactory(container))
}
