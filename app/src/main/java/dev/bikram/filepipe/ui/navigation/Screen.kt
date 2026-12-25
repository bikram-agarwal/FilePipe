package dev.bikram.filepipe.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Screen : NavKey {
    @Serializable
    data object Rules : Screen

    @Serializable
    data object History : Screen

    @Serializable
    data object Settings : Screen

    @Serializable
    data object DevOptions : Screen

    @Serializable
    data class Faq(
        val focusSection: String = "",
    ) : Screen {
        companion object {
            const val FOCUS_STORAGE_ACCESS = "storage"
            const val FOCUS_REGEX = "regex"
            const val FOCUS_PATTERNS = "patterns"
        }
    }

    @Serializable
    data class RuleDetail(
        val ruleId: Long = NEW_RULE_ID,
        val templateIndex: Int = -1,
        val skipTemplatePicker: Boolean = false,
    ) : Screen {
        companion object {
            const val NEW_RULE_ID = -1L
        }
    }

    @Serializable
    data class HistoryDetail(
        val historyId: Long,
    ) : Screen

    @Serializable
    data class HistoryForRule(
        val ruleId: Long,
    ) : Screen

    @Serializable
    data object OnboardingTitle : Screen

    @Serializable
    data object OnboardingPermissions : Screen

    @Serializable
    data object OnboardingRuleWizard : Screen
}
