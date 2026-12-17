package com.jcalafatbarcelo.kinestemas

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Approved skin: daytime adventure for children, clean flat colours.
// Simplified palette only — honey wood, light parchment, leaf green, sky
// blue and an amber accent. Strong colours are reserved for functional
// coding (stroke-direction colours below, the child's own stroke).
private val Green = Color(0xFF3E8E4F)        // leaf green
private val GreenDark = Color(0xFF2E6B3A)    // leaf green, readable as text
private val Cream = Color(0xFFF7E8C3)        // light parchment (background)
private val Wood = Color(0xFFC68B4E)         // honey wood
private val WoodDark = Color(0xFF7A4E24)     // honey wood, readable as text/border
private val Gold = Color(0xFFF2A93B)         // amber accent
private val SkyPale = Color(0xFFCDEAF7)
private val Sky = Color(0xFF9AD3EC)          // sky blue (illustration)
private val SkyDeep = Color(0xFF2F7FA3)      // sky blue, readable / functional
private val ParchmentCard = Color(0xFFFFF9EA)
private val Ink = Color(0xFF33413A)
private val GoldFrame = Color(0xFFD9A441)   // golden mission-sheet frame
private val StarEmpty = Color(0xFFD8C9A3)   // unfilled star, still visible

private fun dirColor(dir: Glyphs.Dir): Color = when (dir) {
    Glyphs.Dir.DOWN -> Color(0xFF1565C0)      // blue: downwards
    Glyphs.Dir.RIGHT -> Color(0xFF2E9E4F)     // green: to the right
    Glyphs.Dir.DIAGONAL -> Color(0xFF8E44AD)  // purple: diagonal
    Glyphs.Dir.CURVE -> Color(0xFFD32F2F)     // red: curve
    Glyphs.Dir.DETAIL -> Color(0xFFF06292)    // pink: details
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val data = LetterData.load(this)
        val store = Store(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Green,
                    background = SkyPale,
                    surface = Color.White,
                    onBackground = Ink,
                    onSurface = Ink,
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = SkyPale) {
                    // Android 15/targetSdk 35 draws edge-to-edge: keep every
                    // screen (and especially back arrows) below the status
                    // bar and above the navigation bar, with a little air.
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.systemBars)
                            .padding(top = 8.dp)
                    ) { App(data, store) }
                }
            }
        }
    }
}

private sealed interface Screen {
    data object Profiles : Screen
    data object Home : Screen
    data class Grid(val mission: Mission) : Screen
    data class Trace(
        val mission: Mission,
        val item: String,
        val difficulty: Difficulty = Difficulty.EASY,
    ) : Screen
    data object History : Screen
    data object About : Screen
}

@Composable
private fun App(data: LetterData, store: Store) {
    var lang by remember { mutableStateOf(store.lang) }
    val players = remember { mutableStateListOf<Player>().apply { addAll(store.loadPlayers()) } }
    var currentId by remember { mutableStateOf(store.currentPlayerId) }
    var screen by remember {
        mutableStateOf<Screen>(
            if (players.any { it.id == store.currentPlayerId }) Screen.Home else Screen.Profiles
        )
    }
    val player = players.firstOrNull { it.id == currentId }

    fun persist() = store.savePlayers(players)

    when (val s = screen) {
        Screen.Profiles -> ProfilesScreen(
            lang = lang,
            players = players,
            onPick = { p ->
                currentId = p.id
                store.currentPlayerId = p.id
                screen = Screen.Home
            },
            onCreate = { name, avatar ->
                val p = Player(id = System.currentTimeMillis(), name = name, avatar = avatar)
                players += p
                persist()
                currentId = p.id
                store.currentPlayerId = p.id
                screen = Screen.Home
            },
            onEdit = { p, name, avatar ->
                p.name = name
                p.avatar = avatar
                persist()
                // force recomposition of the list rows
                val i = players.indexOf(p)
                if (i >= 0) players[i] = p
            },
            onDelete = { p ->
                players.remove(p)
                if (currentId == p.id) currentId = -1L
                persist()
            },
        )

        Screen.Home -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            HomeScreen(
                data = data,
                lang = lang,
                player = player,
                onLang = { lang = it; store.lang = it },
                onMission = { screen = Screen.Grid(it) },
                onProfiles = { screen = Screen.Profiles },
                onHistory = { screen = Screen.History },
                onAbout = { screen = Screen.About },
                onReset = {
                    // "Tornar a començar" clears this language's progress
                    // and attempts for the current player only.
                    player.progress.keys.removeAll { it.startsWith(lang.code + ":") }
                    player.attempts.removeAll { it.lang == lang.code }
                    persist()
                },
            )
        }

        is Screen.Grid -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            GridScreen(
                data = data, lang = lang, player = player, mission = s.mission,
                onLang = { lang = it; store.lang = it },
                onAbout = { screen = Screen.About },
                onBack = { screen = Screen.Home },
                // Start at the hardest shield already unlocked for this
                // challenge; the selector on the trace screen can lower it.
                onItem = { item ->
                    screen = Screen.Trace(
                        s.mission, item,
                        player.highestUnlocked(lang, s.mission, item),
                    )
                },
            )
        }

        is Screen.Trace -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            TraceScreen(
                data = data, lang = lang, player = player,
                mission = s.mission, item = s.item,
                initialDifficulty = s.difficulty,
                onBack = { screen = Screen.Grid(s.mission) },
                onNext = { next, difficulty ->
                    screen = Screen.Trace(s.mission, next, difficulty)
                },
                onNavigate = { target ->
                    screen = Screen.Trace(
                        s.mission, target,
                        player.highestUnlocked(lang, s.mission, target),
                    )
                },
                onSave = { stars, difficulty ->
                    // Stars are kept per shield level: beating MEDIUM never
                    // overwrites the EASY record, and vice versa.
                    player.recordStars(lang, s.mission, s.item, difficulty, stars)
                    player.attempts += Attempt(
                        lang = lang.code, mission = s.mission.name,
                        item = s.item, stars = stars, epochMs = System.currentTimeMillis(),
                        difficulty = difficulty,
                    )
                    persist()
                },
            )
        }

        Screen.History -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            HistoryScreen(lang = lang, player = player, onBack = { screen = Screen.Home })
        }

        Screen.About -> AboutScreen(lang = lang, onBack = { screen = Screen.Home })
    }
}

private fun t(lang: Lang, ca: String, es: String) = if (lang == Lang.CA) ca else es

/** Visible app name (also strings.xml `app_name`). */
private const val APP_NAME = "Kinestemas: L'aventura d'aprendre a escriure"

private fun difficultyLabel(lang: Lang, difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> t(lang, "Fàcil", "Fácil")
    Difficulty.MEDIUM -> t(lang, "Mitjà", "Medio")
    Difficulty.HARD -> t(lang, "Difícil", "Difícil")
}

/** One, two or three shields: the visual difficulty code for pre-readers. */
private fun shieldIcons(difficulty: Difficulty): String = "🛡️".repeat(difficulty.ordinal + 1)

private fun missionLabel(lang: Lang, mission: Mission): String = when (mission) {
    Mission.UPPER -> t(lang, "Majúscules", "Mayúsculas")
    Mission.LOWER -> t(lang, "Minúscules", "Minúsculas")
    Mission.NUMBERS -> t(lang, "Números", "Números")
    Mission.WORDS -> t(lang, "Paraules", "Palabras")
}

private fun missionEmoji(mission: Mission): String = when (mission) {
    Mission.UPPER -> "🔠"
    Mission.LOWER -> "🔡"
    Mission.NUMBERS -> "🔢"
    Mission.WORDS -> "📚"
}

private fun starsText(stars: Int): String = "★".repeat(stars) + "☆".repeat(3 - stars)

private fun missionSubtitle(lang: Lang, mission: Mission): String = when (mission) {
    Mission.UPPER -> "O I A U E..."
    Mission.LOWER -> "o i a u e..."
    Mission.NUMBERS -> "0 1 2 3..."
    Mission.WORDS -> t(lang, "gat, drac, lluna...", "gato, dragón, luna...")
}

private fun missionDone(player: Player, lang: Lang, mission: Mission, items: List<String>): Int =
    items.count { item -> Difficulty.entries.any { player.starsFor(lang, mission, item, it) > 0 } }

private fun missionBestStars(player: Player, lang: Lang, mission: Mission, items: List<String>): Int =
    items.sumOf { item -> Difficulty.entries.maxOf { player.starsFor(lang, mission, item, it) } }

