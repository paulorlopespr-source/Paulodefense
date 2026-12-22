package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private val deepGreen = Color(0xFF295C3B)
private val cactusGreen = Color(0xFF4B8B4E)
private val lightLeaf = Color(0xFF7B9E48)
private val shadow = Color(0xFF524532)

/** Cosmetic only: terrain never decides where the engine can lay blocks or move a wave. */
internal fun DrawScope.drawCaatingaTerrain(cell: Float, stage: Int = 1) {
    val palette = when (stage % 4) {
        2 -> listOf(Color(0xFFCDBA91),Color(0xFFC3A77E),Color(0xFFB7AE8C))
        3 -> listOf(Color(0xFFAEA998),Color(0xFF9C967F),Color(0xFFC8BDA1))
        0 -> listOf(Color(0xFFD4C39C),Color(0xFFA78F73),Color(0xFFB7A77D))
        else -> listOf(Color(0xFFC1B48E),Color(0xFFA3987D),Color(0xFFCCB785))
    }
    drawRect(Brush.verticalGradient(palette))
    val tile = cell.coerceAtLeast(1f)
    // Fixed seed by index keeps little stones/cracks steady frame-to-frame.
    repeat(23) { i ->
        val x = size.width * (((i * 37 + (stage - 1) * 13) % 97) / 100f + 0.02f)
        val y = size.height * (((i * 23 + (stage - 1) * 7) % 91) / 100f + 0.03f)
        val a = tile * (0.04f + i % 4 * 0.018f)
        drawOval(shadow.copy(alpha = 0.22f), Offset(x, y + a * 0.3f), Size(a * 2, a))
        drawOval(Color(0xFFE0CEA2).copy(alpha = 0.72f), Offset(x, y), Size(a * 1.7f, a * 0.8f))
        if (i % 3 == 1) {
            val crack = Path().apply {
                moveTo(x - a * 1.6f, y)
                lineTo(x + a * 0.4f, y + a * 1.1f)
                lineTo(x + a * 1.9f, y + a * 0.7f)
                lineTo(x + a * 3.0f, y + a * 1.5f)
                moveTo(x + a * 0.4f, y + a * 1.1f)
                lineTo(x + a * 0.9f, y + a * 2.7f)
            }
            drawPath(crack, shadow.copy(alpha = 0.31f), style = Stroke((tile * 0.018f).coerceAtLeast(1f)))
        }
    }
    drawCajueiro(Offset(if (stage % 2 == 1) size.width - tile * 0.91f else tile * 1.6f, size.height - tile * 0.58f), tile * 0.67f)
    drawMandacaru(Offset(tile * 0.48f, size.height - tile * 0.24f), tile * 0.66f)
    drawMandacaru(Offset(size.width - tile * 0.42f, tile * 0.77f), tile * 0.56f)
    drawMandacaru(Offset(tile * 0.87f, size.height - tile * 0.28f), tile * 0.46f)
}

private fun DrawScope.drawCajueiro(at: Offset, span: Float) {
    drawOval(shadow.copy(alpha = 0.37f), at + Offset(-span * 0.66f, -span * 0.15f), Size(span * 1.54f, span * 0.62f))
    drawLine(Color(0xFF735138), at + Offset(0f, span * 0.30f), at + Offset(-span * 0.11f, -span * 0.35f),
        strokeWidth = span * 0.14f, cap = StrokeCap.Round)
    val crowns = listOf(Offset(-0.38f, -0.18f), Offset(-0.05f, -0.32f), Offset(0.31f, -0.15f), Offset(0.05f, -0.01f))
    crowns.forEachIndexed { index, off ->
        val pos = at + off * span
        drawOval(if (index % 2 == 0) deepGreen else cactusGreen,
            pos - Offset(span * 0.34f, span * 0.24f), Size(span * 0.70f, span * 0.49f))
        drawOval(lightLeaf.copy(alpha = 0.6f), pos - Offset(span * 0.20f, span * 0.17f), Size(span * 0.28f, span * 0.13f))
        val fruit = pos + Offset(span * 0.14f, span * 0.13f)
        drawOval(Color(0xFFFFCD4D), fruit, Size(span * 0.11f, span * 0.16f))
        drawCircle(Color(0xFF816446), span * 0.035f, fruit + Offset(span * 0.063f, span * 0.16f))
    }
}

