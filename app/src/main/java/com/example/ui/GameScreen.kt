package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.game.GameViewModel

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val config = viewModel.config
    var showRestartDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val storyPrefs = remember(context) { context.getSharedPreferences("sertao_story", 0) }
    // 0 = prólogo, 1/3/6 = interlúdio, null = tabuleiro.
    var storyScene by rememberSaveable {
        mutableStateOf<Int?>(if (storyPrefs.getBoolean("seen_prologue", false)) null else 0)
    }
    var epilogueShownThisRun by rememberSaveable { mutableStateOf(false) }
    val closeStory = {
        if (storyScene == 0) {
            storyPrefs.edit().putBoolean("seen_prologue", true).apply()
        }
        storyScene = null
    }
    val restartGame = {
        epilogueShownThisRun = false
        viewModel.onRestartGame()
    }

    LaunchedEffect(state.phase, state.waveNumber, storyScene) {
        if (state.phase == GamePhase.VICTORY && state.waveNumber == 6 &&
            !epilogueShownThisRun && storyScene == null
        ) {
            epilogueShownThisRun = true
            storyScene = 6
        }
    }

    // Loop de simulação sincronizado com o frame durante o combate
    LaunchedEffect(state.phase, storyScene) {
        if (state.phase == GamePhase.WAVE_RUNNING && storyScene == null) {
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
                    listOf(Color(0xFF463D2B), Color(0xFF29291F), Color(0xFF1E2424))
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
                    onOpenStory = { storyScene = 0 },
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
            onAdvanceNextWave = {
                val nextBeat = storyBeatAfter(state.waveNumber)
                viewModel.onAdvanceNextWave()
                storyScene = nextBeat?.completedWave
            },
            onRetryWave = viewModel::onRetryWave,
            onRestartGame = restartGame,
        )

        storyScene?.let { scene ->
            androidx.compose.runtime.key(scene) {
                StoryPrologue(onClose = closeStory, beat = storyBeatAfter(scene))
            }
        }

        if (showRestartDialog) {
            RestartConfirmDialog(
                onConfirm = {
                    showRestartDialog = false
                    restartGame()
                },
                onDismiss = { showRestartDialog = false },
            )
        }
    }
}
