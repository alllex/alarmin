package me.alllex.alarmin

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/*
 * Grey rings: faint arcs on both sides of a line of text, like the lines drawn around a ringing bell.
 */

/**
 * Draws one arc on each side of the text that fills this draw scope, mirrored, with round caps.
 * Lengths are in ems of that text ([em] pixels). Both arcs curve around a center [offset] ems outside the
 * text edge (negative is inside) and sweep [halfSweep] degrees above and below the middle of the line.
 */
private fun DrawScope.arcPair(
    color: Color,
    em: Float,
    offset: Float,
    radius: Float,
    halfSweep: Float,
    stroke: Float,
    alpha: Float
) {
    val r = radius * em
    val style = Stroke(width = stroke * em, cap = StrokeCap.Round)
    val y = size.height / 2
    val outwards = offset * em
    drawArc(
        color, -halfSweep, 2 * halfSweep, useCenter = false,
        topLeft = Offset(size.width + outwards - r, y - r), size = Size(2 * r, 2 * r), alpha = alpha, style = style
    )
    drawArc(
        color, 180f - halfSweep, 2 * halfSweep, useCenter = false,
        topLeft = Offset(-outwards - r, y - r), size = Size(2 * r, 2 * r), alpha = alpha, style = style
    )
}

/**
 * The two arcs on each side of the "in 7h 25m" line, thin and barely there ("Whisper",
 * design/playful-concepts-5.html, variant C2).
 */
fun DrawScope.untilArcs(color: Color, em: Float) {
    arcPair(color, em, offset = 0.0415f, radius = 0.70f, halfSweep = 42f, stroke = 0.09f, alpha = 0.22f)
    arcPair(color, em, offset = 0.0415f, radius = 1.05f, halfSweep = 50f, stroke = 0.09f, alpha = 0.154f)
}

/** The two faint arcs on each side of the last-alarm time. */
fun DrawScope.lastAlarmArcs(color: Color, em: Float) {
    arcPair(color, em, offset = -0.0884f, radius = 0.55f, halfSweep = 38f, stroke = 0.09f, alpha = 0.4f)
    arcPair(color, em, offset = -0.0884f, radius = 0.82f, halfSweep = 44f, stroke = 0.09f, alpha = 0.28f)
}
