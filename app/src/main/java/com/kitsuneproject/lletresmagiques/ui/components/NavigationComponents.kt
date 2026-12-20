package com.kitsuneproject.lletresmagiques.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitsuneproject.lletresmagiques.ui.theme.Ink
import com.kitsuneproject.lletresmagiques.ui.theme.SkyDeep
import com.kitsuneproject.lletresmagiques.ui.theme.WoodDark

@Composable
internal fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            BackArrow(onBack)
            Spacer(Modifier.size(12.dp))
        }
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** Wooden signpost back arrow sprite, big for children. */
@Composable
internal fun BackArrow(onBack: () -> Unit, modifier: Modifier = Modifier) {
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
