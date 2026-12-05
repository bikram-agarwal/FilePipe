package dev.bikram.filepipe.devtools

import android.os.Environment
import androidx.room.withTransaction
import dev.bikram.filepipe.AppDatabase
import dev.bikram.filepipe.data.local.dao.FileMovedDao
import dev.bikram.filepipe.data.local.dao.RunHistoryDao
import dev.bikram.filepipe.data.local.entity.FileMovedEntity
import dev.bikram.filepipe.data.local.entity.RunHistoryEntity
import dev.bikram.filepipe.data.repository.RuleRepository
import dev.bikram.filepipe.domain.model.ConflictPolicy
import dev.bikram.filepipe.domain.model.FileMoved
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.Rule
import dev.bikram.filepipe.domain.model.RuleIcon
import dev.bikram.filepipe.domain.model.RuleSchedule
import dev.bikram.filepipe.domain.model.RunHistory
import dev.bikram.filepipe.domain.model.RunStatus
import dev.bikram.filepipe.domain.model.ScheduleType
import dev.bikram.filepipe.domain.model.TriggerType
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Single source of truth for FilePipe's demo/mock rules and run history, shared by Developer
 * Options ("Add mock rules") and the Fastlane screenshot instrumentation suite (`capture_screenshots.ps1`).
 */
object DemoRuleSeed {
    const val STORAGE_ROOT = "/storage/emulated/0"

    private val demoDirectoryRelativePaths =
        listOf(
            "Pictures/Videos",
            "Pictures/Photos",
            "Pictures/Socials",
            "Pictures/WeChat",
            "Pictures/Reddit",
            "Pictures/Clips",
            "DCIM/TikTok",
            "Movies",
            "Movies/Exports",
            "Movies/Captures",
            "Download",
            "Download/Piko-Instagram",
            "Download/Telegram",
            "Documents",
            "Music",
            "Music/Incoming",
            "FilePipe Mock/Incoming",
            "FilePipe Mock/Organized",
        )

    val mockMovedFileNames =
        listOf(
            "conference-recording-01.mp4",
            "camera-roll-raw-01.mov",
            "family-photo-archive.jpg",
            "screenshot-home-screen.png",
            "podcast-mixdown.mp3",
            "ambient-session.flac",
            "quarterly-report.pdf",
            "contract-draft.docx",
            "project-backup.zip",
            "sensor-capture.dat",
        )

    fun isMockRule(
        rule: Rule,
        trackedMockRuleIds: Set<Long>,
    ): Boolean = rule.id in trackedMockRuleIds || DevMockFileMove.isMockRule(rule)

    fun ensureDemoDirectoriesExist() {
        val rootPath =
            runCatching { Environment.getExternalStorageDirectory().canonicalPath }
                .getOrDefault(STORAGE_ROOT)
        demoDirectoryRelativePaths.forEach { relativePath ->
            val _ =
                runCatching {
                    File(rootPath, relativePath).mkdirs()
                }
        }
    }

    fun buildMockLargeFileMoveRule(
        name: String = "Mock move",
        id: Long = 0L,
        sortOrder: Int = 0,
        now: Long = System.currentTimeMillis(),
    ): Rule =
        Rule(
            id = id,
            name = name,
            sourceFolderPaths = listOf(DevMockFileMove.SOURCE_FOLDER_URI),
            destinationFolderPath = DevMockFileMove.DESTINATION_FOLDER_URI,
            fileExtensions = listOf("mp4", "mov", "jpg", "png", "mp3", "flac", "pdf", "docx", "zip", "dat"),
            isEnabled = true,
            sortOrder = sortOrder,
            createdAt = now,
            updatedAt = now,
            conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
            operationMode = OperationMode.MOVE,
            suppressMissingSourceFolderCardWarning = true,
            icon = RuleIcon.DEFAULT,
        )

