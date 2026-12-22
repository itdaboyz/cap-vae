package fr.capvae.ui

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.activity.compose.BackHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.capvae.AppViewModel
import fr.capvae.data.Etat
import fr.capvae.logic.Jeu
import fr.capvae.model.Cadre
import fr.capvae.model.Competence
import fr.capvae.model.MAX_CARACTERES
import fr.capvae.model.Referentiel
import fr.capvae.model.Etape
import fr.capvae.model.Etapes
import fr.capvae.model.Tache

const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

/** Étiquette d'état d'un cadre : rédigé, en cours (caractères) ou à écrire. */
@Composable
fun PuceCadre(etat: Etat, cadre: Cadre) {
    val e = Jeu.etatCadre(etat, cadre.id)
    when {
        e.caracteres > MAX_CARACTERES -> EtatPuce("${e.caracteres} / $MAX_CARACTERES", Couleurs.rougeFond, Couleurs.rouge)
        Jeu.estRedige(e) -> EtatPuce("Rédigé", Couleurs.violetFond, Couleurs.violet)
        e.caracteres > 0 -> EtatPuce("${e.caracteres} / $MAX_CARACTERES", Couleurs.roseFond, Couleurs.roseFonce)
        else -> EtatPuce("À écrire", Color(0xFFF3E3EC), Couleurs.texte2)
    }
}

