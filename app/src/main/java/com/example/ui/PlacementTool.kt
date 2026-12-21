package com.example.ui

import com.example.game.GamePhase

internal enum class PlacementTool { NONE, BLOCK, TOWER }
internal enum class FieldTap { INSPECT, PREVIEW, CHOOSE_TOOL, WRONG_TILE, IGNORE }

internal fun fieldTap(
    phase: GamePhase,
    tool: PlacementTool,
    towerSlot: Boolean,
    occupiedByTower: Boolean,
): FieldTap {
    if (phase == GamePhase.WAVE_RUNNING) return if (occupiedByTower) FieldTap.INSPECT else FieldTap.IGNORE
    if (phase != GamePhase.PLANNING) return FieldTap.IGNORE
    return when (tool) {
        PlacementTool.NONE -> if (occupiedByTower) FieldTap.INSPECT else FieldTap.CHOOSE_TOOL
        PlacementTool.BLOCK -> if (towerSlot) FieldTap.WRONG_TILE else FieldTap.PREVIEW
        PlacementTool.TOWER -> if (towerSlot) FieldTap.PREVIEW else FieldTap.WRONG_TILE
    }
}
