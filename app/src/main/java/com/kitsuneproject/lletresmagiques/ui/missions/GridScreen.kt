package com.kitsuneproject.lletresmagiques.ui.missions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitsuneproject.lletresmagiques.GridItemCard
import com.kitsuneproject.lletresmagiques.Lang
import com.kitsuneproject.lletresmagiques.LangStarsBell
import com.kitsuneproject.lletresmagiques.LetterData
import com.kitsuneproject.lletresmagiques.Mission
import com.kitsuneproject.lletresmagiques.Player
import com.kitsuneproject.lletresmagiques.SheetPin
import com.kitsuneproject.lletresmagiques.WoodBoard
import com.kitsuneproject.lletresmagiques.groupSubtitle
import com.kitsuneproject.lletresmagiques.groupTitle
import com.kitsuneproject.lletresmagiques.missionDone
import com.kitsuneproject.lletresmagiques.missionItems
import com.kitsuneproject.lletresmagiques.missionLabel
import com.kitsuneproject.lletresmagiques.ui.components.BackArrow
import com.kitsuneproject.lletresmagiques.ui.t
import com.kitsuneproject.lletresmagiques.ui.theme.Gold
import com.kitsuneproject.lletresmagiques.ui.theme.GreenDark
import com.kitsuneproject.lletresmagiques.ui.theme.ParchmentCard
import com.kitsuneproject.lletresmagiques.ui.theme.SkyPale
import com.kitsuneproject.lletresmagiques.ui.theme.WoodDark

@Composable
internal fun GridScreen(
    data: LetterData,
    lang: Lang,
    player: Player,
    mission: Mission,
    onLang: (Lang) -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
    onItem: (String) -> Unit,
) {
    val items = missionItems(data, lang, mission)
    val done = missionDone(player, lang, mission, items)
    val isLetters = mission == Mission.UPPER || mission == Mission.LOWER
    val groups = listOf("vocales", "continuos", "forzados", "breves", "especiales")
    Column(Modifier.fillMaxSize().background(SkyPale)) {
        LangStarsBell(lang, player, onLang, onAbout)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
BackArrow(onBack)
            Text(
                missionLabel(lang, mission),
                fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Box(
                Modifier.clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    "$done/${items.size} " + t(lang, "fetes", "hechas"),
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
        }
        if (isLetters) {
            Text(
                t(
                    lang,
                    "✋ Adaptació inspirada en els kinestemes, no els gestos oficials: primer els sons llargs.",
                    "✋ Adaptación inspirada en los kinestemas, no los gestos oficiales: primero los sonidos largos.",
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                fontSize = 15.sp, color = GreenDark, fontWeight = FontWeight.Bold,
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (isLetters) {
                groups.forEachIndexed { index, group ->
                    val groupItems = items.filter {
                        data.letters[it.uppercase()]?.group == group
                    }
                    if (groupItems.isEmpty()) return@forEachIndexed
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                        .background(Gold)
                                        .border(2.dp, WoodDark, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${index + 1}",
                                        fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    groupTitle(lang, group),
                                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    groupSubtitle(lang, group),
                                    fontSize = 15.sp, color = GreenDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            WoodBoard {
                                groupItems.chunked(4).forEach { rowItems ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowItems.forEach { item ->
                                            Box(Modifier.weight(1f)) {
                                                GridItemCard(data, lang, player, mission, item, onItem)
                                            }
                                        }
                                        repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    WoodBoard {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.clip(RoundedCornerShape(16.dp)).background(ParchmentCard)
                                    .border(2.dp, WoodDark, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 20.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    t(lang, "Taulell de missions", "Tablón de misiones") +
                                        " · " + missionLabel(lang, mission),
                                    fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                )
                            }
                            SheetPin(Modifier.align(Alignment.CenterStart))
                        }
                        Spacer(Modifier.height(18.dp))
                        val columns = if (mission == Mission.WORDS) 2 else 4
                        items.chunked(columns).forEach { rowItems ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { item ->
                                    Box(Modifier.weight(1f)) {
                                        GridItemCard(data, lang, player, mission, item, onItem)
                                    }
                                }
                                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
