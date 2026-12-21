package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameStorage
import com.example.game.GridPos
import com.example.game.TowerUpgrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `nome do aplicativo em portugues`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sertão de Ferro", appName)
    }

    @Test
    fun `persistencia local salva e restaura estado e checkpoint no aparelho`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = GameConfig()
        val storage = GameStorage(context, config)
        storage.clear()

        var state = GameEngine.createInitialState(config)
        state = GameEngine.placeBlock(state, GridPos(3, 2), config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.upgradeTower(state, GridPos(1, 1), TowerUpgrade.SLOW, config)
        state = GameEngine.startWave(state, config)

        storage.save(state)
        val restored = storage.load()
        assertNotNull(restored)
        assertEquals(GamePhase.PLANNING, restored!!.phase)
        assertEquals(state.checkpoint!!.coins, restored.coins)
        assertEquals(state.checkpoint!!.blocksRemaining, restored.blocksRemaining)
        assertEquals(state.checkpoint!!.placedBlocks, restored.placedBlocks)
        assertEquals(1, restored.towers.size)
        assertEquals(TowerUpgrade.SLOW, restored.towers.first().upgrade)
        assertTrue(restored.activePath.size > 8)
        assertEquals(state.checkpoint!!.undoStack, restored.undoStack)
        val retriedAfterLoad = GameEngine.retryWave(restored, config)
        val changedPlan = GameEngine.undoLastAction(retriedAfterLoad, config)
        assertEquals(null, changedPlan.towers.single().upgrade)
        assertEquals(restored.coins + config.slowUpgradeCost, changedPlan.coins)
    }

    @Test
    fun `arena ampliada abre progresso anterior sem reiniciar ou recarregar blocos`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = legacyArenaForTest()
        val expanded = GameConfig()
        val oldStorage = GameStorage(context, legacy)
        oldStorage.clear()
        try {
            var oldState = GameEngine.createInitialState(legacy)
            oldState = GameEngine.placeBlock(oldState, GridPos(3, 2), legacy)
            oldState = GameEngine.buildTower(oldState, GridPos(1, 1), legacy)
            oldState = GameEngine.upgradeTower(oldState, GridPos(1, 1), TowerUpgrade.SLOW, legacy)
            oldState = GameEngine.startWave(oldState, legacy)
            oldStorage.save(oldState)

            val current = GameStorage(context, expanded).load()!!
            assertEquals(oldState.waveNumber, current.waveNumber)
            assertEquals(oldState.coins, current.coins)
            assertEquals(oldState.coreHp, current.coreHp)
            assertEquals(0, current.blocksRemaining)
            assertEquals(oldState.placedBlocks, current.placedBlocks)
            assertEquals(oldState.towers.single().pos, current.towers.single().pos)
            assertEquals(TowerUpgrade.SLOW, current.towers.single().upgrade)
            assertEquals(oldState.checkpoint, current.checkpoint)
            assertEquals(expanded.core, current.activePath.last())

            val retry = GameEngine.retryWave(current, expanded)
            assertEquals(current.blocksRemaining, retry.blocksRemaining)
            assertEquals(expanded.core, retry.activePath.last())
        } finally {
            oldStorage.clear()
        }
    }
}
