package me.alllex.alarmin

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import me.alllex.alarmin.ui.theme.AlarminTheme
import me.alllex.alarmin.ui.theme.PaperShape
import me.alllex.alarmin.ui.theme.TitleFontFamily
import me.alllex.alarmin.ui.theme.paperFade
import me.alllex.alarmin.ui.theme.tile
import me.alllex.alarmin.ui.theme.tilePressed
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** The height of the hour and minute tiles in the portrait layout. */
private val ChoiceHeight = 76.dp
private val BottomRowHeight = 60.dp

/** The space around each tile; neighboring tiles are twice this apart. */
private val TilePadding = 2.dp

/** The gap between the two halves of a choice grid; tiles within a half are 4 dp apart. */
private val HalvesGap = 12.dp

/** The gap between a choice grid and the AM | PM switch or Set alarm under it. */
private val BottomRowGap = 12.dp

/** The gap between the hour and the minute columns. */
private val ColumnGap = 16.dp

/** The narrowest window that gets the two-pane layout, where tiles in three columns are still at least 48 dp wide. */
private val WideMinWidth = 600.dp

/** The widest the two-pane layout gets; in wider windows it is centered. */
private val WideMaxWidth = 1100.dp

/** The space on the left and right of the two-pane layout. */
private val WidePadding = 24.dp

/** The least space above and below the controls in the two-pane layout. */
private val WideControlsMargin = 8.dp

/** The gap between the time pane and the controls in the two-pane layout. */
private val PaneGap = 28.dp

/** The tallest the tiles get in the two-pane layout, as on a tablet in design/landscape-concepts.html. */
private val WideMaxTileHeight = 96.dp

/** The radius of the outer corners on the round side of each half of a choice grid. */
private val DialCorner = 36.dp

/** The size of the last-alarm time, which its grey arcs are measured in. */
private val LastAlarmFontSize = 22.sp

@Composable
fun AlarmPickerScreen(
    lastAlarm: SetAlarm?,
    lastAlarmJustSet: Boolean,
    onAlarmSet: (SetAlarm) -> Unit,
    onLastAlarmOpened: () -> Unit,
    modifier: Modifier = Modifier,
    initialTime: LocalTime = nextMinuteMark(LocalTime.now())
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var hour by rememberSaveable { mutableIntStateOf(initialTime.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initialTime.minute) }
    val now by currentMinuteAsState()

    // The direction of the latest change of the time, for the digits and hour labels to roll in.
    var roll by remember { mutableStateOf(Roll.Up) }

    fun select(newHour: Int = hour, newMinute: Int = minute) {
        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        roll = rollBetween(hour, minute, newHour, newMinute)
        hour = newHour
        minute = newMinute
    }

    fun showAlarms() {
        if (!showAlarmsInClockApp(context)) {
            Toast.makeText(context, "No clock app found", Toast.LENGTH_SHORT).show()
        }
    }

    // The pieces shared by the portrait and the two-pane layouts.
    val time = @Composable { timeModifier: Modifier ->
        BigTime(
            hour = hour,
            minute = minute,
            roll = roll,
            until = "in ${formatHoursMinutes(timeUntilAlarm(now, hour, minute))}",
            modifier = timeModifier
        )
    }
    val lastAlarmLine = @Composable { lineModifier: Modifier ->
        if (lastAlarm != null && lastAlarm.isUpcoming(now.toInstant())) {
            LastAlarmLine(
                time = lastAlarm.timeText(),
                tinted = lastAlarmJustSet,
                onClick = {
                    showAlarms()
                    onLastAlarmOpened()
                },
                modifier = lineModifier
            )
        }
    }
    val controls = @Composable { columns: Int, tileHeight: Dp, controlsModifier: Modifier ->
        Controls(
            hour = hour,
            minute = minute,
            roll = roll,
            columns = columns,
            tileHeight = tileHeight,
            onSelectHour = { select(newHour = it) },
            onSelectMinute = { select(newMinute = it) },
            onSetAlarm = {
                if (setAlarmInClockApp(context, hour, minute)) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAlarmSet(SetAlarm(hour, minute, alarmTriggerTime(ZonedDateTime.now(), hour, minute)))
                } else {
                    Toast.makeText(context, "No clock app found", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = controlsModifier
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth < WideMinWidth) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                ) {
                    TitleBar()
                    time(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    controls(2, ChoiceHeight, Modifier)
                }
                lastAlarmLine(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 16.dp)
                )
            }
        } else {
            // Two panes ("Two panes", design/landscape-concepts.html, concept A): the time on the left,
            // the grids in three columns on the right, with tiles as tall as the height allows.
            val width = min(maxWidth, WideMaxWidth) - 2 * WidePadding
            val controlsHeight = maxHeight - 2 * WideControlsMargin
            val tileHeight = wideTileHeight(controlsHeight)
            // Tiles are a little wider than tall, with the controls at most 60% of the width.
            val columnWidth = min(3 * (tileHeight * 1.1f + 2 * TilePadding), (width * 0.6f - ColumnGap) / 2)
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = WideMaxWidth)
                    .fillMaxHeight()
                    .padding(horizontal = WidePadding)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TitleBar()
                    Spacer(modifier = Modifier.weight(1f))
                    time(Modifier)
                    Spacer(modifier = Modifier.weight(1.3f))
                    // The line's height is reserved while there is no last alarm, so the big time stays put when it appears.
                    Box(modifier = Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        lastAlarmLine(Modifier)
                    }
                }
                Spacer(modifier = Modifier.width(PaneGap))
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = WideControlsMargin)
                ) {
                    controls(
                        3,
                        tileHeight,
                        Modifier
                            .width(2 * columnWidth + ColumnGap)
                            .heightIn(min = controlsHeight)
                            .wrapContentHeight()
                    )
                }
            }
        }
    }
}

