package com.example

import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GridPos
import com.example.game.TowerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterTowersTest {
    private val config = GameConfig()

    @Test fun tresPrecosExatosECompraSemMudarRota() {
        val fresh = GameEngine.createInitialState(config)
        val firstSlot = GridPos(3, 1)
        assertEquals(100, fresh.coins)
        val prices = mapOf(TowerType.BASIC to 50, TowerType.IMPACT to 70, TowerType.WATCH to 120, TowerType.BOITATA to 150,TowerType.CAIPORA to 180,TowerType.CARCARA to 110,TowerType.IMPIEDOSO to 350)
        assertEquals(prices.keys, TowerType.entries.toSet())
        prices.forEach { (type, cost) ->
            assertEquals(cost, config.towerConfig(type).costCoins)
            val initial = if(type==TowerType.IMPIEDOSO) fresh.copy(coins=350,waveNumber=30) else if(cost>100) fresh.copy(coins=cost) else fresh
            val bought = GameEngine.buildTower(initial, firstSlot, config, type)
            assertEquals(type, bought.towers.single().type)
            assertEquals(initial.coins - cost, bought.coins)
            assertEquals(fresh.activePath, bought.activePath)
            assertEquals(fresh.blocksRemaining, bought.blocksRemaining)

            val short = fresh.copy(coins = cost - 1)
            val refused = GameEngine.buildTower(short, firstSlot, config, type)
            assertEquals(cost - 1, refused.coins)
            assertTrue(refused.towers.isEmpty())

            val retried = GameEngine.retryWave(GameEngine.startWave(bought, config), config)
            assertEquals(type, retried.towers.single().type)
            val undone = GameEngine.undoLastAction(retried, config)
            assertEquals(initial.coins, undone.coins)
            assertTrue(undone.towers.isEmpty())
        }
    }

    @Test fun cadaTorreSozinhaProtegeAAguaNaPrimeiraOnda() {
        val fresh = GameEngine.createInitialState(config)
        val middleSlot = GridPos(3, 1)
        for (type in listOf(TowerType.BASIC,TowerType.IMPACT)) {
            val built = GameEngine.buildTower(fresh, middleSlot, config, type)
            var wave = GameEngine.startWave(built, config)
            repeat(1800) {
                if (wave.phase == GamePhase.WAVE_RUNNING) wave = GameEngine.stepSimulation(wave, 0.03f, config)
            }
            assertEquals("$type completa primeira onda", GamePhase.WAVE_CLEAR, wave.phase)
            assertEquals("$type derrota os quatro saqueadores", 4, wave.waveDefeatedCount)
            assertEquals("$type sem vazamentos", 0, wave.waveLeakedCount)
            assertEquals("$type preserva a cisterna", fresh.coreHp, wave.coreHp)
            assertEquals(built.coins + 4 * config.killRewardCoins + config.waveClearBonusCoins, wave.coins)
        }
    }

    @Test fun danoAlcanceECadenciaSaoUsadosDeVerdadePeloMotor() {
        val scenario = config.copy(waves = listOf(config.waves.first().copy(enemyHp = 100f)))
        val initial = GameEngine.createInitialState(scenario).copy(coins=120)
        for (type in TowerType.entries.filter{it!=TowerType.BOITATA && it!=TowerType.CAIPORA && it!=TowerType.CARCARA && it!=TowerType.IMPIEDOSO}) {
            val expected = scenario.towerConfig(type)
            val closeTower = GameEngine.buildTower(initial, GridPos(1, 1), scenario, type)
            val hit = GameEngine.stepSimulation(GameEngine.startWave(closeTower, scenario), 0.03f, scenario)
            assertEquals(100f - expected.damage, hit.activeEnemies.single().hp, 0.001f)
            assertEquals(expected.fireIntervalSec - 0.02f, hit.towers.single().cooldownSec, 0.011f)

            // A primeira célula não está ao alcance da Sentinela nem da Impacto nesta base.
            val farTower = GameEngine.buildTower(initial, GridPos(3, 1), scenario, type)
            val firstFrame = GameEngine.stepSimulation(GameEngine.startWave(farTower, scenario), 0.03f, scenario)
            val expectedHp = if (type == TowerType.WATCH) 100f - expected.damage else 100f
            assertEquals(expectedHp, firstFrame.activeEnemies.single().hp, 0.001f)
        }
    }

    @Test fun reembolsoLegadoUsaPrecoQueFoiPagoNaoOPrecoNovo() {
        val legacy = config.copy(startingCoins = 60, towerCostCoins = 30)
        val initial = GameEngine.createInitialState(legacy)
        val oldTower = GameEngine.buildTower(initial, GridPos(1, 1), legacy)
        val restored = GameEngine.retryWave(GameEngine.startWave(oldTower, legacy), config)
        assertEquals(30, restored.coins)
        assertEquals(TowerType.BASIC, restored.towers.single().type)
        assertEquals(60, GameEngine.undoLastAction(restored, config).coins)
    }
}
