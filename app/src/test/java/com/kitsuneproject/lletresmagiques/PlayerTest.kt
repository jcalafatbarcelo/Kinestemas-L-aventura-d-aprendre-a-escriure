package com.kitsuneproject.lletresmagiques

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTest {
    private fun player(id: Long = 1) = Player(id, "Test", "dragon-m")

    @Test
    fun `unlocking is scoped to player language mission and item`() {
        val first = player()
        val second = player(2)
        assertTrue(first.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.EASY))
        first.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.EASY, 2)
        assertFalse(first.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM))
        first.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.EASY, 3)
        assertTrue(first.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM))
        assertFalse(first.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.HARD))
        assertFalse(first.isUnlocked(Lang.ES, Mission.UPPER, "A", Difficulty.MEDIUM))
        assertFalse(first.isUnlocked(Lang.CA, Mission.LOWER, "A", Difficulty.MEDIUM))
        assertFalse(first.isUnlocked(Lang.CA, Mission.UPPER, "B", Difficulty.MEDIUM))
        assertFalse(second.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM))
        first.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM, 3)
        assertTrue(first.isUnlocked(Lang.CA, Mission.UPPER, "A", Difficulty.HARD))
        assertEquals(Difficulty.HARD, first.highestUnlocked(Lang.CA, Mission.UPPER, "A"))
    }

    @Test
    fun `best score does not decrease and is clamped independently by level`() {
        val p = player()
        p.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.EASY, 2)
        p.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.EASY, 1)
        p.recordStars(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM, 9)
        p.recordStars(Lang.CA, Mission.UPPER, "B", Difficulty.EASY, -1)
        assertEquals(2, p.starsFor(Lang.CA, Mission.UPPER, "A", Difficulty.EASY))
        assertEquals(3, p.starsFor(Lang.CA, Mission.UPPER, "A", Difficulty.MEDIUM))
        assertEquals(0, p.starsFor(Lang.CA, Mission.UPPER, "B", Difficulty.EASY))
        assertEquals(5, p.totalStars(Lang.CA))
        assertEquals(2, p.totalStars(Lang.CA, Difficulty.EASY))
        assertEquals(0, p.totalStars(Lang.ES))
    }

    @Test
    fun `legacy and current keys migrate while malformed keys are rejected`() {
        assertEquals("ca:UPPER:A:EASY", Player.migrateProgressKey("ca:UPPER:A"))
        assertEquals("es:WORDS:piña:HARD", Player.migrateProgressKey("es:WORDS:piña:HARD"))
        for (key in listOf("", "fr:UPPER:A", "ca:INVALID:A", "ca:UPPER:", "ca:UPPER:A:easy", "ca:UPPER:A:EASY:extra")) {
            assertNull("Expected invalid key: $key", Player.migrateProgressKey(key))
        }
    }

    @Test
    fun `unknown difficulty defaults to easy`() {
        assertEquals(Difficulty.EASY, Difficulty.fromName(null))
        assertEquals(Difficulty.EASY, Difficulty.fromName("unknown"))
        assertEquals(Difficulty.MEDIUM, Difficulty.fromName("MEDIUM"))
        assertNull(Difficulty.HARD.next())
    }

    @Test
    fun `progress keys preserve exact language mission item and difficulty`() {
        assertEquals("ca:LOWER:ç:EASY", Player.progressKey(Lang.CA, Mission.LOWER, "ç", Difficulty.EASY))
        assertEquals("es:WORDS:piña:MEDIUM", Player.progressKey(Lang.ES, Mission.WORDS, "piña", Difficulty.MEDIUM))
    }

    @Test
    fun `difficulty transition follows level order`() {
        assertEquals(Difficulty.MEDIUM, Difficulty.EASY.next())
        assertEquals(Difficulty.HARD, Difficulty.MEDIUM.next())
        assertNull(Difficulty.HARD.next())
    }
}
