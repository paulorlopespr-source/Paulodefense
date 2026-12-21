package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R

private val prologueVerses = listOf(
    """O futuro trouxe engenho,
mas não trouxe a solução.
Sob o sol, o mandacaru
fez morada no torrão.
E quem não vive de espera
fez da sucata invenção.""",
    """Na sombra do cajueiro,
Luzia abriu a estação.
Caiu um pingo na lata,
fruto de um mutirão.
Quem rondava a colina
viu de longe o clarão.""",
    """Veio bando pela serra,
veio atrás do que roubar.
Coronel quer pôr um preço
até na água que há no ar.
E as máquinas rebeldes
já começam a marchar.""",
)

@Composable
internal fun StoryPrologue(onClose: () -> Unit, beat: StoryBeat? = null) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val isIntro = beat == null
    val ripple by rememberInfiniteTransition(label = "água").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "primeira gota",
    )
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .background(Color(0xFF25251C), MaterialTheme.shapes.large)
                .padding(12.dp)
                .testTag("story_prologue"),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF433E29)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.pedra_da_onca_luzia),
                    contentDescription = "Luzia junto à cisterna de Pedra da Onça",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                Canvas(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(22.dp)) {
                    drawOval(
                        color = Color(0xFF72DBFF).copy(alpha = (1f - ripple) * 0.8f),
                        topLeft = Offset(size.width * (0.5f - ripple * 0.5f), size.height * (0.6f - ripple * 0.24f)),
                        size = Size(size.width * ripple, size.height * ripple * 0.48f),
                        style = Stroke(width = 1.3.dp.toPx()),
                    )
                    drawCircle(Color(0xFFA1E5FF), size.minDimension * 0.10f, Offset(center.x, center.y))
                }
            }
            Column(Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(if (isIntro) "SERTÃO DE FERRO  ·  ${page + 1}/${prologueVerses.size}" else "DEPOIS DA ONDA ${beat?.completedWave}",
                        style = MaterialTheme.typography.labelMedium, color = Color(0xFFF4D68D))
                    Text(beat?.title ?: "A primeira gota", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    if (isIntro && page == 0) {
                        Text("Pedra da Onça. O calor apertou, e as chuvas ficaram mais incertas.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFDDD4B7))
                    }
                    Text(beat?.verses ?: prologueVerses[page], style = MaterialTheme.typography.bodyMedium, color = Color(0xFFF4EAD5))
                    if (beat != null || page == prologueVerses.lastIndex) {
                        Text(beat?.nextCue ?: "Desvie os saqueadores. Proteja a cisterna.", style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF95E1F5))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (beat != null || page < prologueVerses.lastIndex) {
                        TextButton(onClick = onClose) { Text("Pular", color = Color(0xFFF4D68D)) }
                    }
                    Button(onClick = { if (isIntro && page < prologueVerses.lastIndex) page++ else onClose() }) {
                        Text(when {
                            beat?.completedWave == 6 -> "Ver resultado"
                            !isIntro -> "Voltar ao tabuleiro"
                            page < prologueVerses.lastIndex -> "Continuar"
                            else -> "Ir ao tabuleiro"
                        })
                    }
                }
            }
        }
    }
}
