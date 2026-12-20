package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val config = viewModel.config
    var showRestartDialog by remember { mutableStateOf(false) }

    // Loop de simulação sincronizado com o frame durante o combate
    LaunchedEffect(state.phase) {
        if (state.phase == GamePhase.WAVE_RUNNING) {
            var lastFrameNs = withFrameNanos { it }
            while (true) {
                val nowNs = withFrameNanos { it }
                val dtSec = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNs = nowNs
                viewModel.onStepSimulation(dtSec)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(Slate950, Slate900, Slate850)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Esquerda: tabuleiro horizontal ocupando toda a altura disponível
            BoardSection(
                state = state,
                config = config,
                onTileTapped = viewModel::onTileTapped,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )

            // Direita: painel lateral com HUD, inspetor contextual e controles principais
            Column(
                modifier = Modifier
                    .width(268.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TopHudBar(
                    state = state,
                    config = config,
                    onRequestRestart = { showRestartDialog = true },
                )

                InspectorPanel(
                    state = state,
                    config = config,
                    onPlaceBlock = viewModel::onPlaceBlock,
                    onBuildTower = viewModel::onBuildTower,
                    onUpgradeTower = viewModel::onUpgradeTower,
                    modifier = Modifier.weight(1f),
                )

                PrimaryActionBar(
                    state = state,
                    onUndo = viewModel::onUndo,
                    onRetryWave = viewModel::onRetryWave,
                    onStartWave = viewModel::onStartWave,
                    onToggleSpeed = viewModel::onToggleSpeed,
                )
            }
        }

        OutcomeOverlay(
            state = state,
            config = config,
            onAdvanceNextWave = viewModel::onAdvanceNextWave,
            onRetryWave = viewModel::onRetryWave,
            onRestartGame = viewModel::onRestartGame,
        )

        if (showRestartDialog) {
            RestartConfirmDialog(
                onConfirm = {
                    showRestartDialog = false
                    viewModel.onRestartGame()
                },
                onDismiss = { showRestartDialog = false },
            )
        }
    }
}
