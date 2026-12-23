package com.example.game

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/**
 * Motor puro de regras e simulação em Kotlin (sem dependência de Android).
 * Todas as transições são imutáveis, previsíveis e testáveis diretamente por JUnit.
 */
object GameEngine {

    fun createInitialState(config: GameConfig = GameConfig()): GameState {
        val initialPath = Pathfinder.findShortestPath(config, emptySet()).orEmpty()
        return GameState(
            phase = GamePhase.PLANNING,
            waveNumber = 1,
            coins = config.startingCoins,
            blocksRemaining = config.startingBlocks,
            coreHp = config.startingCoreHp,
            maxCoreHp = config.startingCoreHp,
            placedBlocks = emptySet(),
            towers = emptyList(),
            activePath = initialPath,
            selection = TileSelection.None,
            undoStack = emptyList(),
            checkpoint = null,
            bestWaveReached = 1,
            statusMessage = "Toque numa casa para testar um bloco ou num espaço de torre.",
        )
    }

    fun selectTile(
        state: GameState,
        pos: GridPos,
        config: GameConfig = GameConfig(),
    ): GameState {
        val layout = config.layoutForStage(state.layoutStage)
        if (!layout.isInside(pos)) return state

        // Durante a onda o tabuleiro não pode ser editado; apenas permite ver alcance da torre.
        if (state.phase == GamePhase.WAVE_RUNNING) {
            return if ((pos in layout.towerSlots || pos in state.placedBlocks) && state.towers.any { it.pos == pos }) {
                state.copy(selection = TileSelection.TowerSlot(pos))
            } else {
                state.copy(
                    selection = TileSelection.None,
                    statusMessage = "Tabuleiro bloqueado durante a onda.",
                )
            }
        }

        if (state.phase != GamePhase.PLANNING) return state

        if (pos in layout.towerSlots || pos in state.placedBlocks) {
            return state.copy(
                selection = TileSelection.TowerSlot(pos),
                statusMessage = null,
            )
        }

        if (pos == config.entry || pos == config.core) {
            return state.copy(
                selection = TileSelection.None,
                statusMessage = if (pos == config.entry) "Entrada dos inimigos." else "Núcleo da base.",
            )
        }

        if (pos in state.placedBlocks) {
            return state.copy(
                selection = TileSelection.None,
                statusMessage = "Bloco já colocado. Use Desfazer para remover peças do turno.",
            )
        }

        // Segundo toque na mesma casa já pré-visualizada e válida coloca o bloco imediatamente.
        val currentSelection = state.selection
        if (currentSelection is TileSelection.BlockPreview &&
            currentSelection.preview.pos == pos &&
            currentSelection.preview.isValid
        ) {
            return placeBlock(state, pos, config)
        }

        val preview = Pathfinder.previewBlockPlacement(
            pos = pos,
            currentBlocks = state.placedBlocks,
            currentPath = state.activePath,
            config = layout,
        )
        return state.copy(
            selection = TileSelection.BlockPreview(preview),
            statusMessage = preview.invalidReason,
        )
    }

    fun clearSelection(state: GameState): GameState =
        state.copy(selection = TileSelection.None, statusMessage = null)

    fun placeBlock(
        state: GameState,
        pos: GridPos,
        config: GameConfig = GameConfig(),
    ): GameState {
        if (state.phase != GamePhase.PLANNING) {
            return state.copy(statusMessage = "Aguarde a fase de planejamento.")
        }
        val preview = Pathfinder.previewBlockPlacement(
            pos = pos,
            currentBlocks = state.placedBlocks,
            currentPath = state.activePath,
            config = config.layoutForStage(state.layoutStage),
        )
        if (!preview.isValid) {
            return state.copy(
                selection = TileSelection.BlockPreview(preview),
                statusMessage = preview.invalidReason,
            )
        }
        if (state.blocksRemaining <= 0) {
            return state.copy(
                selection = TileSelection.BlockPreview(preview),
                statusMessage = "Sem blocos disponíveis neste turno.",
            )
        }

        val newBlocks = state.placedBlocks + pos
        return state.copy(
            placedBlocks = newBlocks,
            blocksRemaining = state.blocksRemaining - 1,
            activePath = preview.previewPath,
            undoStack = state.undoStack + UndoAction.PlaceBlock(pos),
            selection = TileSelection.None,
            statusMessage = if (preview.lengthDelta > 0) {
                "Bloco colocado. Rota +${preview.lengthDelta} casas."
            } else {
                "Bloco colocado."
            },
        )
    }

