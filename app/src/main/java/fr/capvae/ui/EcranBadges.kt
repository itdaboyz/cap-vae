package fr.capvae.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.capvae.AppViewModel
import fr.capvae.data.Etat
import fr.capvae.logic.Badges
import fr.capvae.logic.Boutique
import fr.capvae.logic.Jeu
import fr.capvae.ui.pilou.*

/** Onglet Récompenses : niveau, raccourcis vers la boutique et les albums, bilan, badges. */
@Composable
fun EcranBadges(vm: AppViewModel, etat: Etat, onBoutique: () -> Unit = {}, onAlbum: () -> Unit = {}) {
    val aujourdHui = vm.aujourdHui()
    val bilan = Jeu.bilanSemaineDerniere(etat, aujourdHui)
    val moment = Jeu.meilleurMoment(etat, aujourdHui)
    val badges = Badges.liste(etat)
    val niveau = Jeu.niveau(Jeu.xp(etat))
    var detail by remember { mutableStateOf<Badges.Badge?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pilou", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            SoldeGelules(Boutique.solde(etat), onClick = onBoutique)
        }

        // Niveau et prochains déblocages, chacun avec son type (tenue, titre, fiche…).
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PilouVivant(etat.apparence(), taille = 72.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Niveau ${niveau.niveau} · ${Boutique.titreDe(etat)}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Barre(niveau.xpDansNiveau.toFloat() / niveau.xpPourSuivant, Couleurs.rose, 8.dp)
                    Text("${niveau.xpDansNiveau} / ${niveau.xpPourSuivant} XP · une séance = 20 XP", style = MaterialTheme.typography.labelSmall)
                }
            }
            val suivant = Boutique.nouveautes(niveau.niveau + 1)
            if (suivant.isNotEmpty()) {
                Text("Au niveau ${niveau.niveau + 1}, la boutique débloque :", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.roseFonce)
                suivant.chunked(2).forEach { ligne ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ligne.forEach { a ->
                            Row(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Couleurs.roseFond).padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VignetteArticle(etat, a.id, Modifier.size(34.dp), sansNom = true)
                                Column {
                                    Text(typeArticle(a.rayon), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.rose, letterSpacing = 0.5.sp)
                                    Text(a.nom, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        if (ligne.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text("Les badges, eux, ne dépendent pas du niveau : ils se gagnent en écrivant.", style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Raccourci("Boutique de Pilou", "Tenues, couleurs, icônes", Icons.Outlined.Storefront, Modifier.weight(1f), onBoutique)
            Raccourci("Pilou au travail", "${Jeu.album(etat).count { it.debloquee }} scènes sur ${Jeu.album(etat).size}", Icons.Outlined.PhotoLibrary, Modifier.weight(1f), onAlbum)
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Couleurs.violet, Color(0xFFA855F7)))).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("BILAN DE LA SEMAINE DERNIÈRE", color = Couleurs.vertClair, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            if (bilan == null) {
                Text("Ton premier bilan arrivera lundi prochain.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            } else {
                Text(
                    if (bilan.validee) "Semaine validée, ${bilan.faits} sur ${bilan.total}" else "${bilan.faits} objectifs sur ${bilan.total}",
                    color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                )
                Text("${formatMinutes(bilan.minutes)} écrites · +${bilan.cadres} exemple${if (bilan.cadres > 1) "s" else ""} · série de ${Jeu.serie(etat, aujourdHui.minusWeeks(1))} sem.",
                    color = Color(0xFFFCE7F3), fontSize = 13.sp)
                if (!bilan.validee) Text("Pas grave : chaque semaine est une nouvelle chance.", color = Color(0xFFFCE7F3), fontSize = 13.sp)
            }
            if (moment != null) Text("Ton meilleur moment pour écrire : $moment.", color = Color(0xFFFCE7F3), fontSize = 13.sp)
        }

        val jokers = Jeu.jokersDisponibles(etat)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Couleurs.ambreFond).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Shield, null, tint = Couleurs.ambre, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(if (jokers == 0) "Aucun joker en réserve" else pluriel(jokers, "joker") + if (jokers > 1) " disponibles" else " disponible",
                    fontWeight = FontWeight.Bold, color = Color(0xFF8F3424), fontSize = 14.sp)
                Text("Une semaine de pause sans casser ta série. +1 toutes les 4 semaines validées, ou en boutique.", color = Couleurs.ambreFonce, fontSize = 12.sp)
            }
        }

        Row(verticalAlignment = Alignment.Bottom) {
            TitreSection("Badges", Modifier.weight(1f))
            Text("${badges.count { it.obtenu }} sur ${badges.size} · +30 gélules chacun", style = MaterialTheme.typography.labelSmall)
        }
        Badges.Famille.entries.forEach { f ->
            val l = badges.filter { it.famille == f }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(f.titre.uppercase(), color = if (f == Badges.Famille.Secret) Couleurs.violet else Couleurs.texte2, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("${l.count { it.obtenu }} / ${l.size}", style = MaterialTheme.typography.labelSmall)
            }
            if (f == Badges.Famille.Secret) Text("Seul l'indice est visible. Les badges WORD se cachent dans le texte de ton livret.", style = MaterialTheme.typography.labelSmall)
            l.chunked(4).forEach { ligne ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ligne.forEach { b -> CaseBadge(b, Modifier.weight(1f)) { detail = b } }
                    repeat(4 - ligne.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    detail?.let { b ->
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = Color.White,
            confirmButton = { TextButton(onClick = { detail = null }) { Text("OK") } },
            icon = { if (b.obtenu) Pilou(Apparence.de(b.peau, "aucun"), taille = 64.dp) else Icon(Icons.Outlined.Lock, null) },
            title = { Text(if (b.secret && !b.obtenu) "Badge secret" else b.nom, textAlign = TextAlign.Center) },
            text = {
                Text(
                    (if (b.secret && !b.obtenu) "Indice : " else "") + b.description + (if (b.obtenu) "\n\nObtenu !" else "") +
                        (if (b.word) "\n\nCe badge se gagne en lisant ton livret Word." else ""),
                    textAlign = TextAlign.Center,
                )
            },
        )
    }
}

@Composable
private fun Raccourci(titre: String, sous: String, icone: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Couleurs.roseFond).border(1.5.dp, Color(0xFFFBCFE8), RoundedCornerShape(16.dp))
            .clickable { onClick() }.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icone, null, tint = Couleurs.rose)
        Text(titre, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text(sous, fontSize = 11.sp, color = Couleurs.texte2)
    }
}

@Composable
private fun CaseBadge(b: Badges.Badge, modifier: Modifier, onClick: () -> Unit) {
    val cache = b.secret && !b.obtenu
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White)
            .then(if (cache) Modifier.border(1.5.dp, Color(0xFFE9D5E3), RoundedCornerShape(14.dp)) else Modifier)
            .clickable { onClick() }.padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
            when {
                b.obtenu -> Pilou(Apparence.de(b.peau, "aucun"), taille = 46.dp)
                cache -> Box(Modifier.size(38.dp).clip(CircleShape).background(Couleurs.roseTrait), contentAlignment = Alignment.Center) {
                    Text("?", color = Color(0xFFC4A8BC), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
                else -> Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFF3E3EC)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Lock, null, tint = Color(0xFFC4A8BC), modifier = Modifier.size(16.dp))
                }
            }
        }
        Text(if (cache) "Secret" else b.nom, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2,
            color = if (b.obtenu) Couleurs.texte else Couleurs.texte2)
        if (b.word) Text("WORD", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.violet,
            modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Couleurs.violetFond).padding(horizontal = 4.dp))
    }
}

