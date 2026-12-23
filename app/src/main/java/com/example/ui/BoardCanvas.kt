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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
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
import com.example.game.Pathfinder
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
    val raiderAtlas = ImageBitmap.imageResource(R.drawable.saqueadores_atlas)
    val towerAtlas = ImageBitmap.imageResource(R.drawable.arsenal_atlas)
    var hoveredTile by remember { mutableStateOf<GridPos?>(null) }
    val hoverBlockPreview = remember(hoveredTile, state.placedBlocks, state.activePath, state.phase, placementTool, config) {
        val pos = hoveredTile
        if (pos == null || state.phase != GamePhase.PLANNING || placementTool != PlacementTool.BLOCK) {
            null
        } else if (pos == config.entry || pos == config.core || pos in config.towerSlots || pos in state.placedBlocks) {
            null
        } else {
            Pathfinder.previewBlockPlacement(
                pos = pos,
                currentBlocks = state.placedBlocks,
                currentPath = state.activePath,
                config = config,
            )
        }
    }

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
                    .pointerInput(config.cols, config.rows) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Move, PointerEventType.Enter -> {
                                        val pos = event.changes.firstOrNull()?.position
                                        hoveredTile = pos?.let {
                                            boardTileAt(
                                                it.x, it.y, size.width.toFloat(), size.height.toFloat(),
                                                config.cols, config.rows,
                                            )
                                        }
                                    }
                                    PointerEventType.Exit -> hoveredTile = null
                                    else -> Unit
                                }
                            }
                        }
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
                    val range = tower?.let{config.towerConfig(it).rangeCells} ?: config.towerConfig(type).rangeCells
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

                // 6b. Prévia de mouse hover para PC (rota, alcance de torre ou mira sutil)
                val hTile = hoveredTile
                if (hTile != null) {
                    val alreadySelectedPreview = selection is TileSelection.BlockPreview && selection.preview.pos == hTile
                    val alreadySelectedSlot = selection is TileSelection.TowerSlot && selection.pos == hTile
                    if (!alreadySelectedPreview && hoverBlockPreview != null) {
                        if (hoverBlockPreview.isValid && hoverBlockPreview.previewPath.size >= 2) {
                            drawPathRibbon(
                                path = hoverBlockPreview.previewPath,
                                cellW = cellW,
                                cellH = cellH,
                                color = CyanAccent.copy(alpha = 0.52f),
                                animPhase = animPhase,
                                isPreview = true,
                            )
                        }
                        drawPreviewBlock(hTile, hoverBlockPreview.isValid, cellW, cellH)
                    } else if (
                        !alreadySelectedSlot &&
                        state.phase == GamePhase.PLANNING &&
                        placementTool == PlacementTool.TOWER &&
                        (hTile in config.towerSlots || hTile in state.placedBlocks) &&
                        state.towers.none { it.pos == hTile }
                    ) {
                        val center = cellCenter(hTile, cellW, cellH)
                        val accent = towerColor(null, isEmpty = false, type = chosenTower)
                        val range = config.towerConfig(chosenTower).rangeCells
                        val rx = range * cellW
                        val ry = range * cellH
                        val corner = Offset(center.x - rx, center.y - ry)
                        val area = Size(rx * 2f, ry * 2f)
                        drawOval(color = accent.copy(alpha = 0.10f), topLeft = corner, size = area)
                        drawOval(
                            color = accent.copy(alpha = 0.65f),
                            topLeft = corner,
                            size = area,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), animPhase * 18f),
                            ),
                        )
                    }
                    // Destaque de mira sob o cursor do mouse
                    val pad = 2.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.34f),
                        topLeft = Offset(hTile.col * cellW + pad, hTile.row * cellH + pad),
                        size = Size(cellW - pad * 2f, cellH - pad * 2f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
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

                // Expanding support wave uses the exact simulated radius, before tower sprites.
                state.towers.filter { (it.type == TowerType.BOITATA || it.type == TowerType.CAIPORA) && it.pulseAgeSec >= 0f }.forEach { t ->
                    val fraction = (t.pulseAgeSec/config.boitataExpansionSec).coerceIn(0f,1f)
                    val radius = config.towerConfig(t).rangeCells * fraction
                    val center = cellCenter(t.pos,cellW,cellH)
                    val size = Size(2*radius*cellW,2*radius*cellH)
                    val corner = center-Offset(size.width/2,size.height/2)
                    drawOval((if(t.type==TowerType.CAIPORA) Color(0xFF89E843) else Color(0xFFFFA63B)).copy(alpha=(1f-fraction)*.55f),corner,size,style=Stroke(7.dp.toPx()))
                    drawOval((if(t.type==TowerType.CAIPORA) Color(0xFFD6FF90) else Color(0xFFFFE47D)).copy(alpha=(1f-fraction)*.85f),corner,size,style=Stroke(2.dp.toPx()))
                }
                state.burnZones.forEach{ zone->
                    val size=Size(zone.radius*2*cellW,zone.radius*2*cellH)
                    val center=Offset((zone.col+.5f)*cellW,(zone.row+.5f)*cellH)
                    val corner=center-Offset(size.width/2,size.height/2)
                    drawOval(Color(0xFFFF9D39).copy(alpha=(zone.remainingSec/2f)*.23f),corner,size)
                    drawOval(Color(0xFFFFC46B).copy(alpha=.75f),corner,size,style=Stroke(2.dp.toPx()))
                }
                // 8. Torres construídas
                state.towers.forEach { tower ->
                    val isSelected = selection is TileSelection.TowerSlot && selection.pos == tower.pos
                    drawTower(tower, isSelected, cellW, cellH, towerAtlas, tower.pos in state.placedBlocks)
                }

                // 9. Inimigos seguindo exatamente state.activePath
                state.activeEnemies.forEach { enemy ->
                    val (ec, er) = GameEngine.positionAlongPath(state.activePath, enemy.pathProgress)
                    val cx = (ec + 0.5f) * cellW
                    val cy = (er + 0.5f) * cellH
                    val boxSize = cell * if (enemy.kind == com.example.game.EnemyKind.BOSS) 0.68f else if (enemy.kind == com.example.game.EnemyKind.MID_BOSS) 0.56f else 0.54f
                    val hpFrac = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)

                    val forward = GameEngine.positionAlongPath(state.activePath, enemy.pathProgress + 0.10f)
                    val backward = GameEngine.positionAlongPath(state.activePath, (enemy.pathProgress - 0.10f).coerceAtLeast(0f))
                    val facing = if (forward.first < ec || backward.first > ec) -1f else 1f
                    val spriteCol = when(enemy.kind) {
                        com.example.game.EnemyKind.BATEDOR -> 0
                        com.example.game.EnemyKind.RAIDER -> 1
                        com.example.game.EnemyKind.CAPANGA -> 2
                        com.example.game.EnemyKind.RUNNER -> 3
                        com.example.game.EnemyKind.VETERANO -> 4
                        else -> -1
                    }
                    if(spriteCol >= 0) {
                        val frame = ((state.elapsedTimeSec * 5f + enemy.pathProgress * 2f).toInt() % 2)
                        val spriteHeight = (boxSize*1.52f).toInt().coerceAtLeast(1)
                        val spriteWidth = (spriteHeight*96/112).coerceAtLeast(1)
                        val center = Offset(cx,cy)
                        drawOval(Color(0xFF6A5032).copy(alpha=.36f),Offset(cx-spriteWidth*.36f,cy+spriteHeight*.35f),Size(spriteWidth*.72f,spriteHeight*.13f))
                        scale(scaleX=facing, scaleY=1f, pivot=center) {
                            drawImage(raiderAtlas, srcOffset=IntOffset(spriteCol*96,frame*112), srcSize=IntSize(96,112),
                                dstOffset=IntOffset((cx-spriteWidth/2f).toInt(),(cy-spriteHeight*.55f).toInt()),
                                dstSize=IntSize(spriteWidth,spriteHeight),
                                alpha=if(enemy.hitFlashSec>0f) .72f else 1f)
                        }
                    } else drawRaider(Offset(cx, cy), boxSize, enemy.id, enemy.hitFlashSec > 0f, (state.elapsedTimeSec % 1f), enemy.kind, facing)

                    if (state.waveNumber >= 20 && enemy.kind in setOf(com.example.game.EnemyKind.ARMORED,com.example.game.EnemyKind.ROBOT,com.example.game.EnemyKind.MECHA)) {
                        drawCircle(Color(0xFFFFD37A),boxSize*.60f,Offset(cx,cy),style=Stroke(1.5.dp.toPx()))
                    }
                    if(enemy.armorWeakeningPercent>0) {
                        drawCircle(Color(0xFF7DE943),boxSize*.70f,Offset(cx,cy),style=Stroke(2.2.dp.toPx()))
                    }
                    if(state.towers.any{it.type==TowerType.CARCARA && enemy.id in it.markedEnemyIds}) {
                        val mark=Offset(cx,cy-boxSize*.68f)
                        val arm=boxSize*.18f
                        drawCircle(Color(0xFF4FEDFF),arm,mark,style=Stroke(2.dp.toPx()))
                        drawLine(Color(0xFFB8FCFF),mark-Offset(arm*1.4f,0f),mark+Offset(arm*1.4f,0f),strokeWidth=1.5.dp.toPx())
                        drawLine(Color(0xFFB8FCFF),mark-Offset(0f,arm*1.4f),mark+Offset(0f,arm*1.4f),strokeWidth=1.5.dp.toPx())
                    }
                    if(enemy.shieldHp>0f) {
                        drawCircle(Color(0xFF6AE4FF).copy(alpha=.65f),boxSize*.84f,Offset(cx,cy),style=Stroke(2.4.dp.toPx()))
                        drawLine(Color(0xFF79E5F9),Offset(cx-boxSize*.40f,cy-boxSize*.74f),Offset(cx-boxSize*.40f+boxSize*.80f*(enemy.shieldHp/enemy.maxShieldHp).coerceIn(0f,1f),cy-boxSize*.74f),strokeWidth=3.dp.toPx())
                    }
                    if(enemy.burnDps>0)drawCircle(Color(0xFFFF9C31).copy(alpha=.75f),boxSize*.72f,Offset(cx,cy),style=Stroke(2.dp.toPx()))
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
                    val barTop = cy - boxSize * .91f - barH - 2.dp.toPx()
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
                    if (proj.towerType == TowerType.IMPACT) {
                        val from = Offset((proj.fromCol+0.5f)*cellW,(proj.fromRow+0.5f)*cellH)
                        val to = Offset((proj.toCol+0.5f)*cellW,(proj.toRow+0.5f+if(proj.hit) 0f else 0.25f)*cellH)
                        val glow = (1f-proj.progress).coerceIn(0f,1f)
                        drawLine(Color(0xFFFFB326).copy(alpha=glow*0.65f),from,to,strokeWidth=7.dp.toPx(),cap=StrokeCap.Round)
                        drawLine(Color(0xFFFFE5A2).copy(alpha=glow),from,to,strokeWidth=2.5.dp.toPx(),cap=StrokeCap.Round)
                        return@forEach
                    }
                    val color = if(proj.critical) Color(0xFF5EEBFF) else towerColor(proj.upgrade, isEmpty = false, type = proj.towerType)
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
                val center = Offset(left+cellW/2f,top+cellH/2f)
                val isSelected = pos == selectedSlot
                val isTarget = placementTool == PlacementTool.TOWER &&
                    state.phase == GamePhase.PLANNING && state.towers.none { it.pos == pos }
                val span = minOf(cellW, cellH)
                val marker = span * if (isSelected || isTarget) .48f else .32f
                val empty = state.towers.none { it.pos == pos }
                if (empty) {
                    val posCorner = center - Offset(marker/2,marker/2)
                    drawRoundRect(Color(0xFF7B6347).copy(alpha=if(isTarget) .82f else .36f),posCorner,
                        Size(marker,marker),CornerRadius(marker*.16f))
                    drawRoundRect(if(isTarget||isSelected) CyanAccent else Color(0xFFBD9766),posCorner,
                        Size(marker,marker),CornerRadius(marker*.16f),style=Stroke(width=if(isSelected)2.dp.toPx() else 1.dp.toPx()))
                    val arm = marker*.23f
                    val color = if(isTarget||isSelected) CyanAccent else Color(0xFFEFD5A4)
                    drawLine(color,center-Offset(arm,0f),center+Offset(arm,0f),strokeWidth=2.dp.toPx(),cap=StrokeCap.Round)
                    drawLine(color,center-Offset(0f,arm),center+Offset(0f,arm),strokeWidth=2.dp.toPx(),cap=StrokeCap.Round)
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

internal fun DrawScope.drawTower(
    tower: Tower,
    isSelected: Boolean,
    cellW: Float,
    cellH: Float,
    atlas: ImageBitmap? = null,
    onRoof: Boolean = false,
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

    if(atlas != null && !tower.legacyVigia) {
        val spriteSize = (cell * if(onRoof) .70f else .94f).toInt().coerceAtLeast(1)
        val onRoofOffset = if(onRoof) cell * if(tower.pos.row==0) .12f else .55f else 0f
        val topLeft = IntOffset((center.x-spriteSize/2f).toInt(),(center.y-spriteSize/2f-onRoofOffset).toInt())
        val tile = 160
        // Fixed cradle direction matches the approved reference. Shot effects continue to follow
        // the engine's actual projectile data independently of this decorative sprite.
        drawImage(atlas,srcOffset=IntOffset((tower.level.coerceIn(1,4)-1)*tile,tower.type.ordinal*tile),
            srcSize=IntSize(tile,tile),dstOffset=topLeft,dstSize=IntSize(spriteSize,spriteSize))
        if (tower.firePulse > 0f) {
            drawCircle(accent.copy(alpha=tower.firePulse.coerceIn(0f,1f)*.32f),cell*.36f,
                center-Offset(0f,onRoofOffset),style=Stroke(2.dp.toPx()))
        }
        return
    }
    if (tower.type == TowerType.BASIC) {
        drawParabelo(center, cell, tower)
        return
    }
    if (tower.type == TowerType.IMPACT) {
        drawSolar(center, cell, tower)
        return
    }

    if (tower.type == TowerType.WATCH && !tower.legacyVigia) {
        drawCostureira(center, cell, tower)
        return
    }

    if (tower.type == TowerType.BOITATA) {
        drawBoitata(center, cell, tower)
        return
    }

    if (tower.type == TowerType.CAIPORA) {
        drawCaipora(center, cell, tower)
        return
    }

    if (tower.type == TowerType.CARCARA) {
        drawCarcara(center, cell, tower)
        return
    }

    if (tower.type == TowerType.IMPIEDOSO) {
        drawImpiedoso(center, cell, tower)
        return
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

/** Game-sized rendering based on the approved V2 fictional tower sheet. */
private fun DrawScope.drawParabelo(center: Offset, cell: Float, tower: Tower) {
    val level = tower.level.coerceIn(1,4)
    val span = cell * 0.78f
    fun p(x: Float, y: Float) = center + Offset(x * span,y * span)
    fun rect(color: Color,x:Float,y:Float,w:Float,h:Float,r:Float=0.04f) =
        drawRoundRect(color,p(x,y),Size(span*w,span*h),CornerRadius(span*r,span*r))
    val dark = Color(0xFF302B2C)
    val brass = Color(0xFFDB9C3D)
    val cyan = Color(0xFF4DE5DE)
    val amber = Color(0xFFFFB82E)
    val trim = if (level >= 2) brass else Color(0xFF936442)
    val shell = when(level) { 3 -> Color(0xFF308D89); 4 -> Color(0xFFC95735); else -> Color(0xFF484249) }
    drawOval(Color(0xFF372921).copy(alpha=0.55f),p(-0.40f,0.16f),Size(span*0.84f,span*0.26f))
    rect(Color(0xFF77513A),-0.29f,0.21f,0.62f,0.20f)
    rect(Color(0xFFC19B66),-0.29f,0.18f,0.62f,0.17f)
    if(level >= 3) rect(if(level==4) cyan else Color(0xFF2D847F),-0.22f,0.29f,0.47f,0.05f)
    val wood = Path().apply {
        moveTo(p(-0.13f,0.21f).x,p(-0.13f,0.21f).y)
        lineTo(p(0.19f,0.21f).x,p(0.19f,0.21f).y)
        lineTo(p(0.31f,-0.14f).x,p(0.31f,-0.14f).y)
        lineTo(p(0.02f,-0.18f).x,p(0.02f,-0.18f).y)
        close()
    }
    drawPath(wood,Color(0xFF713C28))
    drawLine(Color(0xFFC88B4F),p(-0.08f,0.17f),p(0.13f,-0.10f),strokeWidth=span*0.035f)
    val star = p(0.13f,0.08f)
    repeat(4){ index ->
        val angle = index * Math.PI/4
        val off = Offset(kotlin.math.cos(angle).toFloat(),kotlin.math.sin(angle).toFloat())*span*0.075f
        drawLine(Color(0xFFE4AC58),star-off,star+off,strokeWidth=span*0.016f)
    }
    rotate(tower.aimAngleDeg + 180f, center) {
        rect(dark,-0.47f,-0.35f,0.79f,0.32f)
        rect(Color(0xFF5E5553),-0.46f,-0.34f,0.42f,0.27f)
        rect(trim,-0.05f,-0.36f,0.45f,0.36f)
        rect(shell,-0.015f,-0.33f,0.38f,0.30f)
        if(level >= 2) rect(if(level==3) Color(0xFFC97542) else brass,-0.25f,-0.34f,0.06f,0.29f)
        drawOval(dark,p(-0.52f,-0.34f),Size(span*0.17f,span*0.29f))
        drawOval(if(level==4) cyan else amber,p(-0.50f,-0.31f),Size(span*0.12f,span*0.23f))
        if(level >= 2) repeat(if(level==2) 2 else 3) { index -> drawCircle(amber,span*0.041f,p(0.05f+index*0.10f,-0.17f)) }
        drawCircle(cyan,span*0.03f,p(0.34f,-0.24f))
        if(tower.firePulse>0f) drawCircle((if(level==4) cyan else amber).copy(alpha=tower.firePulse*0.45f),span*0.13f,p(-0.55f,-0.2f))
    }
}

/** Distinct golden fictional solar emitter based on the approved art. */
private fun DrawScope.drawSolar(center: Offset, cell: Float, tower: Tower) {
    val level=tower.level.coerceIn(1,4)
    val span=cell*0.80f
    fun p(x:Float,y:Float)=center+Offset(x*span,y*span)
    fun rect(c:Color,x:Float,y:Float,w:Float,h:Float,r:Float=0.04f)=
        drawRoundRect(c,p(x,y),Size(w*span,h*span),CornerRadius(r*span))
    val wood=Color(0xFF82432C)
    val gold=Color(0xFFE3A337)
    val teal=Color(0xFF258E8B)
    val amber=Color(0xFFFFC638)
    drawOval(Color(0xFF3A3026).copy(alpha=.55f),p(-.44f,.15f),Size(span*.88f,span*.32f))
    rect(Color(0xFFA87C55),-.31f,.20f,.62f,.18f,.08f)
    rect(Color(0xFF6D4731),-.12f,.00f,.24f,.23f)
    if(level>=3)rect(if(level==4)Color(0xFF6DEAE5)else teal,-.22f,.29f,.44f,.06f)
    rotate(tower.aimAngleDeg+180f,center) {
        val stock=Path().apply{
            moveTo(p(-.07f,-.16f).x,p(-.07f,-.16f).y);lineTo(p(.26f,-.16f).x,p(.26f,-.16f).y)
            quadraticBezierTo(p(.52f,-.43f).x,p(.52f,-.43f).y,p(.53f,-.24f).x,p(.53f,-.24f).y)
            quadraticBezierTo(p(.40f,-.08f).x,p(.40f,-.08f).y,p(.47f,.04f).x,p(.47f,.04f).y)
            lineTo(p(-.07f,.04f).x,p(-.07f,.04f).y);close()
        }
        drawPath(stock,wood)
        drawLine(Color(0xFFDE9C5B),p(.07f,-.12f),p(.39f,-.17f),strokeWidth=span*.035f)
        rect(Color(0xFF71482A),-.49f,-.31f,.49f,.24f)
        rect(amber,-.48f,-.28f,.47f,.17f)
        rect(Color(0xFFFFE8A3),-.46f,-.26f,.37f,.035f)
        rect(if(level>=3)teal else if(level==2)Color(0xFFB86939)else gold,-.12f,-.32f,.09f,.27f)
        rect(gold,-.045f,-.36f,.31f,.36f,.07f)
        rect(if(level==4)wood else Color(0xFFE4AE51),-.01f,-.32f,.24f,.25f,.05f)
        val sun=p(.11f,-.20f)
        drawCircle(amber,span*.055f,sun)
        repeat(if(level>=2)8 else 6){ i -> val a=i*2*Math.PI/(if(level>=2)8 else 6)
            val v=Offset(kotlin.math.cos(a).toFloat(),kotlin.math.sin(a).toFloat())
            drawLine(Color(0xFFFFE1A2),sun+v*span*.07f,sun+v*span*.115f,strokeWidth=span*.018f)
        }
        if(level>=3)drawCircle(teal,span*.035f,p(.21f,-.10f))
        drawOval(Color(0xFF8F5523),p(-.53f,-.32f),Size(span*.14f,span*.25f))
        drawOval(amber,p(-.51f,-.29f),Size(span*.10f,span*.19f))
        if(tower.firePulse>0f)drawCircle(amber.copy(alpha=tower.firePulse*.5f),span*.13f,p(-.53f,-.20f))
    }
}

/** Approved V2 fictional rapid-attack tower game pictogram. */
private fun DrawScope.drawCostureira(center: Offset, cell: Float, tower: Tower) {
    val level=tower.level.coerceIn(1,4)
    val span=cell*.82f
    fun p(x:Float,y:Float)=center+Offset(x*span,y*span)
    fun rect(c:Color,x:Float,y:Float,w:Float,h:Float,r:Float=.03f)=drawRoundRect(c,p(x,y),Size(w*span,h*span),CornerRadius(r*span))
    val dark=Color(0xFF3F393A);val gold=Color(0xFFD99E44);val teal=Color(0xFF267B77);val amber=Color(0xFFFFB83A)
    val shell=when(level){3->teal;4->Color(0xFFBA5139);else->dark}
    drawOval(Color(0xFF3D3027).copy(alpha=.5f),p(-.46f,.20f),Size(span*.92f,span*.24f))
    rect(Color(0xFF77513C),-.43f,.22f,.86f,.15f)
    rect(Color(0xFFCEAB7A),-.40f,.19f,.80f,.09f)
    val stand=Path().apply{moveTo(p(-.18f,.25f).x,p(-.18f,.25f).y);lineTo(p(0f,-.05f).x,p(0f,-.05f).y);lineTo(p(.18f,.25f).x,p(.18f,.25f).y);close()}
    drawPath(stand,Color(0xFF834A2F));drawPath(stand,gold,style=Stroke(span*.027f))
    repeat(3){i->rect(if(level==4)Color(0xFF59E5DF)else teal,-.33f+i*.27f,.28f,.16f,.045f)}
    rotate(tower.aimAngleDeg+180f,center) {
        val fin=Path().apply{
            moveTo(p(-.14f,-.18f).x,p(-.14f,-.18f).y)
            quadraticBezierTo(p(.13f,-.27f).x,p(.13f,-.27f).y,p(.28f,-.46f).x,p(.28f,-.46f).y)
            quadraticBezierTo(p(.51f,-.57f).x,p(.51f,-.57f).y,p(.53f,-.37f).x,p(.53f,-.37f).y)
            lineTo(p(.41f,-.29f).x,p(.41f,-.29f).y)
            lineTo(p(.36f,-.34f).x,p(.36f,-.34f).y)
            quadraticBezierTo(p(.25f,-.41f).x,p(.25f,-.41f).y,p(.17f,-.17f).x,p(.17f,-.17f).y);close()
        }
        drawPath(fin,teal);drawPath(fin,gold,style=Stroke(span*.02f))
        val pod=Path().apply {
            moveTo(p(-.47f,-.24f).x,p(-.47f,-.24f).y)
            lineTo(p(.36f,-.24f).x,p(.36f,-.24f).y)
            lineTo(p(.46f,-.11f).x,p(.46f,-.11f).y)
            lineTo(p(.35f,.03f).x,p(.35f,.03f).y)
            lineTo(p(-.47f,.03f).x,p(-.47f,.03f).y);close()
        }
        drawPath(pod,shell);drawPath(pod,dark,style=Stroke(span*.035f))
        drawLine(gold,p(-.30f,-.06f),p(.33f,-.06f),strokeWidth=span*.025f)
        rect(if(level>=2)Color(0xFFBF693F)else dark,-.31f,-.25f,.08f,.30f)
        drawOval(dark,p(-.56f,-.26f),Size(span*.20f,span*.31f))
        drawOval(amber,p(-.54f,-.22f),Size(span*.14f,span*.23f))
        if(level>=2)repeat(if(level==2)2 else 3){i->drawCircle(amber,span*.034f,p(-.12f+i*.12f,-.14f))}
        if(tower.firePulse>0f)drawCircle(amber.copy(alpha=tower.firePulse*.5f),span*.13f,p(-.55f,-.11f))
    }
}

/** Approved Boitatá V2 spirit orb in its wooden/copper cradle. */
private fun DrawScope.drawBoitata(center: Offset, cell: Float, tower: Tower) {
    val level=tower.level.coerceIn(1,4)
    val span=cell*.84f
    fun p(x:Float,y:Float)=center+Offset(x*span,y*span)
    fun rect(c:Color,x:Float,y:Float,w:Float,h:Float,r:Float=.04f)=drawRoundRect(c,p(x,y),Size(w*span,h*span),CornerRadius(r*span))
    val gold=Color(0xFFCE8B35);val cyan=Color(0xFF62E5DD)
    val cradle=when(level){1->Color(0xFF604638);2->Color(0xFFB96F2C);3->Color(0xFF28857F);else->Color(0xFFB44A32)}
    drawOval(Color(0xFF4B352D).copy(alpha=.50f),p(-.39f,.19f),Size(span*.79f,span*.25f))
    rect(Color(0xFF996B41),-.27f,.22f,.54f,.18f)
    rect(Color(0xFFCFB17F),-.27f,.18f,.54f,.12f)
    rect(Color(0xFF82482F),-.15f,-.05f,.30f,.28f)
    if(level>=3)rect(if(level==4)cyan else Color(0xFF247E79),-.20f,.30f,.40f,.05f)
    val holder=Path().apply{
        moveTo(p(-.34f,-.25f).x,p(-.34f,-.25f).y)
        quadraticBezierTo(p(-.43f,.09f).x,p(-.43f,.09f).y,p(0f,.14f).x,p(0f,.14f).y)
        quadraticBezierTo(p(.43f,.09f).x,p(.43f,.09f).y,p(.34f,-.25f).x,p(.34f,-.25f).y)
        lineTo(p(.22f,-.24f).x,p(.22f,-.24f).y)
        quadraticBezierTo(p(.27f,-.01f).x,p(.27f,-.01f).y,p(0f,.01f).x,p(0f,.01f).y)
        quadraticBezierTo(p(-.27f,-.01f).x,p(-.27f,-.01f).y,p(-.22f,-.24f).x,p(-.22f,-.24f).y);close()
    }
    drawPath(holder,cradle);drawPath(holder,gold,style=Stroke(span*.025f))
    drawCircle(if(level>=3)cyan else gold,span*.06f,p(0f,.07f))
    val flame=Path().apply{
        moveTo(p(0f,-.06f).x,p(0f,-.06f).y)
        cubicTo(p(-.33f,-.10f).x,p(-.33f,-.10f).y,p(-.22f,-.40f).x,p(-.22f,-.40f).y,p(.02f,-.49f).x,p(.02f,-.49f).y)
        quadraticBezierTo(p(.15f,-.57f).x,p(.15f,-.57f).y,p(.08f,-.67f).x,p(.08f,-.67f).y)
        cubicTo(p(.34f,-.51f).x,p(.34f,-.51f).y,p(.07f,-.39f).x,p(.07f,-.39f).y,p(.21f,-.30f).x,p(.21f,-.30f).y)
        quadraticBezierTo(p(.32f,-.08f).x,p(.32f,-.08f).y,p(0f,-.06f).x,p(0f,-.06f).y);close()
    }
    drawCircle(Color(0xFFFFB732).copy(alpha=.2f),span*.31f,p(0f,-.28f))
    drawPath(flame,Color(0xFFF47721))
    drawCircle(Color(0xFFFFCC38),span*.15f,p(0f,-.25f))
    drawCircle(Color(0xFFFFF0A1),span*.078f,p(-.035f,-.23f))
}

/** Approved green crystal and branch-cradle support pictogram. */
private fun DrawScope.drawCaipora(center:Offset,cell:Float,tower:Tower) {
    val level=tower.level.coerceIn(1,4)
    val span=cell*.83f
    fun p(x:Float,y:Float)=center+Offset(x*span,y*span)
    fun rect(c:Color,x:Float,y:Float,w:Float,h:Float,r:Float=.04f)=drawRoundRect(c,p(x,y),Size(w*span,h*span),CornerRadius(r*span))
    val wood=Color(0xFF814B30);val gold=Color(0xFFD59743);val green=Color(0xFF5FD82D)
    val shell=when(level){3->Color(0xFF247D70);4->Color(0xFF226544);else->wood}
    drawOval(Color(0xFF4C392B).copy(alpha=.5f),p(-.43f,.19f),Size(span*.84f,span*.25f))
    rect(Color(0xFFA67A4F),-.30f,.21f,.60f,.16f);rect(shell,-.22f,-.05f,.44f,.29f)
    rect(gold,-.25f,-.08f,.50f,.09f)
    if(level>=3)rect(if(level==4)Color(0xFF63E6BF)else green,-.20f,.28f,.40f,.05f)
    for(side in listOf(-1f,1f)){
        val branch=Path().apply{moveTo(p(.13f*side,-.05f).x,p(.13f*side,-.05f).y)
            quadraticBezierTo(p(.44f*side,-.12f).x,p(.44f*side,-.12f).y,p(.32f*side,-.35f).x,p(.32f*side,-.35f).y)
            lineTo(p(.37f*side,-.48f).x,p(.37f*side,-.48f).y)}
        drawPath(branch,wood,style=Stroke(span*.085f,cap=StrokeCap.Round))
        drawPath(branch,gold.copy(alpha=.6f),style=Stroke(span*.022f,cap=StrokeCap.Round))
        drawOval(Color(0xFF759D37),p(.37f*side-.055f,-.50f),Size(span*.12f,span*.12f))
        if(level>=2)drawOval(green,p(.29f*side-.045f,-.37f),Size(span*.11f,span*.07f))
    }
    val scale=.11f+.035f*level
    val crystal=Path().apply{moveTo(p(0f,-.35f-scale).x,p(0f,-.35f-scale).y)
        quadraticBezierTo(p(scale*1.05f,-.37f).x,p(scale*1.05f,-.37f).y,p(0f,-.19f).x,p(0f,-.19f).y)
        quadraticBezierTo(p(-scale*1.05f,-.37f).x,p(-scale*1.05f,-.37f).y,p(0f,-.35f-scale).x,p(0f,-.35f-scale).y);close()}
    drawCircle(green.copy(alpha=.23f),span*(scale+.09f),p(0f,-.33f));drawPath(crystal,green);drawPath(crystal,Color(0xFFD5FF8C),style=Stroke(span*.018f))
    drawLine(Color(0xFFEDFFB2),p(0f,-.35f-scale),p(0f,-.19f),strokeWidth=span*.018f)
    drawCircle(green,span*.045f,p(0f,-.03f))
}

/** Approved raptor-statue fantasy support, not an attack tower. */
private fun DrawScope.drawCarcara(center:Offset,cell:Float,tower:Tower){
    val level=tower.level.coerceIn(1,4);val span=cell*.80f
    fun p(x:Float,y:Float)=center+Offset(x*span,y*span)
    fun rect(c:Color,x:Float,y:Float,w:Float,h:Float,r:Float=.04f)=drawRoundRect(c,p(x,y),Size(w*span,h*span),CornerRadius(r*span))
    val gold=Color(0xFFD99A39);val cyan=Color(0xFF50DFFD);val wood=Color(0xFF7D4730)
    val wing=when(level){1->wood;2->Color(0xFFC58634);3->Color(0xFF237F82);else->Color(0xFF3F5BB6)}
    drawOval(Color(0xFF453329).copy(alpha=.48f),p(-.40f,.19f),Size(span*.81f,span*.24f))
    rect(Color(0xFFA7784D),-.30f,.22f,.60f,.17f);rect(wood,-.13f,-.03f,.26f,.28f)
    if(level>=2)rect(cyan,-.23f,.30f,.46f,.05f)
    for(side in listOf(-1f,1f)){
        val wingPath=Path().apply{
            moveTo(p(0f,.05f).x,p(0f,.05f).y)
            quadraticBezierTo(p(side*.48f,.04f).x,p(side*.48f,.04f).y,p(side*.43f,-.40f).x,p(side*.43f,-.40f).y)
            quadraticBezierTo(p(side*.31f,-.17f).x,p(side*.31f,-.17f).y,p(0f,-.08f).x,p(0f,-.08f).y);close()}
        drawPath(wingPath,wing);drawPath(wingPath,gold,style=Stroke(span*.024f))
        if(level>=3)drawLine(gold,p(side*.08f,-.01f),p(side*.32f,-.17f),strokeWidth=span*.027f)
    }
    drawOval(Color(0xFF594335),p(-.19f,-.34f),Size(span*.40f,span*.31f))
    drawOval(Color(0xFFFFE0B2),p(-.10f,-.29f),Size(span*.27f,span*.23f))
    val beak=Path().apply{moveTo(p(.11f,-.29f).x,p(.11f,-.29f).y);lineTo(p(.30f,-.24f).x,p(.30f,-.24f).y);lineTo(p(.13f,-.19f).x,p(.13f,-.19f).y);close()}
    drawPath(beak,gold)
    drawCircle(cyan,span*.037f,p(.10f,-.235f));drawCircle(gold,span*.105f,p(0f,-.03f))
    drawCircle(cyan,span*.075f,p(0f,-.03f))
    if(tower.markedEnemyIds.isNotEmpty())drawCircle(cyan.copy(alpha=.5f),span*.22f,p(0f,-.03f),style=Stroke(span*.026f))
}

/** Fictional premium solar emitter pictogram with the approved teal/orange design. */
private fun DrawScope.drawImpiedoso(center:Offset,cell:Float,tower:Tower){
    val level=tower.level.coerceIn(1,4);val span=cell*.88f
    fun p(x:Float,y:Float)=center+Offset(x*span,y*span)
    fun rect(c:Color,x:Float,y:Float,w:Float,h:Float,r:Float=.045f)=drawRoundRect(c,p(x,y),Size(w*span,h*span),CornerRadius(r*span))
    val gold=Color(0xFFDBA144);val dark=Color(0xFF41383B);val teal=Color(0xFF297A78)
    val orange=Color(0xFFFF9C31);val shell=if(level==4)Color(0xFFB54C33)else teal
    drawOval(Color(0xFF493229).copy(alpha=.5f),p(-.46f,.18f),Size(span*.92f,span*.28f))
    rect(Color(0xFFA77B53),-.36f,.22f,.72f,.17f);rect(dark,-.27f,.08f,.54f,.20f)
    if(level==4)rect(Color(0xFF4BE5DF),-.26f,.30f,.52f,.05f)
    rotate(tower.aimAngleDeg+180f,center){
        rect(dark,-.47f,-.38f,.90f,.23f);rect(dark,-.37f,.02f,.80f,.22f)
        rect(shell,-.29f,-.35f,.67f,.16f);rect(teal,-.30f,.05f,.68f,.15f)
        rect(if(level>=2)gold else Color(0xFF956047),-.40f,-.37f,.09f,.58f)
        rect(Color(0xFF713C27),-.20f,-.15f,.48f,.19f)
        drawLine(orange,p(-.16f,-.11f),p(.24f,.01f),strokeWidth=span*.045f,cap=StrokeCap.Round)
        drawLine(Color(0xFFFFDD67),p(-.16f,.01f),p(.24f,-.11f),strokeWidth=span*.040f,cap=StrokeCap.Round)
        drawOval(dark,p(-.56f,-.38f),Size(span*.22f,span*.36f))
        drawOval(gold,p(-.54f,-.35f),Size(span*.18f,span*.30f))
        drawOval(Color(0xFFFFD759),p(-.52f,-.32f),Size(span*.13f,span*.24f))
        if(level>=2)rect(gold,-.10f,-.35f,.30f,.04f)
        if(level>=3)repeat(3){i->drawCircle(orange,span*.034f,p(.01f+i*.11f,-.27f))}
        if(tower.firePulse>0f)drawCircle(orange.copy(alpha=tower.firePulse*.5f),span*.22f,p(-.51f,-.20f))
    }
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
    type == TowerType.BOITATA -> Color(0xFFFFB849)
    type == TowerType.CAIPORA -> Color(0xFF80E342)
    type == TowerType.CARCARA -> Color(0xFF5BDCF7)
    type == TowerType.IMPIEDOSO -> Color(0xFFFF9B38)
    else -> BlueTower
}
