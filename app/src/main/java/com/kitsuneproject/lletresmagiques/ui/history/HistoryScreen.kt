package com.kitsuneproject.lletresmagiques.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitsuneproject.lletresmagiques.ui.profiles.AvatarImage
import com.kitsuneproject.lletresmagiques.Difficulty
import com.kitsuneproject.lletresmagiques.Lang
import com.kitsuneproject.lletresmagiques.Mission
import com.kitsuneproject.lletresmagiques.Player
import com.kitsuneproject.lletresmagiques.StarsRow
import com.kitsuneproject.lletresmagiques.missionEmoji
import com.kitsuneproject.lletresmagiques.missionLabel
import com.kitsuneproject.lletresmagiques.ui.difficultyLabel
import com.kitsuneproject.lletresmagiques.ui.t
import com.kitsuneproject.lletresmagiques.ui.components.ShieldIcon
import com.kitsuneproject.lletresmagiques.ui.components.TopBar
import com.kitsuneproject.lletresmagiques.ui.theme.GoldFrame
import com.kitsuneproject.lletresmagiques.ui.theme.ParchmentCard
import com.kitsuneproject.lletresmagiques.ui.theme.SkyPale
import com.kitsuneproject.lletresmagiques.ui.theme.WoodDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HistoryScreen(lang: Lang, player: Player, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(SkyPale)) {
        TopBar(t(lang, "La meva història", "Mi historia"), onBack)
        Column(
            Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp))
                .background(ParchmentCard).border(2.dp, WoodDark, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment=Alignment.CenterVertically){AvatarImage(player.avatar,Modifier.size(52.dp));Spacer(Modifier.size(10.dp));Text(player.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)}
            Text(
                "Català: ⭐ ${player.totalStars(Lang.CA)} · Español: ⭐ ${player.totalStars(Lang.ES)}",
                fontSize = 17.sp,
            )
            // Stars per shield level in the current language.
            Difficulty.entries.forEach { difficulty ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    ShieldIcon(difficulty, Modifier.height(28.dp))
                    Text(
                        "${difficultyLabel(lang, difficulty)}: ⭐ ${player.totalStars(lang, difficulty)}",
                        fontSize = 16.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Mission.entries.forEach { mission ->
                val prefix = "${lang.code}:${mission.name}:"
                val done = player.progress.keys
                    .filter { it.startsWith(prefix) }
                    .map { it.removePrefix(prefix).substringBeforeLast(":") }
                    .distinct().size
                val stars = player.progress.entries
                    .filter { it.key.startsWith(prefix) }
                    .sumOf { it.value }
                Text(
                    "${missionEmoji(mission)} ${missionLabel(lang, mission)}: " +
                        "$done · ⭐ $stars",
                    fontSize = 15.sp, color = Color.Gray,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (player.attempts.isEmpty()) {
            Text(
                t(lang, "Encara no hi ha reptes. A jugar! 🐉", "Todavía no hay retos. ¡A jugar! 🐉"),
                modifier = Modifier.padding(16.dp), fontSize = 18.sp,
            )
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            items(player.attempts.reversed().take(100)) { a ->
                val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(Date(a.epochMs))
                val attemptMission = Mission.entries.firstOrNull { it.name == a.mission }
                val attemptLang = if (a.lang == Lang.ES.code) Lang.ES else Lang.CA
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                        .border(3.dp, GoldFrame, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            a.item, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            ShieldIcon(a.difficulty, Modifier.height(24.dp))
                            Text(
                                (attemptMission?.let {
                                    "${missionEmoji(it)} ${missionLabel(lang, it)} · "
                                } ?: "") +
                                    "${difficultyLabel(lang, a.difficulty)} · " +
                                    if (attemptLang == Lang.CA) "Català" else "Español",
                                fontSize = 13.sp, color = WoodDark,
                            )
                        }
                    }
                    StarsRow(a.stars)
                    Spacer(Modifier.size(10.dp))
                    Text(date, fontSize = 13.sp, color = Color.Gray)
                }
            }
        }
    }
}
