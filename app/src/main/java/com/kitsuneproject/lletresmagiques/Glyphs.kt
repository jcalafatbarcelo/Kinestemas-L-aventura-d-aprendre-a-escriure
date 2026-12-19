package com.kitsuneproject.lletresmagiques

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
            line(54f to 77f, 54f to 85f, 47f to 89f, 41f to 87f),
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
            arc(52f, 50f, 30f, 35f, -55f, -340f, 36),
            line(56f to 62f, 80f to 62f),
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
        put('S', listOf(
            line(
                64f to 20f, 62.48f to 19.07f, 60.31f to 17.72f, 57.74f to 16.38f, 55f to 15.5f,
                51.94f to 15.12f, 48.5f to 15.03f, 45.06f to 15.3f, 42f to 16f, 39.3f to 17.22f,
                36.81f to 18.91f, 34.66f to 20.89f, 33f to 23f, 31.82f to 25.31f, 31.06f to 27.88f,
                30.77f to 30.5f, 31f to 33f, 31.84f to 35.39f, 33.25f to 37.75f, 35.03f to 39.98f,
                37f to 42f, 39.22f to 43.71f, 41.75f to 45.19f, 44.41f to 46.57f, 47f to 48f,
                49.5f to 49.48f, 52f to 50.94f, 54.5f to 52.43f, 57f to 54f, 59.64f to 55.61f,
                62.38f to 57.25f, 64.92f to 59.02f, 67f to 61f, 68.66f to 63.29f, 70f to 65.81f,
                70.84f to 68.43f, 71f to 71f, 70.37f to 73.64f, 69.06f to 76.38f, 67.23f to 78.92f,
                65f to 81f, 62.24f to 82.56f, 58.94f to 83.75f, 55.41f to 84.56f, 52f to 85f,
                48.63f to 85.02f, 45.19f to 84.62f, 41.9f to 83.92f, 39f to 83f, 36.46f to 81.64f,
                34.19f to 79.88f, 32.32f to 78.17f, 31f to 77f,
            ),
        ))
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
            line(52f to 81f, 52f to 89f, 45f to 93f, 39f to 91f),
        ))
        put('d', listOf(
            arc(48f, 62f, 22f, 23f, -90f, 270f, 32),
            line(70f to 15f, 70f to 85f),
        ))
        put('e', listOf(join(
            line(28f to 58f, 71.67f to 58f),
            arc(50f, 62f, 22f, 23f, -10f, -330f, 30),
        )))
        put('f', listOf(
            join(arc(56f, 26f, 14f, 12f, -20f, -180f, 16), line(42f to 85f)),
            line(28f to 48f, 58f to 48f),
        ))
        put('g', listOf(
            arc(48f, 56f, 22f, 22f, -90f, 270f, 32),
            join(line(70f to 34f, 70f to 82f), arc(50f, 82f, 20f, 12f, 0f, 190f, 18)),
        ))
        put('h', listOf(
            line(30f to 15f, 30f to 85f),
            join(arc(50f, 58f, 20f, 18f, 180f, 360f, 18), line(70f to 85f)),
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
            join(arc(34f, 56f, 16f, 16f, 180f, 360f, 16), line(50f to 85f)),
            join(arc(66f, 56f, 16f, 16f, 180f, 360f, 16), line(82f to 85f)),
        ))
        put('n', listOf(
            line(26f to 85f, 26f to 40f),
            join(arc(50f, 60f, 24f, 20f, 180f, 360f, 20), line(74f to 85f)),
        ))
        put('ñ', listOf(
            line(26f to 88f, 26f to 46f),
            join(arc(50f, 64f, 24f, 20f, 180f, 360f, 20), line(74f to 88f)),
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
            arc(48f, 54f, 18f, 14f, 180f, 330f, 18),
        ))
        put('s', listOf(
            line(
                62f to 43f, 60.63f to 42.48f, 58.69f to 41.72f, 56.4f to 40.97f, 54f to 40.5f,
                51.39f to 40.31f, 48.5f to 40.28f, 45.61f to 40.49f, 43f to 41f, 40.65f to 41.89f,
                38.44f to 43.09f, 36.51f to 44.5f, 35f to 46f, 33.91f to 47.63f, 33.19f to 49.44f,
                32.87f to 51.27f, 33f to 53f, 33.66f to 54.63f, 34.81f to 56.22f, 36.3f to 57.7f,
                38f to 59f, 39.95f to 60.05f, 42.19f to 60.91f, 44.59f to 61.68f, 47f to 62.5f,
                49.45f to 63.36f, 52f to 64.22f, 54.55f to 65.09f, 57f to 66f, 59.44f to 66.92f,
                61.88f to 67.84f, 64.12f to 68.85f, 66f to 70f, 67.59f to 71.34f, 68.94f to 72.81f,
                69.82f to 74.38f, 70f to 76f, 69.34f to 77.8f, 68f to 79.75f, 66.16f to 81.58f,
                64f to 83f, 61.4f to 83.92f, 58.31f to 84.5f, 55.07f to 84.83f, 52f to 85f,
                49.09f to 85.03f, 46.19f to 84.88f, 43.45f to 84.53f, 41f to 84f, 38.8f to 83.12f,
                36.81f to 81.94f, 35.16f to 80.79f, 34f to 80f,
            ),
        ))
        put('t', listOf(
            join(line(50f to 22f, 50f to 76f), arc(60f, 76f, 10f, 9f, 180f, 50f, 12)),
            line(30f to 46f, 70f to 46f),
        ))
        put('u', listOf(
            join(line(28f to 40f, 28f to 64f), arc(49f, 64f, 21f, 21f, 180f, 0f, 20), line(70f to 40f)),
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
            join(line(50f to 68f, 50f to 82f), arc(38f, 82f, 12f, 11f, 0f, 150f, 12)),
        ))
        put('z', listOf(line(30f to 40f, 72f to 40f, 30f to 85f, 72f to 85f)))

        // ---------- Digits ----------
        put('0', listOf(arc(50f, 50f, 26f, 36f, -90f, 270f, 36)))
        put('1', listOf(
            line(36f to 30f, 54f to 15f, 54f to 85f),
            line(34f to 85f, 74f to 85f),
        ))
        put('2', listOf(join(
            arc(50f, 36f, 22f, 21f, 180f, 400f, 24),
            line(30f to 85f, 74f to 85f),
        )))
        put('3', listOf(join(
            arc(50f, 33f, 21f, 18f, -140f, 110f, 24),
            arc(50f, 67f, 23f, 18f, -108f, 160f, 24),
        )))
        put('4', listOf(
            line(62f to 85f, 62f to 15f, 24f to 64f, 80f to 64f),
        ))
        put('5', listOf(join(
            line(70f to 15f, 34f to 15f, 34f to 46f),
            arc(50f, 64f, 22f, 21f, -130f, 150f, 26),
        )))
        put('6', listOf(join(
            arc(50f, 42f, 22f, 27f, -50f, -180f, 16),
            line(28f to 64f),
            arc(50f, 64f, 22f, 21f, 180f, 540f, 32),
        )))
        put('7', listOf(line(26f to 15f, 76f to 15f, 44f to 85f)))
        put('8', listOf(
            arc(50f, 32f, 18f, 17f, -90f, 270f, 30),
            arc(50f, 67f, 21f, 18f, -90f, 270f, 32),
        ))
        put('9', listOf(join(
            arc(50f, 36f, 22f, 22f, 0f, -360f, 32),
            line(72f to 72f),
            arc(52f, 72f, 20f, 13f, 0f, 180f, 16),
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
