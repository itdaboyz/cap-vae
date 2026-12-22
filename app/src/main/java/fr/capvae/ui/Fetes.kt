package fr.capvae.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.capvae.AppViewModel
import fr.capvae.data.Etat
import fr.capvae.logic.Badges
import fr.capvae.logic.Boutique
import fr.capvae.logic.Jeu
import fr.capvae.logic.Paroles
import fr.capvae.ui.pilou.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Etat.apparence() = Apparence.de(peau, tenue)

private val couleursConfettis = listOf(Color(0xFFF472B6), Color(0xFFFDBA74), Color(0xFF60A5FA), Color(0xFFC4B5FD), Color(0xFFA78BFA), Color(0xFFFB923C))

/** Pluie de confettis qui tourne en boucle. */
@Composable
fun Confettis(modifier: Modifier = Modifier, nombre: Int = 36) {
    val temps = enBoucle(0f, 1f, 4000, "confettis", aller_retour = false, lineaire = true, fige = 0.3f)
    Canvas(modifier) {
        repeat(nombre) { i ->
            val vitesse = 0.7f + (i % 5) * 0.12f
            val p = ((temps * vitesse + i * 0.137f) % 1f)
            val x = ((i * 37) % 100) / 100f * size.width + sin((p * 6 + i).toDouble()).toFloat() * 14f
            val y = -20f + p * (size.height + 40f)
            rotate(p * 720f + i * 30, Offset(x, y)) {
                drawRect(couleursConfettis[i % couleursConfettis.size], Offset(x - 4f, y - 7f), Size(8.dp.toPx() / 1.6f, 14.dp.toPx() / 1.6f))
            }
        }
    }
}

/** Rayons qui tournent derrière Pilou. */
@Composable
fun Rayons(modifier: Modifier = Modifier) {
    val angle = enBoucle(0f, 360f, 14000, "rayons", aller_retour = false, lineaire = true)
    Canvas(modifier.rotate(angle)) {
        val c = center
        val r = size.maxDimension
        for (i in 0 until 18) {
            val a0 = (i * 20.0) * PI / 180
            val a1 = (i * 20.0 + 10) * PI / 180
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + (r * cos(a0)).toFloat(), c.y + (r * sin(a0)).toFloat())
                lineTo(c.x + (r * cos(a1)).toFloat(), c.y + (r * sin(a1)).toFloat())
                close()
            }
            drawPath(p, Color.White.copy(alpha = 0.35f))
        }
    }
}

