package fr.capvae.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.capvae.AppViewModel
import fr.capvae.data.Etat
import fr.capvae.data.Objectif
import fr.capvae.data.TypeObjectif
import fr.capvae.logic.Jeu
import fr.capvae.model.Referentiel
import java.time.format.DateTimeFormatter
import java.time.LocalTime
import java.util.Locale

@Composable
fun EcranSemaine(vm: AppViewModel, etat: Etat, onReglages: () -> Unit, onBoutique: () -> Unit = {}) {
    val aujourdHui = vm.aujourdHui()
    val semaine = Jeu.semaineCourante(etat, aujourdHui)
    val nouvelleVersion by vm.nouvelleVersion.collectAsStateWithLifecycle()
    val telechargement by vm.telechargement.collectAsStateWithLifecycle()
    var modifier by remember { mutableStateOf(false) }
    var noteOuverte by remember { mutableStateOf(false) }
    var feuilleSeance by remember { mutableStateOf(false) }

    val lundi = Jeu.lundi(aujourdHui)
    val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
    val salut = if (LocalTime.now().hour in 5..17) "Bonjour" else "Bonsoir"
    val serie = Jeu.serie(etat, aujourdHui)
    val obligatoires = semaine?.objectifs?.filter { !it.bonus }.orEmpty()
    val faits = if (semaine == null) 0 else obligatoires.count { Jeu.progression(etat, semaine, it).fait }
    val validee = semaine != null && (Jeu.estValidee(etat, semaine) || semaine.joker)
    val joursRestants = 7 - aujourdHui.dayOfWeek.value
    val xp = Jeu.xp(etat)
    val niveau = Jeu.niveau(xp)

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AnneauLivret(Jeu.progressionLivret(etat), taille = 54.dp, epaisseur = 6.dp)
            Column(Modifier.weight(1f)) {
                Text("Semaine du ${lundi.format(fmt)} au ${lundi.plusDays(6).format(fmt)}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Text(
                    if (etat.prenom.isBlank()) salut else "$salut ${etat.prenom}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp), maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    "Livret à ${(Jeu.progressionLivret(etat) * 100).toInt()} % · ${pluriel(Jeu.cadresRediges(etat).size, "exemple")} sur ${Jeu.cadresApplicables(etat).size}",
                    fontSize = 12.sp, color = Couleurs.roseFonce, fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onReglages) { Icon(Icons.Outlined.Settings, "Réglages", tint = Couleurs.texte2) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pastille(pluriel(serie, "semaine"), Couleurs.ambreFond, Color(0xFFB4432F), Icons.Outlined.LocalFireDepartment)
            SoldeGelules(fr.capvae.logic.Boutique.solde(etat), onClick = onBoutique)
        }

        if (nouvelleVersion != null) {
            Carte(fond = Couleurs.vertFond) {
                Text("Nouvelle version ${nouvelleVersion!!.nom} disponible", fontWeight = FontWeight.Bold, color = Couleurs.vert)
                val t = telechargement
                if (t != null) {
                    Text("Téléchargement…", style = MaterialTheme.typography.labelSmall)
                    Barre(t)
                } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.installerMaj() }) { Text("Mettre à jour") }
                    val contexte = androidx.compose.ui.platform.LocalContext.current
                    TextButton(onClick = {
                        contexte.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(fr.capvae.update.MiseAJour.pageVersions)))
                    }) { Text("Télécharger à la main") }
                }
                val echec by vm.majEnEchec.collectAsStateWithLifecycle()
                if (echec) Text("L'installation n'a pas abouti : le bouton « Télécharger à la main » ouvre la page de la version.", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Pilou au centre : il parle (bulle tapée, phrases au hasard) au-dessus de la scène de son poste.
        val scene = Jeu.sceneDuMoment(etat, aujourdHui)
        val phrases = remember(etat.seances.size, etat.cadres, aujourdHui) { fr.capvae.logic.Paroles.repertoire(etat, aujourdHui) }
        var iPhrase by remember(phrases) { mutableIntStateOf(0) }
        if (fr.capvae.ui.pilou.LocalAnimations.current) LaunchedEffect(iPhrase, phrases) {
            kotlinx.coroutines.delay(12_000)
            iPhrase = (iPhrase + 1) % phrases.size
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            fr.capvae.ui.pilou.BulleTapee(
                phrases[iPhrase % phrases.size], Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp), taille = 15.sp, vibrer = etat.vibrations,
            )
            fr.capvae.ui.pilou.ScenePilouVivante(
                scene, etat.apparence(), Modifier.fillMaxWidth(0.84f).align(Alignment.CenterHorizontally).padding(top = 6.dp),
                fond = if (scene == "nuit") Color(0xFF312E81) else Couleurs.roseFond,
                onToucher = { iPhrase = (iPhrase + 1) % phrases.size },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TitreSection("Mes objectifs · $faits sur ${obligatoires.size}")
                Text(
                    when {
                        semaine?.joker == true -> "Joker utilisé : ta série est protégée"
                        validee -> "Semaine validée ! Série de ${pluriel(serie, "semaine")}"
                        else -> "${pluriel(joursRestants + 1, "jour")} restant${if (joursRestants > 0) "s" else ""}"
                    },
                    fontSize = 12.sp, color = if (validee) Couleurs.violet else Couleurs.texte2, fontWeight = FontWeight.SemiBold,
                )
            }
            TextButton(onClick = { modifier = true }) { Text("Modifier") }
        }

        semaine?.objectifs?.forEach { o -> LigneObjectif(etat, semaine, o, onBasculer = { vm.basculerObjectif(o.id) }) }

        if (!validee && Jeu.jokersDisponibles(etat) > 0 && aujourdHui.dayOfWeek.value >= 5) {
            OutlinedButton(onClick = { vm.utiliserJoker() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Shield, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Semaine difficile ? Utiliser un joker (${Jeu.jokersDisponibles(etat)})")
            }
        }

    }
    BarreEcrire(
        etat.dureeHabituelle,
        Modifier.align(Alignment.BottomCenter),
        onEcrire = { feuilleSeance = true },
        onIdee = { noteOuverte = true },
    )
    }

    if (modifier && semaine != null) DialogueObjectifs(vm, etat, semaine.objectifs, onFermer = { modifier = false })
    if (feuilleSeance) FeuilleSeance(vm, etat, onFermer = { feuilleSeance = false })
    if (noteOuverte) DialogueNote(onFermer = { noteOuverte = false }, onValider = { t, c -> vm.ajouterNote(t, c); noteOuverte = false })
}