private fun SetAlarm.timeText() = "${hour.twoDigits()}:${minute.twoDigits()}"

/**
 * The tile height in the two-pane layout for controls [height] tall: as tall as fits, so the controls fill
 * the height, from 48 dp up to [WideMaxTileHeight]. Besides the four rows of tiles, the height holds
 * the padding around the tiles, the gap between the halves, and the bottom row under the grids.
 */
private fun wideTileHeight(height: Dp): Dp {
    val rows = 4
    val besidesTiles = rows * 2 * TilePadding + (HalvesGap - 2 * TilePadding) + BottomRowGap + BottomRowHeight
    return ((height - besidesTiles) / rows).coerceIn(48.dp, WideMaxTileHeight)
}

/** The big alarm time with how long until it ("in 7h 25m") under it, between faint grey arcs. */
@Composable
private fun BigTime(
    hour: Int,
    minute: Int,
    roll: Roll,
    until: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            BigTimeDigits(hour.twoDigits(), roll)
            BigTimeText(":")
            BigTimeDigits(minute.twoDigits(), roll)
        }
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text(
            text = until,
            modifier = Modifier.drawBehind { untilArcs(muted, em = 16.sp.toPx()) },
            color = muted,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * The hour and minute grids side by side, each in [columns] columns of tiles [tileHeight] tall,
 * with the AM | PM switch under the hours and Set alarm under the minutes.
 */
@Composable
private fun Controls(
    hour: Int,
    minute: Int,
    roll: Roll,
    columns: Int,
    tileHeight: Dp,
    onSelectHour: (Int) -> Unit,
    onSelectMinute: (Int) -> Unit,
    onSetAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pm = isPm(hour)
    Row(modifier = modifier) {
        Column(modifier = Modifier.weight(1f)) {
            ChoiceGrid(
                choices = hourChoices(pm),
                selected = hour,
                onSelect = onSelectHour,
                columns = columns,
                tileHeight = tileHeight,
                labelRoll = roll
            )
            Spacer(modifier = Modifier.height(BottomRowGap))
            HalfOfDaySwitch(pm = pm, onSelect = { onSelectHour(hourInHalf(hour, pm = it)) })
        }

        Spacer(modifier = Modifier.width(ColumnGap))

        Column(modifier = Modifier.weight(1f)) {
            ChoiceGrid(
                choices = MINUTE_CHOICES,
                selected = minute,
                onSelect = onSelectMinute,
                columns = columns,
                tileHeight = tileHeight
            )
            Spacer(modifier = Modifier.height(BottomRowGap))
            SetAlarmButton(onClick = onSetAlarm)
        }
    }
}

/** The big time, or a piece of it. */
@Composable
private fun BigTimeText(text: String) {
    Text(
        text = text,
        fontSize = 64.sp,
        lineHeight = 74.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.035).em
    )
}

/**
 * Two digits of the big time. Only the digits that change roll, in the direction of [roll];
 * the moving digits are cut off at the edges of the pair.
 */
@Composable
private fun BigTimeDigits(digits: String, roll: Roll) {
    Row(modifier = Modifier.clipToBounds()) {
        for (digit in digits) {
            RollingText(text = digit.toString(), roll = roll) { BigTimeText(it) }
        }
    }
}

/** The faint app title, centered in a row 48 dp tall. */
@Composable
private fun TitleBar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "alarmin",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = TitleFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp
        )
    }
}

/**
 * The current time in the system zone, truncated to minutes.
 * It is re-read from the clock at each minute boundary and whenever the app returns to the foreground,
 * because `delay` runs on the uptime clock, which stands still while the device sleeps.
 */