    fun buildTower(
        state: GameState,
        pos: GridPos,
        config: GameConfig = GameConfig(),
        type: TowerType = TowerType.BASIC,
    ): GameState {
        if (state.phase != GamePhase.PLANNING) {
            return state.copy(statusMessage = "Não é possível construir durante a onda.")
        }
        if (pos !in config.layoutForStage(state.layoutStage).towerSlots && pos !in state.placedBlocks) {
            return state.copy(statusMessage = "Torres só podem ir em espaços próprios ou sobre casas.")
        }
        if (state.towers.any { it.pos == pos }) {
            return state.copy(statusMessage = "Este espaço já tem uma torre.")
        }
        if(!config.towerUnlocked(type,state.waveNumber))return state.copy(statusMessage="Impiedoso liberado a partir da onda 30.")
        val spec = config.towerConfig(type)
        if (state.coins < spec.costCoins) {
            return state.copy(statusMessage = "Moedas insuficientes (${spec.costCoins} necessárias).")
        }

        val tower = Tower(
            id = "t_${state.nextTowerId}",
            pos = pos,
            upgrade = null,
            type = type,
            purchaseCoins = spec.costCoins,
        )
        return state.copy(
            coins = state.coins - spec.costCoins,
            towers = state.towers + tower,
            nextTowerId = state.nextTowerId + 1,
            undoStack = state.undoStack + UndoAction.PlaceTower(pos, spec.costCoins),
            selection = TileSelection.TowerSlot(pos),
            statusMessage = "${spec.label} construída.",
        )
    }

    fun upgradeTower(
        state: GameState,
        pos: GridPos,
        upgrade: TowerUpgrade,
        config: GameConfig = GameConfig(),
    ): GameState {
        if (state.phase != GamePhase.PLANNING) {
            return state.copy(statusMessage = "Não é possível melhorar durante a onda.")
        }
        val tower = state.towers.firstOrNull { it.pos == pos }
            ?: return state.copy(statusMessage = "Selecione uma torre existente.")

        if (tower.upgrade != null) {
            return state.copy(statusMessage = "Esta torre já escolheu uma melhoria.")
        }

        val spec = config.upgradeConfig(upgrade)
        if (state.coins < spec.costCoins) {
            return state.copy(statusMessage = "Moedas insuficientes (${spec.costCoins} necessárias).")
        }

        val updatedTowers = state.towers.map {
            if (it.pos == pos) it.copy(upgrade = upgrade) else it
        }
        val hasReinforcement = updatedTowers.any { it.upgrade == TowerUpgrade.REINFORCEMENT }

        return state.copy(
            coins = state.coins - spec.costCoins,
            towers = updatedTowers,
            undoStack = state.undoStack + UndoAction.UpgradeTower(pos, upgrade, spec.costCoins),
            reinforcementChargeAvailable = hasReinforcement,
            selection = TileSelection.TowerSlot(pos),
            statusMessage = "Melhoria ${spec.label} aplicada.",
        )
    }

    fun levelTower(state: GameState, pos: GridPos, config: GameConfig = GameConfig()): GameState {
        if (state.phase != GamePhase.PLANNING) return state.copy(statusMessage = "Melhore entre as ondas.")
        val tower = state.towers.firstOrNull { it.pos == pos } ?: return state
        val cost = config.nextLevelCost(tower) ?: return state.copy(statusMessage = "Nível máximo ou torre sem níveis.")
        if (tower.lastLevelWave == state.waveNumber) return state.copy(statusMessage = "Uma evolução por onda.")
        if (state.coins < cost) return state.copy(statusMessage = "Moedas insuficientes ($cost necessárias).")
        return state.copy(coins = state.coins - cost,
            towers = state.towers.map { if (it.pos == pos) it.copy(level = it.level + 1, lastLevelWave = state.waveNumber, levelCoinsSpent = it.levelCoinsSpent + cost) else it },
            undoStack = state.undoStack + UndoAction.LevelTower(pos, cost, tower.lastLevelWave),
            selection = TileSelection.TowerSlot(pos), statusMessage = "${config.towerConfig(tower).label} nível ${tower.level + 1}!")
    }

    fun undoLastAction(
        state: GameState,
        config: GameConfig = GameConfig(),
    ): GameState {
        if (state.phase != GamePhase.PLANNING || state.undoStack.isEmpty()) {
            return state
        }

        val action = state.undoStack.last()
        val remainingUndo = state.undoStack.dropLast(1)

        return when (action) {
            is UndoAction.PlaceBlock -> {
                if (state.towers.any { it.pos == action.pos }) return state.copy(statusMessage = "Remova a torre antes da casa.")
                val updatedBlocks = state.placedBlocks - action.pos
                val updatedPath = Pathfinder.findShortestPath(config.layoutForStage(state.layoutStage), updatedBlocks).orEmpty()
                state.copy(
                    placedBlocks = updatedBlocks,
                    blocksRemaining = state.blocksRemaining + 1,
                    activePath = updatedPath,
                    undoStack = remainingUndo,
                    selection = TileSelection.None,
                    statusMessage = "Bloco desfeito (+1 bloco devolvido).",
                )
            }
            is UndoAction.PlaceTower -> {
                val updatedTowers = state.towers.filterNot { it.pos == action.pos }
                state.copy(
                    towers = updatedTowers,
                    coins = state.coins + action.costCoins,
                    undoStack = remainingUndo,
                    selection = TileSelection.TowerSlot(action.pos),
                    reinforcementChargeAvailable = updatedTowers.any { it.upgrade == TowerUpgrade.REINFORCEMENT },
                    statusMessage = "Compra desfeita (+${action.costCoins} moedas).",
                )
            }
            is UndoAction.LevelTower -> {
                val tower = state.towers.firstOrNull { it.pos == action.pos } ?: return state
                if (tower.level <= 1) return state
                state.copy(towers = state.towers.map { if (it.pos == action.pos) it.copy(
                        level = it.level - 1, lastLevelWave = action.previousLevelWave,
                        levelCoinsSpent = (it.levelCoinsSpent - action.costCoins).coerceAtLeast(0)
                    ) else it }, coins = state.coins + action.costCoins, undoStack = remainingUndo,
                    selection = TileSelection.TowerSlot(action.pos), statusMessage = "Evolução desfeita (+${action.costCoins} moedas).")
            }
            is UndoAction.UpgradeTower -> {
                val updatedTowers = state.towers.map {
                    if (it.pos == action.pos) it.copy(upgrade = null) else it
                }
                state.copy(
                    towers = updatedTowers,
                    coins = state.coins + action.costCoins,
                    undoStack = remainingUndo,
                    selection = TileSelection.TowerSlot(action.pos),
                    reinforcementChargeAvailable = updatedTowers.any { it.upgrade == TowerUpgrade.REINFORCEMENT },
                    statusMessage = "Melhoria desfeita (+${action.costCoins} moedas).",
                )
            }
        }
    }

