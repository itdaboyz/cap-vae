package fr.capvae

import fr.capvae.data.EtatCadre
import fr.capvae.data.Etat
import fr.capvae.data.Objectif
import fr.capvae.data.Seance
import fr.capvae.data.Semaine
import fr.capvae.data.TypeObjectif
import fr.capvae.logic.Badges
import fr.capvae.logic.Boutique
import fr.capvae.logic.Jeu
import fr.capvae.docx.AnalyseTexte
import fr.capvae.model.Referentiel
import fr.capvae.update.MiseAJour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class JeuTest {
    private val lundi = LocalDate.of(2026, 12, 21)

    @Before
    fun zone() { Jeu.zone = ZoneId.of("Europe/Paris") }

    private fun seance(jour: LocalDate, minutes: Int = 25, heure: Int = 20) =
        Seance(jour.atTime(heure, 0).atZone(Jeu.zone).toInstant().toEpochMilli(), minutes)

    @Test
    fun leLivretCompte23ExemplesPlusLeProjet() {
        assertEquals(24, Referentiel.cadres.size)
        assertEquals(listOf(5, 6, 6, 3, 3), Referentiel.domaines.map { Referentiel.cadresDuDomaine(it.numero).size })
    }

    @Test
    fun lesCompetencesNonExerceesSortentDuCalcul() {
        val ids = Referentiel.cadres.filter { it.competence?.code == "C2" }.map { it.id }
        val etat = Etat(cadres = ids.associateWith { EtatCadre(nonConcerne = true) } + ("projet" to EtatCadre(caracteres = 1200)))
        assertEquals(23, Jeu.cadresApplicables(etat).size)
        assertEquals(1, Jeu.cadresRediges(etat).size)
        assertEquals(4, Jeu.pourcentage(etat))
    }

    @Test
    fun objectifsProposesSelonLaDateDeDepot() {
        // 24 cadres à écrire, dépôt dans 14 semaines dont 2 de relecture : 2 par semaine.
        val etat = Etat(dateDepot = lundi.plusWeeks(14).toString())
        assertEquals(2, Jeu.rythmeConseille(etat, lundi))
        val o = Jeu.suggerer(etat, lundi)
        assertEquals(2, o.count { it.type == TypeObjectif.REDIGER })
        assertEquals("projet", o.first { it.type == TypeObjectif.REDIGER }.cadreId)
        assertEquals(4, o.first { it.type == TypeObjectif.SEANCES }.cible)
        assertTrue(o.single { it.bonus }.type == TypeObjectif.LIBRE)
    }

    @Test
    fun semaineValideeEtSerie() {
        val objectifs = listOf(Objectif("seances", TypeObjectif.SEANCES, 2), Objectif("bonus", TypeObjectif.LIBRE, texte = "x", bonus = true))
        var etat = Etat(
            semaines = listOf(
                Semaine(lundi.minusWeeks(2).toString(), objectifs),
                Semaine(lundi.minusWeeks(1).toString(), objectifs),
                Semaine(lundi.toString(), objectifs),
            ),
            seances = listOf(
                seance(lundi.minusWeeks(2)), seance(lundi.minusWeeks(2).plusDays(2)),
                seance(lundi.minusWeeks(1)), seance(lundi.minusWeeks(1).plusDays(3)),
                seance(lundi),
            ),
        )
        // Semaine en cours pas encore validée : la série compte les 2 précédentes.
        assertEquals(2, Jeu.serie(etat, lundi.plusDays(2)))
        etat = etat.copy(seances = etat.seances + seance(lundi.plusDays(1)))
        assertEquals(3, Jeu.serie(etat, lundi.plusDays(2)))
        assertEquals(3, Jeu.meilleureSerie(etat))
    }

    @Test
    fun unJokerProtegeLaSerie() {
        val objectifs = listOf(Objectif("seances", TypeObjectif.SEANCES, 1))
        val etat = Etat(
            semaines = listOf(
                Semaine(lundi.minusWeeks(2).toString(), objectifs),
                Semaine(lundi.minusWeeks(1).toString(), objectifs, joker = true),
            ),
            seances = listOf(seance(lundi.minusWeeks(2))),
        )
        assertEquals(2, Jeu.serie(etat, lundi))
        assertEquals(0, Jeu.jokersDisponibles(etat))
    }

    @Test
    fun leBilanEstFigeEnFinDeSemaine() {
        val etat = Etat(
            semaines = listOf(Semaine(lundi.minusWeeks(1).toString(), listOf(Objectif("seances", TypeObjectif.SEANCES, 1)))),
            seances = listOf(seance(lundi.minusWeeks(1).plusDays(4))),
        )
        val prepare = Jeu.preparerSemaine(etat, lundi)
        assertEquals(2, prepare.semaines.size)
        assertTrue(prepare.semaines.first().bilan!!.validee)
        assertNull(prepare.semaines.last().bilan)
    }

    @Test
    fun niveauxEtXp() {
        assertEquals(1, Jeu.niveau(0).niveau)
        assertEquals(2, Jeu.niveau(150).niveau)
        assertEquals(3, Jeu.niveau(350).niveau)
        assertEquals(20, Jeu.xp(Etat(seances = listOf(seance(lundi)))))
    }

    @Test
    fun badgeLeveTot() {
        val etat = Etat(seances = listOf(seance(lundi, heure = 7)))
        assertTrue(Badges.liste(etat).first { it.id == "leve_tot" }.obtenu)
        assertFalse(Badges.liste(Etat()).any { it.obtenu })
    }

    @Test
    fun badgesSecretsEtWord() {
        val analyse = AnalyseTexte.analyser("J'ai vérifié la prescription de stupéfiant ! Puis j'ai alerté le pharmacien ! Ouf ! La PUI et la ZAC, etc.", "Camille")
        assertTrue(analyse.stupefiant)
        assertEquals(3, analyse.exclamations)
        assertEquals(2, analyse.je)
        assertEquals(setOf("PUI", "ZAC"), analyse.sigles)
        assertFalse(analyse.prenom)
        assertTrue(AnalyseTexte.analyser("Ma collègue a dit : bravo Camille.", "Camille").prenom)
        val etat = Etat(analyse = mapOf("C1-1" to analyse), seances = listOf(seance(LocalDate.of(2027, 8, 13), heure = 23)))
        val b = Badges.liste(etat).associateBy { it.id }
        assertTrue(b.getValue("effervescente").obtenu)
        assertTrue(b.getValue("effervescente").secret)
        assertTrue(b.getValue("vendredi13").obtenu)
        assertTrue(b.getValue("garde").obtenu)
        assertFalse(b.getValue("stups").obtenu) // il faut le mot dans 3 cadres
    }

    @Test
    fun cequiEtaitDejaEcritNeDonnePasDXp() {
        val cadres = mapOf("projet" to EtatCadre(caracteres = 1200), "C1-1" to EtatCadre(caracteres = 1000))
        val avant = Etat(cadres = cadres, depart = setOf("projet", "C1-1"))
        assertEquals(0, Jeu.xp(avant))
        assertEquals(100, Jeu.xp(avant.copy(depart = setOf("projet"))))
        assertEquals(2, Jeu.cadresRediges(avant).size)
    }

    @Test
    fun suggestionsSelonLAvancement() {
        val etat = Etat(cadres = mapOf("C1-2" to EtatCadre(caracteres = 640, questions = setOf(0, 1)), "C10-1" to EtatCadre(caracteres = 1200, redigeLe = 1L)))
        val s = Jeu.suggestions(etat)
        assertEquals("C1-2", s[0].cadreId)
        assertTrue(s[0].raison.contains("640"))
        assertEquals("C4-1", s[1].cadreId) // premier exemple imposé pas commencé
        assertTrue(s[2].relire)
        assertEquals("C10-1", s[2].cadreId)
    }

    @Test
    fun boutiqueEtGelules() {
        val base = Etat(seances = (1..20).map { seance(lundi.minusDays(it.toLong())) })
        val solde = Boutique.solde(base)
        assertTrue(solde >= 200)
        assertTrue(Boutique.possede(base, "tenue:noeud"))
        assertEquals(Boutique.Refus.Verrouille, Boutique.peutAcheter(base, "peau:diplomee"))
        val apres = Boutique.acheter(base, "tenue:lunettes")
        assertEquals("lunettes", apres.tenue)
        assertEquals(solde - 60, Boutique.solde(apres))
        assertEquals(Boutique.Refus.DejaAchete, Boutique.peutAcheter(apres, "tenue:lunettes"))
        val joker = Boutique.acheter(Etat(), "option:joker")
        assertEquals(0, joker.jokersAchetes) // pas encore niveau 2
    }

    @Test
    fun leLivretSuitLesConsignes() {
        val c4 = Referentiel.competence("C4")!!
        assertEquals(listOf("Préparation radiopharmaceutique", "Reconstitution d'anticancéreux", "Préparation au sein de la PUI"), c4.exemples.map { it.nom })
        assertEquals("C4 · Exemple 1 · Préparation radiopharmaceutique", Referentiel.cadre("C4-1")!!.libelle)
        assertTrue(Referentiel.competences.all { it.questions.last().startsWith("Quelles compétences") })
        assertEquals(13, Referentiel.competences.map { it.scene }.toSet().size)
    }

    @Test
    fun choixDeLaMiseAJour() {
        val json = """[
          {"tag_name":"autre-v9.0.0","draft":false,"prerelease":false,"assets":[{"name":"x.apk","browser_download_url":"https://x/autre.apk"}]},
          {"tag_name":"v0.3.0","draft":true,"prerelease":false,"assets":[{"name":"cap-vae.apk","browser_download_url":"https://x/draft.apk"}]},
          {"tag_name":"v0.10.0","draft":false,"prerelease":false,"body":"notes","assets":[{"name":"cap-vae-0.10.0.apk","browser_download_url":"https://x/10.apk"}]},
          {"tag_name":"v0.9.1","draft":false,"prerelease":false,"assets":[{"name":"cap-vae-0.9.1.apk","browser_download_url":"https://x/9.apk"}]}
        ]"""
        val v = MiseAJour.choisir(json, "v")!!
        assertEquals("0.10.0", v.nom)
        assertEquals("https://x/10.apk", v.apkUrl)
        assertTrue(MiseAJour.comparer("0.10.0", "0.9.9") > 0)
        assertEquals(0, MiseAJour.comparer("1.0", "1.0.0"))
    }

    @Test
    fun arcsCompactsDuSvg() {
        assertEquals("M33 44a27 27 0 0 1 54 0 v34a27 27 0 0 1 -54 0 z", fr.capvae.ui.pilou.normaliserArcs("M33 44a27 27 0 0154 0v34a27 27 0 01-54 0z"))
        assertEquals("M0 0h4", fr.capvae.ui.pilou.normaliserArcs("M0 0h4"))
    }

    @Test
    fun etapesEtJalons() {
        var e = Jeu.basculerTache(Etat(), "faire_relire")
        assertTrue("relu" in e.jalons)
        assertEquals(1, fr.capvae.model.Etapes.liste.first().let { Jeu.tachesFaites(e, it) })
        assertEquals(1, Jeu.etapeEnCours(e)!!.numero)
        fr.capvae.model.Etapes.liste.first().taches.forEach { if (it.id !in e.taches) e = Jeu.basculerTache(e, it.id) }
        assertEquals(2, Jeu.etapeEnCours(e)!!.numero)
        assertEquals(Boutique.gagnees(Etat(taches = e.taches, jalons = e.jalons)) - Boutique.gagnees(Etat(jalons = e.jalons)), 100)
        e = Jeu.basculerTache(e, "faire_relire")
        assertFalse("relu" in e.jalons)
        assertEquals(setOf("deposer"), Jeu.migrerJalons(Etat(jalons = setOf("depose"))).taches)
    }

    @Test
    fun questionsDuJury() {
        val ids = Referentiel.cadres.filter { it.competence?.code == "C2" }.map { it.id }
        val etat = Etat(cadres = ids.associateWith { EtatCadre(nonConcerne = true) } + ("C9-1" to EtatCadre(caracteres = 1200)))
        val r = kotlin.random.Random(1)
        repeat(30) { assertTrue(Jeu.questionSuivante(etat, r).competence != "C2") }
        // D'abord les compétences rédigées (ou les questions générales)
        repeat(10) { val q = Jeu.questionSuivante(etat, r); assertTrue(q.competence == null || q.competence == "C9") }
    }

    @Test
    fun postesEtRepertoire() {
        val etat = Etat(seances = (1..6).map { seance(lundi.minusDays(it.toLong())) })
        assertTrue(Jeu.posteDebloque(etat, "commandes"))
        assertTrue(Jeu.posteDebloque(etat, "globale"))
        assertFalse(Jeu.posteDebloque(etat, "retrocession"))
        assertEquals("conditionnement", Referentiel.competence("C4")!!.scene)
        val phrases = fr.capvae.logic.Paroles.repertoire(etat.copy(prenom = "Camille"), lundi, java.time.LocalTime.of(14, 0))
        assertTrue(phrases.size > 10)
        assertTrue(phrases.any { "Camille" in it })
        assertEquals(phrases.size, phrases.toSet().size)
    }

    @Test
    fun rythmeChoisiDansLesReglages() {
        val auto = Jeu.suggerer(Etat(), lundi).first { it.type == TypeObjectif.SEANCES }
        assertEquals(Jeu.seancesConseillees(Etat(), lundi), auto.cible)
        val choisi = Jeu.suggerer(Etat(seancesParSemaine = 4), lundi).first { it.type == TypeObjectif.SEANCES }
        assertEquals(4, choisi.cible)
        assertEquals("4 séances d'écriture", Jeu.libelle(choisi))
        assertEquals("Noter 2 idées", Jeu.libelle(Objectif("notes", TypeObjectif.NOTES, 2)))
    }
}
