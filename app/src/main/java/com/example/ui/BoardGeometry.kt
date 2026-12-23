package com.example.ui

import com.example.game.GridPos
import kotlin.math.floor

internal data class BoardFootprint(val width: Float, val height: Float)

/** Fit all logical tiles, widening cells in landscape without scaling/stretching sprites. */
internal fun fitBoard(stageWidth: Float, stageHeight: Float, columns: Int, rows: Int): BoardFootprint {
    if (stageWidth <= 0f || stageHeight <= 0f || columns <= 0 || rows <= 0) {
        return BoardFootprint(0f, 0f)
    }
    val rawWidth = stageWidth / columns
    val rawHeight = stageHeight / rows
    val cellHeight = minOf(rawHeight, rawWidth * 1.22f)
    val cellWidth = minOf(rawWidth, cellHeight * 2.4f)
    return BoardFootprint(cellWidth * columns, cellHeight * rows)
}

/** Coordinates relative to the actual canvas; shares its width/height with drawing. */
internal fun boardTileAt(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    columns: Int,
    rows: Int,
): GridPos? {
    if (columns <= 0 || rows <= 0 || width <= 0f || height <= 0f ||
        !x.isFinite() || !y.isFinite() || x < 0f || y < 0f || x >= width || y >= height
    ) return null
    return GridPos(
        floor(x * columns / width).toInt().coerceAtMost(columns - 1),
        floor(y * rows / height).toInt().coerceAtMost(rows - 1),
    )
}
