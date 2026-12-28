package dev.bikram.filepipe.data.preferences

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.bikram.filepipe.domain.export.SettingsBackupDto
import dev.bikram.filepipe.domain.model.HistorySortDirection
import dev.bikram.filepipe.domain.model.HistorySortKey
import dev.bikram.filepipe.ui.theme.CustomFontStorage
import dev.bikram.filepipe.ui.theme.normalizeCustomSeedHexOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_settings",
)

private val customSeedHexListJson =
    Json {
        ignoreUnknownKeys = true
    }

data class GithubReleaseAckState(
    val fingerprint: String?,
    val forInstalledVersion: String?,
)

data class SettingsRestoreOutcome(
    val foldersNeedingReselection: Int,
    val automationsDisabled: Boolean,
)

private fun decodeCustomSeedHexList(json: String?): List<String> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
        customSeedHexListJson.decodeFromString<List<String>>(json)
    }.getOrElse { emptyList() }
}

private object PrefKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val USE_BLACK_THEME = booleanPreferencesKey("use_black_theme")
    val USE_MATERIAL_YOU = booleanPreferencesKey("use_material_you")
    val COLOR_SOURCE = stringPreferencesKey("color_source")
    val THEME_PALETTE_STYLE = stringPreferencesKey("theme_palette_style")
    val EXPORT_FOLDER_URI = stringPreferencesKey("export_folder_uri")
    val CLOUD_EXPORT_FOLDER_URI = stringPreferencesKey("cloud_export_folder_uri")
    val AUTO_EXPORT_ON_CHANGE = booleanPreferencesKey("auto_export_on_change")
    val SCHEDULED_EXPORT = booleanPreferencesKey("scheduled_export_enabled")
    val LOG_RETENTION_DAYS = intPreferencesKey("log_retention_days")
    val SWIPE_START_TO_END = stringPreferencesKey("swipe_start_to_end")
    val SWIPE_END_TO_START = stringPreferencesKey("swipe_end_to_start")
    val PRIMARY_RULE_ACTION = stringPreferencesKey("primary_rule_action")
    val RULES_SORT_KEY = stringPreferencesKey("rules_sort_key")
    val RULES_SORT_DIRECTION = stringPreferencesKey("rules_sort_direction")
    val RULES_COMPACT_MODE = booleanPreferencesKey("rules_compact_mode")
    val HISTORY_SORT_KEY = stringPreferencesKey("history_sort_key")
    val HISTORY_SORT_DIRECTION = stringPreferencesKey("history_sort_direction")
    val BOOKMARKED_FOLDERS = stringPreferencesKey("bookmarked_folders")
    val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
    val PROGRESSIVE_BLUR = booleanPreferencesKey("progressive_blur_enabled")
    val LIQUID_GLASS = booleanPreferencesKey("liquid_glass_enabled")

    /** Legacy; migrated into [UPDATE_CHECK_SCHEDULE]. */
    val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_for_updates")
    val UPDATE_CHECK_SCHEDULE = stringPreferencesKey("update_check_schedule")
    val NOTIFY_ON_NEW_UPDATES = booleanPreferencesKey("notify_on_new_updates")
    val UPDATE_LAST_NOTIFIED_DEDUPE_KEY = stringPreferencesKey("update_last_notified_dedupe_key")
    val GITHUB_ACK_FINGERPRINT = stringPreferencesKey("github_last_acknowledged_release_fingerprint")
    val GITHUB_ACK_INSTALLED_VERSION = stringPreferencesKey("github_acknowledged_for_installed_version")
    val LAST_SEEN_APP_VERSION = stringPreferencesKey("last_seen_app_version")
    val SAVE_UPDATE_APK_TO_DOWNLOADS = booleanPreferencesKey("save_update_apk_to_downloads")
    val UPDATE_APK_DOWNLOADS_COPY_SUCCEEDED = booleanPreferencesKey("update_apk_downloads_copy_succeeded")
    val USE_GRADIENT_BACKGROUND = booleanPreferencesKey("use_gradient_background")
    val ENHANCED_SHADING = booleanPreferencesKey("enhanced_shading")
    val SHADING_INTENSITY = stringPreferencesKey("shading_intensity")
    val SHADING_INTENSITY_FACTOR = floatPreferencesKey("shading_intensity_factor")
    val UI_SCALE = floatPreferencesKey("ui_scale")

    /** Legacy DataStore key; read once then removed in [UserPreferencesRepository.migrateLegacyEnhancedShadingPreferenceIfNeeded]. */
    val ENHANCED_SHADING_LEGACY = booleanPreferencesKey("fixed_card_colors")

    /** Legacy; migrated into [CUSTOM_SEED_HEX_LIST] + [ACTIVE_CUSTOM_SEED_HEX]. */
    val CUSTOM_SEED_HEX = stringPreferencesKey("custom_seed_hex")
    val CUSTOM_SEED_HEX_LIST = stringPreferencesKey("custom_seed_hex_list")
    val ACTIVE_CUSTOM_SEED_HEX = stringPreferencesKey("active_custom_seed_hex")
    val FOLDER_ACCESS_MODE = stringPreferencesKey("folder_access_mode")
    val IN_APP_REVIEW_AUTO_NEVER_ASK_AGAIN = booleanPreferencesKey("in_app_review_auto_never_ask_again")
    val PLAY_AUTO_REVIEW_PROMPTED_FOR_LAST_UPDATE_TIME =
        longPreferencesKey("play_auto_review_prompted_for_last_update_time")
    val DEVELOPER_OPTIONS_ENABLED = booleanPreferencesKey("developer_options_enabled")
    val DEV_MOCK_RULE_IDS = stringSetPreferencesKey("dev_mock_rule_ids")
    val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
    val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
    val TIME_PICKER_MODE = stringPreferencesKey("time_picker_mode")
}

private enum class ShadingIntensity {
    NONE,
    SUBTLE,
    MEDIUM,
    INTENSE,
}

private fun legacyShadingEnumToFactor(intensity: ShadingIntensity): Float =
    when (intensity) {
        ShadingIntensity.NONE -> 0.0f
        ShadingIntensity.SUBTLE -> 0.4f
        ShadingIntensity.MEDIUM -> 1.0f
        ShadingIntensity.INTENSE -> 1.8f
    }

