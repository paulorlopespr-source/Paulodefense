package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberPath
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintShield
import com.example.ui.theme.RedInvalid
import com.example.ui.theme.RoseEnemy
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950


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
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 480.dp)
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
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (state.phase) {
                    GamePhase.WAVE_CLEAR -> {
                        val s = state.lastWaveSummary
                        val position = config.campaignPosition(state.waveNumber)
                        val next = config.campaignPosition(state.waveNumber + 1)
                        Text(
                            text = if (position.isLastWave) "Fase ${position.stage} vencida!" else "Onda ${position.wave} concluída",
                            style = MaterialTheme.typography.headlineSmall,
                            color = AmberLight,
                        )
                        if (s != null) {
                            SummaryRow("Inimigos derrubados", "${s.defeatedCount} (+${s.killCoinsEarned} moedas)")
                            SummaryRow("Chegaram ao núcleo", "${s.leakedCount} (sem moeda)")
                            SummaryRow("Bônus da onda", "+${s.waveBonusEarned} moedas", AmberLight)
                            SummaryRow("Próximo turno", "+${s.blocksGrantedNext} bloco", CyanAccent)
                            if (position.isLastWave) {
                                val refund = state.towers.sumOf { config.towerConfig(it.type).costCoins +
                                    (it.upgrade?.let { u -> config.upgradeConfig(u).costCoins } ?: 0) }
                                SummaryRow("Novo povoado", "+$refund moedas de reembolso", AmberLight)
                            }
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
                                Text(if (position.isLastWave) "Fase ${next.stage}" else "Onda ${next.wave}", style = MaterialTheme.typography.labelLarge)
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
                            text = "O ponto de retorno da onda ${config.campaignPosition(state.waveNumber).wave} está salvo.",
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
                                Text("Repetir onda ${config.campaignPosition(state.waveNumber).wave}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    GamePhase.VICTORY -> {
                        Text(
                            text = "Primeira temporada vencida!",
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