    fun buildWaveQueue(waveConfig: WaveConfig, config: GameConfig): List<EnemySpec> =
        (1..waveConfig.enemyCount).map { index ->
            val kind = waveConfig.enemyKinds.getOrElse(index - 1) { EnemyKind.RAIDER }
            val hpFactor = when (kind) {
                EnemyKind.BATEDOR -> if (waveConfig.waveNumber == 1) 1f else 0.92f
                EnemyKind.RUNNER -> 0.72f
                EnemyKind.CAPANGA -> 1.20f
                EnemyKind.VETERANO -> 1.35f
                EnemyKind.ARMORED, EnemyKind.ROBOT -> 1.45f
                EnemyKind.MECHA -> 1.8f
                EnemyKind.MID_BOSS -> 2.5f
                EnemyKind.BOSS -> 4f
                else -> 1f
            }
            val speedFactor = when (kind) {
                EnemyKind.RUNNER -> 1.32f
                EnemyKind.CAPANGA -> 0.90f
                EnemyKind.VETERANO -> 0.82f
                EnemyKind.ARMORED, EnemyKind.ROBOT -> 0.80f
                EnemyKind.MECHA -> 0.68f
                EnemyKind.MID_BOSS -> 0.75f
                EnemyKind.BOSS -> 0.60f
                else -> 1f
            }
            val rewardFactor = when (kind) {
                EnemyKind.MID_BOSS -> 4
                EnemyKind.BOSS -> 6
                else -> 1
            }
            EnemySpec("w${waveConfig.waveNumber}_e$index",
                waveConfig.enemyHp * hpFactor, waveConfig.enemySpeedCellsPerSec * speedFactor,
                waveConfig.coreDamage + if (kind == EnemyKind.BOSS || kind == EnemyKind.MID_BOSS) 1 else 0,
                config.killRewardCoins * rewardFactor, kind, config.energyShieldHp(waveConfig.waveNumber,index,waveConfig.enemyHp*hpFactor,kind))
        }

    fun startWave(
        state: GameState,
        config: GameConfig = GameConfig(),
    ): GameState {
        if (state.phase != GamePhase.PLANNING) return state

        val path = Pathfinder.findShortestPath(config.layoutForStage(state.layoutStage), state.placedBlocks)
            ?: return state.copy(statusMessage = "Rota inválida! Libere passagem até o núcleo.")

        val waveConfig = config.waveFor(state.waveNumber)
        val queue = buildWaveQueue(waveConfig, config)

        // Salva ponto de retorno exato antes de iniciar a tentativa desta onda.
        val checkpoint = WaveCheckpoint(
            waveNumber = state.waveNumber,
            coins = state.coins,
            blocksRemaining = state.blocksRemaining,
            coreHp = state.coreHp,
            placedBlocks = state.placedBlocks,
            towers = state.towers.map { it.copy(cooldownSec = 0f, firePulse = 0f, shotsFired = 0, pulseAgeSec = -1f, pulseHitIds = emptySet(), markedEnemyIds = emptySet(), markRemainingSec = 0f, markCycle = 0) },
            enemyQueue = queue,
            bonusPaidWaves = state.bonusPaidWaves,
            undoStack = state.undoStack,
        )

        val resetTowers = state.towers.map { it.copy(cooldownSec = 0f, firePulse = 0f, shotsFired = 0, pulseAgeSec = -1f, pulseHitIds = emptySet(), markedEnemyIds = emptySet(), markRemainingSec = 0f, markCycle = 0) }

        return state.copy(
            phase = GamePhase.WAVE_RUNNING,
            activePath = path,
            selection = TileSelection.None,
            undoStack = emptyList(),
            checkpoint = checkpoint,
            towers = resetTowers,
            pendingEnemies = queue,
            totalWaveEnemies = queue.size,
            activeEnemies = emptyList(),
            projectiles = emptyList(), burnZones = emptyList(),
            notices = emptyList(),
            simulationRemainderSec = 0.0,
            spawnTimerSec = 0f, // Primeiro inimigo entra imediatamente
            paidEnemyIds = emptySet(),
            waveDefeatedCount = 0,
            waveLeakedCount = 0,
            waveKillCoinsEarned = 0,
            reinforcementChargeAvailable = resetTowers.any { it.upgrade == TowerUpgrade.REINFORCEMENT },
            reinforcementUsedThisWave = false,
            lastWaveSummary = null,
            statusMessage = null,
        )
    }