@Composable
fun LigneObjectif(etat: Etat, semaine: fr.capvae.data.Semaine, o: Objectif, onBasculer: () -> Unit) {
    val p = Jeu.progression(etat, semaine, o)
    val manuel = o.type == TypeObjectif.RELIRE || o.type == TypeObjectif.LIBRE || o.type == TypeObjectif.REDIGER
    val enCours = !p.fait && o.type == TypeObjectif.REDIGER
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (p.fait) Couleurs.lavande else Color.White)
            .then(if (enCours) Modifier.border(BorderStroke(2.dp, Couleurs.vertClair), RoundedCornerShape(14.dp)) else Modifier)
            .clickable(enabled = manuel) { onBasculer() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            p.fait -> Icon(Icons.Filled.CheckCircle, "Fait", tint = Couleurs.violet, modifier = Modifier.size(26.dp))
            o.bonus -> Icon(Icons.Outlined.StarOutline, null, tint = Couleurs.ambre, modifier = Modifier.size(26.dp))
            else -> Icon(Icons.Outlined.Circle, null, tint = Couleurs.vert, modifier = Modifier.size(26.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                Jeu.libelle(o),
                fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                color = if (p.fait) Couleurs.texte2 else Couleurs.texte,
                textDecoration = if (p.fait) TextDecoration.LineThrough else null,
            )
            val sous = buildString {
                when (o.type) {
                    TypeObjectif.SEANCES, TypeObjectif.NOTES, TypeObjectif.CARACTERES -> append(p.detail)
                    TypeObjectif.REDIGER -> append(if (p.fait) "rédigé" else "${p.detail} caractères")
                    else -> append(if (p.fait) "fait" else if (o.bonus) "facultatif" else "touche quand c'est fait")
                }
                append(" · +${Jeu.xpObjectif(o)} XP · +${if (o.bonus) 30 else 20} gélules")
            }
            Text(sous, fontSize = 12.sp, color = if (o.bonus && !p.fait) Couleurs.ambreFonce else Couleurs.texte2)
            if (enCours) {
                Spacer(Modifier.height(6.dp))
                Barre(p.actuel.toFloat() / fr.capvae.model.SEUIL_REDIGE)
            }
        }
    }
}

