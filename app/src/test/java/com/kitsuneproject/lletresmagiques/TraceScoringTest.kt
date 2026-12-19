package com.kitsuneproject.lletresmagiques

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceScoringTest {
    private fun densify(strokes: List<List<Pt>>): List<List<Pt>> = strokes.map { stroke ->
        buildList {
            for (i in 1 until stroke.size) {
                for (k in 0 until 20) {
                    val fraction = k / 20f
                    add(Pt(
                        stroke[i - 1].x + (stroke[i].x - stroke[i - 1].x) * fraction,
                        stroke[i - 1].y + (stroke[i].y - stroke[i - 1].y) * fraction,
                    ))
                }
            }
            add(stroke.last())
        }
    }

    @Test
    fun `perfect trace scores three for every defined glyph`() {
        for ((char, strokes) in Glyphs.strokes) {
            assertEquals("glyph $char", 3, starsForScore(scoreGlyph(strokes, densify(strokes))))
        }
    }

    @Test
    fun `wrong order and reversed direction cost a star`() {
        for (char in listOf('A', 'H', 'i', '4')) {
            val strokes = Glyphs.forChar(char)
            assertEquals("correct $char", 3, starsForScore(scoreGlyph(strokes, densify(strokes))))
            if (strokes.size > 1) {
                val wrongOrder = listOf(strokes[1], strokes[0]) + strokes.drop(2)
                assertEquals("order $char", 2, starsForScore(scoreGlyph(strokes, densify(wrongOrder))))
            }
            val reversed = strokes.mapIndexed { i, stroke -> if (i == 0) stroke.reversed() else stroke }
            assertEquals("direction $char", 2, starsForScore(scoreGlyph(strokes, densify(reversed))))
        }
    }

    @Test
    fun `short input and far away scribbles do not earn three stars`() {
        val strokes = Glyphs.forChar('H')
        assertEquals(0f, scoreGlyph(strokes, emptyList()), 0f)
        assertEquals(0f, scoreGlyph(strokes, listOf(listOf(Pt(1f, 1f), Pt(2f, 2f)))), 0f)
        val scribble = listOf(listOf(Pt(5f, 5f), Pt(95f, 20f), Pt(10f, 45f), Pt(95f, 70f), Pt(5f, 95f), Pt(95f, 95f)))
        val denseScribble = densify(scribble)
        assertTrue(denseScribble.sumOf { it.size } >= 8)
        assertTrue(denseScribble.sumOf { Glyphs.pathLength(it).toDouble() } >= 8.0)
        assertTrue(starsForScore(scoreGlyph(strokes, denseScribble)) <= 1)
    }

    @Test
    fun `score thresholds include their lower boundary`() {
        assertEquals(0, starsForScore(0.399f))
        assertEquals(1, starsForScore(0.4f))
        assertEquals(1, starsForScore(0.599f))
        assertEquals(2, starsForScore(0.6f))
        assertEquals(2, starsForScore(0.799f))
        assertEquals(3, starsForScore(0.8f))
    }
}
