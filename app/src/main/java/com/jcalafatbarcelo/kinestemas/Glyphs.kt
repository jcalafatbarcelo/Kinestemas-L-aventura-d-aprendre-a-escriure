package com.jcalafatbarcelo.kinestemas

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A point in a 0..100 x 0..100 glyph box (y grows downwards). */
data class Pt(val x: Float, val y: Float)

/**
 * Stroke definitions for tracing: each glyph is a list of strokes in writing
 * order; each stroke is a polyline. Coordinates are hand-authored teaching
 * skeletons (print letters), not font outlines.
 */
object Glyphs {

    private fun line(vararg pts: Pair<Float, Float>): List<Pt> =
        pts.map { Pt(it.first, it.second) }

    /** Arc centred (cx,cy); angles in degrees, 0 = right, growing clockwise. */
    private fun arc(
        cx: Float, cy: Float, rx: Float, ry: Float,
        fromDeg: Float, toDeg: Float, steps: Int = 24,
    ): List<Pt> = (0..steps).map { i ->
        val a = (fromDeg + (toDeg - fromDeg) * i / steps) * PI / 180.0
        Pt(cx + rx * cos(a).toFloat(), cy + ry * sin(a).toFloat())
    }

    private fun join(vararg parts: List<Pt>): List<Pt> = parts.flatMap { it }

