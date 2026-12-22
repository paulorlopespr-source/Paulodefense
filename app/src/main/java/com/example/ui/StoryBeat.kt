package com.example.ui

internal data class StoryBeat(
    val completedWave: Int,
    val title: String,
    val verses: String,
    val nextCue: String,
)

internal fun storyBeatAfter(completedWave: Int): StoryBeat? = when (completedWave) {
    5 -> StoryBeat(
        5,
        "A água não vai sozinha",
        """Zé da Ferrugem caiu
na poeira do sertão.
Queria a água do povo,
tomar conta do portão.
Mas o cantil tinha um selo:
era de outro patrão.""",
        "Antes da próxima onda, escolha Bloco e toque numa casa marcada no trajeto. A prévia azul mostra o desvio. Toque em Colocar para confirmar, ou teste outra casa.",
    )
    15 -> StoryBeat(
        15,
        "A marca na chapa",
        """Bento do Açude mandava
cobrar água do povão.
Só o governo a daria
como esmola ou concessão.
Luzia não se curvava
a tão injusta taxação.""",
        "A nova onda pode passar longe das suas torres. Use a prévia para decidir onde vale pôr seu próximo bloco.",
    )
    25 -> StoryBeat(
        25,
        "A estação que respondeu",
        """Severino da Seca trouxe
máquinas de repressão.
Luzia defendeu o direito
de fazer água no chão.
Um rádio chiou de repente:
«A rede quer rendição.»""",
        "A cisterna está a salvo. Mas quem ligou uma estação que ninguém visitava há anos?",
    )
    in listOf(35,45,55,65,75,85,95) -> StoryBeat(
        completedWave,
        if (completedWave == 95) "A água é do povo" else "O povo em mutirão",
        """A terra tem sua memória
e o povo não perde a mão.
Cada pedra guarda história,
cada gota é união.
Nem seca nem ferro vencem
quem trabalha em mutirão.""",
        if (completedWave == 95) "Pedra da Onça resistiu." else "Prepare a próxima defesa.",
    )
    else -> null
}
