package dev.bikram.filepipe.screenshots

import dev.bikram.filepipe.BuildConfig
import dev.bikram.filepipe.data.preferences.AppColorSource
import dev.bikram.filepipe.data.preferences.AppThemeMode
import dev.bikram.filepipe.data.preferences.FolderAccessMode
import dev.bikram.filepipe.data.preferences.PrimaryRuleAction
import dev.bikram.filepipe.data.preferences.ThemePaletteStyle
import dev.bikram.filepipe.data.preferences.UpdateCheckSchedule
import dev.bikram.filepipe.devtools.DemoRuleSeed
import dev.bikram.filepipe.devtools.DevMockFileMove
import dev.bikram.filepipe.di.DevOptionsDependenciesEntryPoint
import dev.bikram.filepipe.domain.model.ConflictPolicy
import dev.bikram.filepipe.domain.model.FileMoved
import dev.bikram.filepipe.domain.model.FileUndoStatus
import dev.bikram.filepipe.domain.model.HistorySortDirection
import dev.bikram.filepipe.domain.model.HistorySortKey
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.Rule
import dev.bikram.filepipe.domain.model.RuleIcon
import dev.bikram.filepipe.domain.model.RunHistory
import dev.bikram.filepipe.domain.model.RunStatus
import dev.bikram.filepipe.domain.model.TriggerType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class DemoThemeConfig(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val useBlackTheme: Boolean = false,
    val colorSource: AppColorSource = AppColorSource.CURATED_GROVE,
    val themePaletteStyle: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT,
    val activeCustomSeedHex: String = "",
    val savedCustomSeedHexes: List<String> = emptyList(),
    val useGradientBackground: Boolean = true,
    val liquidGlassEnabled: Boolean? = null,
    val primaryRuleAction: PrimaryRuleAction = PrimaryRuleAction.PREVIEW,
    val developerOptionsEnabled: Boolean = false,
)

object ScreenshotDemoData {
    fun ensureDemoDirectoriesExist() = DemoRuleSeed.ensureDemoDirectoriesExist()

    /**
     * Wipes Room tables and configures DataStore preferences directly for a screenshot run
     * (mirrors Remember's `ScreenshotDemoData.resetAndConfigureEnvironment`).
     */
    suspend fun resetAndConfigureEnvironment(
        deps: DevOptionsDependenciesEntryPoint,
        themeConfig: DemoThemeConfig,
    ) {
        deps.appDatabase().clearAllTables()
        val prefs = deps.userPreferencesRepository()
        prefs.resetAppSettingsPreferencesToDefaults()
        prefs.clearDevMockRuleIds()
        prefs.markIntroSeen()
        prefs.setLastSeenAppVersion(BuildConfig.VERSION_NAME)
        prefs.setFolderAccessMode(FolderAccessMode.ALL_FILES_PREFERRED)
        prefs.setRulesSort(HistorySortKey.MY_ORDER, HistorySortDirection.ASCENDING)
        prefs.setRulesCompactMode(false)
        prefs.setHistorySort(HistorySortKey.LAST_RAN, HistorySortDirection.DESCENDING)
        prefs.setUpdateCheckSchedule(UpdateCheckSchedule.NEVER)
        prefs.setNotifyOnNewUpdates(false)
        prefs.setAutoExportOnRuleChange(false)
        prefs.setScheduledExportEnabled(false)
        prefs.setProgressiveBlurEnabled(true)
        themeConfig.liquidGlassEnabled?.let { enabled ->
            prefs.setLiquidGlassEnabled(enabled)
        }
        prefs.setUseGradientBackground(themeConfig.useGradientBackground)
        prefs.setThemeMode(themeConfig.themeMode)
        prefs.setUseBlackTheme(themeConfig.useBlackTheme)
        prefs.setThemePaletteStyle(themeConfig.themePaletteStyle)
        themeConfig.savedCustomSeedHexes.forEach { hex ->
            prefs.addCustomSeedHex(hex)
        }
        if (themeConfig.activeCustomSeedHex.isNotBlank() && themeConfig.activeCustomSeedHex !in themeConfig.savedCustomSeedHexes) {
            prefs.addCustomSeedHex(themeConfig.activeCustomSeedHex)
        }
        prefs.setColorSource(themeConfig.colorSource)
        prefs.setPrimaryRuleAction(themeConfig.primaryRuleAction)
        prefs.setDeveloperOptionsEnabled(themeConfig.developerOptionsEnabled)
    }

    fun buildPhoneRules(): List<Rule> = DemoRuleSeed.buildPhoneRules()

    fun buildTabletRules(): List<Rule> = DemoRuleSeed.buildTabletRules()

    fun buildPhoneDateGroupedHistoryEntries(): List<Pair<RunHistory, List<FileMoved>>> = DemoRuleSeed.buildPhoneDateGroupedHistoryEntries()

