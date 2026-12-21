package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.game.TowerType

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val config = viewModel.config
    var showRestartDialog by remember { mutableStateOf(false) }
    var placementTool by rememberSaveable { mutableStateOf(PlacementTool.NONE) }
    var placementHint by rememberSaveable { mutableStateOf<String?>(null) }
    var chosenTower by rememberSaveable { mutableStateOf(TowerType.BASIC) }
    fun resetTools() {
        placementTool = PlacementTool.NONE
        chosenTower = TowerType.BASIC
        placementHint = null
    }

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
        resetTools()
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("gameplay_full_stage"),
        ) {
            val handleTileTap: (com.example.game.GridPos) -> Unit = { tile ->
                val target = fieldTap(
                    phase = state.phase,
                    tool = placementTool,
                    towerSlot = tile in config.towerSlots,
                    occupiedByTower = state.towers.any { it.pos == tile },
                )
                when (target) {
                    FieldTap.INSPECT, FieldTap.PREVIEW -> {
                        placementHint = null
                        viewModel.onTileTapped(tile)
                    }
                    FieldTap.CHOOSE_TOOL, FieldTap.WRONG_TILE -> {
                        viewModel.onClearSelection()
                        placementHint = when (placementTool) {
                            PlacementTool.NONE -> "Escolha Bloco ou uma defesa na faixa abaixo."
                            PlacementTool.BLOCK -> "Essa base é reservada às torres. Escolha outra casa."
                            PlacementTool.TOWER -> "A torre só encaixa numa base marcada com +."
                        }
                    }
                    FieldTap.IGNORE -> Unit
                }
            }

            val wideFooter = maxWidth >= 840.dp
            val statusWidth = (maxWidth * 0.29f).coerceIn(240.dp, 320.dp)

            val statusBar: @Composable () -> Unit = {
                FieldHud(
                    state = state,
                    config = config,
                    onOpenStory = { storyScene = 0 },
                    onRestart = { showRestartDialog = true },
                )
            }
            val toolsBar: @Composable () -> Unit = {
                FieldControls(
                    state = state,
                    config = config,
                    tool = placementTool,
                    chosenTower = chosenTower,
                    hint = placementHint,
                    onTool = { selected ->
                        viewModel.onClearSelection()
                        placementHint = null
                        placementTool = if (placementTool == selected) PlacementTool.NONE else selected
                    },
                    onSelectTower = { selected ->
                        viewModel.onClearSelection()
                        placementHint = null
                        val alreadySelected = placementTool == PlacementTool.TOWER && chosenTower == selected
                        chosenTower = selected
                        placementTool = if (alreadySelected) PlacementTool.NONE else PlacementTool.TOWER
                    },
                    onPlaceBlock = viewModel::onPlaceBlock,
                    onBuildTower = { viewModel.onBuildTower(it, chosenTower) },
                    onUpgrade = viewModel::onUpgradeTower,
                    onStart = { resetTools(); viewModel.onStartWave() },
                    onUndo = { placementHint = null; viewModel.onUndo() },
                    onRetry = { resetTools(); viewModel.onRetryWave() },
                    onSpeed = viewModel::onToggleSpeed,
                )
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                BoardSection(
                    state = state,
                    config = config,
                    modifier = Modifier.weight(1f),
                    placementTool = placementTool,
                    chosenTower = chosenTower,
                    onTileTapped = handleTileTap,
                )
                val footer = Modifier.fillMaxWidth().testTag("gameplay_bottom_hud")
                if (wideFooter) {
                    Row(
                        modifier = footer,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(statusWidth)) { statusBar() }
                        Box(Modifier.weight(1f)) { toolsBar() }
                    }
                } else {
                    Column(footer, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        statusBar()
                        toolsBar()
                    }
                }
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
            onRetryWave = { resetTools(); viewModel.onRetryWave() },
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
