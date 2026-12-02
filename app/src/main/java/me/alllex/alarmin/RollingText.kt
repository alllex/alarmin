package me.alllex.alarmin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/*
 * Soft roll ("Soft roll", design/digit-transitions.html, variant 4, and design/ampm-switch-concepts.html):
 * when a piece of text changes, the old text moves a third of its size out and fades with a slight blur,
 * while the new text comes in from the other side, over 170 ms.
 */

/** How long a soft roll lasts. */
const val RollMillis = 170

/** How far the text moves during a roll, as a fraction of its own size. */
private const val RollDistance = 0.35f

/** The blur radius at the far end of a roll. */
private val RollBlur = 3.dp

/** The direction text moves in when it changes: the new text comes in from below, above, the right or the left. */
enum class Roll(val horizontal: Boolean, val sign: Float) {
    Up(horizontal = false, sign = 1f),
    Down(horizontal = false, sign = -1f),
    Left(horizontal = true, sign = 1f),
    Right(horizontal = true, sign = -1f),
}

/**
 * The roll for a change of the alarm time from [fromHour]:[fromMinute] to [toHour]:[toMinute]:
 * sideways when the half of the day changes (to the left towards PM, as a page does when the tab to its right
 * is picked), otherwise up for a later time and down for an earlier one.
 */
fun rollBetween(fromHour: Int, fromMinute: Int, toHour: Int, toMinute: Int): Roll = when {
    isPm(toHour) != isPm(fromHour) -> if (isPm(toHour)) Roll.Left else Roll.Right
    toHour * 60 + toMinute >= fromHour * 60 + fromMinute -> Roll.Up
    else -> Roll.Down
}

/** Whether animations are on; they are off when the system animator duration scale is 0 (Remove animations). */
@Composable
fun animationsEnabled(): Boolean =
    (rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f) > 0f

/**
 * Shows [text] through [content] and soft-rolls it in the direction of [roll] whenever it changes,
 * after [delayMillis]. With no [roll], or with animations off, the new text is shown at once.
 * Nothing is clipped here: the moving text is cut off wherever the parent clips it.
 */
@Composable
fun RollingText(
    text: String,
    roll: Roll?,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    content: @Composable (String) -> Unit
) {
    val animated = animationsEnabled()
    val progress = remember { Animatable(1f) }
    // The text coming in with the latest roll, the text on its way out, and the direction of that roll.
    var incoming by remember { mutableStateOf(text) }
    var outgoing by remember { mutableStateOf<String?>(null) }
    var activeRoll by remember { mutableStateOf(Roll.Up) }
    LaunchedEffect(text) {
        if (text == incoming) return@LaunchedEffect
        if (!animated || roll == null) {
            outgoing = null
            incoming = text
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        outgoing = incoming
        incoming = text
        activeRoll = roll
        progress.snapTo(0f)
        progress.animateTo(1f, tween(RollMillis, delayMillis, EaseOut))
        outgoing = null
    }
    // In the frame where the text changes, before the roll starts, everything is drawn as at the start of the roll:
    // the previous text in place and the new text hidden, so there is never a blank frame.
    val pending = animated && roll != null && text != incoming
    val leaving = when {
        pending -> incoming
        animated -> outgoing
        else -> null
    }
    val direction = if (pending) roll else activeRoll
    val at = { if (pending) 0f else progress.value }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (leaving != null) {
            Box(Modifier.graphicsLayer { rollStep(direction, offset = -at(), visibility = 1f - at()) }) {
                content(leaving)
            }
        }
        Box(Modifier.graphicsLayer { rollStep(direction, offset = 1f - at(), visibility = at()) }) {
            content(text)
        }
    }
}

/**
 * Places a layer [offset] of the way along a roll, where 1 is the full roll distance in the direction
 * the new text comes from, and fades and blurs it by how far [visibility] is from 1.
 */
private fun GraphicsLayerScope.rollStep(roll: Roll?, offset: Float, visibility: Float) {
    if (roll == null || visibility >= 1f) return
    val distance = offset * RollDistance * roll.sign
    if (roll.horizontal) translationX = distance * size.width else translationY = distance * size.height
    alpha = visibility
    val blur = RollBlur.toPx() * (1f - visibility)
    renderEffect = if (blur >= 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
}
