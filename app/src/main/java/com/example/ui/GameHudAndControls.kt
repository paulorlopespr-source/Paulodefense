package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

@Composable
fun TopHudBar(
    state: GameState,
    config: GameConfig,
    onRequestRestart: () -> Unit,
    onOpenStory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Slate850,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate700),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = Slate900,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("hud_wave"),
                ) {
                    Text(
                        text = "Onda ${state.waveNumber}/${config.totalWaves}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate100,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                TextButton(
                    onClick = onOpenStory,
                    enabled = state.phase != GamePhase.WAVE_RUNNING,
                    modifier = Modifier.testTag("story_button"),
                ) {
                    Text("Cordel", color = AmberLight)
                }

                IconButton(
                    onClick = onRequestRestart,
                    modifier = Modifier.testTag("restart_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Nova partida",
                        tint = Slate300,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudStatPill(
                    icon = Icons.Rounded.Favorite,
                    value = if (state.reinforcementChargeAvailable) "${state.coreHp}+1" else "${state.coreHp}",
                    tint = if (state.reinforcementChargeAvailable) MintShield else RoseEnemy,
                    contentDesc = "Água da cisterna ${state.coreHp}" +
                        if (state.reinforcementChargeAvailable) ", reforço ativo" else "",
                    testTag = "hud_hp",
                )
                HudStatPill(
                    icon = Icons.Rounded.MonetizationOn,
                    value = "${state.coins}",
                    tint = AmberLight,
                    contentDesc = "${state.coins} moedas",
                    testTag = "hud_coins",
                )
                HudStatPill(
                    icon = Icons.Rounded.GridView,
                    value = "${state.blocksRemaining}",
                    tint = CyanAccent,
                    contentDesc = "${state.blocksRemaining} blocos",
                    testTag = "hud_blocks",
                )
            }
        }
    }
}

