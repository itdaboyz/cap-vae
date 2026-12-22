package fr.capvae.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
                            icon = { if (o == Onglet.Badges) IconePilouOnglet(onglet == o, etat.apparence()) else Icon(o.icone, null) },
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

/** Icône de l'onglet Pilou : Pilou en miniature, avec la couleur et l'accessoire choisis en boutique (pâli quand l'onglet n'est pas choisi). */
@Composable
fun IconePilouOnglet(choisi: Boolean, apparence: fr.capvae.ui.pilou.Apparence) {
    fr.capvae.ui.pilou.Pilou(
        apparence,
        Modifier.size(28.dp).graphicsLayer { alpha = if (choisi) 1f else 0.55f },
        taille = 28.dp,
    )
}
