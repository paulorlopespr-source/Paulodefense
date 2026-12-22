package com.example

import com.example.game.*
import org.junit.Assert.*
import org.junit.Test

class CampaignTest {
    private val config = GameConfig()

    @Test fun tenStagesAndBossWaves() {
        assertEquals(95, config.totalWaves)
        assertEquals(10, config.stageCount)
        for (w in 1..95) {
            val p = config.campaignPosition(w)
            val queue = GameEngine.buildWaveQueue(config.waveFor(w), config)
            assertEquals(p.wave == p.waveCount, queue.any { it.kind == EnemyKind.BOSS })
            assertEquals(p.stage > 1 && p.wave == 6, queue.any { it.kind == EnemyKind.MID_BOSS })
            assertEquals(p.stage, if (w <= 5) 1 else 2 + (w-6)/10)
        }
        assertTrue((16..25).any { w -> GameEngine.buildWaveQueue(config.waveFor(w),config).any { it.kind == EnemyKind.ARMORED } })
    }

    @Test fun speedDoesNotChangeResult() {
        val initial = GameEngine.buildTower(GameEngine.createInitialState(config), GridPos(3,1), config)
        fun finish(fast: Boolean): Pair<GameState, Int> {
            var s = GameEngine.startWave(initial.copy(isFastSpeed = fast), config)
            var count = 0
            while (s.phase == GamePhase.WAVE_RUNNING && count < 4000) {
                s = GameEngine.stepSimulation(s, 0.02f, config)
                count++
            }
            return s to count
        }
        val (normal, n) = finish(false); val (fast, f) = finish(true)
        assertEquals(GamePhase.WAVE_CLEAR, normal.phase)
        assertEquals(normal.coins, fast.coins)
        assertEquals(normal.coreHp, fast.coreHp)
        assertEquals(normal.lastWaveSummary, fast.lastWaveSummary)
        assertTrue(kotlin.math.abs(n - 2*f) <= 2)
    }

    @Test fun stageBoundaryPreservesResourcesAndRetry() {
        val initial = GameEngine.buildTower(GameEngine.createInitialState(config), GridPos(3,1), config)
        val completed = initial.copy(phase = GamePhase.WAVE_CLEAR, waveNumber = 5, coins = 180)
        val next = GameEngine.advanceToNextWave(completed, config)
        assertEquals(CampaignPosition(2,1,10), config.campaignPosition(next.waveNumber))
        assertEquals(completed.coins + 50, next.coins)
        assertTrue(next.towers.isEmpty())
        assertEquals(2, next.layoutStage)
        assertTrue(next.checkpoint == null)
        val retry = GameEngine.retryWave(GameEngine.startWave(next, config), config)
        assertEquals(next.coins, retry.coins)
        assertEquals(next.waveNumber, retry.waveNumber)
        assertEquals(next.towers, retry.towers)
    }

    @Test fun housesSupportOneTowerAndUndoInSafeOrder() {
        val fresh = GameEngine.createInitialState(config)
        val location = GridPos(3,2)
        val house = GameEngine.placeBlock(fresh,location,config)
        val tower = GameEngine.buildTower(house,location,config)
        assertEquals(50,tower.coins)
        assertEquals(house.activePath,tower.activePath)
        assertTrue(location in tower.placedBlocks)
        assertEquals(1,GameEngine.buildTower(tower,location,config).towers.size)
        val retry = GameEngine.retryWave(GameEngine.startWave(tower,config),config)
        val withoutTower = GameEngine.undoLastAction(retry,config)
        assertTrue(withoutTower.towers.isEmpty())
        assertTrue(location in withoutTower.placedBlocks)
        val withoutHouse = GameEngine.undoLastAction(withoutTower,config)
        assertEquals(fresh.activePath,withoutHouse.activePath)
        assertEquals(fresh.coins,withoutHouse.coins)
    }

    @Test fun layoutsAreDistinctStableAndHaveOpenRoutes() {
        val layouts = (1..10).map { config.layoutForStage(it) }
        assertEquals(10,layouts.map { it.towerSlots }.distinct().size)
        for ((stage,layout) in layouts.withIndex()) {
            assertEquals(layout.towerSlots,config.layoutForStage(stage+1).towerSlots)
            assertNotNull(Pathfinder.findShortestPath(layout,emptySet()))
            assertTrue(layout.towerSlots.any { it.row == 1 && it.col in 2..6 })
        }
    }
}
