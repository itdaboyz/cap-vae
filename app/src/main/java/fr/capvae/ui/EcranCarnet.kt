package fr.capvae.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lightbulb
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
import fr.capvae.model.QuestionsJury
import fr.capvae.model.Referentiel
import fr.capvae.ui.pilou.BulleBD
import fr.capvae.ui.pilou.Queue
import fr.capvae.ui.pilou.Scene
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Carnet : entraînement à l'entretien avec le jury, et idées de situations notées au fil de l'eau. */
@Composable
fun EcranCarnet(vm: AppViewModel, etat: Etat) {
    var onglet by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Carnet", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            AnneauLivret(Jeu.progressionLivret(etat), taille = 40.dp)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(Color.White).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Entraînement jury", "Mes idées · ${etat.notes.size}").forEachIndexed { i, t ->
                Text(
                    t, Modifier.weight(1f).clip(RoundedCornerShape(999.dp)).background(if (onglet == i) Couleurs.rose else Color.Transparent)
                        .clickable { onglet = i }.padding(vertical = 9.dp),
                    color = if (onglet == i) Color.White else Couleurs.texte2, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        if (onglet == 0) Entrainement(vm, etat) else Idees(vm, etat)
    }
}

@Composable
private fun Entrainement(vm: AppViewModel, etat: Etat) {
    var question by remember { mutableStateOf(Jeu.questionSuivante(etat)) }
    var chrono by remember(question) { mutableStateOf<Int?>(null) }
    LaunchedEffect(chrono != null, question) {
        while (chrono != null && chrono!! > 0) { delay(1000); chrono = chrono?.minus(1) }
    }
    Box(Modifier.fillMaxWidth()) {
        Scene("jury", etat.apparence(), Modifier.fillMaxWidth(), fond = Couleurs.lavande)
        BulleBD(
            if (chrono == null) "Je joue le jury ! Réponds à voix haute, je chronomètre." else if (chrono == 0) "Temps écoulé ! Alors, à l'aise ?" else "Je t'écoute…",
            Modifier.align(Alignment.TopEnd).padding(10.dp).widthIn(max = 180.dp), queue = Queue.Aucune, taille = 13.sp,
        )
    }
    Carte(Modifier.fillMaxWidth()) {
        val c = question.competence?.let { Referentiel.competence(it) }
        Text(
            if (c == null) "QUESTION GÉNÉRALE" else "QUESTION SUR ${c.code} · ${c.titre.uppercase(Locale.FRENCH)}",
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.rose, letterSpacing = 0.5.sp,
        )
        Text(question.texte, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 22.sp)
        when (etat.jury[question.id]) {
            1 -> Text("Déjà travaillée : tu étais à l'aise.", style = MaterialTheme.typography.labelSmall)
            2 -> Text("À revoir : tu l'avais marquée la dernière fois.", style = MaterialTheme.typography.labelSmall, color = Couleurs.ambre)
        }
        Spacer(Modifier.height(4.dp))
        val ch = chrono
        if (ch == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { chrono = 120 }, Modifier.weight(1f)) { Text("Répondre (2 min)", fontWeight = FontWeight.Bold) }
            FilledTonalButton(onClick = { question = Jeu.questionSuivante(etat) }) { Text("Une autre") }
        } else {
            Text(if (ch > 0) "%d:%02d".format(ch / 60, ch % 60) else "0:00", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.roseFonce)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.noterJury(question.id, aRevoir = false); question = Jeu.questionSuivante(etat) }, Modifier.weight(1f)) { Text("À l'aise") }
                FilledTonalButton(onClick = { vm.noterJury(question.id, aRevoir = true); question = Jeu.questionSuivante(etat) }, Modifier.weight(1f)) { Text("À revoir") }
            }
        }
    }
    val faites = etat.jury.size
    val aRevoir = etat.jury.values.count { it == 2 }
    val vues = QuestionsJury.toutes.filter { it.id in etat.jury }.mapNotNull { it.competence }.toSet().size
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chiffre("$faites", "questions travaillées", Couleurs.violet, Couleurs.lavande, Modifier.weight(1f))
        Chiffre("$aRevoir", "à revoir", Couleurs.ambre, Couleurs.ambreFond, Modifier.weight(1f))
        Chiffre("$vues / 13", "compétences vues", Couleurs.roseFonce, Couleurs.roseFond, Modifier.weight(1f))
    }
    Text(
        "Les questions sont préparées dans l'appli pour chaque compétence, sans IA. Elles portent d'abord sur ce que tu as déjà rédigé, puis reviennent sur celles marquées « à revoir ».",
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun Chiffre(valeur: String, libelle: String, couleur: Color, fond: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(fond).padding(10.dp)) {
        Text(valeur, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = couleur)
        Text(libelle, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Idees(vm: AppViewModel, etat: Etat) {
    var ouverte by remember { mutableStateOf(false) }
    Button(onClick = { ouverte = true }, Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text("Noter une situation")
    }
    if (etat.notes.isEmpty()) Text(
        "Une situation vécue au travail qui ferait un bon exemple ? Note-la ici dès qu'elle arrive, même en trois mots.",
        style = MaterialTheme.typography.labelSmall,
    )
    val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
    etat.notes.sortedByDescending { it.date }.forEach { n ->
        Carte(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Lightbulb, null, tint = Couleurs.rose, modifier = Modifier.size(18.dp))
                Text(Jeu.jour(n.date).format(fmt) + (n.competence?.let { " · $it" } ?: ""), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            }
            Text(n.texte, fontSize = 14.sp)
        }
    }
    if (ouverte) DialogueNote(onFermer = { ouverte = false }, onValider = { t, c -> vm.ajouterNote(t, c); ouverte = false })
}
