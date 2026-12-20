package com.kitsuneproject.lletresmagiques.ui

import com.kitsuneproject.lletresmagiques.Difficulty
import com.kitsuneproject.lletresmagiques.Lang

internal const val APP_NAME = "Lletres màgiques: L'aventura d'aprendre a escriure"

internal fun t(lang: Lang, ca: String, es: String) = if (lang == Lang.CA) ca else es

internal fun difficultyLabel(lang: Lang, difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> t(lang, "Fàcil", "Fácil")
    Difficulty.MEDIUM -> t(lang, "Mitjà", "Medio")
    Difficulty.HARD -> t(lang, "Difícil", "Difícil")
}
