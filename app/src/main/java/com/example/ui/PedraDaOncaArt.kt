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
        else -> listOf(Color(0xFFE5CA9B),Color(0xFFD5B68C),Color(0xFFE4CBAC))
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

/** Original full-body, game-sized vector adaptation of the approved raider lineup. */
internal fun DrawScope.drawRaider(at: Offset, span: Float, id: String, flash: Boolean, phase: Float, kind: com.example.game.EnemyKind = com.example.game.EnemyKind.RAIDER, facing: Float = 1f) {
    val k = kind
    val robot = k == com.example.game.EnemyKind.ROBOT || k == com.example.game.EnemyKind.MECHA
    val veteran = k in setOf(com.example.game.EnemyKind.VETERANO, com.example.game.EnemyKind.MID_BOSS, com.example.game.EnemyKind.BOSS)
    val heavy = k in setOf(com.example.game.EnemyKind.CAPANGA, com.example.game.EnemyKind.ARMORED)
    val runner = k == com.example.game.EnemyKind.RUNNER
    val scarf = when(k) {
        com.example.game.EnemyKind.BATEDOR -> Color(0xFFB94732)
        com.example.game.EnemyKind.RUNNER -> Color(0xFF47B8B5)
        com.example.game.EnemyKind.CAPANGA -> Color(0xFFAD593F)
        com.example.game.EnemyKind.VETERANO, com.example.game.EnemyKind.BOSS, com.example.game.EnemyKind.MID_BOSS -> Color(0xFFF2DCAC)
        else -> Color(0xFF394D76)
    }
    val ink = Color(0xFF382C25)
    val skin = Color(0xFFC7864D)
    val shirt = if (flash) Color(0xFFFFEED5) else when {
        veteran -> Color(0xFFCA8841)
        heavy -> Color(0xFF777847)
        runner || k == com.example.game.EnemyKind.BATEDOR -> Color(0xFFE4C38F)
        else -> Color(0xFF765449)
    }
    val t = kotlin.math.sin(phase * 2 * Math.PI + (id.substringAfterLast("_e").toIntOrNull() ?: 0)).toFloat()
    val origin = at + Offset(0f, -kotlin.math.abs(t)*span*.045f)
    fun xy(x:Float,y:Float) = origin + Offset(x*span*facing,y*span)
    fun oval(c:Color,x:Float,y:Float,w:Float,h:Float) = drawOval(c, xy(x,y)-Offset(w*span/2,h*span/2),Size(w*span,h*span))
    fun line(c:Color,x:Float,y:Float,x2:Float,y2:Float,w:Float) = drawLine(c,xy(x,y),xy(x2,y2),strokeWidth=w*span,cap=StrokeCap.Round)
    fun limb(c:Color,x:Float,y:Float,x2:Float,y2:Float,w:Float) { line(ink,x,y,x2,y2,w+.065f);line(c,x,y,x2,y2,w) }
    fun poly(c:Color,vararg points:Float) {
        val path=Path().apply { moveTo(xy(points[0],points[1]).x,xy(points[0],points[1]).y); for(i in 2 until points.size step 2)lineTo(xy(points[i],points[i+1]).x,xy(points[i],points[i+1]).y);close() }
        drawPath(path,c);drawPath(path,ink,style=Stroke(span*.025f))
    }
    drawOval(shadow.copy(alpha=.50f),at+Offset(-span*.54f,span*.56f),Size(span*1.08f,span*.22f))
    if(robot){
        val metal=if(flash)Color.White else Color(0xFF7696A1)
        limb(metal,-.16f,.22f,-.12f+t*.16f,.56f,.17f)
        limb(metal,.16f,.22f,.12f-t*.16f,.56f,.17f)
        oval(ink,0f,-.08f,.88f,.69f);oval(metal,0f,-.08f,.77f,.59f)
        oval(ink,0f,-.49f,.61f,.43f);oval(metal,0f,-.49f,.51f,.35f)
        line(Color(0xFFFF765C),-.17f,-.48f,.17f,-.48f,.07f)
        return
    }
    val pants=Color(0xFF857558)
    val stride=t*if(runner).32f else .23f
    limb(pants,-.13f,.18f,-.19f+stride,.47f,.19f)
    limb(Color(0xFF876342),-.19f+stride,.47f,-.13f+stride,.59f,.14f)
    limb(pants,.11f,.18f,.16f-stride,.47f,.20f)
    limb(Color(0xFF9A7047),.16f-stride,.47f,.23f-stride,.59f,.15f)
    oval(ink,-.08f+stride,.61f,.28f,.12f);oval(ink,.28f-stride,.61f,.28f,.12f)
    oval(ink,-.28f,-.05f,.41f,.66f);oval(Color(0xFF9C7048),-.28f,-.05f,.34f,.58f)
    val wide=if(heavy||veteran).35f else .25f
    poly(shirt,-wide,-.29f,wide,-.27f,wide+.03f,.28f,-wide-.04f,.30f)
    if(veteran)poly(shirt,-.32f,-.24f,.28f,-.23f,.36f,.44f,.05f,.33f,-.26f,.44f)
    line(Color(0xFF5A4937),-.24f,.16f,.26f,.16f,.09f)
    line(Color(0xFFB78E56),-.22f,-.25f,.20f,.14f,.07f)
    oval(Color(0xFFD0A260),-.19f,.20f,.17f,.20f)
    limb(shirt,.19f,-.22f,.37f-stride*.45f,.02f,.16f)
    limb(skin,.37f-stride*.45f,.02f,.23f-stride*.7f,.18f,.11f)
    poly(scarf,-.12f,-.39f,-.43f,-.42f-t*.06f,-.62f,-.26f,-.33f,-.29f,.22f,-.28f,.23f,-.40f)
    oval(ink,.075f,-.50f,.50f,.46f)
    oval(skin,.11f,-.49f,.42f,.40f)
    oval(ink,.035f,-.64f,.46f,.23f)
    line(scarf,-.15f,-.63f,.25f,-.60f,.085f)
    oval(skin,.30f,-.49f,.13f,.10f)
    oval(ink,.23f,-.52f,.055f,.055f)
    line(ink,.19f,-.42f,.28f,-.42f,.025f)
    if(heavy)poly(Color(0xFFCEB482),-.17f,-.65f,.31f,-.62f,.19f,-.77f,-.10f,-.75f)
    if(veteran){
        oval(ink,.06f,-.69f,.82f,.26f)
        oval(Color(0xFF8C4E2E),.06f,-.72f,.75f,.28f)
        oval(Color(0xFFF0BA53),.06f,-.75f,.10f,.10f)
        oval(Color(0xFFD1C1A8),.12f,-.37f,.26f,.17f)
    }
}
