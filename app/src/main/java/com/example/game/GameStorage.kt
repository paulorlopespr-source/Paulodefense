package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistência local simples no aparelho (SharedPreferences + JSON).
 * Não usa conta, API paga, rede ou backend.
 */
class GameStorage(
    context: Context,
    private val config: GameConfig = GameConfig(),
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(state: GameState) {
        val json = serializeState(state)
        prefs.edit().putString(KEY_STATE, json.toString()).apply()
    }

    fun load(): GameState? {
        val raw = prefs.getString(KEY_STATE, null) ?: return null
        return runCatching { deserializeState(JSONObject(raw)) }.getOrNull()
    }

    fun clear() {
        prefs.edit().remove(KEY_STATE).apply()
    }

    private fun serializeState(state: GameState): JSONObject {
        // Se o app fechar no meio da onda, restauramos o ponto de retorno ao reabrir.
        val safeState = if (state.phase == GamePhase.WAVE_RUNNING && state.checkpoint != null) {
            GameEngine.retryWave(state, config)
        } else {
            state
        }

        return JSONObject().apply {
            put("layoutVersion", LAYOUT_VERSION)
            put("layoutStage", safeState.layoutStage)
            put("phase", safeState.phase.name)
            put("waveNumber", safeState.waveNumber)
            put("coins", safeState.coins)
            put("blocksRemaining", safeState.blocksRemaining)
            put("coreHp", safeState.coreHp)
            put("maxCoreHp", safeState.maxCoreHp)
            put("bestWaveReached", safeState.bestWaveReached)
            put("nextTowerId", safeState.nextTowerId)
            put("isFastSpeed", safeState.isFastSpeed)
            put("placedBlocks", encodePositions(safeState.placedBlocks))
            put("towers", encodeTowers(safeState.towers))
            put("bonusPaidWaves", encodeIntSet(safeState.bonusPaidWaves))
            put("undoStack", encodeUndoStack(safeState.undoStack))
            safeState.checkpoint?.let { put("checkpoint", encodeCheckpoint(it)) }
            safeState.lastWaveSummary?.let { put("lastWaveSummary", encodeSummary(it)) }
        }
    }

    private fun deserializeState(json: JSONObject): GameState? {
        if (json.optInt("layoutVersion", 1) != LAYOUT_VERSION) {
            return null
        }
        val storedPhase = runCatching { GamePhase.valueOf(json.getString("phase")) }
            .getOrDefault(GamePhase.PLANNING)
        val placedBlocks = decodePositions(json.optJSONArray("placedBlocks"))
        val towers = decodeTowers(json.optJSONArray("towers"))
        val layoutStage = json.optInt("layoutStage", 1).coerceIn(1, config.stageCount)
        val path = Pathfinder.findShortestPath(config.layoutForStage(layoutStage), placedBlocks).orEmpty()
        val phase = if (storedPhase == GamePhase.VICTORY && json.optInt("waveNumber", 1) < config.totalWaves) GamePhase.WAVE_CLEAR else storedPhase
        val bonusPaidWaves = decodeIntSet(json.optJSONArray("bonusPaidWaves"))
        val undoStack = decodeUndoStack(json.optJSONArray("undoStack"))
        val checkpoint = json.optJSONObject("checkpoint")?.let { decodeCheckpoint(it) }
        val summary = json.optJSONObject("lastWaveSummary")?.let { decodeSummary(it) }

        val restored = GameState(
            phase = phase,
            layoutStage = layoutStage,
            waveNumber = json.optInt("waveNumber", 1).coerceIn(1, config.totalWaves),
            coins = json.optInt("coins", config.startingCoins).coerceAtLeast(0),
            blocksRemaining = json.optInt("blocksRemaining", config.startingBlocks).coerceAtLeast(0),
            coreHp = json.optInt("coreHp", config.startingCoreHp).coerceAtLeast(0),
            maxCoreHp = json.optInt("maxCoreHp", config.startingCoreHp).coerceAtLeast(1),
            placedBlocks = placedBlocks,
            towers = towers,
            activePath = path,
            undoStack = undoStack,
            checkpoint = checkpoint,
            bonusPaidWaves = bonusPaidWaves,
            reinforcementChargeAvailable = towers.any { it.upgrade == TowerUpgrade.REINFORCEMENT },
            isFastSpeed = json.optBoolean("isFastSpeed", false),
            lastWaveSummary = summary,
            bestWaveReached = json.optInt("bestWaveReached", 1).coerceAtLeast(1),
            nextTowerId = json.optInt("nextTowerId", towers.size + 1).coerceAtLeast(1),
        )
        return restored
    }

    private fun encodePositions(positions: Collection<GridPos>): JSONArray = JSONArray().apply {
        positions.forEach { pos ->
            put(JSONObject().apply {
                put("c", pos.col)
                put("r", pos.row)
            })
        }
    }

    private fun decodePositions(array: JSONArray?): Set<GridPos> {
        if (array == null) return emptySet()
        val out = LinkedHashSet<GridPos>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            out.add(GridPos(obj.getInt("c"), obj.getInt("r")))
        }
        return out
    }

    private fun encodeTowers(towers: List<Tower>): JSONArray = JSONArray().apply {
        towers.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("type", t.type.name)
                put("c", t.pos.col)
                put("r", t.pos.row)
                put("upgrade", t.upgrade?.name)
                put("level", t.level)
                put("lastLevelWave", t.lastLevelWave)
                t.purchaseCoins?.let { put("purchaseCoins", it) }
                put("levelCoinsSpent", t.levelCoinsSpent)
                put("legacyVigia", t.legacyVigia)
            })
        }
    }

    private fun decodeTowers(array: JSONArray?): List<Tower> {
        if (array == null) return emptyList()
        val out = ArrayList<Tower>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val upgradeName = obj.optString("upgrade", "")
            val upgrade = upgradeName.takeIf { it.isNotEmpty() && it != "null" }
                ?.let { runCatching { TowerUpgrade.valueOf(it) }.getOrNull() }
            out.add(
                Tower(
                    id = obj.getString("id"),
                    pos = GridPos(obj.getInt("c"), obj.getInt("r")),
                    upgrade = upgrade,
                    level = obj.optInt("level", 1).coerceIn(1,4),
                    lastLevelWave = obj.optInt("lastLevelWave", 0),
                    purchaseCoins = if (obj.has("purchaseCoins")) obj.optInt("purchaseCoins").coerceAtLeast(0) else null,
                    levelCoinsSpent = obj.optInt("levelCoinsSpent", 0).coerceAtLeast(0),
                    legacyVigia = obj.optBoolean("legacyVigia", obj.optString("type") == TowerType.WATCH.name),
                    type = runCatching { TowerType.valueOf(obj.optString("type", TowerType.BASIC.name)) }
                        .getOrDefault(TowerType.BASIC),
                )
            )
        }
        return out
    }

    private fun encodeIntSet(values: Set<Int>): JSONArray = JSONArray().apply {
        values.forEach { put(it) }
    }

    private fun decodeIntSet(array: JSONArray?): Set<Int> {
        if (array == null) return emptySet()
        val out = LinkedHashSet<Int>(array.length())
        for (i in 0 until array.length()) {
            out.add(array.getInt(i))
        }
        return out
    }

    private fun encodeUndoStack(stack: List<UndoAction>): JSONArray = JSONArray().apply {
        stack.forEach { action ->
            put(JSONObject().apply {
                when (action) {
                    is UndoAction.PlaceBlock -> {
                        put("type", "BLOCK")
                        put("c", action.pos.col)
                        put("r", action.pos.row)
                    }
                    is UndoAction.PlaceTower -> {
                        put("type", "TOWER")
                        put("c", action.pos.col)
                        put("r", action.pos.row)
                        put("cost", action.costCoins)
                    }
                    is UndoAction.LevelTower -> {
                        put("type", "LEVEL"); put("c", action.pos.col); put("r", action.pos.row)
                        put("cost", action.costCoins); put("previousWave", action.previousLevelWave)
                    }
                    is UndoAction.UpgradeTower -> {
                        put("type", "UPGRADE")
                        put("c", action.pos.col)
                        put("r", action.pos.row)
                        put("upgrade", action.upgrade.name)
                        put("cost", action.costCoins)
                    }
                }
            })
        }
    }

    private fun decodeUndoStack(array: JSONArray?): List<UndoAction> {
        if (array == null) return emptyList()
        val out = ArrayList<UndoAction>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val pos = GridPos(obj.getInt("c"), obj.getInt("r"))
            when (obj.optString("type")) {
                "BLOCK" -> out.add(UndoAction.PlaceBlock(pos))
                "TOWER" -> out.add(UndoAction.PlaceTower(pos, obj.getInt("cost")))
                "LEVEL" -> out.add(UndoAction.LevelTower(pos,obj.getInt("cost"),obj.optInt("previousWave",0)))
                "UPGRADE" -> {
                    val up = runCatching { TowerUpgrade.valueOf(obj.getString("upgrade")) }.getOrNull()
                        ?: continue
                    out.add(UndoAction.UpgradeTower(pos, up, obj.getInt("cost")))
                }
            }
        }
        return out
    }

    private fun encodeCheckpoint(cp: WaveCheckpoint): JSONObject = JSONObject().apply {
        put("waveNumber", cp.waveNumber)
        put("coins", cp.coins)
        put("blocksRemaining", cp.blocksRemaining)
        put("coreHp", cp.coreHp)
        put("placedBlocks", encodePositions(cp.placedBlocks))
        put("towers", encodeTowers(cp.towers))
        put("bonusPaidWaves", encodeIntSet(cp.bonusPaidWaves))
        put("undoStack", encodeUndoStack(cp.undoStack))
        put("enemyQueue", JSONArray().apply {
            cp.enemyQueue.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("hp", e.maxHp.toDouble())
                    put("speed", e.speedCellsPerSec.toDouble())
                    put("kind", e.kind.name)
                    put("shieldHp",e.shieldHp.toDouble())
                    put("dmg", e.coreDamage)
                    put("reward", e.rewardCoins)
                })
            }
        })
    }

    private fun decodeCheckpoint(obj: JSONObject): WaveCheckpoint {
        val queueJson = obj.optJSONArray("enemyQueue")
        val queue = ArrayList<EnemySpec>()
        if (queueJson != null) {
            for (i in 0 until queueJson.length()) {
                val e = queueJson.optJSONObject(i) ?: continue
                queue.add(
                    EnemySpec(
                        id = e.getString("id"),
                        maxHp = e.getDouble("hp").toFloat(),
                        speedCellsPerSec = e.getDouble("speed").toFloat(),
                        kind = runCatching { EnemyKind.valueOf(e.optString("kind")) }.getOrDefault(EnemyKind.RAIDER),
                        shieldHp=e.optDouble("shieldHp",0.0).toFloat(),
                        coreDamage = e.getInt("dmg"),
                        rewardCoins = e.getInt("reward"),
                    )
                )
            }
        }
        return WaveCheckpoint(
            waveNumber = obj.getInt("waveNumber"),
            coins = obj.getInt("coins"),
            blocksRemaining = obj.getInt("blocksRemaining"),
            coreHp = obj.getInt("coreHp"),
            placedBlocks = decodePositions(obj.optJSONArray("placedBlocks")),
            towers = decodeTowers(obj.optJSONArray("towers")),
            enemyQueue = queue,
            bonusPaidWaves = decodeIntSet(obj.optJSONArray("bonusPaidWaves")),
            undoStack = decodeUndoStack(obj.optJSONArray("undoStack")),
        )
    }

    private fun encodeSummary(s: WaveSummary): JSONObject = JSONObject().apply {
        put("waveNumber", s.waveNumber)
        put("defeatedCount", s.defeatedCount)
        put("leakedCount", s.leakedCount)
        put("killCoinsEarned", s.killCoinsEarned)
        put("waveBonusEarned", s.waveBonusEarned)
        put("blocksGrantedNext", s.blocksGrantedNext)
        put("reinforcementUsed", s.reinforcementUsed)
    }

    private fun decodeSummary(obj: JSONObject): WaveSummary = WaveSummary(
        waveNumber = obj.getInt("waveNumber"),
        defeatedCount = obj.getInt("defeatedCount"),
        leakedCount = obj.getInt("leakedCount"),
        killCoinsEarned = obj.getInt("killCoinsEarned"),
        waveBonusEarned = obj.getInt("waveBonusEarned"),
        blocksGrantedNext = obj.getInt("blocksGrantedNext"),
        reinforcementUsed = obj.optBoolean("reinforcementUsed", false),
    )

    companion object {
        private const val PREFS_NAME = "rota_defesa_save"
        private const val KEY_STATE = "game_state_json"
        private const val LAYOUT_VERSION = 2
    }
}
