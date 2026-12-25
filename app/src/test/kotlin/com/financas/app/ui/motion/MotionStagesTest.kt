package com.financas.app.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionStagesTest {

    @Test
    fun `stages and easings start at zero and end at one`() {
        assertEquals(0f, stage(0.1f, 0.2f, 0.6f), 0f)
        assertEquals(0.5f, stage(0.4f, 0.2f, 0.6f), 1e-5f)
        assertEquals(1f, stage(0.9f, 0.2f, 0.6f), 0f)
        listOf(::easeOut, ::easeIn, ::easeOutBack).forEach { easing ->
            assertEquals(0f, easing(0f), 1e-5f)
            assertEquals(1f, easing(1f), 1e-5f)
        }
        assertTrue(easeOutBack(0.8f) > 1f)
    }

    @Test
    fun `printing only moves forward and finishes`() {
        val feed = (0..200).map { stepped(it / 200f, 6) }
        assertEquals(0f, feed.first(), 0f)
        assertEquals(1f, feed.last(), 1e-5f)
        assertTrue(feed.zipWithNext().all { (a, b) -> b >= a - 1e-5f })
    }

    @Test
    fun `opening tiles fill the screen without overlapping`() {
        assertEquals(1.0, OpeningTiles.sumOf { (it.width * it.height).toDouble() }, 1e-4)
        OpeningTiles.forEachIndexed { i, a ->
            OpeningTiles.drop(i + 1).forEach { b -> assertFalse(a.deflate(0.001f).overlaps(b.deflate(0.001f))) }
        }
        val lastTileEnds = (OpeningTiles.lastIndex) * 0.075f + 0.4f
        assertEquals(1f, lastTileEnds, 1e-5f)
    }
}
