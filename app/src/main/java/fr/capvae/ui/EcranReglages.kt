package fr.capvae.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Description
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import fr.capvae.logic.Jeu
import fr.capvae.ui.pilou.Humeur
import fr.capvae.ui.pilou.PilouParle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.capvae.AppViewModel
import fr.capvae.BuildConfig
import fr.capvae.data.Etat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChampDate(libelle: String, valeur: String?, onChange: (String?) -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { ouvert = true }, modifier = Modifier.fillMaxWidth()) {
        Text(valeur?.let { "$libelle : " + it.split("-").reversed().joinToString("/") } ?: "$libelle : à fixer")
    }
    if (ouvert) {
        val etatDate = rememberDatePickerState(
            initialSelectedDateMillis = valeur?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() },
        )
        DatePickerDialog(
            onDismissRequest = { ouvert = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(etatDate.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() })
                    ouvert = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { onChange(null); ouvert = false }) { Text("Effacer") } },
        ) { DatePicker(etatDate) }
    }
}

/** Liens utiles affichés dans les réglages. */
private val LIENS = listOf(
    Triple("Le livret 2 officiel", "Le dossier de validation et sa notice, sur le site de l'ASP", "https://vae.asp-public.fr/"),
    Triple("DRIEETS Île-de-France", "Écrire pour les dates de session et les questions sur ta VAE", "mailto:drieets-idf.de-vae-pph@drieets.gouv.fr"),
    Triple("Accompagnement CFPPH (AP-HP)", "Préparation à la rédaction du livret 2", "https://cfdc.aphp.fr/cfpph/"),
)

@Composable
private fun SectionReglages(titre: String, contenu: @Composable ColumnScope.() -> Unit) {
    Text(titre.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.roseFonce, modifier = Modifier.padding(top = 6.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Color.White).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = contenu,
    )
}

@Composable
private fun LigneReglage(titre: String, sous: String? = null, droite: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(titre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (sous != null) Text(sous, fontSize = 12.sp, color = Couleurs.texte2)
        }
        droite()
    }
}

