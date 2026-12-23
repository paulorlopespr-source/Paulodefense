package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.example.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.GridPos
import com.example.game.TileSelection
import com.example.game.TowerUpgrade
import com.example.game.TowerType
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberPath
import com.example.ui.theme.BlueTower
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintShield
import com.example.ui.theme.RoseEnemy
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import kotlinx.coroutines.launch

@Composable
internal fun FieldHud(
    state: GameState,
    config: GameConfig,
    onOpenStory: () -> Unit,
    onRestart: () -> Unit,
) {
    Surface(color = Color(0xFF493126), shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Fase ${config.campaignPosition(state.waveNumber).stage}/${config.stageCount} · Onda ${config.campaignPosition(state.waveNumber).wave}/${config.campaignPosition(state.waveNumber).waveCount}",
                    Modifier.testTag("hud_wave"), color = Slate100, style = MaterialTheme.typography.labelMedium,
                    maxLines = 1)
                FieldStat(Icons.Rounded.Favorite, "Água da cisterna",
                    "${state.coreHp}${if (state.reinforcementChargeAvailable) "+1" else ""}",
                    if (state.reinforcementChargeAvailable) MintShield else RoseEnemy, "hud_hp")
                FieldStat(Icons.Rounded.MonetizationOn, "Moedas", "${state.coins}", AmberLight, "hud_coins")
                FieldStat(Icons.Rounded.GridView, "Blocos", "${state.blocksRemaining}", CyanAccent, "hud_blocks")
            }
            TextButton(
                onClick = onOpenStory,
                enabled = state.phase != GamePhase.WAVE_RUNNING,
                modifier = Modifier.testTag("story_button"),
                contentPadding = PaddingValues(horizontal = 5.dp),
            ) { Text("Cordel", color = if (state.phase == GamePhase.WAVE_RUNNING) Slate300 else AmberLight) }
            IconButton(onClick = onRestart, modifier = Modifier.testTag("restart_button")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Nova partida", tint = Slate300,
                    modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun FieldStat(icon: ImageVector, label: String, value: String, color: Color, tag: String) {
    Row(Modifier.testTag(tag), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
        Text(value, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
internal fun FieldControls(
    state: GameState,
    config: GameConfig,
    tool: PlacementTool,
    chosenTower: TowerType,
    hint: String?,
    onTool: (PlacementTool) -> Unit,
    onSelectTower: (TowerType) -> Unit,
    onPlaceBlock: (GridPos) -> Unit,
    onBuildTower: (GridPos) -> Unit,
    onUpgrade: (GridPos, TowerUpgrade) -> Unit,
    onLevel: (GridPos) -> Unit,
    onStart: () -> Unit,
    onUndo: () -> Unit,
    onRetry: () -> Unit,
    onSpeed: () -> Unit,
    largeControls: Boolean = false,
) {
    val preview = (state.selection as? TileSelection.BlockPreview)?.preview
    val slot = (state.selection as? TileSelection.TowerSlot)?.pos
    val selectedSpec = config.towerConfig(chosenTower)
    val selectedTower = state.towers.firstOrNull { it.pos == slot }
    val placePreview = tool == PlacementTool.BLOCK && preview != null && preview.isValid
    val buyPreview = tool == PlacementTool.TOWER && slot != null && selectedTower == null
    Surface(color = Color(0xFF493126), shape = MaterialTheme.shapes.medium) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val oneLine = maxWidth >= 1550.dp
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 1.dp)
                    .testTag("field_tool_strip"),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                
                if (state.phase == GamePhase.WAVE_RUNNING) {
                    ArsenalStrip(
                        modifier = Modifier.fillMaxWidth(), state = state, config = config,
                        tool = tool, chosenTower = chosenTower, onBlock = {}, onSelectTower = {},
                        onUndo = {}, onRetry = {}, upgradesAt = null, onUpgrade = { _, _ -> }, largeControls = largeControls
                    )
                    if (selectedTower != null) WeaponInfo(state, config, selectedTower, selectedTower.type, onLevel)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Restam ${state.pendingEnemies.size + state.activeEnemies.size}/${state.totalWaveEnemies}" +
                                (config.bossName(state.waveNumber)?.let { " · $it" } ?: "") +
                                if(state.waveNumber>=36) " · Blindagem + Escudo" else if(state.waveNumber>=20) " · Blindagem" else "",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        SpeedButton(state.isFastSpeed, onSpeed)
                        Spacer(Modifier.width(5.dp))
                        TextButton(onClick = onRetry, modifier = Modifier.testTag("retry_wave_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)) { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)); Text("Repetir") }
                    }
                } else if (state.phase == GamePhase.PLANNING) {
                    // The old initial text described tap-first placement; keep actual engine errors/results.
                    val engineStatus = state.statusMessage?.takeUnless {
                        it == "Toque numa casa para testar um bloco ou num espaço de torre."
                    }
                    val label = hint ?: when {
                        tool == PlacementTool.NONE && config.bossName(state.waveNumber) != null -> "Chefe: ${config.bossName(state.waveNumber)}"
                        preview != null && preview.isValid && state.blocksRemaining <= 0 -> "Sem blocos neste turno."
                        preview != null && preview.isValid && preview.lengthDelta > 0 ->
                            "Prévia azul: ${preview.previewPath.size - 1} passos (+${preview.lengthDelta}). Toque em Colocar."
                        preview != null && preview.isValid ->
                            "Prévia azul: ${preview.previewPath.size - 1} passos. Toque em Colocar ou teste outra casa."
                        preview != null -> engineStatus ?: preview.invalidReason ?: "O bloco fecharia a última passagem."
                        buyPreview && state.coins < selectedSpec.costCoins ->
                            "Saldo insuficiente. ${selectedSpec.label} custa ${selectedSpec.costCoins}."
                        buyPreview -> "${selectedSpec.label}: ${selectedSpec.costCoins} moedas."
                        selectedTower != null && !selectedTower.legacyVigia -> "${config.towerConfig(selectedTower).label} · nível ${selectedTower.level}/4"
                        selectedTower != null -> selectedTower.upgrade?.let { config.upgradeConfig(it).label }
                            ?.let { "Torre com $it. Os outros ramos estão bloqueados." }
                            ?: "Escolha uma melhoria para a torre."
                        engineStatus != null -> engineStatus
                        tool == PlacementTool.BLOCK -> "Teste uma casa na rota. ${config.nextBlockLabel(state.waveNumber)}"
                        tool == PlacementTool.TOWER -> when (chosenTower) {
                            TowerType.BASIC -> "Parabelo: econômica. Toque num + ou numa casa."
                            TowerType.IMPACT -> "Papo Amarelo Solar: laser dourado. Toque num + ou numa casa."
                            TowerType.WATCH -> "Costureira: disparos rápidos. Toque num + ou numa casa."
                            TowerType.BOITATA -> "Boitatá: pulso circular que atrasa inimigos, sem dano."
                            TowerType.CAIPORA -> "Caipora: reduz a resistência da blindagem."
                            TowerType.CARCARA -> "Carcará: marca inimigos para críticos."
                            TowerType.IMPIEDOSO -> "Impiedoso: pulso solar em área e queimadura."
                        }
                        else -> if (state.waveNumber > 30) "Blindagem crescente: arsenal avançado ainda em desenvolvimento." else if (state.waveNumber >= 20) "Robôs blindados resistem aos ataques comuns. Costureira: ataques rápidos." else "Use Bloco para desviar ou escolha uma defesa."
                    }
                    val mainAction: @Composable () -> Unit = {
                        when {
                            placePreview && preview != null && state.blocksRemaining > 0 ->
                                FieldButton("Colocar", "confirm_place_block_button", CyanAccent, true) {
                                    onPlaceBlock(preview.pos)
                                }
                            buyPreview && slot != null && state.coins >= selectedSpec.costCoins ->
                                FieldButton("Comprar", "build_tower_button", BlueTower, true) {
                                    onBuildTower(slot)
                                }
                            else -> FieldButton("Iniciar onda", "start_wave_button", AmberPath, true, onStart)
                        }
                    }
                    if (!oneLine) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FieldHint(label + if (tool == PlacementTool.BLOCK && !label.contains("Blocos:")) " · ${config.nextBlockLabel(state.waveNumber)}" else "", Modifier.weight(1f).padding(start = 4.dp), maxLines = 1)
                        mainAction()
                        SpeedButton(state.isFastSpeed, onSpeed)
                    } else {
                    FieldHint(label + if (tool == PlacementTool.BLOCK && !label.contains("Blocos:")) " · ${config.nextBlockLabel(state.waveNumber)}" else "", Modifier.padding(start = 4.dp), maxLines = 1)
                    }
                    if ((selectedTower != null && !selectedTower.legacyVigia) || (selectedTower == null && tool == PlacementTool.TOWER)) {
                        WeaponInfo(state, config, selectedTower, selectedTower?.type ?: chosenTower, onLevel)
                    } else if (selectedTower != null && selectedTower.upgrade == null) {
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            FieldUpgrades(state, config, selectedTower.pos, onUpgrade)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArsenalStrip(
                            modifier = Modifier.weight(1f),
                            state = state,
                            config = config,
                            tool = tool,
                            chosenTower = chosenTower,
                            onBlock = { onTool(PlacementTool.BLOCK) },
                            onSelectTower = onSelectTower,
                            onUndo = onUndo,
                            onRetry = onRetry,
                            upgradesAt = null,
                            onUpgrade = onUpgrade,
                            largeControls = largeControls,
                        )
                        if (oneLine) { mainAction(); SpeedButton(state.isFastSpeed, onSpeed) }
                    }

                }
            }
        }
    }
}

