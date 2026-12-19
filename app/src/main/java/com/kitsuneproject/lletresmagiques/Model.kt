package com.kitsuneproject.lletresmagiques

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class Lang(val code: String) { CA("ca"), ES("es") }

enum class Mission { UPPER, LOWER, NUMBERS, WORDS }

/**
 * Difficulty of a challenge ("reto"), chosen with the shield selector before
 * tracing. Each level keeps its own best stars per player/language/mission/item:
 *  - [EASY]: numbered start circles + direction arrows.
 *  - [MEDIUM]: numbered start circles, but no direction arrows.
 *  - [HARD]: no numbered circles and no arrows.
 * A level unlocks when the previous one reaches 3 stars on that same
 * challenge; see [Player.isUnlocked].
 */
enum class Difficulty {
    EASY, MEDIUM, HARD;

    /** Next harder level, or null when already at the hardest shield. */
    fun next(): Difficulty? = entries.getOrNull(ordinal + 1)

    companion object {
        fun fromName(name: String?): Difficulty =
            entries.firstOrNull { it.name == name } ?: EASY
    }
}

data class LetterInfo(
    val letter: String,
    val group: String,
    val sound: String,
    val emoji: String,
    val nameCa: String,
    val nameEs: String,
    val gestureCa: String,
    val gestureEs: String,
    val exampleCa: String,
    val exampleEs: String,
    val audioCa: String?,
    val audioEs: String?,
) {
    fun name(lang: Lang) = if (lang == Lang.CA) nameCa else nameEs
    fun gesture(lang: Lang) = if (lang == Lang.CA) gestureCa else gestureEs
    fun example(lang: Lang) = if (lang == Lang.CA) exampleCa else exampleEs
    fun audio(lang: Lang) = if (lang == Lang.CA) audioCa else audioEs

    /**
     * Asset base name (without ".mp3") of this letter's spoken description,
     * e.g. "ca_a", "ca_cedilla" for Ç, "es_enye" for Ñ. The explicit name in
     * letters.json wins; when it is absent (Ç has no Spanish entry, Ñ no
     * Catalan one) the name is derived, so every letter of both alphabets
     * maps to `assets/audio/<lang>_<slug>.mp3`. The speaker button checks
     * that the file actually exists before enabling itself, so a derived
     * name with no bundled file simply stays disabled.
     */
    fun audioAsset(lang: Lang): String = audio(lang) ?: "${lang.code}_${audioSlug(letter)}"

    companion object {
        /** File-name slug for a letter: Ç -> "cedilla", Ñ -> "enye", else lowercase. */
        fun audioSlug(letter: String): String = when (letter.uppercase()) {
            "Ç" -> "cedilla"
            "Ñ" -> "enye"
            else -> letter.lowercase()
        }

        /** Derived asset base name for any letter, even without a [LetterInfo]. */
        fun audioAssetFor(lang: Lang, letter: String): String =
            "${lang.code}_${audioSlug(letter)}"
    }
}