@Composable
private fun PlusMoins(valeur: String, onMoins: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = onMoins, modifier = Modifier.size(34.dp)) { Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        Text(valeur, Modifier.widthIn(min = 44.dp), fontWeight = FontWeight.ExtraBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = onPlus, modifier = Modifier.size(34.dp)) { Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}

private val JOURS = listOf("L", "M", "M", "J", "V", "S", "D")
private val NOMS_JOURS = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")

@Composable
fun EcranReglages(vm: AppViewModel, etat: Etat, snackbar: SnackbarHostState, onRetour: () -> Unit) {
    var prenom by remember { mutableStateOf(etat.prenom) }
    val retour = { vm.reglages { it.copy(prenom = prenom.trim()) }; onRetour() }
    BackHandler(onBack = retour)
    val contexte = androidx.compose.ui.platform.LocalContext.current
    var confirmerRestauration by remember { mutableStateOf<android.net.Uri?>(null) }
    var confirmerEffacement by remember { mutableStateOf(false) }
    val sauvegarde = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) vm.sauvegarder(uri) }
    val restauration = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> confirmerRestauration = uri }
    val livret = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.choisirDocument(uri, persistant = true) }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = Couleurs.fond) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = retour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
                Text("Réglages", style = MaterialTheme.typography.titleLarge)
            }

            SectionReglages("Moi") {
                OutlinedTextField(prenom, { prenom = it }, Modifier.fillMaxWidth(), label = { Text("Prénom") }, singleLine = true)
                ChampDate("Date de dépôt visée", etat.dateDepot) { d -> vm.reglages { it.copy(dateDepot = d) } }
                Text("Elle figure normalement dans ta notification de recevabilité. L'appli s'en sert pour te proposer un rythme.", fontSize = 12.sp, color = Couleurs.texte2)
            }

            SectionReglages("Mon écriture") {
                Text("Durée habituelle d'une séance", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DUREES.forEach { d -> PastilleChoix(if (d > 0) "$d" else "Libre", etat.dureeHabituelle == d, Modifier.weight(1f)) { vm.reglages { it.copy(dureeHabituelle = d) } } }
                }
                HorizontalDivider(color = Couleurs.trait)
                val conseillees = Jeu.seancesConseillees(etat, Jeu.lundi(vm.aujourdHui()))
                val seances = etat.seancesParSemaine ?: conseillees
                LigneReglage("Séances par semaine", if (etat.seancesParSemaine == null) "Proposé selon ton rythme, change-le si tu préfères" else "Proposé chaque lundi dans tes objectifs") {
                    PlusMoins("$seances",
                        onMoins = { vm.reglages { it.copy(seancesParSemaine = (seances - 1).coerceAtLeast(1)) } },
                        onPlus = { vm.reglages { it.copy(seancesParSemaine = (seances + 1).coerceAtMost(7)) } })
                }
                HorizontalDivider(color = Couleurs.trait)
                Text("Mon jour d'écriture", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    JOURS.forEachIndexed { i, j -> PastilleChoix(j, etat.jourEcriture == i + 1, Modifier.weight(1f)) { vm.reglages { it.copy(jourEcriture = i + 1) } } }
                }
                val veille = NOMS_JOURS[(etat.jourEcriture + 5) % 7]
                LigneReglage("Heure de la relance", "Pilou te relance le $veille à ${etat.rappelHeure} h si ta semaine n'est pas validée") {
                    PlusMoins("${etat.rappelHeure} h",
                        onMoins = { vm.reglages { it.copy(rappelHeure = (it.rappelHeure - 1).coerceAtLeast(7)) } },
                        onPlus = { vm.reglages { it.copy(rappelHeure = (it.rappelHeure + 1).coerceAtMost(22)) } })
                }
            }

            SectionReglages("Mon livret Word") {
                LigneReglage(etat.docNom ?: "Aucun fichier choisi", etat.lectures.lastOrNull()?.let { "Relu le ${java.time.Instant.ofEpochMilli(it.date).atZone(Jeu.zone).toLocalDate().let { d -> "%02d/%02d".format(d.dayOfMonth, d.monthValue) }} · ${it.reperes} cadres repérés" }) {
                    TextButton(onClick = { livret.launch(arrayOf(MIME_DOCX)) }) { Text(if (etat.docNom == null) "Choisir" else "Changer") }
                }
            }

            SectionReglages("Pilou et rappels") {
                LigneReglage("Petites vibrations quand Pilou parle") { Switch(etat.vibrations, { v -> vm.reglages { it.copy(vibrations = v) } }) }
                LigneReglage("Rappels de la semaine", "Lundi, la veille de ton jour d'écriture, dimanche si la semaine n'est pas validée") {
                    Switch(etat.rappelsActifs, { v -> vm.reglages { it.copy(rappelsActifs = v) } })
                }
                LigneReglage("Nouvelles versions", "Une notification quand une mise à jour sort") {
                    Switch(etat.notifVersions, { v -> vm.reglages { it.copy(notifVersions = v) } })
                }
            }

            SectionReglages("Mes données") {
                LigneReglage("Sauvegarder", "Un fichier à ranger où tu veux : Drive, OneDrive, mail…") {
                    OutlinedButton(onClick = { sauvegarde.launch(vm.nomSauvegarde()) }, shape = RoundedCornerShape(999.dp)) { Text("Sauvegarder") }
                }
                LigneReglage("Restaurer", "Reprendre une sauvegarde, par exemple sur un nouveau téléphone") {
                    OutlinedButton(onClick = { restauration.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }, shape = RoundedCornerShape(999.dp)) { Text("Restaurer") }
                }
                HorizontalDivider(color = Couleurs.trait)
                TextButton(onClick = { confirmerEffacement = true }, contentPadding = PaddingValues(0.dp)) {
                    Text("Tout effacer", color = Couleurs.rouge, fontWeight = FontWeight.Bold)
                }
            }

            SectionReglages("Liens utiles") {
                LIENS.forEachIndexed { i, (titre, sous, url) ->
                    if (i > 0) HorizontalDivider(color = Couleurs.trait)
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            runCatching { contexte.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(titre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Couleurs.rose)
                            Text(sous, fontSize = 12.sp, color = Couleurs.texte2)
                        }
                        Text("↗", color = Couleurs.texte2, fontSize = 16.sp)
                    }
                }
            }

            SectionReglages("Application") {
                LigneReglage("Cap VAE ${BuildConfig.VERSION_NAME}", "Toutes tes données restent sur ce téléphone. Les mises à jour viennent de GitHub.") {
                    OutlinedButton(onClick = { vm.verifierMaj(silencieux = false) }, shape = RoundedCornerShape(999.dp)) { Text("Vérifier") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    confirmerRestauration?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmerRestauration = null },
            confirmButton = { TextButton(onClick = { vm.restaurer(uri); confirmerRestauration = null }) { Text("Restaurer") } },
            dismissButton = { TextButton(onClick = { confirmerRestauration = null }) { Text("Annuler") } },
            title = { Text("Restaurer cette sauvegarde ?") },
            text = { Text("Ce qui est dans l'appli sera remplacé par le contenu de la sauvegarde.") },
        )
    }
    if (confirmerEffacement) AlertDialog(
        onDismissRequest = { confirmerEffacement = false },
        confirmButton = { TextButton(onClick = { confirmerEffacement = false; vm.toutEffacer(); onRetour() }) { Text("Tout effacer", color = Couleurs.rouge) } },
        dismissButton = { TextButton(onClick = { confirmerEffacement = false }) { Text("Annuler") } },
        title = { Text("Tout effacer ?") },
        text = { Text("Séances, idées, gélules, achats et réglages : tout repart de zéro. Pense à sauvegarder avant si tu veux garder une copie.") },
    )
}

