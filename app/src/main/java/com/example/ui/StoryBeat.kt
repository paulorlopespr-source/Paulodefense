package com.example.ui

internal data class StoryBeat(
    val completedWave: Int,
    val title: String,
    val verses: String,
    val nextCue: String,
)

internal fun storyBeatAfter(completedWave: Int): StoryBeat? = when (completedWave) {
    1 -> StoryBeat(
        1,
        "A água não vai sozinha",
        """Luzia achou lá na terra
um cantil junto ao portão.
O bando não veio à toa:
queria a água do chão.
Se o passo mudar de rumo,
muda a defesa do sertão.""",
        "Antes da próxima onda, escolha Bloco na faixa inferior e toque numa casa livre. Compare a rota atual com a prévia azul; só confirme onde der para desviar sem fechar a passagem.",
    )
    3 -> StoryBeat(
        3,
        "A marca na chapa",
        """Num pedaço de metal
tinha um sol e um brasão.
Luzia já vira a marca
num velho selo de ração.
Tinha dono aquele bando?
Quem puxava o cordão?""",
        "A nova onda pode passar longe das suas torres. Use a prévia para decidir onde vale pôr seu próximo bloco.",
    )
    6 -> StoryBeat(
        6,
        "A estação que respondeu",
        """Quando baixou a poeira,
deu chiado no galpão.
Um repetidor apagado
respondeu à transmissão:
«Pedra da Onça, desligue.
A rede não quer perdão.»""",
        "A cisterna está a salvo. Mas quem ligou uma estação que ninguém visitava há anos?",
    )
    else -> null
}
