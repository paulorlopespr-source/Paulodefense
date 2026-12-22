package com.example

import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GridPos
import com.example.game.Pathfinder
import com.example.game.TileSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal fun legacyArenaForTest() = GameConfig(
    cols = 8, rows = 6, entry = GridPos(0, 2), core = GridPos(7, 2),
    startingCoins = 60, startingBlocks = 1, towerCostCoins = 30,
    towerSlots = setOf(GridPos(1, 1), GridPos(3, 1), GridPos(5, 1), GridPos(2, 4), GridPos(4, 4), GridPos(6, 4)),
)

class ArenaExpansionTest {
    private val config = GameConfig()

    @Test fun doisBlocosMudamPrimeiroParaSulEDepoisParaNorte() {
        val fresh = GameEngine.createInitialState(config)
        assertEquals(10, config.cols)
        assertEquals(7, config.rows)
        assertEquals(2, fresh.blocksRemaining)
        assertEquals(9, fresh.pathSteps)
        val center = GridPos(3, 2)
        val southernStep = GridPos(3, 3)
        val south = GameEngine.placeBlock(fresh, center, config)
        assertEquals(11, south.pathSteps)
        assertTrue(southernStep in south.activePath)
        val previewState = GameEngine.selectTile(south, southernStep, config)
        val preview = (previewState.selection as TileSelection.BlockPreview).preview
        assertTrue(preview.isValid)
        assertEquals(13, preview.previewPath.size - 1)
        assertEquals(1, previewState.blocksRemaining)
        val north = GameEngine.placeBlock(previewState, southernStep, config)
        assertEquals(preview.previewPath, north.activePath)
        assertTrue(north.activePath.any { it.row == 0 })
        assertFalse(north.activePath.any { it.row == 3 })
        assertEquals(0, north.blocksRemaining)
        assertEquals(south.activePath, GameEngine.undoLastAction(north, config).activePath)
    }

    @Test fun novoBlocoMudaRotaDeTrezeParaQuinzeNaSegundaOnda() {
        var state = GameEngine.createInitialState(config)
        state = GameEngine.placeBlock(state, GridPos(3, 2), config)
        state = GameEngine.placeBlock(state, GridPos(3, 3), config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.buildTower(state, GridPos(3, 1), config)
        state = GameEngine.startWave(state, config)
        repeat(1800) {
            if (state.phase == GamePhase.WAVE_RUNNING) state = GameEngine.stepSimulation(state, 0.03f, config)
        }
        assertEquals(GamePhase.WAVE_CLEAR, state.phase)
        val wave2 = GameEngine.advanceToNextWave(state, config)
        assertEquals(0, wave2.blocksRemaining)
        val next = GameEngine.advanceToNextWave(wave2.copy(phase=GamePhase.WAVE_CLEAR), config)
        assertEquals(1, next.blocksRemaining)
        val third = GameEngine.placeBlock(next, GridPos(4, 0), config)
        assertEquals(15, third.pathSteps)
        assertTrue(third.activePath.any { it.row == 5 })
        assertEquals(config.core, third.activePath.last())
        assertEquals(next.activePath, GameEngine.undoLastAction(third, config).activePath)
    }

    @Test fun geometriaLegadaMantemCasasERotaParaACisternaNova() {
        val legacy = legacyArenaForTest()
        assertEquals(legacy.entry, config.entry)
        assertEquals(legacy.towerSlots, config.towerSlots.filter(legacy::isInside).toSet())
        assertFalse(legacy.isInside(config.core))
        val legacyBlocks = setOf(GridPos(3, 2), GridPos(3, 3), GridPos(6, 2))
        val oldPath = Pathfinder.findShortestPath(legacy, legacyBlocks)!!
        val guaranteedExtension = oldPath + listOf(GridPos(8, 2), config.core)
        assertTrue(guaranteedExtension.none { !config.isInside(it) || it in config.towerSlots || it in legacyBlocks })
        val newPath = Pathfinder.findShortestPath(config, legacyBlocks)!!
        assertEquals(config.entry, newPath.first())
        assertEquals(config.core, newPath.last())
    }
}