private fun DrawScope.drawMandacaru(foot: Offset, height: Float) {
    drawOval(shadow.copy(alpha = 0.36f), foot + Offset(-height * 0.29f, -height * 0.12f), Size(height * 0.78f, height * 0.24f))
    val arms = Path().apply {
        moveTo(foot.x, foot.y)
        lineTo(foot.x, foot.y - height)
        moveTo(foot.x, foot.y - height * 0.46f)
        lineTo(foot.x - height * 0.25f, foot.y - height * 0.57f)
        lineTo(foot.x - height * 0.25f, foot.y - height * 0.79f)
        moveTo(foot.x, foot.y - height * 0.63f)
        lineTo(foot.x + height * 0.25f, foot.y - height * 0.70f)
        lineTo(foot.x + height * 0.25f, foot.y - height * 0.87f)
    }
    drawPath(arms, deepGreen, style = Stroke(height * 0.17f, cap = StrokeCap.Round))
    drawPath(arms, cactusGreen, style = Stroke(height * 0.10f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawCistern(at: Offset, cell: Float) {
    drawOval(shadow.copy(alpha = 0.55f), at + Offset(-cell * 0.38f, -cell * 0.02f), Size(cell * 0.82f, cell * 0.33f))
    drawRoundRect(Color(0xFF655C4A), at + Offset(-cell * 0.35f, -cell * 0.1f),
        Size(cell * 0.70f, cell * 0.34f), CornerRadius(cell * 0.12f))
    drawOval(Color(0xFFE8D7AC), at + Offset(-cell * 0.37f, -cell * 0.28f), Size(cell * 0.74f, cell * 0.42f))
    drawOval(Color(0xFF20546B), at + Offset(-cell * 0.28f, -cell * 0.23f), Size(cell * 0.56f, cell * 0.29f))
    drawOval(Color(0xFF50C8EE), at + Offset(-cell * 0.24f, -cell * 0.20f), Size(cell * 0.47f, cell * 0.22f))
    drawLine(Color(0xFFB9F2FF), at + Offset(-cell * 0.16f, -cell * 0.11f),
        at + Offset(cell * 0.11f, -cell * 0.11f), strokeWidth = cell * 0.026f, cap = StrokeCap.Round)
}

/** Three appearances, assigned by spawn ordinal so retry keeps the same lineup. */
internal fun DrawScope.drawRaider(at: Offset, span: Float, id: String, flash: Boolean, phase: Float, kind: com.example.game.EnemyKind = com.example.game.EnemyKind.RAIDER) {
    val variant = ((id.substringAfterLast("_e").toIntOrNull() ?: 1) - 1).mod(3)
    val sway = kotlin.math.sin((phase * 2 * Math.PI) + variant).toFloat() * span * 0.045f
    val body = at + Offset(0f, sway)
    val coat = if (flash) Color.White else when (kind) {
        com.example.game.EnemyKind.RUNNER -> Color(0xFF5B8B6C)
        com.example.game.EnemyKind.ARMORED -> Color(0xFF778793)
        com.example.game.EnemyKind.ROBOT, com.example.game.EnemyKind.MECHA -> Color(0xFF7696A1)
        com.example.game.EnemyKind.MID_BOSS -> Color(0xFF8750AB)
        com.example.game.EnemyKind.BOSS -> Color(0xFFAC792B)
        else -> listOf(Color(0xFFA65145), Color(0xFF856357), Color(0xFF583D66))[variant]
    }
    drawOval(shadow.copy(alpha = 0.52f), at + Offset(-span * 0.52f, span * 0.19f), Size(span * 1.04f, span * 0.34f))
    drawOval(Color(0xFF3B2926), body + Offset(-span * 0.57f, -span * 0.18f), Size(span * 1.14f, span * 0.62f))
    drawOval(coat, body + Offset(-span * 0.50f, -span * 0.13f), Size(span, span * 0.49f))
    val trim = when (variant) {
        0 -> Color(0xFFFFC263)
        1 -> Color(0xFFD2BDA3)
        else -> Color(0xFF78D6E6)
    }
    if (variant == 1) {
        drawRoundRect(trim, body + Offset(-span * 0.42f, span * 0.13f),
            Size(span * 0.24f, span * 0.13f), CornerRadius(span * 0.035f))
        drawRoundRect(trim, body + Offset(span * 0.18f, span * 0.13f),
            Size(span * 0.24f, span * 0.13f), CornerRadius(span * 0.035f))
    }
    if (kind == com.example.game.EnemyKind.ROBOT || kind == com.example.game.EnemyKind.MECHA) {
        drawRoundRect(Color(0xFF344B50), body + Offset(-span*0.33f,-span*0.47f),
            Size(span*0.66f,span*0.62f), CornerRadius(span*0.08f))
        drawRoundRect(coat, body + Offset(-span*0.26f,-span*0.40f),
            Size(span*0.52f,span*0.48f), CornerRadius(span*0.05f))
        drawLine(Color(0xFFFF765C), body + Offset(-span*0.17f,-span*0.20f),
            body + Offset(span*0.17f,-span*0.20f), strokeWidth=span*0.08f, cap=StrokeCap.Round)
        return
    }
    drawCircle(Color(0xFF3B2926), span * 0.36f, body + Offset(0f, -span * 0.17f))
    drawCircle(if (variant == 2) coat else Color(0xFFD7AD7E), span * 0.29f, body + Offset(0f, -span * 0.17f))
    drawLine(trim, body + Offset(-span * 0.19f, if (variant == 2) -span * 0.19f else -span * 0.11f),
        body + Offset(span * 0.19f, if (variant == 2) -span * 0.19f else -span * 0.11f),
        strokeWidth = span * 0.095f, cap = StrokeCap.Round)
}
