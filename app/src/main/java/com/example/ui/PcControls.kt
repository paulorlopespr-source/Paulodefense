package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.GridPos
import com.example.game.TileSelection
import com.example.game.Tower
import com.example.game.TowerType
import com.example.game.TowerUpgrade
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberPath
import com.example.ui.theme.BlueTower
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintShield
import com.example.ui.theme.RoseEnemy
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate950
import java.util.Locale

private val PcCardBg = Color(0xFF422C22)
private val PcCardDeep = Color(0xFF2F211B)
private val PcBorder = Color(0xFF7A593E)
private val PcKeycapBg = Color(0xFF231814)

@Composable
internal fun PcTopBar(
    state: GameState,
    config: GameConfig,
    onSpeed: () -> Unit,
    onOpenStory: () -> Unit,
    onRestart: () -> Unit,
) {
    val pos = config.campaignPosition(state.waveNumber)
    val boss = config.bossName(state.waveNumber)
    Surface(
        color = PcCardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PcBorder),
        modifier = Modifier.fillMaxWidth().testTag("pc_top_bar"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = "SERTÃO DE FERRO",
                    color = AmberLight,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = "Fase ${pos.stage}/${config.stageCount} · Onda ${pos.wave}/${pos.waveCount}",
                    color = Slate100,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.testTag("hud_wave"),
                    maxLines = 1,
                )
            }

            if (boss != null) {
                PcTagBadge("CHEFE: $boss", RoseEnemy)
            } else if (state.waveNumber >= 36) {
                PcTagBadge("Blindagem + Escudo", CyanAccent)
            } else if (state.waveNumber >= 20) {
                PcTagBadge("Blindagem", AmberPath)
            }

            Spacer(Modifier.weight(1f))

            PcStatPill(
                icon = Icons.Rounded.Favorite,
                label = "Cisterna",
                value = "${state.coreHp}${if (state.reinforcementChargeAvailable) "+1" else ""}",
                color = if (state.reinforcementChargeAvailable) MintShield else RoseEnemy,
                tag = "hud_hp",
            )
            PcStatPill(
                icon = Icons.Rounded.MonetizationOn,
                label = "Moedas",
                value = "${state.coins}",
                color = AmberLight,
                tag = "hud_coins",
            )
            PcStatPill(
                icon = Icons.Rounded.GridView,
                label = "Blocos",
                value = "${state.blocksRemaining}",
                color = CyanAccent,
                tag = "hud_blocks",
            )
            PcStatPill(
                icon = Icons.Rounded.Route,
                label = "Rota",
                value = "${state.pathSteps}",
                color = Slate100,
                tag = "hud_route_steps",
            )

            OutlinedButton(
                onClick = onSpeed,
                modifier = Modifier.heightIn(min = 48.dp).testTag("speed_toggle_button"),
                border = BorderStroke(1.dp, if (state.isFastSpeed) AmberPath else PcBorder),
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
                Icon(
                    Icons.Rounded.FastForward,
                    contentDescription = "Velocidade",
                    tint = if (state.isFastSpeed) AmberLight else Slate100,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (state.isFastSpeed) "2×" else "1×", color = if (state.isFastSpeed) AmberLight else Slate100)
                Spacer(Modifier.width(5.dp))
                Keycap("F")
            }

            TextButton(
                onClick = onOpenStory,
                enabled = state.phase != GamePhase.WAVE_RUNNING,
                modifier = Modifier.heightIn(min = 48.dp).testTag("story_button"),
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
                Icon(
                    Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = if (state.phase == GamePhase.WAVE_RUNNING) Slate300 else AmberLight,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Cordel",
                    color = if (state.phase == GamePhase.WAVE_RUNNING) Slate300 else AmberLight,
                )
            }

            IconButton(
                onClick = onRestart,
                modifier = Modifier.testTag("restart_button"),
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "Nova partida",
                    tint = Slate300,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PcTagBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PcStatPill(icon: ImageVector, label: String, value: String, color: Color, tag: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(PcCardDeep)
            .border(1.dp, PcBorder.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(15.dp))
        Text(value, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Keycap(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(PcKeycapBg)
            .border(1.dp, PcBorder.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Slate300, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
internal fun PcSidePanel(
    width: Dp,
    state: GameState,
    config: GameConfig,
    tool: PlacementTool,
    chosenTower: TowerType,
    hint: String?,
    onTool: (PlacementTool) -> Unit,
    onSelectTower: (TowerType) -> Unit,
    onPlaceBlock: (GridPos) -> Unit,
    onBuildTower: (GridPos) -> Unit,
    onUpgrade: (GridPos, TowerUpgrade) -> Unit,
    onLevel: (GridPos) -> Unit,
    onStart: () -> Unit,
    onUndo: () -> Unit,
    onRetry: () -> Unit,
) {
    val preview = (state.selection as? TileSelection.BlockPreview)?.preview
    val slot = (state.selection as? TileSelection.TowerSlot)?.pos
    val selectedSpec = config.towerConfig(chosenTower)
    val selectedTower = state.towers.firstOrNull { it.pos == slot }
    val editable = state.phase == GamePhase.PLANNING
    val placePreview = tool == PlacementTool.BLOCK && preview != null && preview.isValid
    val buyPreview = tool == PlacementTool.TOWER && slot != null && selectedTower == null

    Surface(
        color = PcCardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PcBorder),
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .testTag("pc_side_panel"),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Conteúdo rolável: Bloco + Arsenal + Inspetor
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 1. Arsenal e Bloco
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PcCardDeep)
                        .border(1.dp, PcBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                        .testTag("arsenal_strip"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "CONSTRUÇÃO & ARSENAL",
                        color = Slate300,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )

                    PcBlockCard(
                        blocksRemaining = state.blocksRemaining,
                        selected = tool == PlacementTool.BLOCK,
                        enabled = editable && (state.blocksRemaining > 0 || tool == PlacementTool.BLOCK),
                        onClick = { onTool(PlacementTool.BLOCK) },
                    )

                    val types = TowerType.entries
                    types.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            pair.forEach { type ->
                                val idx = types.indexOf(type) + 1
                                val spec = config.towerConfig(type)
                                val unlocked = config.towerUnlocked(type, state.waveNumber)
                                val selected = tool == PlacementTool.TOWER && chosenTower == type
                                val enabled = editable && unlocked && (state.coins >= spec.costCoins || selected)
                                PcTowerCard(
                                    modifier = Modifier.weight(1f),
                                    type = type,
                                    name = if (type == TowerType.IMPACT) "Papo Solar" else spec.label,
                                    detail = if (unlocked) "${spec.costCoins} moedas" else "Onda 30",
                                    hotkey = "$idx",
                                    selected = selected,
                                    enabled = enabled,
                                    locked = !unlocked,
                                    onClick = { onSelectTower(type) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // 2. Inspetor / Dica contextual / Melhorias
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PcCardDeep)
                        .border(1.dp, PcBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        if (state.phase == GamePhase.WAVE_RUNNING) "COMBATE EM ANDAMENTO" else "INSPETOR TÁTICO",
                        color = if (state.phase == GamePhase.WAVE_RUNNING) AmberLight else Slate300,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )

                    if (state.phase == GamePhase.WAVE_RUNNING) {
                        val remaining = state.pendingEnemies.size + state.activeEnemies.size
                        val total = state.totalWaveEnemies.coerceAtLeast(1)
                        val progress = ((total - remaining).toFloat() / total).coerceIn(0f, 1f)
                        Text(
                            "Restam $remaining de ${state.totalWaveEnemies} inimigos",
                            color = AmberLight,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = AmberPath,
                            trackColor = PcKeycapBg,
                        )
                        if (selectedTower != null) {
                            PcWeaponInspector(state, config, selectedTower, selectedTower.type, onLevel)
                        }
                    } else {
                        val engineStatus = state.statusMessage?.takeUnless {
                            it == "Toque numa casa para testar um bloco ou num espaço de torre."
                        }
                        val statusText = hint ?: when {
                            tool == PlacementTool.NONE && config.bossName(state.waveNumber) != null ->
                                "Chefe: ${config.bossName(state.waveNumber)}"
                            preview != null && preview.isValid && state.blocksRemaining <= 0 ->
                                "Sem blocos neste turno."
                            preview != null && preview.isValid && preview.lengthDelta > 0 ->
                                "Prévia azul: ${preview.previewPath.size - 1} passos (+${preview.lengthDelta}). Clique em Colocar ou pressione Enter."
                            preview != null && preview.isValid ->
                                "Prévia azul: ${preview.previewPath.size - 1} passos. Clique em Colocar ou teste outra casa."
                            preview != null ->
                                engineStatus ?: preview.invalidReason ?: "O bloco fecharia a última passagem."
                            buyPreview && state.coins < selectedSpec.costCoins ->
                                "Saldo insuficiente. ${selectedSpec.label} custa ${selectedSpec.costCoins} moedas."
                            buyPreview ->
                                "${selectedSpec.label}: ${selectedSpec.costCoins} moedas."
                            selectedTower != null && !selectedTower.legacyVigia ->
                                "${config.towerConfig(selectedTower).label} · nível ${selectedTower.level}/4"
                            selectedTower != null ->
                                selectedTower.upgrade?.let { config.upgradeConfig(it).label }
                                    ?.let { "Torre com $it. Os outros ramos estão bloqueados." }
                                    ?: "Escolha uma melhoria para a torre."
                            engineStatus != null -> engineStatus
                            tool == PlacementTool.BLOCK ->
                                "Passe o mouse e clique numa casa da rota. ${config.nextBlockLabel(state.waveNumber)}"
                            tool == PlacementTool.TOWER ->
                                "Passe o mouse para ver o alcance e clique num + ou casa."
                            else ->
                                "Escolha Bloco (B) ou uma defesa (1–7) ao lado."
                        }
                        Text(statusText, color = Slate100, style = MaterialTheme.typography.bodySmall)

                        if ((selectedTower != null && !selectedTower.legacyVigia) ||
                            (selectedTower == null && tool == PlacementTool.TOWER)
                        ) {
                            PcWeaponInspector(state, config, selectedTower, selectedTower?.type ?: chosenTower, onLevel)
                        } else if (selectedTower != null && selectedTower.upgrade == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                TowerUpgrade.entries.forEach { upgrade ->
                                    val spec = config.upgradeConfig(upgrade)
                                    OutlinedButton(
                                        onClick = { onUpgrade(selectedTower.pos, upgrade) },
                                        enabled = state.coins >= spec.costCoins,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("upgrade_${upgrade.name.lowercase()}_button"),
                                        border = BorderStroke(1.dp, towerColor(upgrade, false)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text("${spec.label} · ${spec.costCoins} moedas", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Ações principais fixas na base da coluna direita
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PcCardDeep)
                    .border(1.dp, PcBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when {
                    state.phase == GamePhase.WAVE_RUNNING -> {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("retry_wave_button"),
                            border = BorderStroke(1.dp, PcBorder),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Repetir onda")
                            Spacer(Modifier.width(6.dp))
                            Keycap("R")
                        }
                    }
                    placePreview && preview != null && state.blocksRemaining > 0 -> {
                        PcPrimaryButton("Colocar bloco", "confirm_place_block_button", CyanAccent, "Enter") {
                            onPlaceBlock(preview.pos)
                        }
                    }
                    buyPreview && slot != null && state.coins >= selectedSpec.costCoins -> {
                        PcPrimaryButton("Comprar torre", "build_tower_button", BlueTower, "Enter") {
                            onBuildTower(slot)
                        }
                    }
                    else -> {
                        PcPrimaryButton("Iniciar onda", "start_wave_button", AmberPath, "Espaço", isPlay = true, onClick = onStart)
                    }
                }

                if (editable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = onUndo,
                            enabled = state.canUndo,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("undo_button"),
                            border = BorderStroke(1.dp, PcBorder.copy(alpha = if (state.canUndo) 1f else 0.4f)),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Desfazer última ação do turno",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Desfazer", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(4.dp))
                            Keycap("Z")
                        }
                        if (state.checkpoint?.waveNumber == state.waveNumber) {
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("retry_wave_button"),
                                border = BorderStroke(1.dp, PcBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Repetir", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(4.dp))
                                Keycap("R")
                            }
                        }
                    }
                }

                Text(
                    "B Bloco · 1–7 Torres · Z Desfazer · Espaço Onda · F Velocidade · Esc Limpar",
                    color = Slate300.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun PcPrimaryButton(
    label: String,
    tag: String,
    color: Color,
    hotkey: String,
    isPlay: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Slate950),
    ) {
        Icon(if (isPlay) Icons.Rounded.PlayArrow else Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Slate950.copy(alpha = 0.16f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(hotkey, color = Slate950, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PcBlockCard(
    blocksRemaining: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) CyanAccent else PcBorder.copy(alpha = if (enabled) 0.75f else 0.35f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (selected) CyanAccent.copy(alpha = 0.18f) else PcCardBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("tool_block"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Rounded.GridView,
                contentDescription = "Bloco",
                tint = if (enabled) CyanAccent else Slate300.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Bloco de desvio",
                    color = if (enabled) Slate100 else Slate300.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                Text(
                    "$blocksRemaining disp.",
                    color = if (enabled) CyanAccent else Slate300.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
            Keycap("B")
        }
    }
}

@Composable
private fun PcTowerCard(
    modifier: Modifier = Modifier,
    type: TowerType,
    name: String,
    detail: String,
    hotkey: String,
    selected: Boolean,
    enabled: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
) {
    val accent = towerColor(null, isEmpty = false, type = type)
    val borderColor = if (selected) accent else PcBorder.copy(alpha = if (enabled) 0.7f else 0.3f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (selected) accent.copy(alpha = 0.2f) else PcCardBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier.heightIn(min = 56.dp).testTag("tool_tower_${type.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Canvas(Modifier.size(24.dp)) {
                    drawTower(Tower("icon", GridPos(0, 0), type = type), false, size.width, size.height)
                }
                if (locked) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Bloqueado", tint = Slate300, modifier = Modifier.size(14.dp))
                } else {
                    Keycap(hotkey)
                }
            }
            Text(
                name,
                color = if (enabled) Slate100 else Slate300.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                color = if (enabled) AmberLight else Slate300.copy(alpha = 0.5f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PcWeaponInspector(
    state: GameState,
    config: GameConfig,
    tower: Tower?,
    type: TowerType,
    onLevel: (GridPos) -> Unit,
) {
    val level = tower?.level ?: 1
    val stats = tower?.let { config.towerConfig(it) } ?: config.towerConfig(type, level)
    val effectiveDamage = if (tower?.upgrade == TowerUpgrade.DAMAGE) stats.damage * config.damageUpgradeMultiplier else stats.damage
    val next = tower?.let { config.nextLevelCost(it) }
    val nextStats = if (next != null) config.towerConfig(type, level + 1) else null
    val fmt = { n: Float -> "%.2f".format(Locale.ROOT, n).replace('.', ',') }
    val summary = when (type) {
        TowerType.IMPIEDOSO ->
            "Impiedoso N$level · Dano ${stats.damage.toInt()} · Área ${fmt(config.impiedosoArea(level))} · Queima ${config.impiedosoBurn(level)}/s · ${fmt(stats.fireIntervalSec)}s · ${stats.accuracy}% precisão"
        TowerType.CARCARA ->
            "Carcará N$level · ${config.carcaraMarkCount(level)} alvo(s) · ${config.carcaraCritChance(level)}% crítico · +50% dano · Área ${fmt(stats.rangeCells)}"
        TowerType.CAIPORA ->
            "Caipora N$level · Enfraquece ${config.caiporaWeakening(level)}% da blindagem / 2,5s · Área ${fmt(stats.rangeCells)} · Pulso 3s · Precisão N/A"
        TowerType.BOITATA ->
            "Boitatá N$level · Lentidão 30% / 2s · Área ${fmt(stats.rangeCells)} · Pulso a cada 3s · Precisão N/A"
        else ->
            "${stats.label} N$level · Dano ${effectiveDamage.toInt()} · ${fmt(stats.fireIntervalSec)}s (${fmt(1f / stats.fireIntervalSec)}/s) · Alcance ${fmt(stats.rangeCells)} · Precisão ${stats.accuracy}%"
    }
    Column(
        modifier = Modifier.fillMaxWidth().testTag("parabelo_stats"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(summary, color = AmberLight, style = MaterialTheme.typography.labelMedium)
        if (tower != null && next != null && nextStats != null) {
            val locked = state.phase != GamePhase.PLANNING || tower.lastLevelWave == state.waveNumber
            val tag = when (type) {
                TowerType.BASIC -> "parabelo_level_button"
                TowerType.IMPACT -> "solar_level_button"
                TowerType.WATCH -> "costureira_level_button"
                TowerType.BOITATA -> "boitata_level_button"
                TowerType.CAIPORA -> "caipora_level_button"
                TowerType.CARCARA -> "carcara_level_button"
                TowerType.IMPIEDOSO -> "impiedoso_level_button"
            }
            val label = when {
                locked -> "Próxima onda"
                type == TowerType.IMPIEDOSO -> "Subir N${level + 1} · $next moedas (+Área ${fmt(config.impiedosoArea(level + 1))})"
                type == TowerType.CARCARA -> "Subir N${level + 1} · $next moedas (${config.carcaraMarkCount(level + 1)} alvos)"
                type == TowerType.CAIPORA -> "Subir N${level + 1} · $next moedas (${config.caiporaWeakening(level + 1)}%)"
                type == TowerType.BOITATA -> "Subir N${level + 1} · $next moedas (Área ${fmt(nextStats.rangeCells)})"
                else -> "Subir N${level + 1} · $next moedas (+${(nextStats.damage - stats.damage).toInt()} dano)"
            }
            Button(
                onClick = { onLevel(tower.pos) },
                enabled = !locked && state.coins >= next,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag),
                colors = ButtonDefaults.buttonColors(containerColor = AmberPath, contentColor = Slate950),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
            }
        } else if (tower != null && level == 4) {
            Text("NÍVEL MÁXIMO", color = MintShield, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        } else if (tower == null) {
            Text("Custo: ${stats.costCoins} moedas", color = Slate300, style = MaterialTheme.typography.labelMedium)
        }
    }
}
