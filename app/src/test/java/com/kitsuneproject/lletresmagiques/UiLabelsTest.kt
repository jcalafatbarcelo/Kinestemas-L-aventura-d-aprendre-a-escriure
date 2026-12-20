package com.kitsuneproject.lletresmagiques

import com.kitsuneproject.lletresmagiques.ui.difficultyLabel
import com.kitsuneproject.lletresmagiques.ui.t
import org.junit.Assert.assertEquals
import org.junit.Test

class UiLabelsTest {
    @Test
    fun `language selector chooses the corresponding text`() {
        assertEquals("ca", t(Lang.CA, "ca", "es"))
        assertEquals("es", t(Lang.ES, "ca", "es"))
    }

    @Test
    fun `difficulty labels are translated for both languages`() {
        assertEquals(listOf("Fàcil", "Mitjà", "Difícil"), Difficulty.entries.map { difficultyLabel(Lang.CA, it) })
        assertEquals(listOf("Fácil", "Medio", "Difícil"), Difficulty.entries.map { difficultyLabel(Lang.ES, it) })
    }
}
