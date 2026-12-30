package dev.bikram.filepipe.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol
import dev.bikram.filepipe.ui.components.FilePipeCircleBadge
import dev.bikram.filepipe.ui.components.FilePipeDropdownMenuPopup
import dev.bikram.filepipe.ui.components.FilePipeExpandableSectionHeader
import dev.bikram.filepipe.ui.components.FilePipeFilledTonalButton
import dev.bikram.filepipe.ui.components.FilePipeSwitch
import dev.bikram.filepipe.ui.components.containers.GroupPosition
import dev.bikram.filepipe.ui.components.containers.GroupedListItem
import dev.bikram.filepipe.ui.components.rememberCollapsedSectionContainerColor
import dev.bikram.filepipe.ui.feedback.appClickable
import dev.bikram.filepipe.ui.navigation.DEV_OPTIONS_SHARED_BOUNDS_KEY
import dev.bikram.filepipe.ui.navigation.LocalNavAnimatedVisibilityScope
import dev.bikram.filepipe.ui.navigation.LocalSharedTransitionScope
import dev.bikram.filepipe.ui.theme.reducedMotionAwareSpec

/*
 * The size every settings card row shares, taken from Remember's Security section (App lock, Biometric unlock): 16 dp at
 * the sides, 10 dp above and below, around a title with one line of subtitle (24 + 2 + 16 = 42 dp), so 62 dp in all. A
 * row with less (a single line of text, a plain title) is held to that height so no row in a stack looks thinner than
 * its neighbours; a row with more (a second subtitle line, a wrapped value) just grows. Nothing inside a row may make
 * it taller than that: a control keeps its own size instead of growing to its 48 dp touch target (see
 * [SettingsRowSwitch], [SettingsRowTonalButton], [SettingsRowDropdownButton]), and an inline icon is no taller than its title's line (see
 * [settingsInlineIconButtonSize]). The whole row is the tap target anyway.
 * PARITY: Remember's SettingsSectionChrome.kt has the same helpers.
 */
internal val SettingsRowHorizontalPadding = 16.dp
internal val SettingsRowVerticalPadding = 10.dp
internal val SettingsRowMinContentHeight = 42.dp

internal fun Modifier.settingsRowPadding(): Modifier =
    padding(horizontal = SettingsRowHorizontalPadding, vertical = SettingsRowVerticalPadding)
        .heightIn(min = SettingsRowMinContentHeight)

/** A switch in a settings row: Material grows it to a 48 dp touch target, which would make the row taller than the standard. */
@Composable
internal fun SettingsRowSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilePipeSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }
}

/** A subtle tonal pill button in a settings row, at its own height rather than a 48 dp touch target's. */
@Composable
internal fun SettingsRowTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilePipeFilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            contentPadding = contentPadding,
            content = content,
        )
    }
}

/**
 * A tonal dropdown trigger pill in a settings row with an animated trailing chevron and attached
 * [DropdownMenuPopup].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsRowDropdownButton(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    menuContent: @Composable ColumnScope.() -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.fastSpatialSpec()),
        label = "settingsRowDropdownChevron",
    )
    Box(modifier = modifier) {
        SettingsRowTonalButton(
            onClick = { onExpandedChange(true) },
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        ) {
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(4.dp))
            FilePipeMaterialRoundedSymbol(
                name = "expand_more",
                size = 18.dp,
                weight = FontWeight.Medium,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
            )
        }
        FilePipeDropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            content = menuContent,
        )
    }
}

/**
 * The size of a button that sits inline with a row's title (the (i) beside a heading): exactly the title's line height,
 * so the button can't make the line taller than a plain title's. It follows the font scale like the text does.
 */
