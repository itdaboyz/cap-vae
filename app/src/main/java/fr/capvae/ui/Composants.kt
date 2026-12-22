package fr.capvae.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Carte(
    modifier: Modifier = Modifier,
    fond: Color = Color.White,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(fond)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
fun Barre(progression: Float, couleur: Color = Couleurs.vertMoyen, hauteur: Dp = 6.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(hauteur)
            .clip(RoundedCornerShape(hauteur / 2))
            .background(Couleurs.trait)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progression.coerceIn(0f, 1f))
                .height(hauteur)
                .clip(RoundedCornerShape(hauteur / 2))
                .background(couleur)
        )
    }
}

@Composable
fun Anneau(
    progression: Float,
    taille: Dp,
    epaisseur: Dp,
    couleur: Color,
    fondAnneau: Color,
    centre: @Composable () -> Unit,
) {
    Box(Modifier.size(taille), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(taille)) {
            val e = epaisseur.toPx()
            val s = Size(size.width - e, size.height - e)
            val o = Offset(e / 2, e / 2)
            drawArc(fondAnneau, 0f, 360f, false, o, s, style = Stroke(e))
            drawArc(couleur, -90f, 360f * progression.coerceIn(0f, 1f), false, o, s, style = Stroke(e, cap = StrokeCap.Round))
        }
        centre()
    }
}

@Composable
fun Pastille(texte: String, fond: Color, couleur: Color, icone: ImageVector? = null) {
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(fond)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icone != null) Icon(icone, null, tint = couleur, modifier = Modifier.size(18.dp))
        Text(texte, color = couleur, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun Etiquette(texte: String, fond: Color = Couleurs.vertFond, couleur: Color = Couleurs.vert) {
    Text(
        texte,
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fond)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        color = couleur,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun Rond(icone: ImageVector, fond: Color, couleur: Color, taille: Dp = 48.dp) {
    Box(Modifier.size(taille).clip(CircleShape).background(fond), contentAlignment = Alignment.Center) {
        Icon(icone, null, tint = couleur, modifier = Modifier.size(taille / 2))
    }
}

@Composable
fun TitreSection(texte: String, modifier: Modifier = Modifier) {
    Text(texte, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(top = 6.dp))
}

fun pluriel(n: Int, mot: String) = "$n $mot${if (n > 1) "s" else ""}"

fun formatMinutes(min: Int): String = when {
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} h"
    else -> "${min / 60} h ${"%02d".format(min % 60)}"
}

private const val SVG_GELULE = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><g transform="rotate(-40 12 12)"><rect x="3" y="8" width="18" height="8" rx="4" fill="#fff" stroke="#3B2440" stroke-width="1.8"/><path d="M12 8h-5a4 4 0 000 8h5z" fill="#F472B6" stroke="#3B2440" stroke-width="1.8"/></g></svg>"""

/** La monnaie de l'appli : une petite gélule rose et blanche. */
@Composable
fun IconeGelule(taille: Dp = 16.dp) {
    val d = androidx.compose.runtime.remember { fr.capvae.ui.pilou.DessinSvg.lire(SVG_GELULE) }
    Canvas(Modifier.size(taille)) { d.dessiner(this) }
}

/** Solde de gélules, en pastille. */
@Composable
fun SoldeGelules(solde: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Row(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        IconeGelule(18.dp)
        Text("$solde", color = Couleurs.roseFonce, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

/** Petite étiquette d'état d'un cadre. */
@Composable
fun EtatPuce(texte: String, fond: Color, couleur: Color) {
    Text(
        texte,
        Modifier.clip(RoundedCornerShape(999.dp)).background(fond).padding(horizontal = 9.dp, vertical = 3.dp),
        color = couleur, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
    )
}

private const val LIVRET_SVG = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 26 24"><g transform="translate(13 12)">
<path d="M0 -8C-4 -10.5 -9 -10.5 -12 -9V9C-9 7.5 -4 7.5 0 10Z" fill="#fff" stroke="#9D174D" stroke-width="1.9" stroke-linejoin="round"/>
<path d="M0 -8C4 -10.5 9 -10.5 12 -9V9C9 7.5 4 7.5 0 10Z" fill="#FCE7F3" stroke="#9D174D" stroke-width="1.9" stroke-linejoin="round"/>
<path d="M-8.5 -4.5h5M-8.5 -0.5h5M3.5 -4.5h5M3.5 -0.5h5" stroke="#F472B6" stroke-width="1.4" stroke-linecap="round" fill="none"/></g></svg>"""

/** Progression du livret : anneau dégradé rose → prune autour d'un livret ouvert, centré au pixel près. */
@Composable
fun AnneauLivret(progression: Float, modifier: Modifier = Modifier, taille: Dp = 44.dp, epaisseur: Dp = 5.dp) {
    val livre = androidx.compose.runtime.remember { fr.capvae.ui.pilou.DessinSvg.lire(LIVRET_SVG) }
    Canvas(modifier.size(taille)) {
        val e = epaisseur.toPx()
        val r = (size.minDimension - e) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color.White, r, c)
        drawCircle(Couleurs.trait, r, c, style = Stroke(e))
        val p = progression.coerceIn(0f, 1f)
        if (p > 0f) drawArc(
            androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF472B6), Couleurs.violet), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)),
            -90f, 360f * p, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(e, cap = StrokeCap.Round),
        )
        val cote = r * 1.15f
        livre.dessiner(this, androidx.compose.ui.geometry.Rect(c.x - cote / 2, c.y - cote / 2, c.x + cote / 2, c.y + cote / 2))
    }
}