// ---------- Boutique ----------

@Composable
fun EcranBoutique(vm: AppViewModel, etat: Etat, snackbar: SnackbarHostState, onRetour: () -> Unit) {
    BackHandler(onBack = onRetour)
    var rayon by remember { mutableStateOf<Boutique.Rayon?>(null) }
    var fiche by remember { mutableStateOf<Boutique.Fiche?>(null) }
    val niveau = Jeu.niveau(Jeu.xp(etat)).niveau
    val solde = Boutique.solde(etat)
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = Couleurs.fond) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).background(Brush.verticalGradient(listOf(Couleurs.roseFond, Couleurs.fond)))
                .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
                Text("Boutique de Pilou", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                SoldeGelules(solde)
            }
            val prochain = Boutique.articles.filter { it.niveau <= niveau && !Boutique.possede(etat, it.id) && it.rayon != Boutique.Rayon.Option && it.prix > solde }.minByOrNull { it.prix }
            PilouParle(
                etat.apparence(),
                when {
                    prochain != null -> "Encore ${prochain.prix - solde} gélules et je peux avoir « ${prochain.nom} » ! On écrit un peu ?"
                    else -> "Choisis ce qui te plaît ! Chaque niveau débloque de nouveaux articles."
                },
                taille = 96.dp, humeur = Humeur.Clin,
            )
            Text("Séance +10 · objectif +20 · semaine validée +50 · badge +30 · niveau +50 gélules. Ton niveau ne baisse jamais.", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(rayon == null, { rayon = null }, { Text("Tout") })
                Boutique.Rayon.entries.forEach { r -> FilterChip(rayon == r, { rayon = r }, { Text(r.titre) }) }
            }
            Boutique.Rayon.entries.filter { rayon == null || rayon == it }.forEach { r ->
                Text(r.titre, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                val articles = Boutique.articles.filter { it.rayon == r }
                when (r) {
                    Boutique.Rayon.Peau, Boutique.Rayon.Tenue, Boutique.Rayon.Icone -> articles.chunked(3).forEach { ligne ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ligne.forEach { a -> CaseArticle(vm, etat, a, Modifier.weight(1f)) }
                            repeat(3 - ligne.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Boutique.Rayon.Titre -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        articles.forEach { a -> PuceTitre(vm, etat, a) }
                    }
                    else -> articles.forEach { a ->
                        LigneArticle(vm, etat, a) { if (a.rayon == Boutique.Rayon.Fiche) fiche = Boutique.fiches.first { "fiche:${it.id}" == a.id } }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    fiche?.let { f ->
        AlertDialog(
            onDismissRequest = { fiche = null },
            containerColor = Color.White,
            confirmButton = { TextButton(onClick = { fiche = null }) { Text("Merci Pilou !") } },
            title = { Text(f.titre) },
            text = { Text(f.texte, Modifier.verticalScroll(rememberScrollState()), fontSize = 14.sp, lineHeight = 20.sp) },
        )
    }
}

@Composable
private fun EtiquettePrix(vm: AppViewModel, etat: Etat, a: Boutique.Article) {
    val equipe = when (a.rayon) {
        Boutique.Rayon.Peau -> etat.peau == a.id.substringAfter(":")
        Boutique.Rayon.Tenue -> etat.tenue == a.id.substringAfter(":")
        Boutique.Rayon.Icone -> etat.icone == a.id.substringAfter(":")
        Boutique.Rayon.Titre -> etat.titre == a.id.substringAfter(":")
        else -> false
    }
    when {
        equipe -> Text(if (a.rayon == Boutique.Rayon.Peau || a.rayon == Boutique.Rayon.Tenue) "Porté" else "Choisi", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.rose)
        !Boutique.debloque(etat, a.id) -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lock, null, tint = Color(0xFFA396A6), modifier = Modifier.size(12.dp))
            Text(" Niv. ${a.niveau}", fontSize = 11.sp, color = Color(0xFFA396A6))
        }
        a.rayon != Boutique.Rayon.Option && Boutique.possede(etat, a.id) -> Text(if (a.rayon == Boutique.Rayon.Fiche) "Lire" else "À toi", fontSize = 11.sp, color = Couleurs.texte2)
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            IconeGelule(13.dp)
            Text("${a.prix}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Couleurs.roseFonce)
        }
    }
}

private fun clicArticle(vm: AppViewModel, etat: Etat, a: Boutique.Article) {
    if (a.rayon != Boutique.Rayon.Option && Boutique.possede(etat, a.id)) vm.equiper(a.id) else vm.acheter(a.id)
}

@Composable
private fun CaseArticle(vm: AppViewModel, etat: Etat, a: Boutique.Article, modifier: Modifier) {
    val cle = a.id.substringAfter(":")
    val equipe = (a.rayon == Boutique.Rayon.Peau && etat.peau == cle) || (a.rayon == Boutique.Rayon.Tenue && etat.tenue == cle) || (a.rayon == Boutique.Rayon.Icone && etat.icone == cle)
    val verrou = !Boutique.debloque(etat, a.id)
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(if (equipe) 2.5.dp else 1.5.dp, if (equipe) Couleurs.rose else Couleurs.roseTrait, RoundedCornerShape(16.dp))
            .clickable { clicArticle(vm, etat, a) }.padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(Modifier.size(70.dp).then(if (verrou) Modifier.background(Color.Transparent) else Modifier), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().then(if (verrou) Modifier.clip(CircleShape) else Modifier)) {}
            when (a.rayon) {
                Boutique.Rayon.Peau -> Pilou(Apparence.de(cle, etat.tenue), taille = 70.dp, humeur = if (cle == "melatonine") Humeur.Dodo else Humeur.Content)
                Boutique.Rayon.Tenue -> Pilou(Apparence(Boutique.peau(etat.peau).haut, Boutique.peau(etat.peau).bas, cle), taille = 70.dp)
                else -> IconeAppli(cle, 56.dp)
            }
        }
        Text(a.nom, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1, color = if (verrou) Color(0xFFA396A6) else Couleurs.texte)
        if (a.rayon == Boutique.Rayon.Peau) Text(a.description, fontSize = 9.sp, lineHeight = 11.sp, color = Couleurs.texte2, textAlign = TextAlign.Center, maxLines = 2)
        EtiquettePrix(vm, etat, a)
    }
}

