package fr.capvae.ui.pilou

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Position horizontale de Pilou dans une scène (sur 200). */
fun positionPilou(id: String): Float = PilouData.decors[id]?.x ?: 18f

/**
 * Scène de l'accueil avec Pilou vivant par-dessus le décor : il cligne des yeux, sautille de temps en temps,
 * et saute en lâchant des cœurs quand on le touche.
 */
@Composable
fun ScenePilouVivante(
    id: String,
    a: Apparence,
    modifier: Modifier = Modifier,
    fond: Color = Color(0xFFFDF2F8),
    onToucher: () -> Unit = {},
) {
    val d = PilouData.decors.getValue(id)
    val apparence = if (d.accessoire != null) a.copy(accessoire = d.accessoire) else a
    val temps = rememberTemps()
    val anime = LocalAnimations.current
    val saut = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var humeur by remember { mutableStateOf(Humeur.Content) }
    var coeurs by remember { mutableIntStateOf(0) }
    val haptique = LocalHapticFeedback.current

    suspend fun sauter(hauteur: Float) {
        saut.animateTo(1f, tween((300 * hauteur).toInt().coerceAtLeast(180), easing = FastOutSlowInEasing))
        saut.animateTo(0f, tween(260, easing = LinearEasing))
    }
    if (anime) {
        // Clignement toutes les 2 à 5 s, parfois un double clignement.
        LaunchedEffect(Unit) {
            while (true) {
                delay(Random.nextLong(2000, 5000))
                repeat(if (Random.nextInt(4) == 0) 2 else 1) { humeur = Humeur.Cligne; delay(130); humeur = Humeur.Content; delay(140) }
            }
        }
        // Petit sautillement spontané.
        LaunchedEffect(Unit) { while (true) { delay(Random.nextLong(4000, 8000)); sauter(0.5f) } }
    }
    BoxWithConstraints(modifier.aspectRatio(200f / 140f).clip(RoundedCornerShape(18.dp)).background(fond)) {
        val k = maxWidth / 200f
        DecorAnime(id, temps, Modifier.fillMaxSize())
        val hauteurSaut = 18f
        Box(
            Modifier
                .offset(x = k * d.x, y = k * d.y)
                .size(k * 110f)
                .graphicsLayer {
                    val p = saut.value
                    val t = temps.value
                    val r = respiration(t) * (1f - p)
                    translationY = -p * hauteurSaut * k.toPx()
                    scaleX = 1f - p * 0.05f + r * 0.025f; scaleY = 1f + p * 0.05f - r * 0.025f
                    rotationZ = penche(t) * (1f - p)
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                    coeurs++
                    scope.launch { sauter(1f) }
                    onToucher()
                },
        ) { Pilou(apparence, Modifier.fillMaxSize(), k * 110f, humeur) }
        // Cœurs qui s'envolent à chaque toucher.
        key(coeurs) {
            if (coeurs > 0 && anime) {
                listOf(-14 to "💗", 10 to "✨", 2 to "💖").forEachIndexed { i, (dx, e) ->
                    val p = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { delay(i * 120L); p.animateTo(1f, tween(1100, easing = LinearEasing)) }
                    Text(
                        e, fontSize = 16.sp,
                        modifier = Modifier
                            .offset(x = k * (d.x + 50f + dx * (1f + p.value)), y = k * (d.y + 20f) - (p.value * 60).dp)
                            .graphicsLayer { alpha = if (p.value == 0f) 0f else 1f - p.value },
                    )
                }
            }
        }
    }
}

/**
 * Bulle de BD dont le texte s'écrit lettre à lettre : la bulle frémit et le téléphone vibre
 * légèrement toutes les quelques lettres, comme si Pilou parlait.
 */
@Composable
fun BulleTapee(texte: String, modifier: Modifier = Modifier, taille: TextUnit = 15.sp, vibrer: Boolean = true, queue: Boolean = true, queueX: androidx.compose.ui.unit.Dp = 28.dp) {
    val anime = LocalAnimations.current
    var montres by remember(texte) { mutableIntStateOf(if (anime) 0 else texte.length) }
    var tremble by remember { mutableStateOf(IntOffset.Zero) }
    val haptique = LocalHapticFeedback.current
    LaunchedEffect(texte) {
        if (!anime) return@LaunchedEffect
        while (montres < texte.length) {
            delay(if (texte[montres] in ".!?…") 180 else 38)
            montres++
            if (montres % 2 == 0) tremble = IntOffset(Random.nextInt(-1, 2), Random.nextInt(-1, 2))
            if (vibrer && montres % 4 == 0 && texte[montres - 1] != ' ') haptique.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        tremble = IntOffset.Zero
    }
    Box(modifier.offset { tremble }) {
        // Le texte complet, invisible, réserve la place : la bulle ne change pas de taille pendant l'écriture.
        Box {
            BulleBD(texte, queue = Queue.Aucune, taille = taille, couleurTexte = Color.Transparent)
            BulleBD(texte.take(montres), Modifier.matchParentSize(), queue = Queue.Aucune, taille = taille)
        }
        if (queue) Canvas(Modifier.align(Alignment.BottomStart).offset(x = queueX.coerceAtLeast(16.dp), y = 11.dp).size(18.dp, 14.dp)) {
            val p = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.2f, size.height); lineTo(size.width, 0f); close() }
            drawPath(p, Color.White)
            val c = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.2f, size.height); lineTo(size.width, 0f) }
            drawPath(c, Encre, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}