@Composable
private fun WeaponInfo(state: GameState, config: GameConfig, tower: com.example.game.Tower?, type: TowerType, onLevel: (GridPos) -> Unit) {
    val level = tower?.level ?: 1
    val stats = tower?.let { config.towerConfig(it) } ?: config.towerConfig(type, level)
    val effectiveDamage = if (tower?.upgrade == TowerUpgrade.DAMAGE) stats.damage * config.damageUpgradeMultiplier else stats.damage
    val next = tower?.let { config.nextLevelCost(it) }
    val nextStats = if (next != null) config.towerConfig(type, level + 1) else null
    val interval = { n: Float -> "%.2f".format(java.util.Locale.ROOT,n).replace('.',',') }
    Row(Modifier.fillMaxWidth().testTag("parabelo_stats"), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(if(type==TowerType.IMPIEDOSO) "Impiedoso N$level · Dano ${stats.damage.toInt()} · Área ${interval(config.impiedosoArea(level))} · Queima ${config.impiedosoBurn(level)}/s · ${interval(stats.fireIntervalSec)}s · ${stats.accuracy}% precisão" else if(type==TowerType.CARCARA) "Carcará N$level · ${config.carcaraMarkCount(level)} alvo(s) · ${config.carcaraCritChance(level)}% crítico · +50% dano · Área ${interval(stats.rangeCells)}" else if(type==TowerType.CAIPORA) "Caipora N$level · Enfraquece ${config.caiporaWeakening(level)}% da blindagem / 2,5s · Área ${interval(stats.rangeCells)} · Pulso 3s · Precisão N/A" else if(type==TowerType.BOITATA) "Boitatá N$level · Lentidão 30% / 2s · Área ${interval(stats.rangeCells)} · Pulso a cada 3s · Precisão N/A" else "${stats.label} N$level · Dano ${effectiveDamage.toInt()} · ${interval(stats.fireIntervalSec)}s (${interval(1f/stats.fireIntervalSec)}/s) · Alcance ${interval(stats.rangeCells)} · Precisão ${stats.accuracy}%",
            modifier = Modifier.weight(1f), color = AmberLight, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (tower != null && next != null && nextStats != null) {
            val locked = state.phase != GamePhase.PLANNING || tower.lastLevelWave == state.waveNumber
            TextButton(onClick = { onLevel(tower.pos) }, enabled = !locked && state.coins >= next,
                modifier = Modifier.testTag(when(type){TowerType.BASIC->"parabelo_level_button";TowerType.IMPACT->"solar_level_button";TowerType.WATCH->"costureira_level_button";TowerType.BOITATA->"boitata_level_button";TowerType.CAIPORA->"caipora_level_button";TowerType.CARCARA->"carcara_level_button";TowerType.IMPIEDOSO->"impiedoso_level_button"}), contentPadding = PaddingValues(horizontal=4.dp)) {
                Icon(Icons.Rounded.KeyboardArrowUp,contentDescription=null,modifier=Modifier.size(16.dp))
                Text(if (locked) "Próxima onda" else if(type==TowerType.IMPIEDOSO) "N${level+1} · $next moedas · Dano ${nextStats.damage.toInt()} · Área ${interval(config.impiedosoArea(level+1))}" else if(type==TowerType.CARCARA) "N${level+1} · $next moedas · ${config.carcaraMarkCount(level+1)} alvos · ${config.carcaraCritChance(level+1)}%" else if(type==TowerType.CAIPORA) "N${level+1} · $next moedas · ${config.caiporaWeakening(level+1)}% · Área ${interval(nextStats.rangeCells)}" else if(type==TowerType.BOITATA) "N${level+1} · $next moedas · Área ${interval(nextStats.rangeCells)}" else "N${level+1} · $next moedas · +${(nextStats.damage-stats.damage).toInt()} dano · ${interval(nextStats.fireIntervalSec)}s", maxLines=2)
            }
        } else if (tower != null && level == 4) Text("MÁX.", color = MintShield, style = MaterialTheme.typography.labelMedium)
        else if (tower == null) Text("${stats.costCoins} moedas", color = AmberLight, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SpeedButton(fast: Boolean, onSpeed: () -> Unit) {
    OutlinedButton(onClick = onSpeed, modifier = Modifier.testTag("speed_toggle_button"),
        contentPadding = PaddingValues(horizontal = 8.dp)) {
        Icon(Icons.Rounded.FastForward, contentDescription = "Velocidade", modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(3.dp))
        Text(if (fast) "2×" else "1×")
    }
}

@Composable
private fun FieldHint(label: String, modifier: Modifier, maxLines: Int) {
    Text(
        label, color = Slate300, style = MaterialTheme.typography.labelMedium,
        modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FieldUpgrades(
    state: GameState,
    config: GameConfig,
    pos: GridPos,
    onUpgrade: (GridPos, TowerUpgrade) -> Unit,
) {
    TowerUpgrade.entries.forEach { upgrade ->
        val spec = config.upgradeConfig(upgrade)
        TextButton(
            onClick = { onUpgrade(pos, upgrade) },
            enabled = state.coins >= spec.costCoins,
            modifier = Modifier.testTag("upgrade_${upgrade.name.lowercase()}_button"),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) { Text("${spec.label} · ${spec.costCoins}", maxLines = 1) }
    }
}

@Composable
private fun FieldButton(label: String, tag: String, color: Color, enabled: Boolean, action: () -> Unit) {
    Button(
        onClick = action, enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp).testTag(tag),
        contentPadding = PaddingValues(horizontal = 10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Slate950),
    ) {
        Icon(if(tag=="start_wave_button") Icons.Rounded.PlayArrow else Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(4.dp)); Text(label, maxLines = 1)
    }
}

@Composable
private fun ArsenalStrip(
    modifier: Modifier,
    state: GameState,
    config: GameConfig,
    tool: PlacementTool,
    chosenTower: TowerType,
    onBlock: () -> Unit,
    onSelectTower: (TowerType) -> Unit,
    onUndo: () -> Unit,
    onRetry: () -> Unit,
    upgradesAt: GridPos?,
    onUpgrade: (GridPos, TowerUpgrade) -> Unit,
    largeControls: Boolean = false,
) {
    val towerAtlas = ImageBitmap.imageResource(R.drawable.arsenal_atlas)
    val editable = state.phase == GamePhase.PLANNING
    val blockTile: @Composable RowScope.() -> Unit = {
        ArsenalTile(modifier=Modifier.weight(1f),name="Bloco",detail="${state.blocksRemaining} disp.",
            icon=Icons.Rounded.GridView,selected=tool==PlacementTool.BLOCK,
            enabled=editable && (state.blocksRemaining>0||tool==PlacementTool.BLOCK),
            tag="tool_block",onClick=onBlock,largeControls=largeControls)
    }
    val towerTile: @Composable RowScope.(TowerType) -> Unit = { type ->
        val spec=config.towerConfig(type)
        val icon=when(type){
            TowerType.BASIC->Icons.Rounded.Shield;TowerType.IMPACT->Icons.Rounded.FlashOn
            TowerType.WATCH->Icons.Rounded.MyLocation;TowerType.BOITATA->Icons.Rounded.FlashOn
            TowerType.CAIPORA->Icons.Rounded.Shield;TowerType.CARCARA->Icons.Rounded.MyLocation;TowerType.IMPIEDOSO->Icons.Rounded.FlashOn
        }
        ArsenalTile(modifier=Modifier.weight(1f),name=if (type==TowerType.IMPACT) "Papo Solar" else spec.label,detail=if(config.towerUnlocked(type,state.waveNumber)) "${spec.costCoins} moedas" else "Onda 30",icon=icon,
            selected=tool==PlacementTool.TOWER&&chosenTower==type,
            enabled=editable&&config.towerUnlocked(type,state.waveNumber)&&(state.coins>=spec.costCoins||(tool==PlacementTool.TOWER&&chosenTower==type)),
            tag="tool_tower_${type.name.lowercase()}",onClick={onSelectTower(type)},towerType=type,towerAtlas=towerAtlas,largeControls=largeControls)
    }
    val history: @Composable RowScope.() -> Unit = {
        IconButton(onClick=onUndo,enabled=editable&&state.canUndo,modifier=Modifier.testTag("undo_button")){
            Icon(Icons.AutoMirrored.Rounded.Undo,contentDescription="Desfazer última ação do turno")
        }
        if(editable&&state.checkpoint?.waveNumber==state.waveNumber){
            TextButton(onClick=onRetry,modifier=Modifier.testTag("retry_wave_button"),
                contentPadding=PaddingValues(horizontal=4.dp)){Icon(Icons.Rounded.Refresh,contentDescription=null,modifier=Modifier.size(16.dp));Text("Repetir")}
        }
    }
    BoxWithConstraints(modifier.testTag("arsenal_strip")) {
        if(maxWidth>=690.dp){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.CenterVertically){
                blockTile();TowerType.entries.forEach{towerTile(it)};history()
            }
        }else{
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(1.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.CenterVertically){
                    blockTile();listOf(TowerType.BASIC,TowerType.IMPACT,TowerType.WATCH,TowerType.IMPIEDOSO).forEach{towerTile(it)}
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.CenterVertically){
                    listOf(TowerType.BOITATA,TowerType.CAIPORA,TowerType.CARCARA).forEach{towerTile(it)};history()
                }
            }
        }
    }
}

@Composable
private fun ArsenalTile(
    modifier: Modifier = Modifier,
    name: String,
    detail: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    towerType: TowerType? = null,
    towerAtlas: ImageBitmap? = null,
    largeControls: Boolean = false,
) {
    FilterChip(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.heightIn(min = if(largeControls) 74.dp else 49.dp).testTag(tag),
        label = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if(towerType != null) {
                    Canvas(Modifier.size(if(largeControls) 40.dp else 25.dp)) { drawTower(com.example.game.Tower("icon",GridPos(0,0),type=towerType),false,size.width,size.height,towerAtlas) }
                } else Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(name, style = if(largeControls) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = if(largeControls) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
    )
}