@Composable
fun EcranParcours(vm: AppViewModel, etat: Etat) {
    val aujourdHui = vm.aujourdHui()
    val choisir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.choisirDocument(uri, persistant = true)
    }
    var ouverts by rememberSaveable { mutableStateOf(setOf<Int>()) }
    var fiche by rememberSaveable { mutableStateOf<String?>(null) }
    var etape by rememberSaveable { mutableStateOf<Int?>(null) }
    etape?.let { n -> EcranEtape(vm, etat, Etapes.liste.first { it.numero == n }, onRetour = { etape = null }); return }
    val applicables = Jeu.cadresApplicables(etat).size
    val rediges = Jeu.cadresRediges(etat)
    val avant = rediges.count { it.id in etat.depart }
    val semainesRestantes = Jeu.semainesRestantes(etat, aujourdHui)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Mon livret", style = MaterialTheme.typography.headlineMedium)
        // Progression globale, bien en vue : grand anneau autour du livret.
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Couleurs.rose, Couleurs.violet)))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnneauLivret(Jeu.progressionLivret(etat), taille = 96.dp, epaisseur = 9.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${(Jeu.progressionLivret(etat) * 100).toInt()} %", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("${rediges.size} sur $applicables rédigés" + if (avant > 0) ", dont $avant avant l'appli" else "",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    when {
                        semainesRestantes == null -> "Date de dépôt à fixer dans les réglages"
                        semainesRestantes <= 0 -> "Dépôt visé cette semaine"
                        else -> "Dépôt visé dans $semainesRestantes sem. · ${pluriel(Jeu.rythmeConseille(etat, aujourdHui), "exemple")} par semaine"
                    },
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        // Le livret Word
        Carte(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Description, null, tint = Couleurs.vert)
                Column(Modifier.weight(1f)) {
                    Text(etat.docNom ?: "Aucun livret choisi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    val derniere = etat.lectures.lastOrNull()
                    Text(
                        if (derniere == null) "Choisis ton livret 2 (modèle Word officiel)"
                        else "relu ${DateUtils.getRelativeTimeSpanString(derniere.date)} · ${derniere.reperes} cadres repérés",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (etat.docNom != null) TextButton(onClick = { vm.relireDocument() }) { Text("Relire") }
            }
            TextButton(onClick = { choisir.launch(arrayOf(MIME_DOCX)) }, contentPadding = PaddingValues(0.dp)) {
                Text(if (etat.docNom == null) "Choisir le fichier" else "Choisir un autre fichier")
            }
            if (etat.docNom != null && etat.docUri == null) Text(
                "Fichier reçu par « Partager » : renvoie-le après tes modifications, ou choisis-le ici dans OneDrive ou Drive pour qu'il soit relu tout seul.",
                style = MaterialTheme.typography.labelSmall,
            )
        }

        Jeu.tropLong(etat).takeIf { it.isNotEmpty() }?.let { l ->
            Carte(Modifier.fillMaxWidth(), fond = Couleurs.rougeFond) {
                Text("Trop long (plus de $MAX_CARACTERES caractères)", fontWeight = FontWeight.Bold, color = Couleurs.rouge, fontSize = 14.sp)
                Text(l.joinToString { "${it.libelle} (${Jeu.etatCadre(etat, it.id).caracteres})" }, fontSize = 13.sp, color = Couleurs.rouge)
            }
        }

        // Le projet
        Carte(Modifier.fillMaxWidth()) {
            LigneExemple(etat, Referentiel.projet, sous = "Synthèse de ton projet et de tes motivations") { fiche = "projet" }
        }

        Referentiel.domaines.forEach { d ->
            val cadres = Referentiel.cadresDuDomaine(d.numero)
            val appl = cadres.filter { !Jeu.etatCadre(etat, it.id).nonConcerne }
            val faits = appl.count { Jeu.estRedige(Jeu.etatCadre(etat, it.id)) }
            val nonExercees = Referentiel.competences.filter { it.domaine == d.numero && Jeu.competenceNonExercee(etat, it.code) }
            val ouvert = d.numero in ouverts
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White),
            ) {
                // Seul l'en-tête ouvre ou ferme le domaine.
                Row(
                    Modifier.fillMaxWidth().clickable { ouverts = if (ouvert) ouverts - d.numero else ouverts + d.numero }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Domaine ${d.numero} · ${d.court}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Text(
                            buildString {
                                append(if (appl.isEmpty()) "Rien à écrire" else if (faits == 0) "Pas commencé" else "$faits rédigé${if (faits > 1) "s" else ""} sur ${appl.size}")
                                if (nonExercees.isNotEmpty()) append(" · ${nonExercees.joinToString { it.code }} non exercée${if (nonExercees.size > 1) "s" else ""}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                        )
                        if (!ouvert && appl.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Barre(faits.toFloat() / appl.size)
                        }
                    }
                    Icon(if (ouvert) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (ouvert) "Fermer" else "Ouvrir", tint = Couleurs.texte2)
                }
                if (ouvert) {
                    Referentiel.competences.filter { it.domaine == d.numero }.forEach { c ->
                        HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = Color(0xFFF3E3EC))
                        BlocCompetence(vm, etat, c, onFiche = { fiche = it })
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        val enCours = Jeu.etapeEnCours(etat)
        Row(verticalAlignment = Alignment.Bottom) {
            Box(Modifier.weight(1f)) { TitreSection("Après l'écriture") }
            Text(enCours?.let { "Étape ${it.numero} sur ${Etapes.liste.size}" } ?: "Tout est fait !", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.rose)
        }
        Carte(Modifier.fillMaxWidth()) {
            Etapes.liste.forEach { e -> LigneEtape(etat, e, e == enCours) { etape = e.numero } }
        }
    }

    fiche?.let { id -> Referentiel.cadre(id)?.let { FicheExemple(vm, etat, it, onFermer = { fiche = null }) } }
}

@Composable
private fun BlocCompetence(vm: AppViewModel, etat: Etat, c: Competence, onFiche: (String) -> Unit) {
    val nonExercee = Jeu.competenceNonExercee(etat, c.code)
    val cadres = Referentiel.cadresDe(c)
    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${c.code} · ${c.titre}", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (nonExercee) Color(0xFFA396A6) else Couleurs.texte)
            if (!nonExercee && Jeu.competenceTerminee(etat, c.code)) EtatPuce("Terminée", Couleurs.violetFond, Couleurs.violet)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(c.question, Modifier.weight(1f), fontSize = 11.sp, color = Couleurs.texte2, lineHeight = 14.sp)
            OuiNon(!nonExercee) { vm.repondreCompetence(c.code, it) }
        }
        if (nonExercee) {
            Text(
                "Tu coches « Non » dans le livret : rien à écrire ici, et ça ne compte pas dans ta progression.",
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Couleurs.fond).padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 11.sp, color = Color(0xFFA396A6),
            )
        } else cadres.forEach { cadre ->
            LigneExemple(etat, cadre, sous = cadre.demande?.sous) { onFiche(cadre.id) }
        }
    }
}