private fun readShadingIntensity(prefs: Preferences): Float =
    prefs[PrefKeys.SHADING_INTENSITY_FACTOR]
        ?: runCatching {
            legacyShadingEnumToFactor(ShadingIntensity.valueOf(prefs[PrefKeys.SHADING_INTENSITY] ?: ""))
        }.getOrElse {
            // Honor an explicit legacy on/off bool from older installs (true == "skip tint" == off);
            // fall back to the medium default only when nothing was ever stored (fresh install).
            when (prefs[PrefKeys.ENHANCED_SHADING] ?: prefs[PrefKeys.ENHANCED_SHADING_LEGACY]) {
                true -> 0.0f
                false -> 1.0f
                null -> DEFAULT_SHADING_INTENSITY
            }
        }

@Singleton
class UserPreferencesRepository
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val dataStore = context.userPreferencesDataStore

        val preferencesFlow: Flow<AppPreferences> =
            dataStore.data.map { prefs ->
                val rawTheme = prefs[PrefKeys.THEME_MODE]
                val parsedMode = rawTheme?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                val legacyBlackTheme = isLegacyBlackThemeModeName(rawTheme)
                val legacyMaterialYou = rawTheme == "MATERIAL_YOU"
                val themeMode =
                    when {
                        legacyMaterialYou -> AppThemeMode.DARK
                        parsedMode != null -> parsedMode.migrated()
                        else -> AppThemeMode.SYSTEM
                    }
                val useBlackTheme = (prefs[PrefKeys.USE_BLACK_THEME] ?: false) || legacyBlackTheme
                val storedColorSource =
                    prefs[PrefKeys.COLOR_SOURCE]?.let { raw ->
                        runCatching { AppColorSource.valueOf(raw) }.getOrNull()?.migrated()
                    }
                val colorSource =
                    storedColorSource ?: when {
                        legacyMaterialYou -> {
                            AppColorSource.MATERIAL_YOU
                        }

                        else -> {
                            val legacyToggle = prefs[PrefKeys.USE_MATERIAL_YOU] ?: true
                            if (legacyToggle) AppColorSource.MATERIAL_YOU else AppColorSource.DEFAULT
                        }
                    }
                val themePaletteStyle =
                    prefs[PrefKeys.THEME_PALETTE_STYLE]?.let { raw ->
                        runCatching { ThemePaletteStyle.valueOf(raw) }.getOrNull()
                    } ?: ThemePaletteStyle.TONAL_SPOT
                val listFromStore = prefs[PrefKeys.CUSTOM_SEED_HEX_LIST]?.let { decodeCustomSeedHexList(it) }
                val legacyHex = prefs[PrefKeys.CUSTOM_SEED_HEX].orEmpty().trim()
                val savedCustomSeedHexes =
                    when {
                        listFromStore != null -> listFromStore
                        legacyHex.isNotBlank() -> listOf(legacyHex)
                        else -> emptyList()
                    }
                val activeFromKey = prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX].orEmpty().trim()
                val activeCustomSeedHex =
                    when {
                        activeFromKey.isNotBlank() -> activeFromKey
                        savedCustomSeedHexes.isNotEmpty() -> savedCustomSeedHexes.first()
                        else -> ""
                    }
                AppPreferences(
                    themeMode = themeMode,
                    useBlackTheme = useBlackTheme,
                    colorSource = colorSource,
                    savedCustomSeedHexes = savedCustomSeedHexes,
                    activeCustomSeedHex = activeCustomSeedHex,
                    themePaletteStyle = themePaletteStyle,
                    exportFolderUri = prefs[PrefKeys.EXPORT_FOLDER_URI].orEmpty(),
                    cloudExportFolderUri = prefs[PrefKeys.CLOUD_EXPORT_FOLDER_URI].orEmpty(),
                    autoExportOnRuleChange = prefs[PrefKeys.AUTO_EXPORT_ON_CHANGE] ?: false,
                    scheduledExportEnabled = prefs[PrefKeys.SCHEDULED_EXPORT] ?: false,
                    logRetentionDays = prefs[PrefKeys.LOG_RETENTION_DAYS] ?: 30,
                    swipeStartToEnd =
                        prefs[PrefKeys.SWIPE_START_TO_END]
                            ?.let { runCatching { SwipeAction.valueOf(it) }.getOrNull() }
                            ?: SwipeAction.EDIT,
                    swipeEndToStart =
                        prefs[PrefKeys.SWIPE_END_TO_START]
                            ?.let { runCatching { SwipeAction.valueOf(it) }.getOrNull() }
                            ?: SwipeAction.DELETE,
                    primaryRuleAction =
                        prefs[PrefKeys.PRIMARY_RULE_ACTION]
                            ?.let { runCatching { PrimaryRuleAction.valueOf(it) }.getOrNull() }
                            ?: PrimaryRuleAction.PREVIEW,
                    rulesSortKey =
                        prefs[PrefKeys.RULES_SORT_KEY]
                            ?.let { runCatching { HistorySortKey.valueOf(it) }.getOrNull() }
                            ?: HistorySortKey.LAST_RAN,
                    rulesSortDirection =
                        prefs[PrefKeys.RULES_SORT_DIRECTION]
                            ?.let { runCatching { HistorySortDirection.valueOf(it) }.getOrNull() }
                            ?: HistorySortDirection.DESCENDING,
                    rulesCompactMode = prefs[PrefKeys.RULES_COMPACT_MODE] ?: false,
                    historySortKey =
                        prefs[PrefKeys.HISTORY_SORT_KEY]
                            ?.let { runCatching { HistorySortKey.valueOf(it) }.getOrNull() }
                            ?: HistorySortKey.LAST_RAN,
                    historySortDirection =
                        prefs[PrefKeys.HISTORY_SORT_DIRECTION]
                            ?.let { runCatching { HistorySortDirection.valueOf(it) }.getOrNull() }
                            ?: HistorySortDirection.DESCENDING,
                    bookmarkedFolders =
                        prefs[PrefKeys.BOOKMARKED_FOLDERS]
                            ?.split("|")
                            ?.filter { it.isNotBlank() }
                            ?: emptyList(),
                    hasSeenIntro = prefs[PrefKeys.HAS_SEEN_INTRO] ?: false,
                    hapticFeedbackEnabled = prefs[PrefKeys.HAPTIC_FEEDBACK] ?: true,
                    progressiveBlurEnabled = prefs[PrefKeys.PROGRESSIVE_BLUR] ?: true,
                    liquidGlassEnabled = prefs[PrefKeys.LIQUID_GLASS] ?: false,
                    updateCheckSchedule =
                        prefs[PrefKeys.UPDATE_CHECK_SCHEDULE]?.let { raw ->
                            runCatching { UpdateCheckSchedule.valueOf(raw) }.getOrNull()
                        } ?: when (prefs[PrefKeys.AUTO_CHECK_UPDATES]) {
                            false -> UpdateCheckSchedule.NEVER
                            true -> UpdateCheckSchedule.AT_APP_START
                            null -> defaultUpdateCheckSchedule()
                        },
                    notifyOnNewUpdates = prefs[PrefKeys.NOTIFY_ON_NEW_UPDATES] ?: false,
                    updateLastNotifiedDedupeKey = prefs[PrefKeys.UPDATE_LAST_NOTIFIED_DEDUPE_KEY].orEmpty(),
                    saveUpdateApkToDownloads = prefs[PrefKeys.SAVE_UPDATE_APK_TO_DOWNLOADS] ?: false,
                    updateApkDownloadsCopySucceeded = prefs[PrefKeys.UPDATE_APK_DOWNLOADS_COPY_SUCCEEDED] ?: false,
                    useGradientBackground = prefs[PrefKeys.USE_GRADIENT_BACKGROUND] ?: true,
                    uiScale = clampUiScale(prefs[PrefKeys.UI_SCALE] ?: DEFAULT_UI_SCALE),
                    shadingIntensity = readShadingIntensity(prefs),
                    folderAccessMode =
                        normalizeFolderAccessModeStored(
                            prefs[PrefKeys.FOLDER_ACCESS_MODE]?.let { raw ->
                                runCatching { FolderAccessMode.valueOf(raw) }.getOrNull()
                            },
                        ),
                    inAppReviewAutoNeverAskAgain = prefs[PrefKeys.IN_APP_REVIEW_AUTO_NEVER_ASK_AGAIN] ?: false,
                    playAutoReviewPromptedForLastUpdateTime =
                        prefs[PrefKeys.PLAY_AUTO_REVIEW_PROMPTED_FOR_LAST_UPDATE_TIME] ?: 0L,
                    customFontPath = prefs[PrefKeys.CUSTOM_FONT_PATH].orEmpty(),
                    customFontName = prefs[PrefKeys.CUSTOM_FONT_NAME].orEmpty(),
                    timePickerMode =
                        prefs[PrefKeys.TIME_PICKER_MODE]?.let { raw ->
                            runCatching { TimePickerInputMode.valueOf(raw) }.getOrNull()
                        } ?: TimePickerInputMode.DIAL,
                )
            }

        val developerOptionsEnabledFlow: Flow<Boolean> =
            dataStore.data.map { prefs -> prefs[PrefKeys.DEVELOPER_OPTIONS_ENABLED] ?: false }

        val devMockRuleIdsFlow: Flow<Set<Long>> =
            dataStore.data.map { prefs ->
                prefs[PrefKeys.DEV_MOCK_RULE_IDS]
                    .orEmpty()
                    .mapNotNull(String::toLongOrNull)
                    .toSet()
            }

        suspend fun addDevMockRuleIds(ruleIds: Collection<Long>) {
            if (ruleIds.isEmpty()) return
            dataStore.edit { prefs ->
                val current = prefs[PrefKeys.DEV_MOCK_RULE_IDS].orEmpty()
                prefs[PrefKeys.DEV_MOCK_RULE_IDS] = current + ruleIds.map(Long::toString)
            }
        }

        suspend fun clearDevMockRuleIds() {
            dataStore.edit { prefs ->
                prefs.remove(PrefKeys.DEV_MOCK_RULE_IDS)
            }
        }

        suspend fun getPreferencesSnapshot(): AppPreferences = preferencesFlow.first()

        suspend fun setDeveloperOptionsEnabled(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.DEVELOPER_OPTIONS_ENABLED] = enabled }
        }

        suspend fun setThemeMode(mode: AppThemeMode) {
            dataStore.edit { it[PrefKeys.THEME_MODE] = mode.migrated().name }
        }

        suspend fun setTimePickerMode(mode: TimePickerInputMode) {
            dataStore.edit { it[PrefKeys.TIME_PICKER_MODE] = mode.name }
        }

        suspend fun setUseBlackTheme(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.USE_BLACK_THEME] = enabled }
        }

        /**
         * Rewrite legacy theme_mode BLACK to DARK + use_black_theme in DataStore.
         */
        suspend fun migrateLegacyBlackThemeIfNeeded() {
            dataStore.edit { prefs ->
                if (!isLegacyBlackThemeModeName(prefs[PrefKeys.THEME_MODE])) return@edit
                prefs[PrefKeys.THEME_MODE] = AppThemeMode.DARK.name
                prefs[PrefKeys.USE_BLACK_THEME] = true
            }
        }

        suspend fun setColorSource(source: AppColorSource) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.COLOR_SOURCE] = source.name
                prefs.remove(PrefKeys.USE_MATERIAL_YOU)
            }
        }

        suspend fun setThemePaletteStyle(style: ThemePaletteStyle) {
            dataStore.edit { it[PrefKeys.THEME_PALETTE_STYLE] = style.name }
        }

        suspend fun setExportFolderUri(uriString: String) {
            dataStore.edit { it[PrefKeys.EXPORT_FOLDER_URI] = uriString }
        }

        suspend fun setCloudExportFolderUri(uriString: String) {
            dataStore.edit { it[PrefKeys.CLOUD_EXPORT_FOLDER_URI] = uriString }
        }

        suspend fun setAutoExportOnRuleChange(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.AUTO_EXPORT_ON_CHANGE] = enabled }
        }

        suspend fun setScheduledExportEnabled(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.SCHEDULED_EXPORT] = enabled }
        }

        suspend fun setLogRetentionDays(days: Int) {
            dataStore.edit { it[PrefKeys.LOG_RETENTION_DAYS] = days }
        }

        suspend fun setSwipeStartToEnd(action: SwipeAction) {
            dataStore.edit { it[PrefKeys.SWIPE_START_TO_END] = action.name }
        }

        suspend fun setSwipeEndToStart(action: SwipeAction) {
            dataStore.edit { it[PrefKeys.SWIPE_END_TO_START] = action.name }
        }

        suspend fun setPrimaryRuleAction(action: PrimaryRuleAction) {
            dataStore.edit { it[PrefKeys.PRIMARY_RULE_ACTION] = action.name }
        }

        suspend fun setRulesSort(
            key: HistorySortKey,
            direction: HistorySortDirection,
        ) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.RULES_SORT_KEY] = key.name
                prefs[PrefKeys.RULES_SORT_DIRECTION] = direction.name
            }
        }

        suspend fun setRulesCompactMode(compact: Boolean) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.RULES_COMPACT_MODE] = compact
            }
        }

        suspend fun setHistorySort(
            key: HistorySortKey,
            direction: HistorySortDirection,
        ) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.HISTORY_SORT_KEY] = key.name
                prefs[PrefKeys.HISTORY_SORT_DIRECTION] = direction.name
            }
        }

        suspend fun addBookmark(path: String) {
            dataStore.edit { prefs ->
                val current = prefs[PrefKeys.BOOKMARKED_FOLDERS]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
                if (path !in current) {
                    prefs[PrefKeys.BOOKMARKED_FOLDERS] = (current + path).joinToString("|")
                }
            }
        }

        suspend fun removeBookmark(path: String) {
            dataStore.edit { prefs ->
                val current = prefs[PrefKeys.BOOKMARKED_FOLDERS]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
                prefs[PrefKeys.BOOKMARKED_FOLDERS] = current.filter { it != path }.joinToString("|")
            }
        }

        suspend fun markIntroSeen() {
            dataStore.edit { it[PrefKeys.HAS_SEEN_INTRO] = true }
        }

        suspend fun resetFirstLaunchFlag() {
            dataStore.edit { it[PrefKeys.HAS_SEEN_INTRO] = false }
        }

        suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.HAPTIC_FEEDBACK] = enabled }
        }

        suspend fun setProgressiveBlurEnabled(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.PROGRESSIVE_BLUR] = enabled }
        }

        suspend fun setLiquidGlassEnabled(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.LIQUID_GLASS] = enabled }
        }

        suspend fun setCustomFont(
            path: String,
            displayName: String,
        ) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.CUSTOM_FONT_PATH] = path
                prefs[PrefKeys.CUSTOM_FONT_NAME] = displayName
            }
        }

        suspend fun clearCustomFont() {
            CustomFontStorage.deleteStoredFontFiles(context)
            dataStore.edit { prefs ->
                prefs.remove(PrefKeys.CUSTOM_FONT_PATH)
                prefs.remove(PrefKeys.CUSTOM_FONT_NAME)
            }
        }

        suspend fun setUpdateCheckSchedule(schedule: UpdateCheckSchedule) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.UPDATE_CHECK_SCHEDULE] = schedule.name
                prefs.remove(PrefKeys.AUTO_CHECK_UPDATES)
            }
        }

        suspend fun setNotifyOnNewUpdates(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.NOTIFY_ON_NEW_UPDATES] = enabled }
        }

        suspend fun setUpdateLastNotifiedDedupeKey(key: String) {
            dataStore.edit { it[PrefKeys.UPDATE_LAST_NOTIFIED_DEDUPE_KEY] = key }
        }

        suspend fun clearUpdateLastNotifiedDedupeKey() {
            dataStore.edit { it.remove(PrefKeys.UPDATE_LAST_NOTIFIED_DEDUPE_KEY) }
        }

        suspend fun readGithubReleaseAck(): GithubReleaseAckState {
            val prefs = dataStore.data.first()
            return GithubReleaseAckState(
                fingerprint = prefs[PrefKeys.GITHUB_ACK_FINGERPRINT],
                forInstalledVersion = prefs[PrefKeys.GITHUB_ACK_INSTALLED_VERSION],
            )
        }

        suspend fun writeGithubReleaseAck(
            fingerprint: String,
            installedVersionName: String,
        ) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.GITHUB_ACK_FINGERPRINT] = fingerprint
                prefs[PrefKeys.GITHUB_ACK_INSTALLED_VERSION] = installedVersionName
            }
        }

        suspend fun clearGithubReleaseAck() {
            dataStore.edit { prefs ->
                prefs.remove(PrefKeys.GITHUB_ACK_FINGERPRINT)
                prefs.remove(PrefKeys.GITHUB_ACK_INSTALLED_VERSION)
            }
        }

        /** Null means this install has never recorded a version, i.e. it's a fresh install. */
        suspend fun getLastSeenAppVersion(): String? = dataStore.data.first()[PrefKeys.LAST_SEEN_APP_VERSION]

        suspend fun setLastSeenAppVersion(version: String) {
            dataStore.edit { it[PrefKeys.LAST_SEEN_APP_VERSION] = version }
        }

        /**
         * One-time: `auto_check_for_updates` boolean -> [PrefKeys.UPDATE_CHECK_SCHEDULE]; removes legacy key.
         */
        suspend fun migrateLegacyAutoCheckToScheduleIfNeeded() {
            dataStore.edit { prefs ->
                if (prefs[PrefKeys.UPDATE_CHECK_SCHEDULE] != null) {
                    prefs.remove(PrefKeys.AUTO_CHECK_UPDATES)
                    return@edit
                }
                val legacy = prefs[PrefKeys.AUTO_CHECK_UPDATES]
                val scheduleName =
                    when (legacy) {
                        false -> UpdateCheckSchedule.NEVER.name
                        true -> UpdateCheckSchedule.AT_APP_START.name
                        null -> defaultUpdateCheckSchedule().name
                    }
                prefs[PrefKeys.UPDATE_CHECK_SCHEDULE] = scheduleName
                prefs.remove(PrefKeys.AUTO_CHECK_UPDATES)
            }
        }

        suspend fun setSaveUpdateApkToDownloads(enabled: Boolean) {
            dataStore.edit { prefs ->
                prefs[PrefKeys.SAVE_UPDATE_APK_TO_DOWNLOADS] = enabled
                prefs.remove(PrefKeys.UPDATE_APK_DOWNLOADS_COPY_SUCCEEDED)
            }
        }

        suspend fun clearUpdateApkDownloadsCopySucceeded() {
            dataStore.edit { it.remove(PrefKeys.UPDATE_APK_DOWNLOADS_COPY_SUCCEEDED) }
        }

        suspend fun markUpdateApkDownloadsCopySucceeded() {
            dataStore.edit { it[PrefKeys.UPDATE_APK_DOWNLOADS_COPY_SUCCEEDED] = true }
        }

        suspend fun setUseGradientBackground(enabled: Boolean) {
            dataStore.edit { it[PrefKeys.USE_GRADIENT_BACKGROUND] = enabled }
        }

        suspend fun setUseEnhancedShading(enabled: Boolean) {
            setShadingIntensity(if (enabled) 1.0f else 0.0f)
        }

        suspend fun setShadingIntensity(intensity: Float) {
            dataStore.edit { prefs ->
                // Single source of truth. Drop the legacy mirror keys so the value can't drift
                // across the three representations; readShadingIntensity() still migrates them
                // for installs that predate the factor key.
                prefs[PrefKeys.SHADING_INTENSITY_FACTOR] = intensity
                prefs.remove(PrefKeys.SHADING_INTENSITY)
                prefs.remove(PrefKeys.ENHANCED_SHADING)
                prefs.remove(PrefKeys.ENHANCED_SHADING_LEGACY)
            }
        }

        suspend fun setUiScale(scale: Float) {
            dataStore.edit { it[PrefKeys.UI_SCALE] = clampUiScale(scale) }
        }

        /**
         * Copies `fixed_card_colors` into [PrefKeys.ENHANCED_SHADING] if needed, then deletes the legacy key.
         * Safe to call on every launch.
         */
        suspend fun migrateLegacyEnhancedShadingPreferenceIfNeeded() {
            dataStore.edit { prefs ->
                if (!prefs.contains(PrefKeys.ENHANCED_SHADING_LEGACY)) return@edit
                if (!prefs.contains(PrefKeys.ENHANCED_SHADING)) {
                    prefs[PrefKeys.ENHANCED_SHADING] = prefs[PrefKeys.ENHANCED_SHADING_LEGACY] ?: false
                }
                prefs.remove(PrefKeys.ENHANCED_SHADING_LEGACY)
            }
        }

        suspend fun setFolderAccessMode(mode: FolderAccessMode) {
            dataStore.edit { it[PrefKeys.FOLDER_ACCESS_MODE] = mode.name }
        }

        suspend fun setInAppReviewAutoNeverAskAgain(neverAskAgain: Boolean) {
            dataStore.edit { it[PrefKeys.IN_APP_REVIEW_AUTO_NEVER_ASK_AGAIN] = neverAskAgain }
        }

        suspend fun setPlayAutoReviewPromptedForLastUpdateTime(lastUpdateTimeMillis: Long) {
            dataStore.edit {
                it[PrefKeys.PLAY_AUTO_REVIEW_PROMPTED_FOR_LAST_UPDATE_TIME] = lastUpdateTimeMillis
            }
        }

        /**
         * One-time: persist [FolderAccessMode.SAF_ONLY] when legacy [FolderAccessMode.DEFERRED] was stored.
         * Safe to call repeatedly.
         */
        suspend fun migrateDeferredFolderAccessIfNeeded() {
            dataStore.edit { prefs ->
                if (prefs[PrefKeys.FOLDER_ACCESS_MODE] != FolderAccessMode.DEFERRED.name) return@edit
                prefs[PrefKeys.FOLDER_ACCESS_MODE] = FolderAccessMode.SAF_ONLY.name
            }
        }

        private fun normalizeFolderAccessModeStored(mode: FolderAccessMode?): FolderAccessMode =
            when (mode) {
                null -> FolderAccessMode.SAF_ONLY
                FolderAccessMode.DEFERRED -> FolderAccessMode.SAF_ONLY
                else -> mode
            }

        /**
         * One-time migration from single [PrefKeys.CUSTOM_SEED_HEX] to list + active keys.
         * Safe to call repeatedly.
         */
        suspend fun migrateLegacyCustomSeedIfNeeded() {
            dataStore.edit { prefs ->
                if (prefs[PrefKeys.CUSTOM_SEED_HEX_LIST] != null) return@edit
                val legacy = prefs[PrefKeys.CUSTOM_SEED_HEX]?.trim()?.takeIf { it.isNotBlank() }
                if (legacy != null) {
                    prefs[PrefKeys.CUSTOM_SEED_HEX_LIST] =
                        customSeedHexListJson.encodeToString(listOf(legacy))
                    prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX] = legacy
                } else {
                    prefs[PrefKeys.CUSTOM_SEED_HEX_LIST] =
                        customSeedHexListJson.encodeToString(emptyList<String>())
                }
                prefs.remove(PrefKeys.CUSTOM_SEED_HEX)
            }
        }

        suspend fun resetAppSettingsPreferencesToDefaults() {
            dataStore.edit { prefs ->
                prefs.remove(PrefKeys.THEME_MODE)
                prefs.remove(PrefKeys.USE_MATERIAL_YOU)
                prefs.remove(PrefKeys.COLOR_SOURCE)
                prefs.remove(PrefKeys.THEME_PALETTE_STYLE)
                prefs.remove(PrefKeys.CUSTOM_SEED_HEX)
                prefs.remove(PrefKeys.CUSTOM_SEED_HEX_LIST)
                prefs.remove(PrefKeys.ACTIVE_CUSTOM_SEED_HEX)
                prefs.remove(PrefKeys.USE_GRADIENT_BACKGROUND)
                prefs.remove(PrefKeys.ENHANCED_SHADING)
                prefs.remove(PrefKeys.SHADING_INTENSITY)
                prefs.remove(PrefKeys.SHADING_INTENSITY_FACTOR)
                prefs.remove(PrefKeys.UI_SCALE)
                prefs.remove(PrefKeys.ENHANCED_SHADING_LEGACY)
                prefs.remove(PrefKeys.PROGRESSIVE_BLUR)
                prefs.remove(PrefKeys.LIQUID_GLASS)
                prefs.remove(PrefKeys.CUSTOM_FONT_PATH)
                prefs.remove(PrefKeys.CUSTOM_FONT_NAME)
                prefs.remove(PrefKeys.HAPTIC_FEEDBACK)
                prefs.remove(PrefKeys.SWIPE_START_TO_END)
                prefs.remove(PrefKeys.SWIPE_END_TO_START)
                prefs.remove(PrefKeys.LOG_RETENTION_DAYS)
                prefs.remove(PrefKeys.EXPORT_FOLDER_URI)
                prefs.remove(PrefKeys.CLOUD_EXPORT_FOLDER_URI)
                prefs.remove(PrefKeys.AUTO_EXPORT_ON_CHANGE)
                prefs.remove(PrefKeys.SCHEDULED_EXPORT)
                prefs.remove(PrefKeys.AUTO_CHECK_UPDATES)
                prefs.remove(PrefKeys.UPDATE_CHECK_SCHEDULE)
                prefs.remove(PrefKeys.NOTIFY_ON_NEW_UPDATES)
                prefs.remove(PrefKeys.SAVE_UPDATE_APK_TO_DOWNLOADS)
                prefs.remove(PrefKeys.DEVELOPER_OPTIONS_ENABLED)
            }
        }

        suspend fun addCustomSeedHex(rawInput: String) {
            migrateLegacyCustomSeedIfNeeded()
            val normalized = normalizeCustomSeedHexOrNull(rawInput) ?: return
            dataStore.edit { prefs ->
                val current = decodeCustomSeedHexList(prefs[PrefKeys.CUSTOM_SEED_HEX_LIST]).toMutableList()
                current.removeAll { existing ->
                    normalizeCustomSeedHexOrNull(existing) == normalized
                }
                current.add(normalized)
                prefs[PrefKeys.CUSTOM_SEED_HEX_LIST] =
                    customSeedHexListJson.encodeToString(current)
                prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX] = normalized
                prefs[PrefKeys.COLOR_SOURCE] = AppColorSource.CUSTOM.name
                prefs.remove(PrefKeys.USE_MATERIAL_YOU)
                prefs.remove(PrefKeys.CUSTOM_SEED_HEX)
            }
        }

        suspend fun selectCustomSeedHex(hex: String) {
            migrateLegacyCustomSeedIfNeeded()
            val targetNorm = normalizeCustomSeedHexOrNull(hex) ?: return
            dataStore.edit { prefs ->
                val storedSeeds =
                    decodeCustomSeedHexList(prefs[PrefKeys.CUSTOM_SEED_HEX_LIST])
                        .toMutableList()
                val matchedStored =
                    storedSeeds
                        .firstOrNull { stored ->
                            normalizeCustomSeedHexOrNull(stored) == targetNorm
                        }
                if (matchedStored == null) {
                    storedSeeds.add(targetNorm)
                    prefs[PrefKeys.CUSTOM_SEED_HEX_LIST] =
                        customSeedHexListJson.encodeToString(storedSeeds)
                }
                prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX] =
                    matchedStored?.let { stored ->
                        normalizeCustomSeedHexOrNull(stored) ?: stored
                    } ?: targetNorm
                prefs[PrefKeys.COLOR_SOURCE] = AppColorSource.CUSTOM.name
                prefs.remove(PrefKeys.USE_MATERIAL_YOU)
            }
        }

        suspend fun previewCustomSeedHex(hex: String) {
            migrateLegacyCustomSeedIfNeeded()
            val normalized = normalizeCustomSeedHexOrNull(hex) ?: return
            dataStore.edit { prefs ->
                prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX] = normalized
                prefs[PrefKeys.COLOR_SOURCE] = AppColorSource.CUSTOM.name
                prefs.remove(PrefKeys.USE_MATERIAL_YOU)
            }
        }

        suspend fun removeCustomSeedHex(hex: String) {
            migrateLegacyCustomSeedIfNeeded()
            val targetNorm = normalizeCustomSeedHexOrNull(hex) ?: return
            dataStore.edit { prefs ->
                val current = decodeCustomSeedHexList(prefs[PrefKeys.CUSTOM_SEED_HEX_LIST])
                val filtered =
                    current.filterNot { stored ->
                        normalizeCustomSeedHexOrNull(stored) == targetNorm
                    }
                prefs[PrefKeys.CUSTOM_SEED_HEX_LIST] =
                    customSeedHexListJson.encodeToString(filtered)
                val activeRaw = prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX].orEmpty()
                val activeNorm = normalizeCustomSeedHexOrNull(activeRaw)
                val wasActive = activeNorm == targetNorm
                if (wasActive) {
                    if (filtered.isEmpty()) {
                        prefs.remove(PrefKeys.ACTIVE_CUSTOM_SEED_HEX)
                        prefs[PrefKeys.COLOR_SOURCE] = AppColorSource.DEFAULT.name
                    } else {
                        val next = normalizeCustomSeedHexOrNull(filtered.first()) ?: filtered.first()
                        prefs[PrefKeys.ACTIVE_CUSTOM_SEED_HEX] = next
                    }
                }
                prefs.remove(PrefKeys.CUSTOM_SEED_HEX)
            }
        }

        private fun canRetainRestoredFolder(folderUriString: String): Boolean {
            if (folderUriString.isBlank()) return true
            // Unlike Remember, FilePipe supports raw paths through All Files Access, so they remain valid restore targets.
            if (!folderUriString.startsWith("content://")) return true
            val folderUri = folderUriString.toUri()
            val resolver = context.contentResolver
            val alreadyPersisted =
                resolver.persistedUriPermissions.any { permission ->
                    permission.uri == folderUri && permission.isReadPermission && permission.isWritePermission
                }
            if (alreadyPersisted) return true
            val permissionFlags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            if (runCatching { resolver.takePersistableUriPermission(folderUri, permissionFlags) }.isFailure) {
                return false
            }
            return resolver.persistedUriPermissions.any { permission ->
                permission.uri == folderUri && permission.isReadPermission && permission.isWritePermission
            }
        }

        suspend fun applySettingsFromBackup(dto: SettingsBackupDto): SettingsRestoreOutcome {
            var foldersNeedingReselection = 0
            val exportUriString =
                dto.exportFolderUri.takeIf(::canRetainRestoredFolder).orEmpty().also {
                    if (dto.exportFolderUri.isNotBlank() && it.isBlank()) foldersNeedingReselection += 1
                }
            val cloudExportUriString =
                dto.cloudExportFolderUri.takeIf(::canRetainRestoredFolder).orEmpty().also {
                    if (dto.cloudExportFolderUri.isNotBlank() && it.isBlank()) foldersNeedingReselection += 1
                }
            val restoredBookmarks =
                dto.bookmarkedFolders
                    .filter { folder -> folder.isNotBlank() }
                    .filter { folder ->
                        val canRetain = canRetainRestoredFolder(folder)
                        if (!canRetain) foldersNeedingReselection += 1
                        canRetain
                    }
            val hasBackupDestination = exportUriString.isNotBlank() || cloudExportUriString.isNotBlank()
            val automationsDisabled =
                !hasBackupDestination && (dto.autoExportOnRuleChange || dto.scheduledExportEnabled)
            dataStore.edit { prefs ->
                prefs.applyThemeAndAppearanceBackupSettings(dto)

                prefs[PrefKeys.EXPORT_FOLDER_URI] = exportUriString
                prefs[PrefKeys.CLOUD_EXPORT_FOLDER_URI] = cloudExportUriString
                prefs[PrefKeys.AUTO_EXPORT_ON_CHANGE] = dto.autoExportOnRuleChange && hasBackupDestination
                prefs[PrefKeys.SCHEDULED_EXPORT] = dto.scheduledExportEnabled && hasBackupDestination
                prefs[PrefKeys.LOG_RETENTION_DAYS] = dto.logRetentionDays

                runCatching { SwipeAction.valueOf(dto.swipeStartToEnd) }.getOrNull()?.let { action ->
                    prefs[PrefKeys.SWIPE_START_TO_END] = action.name
                }
                runCatching { SwipeAction.valueOf(dto.swipeEndToStart) }.getOrNull()?.let { action ->
                    prefs[PrefKeys.SWIPE_END_TO_START] = action.name
                }
                runCatching { PrimaryRuleAction.valueOf(dto.primaryRuleAction) }.getOrNull()?.let { action ->
                    prefs[PrefKeys.PRIMARY_RULE_ACTION] = action.name
                }
                dto.rulesSortKey?.let { raw ->
                    runCatching { HistorySortKey.valueOf(raw) }.getOrNull()?.let { key ->
                        prefs[PrefKeys.RULES_SORT_KEY] = key.name
                    }
                }
                dto.rulesSortDirection?.let { raw ->
                    runCatching { HistorySortDirection.valueOf(raw) }.getOrNull()?.let { direction ->
                        prefs[PrefKeys.RULES_SORT_DIRECTION] = direction.name
                    }
                }
                prefs[PrefKeys.RULES_COMPACT_MODE] = dto.rulesCompactMode
                dto.historySortKey?.let { raw ->
                    runCatching { HistorySortKey.valueOf(raw) }.getOrNull()?.let { key ->
                        prefs[PrefKeys.HISTORY_SORT_KEY] = key.name
                    }
                }
                dto.historySortDirection?.let { raw ->
                    runCatching { HistorySortDirection.valueOf(raw) }.getOrNull()?.let { direction ->
                        prefs[PrefKeys.HISTORY_SORT_DIRECTION] = direction.name
                    }
                }
                prefs[PrefKeys.BOOKMARKED_FOLDERS] =
                    restoredBookmarks.joinToString("|")

                prefs[PrefKeys.HAS_SEEN_INTRO] = dto.hasSeenIntro
                prefs[PrefKeys.HAPTIC_FEEDBACK] = dto.hapticFeedbackEnabled
                prefs[PrefKeys.PROGRESSIVE_BLUR] = dto.progressiveBlurEnabled
                prefs[PrefKeys.LIQUID_GLASS] = dto.liquidGlassEnabled
                val resolvedSchedule =
                    when {
                        !dto.updateCheckSchedule.isNullOrBlank() -> {
                            runCatching { UpdateCheckSchedule.valueOf(dto.updateCheckSchedule) }.getOrNull()
                                ?: defaultUpdateCheckSchedule()
                        }

                        dto.autoCheckForUpdates == false -> {
                            UpdateCheckSchedule.NEVER
                        }

                        else -> {
                            defaultUpdateCheckSchedule()
                        }
                    }
                prefs[PrefKeys.UPDATE_CHECK_SCHEDULE] = resolvedSchedule.name
                prefs.remove(PrefKeys.AUTO_CHECK_UPDATES)
                prefs[PrefKeys.NOTIFY_ON_NEW_UPDATES] = dto.notifyOnNewUpdates
                prefs[PrefKeys.SAVE_UPDATE_APK_TO_DOWNLOADS] = dto.saveUpdateApkToDownloads
                prefs.remove(PrefKeys.UPDATE_APK_DOWNLOADS_COPY_SUCCEEDED)
                prefs[PrefKeys.USE_GRADIENT_BACKGROUND] = dto.useGradientBackground
                // Older backups carry only the useEnhancedShading bool (true == shading on).
                val shadingIntensity = dto.shadingIntensity ?: if (dto.useEnhancedShading) 1.0f else 0.0f
                prefs[PrefKeys.SHADING_INTENSITY_FACTOR] = shadingIntensity
                prefs[PrefKeys.UI_SCALE] = clampUiScale(dto.uiScale ?: DEFAULT_UI_SCALE)
                prefs.remove(PrefKeys.SHADING_INTENSITY)
                prefs.remove(PrefKeys.ENHANCED_SHADING)
                prefs.remove(PrefKeys.ENHANCED_SHADING_LEGACY)

                dto.folderAccessMode?.let { raw ->
                    runCatching { FolderAccessMode.valueOf(raw) }.getOrNull()?.let { mode ->
                        val toStore = if (mode == FolderAccessMode.DEFERRED) FolderAccessMode.SAF_ONLY else mode
                        prefs[PrefKeys.FOLDER_ACCESS_MODE] = toStore.name
                    }
                }

                dto.timePickerMode?.let { raw ->
                    runCatching { TimePickerInputMode.valueOf(raw) }.getOrNull()?.let { mode ->
                        prefs[PrefKeys.TIME_PICKER_MODE] = mode.name
                    }
                }

                prefs.applyCustomSeedBackupSettings(dto)

                val restoredFontPath = dto.customFontPath.trim()
                if (restoredFontPath.isNotBlank() && java.io.File(restoredFontPath).isFile) {
                    prefs[PrefKeys.CUSTOM_FONT_PATH] = restoredFontPath
                    val restoredFontName = dto.customFontName.trim()
                    if (restoredFontName.isNotBlank()) {
                        prefs[PrefKeys.CUSTOM_FONT_NAME] = restoredFontName
                    } else {
                        prefs.remove(PrefKeys.CUSTOM_FONT_NAME)
                    }
                } else {
                    prefs.remove(PrefKeys.CUSTOM_FONT_PATH)
                    prefs.remove(PrefKeys.CUSTOM_FONT_NAME)
                }
            }
            return SettingsRestoreOutcome(
                foldersNeedingReselection = foldersNeedingReselection,
                automationsDisabled = automationsDisabled,
            )
        }

        private fun MutablePreferences.applyThemeAndAppearanceBackupSettings(dto: SettingsBackupDto) {
            if (isLegacyBlackThemeModeName(dto.themeMode)) {
                this[PrefKeys.THEME_MODE] = AppThemeMode.DARK.name
                this[PrefKeys.USE_BLACK_THEME] = true
            } else {
                val parsedThemeMode =
                    runCatching { AppThemeMode.valueOf(dto.themeMode) }.getOrDefault(AppThemeMode.SYSTEM)
                this[PrefKeys.THEME_MODE] = parsedThemeMode.migrated().name
                dto.useBlackTheme?.let { value ->
                    this[PrefKeys.USE_BLACK_THEME] = value
                }
            }

            val parsedColorSource =
                dto.colorSource?.let { raw ->
                    runCatching { AppColorSource.valueOf(raw) }.getOrNull()?.migrated()
                }
            when {
                parsedColorSource != null -> {
                    this[PrefKeys.COLOR_SOURCE] = parsedColorSource.name
                    this.remove(PrefKeys.USE_MATERIAL_YOU)
                }

                dto.useMaterialYou == true -> {
                    this.remove(PrefKeys.COLOR_SOURCE)
                    this[PrefKeys.USE_MATERIAL_YOU] = true
                }

                dto.useMaterialYou == false -> {
                    this.remove(PrefKeys.COLOR_SOURCE)
                    this[PrefKeys.USE_MATERIAL_YOU] = false
                }
            }

            dto.themePaletteStyle?.let { raw ->
                runCatching { ThemePaletteStyle.valueOf(raw) }.getOrNull()?.let { style ->
                    this[PrefKeys.THEME_PALETTE_STYLE] = style.name
                }
            }
        }

        private fun MutablePreferences.applyCustomSeedBackupSettings(dto: SettingsBackupDto) {
            val restoredList: List<String>? =
                when {
                    dto.customSeedHexes != null -> {
                        dto.customSeedHexes
                    }

                    !dto.activeCustomSeedHex.isNullOrBlank() -> {
                        listOf(dto.activeCustomSeedHex.trim())
                    }

                    !dto.customSeedHex.isNullOrBlank() -> {
                        listOf(dto.customSeedHex.trim())
                    }

                    else -> {
                        null
                    }
                }
            if (restoredList != null) {
                val normalizedList = restoredList.mapNotNull { normalizeCustomSeedHexOrNull(it) }.distinct()
                this[PrefKeys.CUSTOM_SEED_HEX_LIST] =
                    customSeedHexListJson.encodeToString(normalizedList)
                if (normalizedList.isEmpty()) {
                    this.remove(PrefKeys.ACTIVE_CUSTOM_SEED_HEX)
                    val sourceAfterColor =
                        this[PrefKeys.COLOR_SOURCE]?.let { raw ->
                            runCatching { AppColorSource.valueOf(raw) }.getOrNull()
                        }
                    if (sourceAfterColor == AppColorSource.CUSTOM) {
                        this[PrefKeys.COLOR_SOURCE] = AppColorSource.DEFAULT.name
                    }
                } else {
                    val activeCandidate =
                        when {
                            !dto.activeCustomSeedHex.isNullOrBlank() -> {
                                normalizeCustomSeedHexOrNull(dto.activeCustomSeedHex.trim())
                            }

                            !dto.customSeedHex.isNullOrBlank() -> {
                                normalizeCustomSeedHexOrNull(dto.customSeedHex.trim())
                            }

                            else -> {
                                normalizedList.firstOrNull()
                            }
                        }
                    val activeNorm =
                        when {
                            activeCandidate != null &&
                                normalizedList.any { normalizeCustomSeedHexOrNull(it) == activeCandidate } -> {
                                activeCandidate
                            }

                            else -> {
                                normalizeCustomSeedHexOrNull(normalizedList.first()) ?: normalizedList.first()
                            }
                        }
                    this[PrefKeys.ACTIVE_CUSTOM_SEED_HEX] = activeNorm
                }
                this.remove(PrefKeys.CUSTOM_SEED_HEX)
            }
        }
    }