    val strokes: Map<Char, List<List<Pt>>> = buildMap {
        // ---------- Uppercase ----------
        put('A', listOf(
            line(20f to 85f, 50f to 15f, 80f to 85f),
            line(33f to 62f, 67f to 62f),
        ))
        put('B', listOf(
            line(30f to 15f, 30f to 85f),
            join(line(30f to 15f, 52f to 15f), arc(52f, 32f, 18f, 17f, -90f, 90f), line(30f to 49f)),
            join(line(30f to 49f, 55f to 49f), arc(55f, 67f, 20f, 18f, -90f, 90f), line(30f to 85f)),
        ))
        put('C', listOf(arc(52f, 50f, 30f, 35f, -55f, -305f, 32)))
        put('Ç', listOf(
            arc(52f, 44f, 30f, 32f, -55f, -305f, 32),
            line(58f to 78f, 50f to 88f, 40f to 90f, 34f to 84f),
        ))
        put('D', listOf(
            line(30f to 15f, 30f to 85f),
            join(line(30f to 15f, 50f to 15f), arc(50f, 50f, 26f, 35f, -90f, 90f, 28), line(30f to 85f)),
        ))
        put('E', listOf(
            line(72f to 15f, 30f to 15f, 30f to 85f, 72f to 85f),
            line(30f to 50f, 62f to 50f),
        ))
        put('F', listOf(
            line(72f to 15f, 30f to 15f, 30f to 85f),
            line(30f to 50f, 60f to 50f),
        ))
        put('G', listOf(
            join(arc(52f, 50f, 30f, 35f, -55f, -300f, 32), line(82f to 62f, 82f to 85f)),
            line(56f to 62f, 82f to 62f),
        ))
        put('H', listOf(
            line(28f to 15f, 28f to 85f),
            line(72f to 15f, 72f to 85f),
            line(28f to 50f, 72f to 50f),
        ))
        put('I', listOf(
            line(50f to 15f, 50f to 85f),
            line(32f to 15f, 68f to 15f),
            line(32f to 85f, 68f to 85f),
        ))
        put('J', listOf(
            join(line(68f to 15f, 68f to 70f), arc(48f, 70f, 20f, 16f, 0f, 160f)),
            line(50f to 15f, 84f to 15f),
        ))
        put('K', listOf(
            line(30f to 15f, 30f to 85f),
            line(70f to 15f, 32f to 52f),
            line(42f to 44f, 72f to 85f),
        ))
        put('L', listOf(line(32f to 15f, 32f to 85f, 72f to 85f)))
        put('M', listOf(line(18f to 85f, 18f to 15f, 50f to 58f, 82f to 15f, 82f to 85f)))
        put('N', listOf(line(26f to 85f, 26f to 15f, 74f to 85f, 74f to 15f)))
        put('Ñ', listOf(
            line(26f to 88f, 26f to 26f, 74f to 88f, 74f to 26f),
            join(arc(38f, 14f, 12f, 6f, 180f, 360f, 12), arc(62f, 14f, 12f, 6f, 180f, 0f, 12)),
        ))
        put('O', listOf(arc(50f, 50f, 30f, 36f, -90f, 270f, 36)))
        put('P', listOf(
            line(30f to 85f, 30f to 15f),
            join(line(30f to 15f, 54f to 15f), arc(54f, 33f, 20f, 18f, -90f, 90f), line(30f to 51f)),
        ))
        put('Q', listOf(
            arc(50f, 48f, 30f, 34f, -90f, 270f, 36),
            line(58f to 66f, 80f to 88f),
        ))
        put('R', listOf(
            line(30f to 85f, 30f to 15f),
            join(line(30f to 15f, 54f to 15f), arc(54f, 33f, 20f, 18f, -90f, 90f), line(30f to 51f)),
            line(48f to 51f, 74f to 85f),
        ))
        put('S', listOf(join(
            arc(52f, 33f, 22f, 18f, -50f, -260f, 24),
            arc(48f, 67f, 24f, 18f, -100f, 150f, 24),
        )))
        put('T', listOf(
            line(20f to 15f, 80f to 15f),
            line(50f to 15f, 50f to 85f),
        ))
        put('U', listOf(join(
            line(26f to 15f, 26f to 58f),
            arc(50f, 58f, 24f, 27f, 180f, 0f, 24),
            line(74f to 58f, 74f to 15f),
        )))
        put('V', listOf(line(22f to 15f, 50f to 85f, 78f to 15f)))
        put('W', listOf(line(12f to 15f, 28f to 85f, 50f to 32f, 72f to 85f, 88f to 15f)))
        put('X', listOf(
            line(26f to 15f, 74f to 85f),
            line(74f to 15f, 26f to 85f),
        ))
        put('Y', listOf(
            line(24f to 15f, 50f to 48f, 76f to 15f),
            line(50f to 48f, 50f to 85f),
        ))
        put('Z', listOf(line(26f to 15f, 76f to 15f, 26f to 85f, 76f to 85f)))

        // ---------- Lowercase ----------
        put('a', listOf(
            arc(46f, 62f, 24f, 23f, -90f, 270f, 32),
            line(70f to 39f, 70f to 85f),
        ))
        put('b', listOf(
            line(30f to 15f, 30f to 85f),
            arc(52f, 62f, 22f, 23f, -90f, 270f, 32),
        ))
        put('c', listOf(arc(50f, 62f, 24f, 23f, -55f, -305f, 28)))
        put('ç', listOf(
            arc(50f, 58f, 24f, 22f, -55f, -305f, 28),
            line(56f to 82f, 48f to 92f, 38f to 94f, 32f to 88f),
        ))
        put('d', listOf(
            arc(48f, 62f, 22f, 23f, -90f, 270f, 32),
            line(70f to 15f, 70f to 85f),
        ))
        put('e', listOf(join(
            line(28f to 58f, 72f to 58f),
            arc(50f, 62f, 23f, 23f, -30f, -330f, 30),
        )))
        put('f', listOf(
            join(arc(56f, 26f, 14f, 12f, -20f, -190f, 16), line(42f to 26f, 42f to 85f)),
            line(28f to 48f, 58f to 48f),
        ))
        put('g', listOf(
            arc(48f, 56f, 22f, 22f, -90f, 270f, 32),
            join(line(70f to 34f, 70f to 82f), arc(50f, 82f, 20f, 12f, 0f, 190f, 18)),
        ))
        put('h', listOf(
            line(30f to 15f, 30f to 85f),
            join(line(30f to 58f, 32f to 44f), arc(50f, 58f, 20f, 19f, 180f, 0f, 18), line(70f to 58f, 70f to 85f)),
        ))
        put('i', listOf(
            line(50f to 42f, 50f to 85f),
            line(50f to 24f, 50f to 27f),
        ))
        put('j', listOf(
            join(line(62f to 42f, 62f to 80f), arc(46f, 80f, 16f, 12f, 0f, 160f, 16)),
            line(62f to 24f, 62f to 27f),
        ))
        put('k', listOf(
            line(32f to 15f, 32f to 85f),
            line(64f to 40f, 34f to 64f),
            line(44f to 56f, 68f to 85f),
        ))
        put('l', listOf(line(50f to 15f, 50f to 85f)))
        put('m', listOf(
            line(18f to 85f, 18f to 40f),
            join(arc(34f, 56f, 16f, 16f, 180f, 0f, 16), line(50f to 56f, 50f to 85f)),
            join(arc(66f, 56f, 16f, 16f, 180f, 0f, 16), line(82f to 56f, 82f to 85f)),
        ))
        put('n', listOf(
            line(26f to 85f, 26f to 40f),
            join(arc(50f, 60f, 24f, 20f, 180f, 0f, 20), line(74f to 60f, 74f to 85f)),
        ))
        put('ñ', listOf(
            line(26f to 88f, 26f to 46f),
            join(arc(50f, 64f, 24f, 20f, 180f, 0f, 20), line(74f to 64f, 74f to 88f)),
            join(arc(38f, 32f, 12f, 6f, 180f, 360f, 12), arc(62f, 32f, 12f, 6f, 180f, 0f, 12)),
        ))
        put('o', listOf(arc(50f, 62f, 24f, 23f, -90f, 270f, 32)))
        put('p', listOf(
            line(30f to 40f, 30f to 95f),
            arc(52f, 62f, 22f, 22f, -90f, 270f, 32),
        ))
        put('q', listOf(
            arc(48f, 62f, 22f, 22f, -90f, 270f, 32),
            line(70f to 40f, 70f to 95f),
        ))
        put('r', listOf(
            line(30f to 85f, 30f to 40f),
            join(arc(48f, 54f, 18f, 14f, 180f, -40f, 18)),
        ))
        put('s', listOf(join(
            arc(52f, 52f, 19f, 14f, -50f, -260f, 20),
            arc(48f, 73f, 21f, 14f, -100f, 150f, 20),
        )))
        put('t', listOf(
            join(line(50f to 22f, 50f to 74f), arc(60f, 74f, 12f, 11f, 180f, 60f, 12)),
            line(30f to 46f, 70f to 46f),
        ))
        put('u', listOf(
            join(line(28f to 40f, 28f to 64f), arc(49f, 64f, 21f, 21f, 180f, 0f, 20), line(70f to 64f, 70f to 85f)),
            line(70f to 40f, 70f to 85f),
        ))
        put('v', listOf(line(26f to 40f, 50f to 85f, 74f to 40f)))
        put('w', listOf(line(14f to 40f, 28f to 85f, 50f to 48f, 72f to 85f, 86f to 40f)))
        put('x', listOf(
            line(30f to 40f, 70f to 85f),
            line(70f to 40f, 30f to 85f),
        ))
        put('y', listOf(
            line(28f to 40f, 50f to 68f, 72f to 40f),
            join(line(50f to 68f, 50f to 84f), arc(40f, 84f, 12f, 9f, 0f, 160f, 12)),
        ))
        put('z', listOf(line(30f to 40f, 72f to 40f, 30f to 85f, 72f to 85f)))

        // ---------- Digits ----------
        put('0', listOf(arc(50f, 50f, 26f, 36f, -90f, 270f, 36)))
        put('1', listOf(
            line(36f to 30f, 54f to 15f, 54f to 85f),
            line(34f to 85f, 74f to 85f),
        ))
        put('2', listOf(join(
            arc(50f, 36f, 22f, 21f, 180f, 40f, 24),
            line(68f to 48f, 30f to 85f, 74f to 85f),
        )))
        put('3', listOf(join(
            arc(50f, 33f, 21f, 18f, -140f, 110f, 24),
            arc(50f, 67f, 23f, 18f, -110f, 160f, 24),
        )))
        put('4', listOf(
            line(62f to 85f, 62f to 15f, 24f to 64f, 80f to 64f),
        ))
        put('5', listOf(join(
            line(70f to 15f, 34f to 15f, 34f to 46f),
            arc(50f, 64f, 22f, 21f, -130f, 150f, 26),
        )))
        put('6', listOf(join(
            arc(54f, 34f, 20f, 20f, -30f, -210f, 20),
            arc(50f, 64f, 23f, 22f, -90f, 270f, 32),
        )))
        put('7', listOf(line(26f to 15f, 76f to 15f, 44f to 85f)))
        put('8', listOf(
            arc(50f, 33f, 19f, 18f, -90f, 270f, 30),
            arc(50f, 67f, 23f, 19f, -90f, 270f, 32),
        ))
        put('9', listOf(join(
            arc(50f, 36f, 23f, 22f, -90f, 270f, 32),
            arc(46f, 66f, 20f, 20f, 30f, 210f, 20),
        )))
    }

