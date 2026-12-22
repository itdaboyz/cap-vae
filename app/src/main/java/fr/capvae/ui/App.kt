package fr.capvae.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.capvae.AppViewModel

enum class Onglet(val titre: String, val icone: ImageVector) {
    Semaine("Semaine", Icons.Outlined.Home),
    Parcours("Parcours", Icons.Outlined.Route),
    Historique("Historique", Icons.Outlined.CalendarMonth),
    Badges("Pilou", Icons.Outlined.EmojiEvents),
}

@Composable
fun App(vm: AppViewModel) {
    val etat by vm.etat.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var onglet by rememberSaveable { mutableStateOf(Onglet.Semaine) }
    var reglages by rememberSaveable { mutableStateOf(false) }
    var preparerSeance by rememberSaveable { mutableStateOf(false) }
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
        preparerSeance -> EcranPreparerSeance(vm, etat, onFermer = { preparerSeance = false })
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
                            icon = { Icon(o.icone, null) },
                            label = { Text(o.titre) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = if (o == Onglet.Badges) Couleurs.rose else Couleurs.vert,
                                selectedTextColor = if (o == Onglet.Badges) Couleurs.rose else Couleurs.vert,
                                indicatorColor = if (o == Onglet.Badges) Couleurs.roseFond else Couleurs.vertFond,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            if (nouveauxBadges.isNotEmpty()) FeteBadges(etat, nouveauxBadges, onFermer = { vm.badgesAnnonces(nouveauxBadges.map { it.id }.toSet()) })
            Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                when (onglet) {
                    Onglet.Semaine -> EcranSemaine(vm, etat, onSeance = { preparerSeance = true }, onReglages = { reglages = true }, onBoutique = { boutique = true })
                    Onglet.Parcours -> EcranParcours(vm, etat)
                    Onglet.Historique -> EcranHistorique(vm, etat)
                    Onglet.Badges -> EcranBadges(vm, etat, onBoutique = { boutique = true }, onAlbum = { album = true })
                }
            }
        }
    }
}
