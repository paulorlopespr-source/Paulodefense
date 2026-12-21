package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameStorage
import com.example.game.GridPos
import com.example.game.TowerType
import com.example.game.TowerUpgrade
import org.json.JSONObject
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

    @Test
    fun `torre antiga sem tipo mantem combate basico e estorno original`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val modern = GameConfig()
        val legacy = modern.copy(startingCoins = 60, towerCostCoins = 30)
        val storage = GameStorage(context, legacy)
        storage.clear()
        try {
            val initial = GameEngine.createInitialState(legacy)
            val oldBuild = GameEngine.buildTower(initial, GridPos(1, 1), legacy)
            storage.save(GameEngine.startWave(oldBuild, legacy))
            // Remove the new optional field to simulate a genuine v2 save before tower types.
            val prefs = context.getSharedPreferences("rota_defesa_save", Context.MODE_PRIVATE)
            val raw = JSONObject(prefs.getString("game_state_json", null)!!)
            raw.getJSONArray("towers").getJSONObject(0).remove("type")
            raw.getJSONObject("checkpoint").getJSONArray("towers").getJSONObject(0).remove("type")
            prefs.edit().putString("game_state_json", raw.toString()).commit()

            val reopened = GameStorage(context, modern).load()!!
            val retried = GameEngine.retryWave(reopened, modern)
            assertEquals(30, retried.coins)
            assertEquals(TowerType.BASIC, retried.towers.single().type)
            assertEquals(60, GameEngine.undoLastAction(retried, modern).coins)
        } finally {
            storage.clear()
        }
    }

    @Test
    fun `vigia e impacto mantem seus tipos apos fechar e repetir`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = GameConfig()
        val storage = GameStorage(context, config)
        storage.clear()
        try {
            var state = GameEngine.createInitialState(config).copy(coins = 170)
            state = GameEngine.buildTower(state, GridPos(1, 1), config, TowerType.IMPACT)
            state = GameEngine.buildTower(state, GridPos(3, 1), config, TowerType.WATCH)
            storage.save(GameEngine.startWave(state, config))
            val reopened = storage.load()!!
            val expected = listOf(TowerType.IMPACT, TowerType.WATCH)
            assertEquals(expected, reopened.towers.map { it.type })
            assertEquals(expected, reopened.checkpoint!!.towers.map { it.type })
            val retried = GameEngine.retryWave(reopened, config)
            assertEquals(expected, retried.towers.map { it.type })
            val afterUndo = GameEngine.undoLastAction(retried, config)
            assertEquals(100, afterUndo.coins)
            assertEquals(TowerType.IMPACT, afterUndo.towers.single().type)
        } finally {
            storage.clear()
        }
    }
}