@Composable
private fun PuceTitre(vm: AppViewModel, etat: Etat, a: Boutique.Article) {
    val equipe = etat.titre == a.id.substringAfter(":")
    Row(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (equipe) Couleurs.rose else Color.White)
            .border(1.5.dp, if (equipe) Couleurs.rose else Couleurs.roseTrait, RoundedCornerShape(999.dp))
            .clickable { clicArticle(vm, etat, a) }.padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(a.nom, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (equipe) Color.White else if (Boutique.debloque(etat, a.id)) Couleurs.texte else Color(0xFFA396A6))
        if (!equipe) EtiquettePrix(vm, etat, a)
    }
}

@Composable
private fun LigneArticle(vm: AppViewModel, etat: Etat, a: Boutique.Article, onLire: () -> Unit) {
    val possede = a.rayon != Boutique.Rayon.Option && Boutique.possede(etat, a.id)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.5.dp, Couleurs.roseTrait, RoundedCornerShape(14.dp))
            .clickable { if (possede) onLire() else vm.acheter(a.id) }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Pilou(Apparence(if (a.rayon == Boutique.Rayon.Option) "#FDE68A" else "#C4B5FD", "#fff", if (a.rayon == Boutique.Rayon.Option) "couronne" else "lunettes"), taille = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(a.nom, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(a.description, fontSize = 11.sp, color = Couleurs.texte2)
        }
        EtiquettePrix(vm, etat, a)
    }
}