class LetterData private constructor(
    val orderCa: List<String>,
    val orderEs: List<String>,
    val letters: Map<String, LetterInfo>,
    val words: Map<Lang, List<String>>,
    val digitNames: Map<Lang, List<String>>,
) {
    fun order(lang: Lang) = if (lang == Lang.CA) orderCa else orderEs

    companion object {
        fun load(context: Context): LetterData {
            val text = context.assets.open("letters.json").bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            fun strList(arr: JSONArray) = (0 until arr.length()).map { arr.getString(it) }
            val letters = mutableMapOf<String, LetterInfo>()
            val arr = root.getJSONArray("letters")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                fun opt(key: String): String? =
                    if (o.isNull(key)) null else o.optString(key).ifEmpty { null }
                val info = LetterInfo(
                    letter = o.getString("letter"),
                    group = o.getString("group"),
                    sound = o.optString("sound"),
                    emoji = o.optString("emoji"),
                    nameCa = o.getString("name_ca"),
                    nameEs = o.getString("name_es"),
                    gestureCa = o.getString("gesture_ca"),
                    gestureEs = o.getString("gesture_es"),
                    exampleCa = o.getString("example_ca"),
                    exampleEs = o.getString("example_es"),
                    audioCa = opt("audio_ca"),
                    audioEs = opt("audio_es"),
                )
                letters[info.letter] = info
            }
            val wordsObj = root.getJSONObject("words")
            val digitsObj = root.getJSONObject("digits")
            return LetterData(
                orderCa = strList(root.getJSONArray("order_ca")),
                orderEs = strList(root.getJSONArray("order_es")),
                letters = letters,
                words = mapOf(
                    Lang.CA to strList(wordsObj.getJSONArray("ca")),
                    Lang.ES to strList(wordsObj.getJSONArray("es")),
                ),
                digitNames = mapOf(
                    Lang.CA to strList(digitsObj.getJSONArray("ca")),
                    Lang.ES to strList(digitsObj.getJSONArray("es")),
                ),
            )
        }
    }
}

data class Attempt(
    val lang: String,
    val mission: String,
    val item: String,
    val stars: Int,
    val epochMs: Long,
    /** Shield level the attempt was played at; legacy attempts count as EASY. */
    val difficulty: Difficulty = Difficulty.EASY,
)

data class Player(
    val id: Long,
    var name: String,
    var avatar: String,
    /**
     * Best stars (1..3) per challenge and difficulty level.
     * Key "ca:UPPER:A:EASY" (lang:mission:item:difficulty). Progress saved by
     * older versions used "ca:UPPER:A" with no level; [Store.loadPlayers]
     * migrates those keys to EASY, so existing stars are kept as the easy
     * shield and medium unlocks wherever easy already has 3 stars.
     */
    val progress: MutableMap<String, Int> = mutableMapOf(),
    val attempts: MutableList<Attempt> = mutableListOf(),
) {
    /** All stars earned in [lang], across every mission, item and level. */
    fun totalStars(lang: Lang): Int =
        progress.entries.filter { it.key.startsWith(lang.code + ":") }.sumOf { it.value }

    /** Stars earned in [lang] at one difficulty level only. */
    fun totalStars(lang: Lang, difficulty: Difficulty): Int =
        progress.entries
            .filter { it.key.startsWith(lang.code + ":") && it.key.endsWith(":" + difficulty.name) }
            .sumOf { it.value }

    fun starsFor(
        lang: Lang,
        mission: Mission,
        item: String,
        difficulty: Difficulty = Difficulty.EASY,
    ): Int = progress[progressKey(lang, mission, item, difficulty)] ?: 0

    /**
     * EASY is always open. MEDIUM opens with 3 stars on EASY for this exact
     * challenge (player + language + mission + item), HARD with 3 on MEDIUM.
     */
    fun isUnlocked(lang: Lang, mission: Mission, item: String, difficulty: Difficulty): Boolean =
        when (difficulty) {
            Difficulty.EASY -> true
            Difficulty.MEDIUM -> starsFor(lang, mission, item, Difficulty.EASY) >= 3
            Difficulty.HARD -> starsFor(lang, mission, item, Difficulty.MEDIUM) >= 3
        }

    /** Hardest level currently open for this challenge (the sensible default). */
    fun highestUnlocked(lang: Lang, mission: Mission, item: String): Difficulty =
        Difficulty.entries.last { isUnlocked(lang, mission, item, it) }

    /** Records [stars] if it beats the stored best for this level. */
    fun recordStars(lang: Lang, mission: Mission, item: String, difficulty: Difficulty, stars: Int) {
        val key = progressKey(lang, mission, item, difficulty)
        if (stars > (progress[key] ?: 0)) progress[key] = stars.coerceIn(0, 3)
    }

    companion object {
        fun progressKey(lang: Lang, mission: Mission, item: String, difficulty: Difficulty): String =
            "${lang.code}:${mission.name}:$item:${difficulty.name}"

        /**
         * Normalises a stored progress key to the current 4-part form.
         * Legacy 3-part keys ("ca:UPPER:A") become EASY; anything malformed
         * (unknown language/mission/level, empty item) returns null so the
         * caller can drop it instead of crashing or inventing progress.
         */
        fun migrateProgressKey(key: String): String? {
            val parts = key.split(":")
            val lang = parts.getOrNull(0)
            val mission = parts.getOrNull(1)
            if (lang != Lang.CA.code && lang != Lang.ES.code) return null
            if (Mission.entries.none { it.name == mission }) return null
            return when (parts.size) {
                // Legacy format, before difficulty existed: stars = easy shield.
                3 -> if (parts[2].isEmpty()) null else "$key:${Difficulty.EASY.name}"
                4 -> if (parts[2].isEmpty() || Difficulty.entries.none { it.name == parts[3] }) {
                    null
                } else {
                    key
                }
                else -> null
            }
        }
    }
}

