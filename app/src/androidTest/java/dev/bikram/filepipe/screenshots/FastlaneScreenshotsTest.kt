package dev.bikram.filepipe.screenshots

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import android.view.inspector.WindowInspector
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import dagger.hilt.android.EntryPointAccessors
import dev.bikram.filepipe.MainActivity
import dev.bikram.filepipe.data.preferences.AppColorSource
import dev.bikram.filepipe.data.preferences.AppThemeMode
import dev.bikram.filepipe.data.preferences.PrimaryRuleAction
import dev.bikram.filepipe.devtools.DemoRuleSeed
import dev.bikram.filepipe.di.DevOptionsDependenciesEntryPoint
import dev.bikram.filepipe.domain.model.FileMoved
import dev.bikram.filepipe.domain.model.RunHistory
import dev.bikram.filepipe.ui.screens.settings.seedSettingsCollapsedSectionKeysForScreenshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import dev.bikram.filepipe.domain.model.Rule as DomainRule

/**
 * End-to-end Fastlane screenshot generator for FilePipe (8 phone + 4 tablet shots).
 *
 * Skipped during regular `connectedAndroidTest` runs unless `-e captureScreenshots true` is
 * passed via instrumentation arguments (see root `capture_screenshots.ps1`).
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FastlaneScreenshotsTest {
    @get:Rule(order = 0)
    val globalTimeout: Timeout = Timeout.seconds(45)

    @get:Rule(order = 1)
    val composeRule =
        createEmptyComposeRule(
            ComposeUiTestConfig(effectContext = UnconfinedTestDispatcher()),
        )

    private lateinit var targetContext: Context
    private lateinit var deps: DevOptionsDependenciesEntryPoint
    private var liquidGlassOverride: Boolean? = null

    @Before
    fun setUp() {
        val arguments = InstrumentationRegistry.getArguments()
        val shouldCapture = arguments.getString(ARG_CAPTURE_SCREENSHOTS) == "true"
        Assume.assumeTrue(
            "Skipping screenshot suite (pass -e $ARG_CAPTURE_SCREENSHOTS true to run)",
            shouldCapture,
        )
        liquidGlassOverride =
            when (arguments.getString(ARG_LIQUID_GLASS)?.lowercase()) {
                "true", "on" -> true
                "false", "off" -> false
                else -> null
            }
        targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        deps =
            EntryPointAccessors.fromApplication(
                targetContext.applicationContext,
                DevOptionsDependenciesEntryPoint::class.java,
            )
        ScreenshotDemoData.ensureDemoDirectoriesExist()
    }

    @Test
    fun seedDemoStateOnly() {
        seedState(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    colorSource = AppColorSource.CURATED_GROVE,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
            historyEntries = ScreenshotDemoData.buildPhoneDateGroupedHistoryEntries(),
        )
    }

    @Test
    fun phone1Rules() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    colorSource = AppColorSource.CURATED_GROVE,
                    primaryRuleAction = PrimaryRuleAction.RUN_NOW,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
        ) {
            waitForText("Videos")
            waitForText("Installables")
            captureDeviceScreenshot("1_rules.jpg")
        }
    }

    @Test
    fun phone2Multiselect() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.LIGHT,
                    colorSource = AppColorSource.CURATED_EMBER,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
        ) {
            waitForText("Videos")
            selectThreeRules("Videos", "Images", "Music")
            waitForContentDescription("Deselect all")
            waitForText("Group")
            captureDeviceScreenshot("2_multiselect.jpg")
        }
    }

    @Test
    fun phone3Templates() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    colorSource = AppColorSource.CUSTOM,
                    activeCustomSeedHex = "#A16207",
                    savedCustomSeedHexes = listOf("#A16207"),
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
        ) {
            waitForText("Videos")
            composeRule.onNodeWithContentDescription("Add rule").performClick()
            waitForText("Use template")
            composeRule.onNodeWithText("Use template").performClick()
            waitForText("Screenshots")
            waitForText("All Files")
            captureDeviceScreenshot("3_templates.jpg")
        }
    }

    @Test
    fun phone4Edit() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    colorSource = AppColorSource.CURATED_GROVE,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
        ) {
            waitForText("Videos")
            composeRule.onNodeWithContentDescription("Add rule").performClick()
            waitForText("Use template")
            composeRule.onNodeWithText("Use template").performClick()
            waitForText("jpg, jpeg, png, gif, heic, webp, bmp")
            composeRule.onNodeWithText("jpg, jpeg, png, gif, heic, webp, bmp").performClick()
            waitForText("Source folders")
            waitForText("Save")
            captureDeviceScreenshot("4_edit.jpg")
        }
    }

    @Test
    fun phone5Icons() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    colorSource = AppColorSource.CURATED_GROVE,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
        ) {
            waitForText("Videos")
            composeRule.onNodeWithContentDescription("Add rule").performClick()
            waitForText("Use template")
            composeRule.onNodeWithText("Use template").performClick()
            waitForText("jpg, jpeg, png, gif, heic, webp, bmp")
            composeRule.onNodeWithText("jpg, jpeg, png, gif, heic, webp, bmp").performClick()
            waitForText("Source folders")
            composeRule.onNodeWithContentDescription("Choose rule icon").performClick()
            waitForText("Preset icons")
            composeRule
                .onNode(hasParent(hasContentDescription("Custom emoji")), useUnmergedTree = true)
                .performTextInput("💡")
            captureDeviceScreenshot("5_icons.jpg")
        }
    }

    @Test
    fun phone6History() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    useBlackTheme = true,
                    colorSource = AppColorSource.CURATED_OCEAN,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
            historyEntries = ScreenshotDemoData.buildPhoneDateGroupedHistoryEntries(),
        ) {
            waitForText("Videos")
            composeRule.onNodeWithContentDescription("History").performClick()
            waitForText("Yesterday")
            captureDeviceScreenshot("6_history.jpg")
        }
    }

    @Test
    fun phone7History() {
        val (rules, historyEntries) =
            ScreenshotDemoData.buildMockMoveDetailData(includeTabletStatusVariety = false)
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.LIGHT,
                    colorSource = AppColorSource.DEFAULT,
                ),
            rules = rules,
            historyEntries = historyEntries,
        ) {
            waitForText("Mock move")
            composeRule.onNodeWithContentDescription("History").performClick()
            waitForText("10 files moved", substring = true)
            composeRule.onAllNodesWithText("Mock move").onFirst().performClick()
            waitForText("Run summary")
            waitForText("conference-recording-01.mp4")
            // Selective undo: "Undo?" opens the selection with every file ticked; clear it and
            // pick three, so the shot shows undo isn't all-or-nothing.
            composeRule.onNodeWithText("Undo?").performClick()
            waitForText("Deselect all")
            composeRule.onNodeWithText("Deselect all").performClick()
            listOf(
                "conference-recording-01.mp4",
                "family-photo-archive.jpg",
                "podcast-mixdown.mp3",
            ).forEach { fileName ->
                composeRule.onNodeWithText(fileName).performClick()
            }
            waitForText("Run Undo (3)")
            captureDeviceScreenshot("7_history.jpg")
        }
    }

    @Test
    fun phone8Settings() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.SYSTEM,
                    colorSource = AppColorSource.CURATED_OCEAN,
                ),
            rules = ScreenshotDemoData.buildPhoneRules(),
        ) {
            waitForText("Videos")
            composeRule.onNodeWithContentDescription("Settings").performClick()
            waitForText("Use pure black dark theme")
            expandCustomAccentPicker()
            waitForText("Select primary color")
            captureDeviceScreenshot("8_settings.jpg")
        }
    }

    @Test
    fun tablet1Rules() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.LIGHT,
                    colorSource = AppColorSource.CURATED_EMBER,
                    primaryRuleAction = PrimaryRuleAction.RUN_NOW,
                ),
            rules = ScreenshotDemoData.buildTabletRules(),
        ) {
            waitForText("Rule details")
            waitForText("Source folders")
            captureDeviceScreenshot("tablet_1_rules.jpg")
        }
    }

    @Test
    fun tablet2Multiselect() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.LIGHT,
                    colorSource = AppColorSource.CURATED_GROVE,
                ),
            rules = ScreenshotDemoData.buildTabletRules(),
        ) {
            waitForText("Rule details")
            selectThreeRules("Images", "Videos", "Music")
            waitForText("3 selected rules")
            captureDeviceScreenshot("tablet_2_multiselect.jpg")
        }
    }

    @Test
    fun tablet3History() {
        val (rules, historyEntries) =
            ScreenshotDemoData.buildMockMoveDetailData(includeTabletStatusVariety = true)
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.DARK,
                    useBlackTheme = true,
                    colorSource = AppColorSource.CURATED_HONEY,
                ),
            rules = rules,
            historyEntries = historyEntries,
        ) {
            waitForText("Mock move")
            composeRule.onAllNodesWithText("History").onFirst().performClick()
            waitForContentDescription("Group runs")
            composeRule.onNodeWithContentDescription("Group runs").performClick()
            waitForText("Group by status")
            composeRule.onNodeWithText("Group by status").performClick()
            waitForText("Run summary")
            waitForText("conference-recording-01.mp4")
            captureDeviceScreenshot("tablet_3_history.jpg")
        }
    }

    @Test
    fun tablet4Settings() {
        seedAndLaunch(
            themeConfig =
                DemoThemeConfig(
                    themeMode = AppThemeMode.SYSTEM,
                    colorSource = AppColorSource.MATERIAL_YOU,
                    savedCustomSeedHexes = listOf("#84CC16"),
                    developerOptionsEnabled = true,
                ),
            rules = ScreenshotDemoData.buildTabletRules(),
        ) {
            waitForText("Rule details")
            composeRule.onAllNodesWithText("Settings").onFirst().performClick()
            waitForText("Use pure black dark theme")
            expandCustomAccentPicker()
            waitForText("Select primary color")
            captureDeviceScreenshot("tablet_4_settings.jpg")
        }
    }

    private fun expandCustomAccentPicker() {
        // GroupedListItem wraps AppearanceAccentStudioControls in SegmentedListItem, which sets
        // mergeDescendants = true and absorbs both LazyRows in the merged semantics tree. Query the
        // unmerged tree and match the accent LazyRow directly by its "add_custom_seed" key.
        val accentRowMatcher =
            SemanticsMatcher("Horizontal LazyRow with add_custom_seed key") { semanticsNode ->
                val indexForKey =
                    semanticsNode.config.getOrElseNullable(SemanticsProperties.IndexForKey) { null }
                semanticsNode.config.contains(SemanticsActions.ScrollToIndex) &&
                    semanticsNode.config.contains(SemanticsProperties.HorizontalScrollAxisRange) &&
                    indexForKey != null &&
                    indexForKey("add_custom_seed") >= 0
            }
        composeRule
            .onAllNodes(accentRowMatcher, useUnmergedTree = true)
            .onFirst()
            .performScrollToKey("add_custom_seed")
        composeRule.waitForIdle()
        composeRule
            .onAllNodesWithContentDescription("Add custom accent color")
            .onFirst()
            .performClick()
    }

    private fun seedState(
        themeConfig: DemoThemeConfig,
        rules: List<DomainRule>,
        historyEntries: List<Pair<RunHistory, List<FileMoved>>> = emptyList(),
    ) {
        // Settings starts fully collapsed on a cold start (the state is no longer persisted); the store
        // screenshots show every section open, as before.
        seedSettingsCollapsedSectionKeysForScreenshots(emptySet())
        val resolvedThemeConfig =
            liquidGlassOverride?.let { enabled -> themeConfig.copy(liquidGlassEnabled = enabled) }
                ?: themeConfig
        runBlocking {
            ScreenshotDemoData.resetAndConfigureEnvironment(
                deps = deps,
                themeConfig = resolvedThemeConfig,
            )
            DemoRuleSeed.insertRulesAndHistory(
                appDatabase = deps.appDatabase(),
                ruleRepository = deps.ruleRepository(),
                runHistoryDao = deps.runHistoryDao(),
                fileMovedDao = deps.fileMovedDao(),
                rules = rules,
                historyEntries = historyEntries,
            )
        }
    }

    private fun seedAndLaunch(
        themeConfig: DemoThemeConfig,
        rules: List<DomainRule>,
        historyEntries: List<Pair<RunHistory, List<FileMoved>>> = emptyList(),
        block: () -> Unit,
    ) {
        finishAllActivities()
        seedState(
            themeConfig = themeConfig,
            rules = rules,
            historyEntries = historyEntries,
        )
        val launchIntent =
            Intent(targetContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        targetContext.startActivity(launchIntent)
        try {
            block()
        } finally {
            finishAllActivities()
        }
    }

    private fun finishAllActivities() {
        val stages =
            listOf(
                Stage.PRE_ON_CREATE,
                Stage.CREATED,
                Stage.STARTED,
                Stage.RESUMED,
                Stage.PAUSED,
                Stage.STOPPED,
            )
        val activitiesToFinish = mutableListOf<Activity>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            stages.forEach { stage ->
                activitiesToFinish.addAll(monitor.getActivitiesInStage(stage))
            }
            activitiesToFinish.distinct().forEach { activity ->
                if (!activity.isFinishing && !activity.isDestroyed) {
                    activity.finish()
                }
            }
        }
        SystemClock.sleep(250L)
    }

    private fun selectThreeRules(
        firstRuleName: String,
        secondRuleName: String,
        thirdRuleName: String,
    ) {
        val firstLongClickMatcher =
            SemanticsMatcher("onLongClick label == Select $firstRuleName") { semanticsNode ->
                semanticsNode.config
                    .getOrElseNullable(SemanticsActions.OnLongClick) { null }
                    ?.label == "Select $firstRuleName"
            }
        composeRule
            .onAllNodes(firstLongClickMatcher, useUnmergedTree = true)
            .onFirst()
            .performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.waitForIdle()

        listOf(secondRuleName, thirdRuleName).forEach { nextRuleName ->
            val selectClickMatcher =
                SemanticsMatcher("onClick label == Select $nextRuleName") { semanticsNode ->
                    semanticsNode.config
                        .getOrElseNullable(SemanticsActions.OnClick) { null }
                        ?.label == "Select $nextRuleName"
                }
            composeRule
                .onAllNodes(selectClickMatcher, useUnmergedTree = true)
                .onFirst()
                .performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitForIdle()
        }
    }

    private fun waitForText(
        text: String,
        substring: Boolean = false,
        timeoutMillis: Long = 15_000L,
    ) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule
                .onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes(atLeastOneRootRequired = false)
                .isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun waitForContentDescription(
        description: String,
        timeoutMillis: Long = 15_000L,
    ) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule
                .onAllNodesWithContentDescription(description)
                .fetchSemanticsNodes(atLeastOneRootRequired = false)
                .isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun hideSoftKeyboardIfVisible() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val resumedActivities =
                ActivityLifecycleMonitorRegistry
                    .getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
            val inputMethodManager =
                targetContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            resumedActivities.forEach { activity ->
                activity.currentFocus?.clearFocus()
            }
            // Bottom sheets and dialogs are separate windows (e.g. the rule-icon sheet's emoji
            // field in 5_icons), so hide the IME from every window, not just the activity's.
            val windowRootViews =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WindowInspector.getGlobalWindowViews()
                } else {
                    resumedActivities.map { activity -> activity.window.decorView }
                }
            windowRootViews.forEach { rootView ->
                inputMethodManager?.hideSoftInputFromWindow(rootView.windowToken, 0)
            }
        }
    }

    private fun captureDeviceScreenshot(fileName: String) {
        composeRule.waitForIdle()
        hideSoftKeyboardIfVisible()
        SystemClock.sleep(SETTLE_DELAY_MILLIS)
        composeRule.waitForIdle()

        val outputDirectory =
            targetContext.getExternalFilesDir(SCREENSHOT_SUBDIR)
                ?: File(targetContext.filesDir, SCREENSHOT_SUBDIR)
        if (!outputDirectory.exists()) {
            outputDirectory.mkdirs()
        }
        val outputFile = File(outputDirectory, fileName)
        val bitmap: Bitmap =
            checkNotNull(
                InstrumentationRegistry
                    .getInstrumentation()
                    .uiAutomation
                    .takeScreenshot(),
            ) {
                "UiAutomation.takeScreenshot() returned null for $fileName"
            }
        try {
            FileOutputStream(outputFile).use { outputStream ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)) {
                    "Failed to encode JPEG screenshot to ${outputFile.absolutePath}"
                }
                outputStream.flush()
            }
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        const val ARG_CAPTURE_SCREENSHOTS = "captureScreenshots"
        const val ARG_LIQUID_GLASS = "liquidGlass"
        private const val SCREENSHOT_SUBDIR = "screenshots"
        private const val JPEG_QUALITY = 94
        private const val SETTLE_DELAY_MILLIS = 750L
    }
}
