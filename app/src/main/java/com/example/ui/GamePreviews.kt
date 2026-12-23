package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import com.example.game.GridPos
import com.example.game.TowerType
import com.example.ui.theme.RotaDefesaTheme

@Composable
private fun PcGamePreviewCanvas(demo: Boolean = false) {
    val config = GameConfig()
    val start = GameEngine.createInitialState(config)
    val state = if(demo) {
        val withHouse=GameEngine.placeBlock(start,GridPos(3,2),config)
        GameEngine.buildTower(withHouse,GridPos(3,2),config,TowerType.BASIC)
    } else start
    RotaDefesaTheme {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF493126))) {
            val largeControls = maxWidth >= 1000.dp && maxHeight >= 560.dp
            Column(Modifier.fillMaxSize().padding(horizontal=4.dp,vertical=2.dp),
                verticalArrangement=Arrangement.spacedBy(2.dp)) {
                FieldHud(state,config,onOpenStory={},onRestart={})
                BoardSection(state,config,onTileTapped={},modifier=Modifier.weight(1f))
                FieldControls(state,config,PlacementTool.NONE,TowerType.BASIC,null,
                    onTool={},onSelectTower={},onPlaceBlock={},onBuildTower={},
                    onUpgrade={_,_->},onLevel={},onStart={},onUndo={},onRetry={},
                    onSpeed={},largeControls=largeControls)
            }
        }
    }
}

@Preview(name="Telefone horizontal 800×360", widthDp=800, heightDp=360, showBackground=true)
@Composable
private fun PreviewMobileLandscape() { PcGamePreviewCanvas() }

@Preview(name="Telefone compacto 640×360", widthDp=640, heightDp=360, showBackground=true)
@Composable
private fun PreviewMobileCompact() { PcGamePreviewCanvas() }

@Preview(name="Partida — casa e torre 1280×800",widthDp=1280,heightDp=800,showBackground=true)
@Composable
private fun PreviewTowerOnRoof() { PcGamePreviewCanvas(demo=true) }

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
    PcGamePreviewCanvas()
}

@Preview(
    name = "Tablet 1024×768 (4:3)",
    device = "spec:width=1024dp,height=768dp,dpi=240",
    showBackground = true,
)
@Composable
private fun PreviewTablet1024x768() {
    PcGamePreviewCanvas()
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