    /**
     * Seeds the full demo rule set (5 phone demo rules + the mock large-file move rule) and its
     * date-grouped run history directly into Room. Returns the IDs of the newly inserted rules so
     * callers can track them without modifying the Room schema.
     */
    suspend fun seedDemoRulesAndHistory(
        appDatabase: AppDatabase,
        ruleRepository: RuleRepository,
        runHistoryDao: RunHistoryDao,
        fileMovedDao: FileMovedDao,
        mockMoveRuleName: String,
        trackedMockRuleIds: Set<Long>,
    ): List<Long> {
        ensureDemoDirectoriesExist()
        val existingRules = ruleRepository.getAllRulesOrderedBySortOrder()
        val existingMockNames =
            existingRules
                .filter { rule -> isMockRule(rule, trackedMockRuleIds) }
                .mapTo(mutableSetOf()) { rule -> rule.name }
        val hasMockMoveRule = existingRules.any(DevMockFileMove::isMockRule)
        val insertedRuleIdsByName = mutableMapOf<String, Long>()
        val insertedRuleIds = mutableListOf<Long>()
        var nextSortOrder = (existingRules.maxOfOrNull { rule -> rule.sortOrder } ?: -1) + 1

        buildPhoneRules().forEach { demoRule ->
            if (demoRule.name !in existingMockNames) {
                val savedId =
                    ruleRepository.saveRule(
                        demoRule.copy(
                            id = 0L,
                            sortOrder = nextSortOrder++,
                        ),
                    )
                insertedRuleIdsByName[demoRule.name] = savedId
                insertedRuleIds += savedId
            }
        }

        if (!hasMockMoveRule) {
            val savedId =
                ruleRepository.saveRule(
                    buildMockLargeFileMoveRule(
                        name = mockMoveRuleName,
                        id = 0L,
                        sortOrder = nextSortOrder,
                    ),
                )
            insertedRuleIds += savedId
        }

        val videosRuleId = insertedRuleIdsByName["Videos"]
        val imagesRuleId = insertedRuleIdsByName["Images"]
        if (videosRuleId != null && imagesRuleId != null) {
            insertHistoryEntries(
                appDatabase = appDatabase,
                runHistoryDao = runHistoryDao,
                fileMovedDao = fileMovedDao,
                historyEntries =
                    buildPhoneDateGroupedHistoryEntries(
                        videosRuleId = videosRuleId,
                        imagesRuleId = imagesRuleId,
                    ),
            )
        }
        return insertedRuleIds
    }

    /**
     * Inserts [rules] and [historyEntries] directly into Room, remapping each history entry's
     * template `ruleId` to the newly assigned Room row ID. Shared by Dev Options and the Fastlane
     * screenshot suite.
     */
    suspend fun insertRulesAndHistory(
        appDatabase: AppDatabase,
        ruleRepository: RuleRepository,
        runHistoryDao: RunHistoryDao,
        fileMovedDao: FileMovedDao,
        rules: List<Rule>,
        historyEntries: List<Pair<RunHistory, List<FileMoved>>> = emptyList(),
    ): List<Long> {
        ensureDemoDirectoriesExist()
        val idRemap = mutableMapOf<Long, Long>()
        val insertedIds = mutableListOf<Long>()
        rules.forEachIndexed { index, rule ->
            val savedId =
                ruleRepository.saveRule(
                    rule.copy(
                        id = 0L,
                        sortOrder = if (rule.sortOrder >= 0) rule.sortOrder else index,
                    ),
                )
            if (rule.id != 0L) {
                idRemap[rule.id] = savedId
            }
            insertedIds += savedId
        }
        if (historyEntries.isNotEmpty()) {
            val remappedHistory =
                historyEntries.map { (history, movedFiles) ->
                    val mappedRuleId = history.ruleId?.let { oldId -> idRemap[oldId] ?: oldId }
                    history.copy(ruleId = mappedRuleId) to movedFiles
                }
            insertHistoryEntries(
                appDatabase = appDatabase,
                runHistoryDao = runHistoryDao,
                fileMovedDao = fileMovedDao,
                historyEntries = remappedHistory,
            )
        }
        return insertedIds
    }

    suspend fun insertHistoryEntries(
        appDatabase: AppDatabase,
        runHistoryDao: RunHistoryDao,
        fileMovedDao: FileMovedDao,
        historyEntries: List<Pair<RunHistory, List<FileMoved>>>,
    ) {
        if (historyEntries.isEmpty()) return
        appDatabase.withTransaction {
            historyEntries.forEach { (history, movedFiles) ->
                val historyId =
                    runHistoryDao.insertHistory(
                        RunHistoryEntity(
                            ruleId = history.ruleId,
                            ruleName = history.ruleName,
                            triggeredBy = history.triggeredBy,
                            startedAt = history.startedAt,
                            completedAt = history.completedAt,
                            status = history.status,
                            totalFilesFound = history.totalFilesFound,
                            totalFilesMoved = history.totalFilesMoved,
                            totalFilesFailed = history.totalFilesFailed,
                            cancelledUnprocessedCount = history.cancelledUnprocessedCount,
                            errorMessage = history.errorMessage,
                            operationMode = history.operationMode,
                        ),
                    )
                if (movedFiles.isNotEmpty()) {
                    fileMovedDao.insertFilesMoved(
                        movedFiles.map { movedFile ->
                            FileMovedEntity(
                                runHistoryId = historyId,
                                fileName = movedFile.fileName,
                                sourceUri = movedFile.sourceUri,
                                destinationUri = movedFile.destinationUri,
                                fileSizeBytes = movedFile.fileSizeBytes,
                                movedAt = movedFile.movedAt,
                                success = movedFile.success,
                                skipped = movedFile.skipped,
                                errorMessage = movedFile.errorMessage,
                                undoStatus = movedFile.undoStatus,
                            )
                        },
                    )
                }
            }
        }
    }