// ---------- Album « Pilou au travail » ----------

@Composable
fun EcranAlbum(etat: Etat, onRetour: () -> Unit) {
    BackHandler(onBack = onRetour)
    val album = Jeu.album(etat)
    var zoom by remember { mutableStateOf<Jeu.SceneAlbum?>(null) }
    Column(
        Modifier.fillMaxSize().background(Couleurs.fond).systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
            Text("Pilou au travail", style = MaterialTheme.typography.titleLarge)
        }
        Text("Chaque compétence terminée débloque une scène de Pilou à ce poste. ${album.count { it.debloquee }} sur ${album.size}.", style = MaterialTheme.typography.labelSmall)
        album.groupBy { it.groupe }.forEach { (groupe, scenes) ->
            Text(groupe, color = Couleurs.rose, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            scenes.chunked(2).forEach { ligne ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ligne.forEach { s ->
                        Column(Modifier.weight(1f).clickable { zoom = s }) {
                            Box {
                                Scene(s.id, etat.apparence(), Modifier.fillMaxWidth(), fond = if (s.id == "nuit") Color(0xFF312E81) else Color(0xFFFDF2F8), gris = !s.debloquee)
                                if (!s.debloquee) Icon(Icons.Outlined.Lock, null, tint = Couleurs.texte2, modifier = Modifier.align(Alignment.Center).clip(CircleShape).background(Color.White).padding(6.dp).size(16.dp))
                            }
                            Text(s.nom, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            if (!s.debloquee) Text(s.condition, fontSize = 10.sp, color = Couleurs.texte2)
                        }
                    }
                    if (ligne.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    zoom?.let { s ->
        AlertDialog(
            onDismissRequest = { zoom = null },
            containerColor = Color.White,
            confirmButton = { TextButton(onClick = { zoom = null }) { Text("Fermer") } },
            title = { Text(s.nom) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Scene(s.id, etat.apparence(), Modifier.fillMaxWidth(), fond = if (s.id == "nuit") Color(0xFF312E81) else Color(0xFFFDF2F8), gris = !s.debloquee)
                    Text(if (s.debloquee) "Débloquée !" else "Pour la débloquer : ${s.condition.replaceFirstChar { it.lowercase() }}.", style = MaterialTheme.typography.labelSmall)
                }
            },
        )
    }
}

fun typeArticle(r: Boutique.Rayon) = when (r) {
    Boutique.Rayon.Peau -> "TENUE PILOU"
    Boutique.Rayon.Tenue -> "ACCESSOIRE"
    Boutique.Rayon.Icone -> "ICÔNE D'APPLI"
    Boutique.Rayon.Titre -> "TITRE"
    Boutique.Rayon.Fiche -> "FICHE CONSEIL"
    Boutique.Rayon.Option -> "OPTION"
}
