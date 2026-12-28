@file:Suppress("ConfigurationScreenWidthHeight")

package dev.bikram.filepipe.ui.components

import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.ScrollFieldState
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimeInputDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VibrantTimePickerDialog
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.bikram.filepipe.R
import dev.bikram.filepipe.data.preferences.TimePickerInputMode
import dev.bikram.filepipe.data.preferences.UserPreferencesRepository
import dev.bikram.filepipe.domain.formatTimeOfDay
import dev.bikram.filepipe.domain.model.RuleSchedule
import dev.bikram.filepipe.domain.model.ScheduleType
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol
import dev.bikram.filepipe.ui.common.rememberHoistedStringTextFieldState
import dev.bikram.filepipe.ui.feedback.LocalHapticEnabled
import dev.bikram.filepipe.ui.theme.LocalLiquidGlass
import dev.bikram.filepipe.ui.theme.LocalLiquidGlassWindowBackdrop
import dev.bikram.filepipe.ui.theme.compactControlShape
import dev.bikram.filepipe.ui.theme.filePipeCrossWindowLiquidGlass
import dev.bikram.filepipe.ui.theme.liquidGlassSheetTint
import dev.bikram.filepipe.ui.theme.liquidGlassWindowContainerColor
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.text.DateFormatSymbols
import java.util.Calendar
import kotlin.math.abs

private const val SCROLL_TIME_MINUTE_MAX_FLING_ITEMS = 30
private val SCROLL_FIELD_WIDTH = 96.dp
private val PERIOD_TOGGLE_WIDTH = 56.dp
private val SCROLL_MINUTE_DRAG_PER_STEP = 12.dp
private val SCROLL_HOUR_12_DRAG_PER_STEP = 26.dp
private val SCROLL_HOUR_24_DRAG_PER_STEP = 16.dp