/** Local-only persistence (SharedPreferences + JSON). No accounts, no network. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("kinestemas", Context.MODE_PRIVATE)

    var lang: Lang
        get() = if (prefs.getString("lang", "ca") == "es") Lang.ES else Lang.CA
        set(value) = prefs.edit().putString("lang", value.code).apply()

    var currentPlayerId: Long
        get() = prefs.getLong("currentPlayer", -1L)
        set(value) = prefs.edit().putLong("currentPlayer", value).apply()

    fun loadPlayers(): MutableList<Player> {
        val raw = prefs.getString("players", null) ?: return mutableListOf()
        // Never crash on damaged/legacy data: unreadable entries are skipped,
        // the rest of the profiles still load.
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return mutableListOf()
        val result = mutableListOf<Player>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val player = Player(
                id = o.optLong("id", i.toLong()),
                name = o.optString("name").ifEmpty { "🐉" },
                avatar = o.optString("avatar", "🐉"),
            )
            val prog = o.optJSONObject("progress") ?: JSONObject()
            prog.keys().forEach { k ->
                // Migrate pre-difficulty keys ("ca:UPPER:A") to the EASY shield,
                // keeping the best value if both forms somehow coexist.
                val migrated = Player.migrateProgressKey(k) ?: return@forEach
                val stars = prog.optInt(k, 0).coerceIn(0, 3)
                if (stars > (player.progress[migrated] ?: 0)) player.progress[migrated] = stars
            }
            val atts = o.optJSONArray("attempts") ?: JSONArray()
            for (j in 0 until atts.length()) {
                val a = atts.optJSONObject(j) ?: continue
                player.attempts += Attempt(
                    lang = a.optString("lang", Lang.CA.code),
                    mission = a.optString("mission"),
                    item = a.optString("item"),
                    stars = a.optInt("stars", 0).coerceIn(0, 3),
                    epochMs = a.optLong("epochMs", 0L),
                    // Attempts saved before difficulty existed were all "easy".
                    difficulty = Difficulty.fromName(a.optString("difficulty", null)),
                )
            }
            result += player
        }
        return result
    }

    fun savePlayers(players: List<Player>) {
        val arr = JSONArray()
        for (p in players) {
            val o = JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("avatar", p.avatar)
            val prog = JSONObject()
            p.progress.forEach { (k, v) -> prog.put(k, v) }
            o.put("progress", prog)
            val atts = JSONArray()
            // Keep the most recent 300 attempts per player.
            p.attempts.takeLast(300).forEach { a ->
                atts.put(
                    JSONObject()
                        .put("lang", a.lang)
                        .put("mission", a.mission)
                        .put("item", a.item)
                        .put("stars", a.stars)
                        .put("epochMs", a.epochMs)
                        .put("difficulty", a.difficulty.name)
                )
            }
            o.put("attempts", atts)
            arr.put(o)
        }
        prefs.edit().putString("players", arr.toString()).apply()
    }
}