private fun groupSubtitle(lang: Lang, group: String): String = when (group) {
    "vocales" -> t(lang, "sons llargs", "sonidos largos")
    "continuos" -> t(lang, "es poden allargar", "se pueden alargar")
    "forzados" -> t(lang, "surten amb força", "salen con fuerza")
    "breves" -> t(lang, "surten de cop", "salen de golpe")
    else -> t(lang, "sense so propi", "sin sonido propio")
}

private fun groupTitle(lang: Lang, group: String): String = when (group) {
    "vocales" -> t(lang, "Vocals", "Vocales")
    "continuos" -> "Continuus".takeIf { lang == Lang.CA } ?: "Continuos"
    "forzados" -> t(lang, "Forçats", "Forzados")
    "breves" -> t(lang, "Breus", "Breves")
    else -> t(lang, "Especials", "Especiales")
}

/**
 * Short LEK notice, visible in the app (home footer + kinesteme panel), not
 * only buried in About: the gestures are an adaptation, not the official ones.
 */
@Composable
private fun LekNotice(lang: Lang, modifier: Modifier = Modifier) {
    Text(
        t(
            lang,
            "✋ Gestos adaptats, inspirats en els principis públics del mètode LEK; no són els oficials de la seva guia impresa.",
            "✋ Gestos adaptados, inspirados en los principios públicos del método LEK; no son los oficiales de su guía impresa.",
        ),
        fontSize = 13.sp, color = WoodDark, modifier = modifier,
    )
}

/**
 * Anime daytime guild artwork (elf receptionist, mission board, map,
 * arched window, dragon wizard), bundled as base64 text in shared/art/
 * and decoded into assets/art/ at build time — same convention as the
 * letter audios, so it can be uploaded and reviewed as text.
 */
@Composable
private fun ArtImage(asset: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(asset) {
        runCatching {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.86f) }),
            modifier = modifier.clip(RoundedCornerShape(8.dp))
                .border(2.dp, WoodDark, RoundedCornerShape(8.dp)),
        )
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(Sky)
            .border(2.dp, WoodDark, RoundedCornerShape(8.dp)))
    }
}

@Composable
private fun GuildScene(modifier: Modifier = Modifier) {
    ArtImage("art/guild-hero.webp", modifier)
}

/** Dragon wizard celebration artwork, square and uncropped. */
@Composable
private fun DragonBadge(modifier: Modifier = Modifier) {
    ArtImage("art/hero-dragon.webp", modifier.aspectRatio(1f))
}

/** Big square wooden mission tile with the target drawing as text. */
@Composable
private fun MissionTile(mission: Mission) {
    val (top, bottom, bg) = when (mission) {
        Mission.UPPER -> Triple("A B", "C D", SkyDeep)
        Mission.LOWER -> Triple("a b", "c d", Green)
        Mission.NUMBERS -> Triple("1 2", "3 4", Gold)
        Mission.WORDS -> Triple("sol", "mar", Wood)
    }
    Box(
        Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(bg)
            .border(2.dp, WoodDark, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(top, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(bottom, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            // Big square wooden signpost button, easy for small fingers.
BackArrow(onBack)
            Spacer(Modifier.size(12.dp))
        }
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** Brass pin that holds a mission sheet on the guild board. */
@Composable
private fun SheetPin(modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)){
        drawCircle(Color(0x559A6A14),radius=size.minDimension/2,center=Offset(size.width/2,size.height/2+1.5f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A8),Color(0xFFD99A26),Color(0xFF9A6A14)),center=Offset(size.width*.35f,size.height*.3f),radius=size.minDimension*.65f),radius=size.minDimension/2)
        drawCircle(Color.White.copy(alpha=.75f),radius=size.minDimension*.13f,center=Offset(size.width*.35f,size.height*.3f))
    }
}

/** Original Muse board texture with its parchment wash (theme.css .wood-board). */
@Composable
private fun WoodTexture(modifier: Modifier = Modifier) {
    AssetTexture("art/wood-board.webp", modifier, ContentScale.Crop)
    Box(modifier.background(Color(0x33FDF3DC))) // rgba(253,243,220,.20) veil
}

/** Original illustrated quest sheet stretched 100%x100% (theme.css .quest-sheet). */
@Composable
private fun QuestSheetTexture(modifier: Modifier = Modifier, wide: Boolean = false) {
    AssetTexture(
        if (wide) "art/quest-sheet-wide.webp" else "art/quest-sheet.webp",
        modifier, ContentScale.FillBounds,
    )
}

@Composable
private fun AssetTexture(asset: String, modifier: Modifier, scale: ContentScale) {
    val context = LocalContext.current
    val bitmap = remember(asset) {
        runCatching {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(), contentDescription = null,
            contentScale = scale, modifier = modifier,
        )
    } else {
        Box(modifier.background(Wood))
    }
}


/** Kinesteme hand position, as in the original Muse cards (not example word). */
private fun handEmoji(letter: String): String = when (letter.uppercase()) {
    "O" -> "👌"; "I" -> "☝️"; "A" -> "🖐️"; "U" -> "🤏"; "E" -> "🫲"
    "M" -> "✋"; "S" -> "🐍"; "F" -> "🖐️"; "L" -> "☝️"; "N" -> "👃"
    "Ç" -> "🪝"; "Ñ" -> "🌊"; "B" -> "🖐️"; "D" -> "👉"; "G" -> "✋"
    "V" -> "🫳"; "Z" -> "🫨"; "J" -> "☝️"; "P" -> "✊"; "T" -> "👇"
    "C" -> "🖐️"; "K" -> "✌️"; "Q" -> "👌"; "R" -> "🫨"; "H" -> "👻"
    "X" -> "🤞"; "Y" -> "✌️"; "W" -> "🌊"; else -> "✋"
}

/** Three distinct shields, icon only: wood practice, bronze, ornate metal. */
@Composable
private fun ShieldIcon(difficulty: Difficulty, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val w=size.width; val h=size.height
        fun shield():Path=Path().apply{
            moveTo(w*.5f,h*.05f); lineTo(w*.88f,h*.18f); lineTo(w*.88f,h*.52f)
            quadraticBezierTo(w*.88f,h*.82f,w*.5f,h*.97f)
            quadraticBezierTo(w*.12f,h*.82f,w*.12f,h*.52f); lineTo(w*.12f,h*.18f); close()
        }
        val (fill,edge)=when(difficulty){
            Difficulty.EASY->Color(0xFFC68A4A) to Color(0xFF7A4E24)
            Difficulty.MEDIUM->Color(0xFFD9A441) to Color(0xFF8A5A12)
            Difficulty.HARD->Color(0xFFB8C4CE) to Color(0xFF5E6B76)
        }
        drawPath(shield(),Brush.verticalGradient(listOf(fill.copy(alpha=.75f),fill)))
        drawPath(shield(),edge,style=DrawStroke(width=w*.07f))
        if(difficulty==Difficulty.EASY){
            drawLine(edge.copy(alpha=.55f),Offset(w*.36f,h*.16f),Offset(w*.36f,h*.78f),w*.05f)
            drawLine(edge.copy(alpha=.55f),Offset(w*.64f,h*.16f),Offset(w*.64f,h*.78f),w*.05f)
        } else {
            val inner=Path().apply{moveTo(w*.5f,h*.18f);lineTo(w*.76f,h*.28f);lineTo(w*.76f,h*.52f);quadraticBezierTo(w*.76f,h*.74f,w*.5f,h*.86f);quadraticBezierTo(w*.24f,h*.74f,w*.24f,h*.52f);lineTo(w*.24f,h*.28f);close()}
            drawPath(inner,edge.copy(alpha=.8f),style=DrawStroke(width=w*.05f))
            if(difficulty==Difficulty.HARD){
                drawCircle(Color(0xFF3E9BC4),w*.13f,Offset(w*.5f,h*.48f))
                drawCircle(Color.White.copy(alpha=.8f),w*.045f,Offset(w*.46f,h*.43f))
                listOf(.2f,.8f).forEach{x->drawCircle(edge,w*.05f,Offset(w*x,h*.24f))}
            } else drawCircle(edge,w*.09f,Offset(w*.5f,h*.48f))
        }
    }
}