private var cachedTimePickerMode: TimePickerInputMode? = null

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDialog(
    initialSchedule: RuleSchedule?,
    onDismiss: () -> Unit,
    onSave: (RuleSchedule?) -> Unit,
) {
    var scheduleType by remember { mutableStateOf(initialSchedule?.type ?: ScheduleType.DAILY) }
    var hour by remember { mutableIntStateOf(initialSchedule?.hour ?: 9) }
    var minute by remember { mutableIntStateOf(initialSchedule?.minute ?: 0) }

    // selectedDays bitmask initialized from model helper
    var selectedDays by remember {
        mutableStateOf(
            RuleSchedule.bitmaskToDaysOfWeek(initialSchedule?.dayOfWeek).toSet(),
        )
    }

    var repeatInterval by remember {
        mutableStateOf(
            (initialSchedule?.repeatInterval ?: RuleSchedule.DEFAULT_REPEAT_INTERVAL).coerceIn(
                RuleSchedule.DEFAULT_REPEAT_INTERVAL,
                RuleSchedule.maxRepeatIntervalFor(scheduleType),
            ),
        )
    }
    var editingIntervalText by remember { mutableStateOf(false) }
    var intervalDraftText by remember { mutableStateOf(repeatInterval.toString()) }

    fun commitIntervalDraft() {
        val maxInterval = RuleSchedule.maxRepeatIntervalFor(scheduleType)
        intervalDraftText.toIntOrNull()?.let { parsed ->
            repeatInterval = parsed.coerceIn(RuleSchedule.DEFAULT_REPEAT_INTERVAL, maxInterval)
        }
        intervalDraftText = repeatInterval.toString()
        editingIntervalText = false
    }

    var typeExpanded by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp

    if (showTimePicker) {
        ScheduleTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { pickedHour, pickedMinute ->
                hour = pickedHour
                minute = pickedMinute
                showTimePicker = false
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = rememberDialogProperties(usePlatformDefaultWidth = false),
    ) {
        val liquidGlass = LocalLiquidGlass.current
        val windowBackdrop = LocalLiquidGlassWindowBackdrop.current
        val useRealLiquidGlass = liquidGlass && windowBackdrop != null
        val dialogShape = MaterialTheme.shapes.extraLarge
        val baseContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        Surface(
            shape = dialogShape,
            color =
                when {
                    useRealLiquidGlass -> Color.Transparent
                    liquidGlass -> liquidGlassWindowContainerColor(baseContainerColor)
                    else -> baseContainerColor
                },
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = if (liquidGlass) 0.dp else 6.dp,
            modifier =
                Modifier
                    .padding(16.dp)
                    .widthIn(max = 400.dp)
                    .heightIn(max = screenHeight - 32.dp)
                    .then(
                        if (useRealLiquidGlass) {
                            Modifier.filePipeCrossWindowLiquidGlass(
                                shape = dialogShape,
                                tintColor = liquidGlassSheetTint(baseContainerColor),
                                blurRadius = 16.dp,
                                refractionHeight = 16.dp,
                                refractionAmount = 26.dp,
                                windowBackdrop = windowBackdrop,
                            )
                        } else {
                            Modifier
                        },
                    ),
        ) {
            Column(
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.schedule_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                val useVerticalLayout = fontScale > 1.15f

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val inputContent = @Composable { modifier1: Modifier, modifier2: Modifier ->
                        val maxInterval = RuleSchedule.maxRepeatIntervalFor(scheduleType)
                        val wheelView = LocalView.current
                        val wheelHapticEnabled by rememberUpdatedState(LocalHapticEnabled.current)
                        val wheelTickHaptic = {
                            if (wheelHapticEnabled) {
                                wheelView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                        val intervalLabel = stringResource(R.string.schedule_every)
                        val intervalScrollColors =
                            ScrollFieldDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        if (editingIntervalText) {
                            val intervalFocusRequester = remember { FocusRequester() }
                            var hasGainedFocus by remember { mutableStateOf(false) }
                            val intervalTextFieldState =
                                rememberTextFieldState(initialText = intervalDraftText)
                            LaunchedEffect(intervalTextFieldState) {
                                snapshotFlow { intervalTextFieldState.text.toString() }
                                    .collect { updated -> intervalDraftText = updated }
                            }
                            LaunchedEffect(Unit) {
                                intervalFocusRequester.requestFocus()
                            }
                            OutlinedTextField(
                                state = intervalTextFieldState,
                                inputTransformation =
                                    InputTransformation {
                                        val originalText = asCharSequence().toString()
                                        val digitsOnly = originalText.filter { character -> character.isDigit() }.take(3)
                                        if (digitsOnly != originalText) {
                                            replace(0, length, digitsOnly)
                                        }
                                    },
                                label = { Text(intervalLabel) },
                                textStyle =
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                    ),
                                lineLimits = TextFieldLineLimits.SingleLine,
                                keyboardOptions =
                                    KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    ),
                                onKeyboardAction = { commitIntervalDraft() },
                                modifier =
                                    modifier1
                                        .focusRequester(intervalFocusRequester)
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                hasGainedFocus = true
                                            } else if (hasGainedFocus) {
                                                commitIntervalDraft()
                                            }
                                        },
                            )
                        } else {
                            Column(
                                modifier = modifier1,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = intervalLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                key(scheduleType) {
                                    val intervalScrollState =
                                        rememberScrollFieldState(
                                            itemCount = maxInterval,
                                            index = (repeatInterval - 1).coerceIn(0, maxInterval - 1),
                                        )
                                    LaunchedEffect(intervalScrollState) {
                                        snapshotFlow { intervalScrollState.selectedOption }
                                            .drop(1)
                                            .collect { selectedOption ->
                                                repeatInterval = (selectedOption + 1).coerceIn(1, maxInterval)
                                            }
                                    }
                                    ScrollField(
                                        state = intervalScrollState,
                                        contentDescription = intervalLabel,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .height(56.dp)
                                                .fastVerticalWheelDrag(
                                                    scrollState = intervalScrollState,
                                                    dragDpPerStep = 14.dp,
                                                    onStepChanged = wheelTickHaptic,
                                                    onTap = {
                                                        intervalDraftText = repeatInterval.toString()
                                                        editingIntervalText = true
                                                    },
                                                ),
                                        colors = intervalScrollColors,
                                        flingBehavior =
                                            ScrollFieldDefaults.flingBehavior(
                                                state = intervalScrollState,
                                                maxFlingItems = maxInterval.coerceAtMost(24),
                                            ),
                                        fieldAccessibilityDescription = { optionIndex -> (optionIndex + 1).toString() },
                                    ) { optionIndex, selected, _ ->
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = (optionIndex + 1).toString(),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color =
                                                    if (selected) {
                                                        intervalScrollColors.selectedContentColor
                                                    } else {
                                                        intervalScrollColors.contentColor
                                                    },
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = typeExpanded,
                            onExpandedChange = { typeExpanded = it },
                            modifier = modifier2,
                        ) {
                            val selectedLabel =
                                stringResource(
                                    when (scheduleType) {
                                        ScheduleType.EVERY_N_HOURS -> R.string.schedule_unit_hours
                                        ScheduleType.DAILY -> R.string.schedule_unit_days
                                        ScheduleType.WEEKLY -> R.string.schedule_unit_weeks
                                    },
                                )
                            val selectedLabelFieldState =
                                rememberHoistedStringTextFieldState(
                                    text = selectedLabel,
                                    onTextChange = {},
                                )
                            OutlinedTextField(
                                state = selectedLabelFieldState,
                                readOnly = true,
                                label = { Text(stringResource(R.string.schedule_frequency)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                                modifier =
                                    Modifier
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                        .fillMaxWidth(),
                            )
                            DropdownMenuPopup(
                                expanded = typeExpanded,
                                onDismissRequest = { typeExpanded = false },
                                modifier = Modifier.exposedDropdownSize(),
                            ) {
                                val scheduleOptions =
                                    listOf(
                                        ScheduleType.EVERY_N_HOURS to R.string.schedule_unit_hours,
                                        ScheduleType.DAILY to R.string.schedule_unit_days,
                                        ScheduleType.WEEKLY to R.string.schedule_unit_weeks,
                                    )
                                val itemColors =
                                    MenuDefaults.selectableItemColors(
                                        containerColor = Color.Transparent,
                                        disabledContainerColor = Color.Transparent,
                                    )
                                FilePipeDropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1)) {
                                    scheduleOptions.forEachIndexed { index, (optionType, optionLabelRes) ->
                                        SelectableDropdownMenuItem(
                                            selected = scheduleType == optionType,
                                            onClick = {
                                                scheduleType = optionType
                                                repeatInterval =
                                                    repeatInterval.coerceIn(
                                                        RuleSchedule.DEFAULT_REPEAT_INTERVAL,
                                                        RuleSchedule.maxRepeatIntervalFor(optionType),
                                                    )
                                                typeExpanded = false
                                            },
                                            text = {
                                                Text(
                                                    text = stringResource(optionLabelRes),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            },
                                            shapes = filePipeDropdownMenuItemShapes(index = index, count = scheduleOptions.size),
                                            colors = itemColors,
                                            leadingIcon = { Spacer(Modifier.size(20.dp)) },
                                            selectedLeadingIcon = {
                                                FilePipeMaterialRoundedSymbol(
                                                    name = "check",
                                                    size = 20.dp,
                                                    weight = FontWeight.Medium,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (useVerticalLayout) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            inputContent(Modifier.fillMaxWidth(), Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            inputContent(Modifier.weight(0.75f), Modifier.weight(1.25f))
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.schedule_start_time),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        val dialogContext = androidx.compose.ui.platform.LocalContext.current
                        val timeStr = formatTimeOfDay(dialogContext, hour, minute)
                        FilePipeOutlinedButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = compactControlShape,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilePipeMaterialRoundedSymbol(
                                    name = "schedule",
                                    contentDescription = null,
                                    size = 18.dp,
                                )
                                Text(text = timeStr)
                            }
                        }
                    }

                    if (scheduleType == ScheduleType.WEEKLY) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.schedule_day),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            val weekdays =
                                listOf(
                                    Calendar.SUNDAY to stringResource(R.string.day_sun).first().toString(),
                                    Calendar.MONDAY to stringResource(R.string.day_mon).first().toString(),
                                    Calendar.TUESDAY to stringResource(R.string.day_tue).first().toString(),
                                    Calendar.WEDNESDAY to stringResource(R.string.day_wed).first().toString(),
                                    Calendar.THURSDAY to stringResource(R.string.day_thu).first().toString(),
                                    Calendar.FRIDAY to stringResource(R.string.day_fri).first().toString(),
                                    Calendar.SATURDAY to stringResource(R.string.day_sat).first().toString(),
                                )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                weekdays.forEach { (calDay, shortLabel) ->
                                    val isSelected = selectedDays.contains(calDay)
                                    val dayBoxModifier =
                                        Modifier
                                            .size(36.dp)
                                            .background(
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                                shape = CircleShape,
                                            ).clip(CircleShape)
                                            .clickable {
                                                selectedDays =
                                                    if (isSelected) {
                                                        selectedDays - calDay
                                                    } else {
                                                        selectedDays + calDay
                                                    }
                                            }
                                    Box(
                                        modifier = dayBoxModifier,
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = shortLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                val buttonModifier = Modifier.fillMaxWidth()
                val onSaveClick = {
                    if (editingIntervalText) {
                        commitIntervalDraft()
                    }
                    val validDays = scheduleType != ScheduleType.WEEKLY || selectedDays.isNotEmpty()
                    if (validDays) {
                        onSave(
                            RuleSchedule(
                                type = scheduleType,
                                dayOfWeek =
                                    if (scheduleType == ScheduleType.WEEKLY) {
                                        RuleSchedule.daysOfWeekToBitmask(selectedDays.toList())
                                    } else {
                                        null
                                    },
                                hour = hour,
                                minute = minute,
                                repeatInterval = repeatInterval,
                            ),
                        )
                    }
                }

                if (useVerticalLayout || initialSchedule != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        FilePipeButton(
                            onClick = onSaveClick,
                            modifier = buttonModifier,
                            shape = compactControlShape,
                        ) {
                            Text(stringResource(R.string.save))
                        }
                        FilePipeOutlinedButton(
                            onClick = onDismiss,
                            modifier = buttonModifier,
                            shape = compactControlShape,
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        if (initialSchedule != null) {
                            FilePipeTextButton(
                                onClick = {
                                    onSave(null)
                                },
                                modifier = buttonModifier,
                            ) {
                                Text(
                                    text = stringResource(R.string.schedule_remove_short),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilePipeOutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = compactControlShape,
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        FilePipeButton(
                            onClick = onSaveClick,
                            modifier = Modifier.weight(1f),
                            shape = compactControlShape,
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScheduleTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    // Capture the app-capped density BEFORE opening the Dialog. A Dialog opens its own window
    // that resets LocalDensity to the raw OS density/fontScale, so reading it inside would
    // bypass the app-wide font cap and size the picker off the uncapped OS font. Kept in parity
    // with Remember's ReminderTimePickerDialog.
    val baseDensity = LocalDensity.current
    val pickerContext = LocalContext.current
    val appContext = pickerContext.applicationContext
    val userPrefsRepo = remember(appContext) { UserPreferencesRepository(appContext) }
    val scope = rememberCoroutineScope()
    var displayMode by remember {
        mutableStateOf(cachedTimePickerMode ?: TimePickerInputMode.DIAL)
    }
    LaunchedEffect(userPrefsRepo) {
        val persisted = userPrefsRepo.getPreferencesSnapshot().timePickerMode
        cachedTimePickerMode = persisted
        displayMode = persisted
    }
    val liquidGlass = LocalLiquidGlass.current
    val windowBackdrop = LocalLiquidGlassWindowBackdrop.current
    val useRealLiquidGlass = liquidGlass && windowBackdrop != null
    val timePickerShape = MaterialTheme.shapes.extraLarge
    val baseTimeContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val timeDialogGlassModifier =
        if (useRealLiquidGlass) {
            Modifier.filePipeCrossWindowLiquidGlass(
                shape = timePickerShape,
                tintColor = liquidGlassSheetTint(baseTimeContainerColor),
                blurRadius = 16.dp,
                refractionHeight = 16.dp,
                refractionAmount = 26.dp,
                windowBackdrop = windowBackdrop,
            )
        } else {
            Modifier
        }
    key(initialHour, initialMinute) {
        val timePickerState =
            rememberTimePickerState(
                initialHour = initialHour,
                initialMinute = initialMinute,
                is24Hour = DateFormat.is24HourFormat(pickerContext),
            )
        VibrantTimePickerDialog(
            onDismissRequest = onDismiss,
            modifier = timeDialogGlassModifier,
            shape = timePickerShape,
            containerColor =
                when {
                    useRealLiquidGlass -> Color.Transparent
                    liquidGlass -> liquidGlassWindowContainerColor(baseTimeContainerColor)
                    else -> baseTimeContainerColor
                },
            properties = rememberDialogProperties(usePlatformDefaultWidth = false),
            confirmButton = {
                CompositionLocalProvider(LocalDensity provides baseDensity) {
                    FilePipeButton(
                        onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            },
            dismissButton = {
                CompositionLocalProvider(LocalDensity provides baseDensity) {
                    FilePipeTextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
            modeToggleButton = {
                CompositionLocalProvider(
                    LocalDensity provides baseDensity,
                    androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    val nextMode =
                        when (displayMode) {
                            TimePickerInputMode.DIAL -> TimePickerInputMode.SCROLL
                            TimePickerInputMode.SCROLL -> TimePickerInputMode.KEYBOARD
                            TimePickerInputMode.KEYBOARD -> TimePickerInputMode.DIAL
                        }
                    val nextModeLabel =
                        stringResource(
                            when (nextMode) {
                                TimePickerInputMode.SCROLL -> R.string.schedule_time_switch_to_scroll
                                TimePickerInputMode.KEYBOARD -> R.string.schedule_time_switch_to_keyboard
                                TimePickerInputMode.DIAL -> R.string.schedule_time_switch_to_dial
                            },
                        )
                    val nextModeIcon =
                        when (nextMode) {
                            TimePickerInputMode.SCROLL -> "unfold_more"
                            TimePickerInputMode.KEYBOARD -> "keyboard"
                            TimePickerInputMode.DIAL -> "schedule"
                        }
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { CenteredTooltipText(text = nextModeLabel) } },
                        state = rememberTooltipState(),
                    ) {
                        FilePipeIconButton(
                            onClick = {
                                displayMode = nextMode
                                cachedTimePickerMode = nextMode
                                scope.launch { userPrefsRepo.setTimePickerMode(nextMode) }
                            },
                        ) {
                            FilePipeMaterialRoundedSymbol(
                                name = nextModeIcon,
                                contentDescription = nextModeLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                weight = FontWeight.Medium,
                            )
                        }
                    }
                }
            },
        ) {
            CompositionLocalProvider(
                LocalDensity provides baseDensity,
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            ) {
                val pickerShapes = TimePickerDefaults.shapes()
                val dialColors = TimePickerDefaults.vibrantColors()
                val inputColors = TimeInputDefaults.vibrantColors()
                // Swap directly without AnimatedContent: crossfading while the Dialog window
                // resizes between Dial (~500dp) and Scroll/Type (~220dp) causes WindowManager
                // surface reallocations every frame and visible stutter.
                val scrollContentModifier =
                    if (displayMode == TimePickerInputMode.SCROLL) {
                        Modifier
                    } else {
                        Modifier.verticalScroll(rememberScrollState())
                    }
                Box(
                    modifier = scrollContentModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    when (displayMode) {
                        TimePickerInputMode.DIAL -> {
                            TimePicker(
                                state = timePickerState,
                                shapes = pickerShapes,
                                colors = dialColors,
                            )
                        }

                        TimePickerInputMode.SCROLL -> {
                            FastScrollTimePicker(
                                state = timePickerState,
                                colors = dialColors,
                            )
                        }

                        TimePickerInputMode.KEYBOARD -> {
                            TimeInput(
                                state = timePickerState,
                                shapes = pickerShapes,
                                colors = inputColors,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Scales tap-and-drag distance on a [ScrollField] so dragging across half the screen covers far
 * more values than the default 52 dp per item (e.g. ~30 minutes in one controlled drag), while
 * leaving taps below touch slop untouched so built-in ±1 tap stepping continues to work.
 * Kept in parity with Remember's ReminderPicker.
 */
private fun Modifier.fastVerticalWheelDrag(
    scrollState: ScrollFieldState,
    dragDpPerStep: Dp,
    onStepChanged: (() -> Unit)? = null,
    onTap: (() -> Unit)? = null,
): Modifier =
    pointerInput(scrollState, dragDpPerStep, onTap) {
        val stepPx = dragDpPerStep.toPx().coerceAtLeast(1f)
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var totalDragY = 0f
            var dragging = false
            val startOption = scrollState.selectedOption
            var lastAppliedOption = startOption
            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { pointer -> pointer.id == down.id } ?: break
                if (!change.pressed) {
                    if (!dragging && onTap != null) {
                        change.consume()
                        onTap()
                    }
                    break
                }
                totalDragY += change.positionChange().y
                if (!dragging && abs(totalDragY) > touchSlop) {
                    dragging = true
                    totalDragY -= if (totalDragY > 0f) touchSlop else -touchSlop
                }
                if (dragging) {
                    change.consume()
                    val count = scrollState.itemCount
                    if (count > 0) {
                        val stepDelta = (-totalDragY / stepPx).toInt()
                        val targetOption = (startOption + stepDelta).mod(count)
                        if (targetOption != lastAppliedOption) {
                            lastAppliedOption = targetOption
                            scrollState.selectedOption = targetOption
                            onStepChanged?.invoke()
                        }
                    }
                }
            }
        }
    }

/**
 * Scroll-wheel time picker assembled from M3 Expressive [ScrollField]s with responsive tap-and-drag
 * sensitivity (~30 minutes per half-screen drag) while preserving 1-minute precision and 12h/24h formatting.
 * Kept in parity with Remember's ReminderPicker.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FastScrollTimePicker(
    state: TimePickerState,
    colors: TimePickerColors,
) {
    val is24Hour = state.is24hour
    val isPm = state.hour >= 12
    val initialHourIndex =
        if (is24Hour) {
            state.hour.coerceIn(0, 23)
        } else {
            val hour12 =
                when (val mod = state.hour % 12) {
                    0 -> 12
                    else -> mod
                }
            hour12 - 1
        }
    val hourCount = if (is24Hour) 24 else 12
    val hourScrollState =
        rememberScrollFieldState(
            itemCount = hourCount,
            index = initialHourIndex,
        )
    val minuteScrollState =
        rememberScrollFieldState(
            itemCount = 60,
            index = state.minute.coerceIn(0, 59),
        )
    val currentIsPm by rememberUpdatedState(isPm)
    val view = LocalView.current
    val hapticEnabled by rememberUpdatedState(LocalHapticEnabled.current)
    val tickHaptic = {
        if (hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    LaunchedEffect(hourScrollState, is24Hour) {
        snapshotFlow { hourScrollState.selectedOption }
            .drop(1)
            .collect { selectedOption ->
                state.hour =
                    if (is24Hour) {
                        selectedOption.coerceIn(0, 23)
                    } else {
                        val selectedHour12 = selectedOption + 1
                        if (currentIsPm) {
                            if (selectedHour12 == 12) 12 else selectedHour12 + 12
                        } else {
                            if (selectedHour12 == 12) 0 else selectedHour12
                        }
                    }
            }
    }
    LaunchedEffect(minuteScrollState) {
        snapshotFlow { minuteScrollState.selectedOption }
            .drop(1)
            .collect { selectedOption ->
                state.minute = selectedOption.coerceIn(0, 59)
            }
    }

    val scrollFieldColors =
        ScrollFieldDefaults.colors(
            containerColor = colors.timeSelectorContainerColor,
            contentColor = colors.timeSelectorContentColor,
            selectedContentColor = colors.timeSelectorSelectedContentColor,
        )
    val hourScrollCd = stringResource(R.string.schedule_time_hour_scroll_cd)
    val minuteScrollCd = stringResource(R.string.schedule_time_minute_scroll_cd)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        ScrollField(
            state = hourScrollState,
            contentDescription = hourScrollCd,
            modifier =
                Modifier
                    .width(SCROLL_FIELD_WIDTH)
                    .height(ScrollFieldDefaults.ScrollFieldHeight)
                    .fastVerticalWheelDrag(
                        scrollState = hourScrollState,
                        dragDpPerStep = if (is24Hour) SCROLL_HOUR_24_DRAG_PER_STEP else SCROLL_HOUR_12_DRAG_PER_STEP,
                        onStepChanged = tickHaptic,
                    ),
            colors = scrollFieldColors,
            flingBehavior =
                ScrollFieldDefaults.flingBehavior(
                    state = hourScrollState,
                    maxFlingItems = if (is24Hour) 12 else 6,
                ),
            fieldAccessibilityDescription = { optionIndex ->
                (if (is24Hour) optionIndex else optionIndex + 1).toString()
            },
        ) { optionIndex, selected, enabled ->
            ScrollFieldDefaults.Item(
                index = if (is24Hour) optionIndex else optionIndex + 1,
                selected = selected,
                enabled = enabled,
                colors = scrollFieldColors,
            )
        }
        Text(
            text = ":",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        ScrollField(
            state = minuteScrollState,
            contentDescription = minuteScrollCd,
            modifier =
                Modifier
                    .width(SCROLL_FIELD_WIDTH)
                    .height(ScrollFieldDefaults.ScrollFieldHeight)
                    .fastVerticalWheelDrag(
                        scrollState = minuteScrollState,
                        dragDpPerStep = SCROLL_MINUTE_DRAG_PER_STEP,
                        onStepChanged = tickHaptic,
                    ),
            colors = scrollFieldColors,
            flingBehavior =
                ScrollFieldDefaults.flingBehavior(
                    state = minuteScrollState,
                    maxFlingItems = SCROLL_TIME_MINUTE_MAX_FLING_ITEMS,
                ),
            fieldAccessibilityDescription = { optionIndex -> optionIndex.toString() },
        ) { optionIndex, selected, enabled ->
            ScrollFieldDefaults.Item(
                index = optionIndex,
                selected = selected,
                enabled = enabled,
                colors = scrollFieldColors,
            )
        }
        if (!is24Hour) {
            Spacer(Modifier.width(12.dp))
            val localeAmPm = remember { DateFormatSymbols.getInstance().amPmStrings }
            val amLabel = localeAmPm.getOrNull(Calendar.AM)?.takeIf { it.isNotBlank() } ?: stringResource(R.string.schedule_time_am)
            val pmLabel = localeAmPm.getOrNull(Calendar.PM)?.takeIf { it.isNotBlank() } ?: stringResource(R.string.schedule_time_pm)
            // Exact ToggleButtonShapes used by M3's internal TimePicker/TimeInput ToggleItem:
            // CircleShape when unchecked, RoundedCornerShape(12.dp) when pressed or checked.
            val periodShapes =
                ToggleButtonShapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(12.dp),
                    checkedShape = RoundedCornerShape(12.dp),
                )
            val periodColors =
                ToggleButtonDefaults.colors(
                    containerColor = colors.periodSelectorContainerColor,
                    contentColor = colors.periodSelectorContentColor,
                    checkedContainerColor = colors.periodSelectorSelectedContainerColor,
                    checkedContentColor = colors.periodSelectorSelectedContentColor,
                )
            Column(
                modifier =
                    Modifier
                        .width(PERIOD_TOGGLE_WIDTH)
                        .height(ScrollFieldDefaults.ScrollFieldHeight),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilePipeToggleButton(
                    checked = !isPm,
                    onCheckedChange = { checked ->
                        if (checked && isPm) {
                            state.hour = (state.hour - 12).coerceIn(0, 11)
                        }
                    },
                    shapes = periodShapes,
                    colors = periodColors,
                    contentPadding = PaddingValues(0.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton },
                ) {
                    Text(
                        text = amLabel,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                }
                FilePipeToggleButton(
                    checked = isPm,
                    onCheckedChange = { checked ->
                        if (checked && !isPm) {
                            state.hour = (state.hour + 12).coerceIn(12, 23)
                        }
                    },
                    shapes = periodShapes,
                    colors = periodColors,
                    contentPadding = PaddingValues(0.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton },
                ) {
                    Text(
                        text = pmLabel,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
