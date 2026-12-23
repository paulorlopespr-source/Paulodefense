package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.example.game.TileSelection
import com.example.game.TowerType

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val config = viewModel.config.layoutForStage(state.layoutStage)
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
        if (state.phase == GamePhase.VICTORY && state.waveNumber == config.totalWaves &&
            !epilogueShownThisRun && storyScene == null
        ) {
            epilogueShownThisRun = true
            storyScene = config.totalWaves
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

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(storyScene, showRestartDialog) {
        if (storyScene == null && !showRestartDialog) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val selectBlockTool: () -> Unit = {
        viewModel.onClearSelection()
        placementHint = null
        placementTool = if (placementTool == PlacementTool.BLOCK) PlacementTool.NONE else PlacementTool.BLOCK
    }
    val selectTowerTool: (TowerType) -> Unit = { selected ->
        viewModel.onClearSelection()
        placementHint = null
        val alreadySelected = placementTool == PlacementTool.TOWER && chosenTower == selected
        chosenTower = selected
        placementTool = if (alreadySelected) PlacementTool.NONE else PlacementTool.TOWER
    }
    val performPrimaryAction: () -> Unit = {
        val preview = (state.selection as? TileSelection.BlockPreview)?.preview
        val slot = (state.selection as? TileSelection.TowerSlot)?.pos
        val selectedTower = state.towers.firstOrNull { it.pos == slot }
        val selectedSpec = config.towerConfig(chosenTower)
        when {
            state.phase != GamePhase.PLANNING -> Unit
            placementTool == PlacementTool.BLOCK && preview != null && preview.isValid && state.blocksRemaining > 0 ->
                viewModel.onPlaceBlock(preview.pos)
            placementTool == PlacementTool.TOWER && slot != null && selectedTower == null && state.coins >= selectedSpec.costCoins ->
                viewModel.onBuildTower(slot, chosenTower)
            else -> {
                resetTools()
                viewModel.onStartWave()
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
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (showRestartDialog) {
                    if (event.key == Key.Escape) {
                        showRestartDialog = false
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }
                if (storyScene != null) {
                    if (event.key == Key.Escape) {
                        closeStory()
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }
                val types = TowerType.entries
                val towerKeyIndex = when (event.key) {
                    Key.One -> 0
                    Key.Two -> 1
                    Key.Three -> 2
                    Key.Four -> 3
                    Key.Five -> 4
                    Key.Six -> 5
                    Key.Seven -> 6
                    else -> -1
                }
                when {
                    event.key == Key.F -> {
                        viewModel.onToggleSpeed()
                        true
                    }
                    event.key == Key.Escape -> {
                        viewModel.onClearSelection()
                        resetTools()
                        true
                    }
                    event.key == Key.R && (state.phase == GamePhase.WAVE_RUNNING || state.checkpoint?.waveNumber == state.waveNumber) -> {
                        resetTools()
                        viewModel.onRetryWave()
                        true
                    }
                    state.phase == GamePhase.PLANNING && event.key == Key.B -> {
                        if (state.blocksRemaining > 0 || placementTool == PlacementTool.BLOCK) selectBlockTool()
                        true
                    }
                    state.phase == GamePhase.PLANNING && towerKeyIndex in types.indices -> {
                        val t = types[towerKeyIndex]
                        val spec = config.towerConfig(t)
                        val alreadySelected = placementTool == PlacementTool.TOWER && chosenTower == t
                        if (config.towerUnlocked(t, state.waveNumber) && (state.coins >= spec.costCoins || alreadySelected)) {
                            selectTowerTool(t)
                        }
                        true
                    }
                    state.phase == GamePhase.PLANNING && event.key == Key.Z && state.canUndo -> {
                        placementHint = null
                        viewModel.onUndo()
                        true
                    }
                    state.phase == GamePhase.PLANNING && event.key == Key.C -> {
                        storyScene = 0
                        true
                    }
                    state.phase == GamePhase.PLANNING && (event.key == Key.Spacebar || event.key == Key.Enter || event.key == Key.NumPadEnter) -> {
                        performPrimaryAction()
                        true
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("gameplay_full_stage"),
        ) {
            val isPcLayout = maxWidth >= 900.dp && maxWidth > maxHeight
            val sidePanelWidth = if (maxWidth >= 1200.dp) 344.dp else 306.dp
            val handleTileTap: (com.example.game.GridPos) -> Unit = { tile ->
                val target = fieldTap(
                    phase = state.phase,
                    tool = placementTool,
                    towerSlot = tile in config.towerSlots || tile in state.placedBlocks,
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
                            PlacementTool.NONE -> if (isPcLayout) {
                                "Escolha Bloco ou uma defesa no painel ao lado."
                            } else {
                                "Escolha Bloco ou uma defesa na faixa abaixo."
                            }
                            PlacementTool.BLOCK -> "Essa base é reservada às torres. Escolha outra casa."
                            PlacementTool.TOWER -> "Escolha uma base com + ou uma casa."
                        }
                    }
                    FieldTap.IGNORE -> Unit
                }
            }

            if (isPcLayout) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PcTopBar(
                        state = state,
                        config = config,
                        onSpeed = viewModel::onToggleSpeed,
                        onOpenStory = { storyScene = 0 },
                        onRestart = { showRestartDialog = true },
                    )
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BoardSection(
                            state = state,
                            config = config,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            placementTool = placementTool,
                            chosenTower = chosenTower,
                            onTileTapped = handleTileTap,
                        )
                        PcSidePanel(
                            width = sidePanelWidth,
                            state = state,
                            config = config,
                            tool = placementTool,
                            chosenTower = chosenTower,
                            hint = placementHint,
                            onTool = { selected ->
                                if (selected == PlacementTool.BLOCK) selectBlockTool() else {
                                    viewModel.onClearSelection()
                                    placementHint = null
                                    placementTool = if (placementTool == selected) PlacementTool.NONE else selected
                                }
                            },
                            onSelectTower = selectTowerTool,
                            onPlaceBlock = viewModel::onPlaceBlock,
                            onBuildTower = { viewModel.onBuildTower(it, chosenTower) },
                            onUpgrade = viewModel::onUpgradeTower,
                            onLevel = viewModel::onLevelTower,
                            onStart = { resetTools(); viewModel.onStartWave() },
                            onUndo = { placementHint = null; viewModel.onUndo() },
                            onRetry = { resetTools(); viewModel.onRetryWave() },
                        )
                    }
                }
            } else {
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
                        onSelectTower = selectTowerTool,
                        onPlaceBlock = viewModel::onPlaceBlock,
                        onBuildTower = { viewModel.onBuildTower(it, chosenTower) },
                        onUpgrade = viewModel::onUpgradeTower,
                        onLevel = viewModel::onLevelTower,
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
                    Box(Modifier.fillMaxWidth()) { statusBar() }
                    BoardSection(
                        state = state,
                        config = config,
                        modifier = Modifier.weight(1f),
                        placementTool = placementTool,
                        chosenTower = chosenTower,
                        onTileTapped = handleTileTap,
                    )
                    Box(Modifier.fillMaxWidth().testTag("gameplay_bottom_hud")) { toolsBar() }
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