/** Wooden signpost back arrow sprite, big for children. */
@Composable
private fun BackArrow(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(SkyDeep)
        .border(2.dp,WoodDark,RoundedCornerShape(14.dp)).clickable{onBack()},
        contentAlignment=Alignment.Center){
        Canvas(Modifier.size(40.dp)){
            val w=size.width;val h=size.height
            val arrow=Path().apply{moveTo(w*.08f,h*.5f);lineTo(w*.48f,h*.14f);lineTo(w*.48f,h*.34f);lineTo(w*.92f,h*.34f);lineTo(w*.92f,h*.66f);lineTo(w*.48f,h*.66f);lineTo(w*.48f,h*.86f);close()}
            drawPath(arrow,Color(0xFF8A5A2B))
            val inner=Path().apply{moveTo(w*.16f,h*.5f);lineTo(w*.46f,h*.23f);lineTo(w*.46f,h*.4f);lineTo(w*.84f,h*.4f);lineTo(w*.84f,h*.6f);lineTo(w*.46f,h*.6f);lineTo(w*.46f,h*.77f);close()}
            drawPath(inner,Color(0xFFFFF3D6))
        }
    }
}

/** Golden stars, empty ones still visible in pale parchment. */
@Composable
private fun StarsRow(filled: Int, fontSize: Int = 16) {
    Row(horizontalArrangement=Arrangement.spacedBy(2.dp),verticalAlignment=Alignment.CenterVertically){
        repeat(3){i->
            Canvas(Modifier.size((fontSize+3).dp)){
                val cx=size.width/2;val cy=size.height/2;val r=size.minDimension/2*0.92f
                val p=Path()
                for(k in 0 until 10){
                    val rad=if(k%2==0)r else r*0.45f
                    val a=-Math.PI/2+k*Math.PI/5
                    val x=cx+(rad*Math.cos(a)).toFloat();val y=cy+(rad*Math.sin(a)).toFloat()
                    if(k==0)p.moveTo(x,y)else p.lineTo(x,y)
                }
                p.close()
                drawPath(p,if(i<filled)Color(0xFFF2A93B)else StarEmpty)
                drawPath(p,if(i<filled)Color(0xFFB97A00)else StarEmpty.copy(alpha=.8f),style=DrawStroke(width=1.2f))
            }
        }
    }
}

/** Flat illustrated strip (sky, sun, hills) along a mission sheet. */
@Composable
private fun SheetIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Sky)
        drawCircle(Gold, radius = size.height * 0.32f, center = Offset(size.width * 0.88f, size.height * 0.34f))
        val hill = Path().apply {
            moveTo(0f, size.height)
            quadraticBezierTo(size.width * 0.25f, size.height * 0.25f, size.width * 0.55f, size.height * 0.72f)
            quadraticBezierTo(size.width * 0.8f, size.height * 0.35f, size.width, size.height * 0.75f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(hill, Green)
    }
}

private val AVATARS = listOf("dragon-m","dragon-f","fox-m","fox-f","owl","cat-f","catbad-m","cat2-f","dog-m","dog-f","eagle-m","eagle-f","rabbit-f","bear","penguin","unicorn","knight-m","knight-f","wizard-m","wizard-f","elf-m","elf-f","pirate-m","pirate-f")
private fun avatarId(a:String)=when(a){"🐉"->"dragon-m";"🦊"->"fox-m";"🐱"->"cat-f";"🦉"->"owl";"🦄"->"unicorn";else->if(a in AVATARS)a else "dragon-m"}
@Composable private fun AvatarImage(avatar:String,modifier:Modifier=Modifier){AssetTexture("art/avatar-${avatarId(avatar)}.webp",modifier.clip(CircleShape).border(2.dp,GoldFrame,CircleShape),ContentScale.Crop)}

@Composable
private fun ProfilesScreen(
    lang: Lang, players: List<Player>, onPick: (Player) -> Unit,
    onCreate: (String, String) -> Unit, onEdit: (Player, String, String) -> Unit,
    onDelete: (Player) -> Unit,
) {
    var showCreate by remember { mutableStateOf(players.isEmpty()) }
    var editing by remember { mutableStateOf<Player?>(null) }
    var deleting by remember { mutableStateOf<Player?>(null) }
    var start by remember { mutableIntStateOf(0) }
    val visible = if (players.size<=2) players else List(2){players[(start+it)%players.size]}
    Column(Modifier.fillMaxSize().background(SkyPale).verticalScroll(rememberScrollState()).padding(14.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("Kine",fontSize=30.sp,fontWeight=FontWeight.Bold,color=GreenDark)
            Text("stemas",fontSize=30.sp,fontWeight=FontWeight.Bold,color=Wood)
            Spacer(Modifier.weight(1f)); Text("📖",fontSize=26.sp)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(18.dp)).border(2.dp,WoodDark,RoundedCornerShape(18.dp))){
            AssetTexture("art/guild-reception.webp",Modifier.matchParentSize(),ContentScale.Crop)
            Box(Modifier.align(Alignment.TopCenter).padding(top=18.dp).clip(RoundedCornerShape(28.dp)).background(ParchmentCard).border(2.dp,GoldFrame,RoundedCornerShape(28.dp)).padding(horizontal=22.dp,vertical=10.dp)){
                Text(t(lang,"Qui juga avui?","¿Quién juega hoy?"),fontSize=27.sp,fontWeight=FontWeight.Bold,color=GreenDark)
            }
            Box(Modifier.align(Alignment.CenterStart).offset(x=118.dp,y=72.dp).clip(RoundedCornerShape(8.dp)).background(Cream).border(1.5.dp,GoldFrame,RoundedCornerShape(8.dp)).padding(horizontal=10.dp,vertical=3.dp)){
                Text("Kali",fontSize=15.sp,fontWeight=FontWeight.Bold,color=WoodDark)
            }
        }
        Spacer(Modifier.height(12.dp))
        // Counter with player cards; arrows page the slider when >2 players.
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Wood).border(2.dp,WoodDark,RoundedCornerShape(18.dp)).padding(horizontal=8.dp,vertical=14.dp)){
            WoodTexture(Modifier.matchParentSize())
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                if(players.size>2) Text("‹",fontSize=42.sp,fontWeight=FontWeight.Bold,color=ParchmentCard,modifier=Modifier.clip(CircleShape).background(GreenDark).clickable{start=(start-1+players.size)%players.size}.padding(horizontal=10.dp))
                visible.forEach{p->
                    Card(Modifier.weight(1f).clickable{onPick(p)},colors=CardDefaults.cardColors(containerColor=ParchmentCard),shape=RoundedCornerShape(16.dp),border=BorderStroke(1.5.dp,GoldFrame),elevation=CardDefaults.cardElevation(0.dp)){
                        Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            AvatarImage(p.avatar,Modifier.size(92.dp))
                            Text(p.name,fontSize=22.sp,fontWeight=FontWeight.Bold,maxLines=1)
                            Text("★ ${p.totalStars(Lang.CA)+p.totalStars(Lang.ES)} "+t(lang,"estrelles","estrellas"),fontSize=14.sp,color=WoodDark,fontWeight=FontWeight.Bold)
                            Text("${p.attempts.size} "+t(lang,"reptes fets","retos hechos"),fontSize=12.sp,color=WoodDark)
                            Button(onClick={onPick(p)},colors=ButtonDefaults.buttonColors(containerColor=Green),shape=RoundedCornerShape(12.dp)){Text(t(lang,"Jugar ▶","Jugar ▶"),fontWeight=FontWeight.Bold)}
                            Row{Text("✏️",fontSize=20.sp,modifier=Modifier.clickable{editing=p}.padding(6.dp));Text("🗑️",fontSize=20.sp,modifier=Modifier.clickable{deleting=p}.padding(6.dp))}
                        }
                    }
                }
                Card(Modifier.weight(.82f).clickable{showCreate=true},colors=CardDefaults.cardColors(containerColor=Color(0xFFEAF7EE)),shape=RoundedCornerShape(16.dp),border=BorderStroke(1.5.dp,Green),elevation=CardDefaults.cardElevation(0.dp)){
                    Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Box(Modifier.size(72.dp).clip(CircleShape).background(Gold),contentAlignment=Alignment.Center){Text("+",fontSize=44.sp,fontWeight=FontWeight.Bold,color=ParchmentCard)}
                        Text(t(lang,"Nou jugador","Nuevo jugador"),fontSize=19.sp,fontWeight=FontWeight.Bold,color=GreenDark,textAlign=TextAlign.Center)
                        Text("📜 "+t(lang,"Crea el teu heroi","Crea tu héroe"),fontSize=12.sp,color=WoodDark,textAlign=TextAlign.Center)
                    }
                }
                if(players.size>2) Text("›",fontSize=42.sp,fontWeight=FontWeight.Bold,color=ParchmentCard,modifier=Modifier.clip(CircleShape).background(GreenDark).clickable{start=(start+1)%players.size}.padding(horizontal=10.dp))
            }
        }
        if(players.isEmpty()) Text(t(lang,"Crea el primer jugador!","¡Crea el primer jugador!"),fontSize=18.sp,fontWeight=FontWeight.Bold,color=GreenDark,modifier=Modifier.padding(top=10.dp))
    }
    if(showCreate) PlayerDialog(lang,t(lang,"Nou jugador","Nuevo jugador"),"",AVATARS.first(),{showCreate=false},{n,a->showCreate=false;onCreate(n,a)})
    editing?.let{p->PlayerDialog(lang,t(lang,"Editar jugador","Editar jugador"),p.name,avatarId(p.avatar),{editing=null},{n,a->editing=null;onEdit(p,n,a)})}
    deleting?.let{p->AlertDialog(onDismissRequest={deleting=null},title={Text(t(lang,"Esborrar jugador?","¿Borrar jugador?"))},text={Text(t(lang,"S'esborraran ${p.name} i totes les seves estrelles. No es pot desfer.","Se borrarán ${p.name} y todas sus estrellas. No se puede deshacer."))},confirmButton={Button(onClick={deleting=null;onDelete(p)}){Text(t(lang,"Sí, esborra","Sí, borrar"))}},dismissButton={TextButton(onClick={deleting=null}){Text(t(lang,"Cancel·la","Cancelar"))}})}
}

