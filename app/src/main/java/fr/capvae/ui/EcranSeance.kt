package fr.capvae.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.capvae.AppViewModel
import fr.capvae.data.Etat
import fr.capvae.data.TypeObjectif
import fr.capvae.logic.Jeu
import fr.capvae.model.Referentiel
import kotlinx.coroutines.delay

/** Durées proposées, en minutes (0 = libre). */
val DUREES = listOf(10, 15, 25, 45, 0)

/** Feuille de séance : combien de temps, sur quoi, puis c'est parti. Réglée par défaut sur la durée habituelle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeuilleSeance(vm: AppViewModel, etat: Etat, onFermer: () -> Unit) {
    val semaine = Jeu.semaineCourante(etat, vm.aujourdHui())
    // Par défaut : le premier exemple à rédiger des objectifs de la semaine.
    val parDefaut = semaine?.objectifs?.firstOrNull { o ->
        o.type == TypeObjectif.REDIGER && !Jeu.progression(etat, semaine, o).fait
    }?.cadreId ?: Jeu.suggestions(etat).firstOrNull()?.cadreId
    var duree by remember { mutableIntStateOf(etat.dureeHabituelle) }
    var cadre by remember { mutableStateOf(parDefaut) }
    var choix by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onFermer, containerColor = Couleurs.fond, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Combien de temps ?", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DUREES.forEach { d -> PastilleChoix(if (d > 0) "$d" else "Libre", duree == d, Modifier.weight(1f)) { duree = d } }
            }
            Text("En minutes. Ta durée habituelle se règle dans les réglages.", style = MaterialTheme.typography.labelSmall)
            Text("Sur quoi tu écris ?", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            val c = cadre?.let { Referentiel.cadre(it) }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .border(2.dp, Couleurs.rose, RoundedCornerShape(16.dp)).clickable { choix = true }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    if (c != null && c.id == parDefaut) Text("SUGGÉRÉ", color = Couleurs.peche, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    Text(c?.libelle ?: "Rien de précis", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text(
                        if (c != null) "${Jeu.etatCadre(etat, c.id).caracteres} / ${fr.capvae.model.MAX_CARACTERES} caractères" else "Relecture, pièces justificatives…",
                        fontSize = 12.sp, color = Couleurs.texte2,
                    )
                }
                Text("Changer", color = Couleurs.rose, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Text("Écris dans ton livret Word, comme d'habitude. À la fin, l'appli relit le fichier et compte tes caractères.",
                style = MaterialTheme.typography.labelSmall)
            Button(
                onClick = { vm.demarrerSeance(duree.takeIf { it > 0 }, cadre); onFermer() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(999.dp),
            ) {
                Icon(Icons.Outlined.Edit, null)
                Spacer(Modifier.width(8.dp))
                Text(if (duree > 0) "C'est parti · $duree min" else "C'est parti", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
    if (choix) DialogueCadre(etat, onChoisir = { cadre = it; choix = false }, onFermer = { choix = false })
}

/** Petite case de choix arrondie (durées, jours). */
@Composable
fun PastilleChoix(texte: String, choisi: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(if (choisi) Couleurs.rose else Color.White)
            .border(1.5.dp, if (choisi) Couleurs.rose else Couleurs.vertClair, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texte, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (choisi) Color.White else Couleurs.texte, maxLines = 1) }
}