/** Choix Oui / Non façon livret, en deux segments. */
@Composable
fun OuiNon(oui: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(999.dp)).border(1.5.dp, Couleurs.vert, RoundedCornerShape(999.dp)),
    ) {
        listOf(true to "Oui", false to "Non").forEach { (v, l) ->
            Text(
                l,
                Modifier.background(if (oui == v) Couleurs.vert else Color.White).clickable { onChange(v) }.padding(horizontal = 14.dp, vertical = 5.dp),
                color = if (oui == v) Color.White else Couleurs.texte2, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun LigneExemple(etat: Etat, cadre: Cadre, sous: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Couleurs.fond).clickable { onClick() }.padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(cadre.nomCourt, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (sous != null) Text(sous, fontSize = 11.sp, color = Couleurs.texte2)
        }
        PuceCadre(etat, cadre)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Ouvrir", tint = Color(0xFFA396A6), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LigneEtape(etat: Etat, e: Etape, enCours: Boolean, onClick: () -> Unit) {
    val finie = Jeu.etapeFinie(etat, e)
    val faites = Jeu.tachesFaites(etat, e)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val couleur = when { finie -> Couleurs.violet; enCours -> Couleurs.rose; else -> Color(0xFFD9C7D3) }
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(if (finie) Couleurs.violet else Color.White)
                .border(3.dp, couleur, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (finie) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
            else Text("${e.numero}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = couleur)
        }
        Column(Modifier.weight(1f)) {
            Text(e.titre, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (finie || enCours) Couleurs.texte else Couleurs.texte2)
            Text(if (finie) "Terminée" else "${e.resume} · $faites / ${e.taches.size}", style = MaterialTheme.typography.labelSmall)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Ouvrir", tint = Color(0xFFA396A6), modifier = Modifier.size(18.dp))
    }
}

/** Une étape après l'écriture : progression des 4 étapes, Pilou, et les tâches avec leurs dates et notes. */
@Composable
fun EcranEtape(vm: AppViewModel, etat: Etat, e: Etape, onRetour: () -> Unit) {
    BackHandler(onBack = onRetour)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
            Text(e.titre, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            AnneauLivret(Jeu.progressionLivret(etat), taille = 40.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Etapes.liste.forEach { x ->
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(9.dp)).background(
                    when { Jeu.etapeFinie(etat, x) -> Couleurs.violet; x == e -> Couleurs.rose; else -> Couleurs.trait },
                ))
            }
        }
        Row {
            Etapes.liste.forEach { x ->
                Text("${x.numero} · ${x.court}", Modifier.weight(1f), fontSize = 11.sp,
                    color = if (x == e) Couleurs.rose else Couleurs.texte2, fontWeight = if (x == e) FontWeight.ExtraBold else FontWeight.Normal)
            }
        }
        Box(Modifier.fillMaxWidth()) {
            fr.capvae.ui.pilou.Scene(e.scene, etat.apparence(), Modifier.fillMaxWidth(), fond = Couleurs.roseFond)
            fr.capvae.ui.pilou.BulleBD(e.parole, Modifier.align(Alignment.TopEnd).padding(10.dp).widthIn(max = 180.dp), queue = fr.capvae.ui.pilou.Queue.Aucune, taille = 13.sp)
        }
        Carte(Modifier.fillMaxWidth()) {
            e.taches.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(color = Couleurs.trait)
                LigneTache(vm, etat, t)
            }
        }
        Text("Chaque étape terminée rapporte 100 gélules.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun LigneTache(vm: AppViewModel, etat: Etat, t: Tache) {
    val fait = t.id in etat.taches
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Checkbox(fait, { vm.basculerTache(t.id) }, colors = CheckboxDefaults.colors(checkedColor = Couleurs.violet))
        Column(Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(t.titre, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (fait) Couleurs.violet else Couleurs.texte)
            Text(aideTache(etat, t), style = MaterialTheme.typography.labelSmall)
            t.note?.let { libelle ->
                var texte by remember(t.id) { mutableStateOf(etat.notesTaches[t.id].orEmpty()) }
                OutlinedTextField(texte, { texte = it; vm.noteTache(t.id, it) }, Modifier.fillMaxWidth(), label = { Text(libelle) }, singleLine = true)
            }
            t.date?.let { libelle -> ChampDate(libelle, etat.datesTaches[t.id]) { vm.dateTache(t.id, it) } }
        }
    }
}

/** Aide de la tâche, complétée par ce que l'appli sait déjà. */
private fun aideTache(etat: Etat, t: Tache): String = when (t.id) {
    "relire_exemples" -> Jeu.tropLong(etat).size.let { if (it > 0) "${t.aide} · ${pluriel(it, "exemple")} trop long${if (it > 1) "s" else ""}" else t.aide }
    "questions" -> {
        val cadres = Jeu.cadresRediges(etat).filter { it.competence != null }
        val complets = cadres.count { c -> Jeu.etatCadre(etat, c.id).questions.count { it < c.questions.size } >= c.questions.size }
        "${t.aide} · toutes cochées pour $complets exemple${if (complets > 1) "s" else ""} sur ${cadres.size}"
    }
    "entrainement" -> "${t.aide} · ${etat.jury.size} pour l'instant"
    else -> t.aide
}

/** La fiche d'un exemple : consigne et questions officielles, caractères, et actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FicheExemple(vm: AppViewModel, etat: Etat, cadre: Cadre, onFermer: () -> Unit, onEcrire: (() -> Unit)? = null) {
    val e = Jeu.etatCadre(etat, cadre.id)
    val questions = cadre.questions
    ModalBottomSheet(onDismissRequest = onFermer, containerColor = Color.White, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            cadre.competence?.let { c ->
                Text("Domaine ${c.domaine} · ${c.code} ${c.titre}", fontSize = 12.sp, color = Couleurs.texte2, fontWeight = FontWeight.SemiBold)
            }
            Text(cadre.nomCourt, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Consigne du livret : ${cadre.consigne}",
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Couleurs.ambreFond).padding(12.dp),
                fontSize = 12.sp, color = Color(0xFF8F3424), lineHeight = 17.sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Barre(Jeu.progressionCadre(etat, cadre.id), if (Jeu.estRedige(e)) Couleurs.vertMoyen else Couleurs.ambre, 8.dp, Modifier.weight(1f))
                Text("${e.caracteres} / $MAX_CARACTERES", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (e.caracteres > MAX_CARACTERES) Couleurs.rouge else Couleurs.ambreFonce)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(if (cadre.competence == null) "Pistes pour le projet" else "Questions du livret", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text("${e.questions.count { it < questions.size }} / ${questions.size} abordées", color = Couleurs.vert, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            questions.forEachIndexed { i, q ->
                val ok = i in e.questions
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { vm.basculerQuestion(cadre.id, i) }.padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Checkbox(ok, { vm.basculerQuestion(cadre.id, i) }, modifier = Modifier.size(22.dp))
                    Text(q, fontSize = 13.sp, lineHeight = 17.sp, color = if (ok) Couleurs.texte2 else Couleurs.texte)
                }
            }
            Text("Coche une question quand ton texte y répond.", style = MaterialTheme.typography.labelSmall)
            if (cadre.competence != null) {
                Text("Plan conseillé par le livret", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Referentiel.planConseille.forEach { Etiquette(it) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { vm.basculerRedige(cadre.id) }, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(999.dp)) {
                    Text(if (e.redigeManuel) "Plus rédigé" else if (Jeu.estRedige(e)) "Rédigé ✓" else "Marquer rédigé", fontWeight = FontWeight.Bold)
                }
                if (onEcrire != null) Button(onClick = onEcrire, Modifier.weight(1.3f).height(48.dp), shape = RoundedCornerShape(999.dp)) {
                    Text("Écrire maintenant", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
