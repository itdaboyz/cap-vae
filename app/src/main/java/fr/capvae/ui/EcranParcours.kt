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

const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

/** Étiquette d'état d'un cadre : rédigé, en cours (caractères) ou à écrire. */
@Composable
fun PuceCadre(etat: Etat, cadre: Cadre) {
    val e = Jeu.etatCadre(etat, cadre.id)
    when {
        e.caracteres > MAX_CARACTERES -> EtatPuce("${e.caracteres} / $MAX_CARACTERES", Couleurs.rougeFond, Couleurs.rouge)
        Jeu.estRedige(e) -> EtatPuce("Rédigé", Color(0xFFD1FAE5), Couleurs.vert)
        e.caracteres > 0 -> EtatPuce("${e.caracteres} / $MAX_CARACTERES", Color(0xFFFEF3C7), Couleurs.ambreFonce)
        else -> EtatPuce("À écrire", Color(0xFFEEF1ED), Couleurs.texte2)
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
    val applicables = Jeu.cadresApplicables(etat).size
    val rediges = Jeu.cadresRediges(etat)
    val avant = rediges.count { it.id in etat.depart }
    val semainesRestantes = Jeu.semainesRestantes(etat, aujourdHui)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Mon parcours VAE", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Carte(Modifier.weight(1f)) {
                Text("Exemples rédigés", style = MaterialTheme.typography.labelSmall)
                Text("${rediges.size} / $applicables", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.vert)
                Text(if (avant > 0) "dont $avant avant l'appli" else "${Jeu.pourcentage(etat)} % du livret", style = MaterialTheme.typography.labelSmall)
            }
            Carte(Modifier.weight(1f), fond = Couleurs.ambreFond) {
                Text("Dépôt visé", fontSize = 12.sp, color = Couleurs.ambreFonce)
                Text(
                    when {
                        semainesRestantes == null -> "À fixer"
                        semainesRestantes <= 0 -> "Cette sem."
                        else -> "$semainesRestantes sem."
                    },
                    fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF9A3412),
                )
                Text(
                    if (semainesRestantes == null) "dans les réglages" else "${pluriel(Jeu.rythmeConseille(etat, aujourdHui), "exemple")} / sem.",
                    fontSize = 12.sp, color = Couleurs.ambreFonce,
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
                        HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = Color(0xFFEEF1ED))
                        BlocCompetence(vm, etat, c, onFiche = { fiche = it })
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        TitreSection("Après l'écriture")
        Carte(Modifier.fillMaxWidth()) {
            Jalon(etat, "pieces", "Pièces justificatives numérotées", null) { vm.basculerJalon("pieces") }
            Jalon(etat, "relu", "Relecture avec l'accompagnateur", null) { vm.basculerJalon("relu") }
            Jalon(etat, "depose", "Dépôt du livret 2", etat.dateDepot?.let { "Objectif : ${it.split("-").reversed().joinToString("/")}" } ?: "Date dans le courrier de recevabilité") { vm.basculerJalon("depose") }
            Jalon(etat, "jury", "Entretien avec le jury", "45 min max · AFGSU 2 valide ce jour-là") { vm.basculerJalon("jury") }
            Jalon(etat, "diplomee", "Diplôme obtenu", null) { vm.basculerJalon("diplomee") }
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
            Text("${c.code} · ${c.titre}", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (nonExercee) Color(0xFF8A938E) else Couleurs.texte)
            if (!nonExercee && Jeu.competenceTerminee(etat, c.code)) EtatPuce("Terminée", Color(0xFFD1FAE5), Couleurs.vert)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(c.question, Modifier.weight(1f), fontSize = 11.sp, color = Couleurs.texte2, lineHeight = 14.sp)
            OuiNon(!nonExercee) { vm.repondreCompetence(c.code, it) }
        }
        if (nonExercee) {
            Text(
                "Tu coches « Non » dans le livret : rien à écrire ici, et ça ne compte pas dans ta progression.",
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Couleurs.fond).padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 11.sp, color = Color(0xFF8A938E),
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
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Ouvrir", tint = Color(0xFF8A938E), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Jalon(etat: Etat, id: String, titre: String, sous: String?, onClick: () -> Unit) {
    val fait = id in etat.jalons
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onClick() }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Checkbox(fait, { onClick() }, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (fait) Couleurs.texte2 else Couleurs.texte)
            if (sous != null) Text(sous, style = MaterialTheme.typography.labelSmall)
        }
    }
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
                fontSize = 12.sp, color = Color(0xFF7C2D12), lineHeight = 17.sp,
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
