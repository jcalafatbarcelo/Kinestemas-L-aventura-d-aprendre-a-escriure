package com.kitsuneproject.lletresmagiques.ui.profiles

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitsuneproject.lletresmagiques.Lang
import com.kitsuneproject.lletresmagiques.Player
import com.kitsuneproject.lletresmagiques.ui.components.AssetTexture
import com.kitsuneproject.lletresmagiques.ui.t
import com.kitsuneproject.lletresmagiques.ui.theme.*
import kotlin.math.max

private val AVATARS = listOf("dragon-m","dragon-f","fox-m","fox-f","owl","catbad-m","cat2-f","dog-m","dog-f","eagle-m","eagle-f","rabbit-f","bear","penguin","unicorn","knight-m","knight-f","wizard-m","wizard-f","elf-m","elf-f","pirate-m","pirate-f")
private fun avatarId(a:String)=when(a){"🐉"->"dragon-m";"🦊"->"fox-m";"🐱"->"cat2-f";"🦉"->"owl";"🦄"->"unicorn";else->if(a in AVATARS)a else "dragon-m"}
@Composable internal fun AvatarImage(avatar:String,modifier:Modifier=Modifier){AssetTexture("art/avatar-${avatarId(avatar)}.webp",modifier.clip(CircleShape).border(2.dp,GoldFrame,CircleShape),ContentScale.Crop)}
/** Card accent follows the avatar: fox amber, dragon teal, cat plum… */
private data class AvatarPalette(val accent:Color,val soft:Color,val deep:Color)
private fun avatarPalette(avatar:String):AvatarPalette=when(avatarId(avatar).substringBefore('-')){
 "fox"->AvatarPalette(Color(0xFFE07B2A),Color(0xFFFBE3C8),Color(0xFF9A4E12))
 "dragon"->AvatarPalette(Color(0xFF1F9E8E),Color(0xFFD3F0E8),Color(0xFF14665C))
 "cat","catbad","cat2"->AvatarPalette(Color(0xFF8E5AA8),Color(0xFFEBDFF5),Color(0xFF5E3A73))
 "dog"->AvatarPalette(Color(0xFFB07A3F),Color(0xFFF3E2C8),Color(0xFF75501F))
 "owl","eagle"->AvatarPalette(Color(0xFF7A6AA8),Color(0xFFE4DEF5),Color(0xFF4E4370))
 "rabbit","unicorn"->AvatarPalette(Color(0xFFD96C9E),Color(0xFFFBE0EC),Color(0xFF96456B))
 "bear"->AvatarPalette(Color(0xFF9A6A42),Color(0xFFF0DFC9),Color(0xFF66452A))
 "penguin"->AvatarPalette(Color(0xFF3E7FA8),Color(0xFFD8EBF5),Color(0xFF28536E))
 "knight"->AvatarPalette(Color(0xFFC24E3A),Color(0xFFF9DCD4),Color(0xFF82301F))
 "wizard","elf"->AvatarPalette(Color(0xFF3E8E4F),Color(0xFFDDF0DF),Color(0xFF2E6B3A))
 "pirate"->AvatarPalette(Color(0xFFB03A48),Color(0xFFF7D9DC),Color(0xFF75262F))
 else->AvatarPalette(GoldFrame,Color(0xFFFFF3D6),WoodDark)
}
/** Illustrated wooden arrow button for the player slider. */
@Composable private fun SliderArrow(left:Boolean,enabled:Boolean,onClick:()->Unit){
 Box(Modifier.size(48.dp).graphicsLayer(alpha=if(enabled)1f else .35f)
   .clickable(enabled=enabled){onClick()}){
  AssetTexture(if(left)"art/btn-arrow-left.webp" else "art/btn-arrow-right.webp",Modifier.fillMaxSize(),ContentScale.Fit)
 }
}
/** Lletres màgiques logo artwork with its subtitle, not text plus a book icon. */
@Composable private fun KinestemasLogo(){
 // Validated child-friendly logo artwork; subtitle is integrated in it.
 AssetTexture("art/logo-lletres-magiques.webp",Modifier.width(196.dp).height(151.dp),ContentScale.Fit)
}

