package com.kitsuneproject.lletresmagiques.ui.missions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitsuneproject.lletresmagiques.Difficulty
import com.kitsuneproject.lletresmagiques.Glyphs
import com.kitsuneproject.lletresmagiques.Lang
import com.kitsuneproject.lletresmagiques.LetterData
import com.kitsuneproject.lletresmagiques.Mission
import com.kitsuneproject.lletresmagiques.Player
import com.kitsuneproject.lletresmagiques.QuestSheetTexture
import com.kitsuneproject.lletresmagiques.SheetPin
import com.kitsuneproject.lletresmagiques.StarsRow
import com.kitsuneproject.lletresmagiques.dirColor
import com.kitsuneproject.lletresmagiques.handEmoji
import com.kitsuneproject.lletresmagiques.ui.components.ShieldIcon
import com.kitsuneproject.lletresmagiques.ui.theme.GoldFrame
import com.kitsuneproject.lletresmagiques.ui.theme.ParchmentCard
import kotlin.math.min

/** Letter drawn with its stroke-direction colours, like the Muse cards. */
@Composable
private fun ColouredGlyph(item: String, modifier: Modifier = Modifier) {
    val strokes = remember(item) { item.flatMap { Glyphs.forChar(it) } }
    Canvas(modifier) {
        val scale = min(size.width, size.height) / 100f
        val ox = (size.width - 100f * scale) / 2f
        val oy = (size.height - 100f * scale) / 2f
        strokes.forEachIndexed { i, stroke ->
            val path = Path()
            stroke.forEachIndexed { j, pt ->
                val x = ox + pt.x * scale
                val y = oy + pt.y * scale
                if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                dirColor(Glyphs.direction(stroke, i, strokes.size)),
                style = Stroke(width = 7f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
@Composable
internal fun GridItemCard(
    data: LetterData,
    lang: Lang,
    player: Player,
    mission: Mission,
    item: String,
    onItem: (String) -> Unit,
) {
    val info = data.letters[item.uppercase()]
    val best = Difficulty.entries.maxOf { player.starsFor(lang, mission, item, it) }
    val levelBadge = player.highestUnlocked(lang, mission, item).ordinal + 1
    // Original Muse quest-sheet template, converted to Compose: the sheet
    // artwork already carries the corner leaves, so content sits in flow
    // inside its frame — glyph, gesture+sound, then a bottom row with the
    // stars on the left and the shield badge on the right. Nothing is
    // overlaid, so the shield never covers the letter and no leaf sits
    // over the shield number.
    Box {
        Card(
            modifier = Modifier.fillMaxWidth()
                .aspectRatio(if (mission == Mission.WORDS) 1.25f else 0.72f)
                .clickable { onItem(item) },
            colors = CardDefaults.cardColors(containerColor = ParchmentCard),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, GoldFrame),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Box(Modifier.fillMaxSize()) {
                QuestSheetTexture(Modifier.matchParentSize(), wide = mission == Mission.WORDS)
                Column(
                    Modifier.fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (mission == Mission.WORDS) {
                        Text(item, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    } else {
                        ColouredGlyph(item, Modifier.size(54.dp))
                    }
                    if (info != null && mission != Mission.WORDS) {
                        Text(
                            "${handEmoji(item)} ${info.sound.ifEmpty { "—" }}",
                            fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StarsRow(best, fontSize = 15)
                        ShieldIcon(Difficulty.entries[levelBadge-1], Modifier.height(24.dp))
                    }
                }
            }
        }
        SheetPin(Modifier.align(Alignment.TopCenter).offset(y = (-10).dp).size(16.dp))
    }
}
