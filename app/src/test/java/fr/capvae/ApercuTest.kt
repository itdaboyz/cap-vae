package fr.capvae

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import fr.capvae.data.Etat
import fr.capvae.data.EtatCadre
import fr.capvae.data.Lecture
import fr.capvae.data.Note
import fr.capvae.data.Seance
import fr.capvae.data.SeanceEnCours
import fr.capvae.data.Semaine
import fr.capvae.logic.Jeu
import fr.capvae.model.Referentiel
import fr.capvae.ui.*
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Aperçus des écrans avec des données d'exemple : ./gradlew testDebugUnitTest -Papercus -Proborazzi.test.record=true */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ApercuTest {
    private val vm by lazy { AppViewModel(ApplicationProvider.getApplicationContext<Application>()) }
    private val aujourdHui = LocalDate.now()

    private fun ms(jour: LocalDate, heure: Int) = jour.atTime(heure, 10).atZone(Jeu.zone).toInstant().toEpochMilli()

    private val exemple: Etat by lazy {
        val lundi = Jeu.lundi(aujourdHui)
        val cadres = mutableMapOf<String, EtatCadre>()
        Referentiel.cadres.take(12).forEachIndexed { i, c ->
            cadres[c.id] = EtatCadre(caracteres = 1100 + i * 30, redigeLe = ms(lundi.minusWeeks(6L - i / 2), 20))
        }
        cadres["C7-1"] = EtatCadre(caracteres = 640)
        Referentiel.cadres.filter { it.competence?.code == "C5" }.forEach { cadres[it.id] = EtatCadre(nonConcerne = true) }
        val seances = (1..40).map { i ->
            val j = aujourdHui.minusDays((i * 41L) % 50 + 1)
            Seance(ms(j, if (i % 3 == 0) 7 else 20), listOf(25, 25, 10, 45, 25)[i % 5], "C${i % 13 + 1}-1", listOf("Fluide", "Ok", "Difficile")[i % 3])
        } + Seance(ms(aujourdHui, 18), 25, "C7-1", "Fluide")
        var e = Etat(
            prenom = "Camille",
            dateDepot = aujourdHui.plusWeeks(10).toString(),
            docNom = "Livret2_DEPPH.docx",
            cadres = cadres,
            seances = seances,
            notes = listOf(Note(1, ms(aujourdHui.minusDays(1), 21), "C9", "Rupture d'un anticoagulant, recherche d'une alternative avec le pharmacien")),
            lectures = listOf(Lecture(ms(aujourdHui, 18), 15000, 24)),
            accueilFait = true,
        )
        // 5 semaines passées validées, puis la semaine en cours.
        e = e.copy(semaines = (5 downTo 1).map { Semaine(lundi.minusWeeks(it.toLong()).toString(), emptyList(), joker = it == 3, bilan = fr.capvae.data.BilanSemaine(it != 3, 4, 4)) })
        Jeu.preparerSemaine(e, aujourdHui)
    }

    private fun capture(nom: String, contenu: @Composable () -> Unit) {
        captureRoboImage("build/apercus/$nom.png") {
            CapTheme {
                androidx.compose.runtime.CompositionLocalProvider(fr.capvae.ui.pilou.LocalAnimations provides false) {
                    Box(Modifier.fillMaxSize().background(Couleurs.fond)) { contenu() }
                }
            }
        }
    }

    @Test fun semaine() = capture("1-semaine") { EcranSemaine(vm, exemple, {}, {}) }
    @Config(qualifiers = "w390dp-h1900dp-xxhdpi")
    @Test fun reglages() = capture("12-reglages") { EcranReglages(vm, exemple.copy(docNom = "Livret2_DEPPH.docx"), SnackbarHostState(), {}) }
    @Test fun ongletPilou() = capture("13-onglet-pilou") {
        androidx.compose.foundation.layout.Row(Modifier.padding(20.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) {
            listOf("classique" to "noeud", "paracetamol" to "lunettes", "amoxicilline" to "aucun").forEach { (p, t) ->
                IconePilouOnglet(true, exemple.copy(peau = p, tenue = t).apparence()); IconePilouOnglet(false, exemple.copy(peau = p, tenue = t).apparence())
            }
        }
    }
    /** Toutes les scènes à deux instants de leur animation. */
    @Config(qualifiers = "w390dp-h1500dp-xxhdpi")
    @Test fun scenesAnimees() = listOf(1.3f, 2.9f).forEachIndexed { n, t ->
        capture("14-scenes-$n") {
            androidx.compose.foundation.layout.Column(Modifier.padding(6.dp)) {
                fr.capvae.ui.pilou.PilouData.decors.keys.chunked(3).forEach { ligne ->
                    androidx.compose.foundation.layout.Row {
                        ligne.forEach { id ->
                            val d = fr.capvae.ui.pilou.PilouData.decors.getValue(id)
                            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).padding(3.dp).aspectRatio(200f / 140f).background(Couleurs.roseFond)) {
                                val k = maxWidth / 200f
                                fr.capvae.ui.pilou.DecorAnime(id, androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(t) }, Modifier.fillMaxSize())
                                fr.capvae.ui.pilou.Pilou(exemple.apparence(), Modifier.offset(x = k * d.x, y = k * d.y).size(k * 110f), k * 110f)
                            }
                        }
                    }
                }
            }
        }
    }
    @Test fun seance() = capture("2-seance") {
        EcranSeance(vm, exemple.copy(enCours = SeanceEnCours(System.currentTimeMillis() - 380_000, 25, "C7-1")), SnackbarHostState())
    }
    @Test fun parcours() = capture("3-parcours") { EcranParcours(vm, exemple) }
    @Test fun carnet() = capture("4-carnet") { EcranCarnet(vm, exemple) }
    @Test fun etape() = capture("11-etape") { EcranEtape(vm, exemple, fr.capvae.model.Etapes.liste.first(), {}) }
    @Test fun badges() = capture("5-badges") { EcranBadges(vm, exemple) }
    @Test fun accueil() = capture("0-accueil") { EcranAccueil(vm, Etat()) }
    @Test fun boutique() = capture("6-boutique") { EcranBoutique(vm, exemple, SnackbarHostState(), {}) }
    @Test fun album() = capture("7-album") { EcranAlbum(exemple, {}) }
    @Test fun finSeance() = capture("8-fin-seance") { EcranFinSeance(vm, exemple, AppViewModel.BilanSeance(25, Jeu.xp(exemple) - 45, fr.capvae.logic.Boutique.gagnees(exemple) - 30, exemple.cadres.values.sumOf { it.caracteres } - 312, 1, "C7-1", 3), {}) }
    @Test fun feteNiveau() = capture("9-fete-niveau") { FeteNiveau(exemple, 4, {}) }
    @Test fun icones() = capture("10-icones") {
        androidx.compose.foundation.layout.Row {
            listOf("boussole", "pilou", "paracetamol", "lavande", "nuit").forEach { IconeAppli(it, androidx.compose.ui.unit.Dp(72f)) }
        }
    }
}
