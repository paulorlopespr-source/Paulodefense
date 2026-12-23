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
    val accuracy: Int = 100,
)

data class UpgradeConfig(
    val id: TowerUpgrade,
    val label: String,
    val shortEffect: String,
    val detailEffect: String,
    val costCoins: Int,
)

enum class EnemyKind { RAIDER, RUNNER, ARMORED, ROBOT, MECHA, MID_BOSS, BOSS, BATEDOR, CAPANGA, VETERANO }

data class CampaignPosition(val stage: Int, val wave: Int, val waveCount: Int) {
    val isLastWave: Boolean get() = wave == waveCount
}

data class WaveConfig(
    val waveNumber: Int,
    val enemyCount: Int,
    val enemyHp: Float,
    val spawnIntervalSec: Float,
    val enemySpeedCellsPerSec: Float,
    val coreDamage: Int = 1,
    val enemyKinds: List<EnemyKind> = emptyList(),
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

    val boitataSlowMultiplier: Float = 0.70f,
    val boitataSlowDurationSec: Float = 2f,
    val boitataExpansionSec: Float = 0.8f,
    val caiporaDurationSec: Float = 2.5f,
    val carcaraMarkDurationSec: Float = 2f,
    val carcaraCritMultiplier: Float = 1.5f,
    val reinforcementUpgradeCost: Int = 30,
    val reinforcementCoreDamageReduction: Int = 1, // 1 vez por onda para toda a base

    // Velocidades de simulação disponíveis durante a onda
    val normalSpeedMultiplier: Float = 1f,
    val fastSpeedMultiplier: Float = 2f,

    // Campanha de teste: 5 ondas na primeira fase, 10 nas demais.
    val waves: List<WaveConfig> = DEFAULT_WAVES,
) {
    private val starterTowers = listOf(
        // Exact original combat stats; old saves without a type become Sentinela.
        TowerConfig(TowerType.BASIC, "Parabelo", towerCostCoins, towerBaseDamage, towerRangeCells, towerFireIntervalSec, 85),
        TowerConfig(TowerType.IMPACT, "Papo Amarelo Solar", 70, 20f, 2.65f, 0.90f, 95),
        TowerConfig(TowerType.WATCH, "Costureira", 120, 14f, 3.50f, 0.30f, 78),
        TowerConfig(TowerType.BOITATA, "Boitatá", 150, 0f, 1.8f, 3f, 100),
        TowerConfig(TowerType.CAIPORA, "Caipora", 180, 0f, 1.8f, 3f, 100),
        TowerConfig(TowerType.CARCARA, "Carcará", 110, 0f, 1.8f, 2f, 100),
        TowerConfig(TowerType.IMPIEDOSO, "Impiedoso", 350, 60f, 3.0f, 2.4f, 90),
    ).associateBy { it.id }

    fun towerConfig(type: TowerType, level: Int = 1): TowerConfig {
        val base = starterTowers.getValue(type)
        if (level <= 1) return base
        if(type == TowerType.IMPIEDOSO) return when(level.coerceIn(1,4)){2->base.copy(damage=78f,fireIntervalSec=2.25f);3->base.copy(damage=98f,fireIntervalSec=2.1f);else->base.copy(damage=125f,fireIntervalSec=2f)}
        if (type == TowerType.CARCARA) return base.copy(rangeCells=when(level.coerceIn(1,4)){2->2.3f;3->2.8f;else->3.3f})
        if (type == TowerType.CAIPORA) return base.copy(rangeCells = when(level.coerceIn(1,4)){2->2.2f;3->2.6f;else->3.0f})
        if (type == TowerType.BOITATA) return base.copy(rangeCells = when(level.coerceIn(1,4)){2->2.3f;3->2.8f;else->3.3f})
        if (type == TowerType.WATCH) return when (level.coerceIn(1,4)) {
            2 -> base.copy(damage = 17f, fireIntervalSec = 0.27f)
            3 -> base.copy(damage = 20f, fireIntervalSec = 0.24f)
            else -> base.copy(damage = 24f, fireIntervalSec = 0.21f)
        }
        if (type == TowerType.IMPACT) return when (level.coerceIn(1,4)) {
            2 -> base.copy(damage = 26f, fireIntervalSec = 0.83f)
            3 -> base.copy(damage = 33f, fireIntervalSec = 0.76f)
            else -> base.copy(damage = 40f, fireIntervalSec = 0.70f)
        }
        return when (level.coerceIn(1, 4)) {
            2 -> base.copy(damage = 15f, fireIntervalSec = 0.55f)
            3 -> base.copy(damage = 18f, fireIntervalSec = 0.50f)
            else -> base.copy(damage = 22f, fireIntervalSec = 0.45f)
        }
    }
    fun towerConfig(tower: Tower): TowerConfig = if (tower.type == TowerType.WATCH && tower.legacyVigia)
        TowerConfig(TowerType.WATCH, "Vigia (legada)", 100, 14f, 3.50f, 0.60f, 100)
        else towerConfig(tower.type, tower.level)
    fun towerUnlocked(type: TowerType, wave: Int): Boolean = type != TowerType.IMPIEDOSO || wave >= 30 || stageCount == 1
    fun impiedosoArea(level:Int):Float = when(level.coerceIn(1,4)){1->1.2f;2->1.4f;3->1.6f;else->1.8f}
    fun impiedosoBurn(level:Int):Int = when(level.coerceIn(1,4)){1->5;2->7;3->9;else->12}
    fun energyShieldHp(wave:Int,index:Int,hp:Float,kind:EnemyKind):Float {
        if(wave<36 || (index+wave)%4!=0 && !(wave>=50 && kind==EnemyKind.BOSS))return 0f
        return hp*(0.75f+(wave-36)*.008f).coerceAtMost(1.25f)
    }
    fun shieldDamageMultiplier(type:TowerType):Float=when(type){
        TowerType.IMPACT->1.65f;TowerType.IMPIEDOSO->1.8f;TowerType.BASIC->.4f;TowerType.WATCH->.35f;else->0f
    }
    fun damageThroughShield(enemy:ActiveEnemy,raw:Float,tower:Tower,wave:Int):ActiveEnemy{
        var remaining=raw.coerceAtLeast(0f);var shield=enemy.shieldHp
        if(shield>0f && remaining>0f){
            val multiplier=shieldDamageMultiplier(tower.type)
            if(multiplier<=0f)return enemy
            val consumed=minOf(remaining,shield/multiplier)
            shield=(shield-consumed*multiplier).coerceAtLeast(0f)
            remaining-=consumed
        }
        return enemy.copy(shieldHp=shield,hp=enemy.hp-remaining*enemyDamageFactor(tower,enemy.kind,wave,enemy.armorWeakeningPercent))
    }
    fun isArmored(enemy: EnemyKind, wave: Int): Boolean =
        wave >= 20 && (enemy == EnemyKind.ROBOT || enemy == EnemyKind.MECHA || enemy == EnemyKind.ARMORED)
    fun carcaraCritChance(level:Int):Int = 5+5*level.coerceIn(1,4)
    fun carcaraMarkCount(level:Int):Int = level.coerceIn(1,4)
    // Stable seeded ordering / rolls: same wave, placement and clicks yield same retry results.
    fun seededRank(wave:Int,towerId:String,enemyId:String,ordinal:Int):Int {
        var n=wave*0x1F123BB5 xor towerId.hashCode() xor (enemyId.hashCode()*0x45d9f3b) xor (ordinal*0x9E3779B9.toInt())
        n=(n xor (n ushr 16))*0x45d9f3b
        n=(n xor (n ushr 16))*0x45d9f3b
        return n xor (n ushr 16)
    }
    fun criticalHit(wave:Int,towerId:String,enemyId:String,shotOrdinal:Int,chance:Int):Boolean =
        Math.floorMod(seededRank(wave,towerId,enemyId,shotOrdinal),100) < chance.coerceIn(0,25)
    fun caiporaWeakening(level: Int): Int = when(level.coerceIn(1,4)){1->25;2->35;3->45;else->55}
    fun enemyDamageFactor(tower: Tower, enemy: EnemyKind, wave: Int, weakenPercent: Int = 0): Float {
        if (!isArmored(enemy,wave)) return 1f
        val stage = campaignPosition(wave).stage
        if (stage < 3) return 1f
        val earlyFactor = if(tower.type==TowerType.IMPIEDOSO) .90f else if (tower.type == TowerType.WATCH && !tower.legacyVigia) 0.85f else 0.60f
        // Wave 31+: visible layered machine plating. Starter weapons retain nonzero damage,
        // but late campaign needs future support/advanced armor-breaking defenses.
        val lateFactor = if (wave <= 30) 1f else Math.pow(0.72, (wave - 30).toDouble()).toFloat().coerceAtLeast(0.06f)
        val factor = earlyFactor * if(tower.type==TowerType.IMPIEDOSO) lateFactor.coerceAtLeast(.30f) else lateFactor
        // Reduce resistance, not damage directly. 50% weakening leaves half of resistance.
        return 1f - (1f-factor) * (1f-weakenPercent.coerceIn(0,55)/100f)
    }

    fun nextLevelCost(tower: Tower): Int? = if (tower.legacyVigia) null else if(tower.type==TowerType.IMPIEDOSO) when(tower.level){1->150;2->240;3->350;else->null} else if(tower.type==TowerType.CARCARA) when(tower.level){1->90;2->150;3->220;else->null} else if(tower.type==TowerType.CAIPORA) when(tower.level){1->65;2->95;3->135;else->null} else if (tower.type == TowerType.BOITATA) when(tower.level){1->50;2->75;3->105;else->null} else if (tower.type == TowerType.WATCH) when(tower.level) {
        1 -> 45
        2 -> 75
        3 -> 110
        else -> null
    } else if (tower.type == TowerType.IMPACT) when (tower.level) {
        1 -> 35
        2 -> 60
        3 -> 90
        else -> null
    } else when (tower.level) {
        1 -> 25
        2 -> 45
        3 -> 70
        else -> null
    }
    fun towerInvestment(tower: Tower): Int =
        (tower.purchaseCoins ?: towerConfig(tower).costCoins) +
            tower.levelCoinsSpent + (tower.upgrade?.let { upgradeConfig(it).costCoins } ?: 0)
    // Evenly spaced deterministic hits; first shot hits, then exact specified percentage per 100 shots.
    fun shotHits(shotIndex: Int, accuracy: Int): Boolean =
        ((shotIndex + 1L) * accuracy + 99) / 100 > (shotIndex.toLong() * accuracy + 99) / 100


    val totalWaves: Int get() = waves.size

    val stageCount: Int get() = if (waves === DEFAULT_WAVES || waves.size == 95) 10 else 1

    fun campaignPosition(waveNumber: Int): CampaignPosition {
        if (stageCount == 1) return CampaignPosition(1, waveNumber, totalWaves)
        return if (waveNumber <= 5) CampaignPosition(1, waveNumber, 5)
        else CampaignPosition(2 + (waveNumber - 6) / 10, (waveNumber - 6) % 10 + 1, 10)
    }

    fun blocksGrantedAfter(globalWave: Int): Int {
        val pos = campaignPosition(globalWave)
        if (pos.isLastWave) return 0
        return if (stageCount == 1 || pos.wave % 2 == 0) blocksPerTurn else 0
    }
    fun nextBlockLabel(globalWave: Int): String {
        val p = campaignPosition(globalWave)
        val next = if (p.wave % 2 == 0) p.wave else p.wave + 1
        return if (next < p.waveCount) "Blocos: +1 após onda $next · limite ${if(p.stage==1)4 else 6}/fase"
        else "Blocos: último lote da fase já entregue"
    }

    // Layout deterministic by stage. The straight corridor remains open; a
    // reserved upper/lower slot near its middle always affords a starter tower.
    fun layoutForStage(stage: Int): GameConfig {
        if (stage <= 1 || cols != 10 || rows != 7) return this
        val curated = setOf(GridPos(2,1), GridPos(4,1), GridPos(7,1), GridPos(9,1),
            GridPos(1,4), GridPos(3,4), GridPos(5,4), GridPos(7,4))
        if (stage == 2) return copy(towerSlots = curated)
        val random = kotlin.random.Random(stage * 733)
        val anchor = GridPos(4,1)
        val candidates = (1..8).flatMap { col -> listOf(GridPos(col,1), GridPos(col,4)) }
            .filter { it != anchor }.shuffled(random)
        return copy(towerSlots = (listOf(anchor) + candidates.take(7)).toSet())
    }

    fun bossName(waveNumber: Int): String? {
        val p = campaignPosition(waveNumber)
        return when {
            p.isLastWave && p.stage == 1 -> "Zé da Ferrugem"
            p.isLastWave && p.stage == 2 -> "Coronel Bento do Açude"
            p.isLastWave && p.stage == 3 -> "Coronel Severino da Seca"
            p.isLastWave && p.stage == 10 -> "Comandante da Rede"
            p.isLastWave -> "Comandante da fase ${p.stage}"
            p.stage > 1 && p.wave == 6 -> if (p.stage >= 3) "Mecha de escolta" else "Capanga do coronel"
            else -> null
        }
    }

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
        val LEGACY_WAVES: List<WaveConfig> = listOf(
            WaveConfig(waveNumber = 1, enemyCount = 4, enemyHp = 28f, spawnIntervalSec = 1.55f, enemySpeedCellsPerSec = 0.95f),
            WaveConfig(waveNumber = 2, enemyCount = 5, enemyHp = 38f, spawnIntervalSec = 1.45f, enemySpeedCellsPerSec = 0.98f),
            WaveConfig(waveNumber = 3, enemyCount = 6, enemyHp = 50f, spawnIntervalSec = 1.35f, enemySpeedCellsPerSec = 1.00f),
            WaveConfig(waveNumber = 4, enemyCount = 7, enemyHp = 64f, spawnIntervalSec = 1.25f, enemySpeedCellsPerSec = 1.03f),
            WaveConfig(waveNumber = 5, enemyCount = 8, enemyHp = 78f, spawnIntervalSec = 1.15f, enemySpeedCellsPerSec = 1.05f),
            WaveConfig(waveNumber = 6, enemyCount = 9, enemyHp = 94f, spawnIntervalSec = 1.10f, enemySpeedCellsPerSec = 1.08f),
        )

        val DEFAULT_WAVES: List<WaveConfig> = buildList {
            add(LEGACY_WAVES[0].copy(enemyKinds = List(4) { EnemyKind.BATEDOR }))
            add(LEGACY_WAVES[1].copy(enemyKinds = listOf(EnemyKind.BATEDOR, EnemyKind.RAIDER, EnemyKind.BATEDOR, EnemyKind.RAIDER, EnemyKind.BATEDOR)))
            add(LEGACY_WAVES[2].copy(enemyKinds = listOf(EnemyKind.BATEDOR, EnemyKind.RAIDER, EnemyKind.CAPANGA, EnemyKind.BATEDOR, EnemyKind.RAIDER, EnemyKind.RUNNER)))
            add(LEGACY_WAVES[3].copy(enemyKinds = listOf(EnemyKind.BATEDOR, EnemyKind.RAIDER, EnemyKind.CAPANGA, EnemyKind.RUNNER, EnemyKind.RAIDER, EnemyKind.BATEDOR, EnemyKind.VETERANO)))
            add(LEGACY_WAVES[4].copy(enemyCount = 7,
                enemyKinds = listOf(EnemyKind.BATEDOR, EnemyKind.RAIDER, EnemyKind.CAPANGA, EnemyKind.RUNNER, EnemyKind.VETERANO, EnemyKind.BATEDOR, EnemyKind.BOSS)))
            for (stage in 2..10) for (wave in 1..10) {
                val globalWave = size + 1
                val count = if(globalWave<=30) (7 + wave / 2 + (stage - 2) / 2).coerceAtMost(16)
                    else (12 + (globalWave-31)/3).coerceAtMost(32)
                val hp = 49f + (stage - 2) * 11f + wave * 4f
                val speed = 0.96f + stage * 0.02f + wave * 0.007f
                val kinds = List(count) { i ->
                    when {
                        i == count - 1 && wave == 10 -> EnemyKind.BOSS
                        i == count - 1 && wave == 6 -> EnemyKind.MID_BOSS
                        stage >= 5 && i == 0 -> EnemyKind.VETERANO
                        stage >= 4 && (i + stage + wave) % (if(stage>=7)4 else 7) == 0 -> EnemyKind.MECHA
                        stage >= 3 && (i + stage + wave) % (if(stage>=5)3 else 4) == 0 -> EnemyKind.ROBOT
                        stage >= 3 && (stage > 3 || wave >= 5) && i % 5 == 0 -> EnemyKind.ARMORED
                        stage >= 3 && (i + wave) % 3 == 0 -> EnemyKind.RUNNER
                        stage == 2 && (i + wave) % 5 == 0 -> EnemyKind.RUNNER
                        (i + stage + wave) % 7 == 0 -> EnemyKind.VETERANO
                        (i + wave) % 4 == 0 -> EnemyKind.CAPANGA
                        (i + wave) % 2 == 0 -> EnemyKind.BATEDOR
                        else -> EnemyKind.RAIDER
                    }
                }
                add(WaveConfig(size + 1, count, hp,
                    (1.40f - wave * 0.025f - (stage - 2) * 0.04f).coerceAtLeast(0.82f),
                    speed, enemyKinds = kinds))
            }
        }
    }
}
