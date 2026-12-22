package com.example

import com.example.ui.storyBeatAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryBeatTest {
    @Test
    fun `interludios acompanham marcos sem criar ondas extras`() {
        assertEquals(listOf(5, 15, 25, 35, 45, 55, 65, 75, 85, 95), (0..95).mapNotNull { storyBeatAfter(it)?.completedWave })
        assertTrue(storyBeatAfter(5)!!.nextCue.contains("prévia azul"))
        assertTrue(storyBeatAfter(25)!!.nextCue.endsWith("?"))
        assertNull(storyBeatAfter(0))
    }
}