@Composable
private fun PlayerDialog(
    lang: Lang,
    title: String,
    initialName: String,
    initialAvatar: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableStateOf(avatarId(initialAvatar)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t(lang, "Nom", "Nombre")) },
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                AVATARS.chunked(4).forEach { rowAvatars ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowAvatars.forEach { a ->
                        Box(
                            modifier = Modifier.size(56.dp).clip(CircleShape)
                                .background(if (a == avatar) Green.copy(alpha = 0.25f) else Color.Transparent)
                                .border(
                                    2.dp,
                                    if (a == avatar) Green else Color.LightGray,
                                    CircleShape,
                                )
                                .clickable { avatar = a },
                            contentAlignment = Alignment.Center,
                        ) { AvatarImage(a,Modifier.size(52.dp)) }
                    }
                }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), avatar) },
                enabled = name.isNotBlank(),
            ) { Text(t(lang, "Desa", "Guardar")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(lang, "Cancel·la", "Cancelar")) }
        },
    )
}

@Composable
private fun HomeScreen(
    data: LetterData,
    lang: Lang,
    player: Player,
    onLang: (Lang) -> Unit,
    onMission: (Mission) -> Unit,
    onProfiles: () -> Unit,
    onHistory: () -> Unit,
    onAbout: () -> Unit,
    onReset: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    // Layout follows the Muse app reference: sky background, language pill +
    // total stars + bell, "playing now" card beside history, guild illustration
    // with greeting, then the mission board in two illustrated columns.
    Column(
        Modifier.fillMaxSize().background(SkyPale)
            .verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1.25f).clip(RoundedCornerShape(14.dp))
                    .background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                listOf(Lang.CA to "Català", Lang.ES to "Español").forEach { (value, label) ->
                    Box(
                        Modifier.weight(1f).height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (lang == value) Gold else Color.Transparent)
                            .clickable { onLang(value) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
            Box(
                Modifier.weight(0.75f).height(62.dp).clip(RoundedCornerShape(14.dp))
                    .background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("★ ${player.totalStars(lang)}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = WoodDark)
            }
            Box(
                Modifier.size(62.dp).clip(RoundedCornerShape(14.dp))
                    .background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .clickable { onAbout() },
                contentAlignment = Alignment.Center,
            ) { Text("🔔", fontSize = 28.sp) }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().height(104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.weight(2.2f).fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .clickable { onProfiles() }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                        .background(Cream).border(2.dp, Wood, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) { AvatarImage(player.avatar,Modifier.size(60.dp)) }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        t(lang, "JUGANT ARA", "JUGANDO AHORA"),
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GreenDark,
                    )
                    Text(player.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Text("⇄", fontSize = 24.sp, color = WoodDark)
            }
            Column(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(GreenDark)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .clickable { onHistory() }.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("📜", fontSize = 30.sp)
                Text(
                    t(lang, "La meva\nhistòria", "Mi\nhistoria"),
                    fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    color = Color.White, textAlign = TextAlign.Center, lineHeight = 20.sp,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(ParchmentCard)
                .border(2.dp, WoodDark, RoundedCornerShape(16.dp))
        ) {
            GuildScene(Modifier.fillMaxWidth().height(220.dp))
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    t(lang, "Hola, aventurer!", "¡Hola, aventurero!"),
                    fontSize = 30.sp, fontWeight = FontWeight.Bold,
                )
                Text(
                    t(lang, "Tria una missió i traça amb el dit", "Elige una misión y traza con el dedo"),
                    fontSize = 17.sp, color = GreenDark,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .border(2.5.dp, WoodDark, RoundedCornerShape(18.dp))
        ) {
        WoodTexture(Modifier.matchParentSize())
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                        .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    Text(
                        t(lang, "Taulell de missions", "Tablón de misiones"),
                        fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
                SheetPin(Modifier.align(Alignment.CenterStart))
            }
            Mission.entries.chunked(2).forEach { rowMissions ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    rowMissions.forEach { mission ->
                        Box(Modifier.weight(1f)) {
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { onMission(mission) },
                                colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, GoldFrame),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            ) {
                              Box {
                                QuestSheetTexture(Modifier.matchParentSize())
                                Column(horizontalAlignment=Alignment.CenterHorizontally, modifier=Modifier.padding(5.dp)
                                        .border(1.dp, GoldFrame.copy(alpha=0.55f), RoundedCornerShape(11.dp))
                                        .padding(8.dp)
                                ) {
                                    Box {
                                        ArtImage(
                                            when (mission) {
                                                Mission.UPPER -> "art/hero-knight.webp"
                                                Mission.LOWER -> "art/hero-elf.webp"
                                                Mission.NUMBERS -> "art/hero-owl.webp"
                                                Mission.WORDS -> "art/hero-dragon.webp"
                                            },
                                            Modifier.fillMaxWidth().aspectRatio(1.15f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(2.dp, Wood, RoundedCornerShape(10.dp)),
                                        )
                                        Box(
                                            Modifier.align(Alignment.BottomEnd)
                                                .offset(x = (-6).dp, y = 14.dp)
                                                .size(52.dp).clip(RoundedCornerShape(10.dp))
                                                .background(ParchmentCard)
                                                .border(3.dp, when (mission) {
                                                    Mission.UPPER -> Color(0xFFC96A2B)
                                                    Mission.LOWER -> SkyDeep
                                                    Mission.NUMBERS -> Green
                                                    Mission.WORDS -> WoodDark
                                                }, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                when (mission) {
                                                    Mission.UPPER -> "A"
                                                    Mission.LOWER -> "a"
                                                    Mission.NUMBERS -> "3"
                                                    Mission.WORDS -> "🐉"
                                                },
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (mission) {
                                                    Mission.UPPER -> Color(0xFFC96A2B)
                                                    Mission.LOWER -> SkyDeep
                                                    Mission.NUMBERS -> Green
                                                    Mission.WORDS -> WoodDark
                                                },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(20.dp))
                                    Text(
                                        missionLabel(lang, mission),
                                        fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign=TextAlign.Center,
                                    )
                                    Text(
                                        missionSubtitle(lang, mission),
                                        fontSize = 14.sp, color = GreenDark,
                                        fontWeight = FontWeight.Bold, maxLines = 1,
                                    )
                                    val items = missionItems(data, lang, mission)
                                    val done = missionDone(player, lang, mission, items)
                                    val best = missionBestStars(player, lang, mission, items)
                                    val filled = if (items.isEmpty()) 0 else
                                        (best.toFloat() / items.size).roundToInt().coerceIn(0, 3)
                                    val diamonds = Difficulty.entries.count { difficulty ->
                                        items.any { player.starsFor(lang, mission, it, difficulty) >= 3 }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StarsRow(filled)
                                        Spacer(Modifier.size(8.dp))
                                        Row {
                                            repeat(3) { i ->
                                                Text(
                                                    "◆", fontSize = 13.sp, maxLines = 1,
                                                    color = if (i < diamonds) Green else StarEmpty,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("⭐", fontSize = 12.sp, maxLines = 1)
                                        Box(
                                            Modifier.weight(1f).height(12.dp)
                                                .clip(RoundedCornerShape(6.dp)).background(Cream)
                                                .border(1.dp, Wood, RoundedCornerShape(6.dp)),
                                        ) {
                                            Box(
                                                Modifier.fillMaxWidth(
                                                    if (items.isEmpty()) 0f else done.toFloat() / items.size
                                                ).height(12.dp).background(Green),
                                            )
                                        }
                                        Text("🌿", fontSize = 12.sp, maxLines = 1)
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            "$done/${items.size}",
                                            fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                        )
                                    }
                                }
                              }
                            }
                            SheetPin(Modifier.align(Alignment.TopCenter).offset(y = (-10).dp))
                        }
                    }
                }
            }
        }
        }
        Spacer(Modifier.height(18.dp))
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(
                t(lang, "Tornar a començar", "Volver a empezar"),
                fontSize = 17.sp, color = GreenDark, fontWeight = FontWeight.Bold,
            )
        }
        TextButton(onClick = onAbout, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(t(lang, "ℹ️ Sobre l'app i llicències", "ℹ️ Sobre la app y licencias"))
        }
        LekNotice(lang)
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(t(lang, "Tornar a començar?", "¿Volver a empezar?")) },
            text = {
                Text(t(
                    lang,
                    "S'esborraran les estrelles i l'historial d'aquest idioma per a ${player.name}.",
                    "Se borrarán las estrellas y el historial de este idioma para ${player.name}.",
                ))
            },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onReset() }) {
                    Text(t(lang, "Sí, torna a començar", "Sí, volver a empezar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(t(lang, "Cancel·la", "Cancelar"))
                }
            },
        )
    }
}