/** Passage de niveau : Pilou saute sous les confettis et montre ce qui est débloqué. */
@Composable
fun FeteNiveau(etat: Etat, niveau: Int, onFermer: () -> Unit) {
    BackHandler(onBack = onFermer)
    val anime = fr.capvae.ui.pilou.LocalAnimations.current
    val apparition = remember { Animatable(if (anime) 0f else 1f) }
    LaunchedEffect(Unit) { apparition.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 200f)) }
    val nouveautes = Boutique.nouveautes(niveau)
    Box(
        Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFFCE7F3), Color(0xFFF9A8D4)), radius = 1400f)),
    ) {
        Rayons(Modifier.fillMaxSize())
        Confettis(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(30.dp))
            Column(Modifier.graphicsLayer { scaleX = apparition.value; scaleY = apparition.value }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NIVEAU", color = Couleurs.roseFonce, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 3.sp)
                Text("$niveau", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 88.sp,
                    style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Couleurs.rose, Offset(0f, 8f), 0f)))
            }
            Spacer(Modifier.weight(1f))
            PilouSaute(etat.apparence().copy(accessoire = if (etat.peau == "classique" && etat.tenue == "noeud") "couronne" else etat.apparence().accessoire))
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (nouveautes.isEmpty()) "Bravo, tu montes de niveau !" else "Bravo, tu débloques :", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    nouveautes.take(2).forEach { a -> VignetteArticle(etat, a.id, Modifier.width(96.dp)) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.height(64.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconeGelule(26.dp)
                            Text("+50", color = Couleurs.roseFonce, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        }
                        Text("gélules", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (nouveautes.size > 2) Text("et ${nouveautes.size - 2} autre${if (nouveautes.size > 3) "s" else ""} en boutique", style = MaterialTheme.typography.labelSmall)
                Button(onClick = onFermer, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Couleurs.rose)) {
                    Text("Trop bien !", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }
    }
}

/** Petite vignette d'un article (Pilou, tenue, icône, titre…). */
@Composable
fun VignetteArticle(etat: Etat, id: String, modifier: Modifier = Modifier, sansNom: Boolean = false) {
    val a = Boutique.article(id) ?: return
    val cle = id.substringAfter(":")
    BoxWithConstraints(modifier) {
        val t = if (sansNom) minOf(maxWidth, maxHeight) else 64.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(t), contentAlignment = Alignment.Center) {
                when (a.rayon) {
                    Boutique.Rayon.Peau -> Pilou(Apparence.de(cle, etat.tenue), taille = t)
                    Boutique.Rayon.Tenue -> Pilou(Apparence.de(etat.peau, cle).let { if (Boutique.peau(etat.peau).accessoire != null) it.copy(accessoire = cle) else it }, taille = t)
                    Boutique.Rayon.Icone -> IconeAppli(cle, t * 0.88f)
                    Boutique.Rayon.Titre -> Text("« »", fontSize = (t.value * 0.4f).sp, color = Couleurs.rose, fontWeight = FontWeight.ExtraBold)
                    Boutique.Rayon.Fiche -> Text("💡", fontSize = (t.value * 0.45f).sp)
                    Boutique.Rayon.Option -> Text("🛡️", fontSize = (t.value * 0.45f).sp)
                }
            }
            if (!sansNom) Text(a.nom, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

/** Aperçu d'une icône d'appli. */
@Composable
fun IconeAppli(id: String, taille: androidx.compose.ui.unit.Dp) {
    val i = Boutique.icones.firstOrNull { it.id == id } ?: Boutique.icones.first()
    val fond = Color(android.graphics.Color.parseColor(i.fond))
    Box(Modifier.size(taille).clip(RoundedCornerShape(taille / 4)).background(fond), contentAlignment = Alignment.Center) {
        if (i.peau == null) androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Outlined.Explore, null, tint = Color.White, modifier = Modifier.size(taille * 0.6f),
        ) else Pilou(Apparence.de(i.peau, "aucun"), taille = taille * 0.92f)
    }
}

/** Écran de fin de séance : Pilou félicite, avec le bilan qui se met à jour pendant la relecture du Word. */
@Composable
fun EcranFinSeance(vm: AppViewModel, etat: Etat, bilan: AppViewModel.BilanSeance, onFermer: () -> Unit) {
    BackHandler(onBack = onFermer)
    val xp = Jeu.xp(etat) - bilan.xpAvant
    val gel = Boutique.gagnees(etat) - bilan.gelulesAvant
    val car = etat.cadres.values.sumOf { it.caracteres } - bilan.caracteresAvant
    val sem = Jeu.semaineCourante(etat, vm.aujourdHui())
    val obligatoires = sem?.objectifs?.filter { !it.bonus }.orEmpty()
    val faits = if (sem == null) 0 else obligatoires.count { Jeu.progression(etat, sem, it).fait }
    val cadre = bilan.cadreId?.let { fr.capvae.model.Referentiel.cadre(it) }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Couleurs.roseFond, Couleurs.fond))).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        PilouCoucou(etat.apparence())
        Text("BRAVO !", fontFamily = PoliceBD, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = Couleurs.rose, modifier = Modifier.rotate(-3f))
        BulleBD(Paroles.finSeance(bilan.minutes, car.coerceAtLeast(0), cadre?.libelle, bilan.graine), Modifier.fillMaxWidth(), queue = Queue.Aucune, taille = 16.sp, centre = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chiffre("+${xp.coerceAtLeast(0)}", "XP", Couleurs.vert, Modifier.weight(1f))
            Chiffre("+${gel.coerceAtLeast(0)}", "gélules", Couleurs.roseFonce, Modifier.weight(1f))
            Chiffre("$faits/${obligatoires.size}", "objectifs", Couleurs.ambre, Modifier.weight(1f))
        }
        if (car > 0) Text("+$car caractères dans ton livret depuis le début de la séance.", style = MaterialTheme.typography.labelSmall)
        else Text("Pense à enregistrer ton Word : l'appli le relit et met tes gains à jour.", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onFermer, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(999.dp)) {
            Text("Continuer", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun Chiffre(valeur: String, libelle: String, couleur: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valeur, color = couleur, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        Text(libelle, style = MaterialTheme.typography.labelSmall)
    }
}

/** Pilou annonce les nouveaux badges. */
@Composable
fun FeteBadges(etat: Etat, nouveaux: List<Badges.Badge>, onFermer: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFermer,
        containerColor = Color.White,
        confirmButton = { TextButton(onClick = onFermer) { Text("Trop bien !", color = Couleurs.rose, fontWeight = FontWeight.Bold) } },
        title = null,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PilouParle(etat.apparence(), if (nouveaux.size == 1) "Nouveau badge ! +30 gélules" else "${nouveaux.size} nouveaux badges ! +${nouveaux.size * 30} gélules", taille = 70.dp, humeur = Humeur.Clin)
                nouveaux.take(5).forEach { b ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pilou(Apparence.de(b.peau, "aucun"), taille = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(b.nom, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(b.description, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
    )
}
