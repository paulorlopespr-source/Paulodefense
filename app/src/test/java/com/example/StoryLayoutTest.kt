package com.example

import com.example.ui.shouldSplitStory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryLayoutTest {
    @Test fun landscapeHasIllustrationAndPaperAlongside() {
        assertTrue(shouldSplitStory(640f, 300f))
        assertTrue(shouldSplitStory(1280f, 800f))
    }

    @Test fun narrowPreviewAndPortraitStackPanels() {
        assertFalse(shouldSplitStory(500f, 280f))
        assertFalse(shouldSplitStory(360f, 760f))
        assertFalse(shouldSplitStory(800f, 1280f))
    }
}
