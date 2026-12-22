package fr.capvae.ui.pilou

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.capvae.R
import fr.capvae.logic.Boutique

enum class Humeur { Content, Clin, Dodo, Cligne }

/** Couleurs et tenue de Pilou. */
data class Apparence(val haut: String, val bas: String, val accessoire: String) {
    companion object {
        val classique = Apparence("#F9A8D4", "#FFF7FB", "noeud")

        fun de(peauId: String, tenueId: String): Apparence {
            val peau = Boutique.peau(peauId)
            return Apparence(peau.haut, peau.bas, peau.accessoire ?: tenueId)
        }
    }
}

private const val ENCRE = "#3B2440"

/** Le dessin de Pilou (viewBox 120 x 120), repris de la maquette. */
fun pilouSvg(a: Apparence, humeur: Humeur = Humeur.Content): String {
    val yeux = when (humeur) {
        Humeur.Content -> """<ellipse cx="50" cy="58" rx="6.5" ry="8" fill="$ENCRE"/><ellipse cx="70" cy="58" rx="6.5" ry="8" fill="$ENCRE"/>
<circle cx="52.5" cy="55" r="2.6" fill="#fff"/><circle cx="72.5" cy="55" r="2.6" fill="#fff"/><circle cx="48.5" cy="61" r="1.2" fill="#fff"/><circle cx="68.5" cy="61" r="1.2" fill="#fff"/>"""
        Humeur.Clin -> """<path d="M43.5 58q6.5-6 13 0" stroke="$ENCRE" stroke-width="3" fill="none" stroke-linecap="round"/><ellipse cx="70" cy="58" rx="6.5" ry="8" fill="$ENCRE"/><circle cx="72.5" cy="55" r="2.6" fill="#fff"/>"""
        Humeur.Dodo -> """<path d="M44 59q6 4 12 0M64 59q6 4 12 0" stroke="$ENCRE" stroke-width="3" fill="none" stroke-linecap="round"/>"""
        Humeur.Cligne -> """<path d="M44 58.5h12M64 58.5h12" stroke="$ENCRE" stroke-width="3.2" fill="none" stroke-linecap="round"/>"""
    }
    val bouche = if (humeur != Humeur.Dodo) """<path d="M55 70q5 5 10 0" stroke="$ENCRE" stroke-width="2.6" fill="#F472B6" stroke-linecap="round"/>"""
    else """<ellipse cx="60" cy="72" rx="3" ry="2.4" fill="$ENCRE"/>"""
    val acc = PilouData.accessoires[a.accessoire].orEmpty()
    return """<svg xmlns="http://www.w3.org/2000/svg" width="120" height="120" viewBox="0 0 120 120">
<ellipse cx="60" cy="108" rx="24" ry="4" fill="#000" opacity=".08"/>
<path d="M44 92l-3 10M76 92l3 10" stroke="$ENCRE" stroke-width="3.4" stroke-linecap="round" fill="none"/>
<path d="M33 66q-9 2-11 10M87 66q9 2 11 10" stroke="$ENCRE" stroke-width="3.4" stroke-linecap="round" fill="none"/>
<path d="M33 60V44a27 27 0 0154 0v16z" fill="${a.haut}"/>
<path d="M33 60v18a27 27 0 0054 0V60z" fill="${a.bas}"/>
<path d="M33 44a27 27 0 0154 0v34a27 27 0 01-54 0z" fill="none" stroke="$ENCRE" stroke-width="3"/>
<path d="M33 60h54" stroke="$ENCRE" stroke-width="2" opacity=".35" fill="none"/>
<path d="M41 36q4-9 12-11" stroke="#fff" stroke-width="4" stroke-linecap="round" opacity=".7" fill="none"/>
$yeux<ellipse cx="42" cy="69" rx="5" ry="3.2" fill="#FB7185" opacity=".55"/><ellipse cx="78" cy="69" rx="5" ry="3.2" fill="#FB7185" opacity=".55"/>$bouche$acc</svg>"""
}