    fun buildMockMoveDetailData(
        includeTabletStatusVariety: Boolean,
    ): Pair<List<Rule>, List<Pair<RunHistory, List<FileMoved>>>> {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val primaryRunStart =
            today
                .atTime(LocalTime.of(12, 36, 10))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        val mockMoveRule =
            DemoRuleSeed.buildMockLargeFileMoveRule(
                name = "Mock move",
                id = 1L,
                sortOrder = 0,
            )
        val testRule =
            Rule(
                id = 2L,
                name = "Test",
                sourceFolderPaths = listOf("${DemoRuleSeed.STORAGE_ROOT}/Download"),
                destinationFolderPath = "${DemoRuleSeed.STORAGE_ROOT}/Pictures/Photos",
                fileExtensions = listOf("jpg", "png"),
                isEnabled = true,
                sortOrder = 1,
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.DEFAULT,
            )

        val mockMovedFiles =
            DemoRuleSeed.mockMovedFileNames.mapIndexed { fileIndex, fileName ->
                FileMoved(
                    fileName = fileName,
                    sourceUri = DevMockFileMove.sourceUri(fileName),
                    destinationUri = DevMockFileMove.destinationUri(fileName),
                    fileSizeBytes = DevMockFileMove.FILE_SIZE_BYTES,
                    movedAt = primaryRunStart + (fileIndex + 1) * 350L,
                    success = true,
                    undoStatus = FileUndoStatus.PENDING,
                )
            }

        val primaryMockEntry =
            RunHistory(
                ruleId = 1L,
                ruleName = "Mock move",
                triggeredBy = TriggerType.MANUAL,
                startedAt = primaryRunStart,
                completedAt = primaryRunStart + 4_200L,
                status = RunStatus.SUCCESS,
                totalFilesFound = mockMovedFiles.size,
                totalFilesMoved = mockMovedFiles.size,
                operationMode = OperationMode.MOVE,
            ) to mockMovedFiles

        val historyList =
            if (!includeTabletStatusVariety) {
                listOf(primaryMockEntry)
            } else {
                val secondSuccessStart = primaryRunStart - 30_000L
                val thirdSuccessStart = primaryRunStart - 4_440_000L
                val failedStart = primaryRunStart - 2_940_000L
                val cancelledFirstStart = primaryRunStart - 540_000L
                val cancelledSecondStart = primaryRunStart - 3_600_000L
                listOf(
                    primaryMockEntry,
                    RunHistory(
                        ruleId = 2L,
                        ruleName = "Test",
                        triggeredBy = TriggerType.MANUAL,
                        startedAt = secondSuccessStart,
                        completedAt = secondSuccessStart + 1_100L,
                        status = RunStatus.SUCCESS,
                        totalFilesFound = 2,
                        totalFilesMoved = 2,
                        operationMode = OperationMode.MOVE,
                    ) to
                        listOf(
                            FileMoved(
                                fileName = "photo-01.jpg",
                                sourceUri = "file://${DemoRuleSeed.STORAGE_ROOT}/Download/photo-01.jpg",
                                destinationUri = "file://${DemoRuleSeed.STORAGE_ROOT}/Pictures/Photos/photo-01.jpg",
                                fileSizeBytes = 4_200_000L,
                                movedAt = secondSuccessStart + 500L,
                                success = true,
                            ),
                            FileMoved(
                                fileName = "photo-02.jpg",
                                sourceUri = "file://${DemoRuleSeed.STORAGE_ROOT}/Download/photo-02.jpg",
                                destinationUri = "file://${DemoRuleSeed.STORAGE_ROOT}/Pictures/Photos/photo-02.jpg",
                                fileSizeBytes = 3_800_000L,
                                movedAt = secondSuccessStart + 900L,
                                success = true,
                            ),
                        ),
                    RunHistory(
                        ruleId = 1L,
                        ruleName = "Mock move",
                        triggeredBy = TriggerType.MANUAL,
                        startedAt = thirdSuccessStart,
                        completedAt = thirdSuccessStart + 4_100L,
                        status = RunStatus.SUCCESS,
                        totalFilesFound = mockMovedFiles.size,
                        totalFilesMoved = mockMovedFiles.size,
                        operationMode = OperationMode.MOVE,
                    ) to mockMovedFiles,
                    RunHistory(
                        ruleId = 1L,
                        ruleName = "Mock move",
                        triggeredBy = TriggerType.MANUAL,
                        startedAt = failedStart,
                        completedAt = failedStart + 600L,
                        status = RunStatus.FAILED,
                        totalFilesFound = 0,
                        totalFilesMoved = 0,
                        totalFilesFailed = 1,
                        errorMessage = "Destination folder is not accessible",
                        operationMode = OperationMode.MOVE,
                    ) to emptyList(),
                    RunHistory(
                        ruleId = 2L,
                        ruleName = "Test",
                        triggeredBy = TriggerType.MANUAL,
                        startedAt = cancelledFirstStart,
                        completedAt = cancelledFirstStart + 1_500L,
                        status = RunStatus.CANCELLED,
                        totalFilesFound = 4,
                        totalFilesMoved = 1,
                        cancelledUnprocessedCount = 3,
                        operationMode = OperationMode.MOVE,
                    ) to
                        listOf(
                            FileMoved(
                                fileName = "sample-01.png",
                                sourceUri = "file://${DemoRuleSeed.STORAGE_ROOT}/Download/sample-01.png",
                                destinationUri = "file://${DemoRuleSeed.STORAGE_ROOT}/Pictures/Photos/sample-01.png",
                                fileSizeBytes = 2_100_000L,
                                movedAt = cancelledFirstStart + 700L,
                                success = true,
                            ),
                        ),
                    RunHistory(
                        ruleId = 2L,
                        ruleName = "Test",
                        triggeredBy = TriggerType.MANUAL,
                        startedAt = cancelledSecondStart,
                        completedAt = cancelledSecondStart + 1_200L,
                        status = RunStatus.CANCELLED,
                        totalFilesFound = 3,
                        totalFilesMoved = 0,
                        cancelledUnprocessedCount = 3,
                        operationMode = OperationMode.MOVE,
                    ) to emptyList(),
                )
            }

        return listOf(mockMoveRule, testRule) to historyList
    }
}