/** Choisir sur quoi écrire : 3 suggestions selon l'avancement, puis tout le livret. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogueCadre(etat: Etat, onChoisir: (String?) -> Unit, onFermer: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onFermer, containerColor = Color.White, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Sur quoi j'écris ?", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            val sugg = Jeu.suggestions(etat)
            if (sugg.isNotEmpty()) Text("SUGGÉRÉ POUR TOI", color = Couleurs.ambre, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            sugg.forEachIndexed { i, s ->
                val c = Referentiel.cadre(s.cadreId) ?: return@forEachIndexed
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (i == 0) Couleurs.vertFond else Color.White)
                        .border(if (i == 0) 2.dp else 1.dp, if (i == 0) Couleurs.vert else Couleurs.trait, RoundedCornerShape(14.dp))
                        .clickable { onChoisir(c.id) }.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text((if (s.relire) "Relire " else "") + c.libelle, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(s.raison, fontSize = 11.sp, color = Couleurs.texte2)
                    }
                    PuceCadre(etat, c)
                }
            }
            Text("TOUT LE LIVRET", color = Couleurs.texte2, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            LigneChoix(etat, Referentiel.projet, onChoisir)
            Referentiel.domaines.forEach { d ->
                val comps = Referentiel.competences.filter { it.domaine == d.numero && !Jeu.competenceNonExercee(etat, it.code) }
                if (comps.isEmpty()) return@forEach
                Text("Domaine ${d.numero} · ${d.court}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                comps.forEach { comp ->
                    Text("${comp.code} ${comp.titre}", fontSize = 12.sp, color = Couleurs.texte2)
                    Referentiel.cadresDe(comp).forEach { LigneChoix(etat, it, onChoisir) }
                }
            }
            TextButton(onClick = { onChoisir(null) }) { Text("Rien de précis cette fois") }
        }
    }
}

@Composable
private fun LigneChoix(etat: Etat, c: fr.capvae.model.Cadre, onChoisir: (String?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onChoisir(c.id) }.padding(horizontal = 4.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(c.nomCourt, Modifier.weight(1f), fontSize = 13.sp)
        PuceCadre(etat, c)
    }
}

@Composable
fun EcranSeance(vm: AppViewModel, etat: Etat, snackbar: SnackbarHostState) {
    val s = etat.enCours ?: return
    var maintenant by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var fin by remember { mutableStateOf(false) }
    var quitter by remember { mutableStateOf(false) }
    var choix by remember { mutableStateOf(false) }
    LaunchedEffect(s) {
        while (true) {
            maintenant = System.currentTimeMillis()
            delay(500)
        }
    }
    BackHandler { quitter = true }

    val ecoule = vm.ecouleMs(s, maintenant)
    val totalMs = s.dureeMin?.let { it * 60_000L }
    val affiche = if (totalMs != null) (totalMs - ecoule).coerceAtLeast(0) else ecoule
    val secondes = affiche / 1000
    val termine = totalMs != null && ecoule >= totalMs
    LaunchedEffect(termine) { if (termine) fin = true }

    val cadre = s.cadreId?.let { Referentiel.cadre(it) }
    val questions = cadre?.questions ?: listOf("Choisis une situation vécue et raconte-la simplement, comme à une collègue.")
    val indice = s.question % questions.size
    val question = questions[indice]
    val cochees = cadre?.let { Jeu.etatCadre(etat, it.id).questions }.orEmpty()

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = Couleurs.fond) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { quitter = true }, Modifier.clip(CircleShape).background(Color.White)) {
                    Icon(Icons.Outlined.Close, "Arrêter la séance")
                }
                Column(Modifier.weight(1f).clickable { choix = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Séance en cours", style = MaterialTheme.typography.labelSmall)
                    Text(cadre?.let { (it.competence?.let { c -> "Domaine ${c.domaine} · " } ?: "") + it.libelle } ?: "Écriture libre",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(Modifier.width(48.dp))
            }

            Anneau(
                progression = if (totalMs != null) ecoule.toFloat() / totalMs else ((ecoule / 1000) % 3600) / 3600f,
                taille = 220.dp, epaisseur = 12.dp, couleur = Couleurs.vertMoyen, fondAnneau = Couleurs.trait,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("%d:%02d".format(secondes / 60, secondes % 60), fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        when {
                            s.pauseDepuis != null -> "en pause"
                            totalMs != null -> "restantes"
                            else -> "écoulées"
                        },
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            Carte(Modifier.fillMaxWidth(), padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Lightbulb, null, tint = Couleurs.ambre, modifier = Modifier.size(16.dp))
                    Text(if (cadre != null) "QUESTION DU LIVRET ${indice + 1} / ${questions.size}" else "POUR T'AIDER", color = Couleurs.ambreFonce, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (cadre != null) Text("${cochees.size} traitée${if (cochees.size > 1) "s" else ""}", color = Couleurs.vert, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Text(question, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp)
                if (cadre != null) Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { vm.basculerQuestion(cadre.id, indice) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(indice in cochees, { vm.basculerQuestion(cadre.id, indice) })
                    Text("J'y ai répondu", fontSize = 13.sp)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Referentiel.planConseille.forEach { Etiquette(it) }
                }
                if (questions.size > 1) TextButton(onClick = { vm.autreQuestion() }, contentPadding = PaddingValues(0.dp)) { Text("Question suivante") }
            }

            Text("Écris dans ton livret Word. À la fin, l'appli le relit et compte tes caractères.",
                style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { vm.pause() }, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(999.dp)) {
                    Text(if (s.pauseDepuis != null) "Reprendre" else "Pause", fontWeight = FontWeight.Bold)
                }
                Button(onClick = { fin = true }, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(999.dp)) {
                    Text("J'ai fini", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (fin) {
        var ressenti by remember { mutableStateOf<String?>(null) }
        val minutes = ((if (totalMs != null) minOf(ecoule, totalMs) else ecoule) / 60_000L).toInt()
        AlertDialog(
            onDismissRequest = {},
            confirmButton = { Button(onClick = { vm.terminerSeance(ressenti); fin = false }) { Text("Enregistrer") } },
            dismissButton = { if (!termine) TextButton(onClick = { fin = false }) { Text("Continuer") } },
            title = { Text(if (minutes >= 1) "Bravo, ${formatMinutes(minutes)} d'écriture !" else "Séance très courte") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Comment ça s'est passé ?")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Difficile", "Ok", "Fluide").forEach { r ->
                            FilterChip(selected = ressenti == r, onClick = { ressenti = r }, label = { Text(r) })
                        }
                    }
                    Text("Pense à enregistrer ton Word : l'appli va le relire.", style = MaterialTheme.typography.labelSmall)
                }
            },
        )
    }
    if (quitter) AlertDialog(
        onDismissRequest = { quitter = false },
        confirmButton = { TextButton(onClick = { quitter = false; fin = true }) { Text("Terminer et enregistrer") } },
        dismissButton = { TextButton(onClick = { quitter = false; vm.annulerSeance() }) { Text("Abandonner") } },
        title = { Text("Arrêter la séance ?") },
        text = { Text("Tu peux enregistrer le temps déjà passé, ou abandonner cette séance.") },
    )
    if (choix) DialogueCadre(etat, onChoisir = { vm.changerCadre(it); choix = false }, onFermer = { choix = false })
}
