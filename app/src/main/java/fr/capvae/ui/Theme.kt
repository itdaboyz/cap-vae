package fr.capvae.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Couleurs {
    // Palette v3 : tout en rose, prune pour ce qui est fait, pêche pour la série et les alertes douces.
    // Les anciens noms (vert, ambre) sont gardés pour ne pas tout renommer : ils pointent vers la nouvelle palette.
    val vert = Color(0xFFDB2777)        // couleur principale (boutons, onglet actif)
    val vertMoyen = Color(0xFFEC4899)   // barres de progression
    val vertClair = Color(0xFFFBCFE8)
    val vertFond = Color(0xFFFDF2F8)
    val ambre = Color(0xFFB4432F)       // pêche foncé : série, joker, retard
    val ambreFonce = Color(0xFF8F3424)
    val ambreFond = Color(0xFFFFE4DC)
    val peche = Color(0xFFF27059)
    val fond = Color(0xFFFFF8FB)
    val texte = Color(0xFF2E1F33)
    val texte2 = Color(0xFF7A6A7E)
    val trait = Color(0xFFF3E3EC)
    val rouge = Color(0xFFBE123C)
    val rougeFond = Color(0xFFFFF1F2)
    val indigo = Color(0xFF7C3AED)
    val indigoFond = Color(0xFFF5F3FF)
    val rose = Color(0xFFDB2777)
    val roseFonce = Color(0xFF9D174D)
    val roseFond = Color(0xFFFDF2F8)
    val roseTrait = Color(0xFFF3E3EC)
    val violet = Color(0xFF7C3AED)      // prune : fait, validé
    val violetFond = Color(0xFFEDE9FE)
    val lavande = Color(0xFFF5F3FF)
    val encre = Color(0xFF3B2440)
}

private val schema = lightColorScheme(
    primary = Couleurs.vert,
    onPrimary = Color.White,
    primaryContainer = Couleurs.vertFond,
    onPrimaryContainer = Couleurs.vert,
    secondary = Couleurs.violet,
    secondaryContainer = Couleurs.violetFond,
    onSecondaryContainer = Couleurs.violet,
    background = Couleurs.fond,
    surface = Couleurs.fond,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    onBackground = Couleurs.texte,
    onSurface = Couleurs.texte,
    onSurfaceVariant = Couleurs.texte2,
    outline = Couleurs.trait,
)

private val typo = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
        bodyLarge = t.bodyLarge.copy(fontSize = 16.sp),
        labelSmall = TextStyle(fontSize = 12.sp, color = Couleurs.texte2),
    )
}

@Composable
fun CapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = schema, typography = typo, content = content)
}
