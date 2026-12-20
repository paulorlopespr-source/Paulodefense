package com.example.game

import java.util.ArrayDeque

/**
 * Calcula a rota mais curta ortogonal (sem diagonais) entre entrada e núcleo.
 * A ordem fixa de vizinhos garante desempate determinístico:
 * a horda sempre percorre exatamente a mesma rota mostrada na prévia.
 */
object Pathfinder {

    // Desempate fixo horizontal: Direita, Baixo, Cima, Esquerda.
    val FIXED_NEIGHBOR_ORDER: List<Pair<Int, Int>> = listOf(
        1 to 0,
        0 to 1,
        0 to -1,
        -1 to 0,
    )

    fun findShortestPath(
        config: GameConfig,
        blockedCells: Set<GridPos>,
    ): List<GridPos>? {
        val start = config.entry
        val goal = config.core

        if (start in blockedCells || goal in blockedCells) return null

        val queue = ArrayDeque<GridPos>()
        val parent = HashMap<GridPos, GridPos?>()

        queue.add(start)
        parent[start] = null

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == goal) {
                return reconstructPath(goal, parent)
            }
            for ((dc, dr) in FIXED_NEIGHBOR_ORDER) {
                val next = GridPos(current.col + dc, current.row + dr)
                if (!config.isInside(next)) continue
                if (next in parent) continue
                if (next in config.towerSlots) continue // Torres ocupam espaços próprios fora da rota
                if (next in blockedCells) continue
                parent[next] = current
                queue.add(next)
            }
        }
        return null
    }

    fun previewBlockPlacement(
        pos: GridPos,
        currentBlocks: Set<GridPos>,
        currentPath: List<GridPos>,
        config: GameConfig,
    ): PathPreview {
        val reason = when {
            !config.isInside(pos) -> "Fora do tabuleiro."
            pos == config.entry -> "Não pode bloquear a entrada."
            pos == config.core -> "Não pode bloquear o núcleo."
            pos in config.towerSlots -> "Espaço reservado para torre."
            pos in currentBlocks -> "Já existe um bloco aqui."
            else -> null
        }
        if (reason != null) {
            return PathPreview(pos = pos, isValid = false, invalidReason = reason)
        }

        val candidateBlocks = currentBlocks + pos
        val newPath = findShortestPath(config, candidateBlocks)
            ?: return PathPreview(
                pos = pos,
                isValid = false,
                invalidReason = "Inválido: fecha a última passagem.",
            )

        val currentSteps = (currentPath.size - 1).coerceAtLeast(0)
        val newSteps = (newPath.size - 1).coerceAtLeast(0)
        return PathPreview(
            pos = pos,
            isValid = true,
            previewPath = newPath,
            lengthDelta = newSteps - currentSteps,
        )
    }

    private fun reconstructPath(goal: GridPos, parent: Map<GridPos, GridPos?>): List<GridPos> {
        val result = ArrayList<GridPos>()
        var cursor: GridPos? = goal
        while (cursor != null) {
            result.add(cursor)
            cursor = parent[cursor]
        }
        result.reverse()
        return result
    }
}