    fun buildPhoneRules(): List<Rule> {
        val createdTimestamp = System.currentTimeMillis() - 86_400_000L
        val dailyAtEightPm =
            RuleSchedule(
                type = ScheduleType.DAILY,
                hour = 20,
                minute = 0,
            )
        return listOf(
            Rule(
                id = 1L,
                name = "Videos",
                sourceFolderPaths =
                    listOf(
                        "$STORAGE_ROOT/Pictures/Videos",
                        "$STORAGE_ROOT/DCIM/TikTok",
                        "$STORAGE_ROOT/Movies",
                        "$STORAGE_ROOT/Movies/Exports",
                        "$STORAGE_ROOT/Download/Telegram",
                        "$STORAGE_ROOT/Pictures/Clips",
                    ),
                destinationFolderPath = "$STORAGE_ROOT/Pictures/Photos",
                fileExtensions = listOf("mp4", "mov", "mkv", "avi", "webm"),
                isEnabled = true,
                sortOrder = 0,
                cardModeOverride = false,
                groupName = "Media",
                schedule = dailyAtEightPm,
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                scanSubdirectories = true,
                recreateDestinationSubfolders = true,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.VIDEO,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 2L,
                name = "Images",
                sourceFolderPaths =
                    listOf(
                        "$STORAGE_ROOT/DCIM/TikTok",
                        "$STORAGE_ROOT/Download/Piko-Instagram",
                        "$STORAGE_ROOT/Pictures/WeChat",
                        "$STORAGE_ROOT/Pictures/Reddit",
                    ),
                destinationFolderPath = "$STORAGE_ROOT/Pictures/Photos",
                fileExtensions = listOf("jpg", "jpeg", "png", "gif", "webp"),
                isEnabled = true,
                sortOrder = 1,
                cardModeOverride = false,
                groupName = "Media",
                schedule = dailyAtEightPm,
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.COPY,
                scanSubdirectories = true,
                recreateDestinationSubfolders = true,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.IMAGE,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 3L,
                name = "Music",
                sourceFolderPaths =
                    listOf(
                        "$STORAGE_ROOT/Download",
                        "$STORAGE_ROOT/Music/Incoming",
                    ),
                destinationFolderPath = "$STORAGE_ROOT/Music",
                fileExtensions = listOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "opus"),
                isEnabled = true,
                sortOrder = 2,
                cardModeOverride = true,
                groupName = "Media",
                schedule = null,
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                scanSubdirectories = false,
                recreateDestinationSubfolders = false,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.MUSIC,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 4L,
                name = "Installables",
                sourceFolderPaths = listOf("$STORAGE_ROOT/Download"),
                destinationFolderPath = "",
                fileExtensions = listOf("apk", "apkm", "xapk", "zip"),
                isEnabled = true,
                sortOrder = 3,
                cardModeOverride = false,
                schedule =
                    RuleSchedule(
                        type = ScheduleType.DAILY,
                        hour = 22,
                        minute = 0,
                    ),
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.DELETE,
                scanSubdirectories = false,
                recreateDestinationSubfolders = false,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.INSTALLABLE,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 5L,
                name = "Documents",
                sourceFolderPaths = listOf("$STORAGE_ROOT/Download"),
                destinationFolderPath = "$STORAGE_ROOT/Documents",
                fileExtensions = listOf("pdf", "docx", "doc", "txt", "odt"),
                isEnabled = true,
                sortOrder = 4,
                cardModeOverride = false,
                schedule =
                    RuleSchedule(
                        type = ScheduleType.DAILY,
                        hour = 20,
                        minute = 0,
                    ),
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                scanSubdirectories = false,
                recreateDestinationSubfolders = false,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.DOCUMENT,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
        )
    }

