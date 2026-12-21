package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.RoseEnemy
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950

@Composable
internal fun FieldHud(
    state: GameState,
    config: GameConfig,
    onOpenStory: () -> Unit,
    onRestart: () -> Unit,
) {
    Surface(color = Slate850, shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Onda ${state.waveNumber}/${config.totalWaves}",
                    Modifier.testTag("hud_wave"), color = Slate100, style = MaterialTheme.typography.labelMedium,
                    maxLines = 1)
                FieldStat(Icons.Rounded.Favorite, "Água da cisterna",
                    "${state.coreHp}${if (state.reinforcementChargeAvailable) "+1" else ""}",
                    if (state.reinforcementChargeAvailable) MintShield else RoseEnemy, "hud_hp")
                FieldStat(Icons.Rounded.MonetizationOn, "Moedas", "${state.coins}", AmberLight, "hud_coins")
                FieldStat(Icons.Rounded.GridView, "Blocos", "${state.blocksRemaining}", CyanAccent, "hud_blocks")
            }
            TextButton(
                onClick = onOpenStory,
                enabled = state.phase != GamePhase.WAVE_RUNNING,
                modifier = Modifier.testTag("story_button"),
                contentPadding = PaddingValues(horizontal = 5.dp),
            ) { Text("Cordel", color = if (state.phase == GamePhase.WAVE_RUNNING) Slate300 else AmberLight) }
            IconButton(onClick = onRestart, modifier = Modifier.testTag("restart_button")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Nova partida", tint = Slate300,
                    modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun FieldStat(icon: ImageVector, label: String, value: String, color: Color, tag: String) {
    Row(Modifier.testTag(tag), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
        Text(value, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
internal fun FieldControls(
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
) {
    val preview = (state.selection as? TileSelection.BlockPreview)?.preview
    val slot = (state.selection as? TileSelection.TowerSlot)?.pos
    val selectedTower = state.towers.firstOrNull { it.pos == slot }
    val placePreview = tool == PlacementTool.BLOCK && preview != null && preview.isValid
    val buyPreview = tool == PlacementTool.TOWER && slot != null && selectedTower == null
    Surface(color = Slate850, shape = MaterialTheme.shapes.medium) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val oneLine = maxWidth >= 520.dp
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 1.dp)
                    .testTag("field_tool_strip"),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                if (state.phase == GamePhase.WAVE_RUNNING) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Restam ${state.pendingEnemies.size + state.activeEnemies.size}/${state.totalWaveEnemies}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(onClick = onSpeed, modifier = Modifier.testTag("speed_toggle_button"),
                            contentPadding = PaddingValues(horizontal = 9.dp)) {
                            Text(if (state.isFastSpeed) "2×" else "1×")
                        }
                        Spacer(Modifier.width(5.dp))
                        TextButton(onClick = onRetry, modifier = Modifier.testTag("retry_wave_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Repetir") }
                    }
                } else if (state.phase == GamePhase.PLANNING) {
                    // The old initial text described tap-first placement; keep actual engine errors/results.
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
                            ?: if (oneLine) "Deslize a faixa para ver as melhorias da torre."
                                else "Escolha uma melhoria para a torre."
                        engineStatus != null -> engineStatus
                        tool == PlacementTool.BLOCK -> "Teste uma casa marcada na rota. Confirme em Colocar."
                        tool == PlacementTool.TOWER -> "Torre: toque numa base marcada com +."
                        else -> "Rota inicial: use Bloco para desviar ou Torre para defender."
                    }
                    if (!oneLine) {
                        FieldHint(label, Modifier.padding(start = 4.dp), maxLines = 2)
                        if (selectedTower != null && selectedTower.upgrade == null) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                FieldUpgrades(state, config, selectedTower.pos, onUpgrade)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            Modifier.weight(if (oneLine) 1.45f else 1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(selected = tool == PlacementTool.BLOCK,
                                onClick = { onTool(PlacementTool.BLOCK) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("tool_block"),
                                label = { Text("Bloco") })
                            FilterChip(selected = tool == PlacementTool.TOWER,
                                onClick = { onTool(PlacementTool.TOWER) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("tool_tower"),
                                label = { Text("Torre") })
                            IconButton(onClick = onUndo, enabled = state.canUndo,
                                modifier = Modifier.testTag("undo_button")) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Desfazer última ação do turno",
                                    modifier = Modifier.size(19.dp))
                            }
                            if (state.checkpoint?.waveNumber == state.waveNumber) {
                                TextButton(onClick = onRetry, modifier = Modifier.testTag("retry_wave_button"),
                                    contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Repetir") }
                            }
                            if (oneLine && selectedTower != null && selectedTower.upgrade == null) {
                                FieldUpgrades(state, config, selectedTower.pos, onUpgrade)
                            }
                        }
                        if (oneLine) FieldHint(label, Modifier.weight(1f), maxLines = 2)
                        when {
                            placePreview && preview != null && state.blocksRemaining > 0 ->
                                FieldButton("Colocar", "confirm_place_block_button", CyanAccent, true) {
                                    onPlaceBlock(preview.pos)
                                }
                            buyPreview && slot != null && state.coins >= config.towerCostCoins ->
                                FieldButton("Comprar", "build_tower_button", BlueTower, true) {
                                    onBuildTower(slot)
                                }
                            else -> FieldButton("Iniciar onda", "start_wave_button", AmberPath, true, onStart)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldHint(label: String, modifier: Modifier, maxLines: Int) {
    Text(
        label, color = Slate300, style = MaterialTheme.typography.labelMedium,
        modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FieldUpgrades(
    state: GameState,
    config: GameConfig,
    pos: GridPos,
    onUpgrade: (GridPos, TowerUpgrade) -> Unit,
) {
    TowerUpgrade.entries.forEach { upgrade ->
        val spec = config.upgradeConfig(upgrade)
        TextButton(
            onClick = { onUpgrade(pos, upgrade) },
            enabled = state.coins >= spec.costCoins,
            modifier = Modifier.testTag("upgrade_${upgrade.name.lowercase()}_button"),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) { Text("${spec.label} · ${spec.costCoins}", maxLines = 1) }
    }
}

@Composable
private fun FieldButton(label: String, tag: String, color: Color, enabled: Boolean, action: () -> Unit) {
    Button(
        onClick = action, enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp).testTag(tag),
        contentPadding = PaddingValues(horizontal = 10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Slate950),
    ) { Text(label, maxLines = 1) }
}