@Composable
private fun HudStatPill(
    icon: ImageVector,
    value: String,
    tint: Color,
    contentDesc: String,
    testTag: String,
) {
    Surface(
        color = Slate900.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun InspectorPanel(
    state: GameState,
    config: GameConfig,
    onPlaceBlock: (GridPos) -> Unit,
    onBuildTower: (GridPos) -> Unit,
    onUpgradeTower: (GridPos, TowerUpgrade) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Slate850,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Slate700),
    ) {
        AnimatedContent(
            targetState = Pair(state.phase == GamePhase.WAVE_RUNNING, state.selection),
            label = "inspector_content",
        ) { (isRunning, selection) ->
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    isRunning -> {
                        val remaining = state.pendingEnemies.size + state.activeEnemies.size
                        Text(
                            text = "Combate em andamento",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberLight,
                        )
                        SummaryRow("Restam", "$remaining/${state.totalWaveEnemies}", Slate100)
                        SummaryRow("Derrubados", "${state.waveDefeatedCount} (+${state.waveKillCoinsEarned})", AmberLight)
                        SummaryRow("Escaparam", "${state.waveLeakedCount}", RoseEnemy)

                        val shieldText = when {
                            state.reinforcementChargeAvailable -> "Reforço da base: pronto (-1 dano no próximo vazamento)."
                            state.reinforcementUsedThisWave -> "Reforço da base: já usado nesta onda."
                            else -> "Toque numa torre para ver o alcance. Tabuleiro bloqueado."
                        }
                        Text(
                            text = shieldText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.reinforcementChargeAvailable) MintShield else Slate400,
                        )
                    }

                    selection is TileSelection.BlockPreview -> {
                        val preview = selection.preview
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (preview.isValid) Icons.Rounded.GridView else Icons.Rounded.Block,
                                contentDescription = null,
                                tint = if (preview.isValid) CyanAccent else RedInvalid,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (preview.isValid) {
                                    val deltaText = if (preview.lengthDelta >= 0) "+${preview.lengthDelta}" else "${preview.lengthDelta}"
                                    "Prévia ($deltaText casas)"
                                } else {
                                    "Encaixe inválido"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (preview.isValid) Slate100 else RoseEnemy,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = if (preview.isValid) {
                                "A nova rota aparece tracejada em azul no tabuleiro. Toque novamente ou confirme abaixo."
                            } else {
                                preview.invalidReason ?: "Fecha a última passagem até o núcleo."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate300,
                        )

                        val canPlace = preview.isValid && state.blocksRemaining > 0
                        Button(
                            onClick = { onPlaceBlock(preview.pos) },
                            enabled = canPlace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_place_block_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = Slate950,
                                disabledContainerColor = Slate800,
                                disabledContentColor = Slate400,
                            ),
                        ) {
                            Text(
                                text = when {
                                    !preview.isValid -> "Inválido (não gasta)"
                                    state.blocksRemaining <= 0 -> "Sem blocos"
                                    else -> "Colocar bloco"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }

                    selection is TileSelection.TowerSlot -> {
                        val tower = state.towers.firstOrNull { it.pos == selection.pos }
                        if (tower == null) {
                            val canAfford = state.coins >= config.towerCostCoins
                            Text(
                                text = "Torre básica",
                                style = MaterialTheme.typography.titleSmall,
                                color = BlueTower,
                            )
                            SummaryRow("Dano", "${config.towerBaseDamage.toInt()}")
                            SummaryRow("Alcance", "${config.towerRangeCells} casas")
                            SummaryRow("Custo", "${config.towerCostCoins} moedas", AmberLight)

                            Button(
                                onClick = { onBuildTower(selection.pos) },
                                enabled = canAfford,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("build_tower_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BlueTower,
                                    contentColor = Slate950,
                                    disabledContainerColor = Slate800,
                                    disabledContentColor = Slate400,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (canAfford) "Comprar torre" else "Saldo insuficiente",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            }
                        } else if (tower.upgrade != null) {
                            val chosen = config.upgradeConfig(tower.upgrade)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = towerColor(tower.upgrade, isEmpty = false),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Torre com ${chosen.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = towerColor(tower.upgrade, isEmpty = false),
                                )
                            }
                            Text(
                                text = chosen.detailEffect,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate100,
                            )
                            Text(
                                text = "Outros dois ramos bloqueados nesta torre.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        } else {
                            Text(
                                text = "Melhorar torre (escolha 1)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Slate100,
                            )
                            listOf(
                                TowerUpgrade.DAMAGE to OrangeDamage,
                                TowerUpgrade.SLOW to CyanAccent,
                                TowerUpgrade.REINFORCEMENT to MintShield,
                            ).forEach { (upgrade, accent) ->
                                val spec = config.upgradeConfig(upgrade)
                                val canAfford = state.coins >= spec.costCoins
                                val tag = when (upgrade) {
                                    TowerUpgrade.DAMAGE -> "upgrade_damage_button"
                                    TowerUpgrade.SLOW -> "upgrade_slow_button"
                                    TowerUpgrade.REINFORCEMENT -> "upgrade_reinforcement_button"
                                }
                                Surface(
                                    onClick = { if (canAfford) onUpgradeTower(tower.pos, upgrade) },
                                    enabled = canAfford,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag(tag),
                                    color = if (canAfford) accent.copy(alpha = 0.14f) else Slate800,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (canAfford) accent else Slate700,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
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
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (canAfford) Slate100 else Slate400,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = "${spec.costCoins}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (canAfford) AmberLight else Slate400,
                                        )
                                    }
                                }
                            }
                            if (state.hasAnyReinforcementTower) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = MintShield,
                                        modifier = Modifier.size(14.dp),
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

                    else -> {
                        Text(
                            text = "Planejamento",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberLight,
                        )
                        Text(
                            text = state.statusMessage
                                ?: "Toque numa casa para testar um bloco ou num espaço de torre.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate100,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        SummaryRow("Abate", "+${config.killRewardCoins} moedas", AmberLight)
                        SummaryRow("Fim da onda", "+${config.waveClearBonusCoins} moedas", AmberLight)
                        SummaryRow("Rota atual", "${state.pathSteps} casas", CyanAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun PrimaryActionBar(
    state: GameState,
    onUndo: () -> Unit,
    onRetryWave: () -> Unit,
    onStartWave: () -> Unit,
    onToggleSpeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (state.phase == GamePhase.WAVE_RUNNING) {
            OutlinedButton(
                onClick = onToggleSpeed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.isFastSpeed) "Velocidade 2x" else "Velocidade 1x",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }

            Button(
                onClick = onRetryWave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Repetir onda",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        } else {
            Button(
                onClick = onStartWave,
                enabled = state.phase == GamePhase.PLANNING,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("start_wave_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPath,
                    contentColor = Slate950,
                    disabledContainerColor = Slate800,
                    disabledContentColor = Slate400,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Iniciar onda ${state.waveNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = state.canUndo,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("undo_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(1.dp, if (state.canUndo) Slate400 else Slate700),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Desfazer última ação do turno",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Desfazer", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                if (state.checkpoint != null && state.checkpoint.waveNumber == state.waveNumber) {
                    OutlinedButton(
                        onClick = onRetryWave,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("retry_wave_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(1.dp, Slate600),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Repetir onda",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Repetir", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun OutcomeOverlay(
    state: GameState,
    config: GameConfig,
    onAdvanceNextWave: () -> Unit,
    onRetryWave: () -> Unit,
    onRestartGame: () -> Unit,
) {
    if (state.phase != GamePhase.WAVE_CLEAR &&
        state.phase != GamePhase.DEFEAT &&
        state.phase != GamePhase.VICTORY
    ) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950.copy(alpha = 0.72f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("outcome_overlay"),
            color = Slate850,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = when (state.phase) {
                    GamePhase.DEFEAT -> RedInvalid
                    GamePhase.VICTORY -> MintShield
                    else -> AmberPath
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (state.phase) {
                    GamePhase.WAVE_CLEAR -> {
                        val s = state.lastWaveSummary
                        Text(
                            text = "Onda ${state.waveNumber} concluída",
                            style = MaterialTheme.typography.headlineSmall,
                            color = AmberLight,
                        )
                        if (s != null) {
                            SummaryRow("Inimigos derrubados", "${s.defeatedCount} (+${s.killCoinsEarned} moedas)")
                            SummaryRow("Chegaram ao núcleo", "${s.leakedCount} (sem moeda)")
                            SummaryRow("Bônus da onda", "+${s.waveBonusEarned} moedas", AmberLight)
                            SummaryRow("Próximo turno", "+${s.blocksGrantedNext} bloco", CyanAccent)
                            if (s.reinforcementUsed) {
                                SummaryRow("Reforço", "Absorveu 1 de dano", MintShield)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onRetryWave,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("overlay_retry_wave_button"),
                            ) {
                                Text("Repetir", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onAdvanceNextWave,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("next_wave_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberPath,
                                    contentColor = Slate950,
                                ),
                            ) {
                                Text("Onda ${state.waveNumber + 1}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    GamePhase.DEFEAT -> {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = RedInvalid,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = "Cisterna perdida",
                            style = MaterialTheme.typography.headlineSmall,
                            color = RoseEnemy,
                        )
                        Text(
                            text = "O ponto de retorno da onda ${state.waveNumber} está salvo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate300,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = onRestartGame,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("defeat_restart_button"),
                            ) {
                                Text("Recomeçar", color = Slate300)
                            }
                            Button(
                                onClick = onRetryWave,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("defeat_retry_wave_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberPath,
                                    contentColor = Slate950,
                                ),
                            ) {
                                Text("Repetir onda ${state.waveNumber}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    GamePhase.VICTORY -> {
                        Text(
                            text = "Fase vencida!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MintShield,
                        )
                        SummaryRow("Ondas concluídas", "${config.totalWaves}/${config.totalWaves}")
                        SummaryRow("Vida restante", "${state.coreHp}/${state.maxCoreHp}", MintShield)
                        SummaryRow("Moedas sobrando", "${state.coins}", AmberLight)
                        SummaryRow("Torres construídas", "${state.towers.size}")
                        SummaryRow("Tamanho da rota", "${state.pathSteps} casas", CyanAccent)
                        Button(
                            onClick = onRestartGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("victory_restart_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintShield,
                                contentColor = Slate950,
                            ),
                        ) {
                            Text("Jogar novamente", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = Slate100,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Slate300,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun RestartConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate850,
        titleContentColor = Slate100,
        textContentColor = Slate300,
        title = { Text("Nova partida?") },
        text = { Text("Isso zera o tabuleiro, as torres e o progresso salvo neste aparelho.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_restart_dialog_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoseEnemy,
                    contentColor = Slate100,
                ),
            ) {
                Text("Reiniciar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Slate300)
            }
        },
    )
}
