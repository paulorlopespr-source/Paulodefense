package com.example.ui

/** Keep illustrated cordel as two panels only when both have enough horizontal space. */
internal fun shouldSplitStory(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 520f && widthDp >= heightDp * 1.12f