/** Le décor seul (sans Pilou), pour animer Pilou par-dessus. */
fun decorSvg(id: String): String {
    val d = PilouData.decors.getValue(id)
    return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 140">${d.svg.replace("<svg x=", "<svg xmlns=\"http://www.w3.org/2000/svg\" x=")}</svg>"""
}

/** Une scène 200 x 140 : le décor, et Pilou tel que la candidate l'a habillé. */
fun sceneSvg(id: String, a: Apparence, humeur: Humeur = Humeur.Content): String {
    val d = PilouData.decors.getValue(id)
    val pilou = pilouSvg(if (d.accessoire != null) a.copy(accessoire = d.accessoire) else a, humeur)
        .replaceFirst("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"120\" height=\"120\"", "<svg x=\"${d.x}\" y=\"${d.y}\" width=\"110\" height=\"110\"")
    return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 140">${d.svg.replace("<svg x=", "<svg xmlns=\"http://www.w3.org/2000/svg\" x=")}$pilou</svg>"""
}

@Composable
fun Pilou(a: Apparence, modifier: Modifier = Modifier, taille: Dp = 120.dp, humeur: Humeur = Humeur.Content) {
    val dessin = remember(a, humeur) { DessinSvg.lire(pilouSvg(a, humeur)) }
    Canvas(modifier.size(taille)) { dessin.dessiner(this) }
}

/** Animations en boucle : coupées dans les aperçus de test (sinon le rendu attend sans fin). */
val LocalAnimations = androidx.compose.runtime.staticCompositionLocalOf { true }

@Composable
fun enBoucle(de: Float, a: Float, duree: Int, label: String, aller_retour: Boolean = true, lineaire: Boolean = false, fige: Float = de): Float {
    if (!LocalAnimations.current) return fige
    val t = rememberInfiniteTransition(label = label)
    val v by t.animateFloat(
        de, a,
        infiniteRepeatable(tween(duree, easing = if (lineaire) LinearEasing else FastOutSlowInEasing), if (aller_retour) RepeatMode.Reverse else RepeatMode.Restart),
        label = label,
    )
    return v
}

/** Pilou qui respire doucement (accueil, bulles). */
@Composable
fun PilouVivant(a: Apparence, modifier: Modifier = Modifier, taille: Dp = 120.dp, humeur: Humeur = Humeur.Content) {
    val s = enBoucle(1f, 1.04f, 1400, "respire")
    Pilou(a, modifier.graphicsLayer { scaleY = s; scaleX = 2f - s; transformOrigin = TransformOrigin(0.5f, 0.9f) }, taille, humeur)
}

/** Pilou qui fait coucou (fin de séance). */
@Composable
fun PilouCoucou(a: Apparence, modifier: Modifier = Modifier, taille: Dp = 130.dp) {
    val r = enBoucle(-8f, 8f, 600, "coucou", fige = -6f)
    Pilou(a, modifier.graphicsLayer { rotationZ = r; transformOrigin = TransformOrigin(0.5f, 0.9f) }, taille, Humeur.Clin)
}

/** Pilou qui saute de joie (passage de niveau). */
@Composable
fun PilouSaute(a: Apparence, modifier: Modifier = Modifier, taille: Dp = 190.dp) {
    val p = enBoucle(0f, 1f, 1400, "saut", aller_retour = false, lineaire = true, fige = 0.5f)
    // Courbe : écrasé, envol, retombée.
    val y = when {
        p < 0.2f -> 6f * (p / 0.2f)
        p < 0.45f -> 6f - 52f * ((p - 0.2f) / 0.25f)
        p < 0.6f -> -46f
        p < 0.8f -> -46f + 46f * ((p - 0.6f) / 0.2f)
        else -> 0f
    }
    val ecrase = when {
        p < 0.2f -> 1f - 0.1f * (p / 0.2f)
        p < 0.45f -> 0.9f + 0.16f * ((p - 0.2f) / 0.25f)
        p in 0.8f..0.9f -> 0.94f
        else -> 1f
    }
    val rot = if (p in 0.45f..0.6f) -6f + 12f * ((p - 0.45f) / 0.15f) else 0f
    Pilou(
        a,
        modifier.graphicsLayer {
            translationY = y * density
            scaleY = ecrase; scaleX = 2f - ecrase; rotationZ = rot
            transformOrigin = TransformOrigin(0.5f, 1f)
        },
        taille, Humeur.Clin,
    )
}

