package com.example

import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.GridPos
import com.example.game.Pathfinder
import com.example.game.TowerUpgrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private val config = GameConfig(waves = GameConfig.LEGACY_WAVES)

    private fun runWaveToCompletion(initial: GameState, maxSteps: Int = 8000): GameState {
        var state = GameEngine.startWave(initial, config)
        var steps = 0
        while (state.phase == GamePhase.WAVE_RUNNING && steps < maxSteps) {
            state = GameEngine.stepSimulation(state, 0.03f, config)
            steps++
        }
        return state
    }

    @Test
    fun `curva muda a rota e desempate e deterministico sem diagonais`() {
        val basePath = Pathfinder.findShortestPath(config, emptySet())!!
        basePath.zipWithNext().forEach { (a, b) ->
            val manhattan = kotlin.math.abs(a.col - b.col) + kotlin.math.abs(a.row - b.row)
            assertEquals("Movimento deve ser ortogonal", 1, manhattan)
        }
        assertEquals(9, basePath.size - 1)

        // Bloquear (3,2) força uma curva real e aumenta o caminho no tabuleiro horizontal 10x7
        val curvedPath = Pathfinder.findShortestPath(config, setOf(GridPos(3, 2)))!!
        assertNotEquals(basePath, curvedPath)
        assertEquals("Rota após o desvio", 11, curvedPath.size - 1)
        assertFalse(GridPos(3, 2) in curvedPath)

        // Desempate fixo: calcular repetidamente retorna exatamente a mesma rota
        val curvedPathAgain = Pathfinder.findShortestPath(config, setOf(GridPos(3, 2)))!!
        assertEquals(curvedPath, curvedPathAgain)
    }

    @Test
    fun `encaixe invalido que fecha passagem e recusado e nao gasta bloco`() {
        val closingBlocks = setOf(GridPos(0, 1), GridPos(0, 3))
        val pathBefore = Pathfinder.findShortestPath(config, closingBlocks)!!
        val state = GameEngine.createInitialState(config).copy(
            placedBlocks = closingBlocks,
            activePath = pathBefore,
            blocksRemaining = 2,
        )

        val preview = Pathfinder.previewBlockPlacement(GridPos(1, 2), closingBlocks, pathBefore, config)
        assertFalse(preview.isValid)
        assertNull(Pathfinder.findShortestPath(config, closingBlocks + GridPos(1, 2)))

        val afterAttempt = GameEngine.placeBlock(state, GridPos(1, 2), config)
        assertEquals("Bloco não pode ser gasto em encaixe inválido", 2, afterAttempt.blocksRemaining)
        assertEquals(closingBlocks, afterAttempt.placedBlocks)
    }

    @Test
    fun `torres ocupam espacos proprios e nao alteram o caminho`() {
        var state = GameEngine.createInitialState(config)
        val pathBefore = state.activePath

        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.buildTower(state, GridPos(3, 1), config)

        assertEquals(2, state.towers.size)
        assertEquals("Torres não podem alterar a rota", pathBefore, state.activePath)
    }

    @Test
    fun `sem saldo bloqueia compra de torre e melhoria`() {
        var state = GameEngine.createInitialState(config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.buildTower(state, GridPos(3, 1), config)
        assertEquals(0, state.coins)

        val afterExtraTower = GameEngine.buildTower(state, GridPos(5, 1), config)
        assertEquals(2, afterExtraTower.towers.size)
        assertEquals(0, afterExtraTower.coins)

        val afterUpgrade = GameEngine.upgradeTower(state, GridPos(1, 1), TowerUpgrade.DAMAGE, config)
        assertNull(afterUpgrade.towers.first { it.pos == GridPos(1, 1) }.upgrade)
        assertEquals(0, afterUpgrade.coins)
    }

    @Test
    fun `primeira melhoria trava os outros dois ramos na mesma torre`() {
        var state = GameEngine.createInitialState(config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.upgradeTower(state, GridPos(1, 1), TowerUpgrade.DAMAGE, config)
        assertEquals(config.startingCoins - config.towerCostCoins - config.damageUpgradeCost, state.coins)

        val richState = state.copy(coins = 100)
        val afterSlow = GameEngine.upgradeTower(richState, GridPos(1, 1), TowerUpgrade.SLOW, config)
        val afterReinf = GameEngine.upgradeTower(afterSlow, GridPos(1, 1), TowerUpgrade.REINFORCEMENT, config)

        val tower = afterReinf.towers.first { it.pos == GridPos(1, 1) }
        assertEquals(TowerUpgrade.DAMAGE, tower.upgrade)
        assertEquals(100, afterReinf.coins)
    }

    @Test
    fun `lentidao renova duracao sem acumular intensidade e derrubar paga uma vez`() {
        var state = GameEngine.createInitialState(config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.upgradeTower(state, GridPos(1, 1), TowerUpgrade.SLOW, config)
        assertEquals(config.startingCoins - config.towerCostCoins - config.slowUpgradeCost, state.coins)

        val testWaveConfig = config.copy(
            waves = listOf(
                config.waves[0].copy(enemyCount = 1, enemyHp = 30f, spawnIntervalSec = 1f, enemySpeedCellsPerSec = 1.0f)
            )
        )
        var s = GameEngine.startWave(state, testWaveConfig)
        var sawSlow = false
        for (i in 0 until 200) {
            s = GameEngine.stepSimulation(s, 0.02f, testWaveConfig)
            val enemy = s.activeEnemies.firstOrNull()
            if (enemy != null && enemy.isSlowed) {
                sawSlow = true
                assertTrue(
                    "Duração da lentidão não pode acumular acima de 1s",
                    enemy.slowRemainingSec <= testWaveConfig.slowDurationSec + 0.001f
                )
            }
            if (s.phase != GamePhase.WAVE_RUNNING) break
        }
        assertTrue("Torre de lentidão deveria aplicar slow", sawSlow)
        assertEquals("Onda concluída", GamePhase.VICTORY, s.phase)
        val coinsAfterWave = state.coins + config.killRewardCoins + config.waveClearBonusCoins
        assertEquals(coinsAfterWave, s.coins)
        val afterExtraTick = GameEngine.stepSimulation(s, 0.05f, testWaveConfig)
        assertEquals(coinsAfterWave, afterExtraTick.coins)
    }

    @Test
    fun `inimigo no nucleo nao rende moeda e reforco reduz dano uma vez por onda`() {
        val noDamageConfig = config.copy(
            waves = listOf(
                config.waves[0].copy(enemyCount = 2, enemyHp = 999f, spawnIntervalSec = 0.5f, enemySpeedCellsPerSec = 3.0f)
            )
        )
        var state = GameEngine.createInitialState(noDamageConfig)
        state = GameEngine.buildTower(state, GridPos(1, 1), noDamageConfig)
        state = GameEngine.upgradeTower(state, GridPos(1, 1), TowerUpgrade.REINFORCEMENT, noDamageConfig)
        state = state.copy(coins = 100)
        state = GameEngine.buildTower(state, GridPos(3, 1), noDamageConfig)
        state = GameEngine.upgradeTower(state, GridPos(3, 1), TowerUpgrade.REINFORCEMENT, noDamageConfig)
        val coinsBeforeWave = state.coins
        val hpBeforeWave = state.coreHp

        state = GameEngine.startWave(state, noDamageConfig)
        for (i in 0 until 600) {
            state = GameEngine.stepSimulation(state, 0.02f, noDamageConfig)
            if (state.phase != GamePhase.WAVE_RUNNING) break
        }

        assertEquals(hpBeforeWave - 1, state.coreHp)
        assertTrue(state.reinforcementUsedThisWave)
        assertEquals(2, state.waveLeakedCount)
        assertEquals(0, state.waveDefeatedCount)
        assertEquals(coinsBeforeWave + noDamageConfig.waveClearBonusCoins, state.coins)
    }

    @Test
    fun `desfazer devolve bloco e moedas exatamente uma vez`() {
        var state = GameEngine.createInitialState(config)
        val initialCoins = state.coins
        val initialBlocks = state.blocksRemaining

        state = GameEngine.placeBlock(state, GridPos(3, 2), config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.upgradeTower(state, GridPos(1, 1), TowerUpgrade.DAMAGE, config)

        assertEquals(initialBlocks - 1, state.blocksRemaining)
        assertEquals(initialCoins - config.towerCostCoins - config.damageUpgradeCost, state.coins)

        state = GameEngine.undoLastAction(state, config)
        assertEquals(initialCoins - config.towerCostCoins, state.coins)
        assertNull(state.towers.first().upgrade)

        state = GameEngine.undoLastAction(state, config)
        assertEquals(initialCoins, state.coins)
        assertTrue(state.towers.isEmpty())

        state = GameEngine.undoLastAction(state, config)
        assertEquals(initialBlocks, state.blocksRemaining)
        assertTrue(state.placedBlocks.isEmpty())
        assertEquals(9, state.pathSteps)

        val extraUndo = GameEngine.undoLastAction(state, config)
        assertEquals(initialBlocks, extraUndo.blocksRemaining)
        assertEquals(initialCoins, extraUndo.coins)
    }

    @Test
    fun `repetir onda restaura checkpoint sem somar bloco nem manter moedas da tentativa descartada`() {
        var state = GameEngine.createInitialState(config)
        state = GameEngine.placeBlock(state, GridPos(3, 2), config)
        state = GameEngine.buildTower(state, GridPos(1, 1), config)
        state = GameEngine.buildTower(state, GridPos(3, 1), config)

        val blocksAtStart = state.blocksRemaining
        val coinsAtStart = state.coins
        val hpAtStart = state.coreHp
        val blocksLayout = state.placedBlocks
        val towersLayout = state.towers.map { it.pos to it.upgrade }

        val started = GameEngine.startWave(state, config)
        val queueAtStart = started.checkpoint!!.enemyQueue

        var finished = started
        for (i in 0 until 2000) {
            finished = GameEngine.stepSimulation(finished, 0.03f, config)
            if (finished.phase != GamePhase.WAVE_RUNNING) break
        }
        assertTrue("Deveria ter ganho moedas na tentativa", finished.coins > coinsAtStart)

        val retried = GameEngine.retryWave(finished, config)
        assertEquals(GamePhase.PLANNING, retried.phase)
        assertEquals(1, retried.waveNumber)
        assertEquals(blocksAtStart, retried.blocksRemaining)
        assertEquals(coinsAtStart, retried.coins)
        assertEquals(hpAtStart, retried.coreHp)
        assertEquals(blocksLayout, retried.placedBlocks)
        assertEquals(towersLayout, retried.towers.map { it.pos to it.upgrade })
        assertEquals(queueAtStart, retried.checkpoint!!.enemyQueue)
        assertTrue(retried.bonusPaidWaves.isEmpty())
    }

    @Test
    fun `repetir permite trocar a estrategia sem duplicar recursos`() {
        val block = GridPos(3, 2)
        val tower = GridPos(1, 1)
        val initial = GameEngine.createInitialState(config)
        var planning = GameEngine.placeBlock(initial, block, config)
        planning = GameEngine.buildTower(planning, tower, config)
        planning = GameEngine.upgradeTower(planning, tower, TowerUpgrade.DAMAGE, config)

        var state = GameEngine.retryWave(GameEngine.startWave(planning, config), config)
        assertEquals(planning.undoStack, state.undoStack)
        assertEquals(planning.coins, state.coins)
        assertEquals(planning.blocksRemaining, state.blocksRemaining)

        state = GameEngine.undoLastAction(state, config)
        assertNull(state.towers.single().upgrade)
        assertEquals(initial.coins - config.towerCostCoins, state.coins)
        state = GameEngine.undoLastAction(state, config)
        assertTrue(state.towers.isEmpty())
        assertEquals(initial.coins, state.coins)
        state = GameEngine.undoLastAction(state, config)
        assertEquals(initial.activePath, state.activePath)
        assertEquals(initial.blocksRemaining, state.blocksRemaining)
        assertFalse(state.canUndo)
        assertEquals(state, GameEngine.undoLastAction(state, config))

        val alternate = GridPos(2, 2)
        state = GameEngine.placeBlock(state, alternate, config)
        state = GameEngine.retryWave(GameEngine.startWave(state, config), config)
        assertEquals(setOf(alternate), state.placedBlocks)
        state = GameEngine.undoLastAction(state, config)
        assertEquals(initial.blocksRemaining, state.blocksRemaining)
        assertEquals(initial.coins, state.coins)
    }

    @Test
    fun `duas estrategias iniciais e duas rotas diferentes vencem a fase de 6 ondas`() {
        // Estratégia 1: 2 torres básicas + rota inferior (curva por baixo das colunas 2..6)
        var bottomState = GameEngine.createInitialState(config)
        bottomState = GameEngine.placeBlock(bottomState, GridPos(3, 2), config)
        bottomState = GameEngine.buildTower(bottomState, GridPos(2, 4), config)
        bottomState = GameEngine.buildTower(bottomState, GridPos(4, 4), config)

        bottomState = runWaveToCompletion(bottomState)
        assertEquals("Estratégia 2 torres básicas vence onda 1", GamePhase.WAVE_CLEAR, bottomState.phase)
        assertTrue(bottomState.coreHp > 0)

        for (w in 2..config.totalWaves) {
            bottomState = GameEngine.advanceToNextWave(bottomState, config)
            when (w) {
                2 -> bottomState = GameEngine.placeBlock(bottomState, GridPos(2, 1), config)
                3 -> {
                    bottomState = GameEngine.placeBlock(bottomState, GridPos(4, 2), config)
                    bottomState = GameEngine.upgradeTower(bottomState, GridPos(2, 4), TowerUpgrade.DAMAGE, config)
                    bottomState = GameEngine.upgradeTower(bottomState, GridPos(4, 4), TowerUpgrade.SLOW, config)
                }
                4 -> {
                    bottomState = GameEngine.placeBlock(bottomState, GridPos(5, 2), config)
                    bottomState = GameEngine.buildTower(bottomState, GridPos(6, 4), config)
                }
                5 -> {
                    bottomState = GameEngine.upgradeTower(bottomState, GridPos(6, 4), TowerUpgrade.DAMAGE, config)
                    bottomState = GameEngine.buildTower(bottomState, GridPos(3, 1), config)
                }
                6 -> {
                    bottomState = GameEngine.upgradeTower(bottomState, GridPos(3, 1), TowerUpgrade.DAMAGE, config)
                    bottomState = GameEngine.buildTower(bottomState, GridPos(5, 1), config)
                }
            }
            bottomState = runWaveToCompletion(bottomState)
            val expectedPhase = if (w == config.totalWaves) GamePhase.VICTORY else GamePhase.WAVE_CLEAR
            assertEquals("Rota inferior onda $w (HP=${bottomState.coreHp}, moedas=${bottomState.coins})", expectedPhase, bottomState.phase)
        }

        // Estratégia 2: 1 torre melhorada (Dano) + rota superior em todas as 6 ondas
        var topState = GameEngine.createInitialState(config)
        topState = GameEngine.placeBlock(topState, GridPos(2, 2), config)
        topState = GameEngine.buildTower(topState, GridPos(1, 1), config)
        topState = GameEngine.upgradeTower(topState, GridPos(1, 1), TowerUpgrade.DAMAGE, config)

        topState = runWaveToCompletion(topState)
        assertEquals("Estratégia 1 torre melhorada vence onda 1", GamePhase.WAVE_CLEAR, topState.phase)
        assertTrue(topState.coreHp > 0)

        for (w in 2..config.totalWaves) {
            topState = GameEngine.advanceToNextWave(topState, config)
            when (w) {
                2 -> {
                    topState = GameEngine.placeBlock(topState, GridPos(2, 3), config)
                    topState = GameEngine.buildTower(topState, GridPos(3, 1), config)
                }
                3 -> {
                    topState = GameEngine.placeBlock(topState, GridPos(3, 3), config)
                    topState = GameEngine.upgradeTower(topState, GridPos(3, 1), TowerUpgrade.SLOW, config)
                }
                4 -> {
                    topState = GameEngine.buildTower(topState, GridPos(5, 1), config)
                    topState = GameEngine.placeBlock(topState, GridPos(4, 3), config)
                }
                5 -> {
                    topState = GameEngine.upgradeTower(topState, GridPos(5, 1), TowerUpgrade.DAMAGE, config)
                    topState = GameEngine.buildTower(topState, GridPos(2, 4), config)
                }
                6 -> {
                    topState = GameEngine.upgradeTower(topState, GridPos(2, 4), TowerUpgrade.DAMAGE, config)
                    topState = GameEngine.buildTower(topState, GridPos(4, 4), config)
                }
            }
            topState = runWaveToCompletion(topState)
            val expectedPhase = if (w == config.totalWaves) GamePhase.VICTORY else GamePhase.WAVE_CLEAR
            assertEquals("Rota superior onda $w (HP=${topState.coreHp}, moedas=${topState.coins})", expectedPhase, topState.phase)
        }
    }
}
