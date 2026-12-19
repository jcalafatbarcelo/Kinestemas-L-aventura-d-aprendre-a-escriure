package com.kitsuneproject.lletresmagiques

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphsTest {
    @Test
    fun `alphabet and digits have nonempty strokes with finite coordinates`() {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZÇÑabcdefghijklmnopqrstuvwxyzçñ0123456789"
        for (char in chars) {
            val strokes = Glyphs.strokes[char]
            assertTrue("Missing glyph $char", !strokes.isNullOrEmpty())
            for (stroke in strokes.orEmpty()) {
                assertTrue("Empty stroke in $char", stroke.size >= 2)
                assertTrue("Invalid coordinate in $char", stroke.all { it.x.isFinite() && it.y.isFinite() })
                assertTrue("Zero length stroke in $char", Glyphs.pathLength(stroke) > 0f)
            }
        }
    }

    @Test
    fun `accented vowels preserve base strokes and add accent`() {
        for ((accented, base) in listOf('à' to 'a', 'é' to 'e', 'À' to 'A', 'Ó' to 'O')) {
            val baseStrokes = Glyphs.forChar(base)
            val accentedStrokes = Glyphs.forChar(accented)
            assertEquals(baseStrokes.size + 1, accentedStrokes.size)
            assertEquals(baseStrokes, accentedStrokes.dropLast(1))
            assertTrue(Glyphs.pathLength(accentedStrokes.last()) > 0f)
        }
    }

    @Test
    fun `sample follows distance along a stroke and handles degenerate input`() {
        val stroke = listOf(Pt(0f, 0f), Pt(3f, 0f), Pt(3f, 4f))
        assertEquals(7f, Glyphs.pathLength(stroke), 0.0001f)
        val samples = Glyphs.sample(stroke, 3)
        assertEquals(3, samples.size)
        assertEquals(Pt(0f, 0f), samples.first())
        assertEquals(3f, samples[1].x, 0.0001f)
        assertEquals(0.5f, samples[1].y, 0.0001f)
        assertEquals(Pt(3f, 4f), samples.last())
        assertTrue(Glyphs.sample(emptyList(), 3).isEmpty())
        assertEquals(List(3) { Pt(1f, 1f) }, Glyphs.sample(listOf(Pt(1f, 1f), Pt(1f, 1f)), 3))
    }

    @Test
    fun `direction distinguishes straight curved and short strokes`() {
        fun direction(vararg points: Pt) = Glyphs.direction(points.toList(), 0, 1)
        assertEquals(Glyphs.Dir.DOWN, direction(Pt(10f, 10f), Pt(10f, 80f)))
        assertEquals(Glyphs.Dir.RIGHT, direction(Pt(10f, 10f), Pt(80f, 10f)))
        assertEquals(Glyphs.Dir.DIAGONAL, direction(Pt(10f, 10f), Pt(80f, 80f)))
        assertEquals(Glyphs.Dir.CURVE, direction(Pt(10f, 10f), Pt(50f, 80f), Pt(80f, 10f)))
        assertEquals(Glyphs.Dir.DETAIL, direction(Pt(10f, 10f), Pt(15f, 15f)))
        assertEquals(Glyphs.Dir.DETAIL, direction(Pt(10f, 10f)))
    }
}