    fun retryWave(
        state: GameState,
        config: GameConfig = GameConfig(),
    ): GameState {
        val cp = state.checkpoint ?: return state
        val path = Pathfinder.findShortestPath(config.layoutForStage(state.layoutStage), cp.placedBlocks).orEmpty()
        val restoredTowers = cp.towers.map { it.copy(cooldownSec = 0f, firePulse = 0f, shotsFired = 0, pulseAgeSec = -1f, pulseHitIds = emptySet(), markedEnemyIds = emptySet(), markRemainingSec = 0f, markCycle = 0) }

        return state.copy(
            phase = GamePhase.PLANNING,
            waveNumber = cp.waveNumber,
            coins = cp.coins,
            blocksRemaining = cp.blocksRemaining,
            coreHp = cp.coreHp,
            placedBlocks = cp.placedBlocks,
            towers = restoredTowers,
            activePath = path,
            selection = TileSelection.None,
            undoStack = cp.undoStack,
            pendingEnemies = emptyList(),
            totalWaveEnemies = 0,
            activeEnemies = emptyList(),
            projectiles = emptyList(), burnZones = emptyList(),
            notices = emptyList(),
            simulationRemainderSec = 0.0,
            spawnTimerSec = 0f,
            paidEnemyIds = emptySet(),
            bonusPaidWaves = cp.bonusPaidWaves,
            waveDefeatedCount = 0,
            waveLeakedCount = 0,
            waveKillCoinsEarned = 0,
            reinforcementChargeAvailable = restoredTowers.any { it.upgrade == TowerUpgrade.REINFORCEMENT },
            reinforcementUsedThisWave = false,
            lastWaveSummary = null,
            statusMessage = "Onda ${cp.waveNumber} restaurada ao ponto de retorno.",
        )
    }

    fun advanceToNextWave(
        state: GameState,
        config: GameConfig = GameConfig(),
    ): GameState {
        if (state.phase != GamePhase.WAVE_CLEAR) return state

        val nextWave = state.waveNumber + 1
        if (nextWave > config.totalWaves) {
            return state.copy(
                phase = GamePhase.VICTORY,
                statusMessage = null,
            )
        }

        val previousStage = config.campaignPosition(state.waveNumber).stage
        val nextStage = config.campaignPosition(nextWave).stage
        if (nextStage != previousStage) {
            val newLayout = config.layoutForStage(nextStage)
            val refund = state.towers.sumOf { tower ->
                config.towerInvestment(tower)
            }
            // New village, old bank preserved. Purchased defenses are refunded once;
            // houses and their supports are discarded together, not stranded.
            return state.copy(
                phase = GamePhase.PLANNING, waveNumber = nextWave, layoutStage = nextStage,
                coins = state.coins + refund, blocksRemaining = config.startingBlocks,
                placedBlocks = emptySet(), towers = emptyList(), activePath = Pathfinder.findShortestPath(newLayout, emptySet()).orEmpty(),
                selection = TileSelection.None, undoStack = emptyList(), checkpoint = null,
                pendingEnemies = emptyList(), activeEnemies = emptyList(), projectiles = emptyList(), burnZones = emptyList(), notices = emptyList(),
                paidEnemyIds = emptySet(), waveDefeatedCount = 0, waveLeakedCount = 0, waveKillCoinsEarned = 0,
                reinforcementChargeAvailable = false, reinforcementUsedThisWave = false, lastWaveSummary = null,
                bestWaveReached = max(state.bestWaveReached, nextWave),
                statusMessage = "Fase $nextStage: novo povoado · +$refund moedas das defesas anteriores.",
            )
        }
        val hasReinforcement = state.towers.any { it.upgrade == TowerUpgrade.REINFORCEMENT }
        return state.copy(
            phase = GamePhase.PLANNING,
            waveNumber = nextWave,
            blocksRemaining = state.blocksRemaining + config.blocksGrantedAfter(state.waveNumber),
            selection = TileSelection.None,
            undoStack = emptyList(),
            pendingEnemies = emptyList(),
            activeEnemies = emptyList(),
            projectiles = emptyList(), burnZones = emptyList(),
            notices = emptyList(),
            paidEnemyIds = emptySet(),
            waveDefeatedCount = 0,
            waveLeakedCount = 0,
            waveKillCoinsEarned = 0,
            reinforcementChargeAvailable = hasReinforcement,
            reinforcementUsedThisWave = false,
            lastWaveSummary = null,
            bestWaveReached = max(state.bestWaveReached, nextWave),
            statusMessage = "Fase ${config.campaignPosition(nextWave).stage} · Onda ${config.campaignPosition(nextWave).wave}: " + if (config.blocksGrantedAfter(state.waveNumber)>0) "+1 bloco entregue." else config.nextBlockLabel(nextWave),
        )
    }

    fun toggleSpeed(state: GameState): GameState =
        state.copy(isFastSpeed = !state.isFastSpeed)

