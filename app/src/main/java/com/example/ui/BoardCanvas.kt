package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.GridPos
import com.example.game.NoticeKind
import com.example.game.TileSelection
import com.example.game.Tower
import com.example.game.TowerUpgrade
import com.example.game.TowerType
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberPath
import com.example.ui.theme.BlueTower
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldEntry
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintShield
import com.example.ui.theme.OrangeDamage
import com.example.ui.theme.RedInvalid
import com.example.ui.theme.RoseEnemy
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BoardSection(
    state: GameState,
    config: GameConfig,
    onTileTapped: (GridPos) -> Unit,
    modifier: Modifier = Modifier,
    placementTool: PlacementTool = PlacementTool.NONE,
    chosenTower: TowerType = TowerType.BASIC,
) {
    val haptic = LocalHapticFeedback.current
    val currentOnTileTapped by rememberUpdatedState(onTileTapped)
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "path_flow",
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF514836), Color(0xFF2D3023))),
            RoundedCornerShape(12.dp),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val footprint = fitBoard(maxWidth.value, maxHeight.value, config.cols, config.rows)
        val boardWidth = footprint.width.dp
        val boardHeight = footprint.height.dp

        Box(
            modifier = Modifier
                .size(width = boardWidth, height = boardHeight)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Slate850, Slate900)
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = Slate700,
                    shape = RoundedCornerShape(16.dp),
                ),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("game_board")
                    .semantics {
                        contentDescription = "Tabuleiro quadriculado ${config.cols} por ${config.rows}, rota com ${state.pathSteps} passos."
                    }
                    .pointerInput(config.cols, config.rows, state.phase) {
                        detectTapGestures { offset ->
                            boardTileAt(
                                offset.x, offset.y, size.width.toFloat(), size.height.toFloat(),
                                config.cols, config.rows,
                            )?.let { pos ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnTileTapped(pos)
                            }
                        }
                    },
            ) {
                val cellW = size.width / config.cols
                val cellH = size.height / config.rows
                val cell = minOf(cellW, cellH)

                drawCaatingaTerrain(cell, state.layoutStage)

                // 1. Casas e grade por cima do cenário, sem caminho pintado
                drawGridCells(config, state, cellW, cellH, placementTool)

                // 2. Rota ativa (calculada pelo BFS) + setas animadas
                drawPathRibbon(
                    path = state.activePath,
                    cellW = cellW,
                    cellH = cellH,
                    color = AmberPath,
                    animPhase = animPhase,
                    isPreview = false,
                )

                // 3. Prévia da nova rota ao tocar numa casa
                val selection = state.selection
                if (selection is TileSelection.BlockPreview) {
                    val preview = selection.preview
                    if (preview.isValid && preview.previewPath.size >= 2) {
                        drawPathRibbon(
                            path = preview.previewPath,
                            cellW = cellW,
                            cellH = cellH,
                            color = CyanAccent,
                            animPhase = animPhase,
                            isPreview = true,
                        )
                    }
                }

                // 4. Alcance da torre selecionada (mostrado no mapa antes e depois da compra)
                if (selection is TileSelection.TowerSlot) {
                    val center = cellCenter(selection.pos, cellW, cellH)
                    val tower = state.towers.firstOrNull { it.pos == selection.pos }
                    val type = tower?.type ?: chosenTower
                    val accent = towerColor(tower?.upgrade, isEmpty = false, type = type)
                    val range = config.towerConfig(type).rangeCells
                    val rx = range * cellW
                    val ry = range * cellH
                    val corner = Offset(center.x - rx, center.y - ry)
                    val area = Size(rx * 2f, ry * 2f)
                    drawOval(color = accent.copy(alpha = 0.14f), topLeft = corner, size = area)
                    drawOval(
                        color = accent.copy(alpha = 0.8f),
                        topLeft = corner,
                        size = area,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), animPhase * 22f),
                        ),
                    )
                }

                // 5. Blocos colocados pelo jogador
                state.placedBlocks.forEach { pos ->
                    drawPlacedBlock(pos, cellW, cellH)
                    if (placementTool == PlacementTool.TOWER && state.phase == GamePhase.PLANNING && state.towers.none { it.pos == pos }) {
                        val cx = (pos.col + 0.5f) * cellW
                        val cy = (pos.row + 0.5f) * cellH
                        val arm = cell * 0.13f
                        drawCircle(Color(0xFF203A44), cell * 0.21f, Offset(cx,cy))
                        drawLine(CyanAccent,Offset(cx-arm,cy),Offset(cx+arm,cy),strokeWidth=2.dp.toPx())
                        drawLine(CyanAccent,Offset(cx,cy-arm),Offset(cx,cy+arm),strokeWidth=2.dp.toPx())
                    }
                }

                // 6. Bloco de prévia (válido em ciano, inválido em vermelho com X)
                if (selection is TileSelection.BlockPreview) {
                    drawPreviewBlock(selection.preview.pos, selection.preview.isValid, cellW, cellH)
                }

                // 7. Entrada e Núcleo (com anel de Reforço se disponível)
                drawEntryAndCore(
                    config = config,
                    hasShield = state.reinforcementChargeAvailable,
                    animPhase = animPhase,
                    cellW = cellW,
                    cellH = cellH,
                    textMeasurer = textMeasurer,
                )

                // 8. Torres construídas
                state.towers.forEach { tower ->
                    val isSelected = selection is TileSelection.TowerSlot && selection.pos == tower.pos
                    drawTower(tower, isSelected, cellW, cellH)
                }

                // 9. Inimigos seguindo exatamente state.activePath
                state.activeEnemies.forEach { enemy ->
                    val (ec, er) = GameEngine.positionAlongPath(state.activePath, enemy.pathProgress)
                    val cx = (ec + 0.5f) * cellW
                    val cy = (er + 0.5f) * cellH
                    val boxSize = cell * if (enemy.kind == com.example.game.EnemyKind.BOSS) 0.68f else if (enemy.kind == com.example.game.EnemyKind.MID_BOSS) 0.56f else 0.44f
                    val hpFrac = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)

                    drawRaider(Offset(cx, cy), boxSize, enemy.id, enemy.hitFlashSec > 0f, (state.elapsedTimeSec % 1f), enemy.kind)

                    // Borda azul quando sob Lentidão
                    if (enemy.isSlowed) {
                        drawRoundRect(
                            color = CyanAccent,
                            topLeft = Offset(cx - boxSize / 2f - 2f, cy - boxSize / 2f - 2f),
                            size = Size(boxSize + 4f, boxSize + 4f),
                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }

                    // Barra de vida do inimigo
                    val barW = cell * 0.56f
                    val barH = 4.dp.toPx()
                    val barLeft = cx - barW / 2f
                    val barTop = cy - boxSize / 2f - barH - 4.dp.toPx()
                    drawRoundRect(
                        color = Slate950.copy(alpha = 0.85f),
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                    drawRoundRect(
                        color = if (hpFrac > 0.45f) MintShield else AmberPath,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barW * hpFrac, barH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }

                // 10. Projéteis
                state.projectiles.forEach { proj ->
                    val x = (proj.fromCol + (proj.toCol - proj.fromCol) * proj.progress + 0.5f) * cellW
                    val y = (proj.fromRow + (proj.toRow - proj.fromRow) * proj.progress + 0.5f) * cellH
                    val color = towerColor(proj.upgrade, isEmpty = false)
                    drawCircle(
                        color = color,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = Offset(x, y),
                    )
                }

                // 11. Avisos flutuantes (+5 moedas, Reforço -1, -1 vida)
                state.notices.forEach { notice ->
                    val frac = (notice.ageSec / notice.durationSec).coerceIn(0f, 1f)
                    val alpha = (1f - frac).coerceIn(0f, 1f)
                    val nx = (notice.col + 0.5f) * cellW
                    val ny = (notice.row + 0.5f) * cellH - frac * cell * 0.65f
                    val color = when (notice.kind) {
                        NoticeKind.COIN -> AmberLight
                        NoticeKind.SHIELD -> MintShield
                        NoticeKind.LEAK -> RoseEnemy
                        NoticeKind.INFO -> Slate100
                    }.copy(alpha = alpha)
                    val style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = color,
                    )
                    val layout = textMeasurer.measure(notice.text, style)
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(nx - layout.size.width / 2f, ny - layout.size.height / 2f),
                    )
                }
            }

            // Etiqueta discreta com comprimento da rota no canto superior esquerdo
            val badgeText = when (val sel = state.selection) {
                is TileSelection.BlockPreview -> if (sel.preview.isValid) {
                    val deltaStr = when {
                        sel.preview.lengthDelta > 0 -> "+${sel.preview.lengthDelta}"
                        sel.preview.lengthDelta < 0 -> "${sel.preview.lengthDelta}"
                        else -> "0"
                    }
                    "Rota: ${state.pathSteps} → ${state.pathSteps + sel.preview.lengthDelta} ($deltaStr)"
                } else {
                    "Rota bloqueada"
                }
                else -> "Rota: ${state.pathSteps} casas"
            }
            val badgeColor = when (val sel = state.selection) {
                is TileSelection.BlockPreview -> if (sel.preview.isValid) CyanAccent else RedInvalid
                else -> AmberLight
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .testTag("route_length_badge"),
                color = Slate950.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Indicador de bloqueio durante a onda
            if (state.phase == GamePhase.WAVE_RUNNING) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .testTag("board_locked_badge"),
                    color = AmberPath.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "Em combate",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberLight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawGridCells(
    config: GameConfig,
    state: GameState,
    cellW: Float,
    cellH: Float,
    placementTool: PlacementTool,
) {
    val selectedSlot = (state.selection as? TileSelection.TowerSlot)?.pos
    val blockTargets = if (placementTool == PlacementTool.BLOCK &&
        state.phase == GamePhase.PLANNING && state.blocksRemaining > 0
    ) state.activePath.drop(1).dropLast(1).toSet() else emptySet()
    for (r in 0 until config.rows) {
        for (c in 0 until config.cols) {
            val pos = GridPos(c, r)
            val left = c * cellW
            val top = r * cellH
            val isTowerSlot = pos in config.towerSlots

            if (isTowerSlot) {
                val pad = 4.dp.toPx()
                val isSelected = pos == selectedSlot
                val isTarget = placementTool == PlacementTool.TOWER &&
                    state.phase == GamePhase.PLANNING && state.towers.none { it.pos == pos }
                drawRoundRect(
                    color = if (isSelected) Color(0xFF1E3A5F) else Color(0xFF142038),
                    topLeft = Offset(left + pad, top + pad),
                    size = Size(cellW - pad * 2, cellH - pad * 2),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                )
                drawRoundRect(
                    color = if (isSelected || isTarget) CyanAccent else Slate600,
                    topLeft = Offset(left + pad, top + pad),
                    size = Size(cellW - pad * 2, cellH - pad * 2),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(
                        width = if (isSelected) 2.dp.toPx() else 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                    ),
                )
                // Sinal '+' no espaço vazio de torre
                if (state.towers.none { it.pos == pos }) {
                    val cx = left + cellW / 2f
                    val cy = top + cellH / 2f
                    val arm = minOf(cellW, cellH) * 0.14f
                    drawLine(
                        color = Slate400.copy(alpha = 0.7f),
                        start = Offset(cx - arm, cy),
                        end = Offset(cx + arm, cy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Slate400.copy(alpha = 0.7f),
                        start = Offset(cx, cy - arm),
                        end = Offset(cx, cy + arm),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            } else {
                // Alternância sutil para legibilidade espacial
                if ((c + r) % 2 == 0) {
                    drawRect(
                        color = Color(0xFFFCEDC8).copy(alpha = 0.06f),
                        topLeft = Offset(left, top),
                        size = Size(cellW, cellH),
                    )
                }
            }

            if (!isTowerSlot && pos in blockTargets && pos !in state.placedBlocks) {
                val pad = minOf(cellW, cellH) * 0.13f
                drawRoundRect(
                    color = CyanAccent.copy(alpha = 0.85f),
                    topLeft = Offset(left + pad, top + pad),
                    size = Size(cellW - 2 * pad, cellH - 2 * pad),
                    cornerRadius = CornerRadius(pad),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            // Linhas da grade
            drawRect(
                color = Color(0xFF584D3F).copy(alpha = 0.40f),
                topLeft = Offset(left, top),
                size = Size(cellW, cellH),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

private fun DrawScope.drawPathRibbon(
    path: List<GridPos>,
    cellW: Float,
    cellH: Float,
    color: Color,
    animPhase: Float,
    isPreview: Boolean,
) {
    if (path.size < 2) return
    val p = Path()
    val start = cellCenter(path.first(), cellW, cellH)
    p.moveTo(start.x, start.y)
    for (i in 1 until path.size) {
        val pt = cellCenter(path[i], cellW, cellH)
        p.lineTo(pt.x, pt.y)
    }

    drawPath(
        path = p,
        color = Color(0xFF30291D).copy(alpha = if (isPreview) 0.78f else 0.52f),
        style = Stroke(width = if (isPreview) 6.dp.toPx() else minOf(cellW, cellH) * 0.42f,
            cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    if (isPreview) {
        drawPath(
            path = p,
            color = color.copy(alpha = 0.9f),
            style = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), -animPhase * 28f),
            ),
        )
    } else {
        drawPath(
            path = p,
            color = color.copy(alpha = 0.22f),
            style = Stroke(
                width = minOf(cellW, cellH) * 0.48f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        drawPath(
            path = p,
            color = color.copy(alpha = 0.85f),
            style = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 16f), -animPhase * 28f),
            ),
        )
        // Pequenos chevrons direcionais no meio de cada segmento
        for (i in 0 until path.size - 1) {
            val a = cellCenter(path[i], cellW, cellH)
            val b = cellCenter(path[i + 1], cellW, cellH)
            val mx = (a.x + b.x) / 2f
            val my = (a.y + b.y) / 2f
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = kotlin.math.hypot(dx, dy)
            if (len < 1f) continue
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val sz = 4.dp.toPx()
            val chevron = Path().apply {
                moveTo(mx - ux * sz + px * sz * 0.8f, my - uy * sz + py * sz * 0.8f)
                lineTo(mx + ux * sz * 0.7f, my + uy * sz * 0.7f)
                lineTo(mx - ux * sz - px * sz * 0.8f, my - uy * sz - py * sz * 0.8f)
            }
            drawPath(
                path = chevron,
                color = AmberLight.copy(alpha = 0.8f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

private fun DrawScope.drawPlacedBlock(pos: GridPos, cellW: Float, cellH: Float) {
    val span = minOf(cellW, cellH) * 0.83f
    val center = Offset((pos.col + 0.5f) * cellW, (pos.row + 0.5f) * cellH)
    fun at(x: Float, y: Float) = center + Offset(x * span, y * span)
    val walls = listOf(Color(0xFFE1B65B), Color(0xFF86B9A7), Color(0xFFEBC88D), Color(0xFFCE8D70))
    val wall = walls[(pos.col + 2 * pos.row) % walls.size]
    drawOval(Color(0xFF3D3027).copy(alpha = 0.48f), at(-0.43f, 0.23f), Size(span * 0.91f, span * 0.21f))
    drawRect(Color(0xFF61452F), at(-0.42f, -0.05f), Size(span * 0.84f, span * 0.44f))
    drawRect(wall, at(-0.38f, -0.08f), Size(span * 0.76f, span * 0.43f))
    drawRect(Color(0xFF583C2B), at(-0.10f, 0.07f), Size(span * 0.20f, span * 0.28f))
    drawRect(Color(0xFF35615B), at(-0.31f, 0.03f), Size(span * 0.13f, span * 0.13f))
    drawRect(Color(0xFF35615B), at(0.18f, 0.03f), Size(span * 0.13f, span * 0.13f))
    val roof = Path().apply {
        moveTo(at(-0.47f, -0.10f).x, at(-0.47f, -0.10f).y)
        lineTo(at(0f, -0.43f).x, at(0f, -0.43f).y)
        lineTo(at(0.47f, -0.10f).x, at(0.47f, -0.10f).y)
        lineTo(at(0.38f, 0.01f).x, at(0.38f, 0.01f).y)
        lineTo(at(-0.38f, 0.01f).x, at(-0.38f, 0.01f).y)
        close()
    }
    drawPath(roof, Color(0xFFAD5032))
    for (i in 1..3) {
        val t = i / 4f
        val y = -0.43f + t * 0.33f
        drawLine(Color(0xFFE18D53), at(-0.46f * t, y), at(0.46f * t, y), strokeWidth = span * 0.025f)
    }
    drawLine(Color(0xFF683B2B), at(-0.44f, -0.10f), at(0.44f, -0.10f), strokeWidth = span * 0.04f)
}

private fun DrawScope.drawPreviewBlock(pos: GridPos, isValid: Boolean, cellW: Float, cellH: Float) {
    val pad = 4.dp.toPx()
    val left = pos.col * cellW + pad
    val top = pos.row * cellH + pad
    val w = cellW - pad * 2
    val h = cellH - pad * 2
    val color = if (isValid) CyanAccent else RedInvalid

    drawRoundRect(
        color = color.copy(alpha = 0.28f),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 2.5.dp.toPx()),
    )

    if (!isValid) {
        val margin = minOf(w, h) * 0.26f
        drawLine(
            color = color,
            start = Offset(left + margin, top + margin),
            end = Offset(left + w - margin, top + h - margin),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(left + w - margin, top + margin),
            end = Offset(left + margin, top + h - margin),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawEntryAndCore(
    config: GameConfig,
    hasShield: Boolean,
    animPhase: Float,
    cellW: Float,
    cellH: Float,
    textMeasurer: TextMeasurer,
) {
    val labelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = Slate950,
    )
    val cell = minOf(cellW, cellH)

    // Entrada (E)
    val entryCenter = cellCenter(config.entry, cellW, cellH)
    drawCircle(
        color = EmeraldEntry.copy(alpha = 0.25f),
        radius = cell * 0.42f,
        center = entryCenter,
    )
    drawCircle(
        color = EmeraldEntry,
        radius = cell * 0.30f,
        center = entryCenter,
    )
    val eLayout = textMeasurer.measure("E", labelStyle)
    drawText(
        eLayout,
        topLeft = Offset(entryCenter.x - eLayout.size.width / 2f, entryCenter.y - eLayout.size.height / 2f),
    )

    // Cisterna no mesmo ponto do núcleo do motor.
    val coreCenter = cellCenter(config.core, cellW, cellH)
    if (hasShield) {
        val pulseR = cell * (0.40f + 0.05f * sin(animPhase * Math.PI * 2).toFloat())
        drawCircle(
            color = MintShield.copy(alpha = 0.22f),
            radius = pulseR,
            center = coreCenter,
        )
        drawCircle(
            color = MintShield,
            radius = pulseR,
            center = coreCenter,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
    drawCistern(coreCenter, cell)
}

private fun DrawScope.drawTower(
    tower: Tower,
    isSelected: Boolean,
    cellW: Float,
    cellH: Float,
) {
    val center = cellCenter(tower.pos, cellW, cellH)
    val cell = minOf(cellW, cellH)
    val accent = towerColor(tower.upgrade, isEmpty = false, type = tower.type)
    val baseRadius = cell * (0.31f + tower.firePulse * 0.04f)

    // Destaque de seleção
    if (isSelected) {
        drawCircle(
            color = accent.copy(alpha = 0.28f),
            radius = cell * 0.42f,
            center = center,
        )
    }

    // Base escura
    drawCircle(
        color = Slate950,
        radius = baseRadius + 2.dp.toPx(),
        center = center,
    )
    drawCircle(
        color = accent,
        radius = baseRadius,
        center = center,
    )

    // Anel/marca provisória diferenciando melhoria
    when (tower.upgrade) {
        TowerUpgrade.DAMAGE -> drawCircle(
            color = Slate950,
            radius = baseRadius * 0.56f,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        TowerUpgrade.SLOW -> drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = baseRadius + 4.dp.toPx(),
            center = center,
            style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
        )
        TowerUpgrade.REINFORCEMENT -> drawCircle(
            color = MintShield,
            radius = baseRadius + 4.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        null -> Unit
    }

    // Cano apontando para o alvo
    rotate(degrees = tower.aimAngleDeg, pivot = center) {
        drawRoundRect(
            color = Slate950,
            topLeft = Offset(center.x - 2.dp.toPx(), center.y - 3.5.dp.toPx()),
            size = Size(baseRadius + 7.dp.toPx(), 7.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawRoundRect(
            color = Slate100,
            topLeft = Offset(center.x - 1.dp.toPx(), center.y - 2.dp.toPx()),
            size = Size(baseRadius + 5.dp.toPx(), 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
    }

    drawCircle(
        color = Slate950,
        radius = cell * 0.10f,
        center = center,
    )
}

private fun cellCenter(pos: GridPos, cellW: Float, cellH: Float): Offset =
    Offset((pos.col + 0.5f) * cellW, (pos.row + 0.5f) * cellH)

fun towerColor(upgrade: TowerUpgrade?, isEmpty: Boolean, type: TowerType = TowerType.BASIC): Color = when {
    isEmpty -> CyanAccent
    upgrade == TowerUpgrade.DAMAGE -> OrangeDamage
    upgrade == TowerUpgrade.SLOW -> CyanAccent
    upgrade == TowerUpgrade.REINFORCEMENT -> MintShield
    type == TowerType.IMPACT -> OrangeDamage
    type == TowerType.WATCH -> Color(0xFFD1A2F1)
    else -> BlueTower
}
