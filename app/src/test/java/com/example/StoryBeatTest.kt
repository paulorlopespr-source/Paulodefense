package com.example

import com.example.ui.storyBeatAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryBeatTest {
    @Test
    fun `interludios acompanham marcos sem criar ondas extras`() {
        assertEquals(listOf(1, 3, 6), (0..8).mapNotNull { storyBeatAfter(it)?.completedWave })
        assertTrue(storyBeatAfter(1)!!.nextCue.contains("prévia azul"))
        assertTrue(storyBeatAfter(6)!!.nextCue.endsWith("?"))
        assertNull(storyBeatAfter(0))
    }
}
