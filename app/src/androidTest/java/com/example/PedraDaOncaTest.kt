package com.example

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game.GameConfig
import com.example.game.GameStorage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PedraDaOncaTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun prologoReabreEPrimeiroBlocoDesviaRota() {
        val config = GameConfig()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // This instrumentation test is intended only for an isolated test installation.
        context.getSharedPreferences("sertao_story", Context.MODE_PRIVATE).edit().clear().commit()
        GameStorage(context, config).clear()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.onNodeWithTag("story_prologue").assertIsDisplayed()
            compose.onNodeWithText("Pular").performClick()
            compose.onNodeWithTag("story_prologue").assertDoesNotExist()
            compose.onNodeWithTag("story_button").performClick()
            compose.onNodeWithTag("story_prologue").assertIsDisplayed()
            compose.onNodeWithText("Pular").performClick()

            compose.onNodeWithText("Rota: 9 casas").assertIsDisplayed()
            val board = compose.onNodeWithTag("game_board")
            board.performTouchInput { click(Offset(width * 3.5f / config.cols, height * 2.5f / config.rows)) }
            compose.onNodeWithText("Rota: 9 casas").assertIsDisplayed()
            compose.onNodeWithTag("confirm_place_block_button").assertDoesNotExist()
            compose.onNodeWithTag("tool_block").performClick()
            board.performTouchInput { click(Offset(width * 3.5f / config.cols, height * 2.5f / config.rows)) }
            compose.onNodeWithText("Rota: 9 → 11 (+2)").assertIsDisplayed()
            compose.onNodeWithTag("confirm_place_block_button").performClick()
            compose.onNodeWithText("Rota: 11 casas").assertIsDisplayed()
            // The same Activity-scoped ViewModel survives Android configuration recreation.
            scenario.recreate()
            compose.onNodeWithText("Rota: 11 casas").assertIsDisplayed()
            compose.onNodeWithTag("undo_button").performScrollTo().performClick()
            compose.onNodeWithText("Rota: 9 casas").assertIsDisplayed()
        }
    }

    @Test
    fun arsenalMostraOsTresPrecosECompraSentinelaNaBaseEscolhida() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = GameConfig()
        context.getSharedPreferences("sertao_story", Context.MODE_PRIVATE).edit()
            .putBoolean("seen_prologue", true).commit()
        GameStorage(context, config).clear()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("arsenal_strip").assertIsDisplayed()
            compose.onNodeWithText("50 moedas").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("70 moedas").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("100 moedas").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("tool_tower_basic").performScrollTo().performClick()
            compose.onNodeWithTag("game_board").performTouchInput {
                click(Offset(width * 1.5f / config.cols, height * 1.5f / config.rows))
            }
            compose.onNodeWithTag("build_tower_button").assertIsDisplayed().performClick()
            compose.onNodeWithText("50").assertIsDisplayed()
            compose.onNodeWithText("Rota: 9 casas").assertIsDisplayed()
            compose.onNodeWithTag("undo_button").performScrollTo().performClick()
            compose.onNodeWithText("100").assertIsDisplayed()
        }
    }
}