@Composable
private fun currentMinuteAsState(): State<ZonedDateTime> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(ZonedDateTime.now().truncatedTo(ChronoUnit.MINUTES), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = ZonedDateTime.now()
                value = now.truncatedTo(ChronoUnit.MINUTES)
                delay(java.time.Duration.between(now, value.plusMinutes(1)).toMillis())
            }
        }
    }
}

/**
 * A borderless touch area in [restingColor] that turns one tile step darker while held.
 * The color change fades over 160 ms; there is no ripple.
 */
@Composable
private fun PaperPressable(
    onClick: () -> Unit,
    shape: Shape,
    restingColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val color by animateColorAsState(
        if (pressed) MaterialTheme.colorScheme.tilePressed else restingColor,
        paperFade()
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * The time of the last alarm set with alarmin between faint grey arcs, in a pill-shaped touch area;
 * tapping it shows the Clock app's alarm list. Right after Set alarm the time is [tinted] in ink;
 * otherwise it is muted.
 */
@Composable
private fun LastAlarmLine(
    time: String,
    tinted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val textColor by animateColorAsState(if (tinted) colors.onSurface else colors.onSurfaceVariant, paperFade())
    PaperPressable(
        onClick = onClick,
        shape = CircleShape,
        restingColor = colors.tile.copy(alpha = 0f),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Text(
            text = time,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .clearAndSetSemantics { contentDescription = "Last alarm $time" }
                .drawBehind { lastAlarmArcs(colors.onSurfaceVariant, LastAlarmFontSize.toPx()) },
            color = textColor,
            fontSize = LastAlarmFontSize,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Grid of two-digit choices in [columns] columns of tiles [tileHeight] tall, split into a top and a bottom half.
 * The halves read as the right and left halves of a clock dial: the top half is rounded out on the right,
 * the bottom half on the left.
 */
@Composable
private fun ChoiceGrid(
    choices: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    columns: Int,
    tileHeight: Dp,
    modifier: Modifier = Modifier,
    labelRoll: Roll? = null
) {
    val rows = choices.chunked(columns)
    Column(modifier = modifier.selectableGroup()) {
        for ((rowIndex, row) in rows.withIndex()) {
            // The tile padding leaves 4 dp between rows; the spacer widens it to the gap between halves.
            if (rowIndex == rows.size / 2) Spacer(modifier = Modifier.height(HalvesGap - 2 * TilePadding))
            Row {
                for ((column, choice) in row.withIndex()) {
                    PaperTile(
                        selected = choice == selected,
                        onClick = { onSelect(choice) },
                        shape = dialHalfShape(rowIndex, column, rows.size, columns),
                        modifier = Modifier
                            .weight(1f)
                            .padding(TilePadding)
                            .height(tileHeight)
                    ) {
                        // The hour labels change when AM | PM flips and roll sideways; the labels in the column
                        // on the side they come in from start moving first, and each next column a moment later.
                        val lag = if (labelRoll == null) 0 else abs(column - leadColumn(labelRoll, columns))
                        RollingText(
                            text = choice.twoDigits(),
                            roll = labelRoll,
                            delayMillis = lag * ColumnStaggerMillis
                        ) {
                            Text(text = it, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** The delay between neighboring columns of hour labels starting to roll during an AM | PM flip. */
private const val ColumnStaggerMillis = 20

/**
 * The column, of [columns], on the side that new labels come in from during [roll]:
 * the rightmost one for a roll to the left.
 */
private fun leadColumn(roll: Roll, columns: Int): Int = if (roll == Roll.Left) columns - 1 else 0

/**
 * The shape of the tile at [row] and [column] in a grid of [rows] rows and [columns] columns:
 * the outer right corners of the top half and the outer left corners of the bottom half are [DialCorner].
 */
private fun dialHalfShape(row: Int, column: Int, rows: Int, columns: Int): Shape {
    val half = rows / 2
    val dial = CornerSize(DialCorner)
    val last = columns - 1
    return when {
        column == last && row == 0 -> PaperShape.copy(topEnd = dial)
        column == last && row == half - 1 -> PaperShape.copy(bottomEnd = dial)
        column == 0 && row == half -> PaperShape.copy(topStart = dial)
        column == 0 && row == rows - 1 -> PaperShape.copy(bottomStart = dial)
        else -> PaperShape
    }
}

/**
 * A borderless paper tile for one choice. It turns one step darker while held and is filled with ink
 * when [selected]; both changes fade over 160 ms.
 */
@Composable
private fun PaperTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = PaperShape,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val container by animateColorAsState(
        when {
            selected -> colors.inverseSurface
            pressed -> colors.tilePressed
            else -> colors.tile
        },
        paperFade()
    )
    val contentColor by animateColorAsState(
        if (selected) colors.inverseOnSurface else colors.onSurface,
        paperFade()
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}

/** The bar under the chosen half moves with a quick start and a soft landing. */
private val SwitchBarEasing = CubicBezierEasing(0.3f, 0.7f, 0.4f, 1f)

/**
 * The AM | PM switch ("Hairline segments", design/ampm-switch-concepts.html, style S5): one tile-colored track
 * split by a hairline, with the chosen half in ink and a short ink bar under it that slides across.
 * Tap either half, or swipe across towards it, to choose it.
 */
@Composable
private fun HalfOfDaySwitch(pm: Boolean, onSelect: (pm: Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val currentPm by rememberUpdatedState(pm)
    val currentOnSelect by rememberUpdatedState(onSelect)
    fun pick(toPm: Boolean) {
        if (toPm != currentPm) currentOnSelect(toPm)
    }
    val barPosition = animateFloatAsState(if (pm) 1f else 0f, tween(220, easing = SwitchBarEasing))
    val ink = colors.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TilePadding)
            .height(BottomRowHeight)
            .clip(PaperShape)
            .background(colors.tile)
            .drawBehind {
                val hairline = 1.dp.toPx()
                drawRect(
                    color = ink.copy(alpha = 0.22f),
                    topLeft = Offset((size.width - hairline) / 2, size.height * 0.28f),
                    size = Size(hairline, size.height * 0.44f)
                )
                val bar = Size(23.dp.toPx(), 3.5.dp.toPx())
                val barCenter = size.width * (0.25f + 0.5f * barPosition.value)
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(barCenter - bar.width / 2, size.height - 10.dp.toPx() - bar.height),
                    size = bar,
                    cornerRadius = CornerRadius(bar.height / 2)
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { pick(toPm = it.x > size.width / 2) }
            }
            .pointerInput(Unit) {
                var picked = false
                detectHorizontalDragGestures(onDragStart = { picked = false }) { change, dragAmount ->
                    change.consume()
                    if (!picked && dragAmount != 0f) {
                        picked = true
                        pick(toPm = dragAmount > 0f)
                    }
                }
            }
            .clearAndSetSemantics {
                role = Role.Switch
                contentDescription = "AM or PM"
                stateDescription = if (pm) "PM" else "AM"
                toggleableState = ToggleableState(pm)
                onClick(label = if (pm) "Switch to AM" else "Switch to PM") {
                    onSelect(!pm)
                    true
                }
            }
    ) {
        for ((isPmHalf, label) in listOf(false to "AM", true to "PM")) {
            val chosen = pm == isPmHalf
            val color by animateColorAsState(if (chosen) colors.onSurface else colors.onSurfaceVariant, paperFade(200))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = color,
                    fontSize = 16.sp,
                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.02.em
                )
            }
        }
    }
}

/** The terracotta action. While held, it turns a little darker, over 160 ms. */
@Composable
private fun SetAlarmButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val container by animateColorAsState(
        if (pressed) colors.primary.darker(0.88f) else colors.primary,
        paperFade()
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TilePadding)
            .height(BottomRowHeight)
            .clip(PaperShape)
            .background(container)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Set alarm", color = colors.onPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** This color with its red, green and blue scaled by [factor], like the CSS brightness filter. */
private fun Color.darker(factor: Float) = Color(red * factor, green * factor, blue * factor, alpha)

/** An alarm at [hour]:[minute] set just now, so it is always upcoming when a preview renders. */
private fun previewAlarm(hour: Int, minute: Int) =
    SetAlarm(hour, minute, alarmTriggerTime(ZonedDateTime.now(), hour, minute))

@Preview(name = "AM, last alarm just set", widthDp = 412, heightDp = 851)
@Preview(name = "AM, last alarm just set, dark", widthDp = 412, heightDp = 851, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AlarmPickerScreenAmPreview() {
    AlarminTheme {
        Surface {
            AlarmPickerScreen(
                lastAlarm = previewAlarm(8, 45),
                lastAlarmJustSet = true,
                onAlarmSet = {},
                onLastAlarmOpened = {},
                initialTime = LocalTime.of(8, 45)
            )
        }
    }
}

@Preview(name = "PM, last alarm, landscape", widthDp = 915, heightDp = 360)
@Preview(name = "PM, last alarm, landscape, dark", widthDp = 915, heightDp = 360, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "PM, last alarm, tablet", widthDp = 1280, heightDp = 752)
@Preview(name = "PM, last alarm", widthDp = 412, heightDp = 851)
@Preview(name = "PM, last alarm, dark", widthDp = 412, heightDp = 851, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AlarmPickerScreenPmPreview() {
    AlarminTheme {
        Surface {
            AlarmPickerScreen(
                lastAlarm = previewAlarm(8, 45),
                lastAlarmJustSet = false,
                onAlarmSet = {},
                onLastAlarmOpened = {},
                initialTime = LocalTime.of(23, 10)
            )
        }
    }
}
