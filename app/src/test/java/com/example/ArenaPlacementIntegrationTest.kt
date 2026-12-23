package com.example

import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GridPos
import com.example.game.TileSelection
import com.example.ui.FieldTap
import com.example.ui.PlacementTool
import com.example.ui.boardTileAt
import com.example.ui.fieldTap
import com.example.ui.fitBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaPlacementIntegrationTest {
    private val config = GameConfig()

    @Test fun toqueNaArenaLargaAbrePreviaEConfirmaDesvioSemGastoAntecipado() {
        val footprint = fitBoard(820f, 300f, config.cols, config.rows)
        assertTrue(footprint.width >= 820f * 0.90f)
        val tile = boardTileAt(footprint.width * 3.5f / config.cols, footprint.height * 2.5f / config.rows,
            footprint.width, footprint.height, config.cols, config.rows)!!
        assertEquals(GridPos(3, 2), tile)

        val state = GameEngine.createInitialState(config)
        assertEquals(FieldTap.PREVIEW, fieldTap(state.phase, PlacementTool.BLOCK, false, false))
        val selected = GameEngine.selectTile(state, tile, config)
        val preview = (selected.selection as TileSelection.BlockPreview).preview
        assertTrue(preview.isValid)
        assertEquals(9, selected.activePath.size - 1)
        assertEquals(11, preview.previewPath.size - 1)
        assertEquals(state.blocksRemaining, selected.blocksRemaining)

        val placed = GameEngine.placeBlock(selected, tile, config)
        assertEquals(11, placed.activePath.size - 1)
        assertEquals(state.blocksRemaining - 1, placed.blocksRemaining)
        val undone = GameEngine.undoLastAction(placed, config)
        assertEquals(state.activePath, undone.activePath)
        assertEquals(state.blocksRemaining, undone.blocksRemaining)
    }

    @Test fun todasAsCasasRecebemToqueSemCortarColunasNoRetratoOuPaisagem() {
        listOf(360f to 520f, 820f to 300f, 1280f to 700f).forEach { (w, h) ->
            val board = fitBoard(w, h, config.cols, config.rows)
            assertTrue(board.width <= w && board.height <= h)
            for (col in 0 until config.cols) for (row in 0 until config.rows) {
                assertEquals(GridPos(col, row), boardTileAt(
                    board.width * (col + 0.5f) / config.cols,
                    board.height * (row + 0.5f) / config.rows,
                    board.width, board.height, config.cols, config.rows,
                ))
            }
            assertNull(boardTileAt(board.width, board.height * 0.5f,
                board.width, board.height, config.cols, config.rows))
        }
    }

    @Test fun torreUsaPontoValidoSemMudarRotaOuGastarBloco() {
        val start = GameEngine.createInitialState(config)
        assertEquals(FieldTap.WRONG_TILE, fieldTap(start.phase, PlacementTool.TOWER, false, false))
        assertEquals(FieldTap.PREVIEW, fieldTap(start.phase, PlacementTool.TOWER, true, false))
        val placed = GameEngine.buildTower(start, GridPos(1, 1), config)
        assertEquals(start.activePath, placed.activePath)
        assertEquals(start.blocksRemaining, placed.blocksRemaining)
        assertEquals(start.coins - config.towerCostCoins, placed.coins)
        assertFalse(placed.towers.isEmpty())
    }
    @Test fun paisagemTabletPcTvUsaLarguraSemCortarCasas() {
        // Remaining actual canvas after reserved header/footer; not a desktop sidebar.
        listOf(800f to 285f, 960f to 350f, 1280f to 530f, 1920f to 850f, 2560f to 850f).forEach { (w,h) ->
            val board=fitBoard(w,h,config.cols,config.rows)
            assertTrue(board.width >= w*.95f)
            assertTrue(board.height<=h)
            for (col in 0 until config.cols) for (row in 0 until config.rows)
                assertEquals(GridPos(col,row), boardTileAt(board.width*(col+.5f)/config.cols,
                    board.height*(row+.5f)/config.rows,board.width,board.height,config.cols,config.rows))
        }
    }
}