private fun missionItems(data: LetterData, lang: Lang, mission: Mission): List<String> =
    when (mission) {
        Mission.UPPER -> data.order(lang)
        Mission.LOWER -> data.order(lang).map { it.lowercase() }
        Mission.NUMBERS -> (0..9).map { it.toString() }
        Mission.WORDS -> data.words.getValue(lang)
    }

private fun groupLabel(lang: Lang, group: String): String = when (group) {
    "vocales" -> t(lang, "Vocals", "Vocales")
    "continuos" -> t(lang, "Sons continus", "Sonidos continuos")
    "forzados" -> t(lang, "Sons forçats", "Sonidos forzados")
    "breves" -> t(lang, "Sons breus", "Sonidos breves")
    else -> t(lang, "Especials", "Especiales")
}

@Composable
private fun LangStarsBell(lang: Lang, player: Player, onLang: (Lang) -> Unit, onAbout: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1.25f).clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                .border(2.dp, WoodDark, RoundedCornerShape(14.dp)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf(Lang.CA to "Català", Lang.ES to "Español").forEach { (value, label) ->
                Box(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (lang == value) Gold else Color.Transparent)
                        .clickable { onLang(value) },
                    contentAlignment = Alignment.Center,
                ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
        }
        Box(
            Modifier.weight(0.75f).height(62.dp).clip(RoundedCornerShape(14.dp))
                .background(ParchmentCard).border(2.dp, WoodDark, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("★ ${player.totalStars(lang)}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = WoodDark)
        }
        Box(
            Modifier.size(62.dp).clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                .border(2.dp, WoodDark, RoundedCornerShape(14.dp)).clickable { onAbout() },
            contentAlignment = Alignment.Center,
        ) { Text("🔔", fontSize = 28.sp) }
    }
}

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
private fun GridItemCard(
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
                        ShieldIcon(Difficulty.entries[levelBadge-1], Modifier.size(24.dp))
                    }
                }
            }
        }
        SheetPin(Modifier.align(Alignment.TopCenter).offset(y = (-10).dp).size(16.dp))
    }
}

@Composable
private fun WoodBoard(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .border(2.5.dp, WoodDark, RoundedCornerShape(20.dp)),
    ) {
        WoodTexture(Modifier.matchParentSize())
        Column(Modifier.padding(horizontal = 14.dp, vertical = 18.dp)) { content() }
    }
}

