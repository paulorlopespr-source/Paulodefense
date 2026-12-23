package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.TowerType
import com.example.ui.theme.RotaDefesaTheme

@Composable
private fun PcGamePreviewCanvas(sidePanelWidthDp: Int = 344) {
    val config = GameConfig()
    val state = GameEngine.createInitialState(config)
    RotaDefesaTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF463D2B), Color(0xFF29291F), Color(0xFF1E2424))
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PcTopBar(
                    state = state,
                    config = config,
                    onSpeed = {},
                    onOpenStory = {},
                    onRestart = {},
                )
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoardSection(
                        state = state,
                        config = config,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        placementTool = PlacementTool.NONE,
                        chosenTower = TowerType.BASIC,
                        onTileTapped = {},
                    )
                    PcSidePanel(
                        width = sidePanelWidthDp.dp,
                        state = state,
                        config = config,
                        tool = PlacementTool.NONE,
                        chosenTower = TowerType.BASIC,
                        hint = null,
                        onTool = {},
                        onSelectTower = {},
                        onPlaceBlock = {},
                        onBuildTower = {},
                        onUpgrade = { _, _ -> },
                        onLevel = {},
                        onStart = {},
                        onUndo = {},
                        onRetry = {},
                    )
                }
            }
        }
    }
}

@Preview(name = "PC HD 1280×720", widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
private fun PreviewPcHd720p() {
    PcGamePreviewCanvas()
}

@Preview(name = "PC Full HD 1920×1080", widthDp = 1920, heightDp = 1080, showBackground = true)
@Composable
private fun PreviewPcFullHd1080p() {
    PcGamePreviewCanvas()
}

@Preview(
    name = "Tablet 1280×800 (16:10)",
    device = "spec:width=1280dp,height=800dp,dpi=240",
    showBackground = true,
)
@Composable
private fun PreviewTablet1280x800() {
    PcGamePreviewCanvas(sidePanelWidthDp = 344)
}

@Preview(
    name = "Tablet 1024×768 (4:3)",
    device = "spec:width=1024dp,height=768dp,dpi=240",
    showBackground = true,
)
@Composable
private fun PreviewTablet1024x768() {
    PcGamePreviewCanvas(sidePanelWidthDp = 306)
}

@Preview(name = "Prólogo Luzia 1280×720", widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
private fun PreviewStoryProloguePc() {
    RotaDefesaTheme {
        StoryPrologue(onClose = {})
    }
}

@Preview(
    name = "Prólogo Luzia Tablet 1280×800",
    device = "spec:width=1280dp,height=800dp,dpi=240",
    showBackground = true,
)
@Composable
private fun PreviewStoryPrologueTablet() {
    RotaDefesaTheme {
        StoryPrologue(onClose = {})
    }
}