    fun stepSimulation(
        state: GameState,
        rawDtSec: Float,
        config: GameConfig = GameConfig(),
    ): GameState {
        if (state.phase != GamePhase.WAVE_RUNNING) return state
        val dt = rawDtSec.coerceIn(0f, 0.05f) *
            if (state.isFastSpeed) config.fastSpeedMultiplier else config.normalSpeedMultiplier
        if (dt <= 0f) return state
        // A mesma sequência de ticks em ambas as velocidades, independente do FPS.
        val tick = 0.01
        var available = state.simulationRemainderSec + dt.toDouble()
        var next = state
        while (available + 1e-8 >= tick && next.phase == GamePhase.WAVE_RUNNING) {
            next = stepTick(next, tick.toFloat(), config)
            available -= tick
        }
        return next.copy(simulationRemainderSec = if (next.phase == GamePhase.WAVE_RUNNING)
            available.coerceAtLeast(0.0) else 0.0)
    }

    private fun stepTick(state: GameState, dt: Float, config: GameConfig): GameState {
        val path = state.activePath
        if (path.size < 2) return state
        val maxProgress = (path.size - 1).toFloat()
        val waveConfig = config.waveFor(state.waveNumber)

        var coins = state.coins
        var coreHp = state.coreHp
        var spawnTimer = state.spawnTimerSec - dt
        val pending = state.pendingEnemies.toMutableList()
        val enemies = state.activeEnemies.toMutableList()
        val paidIds = state.paidEnemyIds.toMutableSet()
        var defeatedCount = state.waveDefeatedCount
        var leakedCount = state.waveLeakedCount
        var killCoinsEarned = state.waveKillCoinsEarned
        var reinforcementAvailable = state.reinforcementChargeAvailable
        var reinforcementUsed = state.reinforcementUsedThisWave
        var nextNoticeId = state.nextNoticeId
        var nextProjectileId = state.nextProjectileId

        val notices = state.notices
            .map { it.copy(ageSec = it.ageSec + dt) }
            .filter { it.ageSec < it.durationSec }
            .toMutableList()

        val projectiles = state.projectiles
            .map { it.copy(progress = it.progress + dt * 6.5f) }
            .filter { it.progress < 1f }
            .toMutableList()

        // 1. Entrada de inimigos na ordem exata da fila salva no checkpoint
        if (pending.isNotEmpty() && spawnTimer <= 0f) {
            val spec = pending.removeAt(0)
            enemies.add(
                ActiveEnemy(
                    id = spec.id,
                    maxHp = spec.maxHp,
                    hp = spec.maxHp,
                    speedCellsPerSec = spec.speedCellsPerSec,
                    coreDamage = spec.coreDamage,
                    rewardCoins = spec.rewardCoins,
                    pathProgress = 0f,
                    kind = spec.kind,
                    shieldHp=spec.shieldHp,maxShieldHp=spec.shieldHp,
                )
            )
            spawnTimer = waveConfig.spawnIntervalSec
        }

        // 2. Movimento ao longo de activePath (respeitando Lentidão sem acumular intensidade)
        val remainingAfterMove = ArrayList<ActiveEnemy>(enemies.size)
        for (enemy in enemies) {
            // Two independent timers: the strongest effect applies, never multiply slows.
            val speedFactor = minOf(
                if (enemy.slowRemainingSec > 0f) config.slowSpeedMultiplier else 1f,
                if (enemy.supportSlowRemainingSec > 0f) config.boitataSlowMultiplier else 1f,
            )
            val nextProgress = enemy.pathProgress + enemy.speedCellsPerSec * speedFactor * dt
            val nextSlow = (enemy.slowRemainingSec - dt).coerceAtLeast(0f)
            val nextFlash = (enemy.hitFlashSec - dt).coerceAtLeast(0f)

            if (nextProgress >= maxProgress) {
                // Chegou ao núcleo: não rende recompensa em moedas!
                leakedCount += 1
                val reduction = if (reinforcementAvailable) {
                    reinforcementAvailable = false
                    reinforcementUsed = true
                    config.reinforcementCoreDamageReduction
                } else {
                    0
                }
                val damageTaken = (enemy.coreDamage - reduction).coerceAtLeast(0)
                coreHp = (coreHp - damageTaken).coerceAtLeast(0)

                val corePos = config.core
                if (reduction > 0) {
                    notices.add(
                        FloatingNotice(
                            id = nextNoticeId++,
                            text = "Reforço -1",
                            col = corePos.col.toFloat(),
                            row = corePos.row.toFloat() - 0.3f,
                            kind = NoticeKind.SHIELD,
                            durationSec = 1.2f,
                        )
                    )
                } else {
                    notices.add(
                        FloatingNotice(
                            id = nextNoticeId++,
                            text = "-$damageTaken vida",
                            col = corePos.col.toFloat(),
                            row = corePos.row.toFloat() - 0.3f,
                            kind = NoticeKind.LEAK,
                            durationSec = 1.0f,
                        )
                    )
                }
            } else {
                remainingAfterMove.add(
                    enemy.copy(
                        pathProgress = nextProgress,
                        slowRemainingSec = nextSlow,
                        supportSlowRemainingSec = (enemy.supportSlowRemainingSec - dt).coerceAtLeast(0f),
                        armorWeakening = enemy.armorWeakening.mapValues { (_,time) -> (time-dt).coerceAtLeast(0f) }.filterValues { it>0f },
                        burnEffects = enemy.burnEffects.mapValues{(_,time)->(time-dt).coerceAtLeast(0f)}.filterValues{it>0f},
                        hitFlashSec = nextFlash,
                    )
                )
            }
        }

        // All damage, including persistent fictional burning, pays kill reward at most once.
        val burnZones=state.burnZones.map{it.copy(remainingSec=(it.remainingSec-dt).coerceAtLeast(0f))}.filter{it.remainingSec>0f}.toMutableList()
        fun damageEnemy(index:Int,raw:Float,tower:Tower,slow:Float?=null,burn:Int=0){
            val enemy=remainingAfterMove[index]
            val damaged=config.damageThroughShield(enemy,raw,tower,state.waveNumber)
            if(damaged.hp<=0f){
                remainingAfterMove.removeAt(index)
                if(paidIds.add(enemy.id)){
                    coins+=enemy.rewardCoins;killCoinsEarned+=enemy.rewardCoins;defeatedCount++
                    val (x,y)=positionAlongPath(path,enemy.pathProgress)
                    notices.add(FloatingNotice(id=nextNoticeId++,text="+${enemy.rewardCoins}",col=x,row=y-.2f,kind=NoticeKind.COIN,durationSec=.85f))
                }
            }else{
                val effects=if(burn>0) damaged.burnEffects+(burn to max(damaged.burnEffects[burn]?:0f,4f)) else damaged.burnEffects
                remainingAfterMove[index]=damaged.copy(slowRemainingSec=slow?:damaged.slowRemainingSec,
                    burnEffects=effects,hitFlashSec=if(raw>=1f && burn==0) .14f else damaged.hitFlashSec)
            }
        }
        for(i in remainingAfterMove.indices.reversed()){
            val enemy=remainingAfterMove[i]
            val (x,y)=positionAlongPath(path,enemy.pathProgress)
            val zoneBurn=burnZones.filter{hypot(x-it.col,y-it.row)<=it.radius}.maxOfOrNull{it.damagePerSec}?:0
            val dps=max(zoneBurn,enemy.burnDps)
            if(dps>0)damageEnemy(i,dps*dt,Tower("burn",config.core,type=TowerType.IMPIEDOSO),burn=zoneBurn)
        }
        // 3. Disparo automático das torres
        // Evaluate marks for all support towers before any attack, independent of buy order.
        val candidateMap=state.towers.filter{it.type==TowerType.CARCARA}.associate { tower ->
            val radius=config.towerConfig(tower).rangeCells
            tower.id to remainingAfterMove.filter { enemy ->
                val (x,y)=positionAlongPath(path,enemy.pathProgress)
                hypot(x-tower.pos.col,y-tower.pos.row) <= radius
            }.map{it.id}
        }
        val claimedMarks=state.towers.filter{it.type==TowerType.CARCARA && it.markRemainingSec>dt}
            .flatMap { tower->tower.markedEnemyIds.filter{it in candidateMap.getValue(tower.id)} }.toMutableSet()
        val markTowers = state.towers.map { tower ->
            if(tower.type != TowerType.CARCARA) return@map tower
            val candidates=candidateMap.getValue(tower.id)
            val count=config.carcaraMarkCount(tower.level)
            val retained=tower.markedEnemyIds.filter{it in candidates}.toSet()
            val ttl=(tower.markRemainingSec-dt).coerceAtLeast(0f)
            if(ttl<=0f || (retained.isEmpty() && candidates.isNotEmpty())){
                val cycle=tower.markCycle+1
                val selected=candidates.sortedWith(compareBy<String>({it in claimedMarks},{config.seededRank(state.waveNumber,tower.id,it,cycle)},{it})).take(count).toSet()
                claimedMarks.addAll(selected)
                tower.copy(markedEnemyIds=selected,markRemainingSec=if(selected.isEmpty())0f else config.carcaraMarkDurationSec,markCycle=cycle)
            } else tower.copy(markedEnemyIds=retained,markRemainingSec=ttl)
        }
        val markChances=mutableMapOf<String,Int>()
        markTowers.filter{it.type==TowerType.CARCARA}.forEach{tower->
            tower.markedEnemyIds.forEach{id->markChances[id]=max(markChances[id]?:0,config.carcaraCritChance(tower.level))}
        }
        val updatedTowers = markTowers.map { tower ->
            if(tower.type==TowerType.CARCARA)return@map tower
            if (tower.type == TowerType.BOITATA || tower.type == TowerType.CAIPORA) {
                val stats = config.towerConfig(tower)
                var cooldown = (tower.cooldownSec - dt).coerceAtLeast(0f)
                var age = tower.pulseAgeSec
                var hitIds = tower.pulseHitIds
                if (cooldown <= 0f && age < 0f) {
                    age = 0f
                    cooldown = stats.fireIntervalSec
                    hitIds = emptySet()
                }
                if (age >= 0f) {
                    val oldRadius = stats.rangeCells * (age / config.boitataExpansionSec).coerceIn(0f,1f)
                    val newAge = (age + dt).coerceAtMost(config.boitataExpansionSec)
                    val newRadius = stats.rangeCells * (newAge / config.boitataExpansionSec).coerceIn(0f,1f)
                    val caught = hitIds.toMutableSet()
                    for (index in remainingAfterMove.indices) {
                        val enemy = remainingAfterMove[index]
                        if (enemy.id in caught) continue
                        val (x,y) = positionAlongPath(path,enemy.pathProgress)
                        val current = hypot(x-tower.pos.col,y-tower.pos.row)
                        val previousEnemy = state.activeEnemies.firstOrNull { it.id == enemy.id }
                        val (px,py) = positionAlongPath(path,previousEnemy?.pathProgress ?: 0f)
                        val previous = hypot(px-tower.pos.col,py-tower.pos.row)
                        // True expanding wavefront crossing, not a persistent aura.
                        val before = previous-oldRadius
                        val after = current-newRadius
                        if ((before >= 0f && after <= 0f) || (before <= 0f && after >= 0f)) {
                            caught.add(enemy.id)
                            if(tower.type == TowerType.BOITATA) {
                                remainingAfterMove[index] = enemy.copy(supportSlowRemainingSec =
                                    max(enemy.supportSlowRemainingSec,config.boitataSlowDurationSec))
                            } else if(config.isArmored(enemy.kind,state.waveNumber)) {
                                val strength=config.caiporaWeakening(tower.level)
                                val effects=enemy.armorWeakening.toMutableMap()
                                effects[strength]=max(effects[strength]?:0f,config.caiporaDurationSec)
                                remainingAfterMove[index]=enemy.copy(armorWeakening=effects)
                            }
                        }
                    }
                    hitIds = caught
                    age = if(newAge >= config.boitataExpansionSec) -1f else newAge
                }
                return@map tower.copy(cooldownSec=cooldown,pulseAgeSec=age,pulseHitIds=hitIds)
            }
            var cooldown = (tower.cooldownSec - dt).coerceAtLeast(0f)
            var shots = tower.shotsFired
            var angle = tower.aimAngleDeg
            var pulse = (tower.firePulse - dt * 5f).coerceAtLeast(0f)

            if (cooldown <= 0f && remainingAfterMove.isNotEmpty()) {
                val stats = config.towerConfig(tower)
                val targetIndex = findTargetIndex(tower, remainingAfterMove, path, stats.rangeCells)
                if (targetIndex != null) {
                    val target = remainingAfterMove[targetIndex]
                    val (tx, ty) = positionAlongPath(path, target.pathProgress)
                    angle = Math.toDegrees(
                        atan2((ty - tower.pos.row).toDouble(), (tx - tower.pos.col).toDouble())
                    ).toFloat()

                    val ordinal=shots++
                    val hit = config.shotHits(ordinal,stats.accuracy)
                    val critical=hit && config.criticalHit(state.waveNumber,tower.id,target.id,ordinal,markChances[target.id]?:0)
                    val damage = if (!hit) 0f else if (tower.upgrade == TowerUpgrade.DAMAGE) {
                        stats.damage * config.damageUpgradeMultiplier
                    } else {
                        stats.damage
                    }

                    val rawDamage = damage * (if(critical) config.carcaraCritMultiplier else 1f)
                    // Lentidão: renova duração sem acumular intensidade (sempre 1.0s em 75% vel.)
                    val newSlow = if (hit && tower.upgrade == TowerUpgrade.SLOW) {
                        config.slowDurationSec
                    } else {
                        target.slowRemainingSec
                    }

                    projectiles.add(
                        Projectile(
                            id = "p_${nextProjectileId++}",
                            fromCol = tower.pos.col.toFloat(),
                            fromRow = tower.pos.row.toFloat(),
                            toCol = tx,
                            toRow = ty,
                            upgrade = tower.upgrade,
                            towerType = tower.type, hit = hit, critical = critical,
                        )
                    )

                    if(critical) notices.add(FloatingNotice(id=nextNoticeId++,text="CRÍTICO",col=tx,row=ty-.4f,kind=NoticeKind.INFO,durationSec=.65f))
                    if(tower.type==TowerType.IMPIEDOSO && hit){
                        val area=config.impiedosoArea(tower.level);val burn=config.impiedosoBurn(tower.level)
                        burnZones.add(BurnZone(tx,ty,area,burn,2f))
                        for(i in remainingAfterMove.indices.reversed()){
                            val enemy=remainingAfterMove[i]
                            val (ex,ey)=positionAlongPath(path,enemy.pathProgress)
                            if(hypot(ex-tx,ey-ty)<=area){
                                val bonus=if(enemy.id==target.id && critical) config.carcaraCritMultiplier else if(enemy.id!=target.id && config.criticalHit(state.waveNumber,tower.id,enemy.id,ordinal,markChances[enemy.id]?:0)) config.carcaraCritMultiplier else 1f
                                damageEnemy(i,damage*bonus,tower,burn=burn)
                            }
                        }
                    }else damageEnemy(targetIndex,rawDamage,tower,slow=newSlow)

                    cooldown = stats.fireIntervalSec
                    pulse = 1f
                }
            }

            tower.copy(
                aimAngleDeg = angle,
                cooldownSec = cooldown,
                firePulse = pulse,
                shotsFired = shots,
            )
        }

        // 4. Derrota se a vida do núcleo chegou a 0
        if (coreHp <= 0) {
            return state.copy(
                phase = GamePhase.DEFEAT,
                coins = coins,
                coreHp = 0,
                towers = updatedTowers,
                pendingEnemies = pending,
                activeEnemies = remainingAfterMove,
                projectiles = projectiles, burnZones=burnZones,
                notices = notices,
                spawnTimerSec = spawnTimer,
                paidEnemyIds = paidIds,
                waveDefeatedCount = defeatedCount,
                waveLeakedCount = leakedCount,
                waveKillCoinsEarned = killCoinsEarned,
                reinforcementChargeAvailable = reinforcementAvailable,
                reinforcementUsedThisWave = reinforcementUsed,
                nextNoticeId = nextNoticeId,
                nextProjectileId = nextProjectileId,
                elapsedTimeSec = state.elapsedTimeSec + dt,
            )
        }

        // 5. Conclusão da onda: bônus pago uma única vez por número de onda
        if (pending.isEmpty() && remainingAfterMove.isEmpty()) {
            val bonusPaidWaves = state.bonusPaidWaves.toMutableSet()
            val bonusEarned = if (bonusPaidWaves.add(state.waveNumber)) {
                config.waveClearBonusCoins
            } else {
                0
            }
            coins += bonusEarned
            val isFinalWave = state.waveNumber >= config.totalWaves
            val summary = WaveSummary(
                waveNumber = state.waveNumber,
                defeatedCount = defeatedCount,
                leakedCount = leakedCount,
                killCoinsEarned = killCoinsEarned,
                waveBonusEarned = bonusEarned,
                blocksGrantedNext = config.blocksGrantedAfter(state.waveNumber),
                reinforcementUsed = reinforcementUsed,
            )
            return state.copy(
                phase = if (isFinalWave) GamePhase.VICTORY else GamePhase.WAVE_CLEAR,
                coins = coins,
                coreHp = coreHp,
                towers = updatedTowers,
                pendingEnemies = emptyList(),
                activeEnemies = emptyList(),
                projectiles = projectiles, burnZones=burnZones,
                notices = notices,
                spawnTimerSec = 0f,
                paidEnemyIds = paidIds,
                bonusPaidWaves = bonusPaidWaves,
                waveDefeatedCount = defeatedCount,
                waveLeakedCount = leakedCount,
                waveKillCoinsEarned = killCoinsEarned,
                reinforcementChargeAvailable = reinforcementAvailable,
                reinforcementUsedThisWave = reinforcementUsed,
                lastWaveSummary = summary,
                bestWaveReached = max(state.bestWaveReached, if (isFinalWave) config.totalWaves else state.waveNumber + 1),
                nextNoticeId = nextNoticeId,
                nextProjectileId = nextProjectileId,
                elapsedTimeSec = state.elapsedTimeSec + dt,
            )
        }

        return state.copy(
            coins = coins,
            coreHp = coreHp,
            towers = updatedTowers,
            pendingEnemies = pending,
            activeEnemies = remainingAfterMove,
            projectiles = projectiles, burnZones=burnZones,
            notices = notices,
            spawnTimerSec = spawnTimer,
            paidEnemyIds = paidIds,
            waveDefeatedCount = defeatedCount,
            waveLeakedCount = leakedCount,
            waveKillCoinsEarned = killCoinsEarned,
            reinforcementChargeAvailable = reinforcementAvailable,
            reinforcementUsedThisWave = reinforcementUsed,
            nextNoticeId = nextNoticeId,
            nextProjectileId = nextProjectileId,
            elapsedTimeSec = state.elapsedTimeSec + dt,
        )
    }