    fun buildTabletRules(): List<Rule> {
        val createdTimestamp = System.currentTimeMillis() - 86_400_000L
        return listOf(
            Rule(
                id = 1L,
                name = "Images",
                sourceFolderPaths =
                    listOf(
                        "$STORAGE_ROOT/DCIM/TikTok",
                        "$STORAGE_ROOT/Download/Piko-Instagram",
                    ),
                destinationFolderPath = "$STORAGE_ROOT/Pictures/Socials",
                fileExtensions = listOf("jpg", "jpeg", "png", "gif", "heic", "webp"),
                isEnabled = true,
                sortOrder = 0,
                cardModeOverride = false,
                groupName = "Media",
                schedule =
                    RuleSchedule(
                        type = ScheduleType.DAILY,
                        hour = 21,
                        minute = 0,
                    ),
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                scanSubdirectories = true,
                recreateDestinationSubfolders = true,
                suppressMissingSourceFolderCardWarning = false,
                icon = RuleIcon.IMAGE,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 2L,
                name = "Videos",
                sourceFolderPaths =
                    listOf(
                        "$STORAGE_ROOT/Pictures/Videos",
                        "$STORAGE_ROOT/DCIM/TikTok",
                        "$STORAGE_ROOT/Movies",
                        "$STORAGE_ROOT/Movies/Captures",
                    ),
                destinationFolderPath = "$STORAGE_ROOT/Pictures/Socials",
                fileExtensions = listOf("mp4", "mov", "mkv", "avi", "webm"),
                isEnabled = true,
                sortOrder = 1,
                cardModeOverride = false,
                groupName = "Media",
                schedule =
                    RuleSchedule(
                        type = ScheduleType.DAILY,
                        hour = 21,
                        minute = 5,
                    ),
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.COPY,
                scanSubdirectories = true,
                recreateDestinationSubfolders = true,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.VIDEO,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 3L,
                name = "Music",
                sourceFolderPaths = listOf("$STORAGE_ROOT/Music/Incoming"),
                destinationFolderPath = "$STORAGE_ROOT/Music",
                fileExtensions = listOf("mp3", "flac", "wav"),
                isEnabled = true,
                sortOrder = 2,
                cardModeOverride = true,
                groupName = "Media",
                schedule = null,
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                scanSubdirectories = false,
                recreateDestinationSubfolders = false,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.MUSIC,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 4L,
                name = "Installables",
                sourceFolderPaths = listOf("$STORAGE_ROOT/Download"),
                destinationFolderPath = "",
                fileExtensions = listOf("apk", "apkm", "xapk", "zip"),
                isEnabled = true,
                sortOrder = 3,
                cardModeOverride = false,
                schedule = null,
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.DELETE,
                scanSubdirectories = false,
                recreateDestinationSubfolders = false,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.INSTALLABLE,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
            Rule(
                id = 5L,
                name = "Documents",
                sourceFolderPaths = listOf("$STORAGE_ROOT/Download"),
                destinationFolderPath = "$STORAGE_ROOT/Documents",
                fileExtensions = listOf("pdf", "docx", "doc", "txt", "odt"),
                isEnabled = true,
                sortOrder = 4,
                cardModeOverride = false,
                schedule =
                    RuleSchedule(
                        type = ScheduleType.DAILY,
                        hour = 20,
                        minute = 0,
                    ),
                conflictPolicy = ConflictPolicy.RENAME_SUFFIX,
                operationMode = OperationMode.MOVE,
                scanSubdirectories = false,
                recreateDestinationSubfolders = false,
                suppressMissingSourceFolderCardWarning = true,
                icon = RuleIcon.DOCUMENT,
                createdAt = createdTimestamp,
                updatedAt = createdTimestamp,
            ),
        )
    }

    fun buildPhoneDateGroupedHistoryEntries(
        videosRuleId: Long = 1L,
        imagesRuleId: Long = 2L,
    ): List<Pair<RunHistory, List<FileMoved>>> {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val yesterdayEightPm =
            today
                .minusDays(1)
                .atTime(LocalTime.of(20, 0))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        val twoDaysAgoLate =
            today
                .minusDays(2)
                .atTime(LocalTime.of(22, 52, 30))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        val twoDaysAgoLateEarlier = twoDaysAgoLate - 15_000L
        val twoDaysAgoEightPm =
            today
                .minusDays(2)
                .atTime(LocalTime.of(20, 0, 20))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        val twoDaysAgoEightPmEarlier = twoDaysAgoEightPm - 15_000L
        val threeDaysAgoEightPm =
            today
                .minusDays(3)
                .atTime(LocalTime.of(20, 0, 20))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        val threeDaysAgoEightPmEarlier = threeDaysAgoEightPm - 15_000L

        return listOf(
            RunHistory(
                ruleId = videosRuleId,
                ruleName = "Videos",
                triggeredBy = TriggerType.SCHEDULED,
                startedAt = yesterdayEightPm,
                completedAt = yesterdayEightPm + 1_200L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 1,
                totalFilesMoved = 1,
                operationMode = OperationMode.MOVE,
            ) to
                listOf(
                    FileMoved(
                        fileName = "clip-evening-walk.mp4",
                        sourceUri = "file://$STORAGE_ROOT/DCIM/TikTok/clip-evening-walk.mp4",
                        destinationUri = "file://$STORAGE_ROOT/Pictures/Photos/clip-evening-walk.mp4",
                        fileSizeBytes = 42_500_000L,
                        movedAt = yesterdayEightPm + 900L,
                        success = true,
                    ),
                ),
            RunHistory(
                ruleId = imagesRuleId,
                ruleName = "Images",
                triggeredBy = TriggerType.MANUAL,
                startedAt = twoDaysAgoLate,
                completedAt = twoDaysAgoLate + 400L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 0,
                totalFilesMoved = 0,
                operationMode = OperationMode.COPY,
            ) to emptyList(),
            RunHistory(
                ruleId = videosRuleId,
                ruleName = "Videos",
                triggeredBy = TriggerType.MANUAL,
                startedAt = twoDaysAgoLateEarlier,
                completedAt = twoDaysAgoLateEarlier + 450L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 0,
                totalFilesMoved = 0,
                operationMode = OperationMode.MOVE,
            ) to emptyList(),
            RunHistory(
                ruleId = imagesRuleId,
                ruleName = "Images",
                triggeredBy = TriggerType.SCHEDULED,
                startedAt = twoDaysAgoEightPm,
                completedAt = twoDaysAgoEightPm + 400L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 0,
                totalFilesMoved = 0,
                operationMode = OperationMode.COPY,
            ) to emptyList(),
            RunHistory(
                ruleId = videosRuleId,
                ruleName = "Videos",
                triggeredBy = TriggerType.SCHEDULED,
                startedAt = twoDaysAgoEightPmEarlier,
                completedAt = twoDaysAgoEightPmEarlier + 2_100L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 3,
                totalFilesMoved = 3,
                operationMode = OperationMode.MOVE,
            ) to
                (1..3).map { clipNumber ->
                    FileMoved(
                        fileName = "reel-0$clipNumber.mp4",
                        sourceUri = "file://$STORAGE_ROOT/Movies/reel-0$clipNumber.mp4",
                        destinationUri = "file://$STORAGE_ROOT/Pictures/Photos/reel-0$clipNumber.mp4",
                        fileSizeBytes = 28_000_000L,
                        movedAt = twoDaysAgoEightPmEarlier + clipNumber * 500L,
                        success = true,
                    )
                },
            RunHistory(
                ruleId = videosRuleId,
                ruleName = "Videos",
                triggeredBy = TriggerType.SCHEDULED,
                startedAt = threeDaysAgoEightPm,
                completedAt = threeDaysAgoEightPm + 2_000L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 3,
                totalFilesMoved = 3,
                operationMode = OperationMode.MOVE,
            ) to
                (1..3).map { clipNumber ->
                    FileMoved(
                        fileName = "highlight-0$clipNumber.mp4",
                        sourceUri = "file://$STORAGE_ROOT/Pictures/Videos/highlight-0$clipNumber.mp4",
                        destinationUri = "file://$STORAGE_ROOT/Pictures/Photos/highlight-0$clipNumber.mp4",
                        fileSizeBytes = 31_000_000L,
                        movedAt = threeDaysAgoEightPm + clipNumber * 500L,
                        success = true,
                    )
                },
            RunHistory(
                ruleId = imagesRuleId,
                ruleName = "Images",
                triggeredBy = TriggerType.SCHEDULED,
                startedAt = threeDaysAgoEightPmEarlier,
                completedAt = threeDaysAgoEightPmEarlier + 350L,
                status = RunStatus.SUCCESS,
                totalFilesFound = 0,
                totalFilesMoved = 0,
                operationMode = OperationMode.COPY,
            ) to emptyList(),
        )
    }
}
