package com.example.game

import androidx.compose.runtime.Immutable

@Immutable
data class GridPos(
    val col: Int,
    val row: Int,
)

enum class TowerType { BASIC, IMPACT, WATCH, BOITATA, CAIPORA, CARCARA, IMPIEDOSO }

enum class TowerUpgrade {
    DAMAGE,
    SLOW,
    REINFORCEMENT,
}

enum class GamePhase {
    PLANNING,
    WAVE_RUNNING,
    WAVE_CLEAR,
    DEFEAT,
    VICTORY,
}

@Immutable
data class Tower(
    val id: String,
    val pos: GridPos,
    val upgrade: TowerUpgrade? = null,
    val aimAngleDeg: Float = 0f,
    val cooldownSec: Float = 0f,
    val firePulse: Float = 0f,
    val type: TowerType = TowerType.BASIC,
    val level: Int = 1,
    val lastLevelWave: Int = 0,
    val purchaseCoins: Int? = null,
    val levelCoinsSpent: Int = 0,
    val shotsFired: Int = 0,
    val legacyVigia: Boolean = false,
    val pulseAgeSec: Float = -1f,
    val pulseHitIds: Set<String> = emptySet(),
    val markedEnemyIds: Set<String> = emptySet(),
    val markRemainingSec: Float = 0f,
    val markCycle: Int = 0,
)

@Immutable
data class EnemySpec(
    val id: String,
    val maxHp: Float,
    val speedCellsPerSec: Float,
    val coreDamage: Int,
    val rewardCoins: Int,
    val kind: EnemyKind = EnemyKind.RAIDER,
    val shieldHp: Float = 0f,
)

@Immutable
data class ActiveEnemy(
    val id: String,
    val maxHp: Float,
    val hp: Float,
    val speedCellsPerSec: Float,
    val coreDamage: Int,
    val rewardCoins: Int,
    /** Progresso contínuo ao longo de activePath (0f = entrada, lastIndex = núcleo). */
    val pathProgress: Float,
    val slowRemainingSec: Float = 0f,
    val supportSlowRemainingSec: Float = 0f,
    val armorWeakening: Map<Int, Float> = emptyMap(),
    val shieldHp: Float = 0f,
    val maxShieldHp: Float = 0f,
    val burnEffects: Map<Int, Float> = emptyMap(),
    val hitFlashSec: Float = 0f,
    val kind: EnemyKind = EnemyKind.RAIDER,
) {
    val burnDps: Int get() = burnEffects.filterValues{it>0f}.keys.maxOrNull()?:0
    val armorWeakeningPercent: Int get() = armorWeakening.filterValues { it > 0f }.keys.maxOrNull() ?: 0
    val isSlowed: Boolean get() = slowRemainingSec > 0f || supportSlowRemainingSec > 0f
}

@Immutable
data class Projectile(
    val id: String,
    val fromCol: Float,
    val fromRow: Float,
    val toCol: Float,
    val toRow: Float,
    val upgrade: TowerUpgrade?,
    val progress: Float = 0f,
    val towerType: TowerType = TowerType.BASIC,
    val hit: Boolean = true,
    val critical: Boolean = false,
)

@Immutable
data class BurnZone(val col:Float,val row:Float,val radius:Float,val damagePerSec:Int,val remainingSec:Float)

@Immutable
data class FloatingNotice(
    val id: Long,
    val text: String,
    val col: Float,
    val row: Float,
    val kind: NoticeKind,
    val ageSec: Float = 0f,
    val durationSec: Float = 1.0f,
)

enum class NoticeKind {
    COIN,
    SHIELD,
    LEAK,
    INFO,
}

sealed interface UndoAction {
    data class PlaceBlock(val pos: GridPos) : UndoAction
    data class PlaceTower(val pos: GridPos, val costCoins: Int) : UndoAction
    data class UpgradeTower(val pos: GridPos, val upgrade: TowerUpgrade, val costCoins: Int) : UndoAction
    data class LevelTower(val pos: GridPos, val costCoins: Int, val previousLevelWave: Int) : UndoAction
}