    fun forChar(c: Char): List<List<Pt>> {
        strokes[c]?.let { return it }
        // Accented vowels (mà, ratolí...): base letter plus the accent stroke.
        val accents = mapOf(
            'à' to 'a', 'á' to 'a', 'è' to 'e', 'é' to 'e', 'ì' to 'i', 'í' to 'i',
            'ò' to 'o', 'ó' to 'o', 'ù' to 'u', 'ú' to 'u', 'ü' to 'u', 'ï' to 'i',
            'À' to 'A', 'Á' to 'A', 'È' to 'E', 'É' to 'E', 'Ì' to 'I', 'Í' to 'I',
            'Ò' to 'O', 'Ó' to 'O', 'Ù' to 'U', 'Ú' to 'U',
        )
        accents[c]?.let { base ->
            val grave = c in "àèìòùÀÈÌÒÙ"
            val accent = if (grave) line(42f to 6f, 58f to 16f) else line(58f to 6f, 42f to 16f)
            return strokes.getValue(base) + listOf(accent)
        }
        return strokes[c.uppercaseChar()] ?: listOf(line(50f to 15f, 50f to 85f))
    }

    /** Direction category of a stroke, for the kinesteme colour code. */
    enum class Dir { DOWN, RIGHT, DIAGONAL, CURVE, DETAIL }