@Composable
internal fun ProfilesScreen(
    lang: Lang, players: List<Player>, onPick: (Player) -> Unit,
    onCreate: (String, String) -> Unit, onEdit: (Player, String, String) -> Unit,
    onDelete: (Player) -> Unit,
) {
    var showCreate by remember { mutableStateOf(players.isEmpty()) }
    var editing by remember { mutableStateOf<Player?>(null) }
    var deleting by remember { mutableStateOf<Player?>(null) }
    var start by remember { mutableIntStateOf(0) }
    val maxStart=max(0,players.size-2); val clampedStart=start.coerceIn(0,maxStart)
    // Full-screen reception scene: the illustration reaches every edge,
    // player cards sit on the counter at the bottom and "Nou jugador"
    // stays apart below them, as in the approved mockup.
    Box(Modifier.fillMaxSize()) {
        AssetTexture("art/guild-reception-full.webp",Modifier.matchParentSize(),ContentScale.Crop)
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal=16.dp,vertical=10.dp),
            verticalAlignment=Alignment.CenterVertically,
        ){
            KinestemasLogo(); Spacer(Modifier.weight(1f))
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical=12.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp),
        ){
            // Slider without loop: neighbouring cards are normal cards
            // running under the arrows and clipped by the screen edge,
            // so what fits is shown and the rest is hidden.
            BoxWithConstraints(Modifier.fillMaxWidth().height(240.dp)){
              // Two cards fit between the square arrows; sliding left
              // aligns the next card with the left arrow. Cards are
              // clipped to the inner region, arrows never overlay them.
              val arrowReserve=56.dp; val gap=10.dp
              val cardW=minOf(158.dp,(maxWidth-arrowReserve*2-gap)/2); val step=cardW+gap
              val targetOffset=if(players.size<=2){
                (maxWidth-(cardW*players.size+gap*max(0,players.size-1)))/2
              } else {
                // First card starts fully accessible inside the left
                // arrow; neighbours stay visible under the arrow zones.
                arrowReserve-step*clampedStart
              }
              val rowOffset by animateDpAsState(targetOffset,tween(350),label="playerSlider")
              Box(Modifier.fillMaxSize().clip(RoundedCornerShape(0.dp))){
              Row(Modifier.offset(x=rowOffset).wrapContentWidth(unbounded=true).height(240.dp),horizontalArrangement=Arrangement.spacedBy(gap),verticalAlignment=Alignment.CenterVertically){
              players.forEach{p->
                val pal=avatarPalette(p.avatar)
                Card(Modifier.requiredWidth(cardW).height(232.dp).clickable{onPick(p)},colors=CardDefaults.cardColors(containerColor=ParchmentCard),shape=RoundedCornerShape(16.dp),border=BorderStroke(2.dp,pal.accent),elevation=CardDefaults.cardElevation(4.dp)){
                  Column(Modifier.fillMaxSize().padding(horizontal=10.dp,vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                    Box(Modifier.clip(CircleShape).background(pal.soft).padding(4.dp)){AvatarImage(p.avatar,Modifier.size(64.dp))}
                    Spacer(Modifier.height(5.dp))
                    Text(p.name,fontSize=22.sp,fontWeight=FontWeight.Bold,maxLines=1,textAlign=TextAlign.Center,color=pal.deep)
                    Text("★ ${p.totalStars(Lang.CA)+p.totalStars(Lang.ES)} "+t(lang,"estrelles","estrellas"),maxLines=1,fontSize=14.sp,color=pal.deep,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,modifier=Modifier.clip(RoundedCornerShape(50)).background(pal.soft).padding(horizontal=10.dp,vertical=2.dp))
                    Text("${p.attempts.size} "+t(lang,"reptes fets","retos hechos"),fontSize=12.sp,color=WoodDark,textAlign=TextAlign.Center)
                    Spacer(Modifier.height(5.dp))
                    Button(onClick={onPick(p)},colors=ButtonDefaults.buttonColors(containerColor=pal.accent),shape=RoundedCornerShape(12.dp),contentPadding=PaddingValues(horizontal=18.dp,vertical=4.dp)){Text(t(lang,"Jugar ▶","Jugar ▶"),fontWeight=FontWeight.Bold,maxLines=1)}
                    Row(horizontalArrangement=Arrangement.Center){Text("✏️",fontSize=17.sp,modifier=Modifier.clickable{editing=p}.padding(3.dp));Text("🗑️",fontSize=17.sp,modifier=Modifier.clickable{deleting=p}.padding(3.dp))}
                  }
                }
              }
              }
              }
              if(players.size>2){
                Box(Modifier.align(Alignment.CenterStart).padding(start=4.dp)){SliderArrow(true,clampedStart>0){start=clampedStart-1}}
                Box(Modifier.align(Alignment.CenterEnd).padding(end=4.dp)){SliderArrow(false,clampedStart<maxStart){start=clampedStart+1}}
              }
            }
            Card(Modifier.fillMaxWidth().padding(horizontal=14.dp).clickable{showCreate=true},colors=CardDefaults.cardColors(containerColor=Color(0xFFFFF3D6)),shape=RoundedCornerShape(16.dp),border=BorderStroke(1.5.dp,GoldFrame),elevation=CardDefaults.cardElevation(4.dp)){
                Row(Modifier.padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Gold),contentAlignment=Alignment.Center){Text("+",fontSize=34.sp,fontWeight=FontWeight.Bold,color=ParchmentCard)}
                    Column{Text(t(lang,"Nou jugador","Nuevo jugador"),fontSize=21.sp,fontWeight=FontWeight.Bold,color=GreenDark,maxLines=1);Text("📜 "+t(lang,"Crea el teu heroi","Crea tu heroi"),fontSize=13.sp,color=WoodDark,maxLines=1)}
                }
            }
            if(players.isEmpty()) Text(t(lang,"Crea el primer jugador!","¡Crea el primer jugador!"),fontSize=18.sp,fontWeight=FontWeight.Bold,color=ParchmentCard)
        }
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