@Composable
fun DialogueObjectifs(vm: AppViewModel, etat: Etat, objectifs: List<Objectif>, onFermer: () -> Unit) {
    val restants = Jeu.cadresRestants(etat)
    AlertDialog(
        onDismissRequest = onFermer,
        confirmButton = { TextButton(onClick = onFermer) { Text("Fermer") } },
        dismissButton = { TextButton(onClick = { vm.reproposerObjectifs() }) { Text("Reproposer") } },
        title = { Text("Objectifs de la semaine") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Rythme conseillé : ${pluriel(Jeu.rythmeConseille(etat, vm.aujourdHui()), "exemple")} par semaine.", style = MaterialTheme.typography.labelSmall)
                objectifs.forEach { o ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Jeu.libelle(o), Modifier.weight(1f), fontSize = 14.sp)
                        IconButton(onClick = { vm.supprimerObjectif(o.id) }) { Icon(Icons.Outlined.Close, "Retirer") }
                    }
                }
                HorizontalDivider()
                Text("Ajouter", fontWeight = FontWeight.Bold)
                val seances = objectifs.firstOrNull { it.type == TypeObjectif.SEANCES }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Séances : ${seances?.cible ?: 0}", Modifier.weight(1f))
                    IconButton(onClick = {
                        val n = ((seances?.cible ?: 0) - 1).coerceAtLeast(0)
                        vm.supprimerObjectif("seances"); if (n > 0) vm.ajouterObjectif(Objectif("seances", TypeObjectif.SEANCES, n))
                    }) { Icon(Icons.Outlined.Remove, "Moins") }
                    IconButton(onClick = {
                        val n = ((seances?.cible ?: 0) + 1).coerceAtMost(7)
                        vm.supprimerObjectif("seances"); vm.ajouterObjectif(Objectif("seances", TypeObjectif.SEANCES, n))
                    }) { Icon(Icons.Outlined.Add, "Plus") }
                }
                restants.filter { c -> objectifs.none { it.cadreId == c.id } }.take(4).forEach { c ->
                    TextButton(onClick = { vm.ajouterObjectif(Objectif("rediger-${c.id}", TypeObjectif.REDIGER, cadreId = c.id)) }) {
                        Text("+ Rédiger ${c.libelle}")
                    }
                }
                if (objectifs.none { it.type == TypeObjectif.CARACTERES }) {
                    TextButton(onClick = { vm.ajouterObjectif(Objectif("caracteres", TypeObjectif.CARACTERES, 1500)) }) { Text("+ Écrire 1500 caractères") }
                }
                if (objectifs.none { it.type == TypeObjectif.NOTES }) {
                    TextButton(onClick = { vm.ajouterObjectif(Objectif("notes", TypeObjectif.NOTES, 2)) }) { Text("+ Noter 2 idées") }
                }
            }
        },
    )
}

@Composable
fun DialogueNote(onFermer: () -> Unit, onValider: (String, String?) -> Unit) {
    var texte by remember { mutableStateOf("") }
    var competence by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onFermer,
        confirmButton = { TextButton(onClick = { onValider(texte, competence) }, enabled = texte.isNotBlank()) { Text("Noter") } },
        dismissButton = { TextButton(onClick = onFermer) { Text("Annuler") } },
        title = { Text("Noter une idée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Une situation vécue au travail qui pourrait servir d'exemple. Quelques mots suffisent, sans nom de patient ni de collègue.", style = MaterialTheme.typography.labelSmall)
                OutlinedTextField(texte, { texte = it }, Modifier.fillMaxWidth(), minLines = 3, placeholder = { Text("Ex. : erreur de dosage repérée sur une prescription d'anticoagulant") })
                Text("Compétence (facultatif)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Referentiel.competences.forEach { c ->
                        FilterChip(selected = competence == c.code, onClick = { competence = if (competence == c.code) null else c.code }, label = { Text(c.code) })
                    }
                }
            }
        },
    )
}

/** Bouton fixe en bas de l'accueil : « Écrire » et la durée, qui ouvrent la feuille de séance ; l'ampoule note une idée. */
@Composable
fun BarreEcrire(duree: Int, modifier: Modifier = Modifier, onEcrire: () -> Unit, onIdee: () -> Unit) {
    Row(
        modifier.fillMaxWidth()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Couleurs.fond.copy(alpha = 0f), Couleurs.fond, Couleurs.fond)))
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(onClick = onIdee, shape = RoundedCornerShape(999.dp), color = Color.White, border = BorderStroke(1.5.dp, Couleurs.vertClair), shadowElevation = 2.dp, modifier = Modifier.size(52.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Lightbulb, "Noter une idée", tint = Couleurs.rose) }
        }
        Surface(onClick = onEcrire, shape = RoundedCornerShape(999.dp), color = Couleurs.rose, contentColor = Color.White, shadowElevation = 6.dp, modifier = Modifier.weight(1f).height(54.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Écrire", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Box(Modifier.width(1.dp).height(28.dp).background(Color.White.copy(alpha = 0.4f)))
                Row(Modifier.padding(start = 14.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (duree > 0) "$duree min" else "Libre", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Icon(Icons.Outlined.ExpandMore, "Choisir le temps", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
