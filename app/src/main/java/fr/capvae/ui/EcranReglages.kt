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

@Composable
fun EcranReglages(vm: AppViewModel, etat: Etat, snackbar: SnackbarHostState, onRetour: () -> Unit) {
    BackHandler(onBack = onRetour)
    var prenom by remember { mutableStateOf(etat.prenom) }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = Couleurs.fond) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.reglages { it.copy(prenom = prenom.trim()) }; onRetour() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour")
                }
                Text("Réglages", style = MaterialTheme.typography.titleLarge)
            }
            OutlinedTextField(prenom, { prenom = it }, Modifier.fillMaxWidth(), label = { Text("Prénom") }, singleLine = true)
            ChampDate("Date de dépôt visée", etat.dateDepot) { d -> vm.reglages { it.copy(dateDepot = d) } }
            Text("Elle figure normalement dans ton courrier de recevabilité. L'appli s'en sert pour te proposer un rythme.",
                style = MaterialTheme.typography.labelSmall)

            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Petites vibrations quand Pilou parle", Modifier.weight(1f))
                Switch(etat.vibrations, { v -> vm.reglages { it.copy(vibrations = v) } })
            }

            HorizontalDivider()
            Text("Rappels", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Rappels de la semaine", Modifier.weight(1f))
                Switch(etat.rappelsActifs, { v -> vm.reglages { it.copy(rappelsActifs = v) } })
            }
            Text("Lundi pour les objectifs, jeudi soir si tu as pris du retard, dimanche après-midi si ta semaine n'est pas validée.",
                style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Heure du rappel du jeudi : ${etat.rappelHeure} h", Modifier.weight(1f))
                IconButton(onClick = { vm.reglages { it.copy(rappelHeure = (it.rappelHeure - 1).coerceAtLeast(7)) } }) { Text("−", fontSize = 20.sp) }
                IconButton(onClick = { vm.reglages { it.copy(rappelHeure = (it.rappelHeure + 1).coerceAtMost(22)) } }) { Text("+", fontSize = 20.sp) }
            }

            HorizontalDivider()
            Text("Application", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Explore, null, tint = Couleurs.vert)
                Text("Cap VAE ${BuildConfig.VERSION_NAME}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { vm.verifierMaj(silencieux = false) }, shape = RoundedCornerShape(999.dp)) { Text("Vérifier") }
            }
            Text("Les mises à jour viennent des versions publiées sur GitHub. Toutes tes données restent sur ce téléphone.",
                style = MaterialTheme.typography.labelSmall)
        }
    }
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
