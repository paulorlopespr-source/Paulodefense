package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R

private val CordelPaper = Color(0xFFF5E5BE)
private val CordelInk = Color(0xFF30271B)
private val CordelAccent = Color(0xFF754925)
private val CordelRule = Color(0xFFAF8753)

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
Governo cobra um preço
até na água que há no ar.
Mas Luzia faz promessa:
água é direito, não favor.""",
)

@Composable
internal fun StoryPrologue(
    onClose: () -> Unit,
    beat: StoryBeat? = null,
    densityOverride: Density? = null,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val isIntro = beat == null
    val title = beat?.title ?: "A primeira gota"
    val subtitle = if (isIntro) "SERTÃO DE FERRO   ·   ${page + 1}/${prologueVerses.size}"
        else "DEPOIS DA FASE ${beat?.let { com.example.game.GameConfig().campaignPosition(it.completedWave).stage }}"
    val context = if (isIntro && page == 0)
        "Pedra da Onça. O calor apertou, e as chuvas ficaram mais incertas." else null
    val cue = beat?.nextCue ?: if (page == prologueVerses.lastIndex)
        "Desvie os saqueadores. Proteja a cisterna." else null
    val cta = when {
        beat?.completedWave == 95 -> "Ver resultado"
        !isIntro -> "Voltar ao tabuleiro"
        page < prologueVerses.lastIndex -> "Continuar"
        else -> "Ir ao tabuleiro"
    }
    val onNext: () -> Unit = { if (isIntro && page < prologueVerses.lastIndex) page++ else onClose() }
    val onSkip = if (!isIntro || page < prologueVerses.lastIndex) onClose else null

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides (densityOverride ?: currentDensity)) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val isDesktop = maxWidth >= 1024.dp && maxHeight >= 560.dp
            val isTablet = maxWidth >= 840.dp || (maxWidth >= 600.dp && maxHeight >= 800.dp)
            val wide = shouldSplitStory(maxWidth.value, maxHeight.value)
            val short = maxHeight < 360.dp
            val margin = when {
                isDesktop -> 32.dp
                isTablet -> 28.dp
                short -> 10.dp
                else -> 16.dp
            }
            val gap = when {
                isDesktop -> 20.dp
                isTablet -> 18.dp
                short -> 8.dp
                else -> 12.dp
            }
            val frame = MaterialTheme.shapes.large
            val card = Modifier
                .padding(horizontal = margin, vertical = margin)
                .widthIn(max = when {
                    isDesktop -> 1120.dp
                    isTablet -> 1040.dp
                    else -> 920.dp
                })
                .fillMaxWidth()
                .heightIn(max = when {
                    wide && isDesktop -> 660.dp
                    wide && isTablet -> 620.dp
                    wide -> 490.dp
                    isTablet -> 920.dp
                    else -> 720.dp
                })
                .clip(frame)
                .background(Brush.verticalGradient(listOf(CordelPaper, Color(0xFFE4CB96))))
                .border(1.dp, CordelRule, frame)
                .padding(gap)
                .testTag("story_prologue")
            val paper: @Composable (Modifier) -> Unit = { modifier ->
                CordelPage(modifier, subtitle, title, context, beat?.verses ?: prologueVerses[page], cue, cta, onNext, onSkip, short)
            }
            val illustrationHeight = (maxHeight * when {
                short -> 0.20f
                isDesktop -> 0.44f
                isTablet -> 0.40f
                else -> 0.32f
            }).coerceIn(60.dp, when {
                isDesktop -> 420.dp
                isTablet -> 400.dp
                else -> 266.dp
            })
            if (wide) {
                Row(card.fillMaxHeight(0.94f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    LuziaIllustration(Modifier.weight(1.12f).fillMaxHeight())
                    paper(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(card.fillMaxHeight(0.92f), verticalArrangement = Arrangement.spacedBy(gap)) {
                    LuziaIllustration(Modifier.fillMaxWidth().height(illustrationHeight))
                    paper(Modifier.weight(1f).fillMaxWidth())
                }
            }
            }
        }
    }
}

@Composable
private fun LuziaIllustration(modifier: Modifier) {
    val ripple by rememberInfiniteTransition(label = "água").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "primeira gota",
    )
    val artShape = MaterialTheme.shapes.medium
    Box(
        modifier = modifier.clip(artShape).background(Color(0xFFE4C997))
            .border(1.dp, CordelRule, artShape).padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.pedra_da_onca_luzia),
            contentDescription = "Luzia junto à cisterna de Pedra da Onça",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Canvas(Modifier.align(Alignment.BottomEnd).padding(7.dp).size(18.dp)) {
            drawOval(
                color = Color(0xFF267186).copy(alpha = (1f - ripple) * 0.8f),
                topLeft = Offset(size.width * (0.5f - ripple * 0.5f), size.height * (0.6f - ripple * 0.24f)),
                size = Size(size.width * ripple, size.height * ripple * 0.48f),
                style = Stroke(width = 1.3.dp.toPx()),
            )
            drawCircle(Color(0xFF24788C), size.minDimension * 0.10f, center)
        }
    }
}

@Composable
private fun CordelPage(
    modifier: Modifier,
    subtitle: String,
    title: String,
    context: String?,
    verses: String,
    cue: String?,
    cta: String,
    onNext: () -> Unit,
    onSkip: (() -> Unit)?,
    short: Boolean,
) {
    val typography = MaterialTheme.typography
    val sheet = MaterialTheme.shapes.medium
    Column(
        modifier.clip(sheet)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF2D2), CordelPaper)))
            .border(1.dp, CordelRule, sheet)
            .padding(horizontal = if (short) 9.dp else 14.dp, vertical = if (short) 5.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(subtitle, style = typography.labelMedium, color = CordelAccent)
            Text(title, style = typography.headlineSmall, color = CordelInk, fontFamily = FontFamily.Serif)
            if (context != null) Text(context, style = typography.bodySmall, color = CordelInk)
            Text(verses, style = typography.bodyLarge, color = CordelInk, fontFamily = FontFamily.Serif)
            if (cue != null) Text(cue, style = typography.labelLarge, color = Color(0xFF275662))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
            if (onSkip != null) {
                TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Pular", color = CordelAccent)
                }
            }
            Button(
                onClick = onNext,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CordelAccent, contentColor = Color.White),
            ) { Text(cta) }
        }
    }
}
