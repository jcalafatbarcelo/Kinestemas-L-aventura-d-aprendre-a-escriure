package com.kitsuneproject.lletresmagiques

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class StrokeMatch(
    val targetIndex: Int,
    val userIndex: Int,
    val quality: Float,
    val reversed: Boolean,
)

private fun resampleStroke(stroke: List<Pt>, spacing: Float = 3f): List<Pt> {
    if (stroke.isEmpty()) return emptyList()
    if (stroke.size == 1) return stroke
    return Glyphs.sample(
        stroke,
        max(2, (Glyphs.pathLength(stroke) / spacing).roundToInt() + 1),
    )
}

/** Scores free tracing using coverage, precision, order, direction and extra travel. */
internal fun scoreGlyph(target: List<List<Pt>>, user: List<List<Pt>>): Float {
    val cleanUser = user.filter { it.isNotEmpty() }
    val rawUserPts = cleanUser.flatten()
    val userLength = cleanUser.sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
    val targetLength = target.sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
    if (rawUserPts.size < 8 || userLength < 8f || targetLength == 0f) return 0f

    val targetSamples = target.map { stroke ->
        Glyphs.sample(stroke, max(8, (Glyphs.pathLength(stroke) / 3f).roundToInt()))
    }
    val userSamples = cleanUser.map { resampleStroke(it) }
    val targetPts = targetSamples.flatten()
    val userPts = userSamples.flatten()
    fun nearest(p: Pt, pts: List<Pt>): Float =
        pts.minOf { hypot(p.x - it.x, p.y - it.y) }
    val coverage = targetPts.count { nearest(it, userPts) <= 10f }.toFloat() / targetPts.size
    val precision = userPts.count { nearest(it, targetPts) <= 11f }.toFloat() / userPts.size
    var score = 0.62f * coverage + 0.38f * precision

    // Match each performed stroke to at most one guide stroke, best first.
    // This preserves the order in which the child actually drew them.
    val pairs = mutableListOf<StrokeMatch>()
    target.forEachIndexed { targetIndex, targetStroke ->
        cleanUser.forEachIndexed { userIndex, userStroke ->
            val tPts = targetSamples[targetIndex]
            val uPts = userSamples[userIndex]
            val cov = tPts.count { nearest(it, uPts) <= 10f }.toFloat() / tPts.size
            val prec = uPts.count { nearest(it, tPts) <= 11f }.toFloat() / uPts.size
            val quality = 0.55f * cov + 0.45f * prec
            if (quality < 0.30f) return@forEachIndexed
            val forward = hypot(
                userStroke.first().x - targetStroke.first().x,
                userStroke.first().y - targetStroke.first().y,
            ) + hypot(
                userStroke.last().x - targetStroke.last().x,
                userStroke.last().y - targetStroke.last().y,
            )
            val backward = hypot(
                userStroke.first().x - targetStroke.last().x,
                userStroke.first().y - targetStroke.last().y,
            ) + hypot(
                userStroke.last().x - targetStroke.first().x,
                userStroke.last().y - targetStroke.first().y,
            )
            val userDisplacement = hypot(
                userStroke.last().x - userStroke.first().x,
                userStroke.last().y - userStroke.first().y,
            )
            val reversed = Glyphs.pathLength(targetStroke) >= 15f &&
                userDisplacement >= 10f && backward + 8f < forward
            pairs += StrokeMatch(targetIndex, userIndex, quality, reversed)
        }
    }
    val usedTargets = mutableSetOf<Int>()
    val usedUsers = mutableSetOf<Int>()
    val matched = mutableListOf<StrokeMatch>()
    for (pair in pairs.sortedByDescending { it.quality }) {
        if (pair.targetIndex in usedTargets || pair.userIndex in usedUsers) continue
        usedTargets += pair.targetIndex
        usedUsers += pair.userIndex
        matched += pair
    }
    matched.sortBy { it.userIndex }

    var inversions = 0
    var orderPairs = 0
    for (i in matched.indices) {
        for (j in i + 1 until matched.size) {
            orderPairs++
            if (matched[i].targetIndex > matched[j].targetIndex) inversions++
        }
    }
    if (inversions > 0) {
        score -= 0.22f + 0.04f * (inversions.toFloat() / max(1, orderPairs))
    }

    val reversedLength = matched
        .filter { it.reversed }
        .sumOf { Glyphs.pathLength(target[it.targetIndex]).toDouble() }.toFloat()
    if (reversedLength > 0f) {
        score -= 0.22f + 0.08f * (reversedLength / targetLength)
    }

    val unmatchedLength = cleanUser
        .filterIndexed { index, _ -> index !in usedUsers }
        .sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
    score -= 0.18f * (unmatchedLength / max(1f, userLength))

    val extraRatio = userLength / targetLength
    if (extraRatio > 1.35f) {
        score -= min(0.25f, (extraRatio - 1.35f) * 0.25f)
    }
    return score.coerceIn(0f, 1f)
}

internal fun starsForScore(score: Float): Int = when {
    score >= 0.80f -> 3
    score >= 0.60f -> 2
    score >= 0.40f -> 1
    else -> 0
}