@Composable
internal fun settingsInlineIconButtonSize(): Dp {
    val lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
    return if (lineHeight.isSpecified) with(LocalDensity.current) { lineHeight.toDp() } else 24.dp
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun SettingsExpandableSection(
    sectionKey: String,
    iconName: String,
    title: String,
    collapsedSectionKeys: Set<String>,
    onCollapsedSectionKeysChange: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    forceExpanded: Boolean = false,
    highlightedSectionKey: String? = null,
    content: @Composable () -> Unit,
) {
    val collapsed = !forceExpanded && sectionKey in collapsedSectionKeys
    // Pulses while a Help deep link points at this section; see SettingsScreen.
    val highlighted = sectionKey == highlightedSectionKey
    val highlightAlpha = rememberSectionHighlightPulseAlpha(highlighted)
    val spatialSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.slowSpatialSpec<IntSize>())
    val fadeInSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultEffectsSpec<Float>())
    val fadeOutSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.fastEffectsSpec<Float>())
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .pulsingSectionHighlightOutline(
                    active = highlighted,
                    outlineColor = MaterialTheme.colorScheme.primary.copy(alpha = highlightAlpha),
                ),
    ) {
        if (showHeader) {
            FilePipeExpandableSectionHeader(
                iconName = iconName,
                title = title,
                collapsed = collapsed,
                onToggle = {
                    onCollapsedSectionKeysChange(
                        if (collapsed) {
                            collapsedSectionKeys - sectionKey
                        } else {
                            collapsedSectionKeys + sectionKey
                        },
                    )
                },
            )
            AnimatedVisibility(
                visible = !collapsed,
                enter =
                    expandVertically(
                        animationSpec = spatialSpec,
                        expandFrom = Alignment.Top,
                    ) + fadeIn(fadeInSpec),
                exit =
                    shrinkVertically(
                        animationSpec = spatialSpec,
                        shrinkTowards = Alignment.Top,
                    ) + fadeOut(fadeOutSpec),
            ) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    content()
                }
            }
        } else {
            Column {
                content()
            }
        }
    }
}

@Composable
@OptIn(ExperimentalSharedTransitionApi::class)
internal fun SettingsStandaloneNavigationRow(
    iconName: String,
    title: String,
    onClick: () -> Unit,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedVisibilityScope = LocalNavAnimatedVisibilityScope.current
    val sharedBoundsModifier =
        if (sharedTransitionScope != null && animatedVisibilityScope != null) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(DEV_OPTIONS_SHARED_BOUNDS_KEY),
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
        } else {
            Modifier
        }
    val rowBackgroundColor = rememberCollapsedSectionContainerColor()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(sharedBoundsModifier)
                .clip(RoundedCornerShape(28.dp))
                .background(rowBackgroundColor)
                .appClickable(
                    onClick = onClick,
                    indication = null,
                ).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilePipeCircleBadge(
            size = 36.dp,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
            glassTintBaseColor = MaterialTheme.colorScheme.primaryContainer,
        ) {
            FilePipeMaterialRoundedSymbol(
                name = iconName,
                contentDescription = null,
                size = 21.dp,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SettingsArrowOutwardBadge()
    }
}

/** Trailing badge for settings rows that leave the settings list (Developer options, ObtainX). */
@Composable
internal fun SettingsArrowOutwardBadge(modifier: Modifier = Modifier) {
    FilePipeCircleBadge(
        size = 32.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier,
    ) {
        FilePipeMaterialRoundedSymbol(
            name = "arrow_outward",
            contentDescription = null,
            size = 20.dp,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SettingsSectionHeader(
    iconName: String,
    title: String,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = if (trailingContent != null) Modifier.fillMaxWidth() else Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilePipeMaterialRoundedSymbol(
            name = iconName,
            contentDescription = null,
            size = 18.dp,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        if (trailingContent != null) {
            Spacer(Modifier.weight(1f))
            trailingContent()
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    position: GroupPosition,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    iconName: String? = null,
    switchEnabled: Boolean = true,
    onDisabledInteraction: (() -> Unit)? = null,
) {
    GroupedListItem(
        position = position,
        onClick = {
            if (!switchEnabled) {
                onDisabledInteraction?.invoke()
            } else {
                onCheckedChange(!checked)
            }
        },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .settingsRowPadding(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconName != null) {
                FilePipeMaterialRoundedSymbol(
                    name = iconName,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(16.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            val switchInteractive = switchEnabled || onDisabledInteraction != null
            SettingsRowSwitch(
                checked = checked,
                onCheckedChange = { enabled ->
                    when {
                        switchEnabled -> {
                            onCheckedChange(enabled)
                        }

                        onDisabledInteraction != null && enabled -> {
                            onDisabledInteraction.invoke()
                        }

                        else -> { }
                    }
                },
                enabled = switchInteractive,
            )
        }
    }
}