@Composable
private fun GridScreen(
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

/**
 * Plays a bundled asset MP3 (`assets/audio/<assetName>.mp3`); tapping again
 * stops it. The button only enables itself when the file is actually bundled,
 * so letters whose audio is not in the APK yet show a disabled speaker
 * instead of failing silently — and light up automatically once the file
 * (ca_*.mp3 / es_*.mp3, incl. ca_cedilla and es_enye) is added to assets.
 */
@Composable
private fun SpeakerButton(lang: Lang, assetName: String) {
    val context = LocalContext.current
    val available = remember(assetName) {
        runCatching {
            context.assets.list("audio")?.contains("$assetName.mp3") == true
        }.getOrDefault(false)
    }
    var playing by remember(assetName) { mutableStateOf(false) }
    val player = remember { MediaPlayer() }
    // Stop when the letter changes or the panel leaves the screen.
    DisposableEffect(assetName) {
        onDispose { runCatching { if (player.isPlaying) player.stop() } }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { player.release() } }
    }
    Button(
        onClick = {
            if (playing) {
                runCatching { player.stop() }
                playing = false
            } else {
                runCatching {
                    player.reset()
                    context.assets.openFd("audio/$assetName.mp3").use { afd ->
                        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    player.setOnCompletionListener { playing = false }
                    player.setOnErrorListener { _, _, _ -> playing = false; true }
                    player.prepare()
                    player.start()
                    playing = true
                }.onFailure { playing = false }
            }
        },
        enabled = available,
        modifier = Modifier.width(92.dp).height(88.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Gold, contentColor = Ink,
            disabledContainerColor = Cream, disabledContentColor = Color.Gray,
        ),
        border = BorderStroke(2.dp, WoodDark),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (playing) "⏹️" else "🔊", fontSize = 32.sp)
            Text(t(lang, "Escolta", "Escucha"), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/**
 * Free-tracing score, mirroring scoreGlyph in the Capacitor version. The
 * child's real ink is judged after the attempt: closeness/coverage, stroke
 * order, stroke direction and extra travel. Points are resampled by arc
 * length, so drawing slowly, stopping at the end of a stroke or continuing
 * well into the next one is never punished merely for producing more
 * pointer events. Starting with stroke 2 or reversing a stroke costs a
 * star even when the geometry is perfect.
 */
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

private fun scoreGlyph(target: List<List<Pt>>, user: List<List<Pt>>): Float {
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

private fun starsForScore(score: Float): Int = when {
    score >= 0.80f -> 3
    score >= 0.60f -> 2
    score >= 0.40f -> 1
    else -> 0
}

/**
 * Start-point badge positions, pushed apart so the numbered circles never
 * overlap: badge radius is 7 glyph units, so centres stay >= 15 apart
 * (a small gap between circles), clamped inside the board. Coincident
 * starts (e.g. several strokes from one corner) get a deterministic
 * per-pair push direction instead of all stacking on the same axis.
 */
private fun badgePositions(strokes: List<List<Pt>>): List<Pt> {
    val pts = strokes.map { it.first() }.toMutableList()
    val minDist = 15f
    repeat(120) {
        for (i in pts.indices) {
            for (j in i + 1 until pts.size) {
                val dx = pts[j].x - pts[i].x
                val dy = pts[j].y - pts[i].y
                val d = hypot(dx, dy)
                if (d < minDist) {
                    val push = (minDist - d) / 2f + 0.05f
                    val ux: Float
                    val uy: Float
                    if (d < 0.01f) {
                        val angle = (i * 2.4f + j * 1.1f)
                        ux = kotlin.math.cos(angle)
                        uy = kotlin.math.sin(angle)
                    } else {
                        ux = dx / d
                        uy = dy / d
                    }
                    pts[i] = Pt(
                        (pts[i].x - ux * push).coerceIn(7.5f, 92.5f),
                        (pts[i].y - uy * push).coerceIn(7.5f, 92.5f),
                    )
                    pts[j] = Pt(
                        (pts[j].x + ux * push).coerceIn(7.5f, 92.5f),
                        (pts[j].y + uy * push).coerceIn(7.5f, 92.5f),
                    )
                }
            }
        }
    }
    return pts
}

/**
 * Shield difficulty selector shown before (and during) tracing. Each shield
 * shows its own best stars for this challenge, or a lock while it is still
 * closed; tapping a locked shield explains how to open it instead of
 * silently doing nothing.
 */
@Composable
private fun DifficultySelector(
    lang: Lang,
    player: Player,
    mission: Mission,
    item: String,
    selected: Difficulty,
    onSelect: (Difficulty) -> Unit,
    onLocked: (Difficulty) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Difficulty.entries.forEach { difficulty ->
                val unlocked = player.isUnlocked(lang, mission, item, difficulty)
                val isSelected = difficulty == selected
                Box(
                    modifier = Modifier.weight(1f).height(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isSelected -> Gold
                                unlocked -> ParchmentCard
                                else -> Cream
                            }
                        )
                        .border(
                            if (isSelected) 3.dp else 2.dp,
                            if (isSelected) WoodDark else Wood,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable { if (unlocked) onSelect(difficulty) else onLocked(difficulty) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            ShieldIcon(difficulty,Modifier.size(28.dp))
                            Text(difficultyLabel(lang,difficulty),fontSize=16.sp,fontWeight=FontWeight.Bold,maxLines=1,color=if(unlocked)Ink else Color.Gray)
                        }
                        if(unlocked) StarsRow(player.starsFor(lang,mission,item,difficulty),fontSize=14) else Text("🔒",fontSize=14.sp)
                    }
                }
            }
        }
    }
}

/** Base letter of a glyph for kinesteme lookup: à -> A, ç -> Ç, ñ -> Ñ. */
private fun baseLetter(glyph: Char): String = when (glyph) {
    'à', 'á', 'À', 'Á' -> "A"
    'è', 'é', 'È', 'É' -> "E"
    'ì', 'í', 'ï', 'Ì', 'Í', 'Ï' -> "I"
    'ò', 'ó', 'Ò', 'Ó' -> "O"
    'ù', 'ú', 'ü', 'Ù', 'Ú', 'Ü' -> "U"
    else -> glyph.uppercaseChar().toString()
}

@Composable
private fun TraceScreen(
    data: LetterData,
    lang: Lang,
    player: Player,
    mission: Mission,
    item: String,
    initialDifficulty: Difficulty,
    onBack: () -> Unit,
    onNext: (String, Difficulty) -> Unit,
    onNavigate: (String) -> Unit,
    onSave: (Int, Difficulty) -> Unit,
) {
    var difficulty by remember(item, initialDifficulty) { mutableStateOf(initialDifficulty) }
    // A new session (retry, or switching shield) resets every piece of
    // per-attempt state, including when the item itself does not change.
    var session by remember(item) { mutableIntStateOf(0) }
    val glyphs = remember(item) { item.toList() }
    var glyphIndex by remember(item, session) { mutableIntStateOf(0) }
    val glyph = glyphs[glyphIndex]
    val strokes = remember(glyph) { Glyphs.forChar(glyph) }
    val userStrokes = remember(item, session, glyphIndex) { mutableStateListOf<List<Pt>>() }
    val currentStroke = remember(item, session, glyphIndex) { mutableStateListOf<Pt>() }
    val glyphScores = remember(item, session) { mutableStateListOf<Float>() }
    var feedback by remember(item, session) { mutableStateOf<String?>(null) }
    var lockedHint by remember(item) { mutableStateOf<String?>(null) }
    var finishedStars by remember(item, session) { mutableStateOf<Int?>(null) }
    var finishedBestBefore by remember(item, session) { mutableIntStateOf(0) }
    var finishedNextWasLocked by remember(item, session) { mutableStateOf(false) }
    var demoPlaying by remember(item, session, glyphIndex) { mutableStateOf(false) }
    var demoProgress by remember(item, session, glyphIndex) { mutableFloatStateOf(0f) }

    // Difficulty aids only teach the order; they never rail the finger.
    // EASY = numbered circles + arrows, MEDIUM = numbered circles,
    // HARD = neither. There is no guide star while playing.
    val showArrows = difficulty == Difficulty.EASY
    val showBadges = difficulty != Difficulty.HARD

    LaunchedEffect(demoPlaying, glyphIndex, session) {
        if (demoPlaying) {
            demoProgress = 0f
            val durationMs = 900f * strokes.size
            var elapsed = 0f
            while (elapsed < durationMs && demoPlaying) {
                delay(16)
                elapsed += 16f
                demoProgress = min(1f, elapsed / durationMs)
            }
            delay(400)
            demoPlaying = false
            demoProgress = 0f
        }
    }

    val info = data.letters[baseLetter(glyph)]
    val items = missionItems(data, lang, mission)
    val nextItem = items.getOrNull(items.indexOf(item) + 1)

    Column(
        Modifier.fillMaxSize().background(SkyPale).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
BackArrow(onBack)
            Text(
                when (mission) {
                    Mission.NUMBERS -> "🔢 $item · ${data.digitNames.getValue(lang)[item.toInt()]}"
                    Mission.WORDS -> "📚 $item"
                    else -> "${handEmoji(item)} $item · ${info?.example(lang) ?: ""}"
                },
                fontSize = 28.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f), maxLines = 1,
            )
            Box(
                Modifier.clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    "${items.indexOf(item) + 1}/${items.size}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
        }
        if (info != null && mission != Mission.NUMBERS) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, WoodDark),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            t(lang, "Gest", "Gesto") + " {${baseLetter(glyph).lowercase()}} " +
                                info.sound,
                            fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        )
                        Box(
                            Modifier.padding(vertical = 6.dp).clip(RoundedCornerShape(10.dp))
                                .background(Cream).border(2.dp, Wood, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                groupTitle(lang, info.group) + " · " +
                                    t(lang, "mà esquerra", "mano izquierda"),
                                fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            )
                        }
                        Text(
                            info.gesture(lang).replaceFirstChar { it.uppercase() } + ".",
                            fontSize = 17.sp,
                        )
                        Text(
                            t(lang, "Exemple: ", "Ejemplo: ") + info.example(lang),
                            fontSize = 15.sp, color = GreenDark, fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    SpeakerButton(lang, info.audioAsset(lang))
                }
            }
        }
        if (glyphs.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                glyphs.forEachIndexed { i, c ->
                    Text(
                        c.toString(),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            i < glyphIndex -> GreenDark
                            i == glyphIndex -> SkyDeep
                            else -> Color.Gray
                        },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }

        DifficultySelector(
            lang = lang, player = player, mission = mission, item = item,
            selected = difficulty,
            onSelect = { chosen ->
                if (chosen != difficulty) {
                    difficulty = chosen
                    lockedHint = null
                    session++ // fresh board at the new shield level
                }
            },
            onLocked = { locked ->
                val needed = Difficulty.entries[locked.ordinal - 1]
                lockedHint = t(
                    lang,
                    "🔒 L'escut ${difficultyLabel(lang, locked).lowercase()} s'obre amb " +
                        "⭐⭐⭐ a l'escut ${difficultyLabel(lang, needed).lowercase()} d'aquest repte.",
                    "🔒 El escudo ${difficultyLabel(lang, locked).lowercase()} se abre con " +
                        "⭐⭐⭐ en el escudo ${difficultyLabel(lang, needed).lowercase()} de este reto.",
                )
            },
        )
        lockedHint?.let {
            Text(
                it, fontSize = 16.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        // ---- Tracing board (the protagonist: big, flat, honey-wood frame) ----
        Box(
            Modifier.fillMaxWidth().padding(16.dp).aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(ParchmentCard)
                .border(2.dp, WoodDark, RoundedCornerShape(14.dp)),
        ) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(glyphIndex, session, finishedStars) {
                    if (finishedStars != null) return@pointerInput
                    val scale = min(size.width, size.height) / 100f
                    val ox = (size.width - 100f * scale) / 2f
                    val oy = (size.height - 100f * scale) / 2f
                    fun toGlyph(o: Offset) = Pt(
                        ((o.x - ox) / scale).coerceIn(0f, 100f),
                        ((o.y - oy) / scale).coerceIn(0f, 100f),
                    )
                    detectDragGestures(
                        onDragStart = { offset ->
                            currentStroke.clear()
                            currentStroke += toGlyph(offset)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val p = toGlyph(change.position)
                            val last = currentStroke.lastOrNull()
                            if (last == null || hypot(p.x - last.x, p.y - last.y) > 0.8f) {
                                currentStroke += p
                            }
                        },
                        onDragEnd = {
                            if (currentStroke.size > 1) {
                                userStrokes += currentStroke.toList()
                            }
                            currentStroke.clear()
                        },
                        onDragCancel = { currentStroke.clear() },
                    )
                },
            ) {
                val scale = min(size.width, size.height) / 100f
                val ox = (size.width - 100f * scale) / 2f
                val oy = (size.height - 100f * scale) / 2f
                fun o(p: Pt) = Offset(ox + p.x * scale, oy + p.y * scale)
                fun pathOf(pts: List<Pt>): Path {
                    val path = Path()
                    pts.forEachIndexed { i, p ->
                        val off = o(p)
                        if (i == 0) path.moveTo(off.x, off.y) else path.lineTo(off.x, off.y)
                    }
                    return path
                }
                // faint ruled lines + a strip of hills, so the board sits in
                // the guild's daytime landscape without stealing attention
                listOf(20f, 50f, 80f).forEach { y ->
                    drawLine(
                        Sky.copy(alpha = 0.55f), o(Pt(4f, y)), o(Pt(96f, y)),
                        strokeWidth = 0.7f * scale, cap = StrokeCap.Round,
                    )
                }
                val hills = Path().apply {
                    moveTo(0f, size.height)
                    quadraticBezierTo(
                        size.width * 0.30f, size.height * 0.90f,
                        size.width * 0.62f, size.height * 0.97f,
                    )
                    quadraticBezierTo(
                        size.width * 0.85f, size.height * 1.02f,
                        size.width, size.height * 0.96f,
                    )
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(hills, Green.copy(alpha = 0.20f))
                // guide strokes, coloured by direction
                strokes.forEachIndexed { i, stroke ->
                    val color = dirColor(Glyphs.direction(stroke, i, strokes.size))
                    drawPath(
                        pathOf(stroke), color.copy(alpha = 0.16f),
                        style = Stroke(width = 11f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        pathOf(stroke), color.copy(alpha = 0.65f),
                        style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    if (showArrows) {
                        // direction arrow part-way along the stroke (EASY only)
                        val samples = Glyphs.sample(stroke, 40)
                        val atIdx = (samples.size * 0.38f).roundToInt()
                            .coerceIn(1, samples.size - 2)
                        val at = samples[atIdx]
                        val ahead = samples[atIdx + 1]
                        val ang = kotlin.math.atan2(ahead.y - at.y, ahead.x - at.x)
                        val tip = o(at)
                        for (side in listOf(2.6f, -2.6f)) {
                            val a = ang + side
                            drawLine(
                                color,
                                tip,
                                Offset(
                                    tip.x + 4.5f * scale * kotlin.math.cos(a),
                                    tip.y + 4.5f * scale * kotlin.math.sin(a),
                                ),
                                strokeWidth = 1.6f * scale, cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                if (showBadges) {
                    // numbered start badges (non-overlapping; not on HARD)
                    val badges = badgePositions(strokes)
                    val paint = Paint().apply {
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    badges.forEachIndexed { i, pos ->
                        val color = dirColor(Glyphs.direction(strokes[i], i, strokes.size))
                        drawCircle(Color.White, radius = 7f * scale, center = o(pos))
                        drawCircle(color, radius = 7f * scale, center = o(pos),
                            style = Stroke(width = 1.4f * scale))
                        // small dot on the true start point
                        drawCircle(color, radius = 1.6f * scale, center = o(strokes[i].first()))
                        paint.color = android.graphics.Color.rgb(
                            (color.red * 255).roundToInt(),
                            (color.green * 255).roundToInt(),
                            (color.blue * 255).roundToInt(),
                        )
                        paint.textSize = 8.5f * scale
                        drawContext.canvas.nativeCanvas.drawText(
                            (i + 1).toString(), o(pos).x, o(pos).y + 3f * scale, paint,
                        )
                    }
                }
                // demo (magic wand) progress: only the path shows, with no
                // guide star at any difficulty
                if (demoPlaying || demoProgress > 0f) {
                    val totalLen = strokes.sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
                    var remaining = totalLen * demoProgress
                    for (stroke in strokes) {
                        val len = Glyphs.pathLength(stroke)
                        if (remaining <= 0f) break
                        val frac = min(1f, remaining / len)
                        val pts = Glyphs.sample(stroke, 60)
                        val shown = pts.take(max(2, (pts.size * frac).roundToInt()))
                        drawPath(
                            pathOf(shown), Gold,
                            style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        remaining -= len
                    }
                }
                // child's strokes
                (userStrokes + listOf(currentStroke.toList())).forEach { stroke ->
                    if (stroke.size > 1) {
                        drawPath(
                            pathOf(stroke), SkyDeep.copy(alpha = 0.9f),
                            style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
            }
        }

        // ---- Controls ----
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (demoPlaying) {
                        demoPlaying = false
                        demoProgress = 0f
                    } else {
                        demoPlaying = true
                    }
                },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, WoodDark),
            ) {
                Text(
                    if (demoPlaying) {
                        t(lang, "⏹️ Para", "⏹️ Para")
                    } else {
                        t(lang, "🪄 Mira-ho", "🪄 Míralo")
                    },
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
            OutlinedButton(
                onClick = { userStrokes.clear(); currentStroke.clear(); feedback = null },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, WoodDark),
            ) {
                Text(
                    t(lang, "🧽 Esborra", "🧽 Borrar"),
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (finishedStars != null) return@Button // never save twice
                val score = scoreGlyph(strokes, userStrokes)
                val stars = starsForScore(score)
                if (stars == 0) {
                    feedback = when (difficulty) {
                        Difficulty.EASY -> t(
                            lang,
                            "Gairebé! Segueix els números i les fletxes ➤ i torna-ho a provar 💪",
                            "¡Casi! Sigue los números y las flechas ➤ e inténtalo otra vez 💪",
                        )
                        Difficulty.MEDIUM -> t(
                            lang,
                            "Gairebé! Segueix els números en ordre i torna-ho a provar 💪",
                            "¡Casi! Sigue los números en orden e inténtalo otra vez 💪",
                        )
                        Difficulty.HARD -> t(
                            lang,
                            "Gairebé! Recorda l'ordre dels traços i torna-ho a provar 💪",
                            "¡Casi! Recuerda el orden de los trazos e inténtalo otra vez 💪",
                        )
                    }
                } else if (glyphIndex < glyphs.size - 1) {
                    glyphScores += score
                    feedback = null
                    glyphIndex++
                } else {
                    glyphScores += score
                    // Celebration judges this attempt; the stored best is
                    // captured first and never goes down on a weaker repeat.
                    var overall = starsForScore(glyphScores.average().toFloat()).coerceAtLeast(1)
                    if (overall == 3 && glyphScores.any { it < 0.80f }) overall = 2
                    finishedBestBefore = player.starsFor(lang, mission, item, difficulty)
                    finishedNextWasLocked = difficulty.next()?.let {
                        !player.isUnlocked(lang, mission, item, it)
                    } ?: false
                    finishedStars = overall
                    onSave(overall, difficulty)
                }
            },
            enabled = finishedStars == null && userStrokes.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(64.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green, contentColor = Color.White,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
            Text(
                if (glyphIndex < glyphs.size - 1) {
                    t(lang, "Següent lletra ➡️", "Siguiente letra ➡️")
                } else {
                    t(lang, "He acabat! ✅", "¡He terminado! ✅")
                },
                fontSize = 22.sp,
            )
        }
        feedback?.let {
            Text(
                it, fontSize = 18.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center,
            )
        }
        // Bottom navigation like the Muse app: previous, demo, reset, next.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val prevItem = items.getOrNull(items.indexOf(item) - 1)
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (prevItem != null) SkyDeep else Cream)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .clickable(enabled = prevItem != null) { prevItem?.let(onNavigate) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "◀", fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    color = if (prevItem != null) Color.White else Color.Gray,
                )
            }
            Button(
                onClick = {
                    if (demoPlaying) { demoPlaying = false; demoProgress = 0f }
                    else demoPlaying = true
                },
                modifier = Modifier.weight(1f).height(64.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkyDeep, contentColor = Color.White),
                border = BorderStroke(2.dp, WoodDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            ) {
                Text(
                    t(lang, "🪄 Mira-ho", "🪄 Míralo"),
                    fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(ParchmentCard)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .clickable { userStrokes.clear(); currentStroke.clear(); feedback = null },
                contentAlignment = Alignment.Center,
            ) { Text("↻", fontSize = 30.sp, fontWeight = FontWeight.Bold) }
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (nextItem != null) Color(0xFFF07818) else Cream)
                    .border(2.dp, WoodDark, RoundedCornerShape(14.dp))
                    .clickable(enabled = nextItem != null) { nextItem?.let(onNavigate) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "▶", fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    color = if (nextItem != null) Color.White else Color.Gray,
                )
            }
        }

        if (info != null && mission != Mission.NUMBERS) {
            // stroke colour legend (two rows, so it never clips on narrow phones)
            val legend = listOf(
                Glyphs.Dir.DOWN to t(lang, "baixa", "baja"),
                Glyphs.Dir.RIGHT to t(lang, "dreta", "derecha"),
                Glyphs.Dir.DIAGONAL to "diagonal",
                Glyphs.Dir.CURVE to t(lang, "corba", "curva"),
                Glyphs.Dir.DETAIL to t(lang, "detall", "detalle"),
            )
            legend.chunked(3).forEach { rowItems ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    rowItems.forEach { (dir, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(14.dp).clip(CircleShape)
                                    .background(dirColor(dir)),
                            )
                            Text(" $label", fontSize = 14.sp)
                        }
                    }
                }
            }
            LekNotice(lang, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        if (mission == Mission.NUMBERS) {
            val n = item.toInt()
            Text(
                "⭐".repeat(n) + if (n == 0) "🚫⭐" else "",
                fontSize = 30.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
    }

    // ---- Celebration: scrollable card with stacked big buttons, so nothing
    // clips on small phones however many options there are ----
    finishedStars?.let { stars ->
        val nextDifficulty = difficulty.next()
        Dialog(onDismissRequest = {}) {
            Card(
                modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp),
                colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, WoodDark),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DragonBadge(Modifier.width(210.dp))
                    Text(
                        t(lang, "🎉 Molt bé, ${player.name}!", "🎉 ¡Muy bien, ${player.name}!"),
                        fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(starsText(stars), fontSize = 52.sp)
                    if (finishedBestBefore > stars) {
                        Text(
                            t(lang, "La teva millor marca: ", "Tu mejor marca: ") +
                                starsText(finishedBestBefore),
                            fontSize = 16.sp, color = WoodDark,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        "${shieldIcons(difficulty)} " +
                            t(
                                lang,
                                "Escut ${difficultyLabel(lang, difficulty).lowercase()}",
                                "Escudo ${difficultyLabel(lang, difficulty).lowercase()}",
                            ) + " · $item",
                        fontSize = 18.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text("🎊 ✨ 🐉 ✨ 🎊", fontSize = 26.sp)
                    if (stars >= 3 && nextDifficulty != null) {
                        if (finishedNextWasLocked) Text(
                            t(
                                lang,
                                "🔓 Has desbloquejat l'escut " +
                                    "${difficultyLabel(lang, nextDifficulty).lowercase()} " +
                                    "d'aquest repte!",
                                "¡🔓 Has desbloqueado el escudo " +
                                    "${difficultyLabel(lang, nextDifficulty).lowercase()} " +
                                    "de este reto!",
                            ),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = GreenDark, textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = {
                                difficulty = nextDifficulty
                                lockedHint = null
                                session++
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold, contentColor = Ink,
                            ),
                            border = BorderStroke(2.dp, WoodDark),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        ) {
                            Text(
                                "${shieldIcons(nextDifficulty)} " + t(
                                    lang,
                                    "Prova l'escut ${difficultyLabel(lang, nextDifficulty).lowercase()} ➡️",
                                    "Prueba el escudo ${difficultyLabel(lang, nextDifficulty).lowercase()} ➡️",
                                ),
                                fontSize = 19.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (stars >= 3 && nextDifficulty == null) {
                        Text(
                            t(
                                lang,
                                "🏆 Escut més difícil completat amb ⭐⭐⭐!",
                                "¡🏆 Escudo más difícil completado con ⭐⭐⭐!",
                            ),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = GreenDark, textAlign = TextAlign.Center,
                        )
                    }
                    if (nextItem != null) {
                        Button(
                            onClick = {
                                // Keep this shield on the next challenge when it
                                // is open there; otherwise its hardest open one.
                                val nextLevel =
                                    if (player.isUnlocked(lang, mission, nextItem, difficulty)) {
                                        difficulty
                                    } else {
                                        player.highestUnlocked(lang, mission, nextItem)
                                    }
                                onNext(nextItem, nextLevel)
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Green, contentColor = Color.White,
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        ) {
                            Text(
                                t(lang, "Següent repte ➡️", "Siguiente reto ➡️"),
                                fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { session++ },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, WoodDark),
                    ) {
                        Text(
                            t(lang, "🔁 Torna-ho a fer", "🔁 Hazlo otra vez"),
                            fontSize = 18.sp,
                        )
                    }
                    TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            t(lang, "Torna a les missions", "Volver a las misiones"),
                            fontSize = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(lang: Lang, player: Player, onBack: () -> Unit) {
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
                Text(
                    "${shieldIcons(difficulty)} ${difficultyLabel(lang, difficulty)}: " +
                        "⭐ ${player.totalStars(lang, difficulty)}",
                    fontSize = 16.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                )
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
                        Text(
                            (attemptMission?.let {
                                "${missionEmoji(it)} ${missionLabel(lang, it)} · "
                            } ?: "") +
                                "${shieldIcons(a.difficulty)} " +
                                "${difficultyLabel(lang, a.difficulty)} · " +
                                if (attemptLang == Lang.CA) "Català" else "Español",
                            fontSize = 13.sp, color = WoodDark,
                        )
                    }
                    StarsRow(a.stars)
                    Spacer(Modifier.size(10.dp))
                    Text(date, fontSize = 13.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun AboutScreen(lang: Lang, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(SkyPale)) {
        TopBar(t(lang, "ℹ️ Sobre l'app", "ℹ️ Sobre la app"), onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GuildScene(Modifier.fillMaxWidth().height(170.dp))
            Text(APP_NAME, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = GreenDark)
            Text(
                t(
                    lang,
                    "App infantil de traçat de lletres, números i paraules en català i espanyol, sense internet ni comptes: els perfils i el progrés es guarden només en aquest dispositiu.",
                    "App infantil de trazado de letras, números y palabras en catalán y español, sin internet ni cuentas: los perfiles y el progreso se guardan solo en este dispositivo.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "🛡️ Dificultat: l'escut fàcil té números i fletxes; el mitjà, números sense fletxes; el difícil, ni números ni fletxes. Sense estrella guia en jugar: el traçat és lliure i es jutja l'ordre i la direcció. Cada escut guarda la millor marca, s'obre amb ⭐⭐⭐ a l'escut anterior del mateix repte i l'historial guarda cada intent.",
                    "🛡️ Dificultad: el escudo fácil tiene números y flechas; el medio, números sin flechas; el difícil, ni números ni flechas. Sin estrella guía al jugar: el trazado es libre y se juzgan el orden y la dirección. Cada escudo guarda la mejor marca, se abre con ⭐⭐⭐ en el escudo anterior del mismo reto y el historial guarda cada intento.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "Mètode LEK: els gestos són una adaptació inspirada en els principis públics del mètode LEK (Lectura y escritura por kinestemas), no els gestos oficials exactes de la seva guia impresa.",
                    "Método LEK: los gestos son una adaptación inspirada en los principios públicos del método LEK (Lectura y escritura por kinestemas), no los gestos oficiales exactos de su guía impresa.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "Veu en català: audiodescripcions generades amb Matxa-TTS v2 (Barcelona Supercomputing Center / Projecte Aina), veu balear femenina. Matxa és d'ús no comercial: aquests àudios no estan coberts per la llicència del codi i cal substituir-los per a un ús comercial.",
                    "Voz en catalán: audiodescripciones generadas con Matxa-TTS v2 (Barcelona Supercomputing Center / Projecte Aina), voz balear femenina. Matxa es de uso no comercial: estos audios no están cubiertos por la licencia del código y deben sustituirse para un uso comercial.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "Codi obert amb llicència MIT. Vegeu LICENSE i NOTICE al repositori.",
                    "Código abierto con licencia MIT. Véase LICENSE y NOTICE en el repositorio.",
                ),
                fontSize = 16.sp,
            )
        }
    }
}
