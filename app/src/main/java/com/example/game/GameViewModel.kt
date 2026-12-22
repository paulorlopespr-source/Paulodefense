package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    val config: GameConfig = GameConfig()
    private val storage = GameStorage(application.applicationContext, config)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private fun loadInitialState(): GameState {
        return storage.load() ?: GameEngine.createInitialState(config)
    }

    fun onTileTapped(pos: GridPos) {
        _state.update { current ->
            val next = GameEngine.selectTile(current, pos, config)
            if (next.placedBlocks != current.placedBlocks || next.blocksRemaining != current.blocksRemaining) {
                saveAsync(next)
            }
            next
        }
    }

    fun onPlaceBlock(pos: GridPos) {
        mutateAndSave { GameEngine.placeBlock(it, pos, config) }
    }

    fun onBuildTower(pos: GridPos, type: TowerType) {
        mutateAndSave { GameEngine.buildTower(it, pos, config, type = type) }
    }

    fun onUpgradeTower(pos: GridPos, upgrade: TowerUpgrade) {
        mutateAndSave { GameEngine.upgradeTower(it, pos, upgrade, config) }
    }

    fun onLevelTower(pos: GridPos) { mutateAndSave { GameEngine.levelTower(it, pos, config) } }

    fun onUndo() {
        mutateAndSave { GameEngine.undoLastAction(it, config) }
    }

    fun onStartWave() {
        mutateAndSave { GameEngine.startWave(it, config) }
    }

    fun onRetryWave() {
        mutateAndSave { GameEngine.retryWave(it, config) }
    }

    fun onAdvanceNextWave() {
        mutateAndSave { GameEngine.advanceToNextWave(it, config) }
    }

    fun onToggleSpeed() {
        mutateAndSave { GameEngine.toggleSpeed(it) }
    }

    fun onRestartGame() {
        val fresh = GameEngine.createInitialState(config)
        _state.value = fresh
        saveAsync(fresh)
    }

    fun onClearSelection() {
        _state.update { GameEngine.clearSelection(it) }
    }

    fun onStepSimulation(dtSec: Float) {
        val prevPhase = _state.value.phase
        _state.update { current ->
            val next = GameEngine.stepSimulation(current, dtSec, config)
            if (next.phase != prevPhase && next.phase != GamePhase.WAVE_RUNNING) {
                saveAsync(next)
            }
            next
        }
    }

    fun persistCurrentState() {
        saveAsync(_state.value)
    }

    private fun mutateAndSave(transform: (GameState) -> GameState) {
        _state.update { current ->
            val next = transform(current)
            if (next != current) {
                saveAsync(next)
            }
            next
        }
    }

    private fun saveAsync(snapshot: GameState) {
        viewModelScope.launch {
            storage.save(snapshot)
        }
    }
}