    fun direction(stroke: List<Pt>, index: Int, total: Int): Dir {
        if (stroke.size < 2) return Dir.DETAIL
        val dx = stroke.last().x - stroke.first().x
        val dy = stroke.last().y - stroke.first().y
        val length = pathLength(stroke)
        val straight = kotlin.math.hypot(dx, dy)
        if (length > 1.45f * straight && length > 40f) return Dir.CURVE
        if (length < 26f) return Dir.DETAIL
        val adx = kotlin.math.abs(dx)
        val ady = kotlin.math.abs(dy)
        return when {
            dy > 18f && ady > 1.8f * adx -> Dir.DOWN
            dx > 18f && adx > 1.8f * ady -> Dir.RIGHT
            else -> Dir.DIAGONAL
        }
    }

    fun pathLength(stroke: List<Pt>): Float {
        var total = 0f
        for (i in 1 until stroke.size) {
            total += kotlin.math.hypot(stroke[i].x - stroke[i - 1].x, stroke[i].y - stroke[i - 1].y)
        }
        return total
    }

    /** Evenly spaced sample points along a stroke (for demo + scoring). */
    fun sample(stroke: List<Pt>, count: Int): List<Pt> {
        if (stroke.size < 2 || count < 2) return stroke
        val total = pathLength(stroke)
        if (total == 0f) return List(count) { stroke.first() }
        val out = mutableListOf<Pt>()
        var seg = 1
        var segStartDist = 0f
        var segLen = kotlin.math.hypot(stroke[1].x - stroke[0].x, stroke[1].y - stroke[0].y)
        for (i in 0 until count) {
            val d = total * i / (count - 1)
            while (seg < stroke.size - 1 && segStartDist + segLen < d) {
                segStartDist += segLen
                seg++
                segLen = kotlin.math.hypot(stroke[seg].x - stroke[seg - 1].x, stroke[seg].y - stroke[seg - 1].y)
            }
            val t = if (segLen == 0f) 0f else ((d - segStartDist) / segLen).coerceIn(0f, 1f)
            out += Pt(
                stroke[seg - 1].x + (stroke[seg].x - stroke[seg - 1].x) * t,
                stroke[seg - 1].y + (stroke[seg].y - stroke[seg - 1].y) * t,
            )
        }
        return out
    }
}