    /**
     * Interpolação linear exata entre o centro de uma casa e a próxima.
     * Garante que os inimigos caminhem exatamente sobre a linha de prévia.
     */
    fun positionAlongPath(path: List<GridPos>, progress: Float): Pair<Float, Float> {
        if (path.isEmpty()) return 0f to 0f
        if (path.size == 1) return path[0].col.toFloat() to path[0].row.toFloat()
        val clamped = progress.coerceIn(0f, (path.size - 1).toFloat())
        val idx = clamped.toInt().coerceAtMost(path.size - 2)
        val frac = clamped - idx
        val a = path[idx]
        val b = path[idx + 1]
        return (a.col + (b.col - a.col) * frac) to (a.row + (b.row - a.row) * frac)
    }

    private fun findTargetIndex(
        tower: Tower,
        enemies: List<ActiveEnemy>,
        path: List<GridPos>,
        rangeCells: Float,
    ): Int? {
        var bestIdx: Int? = null
        var bestProgress = -1f
        for (i in enemies.indices) {
            val enemy = enemies[i]
            val (ex, ey) = positionAlongPath(path, enemy.pathProgress)
            val dist = hypot(ex - tower.pos.col, ey - tower.pos.row)
            if (dist <= rangeCells && enemy.pathProgress > bestProgress) {
                bestProgress = enemy.pathProgress
                bestIdx = i
            }
        }
        return bestIdx
    }
}
