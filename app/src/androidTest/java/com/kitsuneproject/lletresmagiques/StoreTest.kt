package com.kitsuneproject.lletresmagiques

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class StoreTest {
    private lateinit var base: Context
    private lateinit var context: Context
    private lateinit var prefsName: String

    @Before
    fun setUp() {
        base = InstrumentationRegistry.getInstrumentation().targetContext
        prefsName = "store-test-${UUID.randomUUID()}"
        context = object : ContextWrapper(base) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
                base.getSharedPreferences(prefsName, mode)
        }
    }

    @After
    fun tearDown() {
        base.deleteSharedPreferences(prefsName)
    }

    @Test
    fun profilesAndSettingsSurviveStoreRecreation() {
        val first = Store(context)
        val player = Player(12, "Test", "dragon-m")
        player.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.EASY, 3)
        player.attempts.add(Attempt("ca", "UPPER", "A", 2, 123L, Difficulty.EASY))
        first.lang = Lang.ES
        first.currentPlayerId = player.id
        first.savePlayers(listOf(player))

        val restored = Store(context)
        assertEquals(Lang.ES, restored.lang)
        assertEquals(12L, restored.currentPlayerId)
        assertEquals(listOf(player), restored.loadPlayers())
    }

    @Test
    fun legacyKeysMigrateAndKeepBestScore() {
        context.getSharedPreferences("kinestemas", Context.MODE_PRIVATE).edit().putString(
            "players",
            """[{"id":1,"name":"Test","avatar":"dragon-m","progress":{"ca:UPPER:A":3,"ca:UPPER:A:EASY":1,"bad":3}}]""",
        ).commit()
        val player = Store(context).loadPlayers().single()
        assertEquals(mapOf("ca:UPPER:A:EASY" to 3), player.progress)
        assertEquals(true, player.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM))
    }

    @Test
    fun damagedJsonReturnsEmptyList() {
        context.getSharedPreferences("kinestemas", Context.MODE_PRIVATE).edit()
            .putString("players", "not-json").commit()
        assertEquals(emptyList<Player>(), Store(context).loadPlayers())
    }

    @Test
    fun historyPersistsOnlyMostRecent300Attempts() {
        val player = Player(1, "Test", "dragon-m")
        repeat(305) { i ->
            player.attempts.add(Attempt("ca", "UPPER", "A", 2, i.toLong()))
        }
        Store(context).savePlayers(listOf(player))

        val attempts = Store(context).loadPlayers().single().attempts
        assertEquals(300, attempts.size)
        assertEquals(5L, attempts.first().epochMs)
        assertEquals(304L, attempts.last().epochMs)
    }

    @Test
    fun oldAttemptsDefaultToEasyAndInvalidStarsAreClamped() {
        context.getSharedPreferences("kinestemas", Context.MODE_PRIVATE).edit().putString(
            "players",
            """[{"id":1,"name":"Test","avatar":"dragon-m","progress":{"ca:UPPER:A":9},"attempts":[{"lang":"ca","mission":"UPPER","item":"A","stars":-2,"epochMs":1}]}]""",
        ).commit()
        val player = Store(context).loadPlayers().single()
        assertEquals(3, player.starsFor(Lang.CA, Mission.UPPER, "A"))
        assertEquals(0, player.attempts.single().stars)
        assertEquals(Difficulty.EASY, player.attempts.single().difficulty)
    }
}
