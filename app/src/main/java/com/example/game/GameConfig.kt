package com.example.game

/**
 * Arquivo único de configuração do protótipo.
 * Ajuste custos, recompensas, atributos e ondas aqui sem mexer na lógica do motor.
 */
data class TowerConfig(
    val id: TowerType,
    val label: String,
    val costCoins: Int,
    val damage: Float,
    val rangeCells: Float,
    val fireIntervalSec: Float,
)

data class UpgradeConfig(
    val id: TowerUpgrade,
    val label: String,
    val shortEffect: String,
    val detailEffect: String,
    val costCoins: Int,
)

data class WaveConfig(
    val waveNumber: Int,
    val enemyCount: Int,
    val enemyHp: Float,
    val spawnIntervalSec: Float,
    val enemySpeedCellsPerSec: Float,
    val coreDamage: Int = 1,
)

data class GameConfig(
    // Expansão sem mover peças antigas: a cisterna sai de (7, 2), mas a passagem
    // (7, 2) → (8, 2) → (9, 2) continua livre para qualquer tabuleiro legado.
    val cols: Int = 10,
    val rows: Int = 7,
    val entry: GridPos = GridPos(0, 2),
    val core: GridPos = GridPos(9, 2),
    // Espaços próprios para torres: não permitem blocos e não mudam o caminho.
    val towerSlots: Set<GridPos> = setOf(
        GridPos(1, 1), GridPos(3, 1), GridPos(5, 1),
        GridPos(2, 4), GridPos(4, 4), GridPos(6, 4),
        GridPos(8, 1), GridPos(8, 4),
    ),

    // Economia e recursos iniciais
    val startingCoins: Int = 100,
    val startingBlocks: Int = 2,
    val blocksPerTurn: Int = 1,
    val startingCoreHp: Int = 10,
    val killRewardCoins: Int = 5,
    val waveClearBonusCoins: Int = 10,

    // Torre básica (sem vida própria pois não é atacada neste protótipo)
    val towerCostCoins: Int = 50,
    val towerRangeCells: Float = 2.65f,
    val towerBaseDamage: Float = 12f,
    val towerFireIntervalSec: Float = 0.60f,

    // Parâmetros das 3 melhorias iniciais (apenas 1 ramo por torre)
    val damageUpgradeCost: Int = 25,
    val damageUpgradeMultiplier: Float = 1.5f, // +50% de dano

    val slowUpgradeCost: Int = 25,
    val slowSpeedMultiplier: Float = 0.75f, // -25% velocidade
    val slowDurationSec: Float = 1.0f, // renova duração sem acumular intensidade

    val reinforcementUpgradeCost: Int = 30,
    val reinforcementCoreDamageReduction: Int = 1, // 1 vez por onda para toda a base

    // Velocidades de simulação disponíveis durante a onda
    val normalSpeedMultiplier: Float = 1f,
    val fastSpeedMultiplier: Float = 2f,

    // Fase de teste com 6 ondas (fácil de ampliar adicionando novos WaveConfig)
    val waves: List<WaveConfig> = DEFAULT_WAVES,
) {
    private val starterTowers = listOf(
        // Exact original combat stats; old saves without a type become Sentinela.
        TowerConfig(TowerType.BASIC, "Sentinela", towerCostCoins, towerBaseDamage, towerRangeCells, towerFireIntervalSec),
        TowerConfig(TowerType.IMPACT, "Impacto", 70, 20f, 2.65f, 0.90f),
        TowerConfig(TowerType.WATCH, "Vigia", 100, 14f, 3.50f, 0.60f),
    ).associateBy { it.id }

    fun towerConfig(type: TowerType): TowerConfig = starterTowers.getValue(type)

    val totalWaves: Int get() = waves.size

    fun upgradeConfig(upgrade: TowerUpgrade): UpgradeConfig = when (upgrade) {
        TowerUpgrade.DAMAGE -> UpgradeConfig(
            id = TowerUpgrade.DAMAGE,
            label = "Dano",
            shortEffect = "+50% dano",
            detailEffect = "Aumenta em 50% o dano por disparo da torre.",
            costCoins = damageUpgradeCost,
        )
        TowerUpgrade.SLOW -> UpgradeConfig(
            id = TowerUpgrade.SLOW,
            label = "Lentidão",
            shortEffect = "-25% vel. / 1s",
            detailEffect = "Reduz em 25% a velocidade por 1 s. Renovar não acumula.",
            costCoins = slowUpgradeCost,
        )
        TowerUpgrade.REINFORCEMENT -> UpgradeConfig(
            id = TowerUpgrade.REINFORCEMENT,
            label = "Reforço",
            shortEffect = "-1 dano núcleo",
            detailEffect = "Reduz em 1 o dano do próximo vazamento (1× por onda na base).",
            costCoins = reinforcementUpgradeCost,
        )
    }

    fun waveFor(waveNumber: Int): WaveConfig =
        waves.firstOrNull { it.waveNumber == waveNumber } ?: waves.last()

    fun isInside(pos: GridPos): Boolean =
        pos.col in 0 until cols && pos.row in 0 until rows

    companion object {
        val DEFAULT_WAVES: List<WaveConfig> = listOf(
            WaveConfig(waveNumber = 1, enemyCount = 4, enemyHp = 28f, spawnIntervalSec = 1.55f, enemySpeedCellsPerSec = 0.95f),
            WaveConfig(waveNumber = 2, enemyCount = 5, enemyHp = 38f, spawnIntervalSec = 1.45f, enemySpeedCellsPerSec = 0.98f),
            WaveConfig(waveNumber = 3, enemyCount = 6, enemyHp = 50f, spawnIntervalSec = 1.35f, enemySpeedCellsPerSec = 1.00f),
            WaveConfig(waveNumber = 4, enemyCount = 7, enemyHp = 64f, spawnIntervalSec = 1.25f, enemySpeedCellsPerSec = 1.03f),
            WaveConfig(waveNumber = 5, enemyCount = 8, enemyHp = 78f, spawnIntervalSec = 1.15f, enemySpeedCellsPerSec = 1.05f),
            WaveConfig(waveNumber = 6, enemyCount = 9, enemyHp = 94f, spawnIntervalSec = 1.10f, enemySpeedCellsPerSec = 1.08f),
        )
    }
}