@Immutable
data class PathPreview(
    val pos: GridPos,
    val isValid: Boolean,
    val invalidReason: String? = null,
    val previewPath: List<GridPos> = emptyList(),
    val lengthDelta: Int = 0,
)

sealed interface TileSelection {
    data object None : TileSelection
    data class BlockPreview(val preview: PathPreview) : TileSelection
    data class TowerSlot(val pos: GridPos) : TileSelection
}

@Immutable
data class WaveCheckpoint(
    val waveNumber: Int,
    val coins: Int,
    val blocksRemaining: Int,
    val coreHp: Int,
    val placedBlocks: Set<GridPos>,
    val towers: List<Tower>,
    val enemyQueue: List<EnemySpec>,
    val bonusPaidWaves: Set<Int>,
    val undoStack: List<UndoAction> = emptyList(),
)

@Immutable
data class WaveSummary(
    val waveNumber: Int,
    val defeatedCount: Int,
    val leakedCount: Int,
    val killCoinsEarned: Int,
    val waveBonusEarned: Int,
    val blocksGrantedNext: Int,
    val reinforcementUsed: Boolean,
)

@Immutable
data class GameState(
    val phase: GamePhase = GamePhase.PLANNING,
    val waveNumber: Int = 1,
    val coins: Int = 100,
    val blocksRemaining: Int = 1,
    val coreHp: Int = 10,
    val maxCoreHp: Int = 10,
    val placedBlocks: Set<GridPos> = emptySet(),
    val towers: List<Tower> = emptyList(),
    val activePath: List<GridPos> = emptyList(),
    val selection: TileSelection = TileSelection.None,
    val undoStack: List<UndoAction> = emptyList(),
    val checkpoint: WaveCheckpoint? = null,

    // Estado da onda atual
    val pendingEnemies: List<EnemySpec> = emptyList(),
    val totalWaveEnemies: Int = 0,
    val activeEnemies: List<ActiveEnemy> = emptyList(),
    val projectiles: List<Projectile> = emptyList(),
    val burnZones: List<BurnZone> = emptyList(),
    val notices: List<FloatingNotice> = emptyList(),
    val spawnTimerSec: Float = 0f,
    val paidEnemyIds: Set<String> = emptySet(),
    val bonusPaidWaves: Set<Int> = emptySet(),
    val waveDefeatedCount: Int = 0,
    val waveLeakedCount: Int = 0,
    val waveKillCoinsEarned: Int = 0,
    val reinforcementChargeAvailable: Boolean = false,
    val reinforcementUsedThisWave: Boolean = false,
    val isFastSpeed: Boolean = false,
    val lastWaveSummary: WaveSummary? = null,

    // Metadados locais
    val bestWaveReached: Int = 1,
    val statusMessage: String? = null,
    val nextNoticeId: Long = 1L,
    val nextProjectileId: Long = 1L,
    val nextTowerId: Int = 1,
    val elapsedTimeSec: Float = 0f,
    val simulationRemainderSec: Double = 0.0,
    val layoutStage: Int = 1,
) {
    val hasAnyReinforcementTower: Boolean
        get() = towers.any { it.upgrade == TowerUpgrade.REINFORCEMENT }

    val canUndo: Boolean
        get() = phase == GamePhase.PLANNING && undoStack.isNotEmpty()

    val canRetryWave: Boolean
        get() = checkpoint != null && (
            phase == GamePhase.WAVE_RUNNING ||
                phase == GamePhase.DEFEAT ||
                phase == GamePhase.WAVE_CLEAR ||
                phase == GamePhase.PLANNING
            )

    val pathSteps: Int
        get() = (activePath.size - 1).coerceAtLeast(0)
}
