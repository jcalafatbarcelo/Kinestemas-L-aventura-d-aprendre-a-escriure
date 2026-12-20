package com.kitsuneproject.lletresmagiques.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitsuneproject.lletresmagiques.Difficulty
import com.kitsuneproject.lletresmagiques.GuildScene
import com.kitsuneproject.lletresmagiques.Lang
import com.kitsuneproject.lletresmagiques.ui.components.TopBar
import com.kitsuneproject.lletresmagiques.ui.APP_NAME
import com.kitsuneproject.lletresmagiques.ui.difficultyLabel
import com.kitsuneproject.lletresmagiques.ui.t
import com.kitsuneproject.lletresmagiques.ui.components.ShieldIcon
import com.kitsuneproject.lletresmagiques.ui.theme.GreenDark
import com.kitsuneproject.lletresmagiques.ui.theme.SkyPale
import com.kitsuneproject.lletresmagiques.ui.theme.WoodDark

@Composable
internal fun AboutScreen(lang: Lang, onBack: () -> Unit) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Difficulty.entries.forEach { level ->
                    ShieldIcon(level, Modifier.height(44.dp))
                    Text(
                        difficultyLabel(lang, level),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WoodDark,
                    )
                }
            }
            Text(
                t(
                    lang,
                    "Dificultat: l'escut fàcil té números i fletxes; el mitjà, números sense fletxes; el difícil, ni números ni fletxes. Sense estrella guia en jugar: el traçat és lliure i es jutja l'ordre i la direcció. Cada escut guarda la millor marca, s'obre amb ⭐⭐⭐ a l'escut anterior del mateix repte i l'historial guarda cada intent.",
                    "Dificultad: el escudo fácil tiene números y flechas; el medio, números sin flechas; el difícil, ni números ni flechas. Sin estrella guía al jugar: el trazado es libre y se juzgan el orden y la dirección. Cada escudo guarda la mejor marca, se abre con ⭐⭐⭐ en el escudo anterior del mismo reto y el historial guarda cada intento.",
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
