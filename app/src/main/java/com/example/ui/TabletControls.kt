package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.GridPos
import com.example.game.TileSelection
import com.example.game.TowerUpgrade
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberPath
import com.example.ui.theme.BlueTower
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintShield
import com.example.ui.theme.OrangeDamage
import com.example.ui.theme.RedInvalid
import com.example.ui.theme.RoseEnemy
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950

/**
 * Painel lateral dedicado para tablets em paisagem (>= 840dp).
 * Mantém todas as regras, ferramentas, dicas e testTags sem precisar rolar faixas horizontais.
 */
@Composable
internal fun TabletSidePanel(
    state: GameState,
    config: GameConfig,
    tool: PlacementTool,
    hint: String?,
    onTool: (PlacementTool) -> Unit,
    onPlaceBlock: (GridPos) -> Unit,
    onBuildTower: (GridPos) -> Unit,
    onUpgrade: (GridPos, TowerUpgrade) -> Unit,
    onStart: () -> Unit,
    onUndo: () -> Unit,
    onRetry: () -> Unit,
    onSpeed: () -> Unit,
    onOpenStory: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = (state.selection as? TileSelection.BlockPreview)?.preview
    val slot = (state.selection as? TileSelection.TowerSlot)?.pos
    val selectedTower = state.towers.firstOrNull { it.pos == slot }
    val placePreview = tool == PlacementTool.BLOCK && preview != null && preview.isValid
    val buyPreview = tool == PlacementTool.TOWER && slot != null && selectedTower == null

    Column(
        modifier = modifier
            .width(256.dp)
            .fillMaxHeight()
            .testTag("tablet_side_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Cabeçalho e indicadores de recurso
        Surface(
            color = Slate850,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Onda ${state.waveNumber}/${config.totalWaves}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        maxLines = 1,
                        modifier = Modifier.testTag("hud_wave"),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenStory,
                            enabled = state.phase != GamePhase.WAVE_RUNNING,
                            modifier = Modifier.testTag("story_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "Cordel",
                                tint = if (state.phase == GamePhase.WAVE_RUNNING) Slate400 else AmberLight,
                            )
                        }
                        IconButton(
                            onClick = onRestart,
                            modifier = Modifier.testTag("restart_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Nova partida",
                                tint = Slate300,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TabletStatTile(
                        icon = if (state.reinforcementChargeAvailable) Icons.Rounded.Shield else Icons.Rounded.Favorite,
                        label = "Cisterna",
                        value = "${state.coreHp}${if (state.reinforcementChargeAvailable) "+1" else ""}",
                        color = if (state.reinforcementChargeAvailable) MintShield else RoseEnemy,
                        tag = "hud_hp",
                        modifier = Modifier.weight(1f),
                    )
                    TabletStatTile(
                        icon = Icons.Rounded.MonetizationOn,
                        label = "Moedas",
                        value = "${state.coins}",
                        color = AmberLight,
                        tag = "hud_coins",
                        modifier = Modifier.weight(1f),
                    )
                    TabletStatTile(
                        icon = Icons.Rounded.GridView,
                        label = "Blocos",
                        value = "${state.blocksRemaining}",
                        color = CyanAccent,
                        tag = "hud_blocks",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Painel contextual de ferramentas, dicas e melhorias
        Surface(
            color = Slate850,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("field_tool_strip"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.phase == GamePhase.WAVE_RUNNING) {
                    val remaining = state.pendingEnemies.size + state.activeEnemies.size
                    Text(
                        text = "Combate — Onda ${state.waveNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        color = AmberLight,
                    )
                    TabletMetricRow("Restam", "$remaining/${state.totalWaveEnemies}", Slate100)
                    TabletMetricRow("Derrubados", "${state.waveDefeatedCount} (+${state.waveKillCoinsEarned})", MintShield)
                    TabletMetricRow("Chegaram à cisterna", "${state.waveLeakedCount}", RoseEnemy)

                    val shieldText = when {
                        state.reinforcementChargeAvailable -> "Reforço da base pronto (-1 dano no próximo vazamento)."
                        state.reinforcementUsedThisWave -> "Reforço já usado nesta onda."
                        else -> "Toque numa torre para conferir o alcance."
                    }
                    Text(
                        text = shieldText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.reinforcementChargeAvailable) MintShield else Slate300,
                    )
                } else {
                    // Ferramentas principais lado a lado com folga para toque em tablet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = tool == PlacementTool.BLOCK,
                            onClick = { onTool(PlacementTool.BLOCK) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tool_block"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text("Bloco", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccent,
                                selectedLeadingIconColor = CyanAccent,
                            ),
                        )
                        FilterChip(
                            selected = tool == PlacementTool.TOWER,
                            onClick = { onTool(PlacementTool.TOWER) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tool_tower"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text("Torre", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BlueTower.copy(alpha = 0.22f),
                                selectedLabelColor = BlueTower,
                                selectedLeadingIconColor = BlueTower,
                            ),
                        )
                    }

                    val engineStatus = state.statusMessage?.takeUnless {
                        it == "Toque numa casa para testar um bloco ou num espaço de torre."
                    }
                    val label = hint ?: when {
                        preview != null && preview.isValid && state.blocksRemaining <= 0 -> "Sem blocos neste turno."
                        preview != null && preview.isValid && preview.lengthDelta > 0 ->
                            "Prévia azul: ${preview.previewPath.size - 1} passos (+${preview.lengthDelta}). Toque em Colocar."
                        preview != null && preview.isValid ->
                            "Prévia azul: ${preview.previewPath.size - 1} passos. Toque em Colocar ou teste outra casa."
                        preview != null -> engineStatus ?: preview.invalidReason ?: "O bloco fecharia a última passagem."
                        buyPreview && state.coins < config.towerCostCoins ->
                            "Saldo insuficiente. A torre custa ${config.towerCostCoins} moedas."
                        buyPreview -> "Torre básica: ${config.towerCostCoins} moedas."
                        selectedTower != null -> selectedTower.upgrade?.let { config.upgradeConfig(it).label }
                            ?.let { "Torre com $it. Os outros ramos estão bloqueados." }
                            ?: "Escolha 1 melhoria para esta torre."
                        engineStatus != null -> engineStatus
                        tool == PlacementTool.BLOCK -> "Toque numa casa da rota para ver a prévia azul."
                        tool == PlacementTool.TOWER -> "Toque numa base marcada com + para construir."
                        else -> "Rota atual: ${state.pathSteps} passos. Escolha Bloco ou Torre."
                    }

                    Surface(
                        color = Slate900.copy(alpha = 0.72f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (preview != null && !preview.isValid) RoseEnemy else Slate300,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    when {
                        buyPreview -> {
                            TabletMetricRow("Dano base", "${config.towerBaseDamage.toInt()}", Slate100)
                            TabletMetricRow("Alcance", "${config.towerRangeCells} casas", CyanAccent)
                            TabletMetricRow("Custo", "${config.towerCostCoins} moedas", AmberLight)
                        }
                        selectedTower != null && selectedTower.upgrade == null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TowerUpgrade.entries.forEach { upgrade ->
                                    val spec = config.upgradeConfig(upgrade)
                                    val canAfford = state.coins >= spec.costCoins
                                    val accent = when (upgrade) {
                                        TowerUpgrade.DAMAGE -> OrangeDamage
                                        TowerUpgrade.SLOW -> CyanAccent
                                        TowerUpgrade.REINFORCEMENT -> MintShield
                                    }
                                    Surface(
                                        onClick = { if (canAfford) onUpgrade(selectedTower.pos, upgrade) },
                                        enabled = canAfford,
                                        color = if (canAfford) accent.copy(alpha = 0.14f) else Slate800,
                                        shape = MaterialTheme.shapes.medium,
                                        border = BorderStroke(1.dp, if (canAfford) accent else Slate700),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("upgrade_${upgrade.name.lowercase()}_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = spec.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (canAfford) accent else Slate400,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = spec.shortEffect,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (canAfford) Slate100 else Slate400,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = "${spec.costCoins}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (canAfford) AmberLight else Slate400,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                if (state.hasAnyReinforcementTower) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = MintShield,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Reforço já ativo (1× por onda).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MintShield,
                                        )
                                    }
                                }
                            }
                        }
                        selectedTower != null && selectedTower.upgrade != null -> {
                            val chosen = config.upgradeConfig(selectedTower.upgrade)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = towerColor(selectedTower.upgrade, isEmpty = false),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = chosen.detailEffect,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate100,
                                )
                            }
                        }
                        else -> {
                            TabletMetricRow("Rota atual", "${state.pathSteps} passos", AmberLight)
                            TabletMetricRow("Por abate", "+${config.killRewardCoins} moedas", Slate300)
                            TabletMetricRow("Fim da onda", "+${config.waveClearBonusCoins} moedas", Slate300)
                        }
                    }
                }
            }
        }

        // 3. Ações principais grandes no canto inferior direito
        Surface(
            color = Slate850,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.phase == GamePhase.WAVE_RUNNING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSpeed,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("speed_toggle_button"),
                            border = BorderStroke(1.dp, if (state.isFastSpeed) CyanAccent else Slate600),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (state.isFastSpeed) CyanAccent else Slate100,
                            ),
                        ) {
                            Icon(
                                imageVector = if (state.isFastSpeed) Icons.Rounded.FastForward else Icons.Rounded.Speed,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.isFastSpeed) "2×" else "1×")
                        }
                        Button(
                            onClick = onRetry,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                                .testTag("retry_wave_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Slate700,
                                contentColor = Slate100,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Repetir", maxLines = 1)
                        }
                    }
                } else {
                    when {
                        placePreview && preview != null && state.blocksRemaining > 0 -> {
                            TabletPrimaryButton("Colocar", "confirm_place_block_button", CyanAccent) {
                                onPlaceBlock(preview.pos)
                            }
                        }
                        buyPreview && slot != null && state.coins >= config.towerCostCoins -> {
                            TabletPrimaryButton("Comprar (${config.towerCostCoins})", "build_tower_button", BlueTower) {
                                onBuildTower(slot)
                            }
                        }
                        else -> {
                            TabletPrimaryButton(
                                label = "Iniciar onda ${state.waveNumber}",
                                tag = "start_wave_button",
                                color = AmberPath,
                                icon = Icons.Rounded.PlayArrow,
                                onClick = onStart,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onUndo,
                            enabled = state.canUndo,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("undo_button"),
                            border = BorderStroke(1.dp, if (state.canUndo) Slate400 else Slate700),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Desfazer última ação do turno",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Desfazer", maxLines = 1)
                        }
                        if (state.checkpoint?.waveNumber == state.waveNumber) {
                            OutlinedButton(
                                onClick = onRetry,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("retry_wave_button"),
                                border = BorderStroke(1.dp, Slate600),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Repetir onda",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Repetir", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletPrimaryButton(
    label: String,
    tag: String,
    color: Color,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(tag),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Slate950),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
    }
}

@Composable
private fun TabletStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Slate900.copy(alpha = 0.8f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TabletMetricRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = Slate300)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold,
        )
    }
}
