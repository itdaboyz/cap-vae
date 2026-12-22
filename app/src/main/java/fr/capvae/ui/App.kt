package fr.capvae.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.capvae.AppViewModel

enum class Onglet(val titre: String, val icone: ImageVector) {
    Semaine("Semaine", Icons.Outlined.Home),
    Parcours("Parcours", Icons.Outlined.Route),
    Carnet("Carnet", Icons.AutoMirrored.Outlined.MenuBook),
    Badges("Pilou", Icons.Outlined.EmojiEvents),
}

@Composable
fun App(vm: AppViewModel) {
    val etat by vm.etat.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var onglet by rememberSaveable { mutableStateOf(Onglet.Semaine) }
    var reglages by rememberSaveable { mutableStateOf(false) }
    var boutique by rememberSaveable { mutableStateOf(false) }
    var album by rememberSaveable { mutableStateOf(false) }
    val bilanSeance by vm.bilanSeance.collectAsStateWithLifecycle()
    val niveau = fr.capvae.logic.Jeu.niveau(fr.capvae.logic.Jeu.xp(etat)).niveau
    val nouveauxBadges = if (etat.badgesVus == null || !etat.accueilFait) emptyList()
    else fr.capvae.logic.Badges.liste(etat).filter { it.obtenu && it.id !in etat.badgesVus!! }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.message.value = null
        }
    }

    when {
        !etat.accueilFait -> EcranAccueil(vm, etat)
        etat.enCours != null -> EcranSeance(vm, etat, snackbar)
        bilanSeance != null -> EcranFinSeance(vm, etat, bilanSeance!!, onFermer = { vm.fermerBilan() })
        etat.niveauVu in 1 until niveau -> FeteNiveau(etat, etat.niveauVu + 1, onFermer = { vm.niveauFete(etat.niveauVu + 1) })
        reglages -> EcranReglages(vm, etat, snackbar, onRetour = { reglages = false })
        boutique -> EcranBoutique(vm, etat, snackbar, onRetour = { boutique = false })
        album -> EcranAlbum(etat, onRetour = { album = false })
        else -> Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = Couleurs.fond,
            bottomBar = {
                NavigationBar(containerColor = androidx.compose.ui.graphics.Color.White) {
                    Onglet.entries.forEach { o ->
                        NavigationBarItem(
                            selected = onglet == o,
                            onClick = { onglet = o },
                            icon = { if (o == Onglet.Badges) IconePilouOnglet(onglet == o) else Icon(o.icone, null) },
                            label = { Text(o.titre) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Couleurs.rose,
                                selectedTextColor = Couleurs.rose,
                                indicatorColor = Couleurs.roseFond,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            if (nouveauxBadges.isNotEmpty()) FeteBadges(etat, nouveauxBadges, onFermer = { vm.badgesAnnonces(nouveauxBadges.map { it.id }.toSet()) })
            // Retour d'Android : revenir d'abord à l'onglet Semaine plutôt que de fermer l'appli.
            androidx.activity.compose.BackHandler(enabled = onglet != Onglet.Semaine) { onglet = Onglet.Semaine }
            Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                when (onglet) {
                    Onglet.Semaine -> EcranSemaine(vm, etat, onReglages = { reglages = true }, onBoutique = { boutique = true })
                    Onglet.Parcours -> EcranParcours(vm, etat)
                    Onglet.Carnet -> EcranCarnet(vm, etat)
                    Onglet.Badges -> EcranBadges(vm, etat, onBoutique = { boutique = true }, onAlbum = { album = true })
                }
            }
        }
    }
}

/** Icône de l'onglet Pilou : une petite gélule avec des yeux (pleine quand l'onglet est choisi). */
@Composable
fun IconePilouOnglet(choisi: Boolean) {
    val c = if (choisi) Couleurs.rose else Couleurs.texte2
    androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(2f * u)
        val corps = androidx.compose.ui.geometry.RoundRect(6f * u, 3f * u, 18f * u, 21f * u, 6f * u, 6f * u)
        if (choisi) {
            val haut = androidx.compose.ui.graphics.Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(6f * u, 3f * u, 18f * u, 15f * u, androidx.compose.ui.geometry.CornerRadius(6f * u), androidx.compose.ui.geometry.CornerRadius(6f * u)))
            }
            clipPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(corps) }) {
                drawRect(androidx.compose.ui.graphics.Color(0xFFF9A8D4), topLeft = androidx.compose.ui.geometry.Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(size.width, 12f * u))
            }
            haut.close()
        }
        drawPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(corps) }, c, style = stroke)
        drawLine(c, androidx.compose.ui.geometry.Offset(6f * u, 12f * u), androidx.compose.ui.geometry.Offset(18f * u, 12f * u), 1.4f * u, alpha = 0.5f)
        drawCircle(c, 1.3f * u, androidx.compose.ui.geometry.Offset(10f * u, 12.8f * u))
        drawCircle(c, 1.3f * u, androidx.compose.ui.geometry.Offset(14f * u, 12.8f * u))
    }
}