/** Premier lancement en 3 étapes : Pilou se présente, on repère ce qui est déjà écrit, puis c'est parti. */
@Composable
fun EcranAccueil(vm: AppViewModel, etat: Etat) {
    var etape by rememberSaveable { mutableIntStateOf(1) }
    var prenom by rememberSaveable { mutableStateOf(etat.prenom) }
    var date by rememberSaveable { mutableStateOf(etat.dateDepot) }
    var aLaMain by rememberSaveable { mutableStateOf(false) }
    val choisir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.choisirDocument(uri, persistant = true)
    }
    val pilou = etat.apparence()
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Couleurs.roseFond, Couleurs.fond))).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Étape $etape sur 3", fontSize = 12.sp, color = Couleurs.texte2, fontWeight = FontWeight.Bold)
        when (etape) {
            1 -> {
                PilouParle(pilou, "Salut, moi c'est Pilou ! Je vais t'aider à écrire ton livret 2, un petit pas chaque semaine.", taille = 110.dp, humeur = Humeur.Clin)
                Text("Bienvenue dans Cap VAE", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(prenom, { prenom = it }, Modifier.fillMaxWidth(), label = { Text("Ton prénom") }, singleLine = true)
                ChampDate("Date de dépôt visée", date) { date = it }
                Text("Pas encore de date ? Laisse vide, tu pourras l'ajouter dans les réglages.", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { vm.reglages { it.copy(prenom = prenom.trim(), dateDepot = date) }; etape = 2 },
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(999.dp),
                ) { Text("Continuer", fontWeight = FontWeight.Bold) }
            }
            2 -> {
                Text("Où en es-tu déjà ?", style = MaterialTheme.typography.headlineMedium)
                Text("Tu ne pars pas de zéro. Choisis ton livret Word : l'appli repère ce qui est déjà écrit.", color = Couleurs.texte2)
                Carte(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Description, null, tint = Couleurs.vert)
                        Column(Modifier.weight(1f)) {
                            Text(etat.docNom ?: "Aucun livret choisi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            etat.lectures.lastOrNull()?.let { Text("${it.reperes} cadres repérés", style = MaterialTheme.typography.labelSmall) }
                        }
                        TextButton(onClick = { choisir.launch(arrayOf(MIME_DOCX)) }) { Text(if (etat.docNom == null) "Choisir" else "Changer") }
                    }
                }
                val rediges = Jeu.cadresRediges(etat)
                val commences = Jeu.cadresRestants(etat).filter { Jeu.etatCadre(etat, it.id).caracteres > 0 }
                if (etat.docNom != null || rediges.isNotEmpty()) Carte(Modifier.fillMaxWidth()) {
                    Text("Déjà fait : ${pluriel(rediges.size, "exemple")} rédigé${if (rediges.size > 1) "s" else ""}, ${commences.size} commencé${if (commences.size > 1) "s" else ""}",
                        fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    (rediges + commences).take(8).forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(c.libelle, Modifier.weight(1f), fontSize = 13.sp)
                            PuceCadre(etat, c)
                        }
                    }
                }
                TextButton(onClick = { aLaMain = !aLaMain }, contentPadding = PaddingValues(0.dp)) {
                    Text(if (aLaMain) "Masquer la liste" else "Pas de fichier sous la main ? Coche à la main ce qui est déjà rédigé")
                }
                if (aLaMain) Carte(Modifier.fillMaxWidth()) {
                    fr.capvae.model.Referentiel.cadres.forEach { c ->
                        val e = Jeu.etatCadre(etat, c.id)
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.basculerRedige(c.id) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(Jeu.estRedige(e), { vm.basculerRedige(c.id) })
                            Text(c.libelle, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { etape = 1 }, Modifier.height(52.dp), shape = RoundedCornerShape(999.dp)) { Text("Retour") }
                    Button(onClick = { etape = 3 }, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(999.dp)) {
                        Text(if (etat.docNom == null && Jeu.cadresRediges(etat).isEmpty()) "Je pars de zéro" else "Continuer", fontWeight = FontWeight.Bold)
                    }
                }
            }
            else -> {
                val restants = Jeu.cadresRestants(etat).size
                val semaines = Jeu.semainesRestantes(etat, vm.aujourdHui())
                PilouParle(pilou, if (prenom.isBlank()) "On y va ensemble ?" else "On y va ensemble, ${prenom.trim()} ?", taille = 110.dp)
                Text("Ton point de départ", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Ce qui est déjà écrit compte dans ta progression et débloque les badges du livret. Les objectifs de la semaine, l'XP et les gélules partent d'aujourd'hui, sur ce qui reste à écrire : " +
                        pluriel(restants, "exemple") + (if (semaines != null && semaines > 0) " en ${semaines} semaines." else "."),
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Couleurs.vertFond).padding(12.dp),
                    color = Couleurs.vert, fontSize = 14.sp, lineHeight = 20.sp,
                )
                Text("Chaque séance rapporte des gélules pour habiller Pilou dans la boutique, et chaque compétence terminée débloque une scène de Pilou au travail.",
                    style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { etape = 2 }, Modifier.height(52.dp), shape = RoundedCornerShape(999.dp)) { Text("Retour") }
                    Button(onClick = { vm.terminerAccueil(prenom, date) }, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(999.dp)) {
                        Text("C'est parti !", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