@Composable
fun Scene(id: String, a: Apparence, modifier: Modifier = Modifier, fond: Color = Color(0xFFFDF2F8), humeur: Humeur = Humeur.Content, gris: Boolean = false) {
    val d = PilouData.decors.getValue(id)
    val apparence = if (d.accessoire != null) a.copy(accessoire = d.accessoire) else a
    // Une scène grisée (pas encore débloquée) reste immobile.
    val temps = if (gris) remember { mutableFloatStateOf(1.3f) } else rememberTemps()
    BoxWithConstraints(
        modifier.aspectRatio(200f / 140f).clip(RoundedCornerShape(16.dp)).background(fond)
            .graphicsLayer { if (gris) alpha = 0.35f },
    ) {
        val k = maxWidth / 200f
        DecorAnime(id, temps, Modifier.fillMaxSize())
        Box(
            Modifier.offset(x = k * d.x, y = k * d.y).size(k * 110f).graphicsLayer {
                val t = temps.value
                val r = respiration(t)
                scaleX = 1f + r * 0.025f; scaleY = 1f - r * 0.025f
                rotationZ = penche(t)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.92f)
            },
        ) { Pilou(apparence, Modifier.fillMaxSize(), k * 110f, humeur) }
    }
}

// ---------- Bulles de BD ----------

val PoliceBD = FontFamily(Font(R.font.comic_neue_bold, FontWeight.Bold))
internal val Encre = Color(0xFF3B2440)

enum class Queue { Gauche, Haut, Aucune }

/** Bulle de BD : contour épais, ombre décalée, petite queue vers Pilou. */
@Composable
fun BulleBD(
    texte: String,
    modifier: Modifier = Modifier,
    queue: Queue = Queue.Gauche,
    taille: TextUnit = 15.sp,
    centre: Boolean = false,
    couleurTexte: Color = Encre,
) {
    val forme = RoundedCornerShape(18.dp)
    Box(
        modifier
            .padding(start = if (queue == Queue.Gauche) 12.dp else 0.dp, top = if (queue == Queue.Haut) 12.dp else 0.dp)
            .drawBehind {
                val o = 3.dp.toPx()
                drawRoundRect(Encre, topLeft = Offset(o, o), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
            }
            .clip(forme).background(Color.White).border(2.5.dp, Encre, forme)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(
            texte,
            style = TextStyle(fontFamily = PoliceBD, fontWeight = FontWeight.Bold, fontSize = taille, lineHeight = taille * 1.25f, color = couleurTexte),
            textAlign = if (centre) TextAlign.Center else TextAlign.Start,
        )
    }
    // La queue est dessinée par-dessus, à gauche ou en haut de la bulle.
}

/** Pilou qui parle : Pilou à gauche, bulle à droite, avec la queue qui le relie. */
@Composable
fun PilouParle(a: Apparence, texte: String, modifier: Modifier = Modifier, taille: Dp = 64.dp, humeur: Humeur = Humeur.Content, vivant: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        if (vivant) PilouVivant(a, taille = taille, humeur = humeur) else Pilou(a, taille = taille, humeur = humeur)
        Box(Modifier.weight(1f).padding(bottom = 6.dp)) {
            BulleBD(texte, queue = Queue.Gauche)
            Canvas(Modifier.padding(start = 0.dp, top = 0.dp).size(16.dp, 14.dp).align(Alignment.BottomStart).offset(y = (-10).dp)) {
                val p = Path().apply {
                    moveTo(size.width, 1f); lineTo(0f, size.height * 0.75f); lineTo(size.width, size.height * 0.68f); close()
                }
                drawPath(p, Color.White)
                val c = Path().apply { moveTo(size.width, 1f); lineTo(0f, size.height * 0.75f); lineTo(size.width, size.height * 0.68f) }
                drawPath(c, Encre, style = Stroke(2.5.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
    }
}
