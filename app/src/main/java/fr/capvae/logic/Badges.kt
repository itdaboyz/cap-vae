package fr.capvae.logic

import fr.capvae.data.Etat
import fr.capvae.model.MAX_CARACTERES
import fr.capvae.model.Referentiel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Tous les badges, calculés à partir de l'état. */
object Badges {
    enum class Famille(val titre: String) {
        Livret("Livret"), Ecriture("Écriture"), Regularite("Régularité"), Fun("Fun"), Secret("Secrets"), Jalons("Jalons")
    }

    data class Badge(
        val id: String,
        val nom: String,
        /** Ce qu'il faut faire ; pour un badge secret, c'est l'indice. */
        val description: String,
        val famille: Famille,
        val obtenu: Boolean,
        /** Badge gagné en lisant le texte du livret Word. */
        val word: Boolean = false,
        /** Couleur de la gélule affichée (une peau de Pilou). */
        val peau: String = "classique",
    ) {
        val secret get() = famille == Famille.Secret
    }

    private fun heure(ms: Long): ZonedDateTime = Instant.ofEpochMilli(ms).atZone(Jeu.zone)

    /** Âge de la lune en jours (0 = nouvelle lune, ~14,8 = pleine lune). */
    fun ageLune(jour: LocalDate): Double {
        val reference = LocalDate.of(2000, 1, 6) // nouvelle lune du 6 janvier 2000
        val jours = ChronoUnit.DAYS.between(reference, jour) + 0.25
        val cycle = 29.530588853
        return ((jours % cycle) + cycle) % cycle
    }

    fun liste(etat: Etat): List<Badge> {
        val seances = etat.seances
        val minutes = seances.sumOf { it.minutes }
        val applicables = Jeu.cadresApplicables(etat)
        val rediges = Jeu.cadresRediges(etat)
        val parSemaine = seances.groupBy { Jeu.lundi(Jeu.jour(it.debut)) }
        val parJour = seances.groupBy { Jeu.jour(it.debut) }
        val analyses = etat.analyse.values
        val caracteres = etat.cadres.values.map { it.caracteres }
        val semainesTriees = etat.semaines.sortedBy { it.debut }
        val validee = { s: fr.capvae.data.Semaine -> Jeu.estValidee(etat, s) || s.joker }
        val relectures = etat.semaines.sumOf { s -> s.objectifs.count { it.type == fr.capvae.data.TypeObjectif.RELIRE && Jeu.progression(etat, s, it).fait } }

        fun domaineFini(n: Int): Boolean {
            val c = Referentiel.cadresDuDomaine(n).filter { !Jeu.etatCadre(etat, it.id).nonConcerne }
            return c.isNotEmpty() && c.all { Jeu.estRedige(Jeu.etatCadre(etat, it.id)) }
        }

        // Série sans joker.
        var sansJoker = 0
        var courant = 0
        var precedent: LocalDate? = null
        for (s in semainesTriees) {
            val d = LocalDate.parse(s.debut)
            val ok = !s.joker && Jeu.estValidee(etat, s)
            courant = if (ok && precedent != null && d == precedent.plusWeeks(1)) courant + 1 else if (ok) 1 else 0
            sansJoker = maxOf(sansJoker, courant)
            precedent = d
        }
        val retourEnForme = semainesTriees.zipWithNext().any { (a, b) -> a.bilan != null && !validee(a) && validee(b) && LocalDate.parse(b.debut) == LocalDate.parse(a.debut).plusWeeks(1) }
        val ecarts = seances.map { it.debut }.sorted().zipWithNext().any { (a, b) -> b - a >= 21L * 24 * 3600_000 }
        val ouverturesSansSeance = etat.ouvertures.groupBy { Jeu.lundi(Jeu.jour(it)) }.any { (lundi, l) -> l.size >= 5 && parSemaine[lundi].isNullOrEmpty() }
        val weekEnd = parJour.keys.any { it.dayOfWeek == DayOfWeek.SATURDAY && parJour.containsKey(it.plusDays(1)) }
        val debuts = analyses.map { it.debut }.filter { it.split(" ").size >= 4 }
        val toutesQuestions = Referentiel.cadres.any { c ->
            val e = Jeu.etatCadre(etat, c.id)
            !e.nonConcerne && e.questions.size >= c.questions.size
        }

        val L = Famille.Livret
        val E = Famille.Ecriture
        val R = Famille.Regularite
        val F = Famille.Fun
        val S = Famille.Secret
        val J = Famille.Jalons
        return listOf(
            Badge("projet", "Projet écrit", "Le projet professionnel est rédigé", L, Jeu.estRedige(Jeu.etatCadre(etat, "projet"))),
            Badge("domaine1", "Domaine 1", "Tous les exemples de la délivrance", L, domaineFini(1), peau = "paracetamol"),
            Badge("domaine2", "Domaine 2", "Tous les exemples des préparations", L, domaineFini(2), peau = "ibuprofene"),
            Badge("domaine3", "Domaine 3", "Tous les exemples des dispositifs stériles", L, domaineFini(3), peau = "sterile"),
            Badge("domaine4", "Domaine 4", "Tous les exemples du travail en équipe", L, domaineFini(4), peau = "amoxicilline"),
            Badge("domaine5", "Domaine 5", "Tous les exemples recherche et qualité", L, domaineFini(5), peau = "omeprazole"),
            Badge("questions", "Toutes les questions", "Un exemple qui répond à toutes les questions du livret", L, toutesQuestions, peau = "vitamine_c"),
            Badge("mi_parcours", "Mi-parcours", "La moitié des exemples rédigés", L, applicables.isNotEmpty() && rediges.size * 2 >= applicables.size),
            Badge("complet", "Livret complet", "Tous les exemples rédigés", L, applicables.isNotEmpty() && rediges.size == applicables.size, peau = "diplomee"),

            Badge("premier_pas", "Premier pas", "Ta première séance d'écriture", E, seances.isNotEmpty()),
            Badge("seances10", "10 séances", "10 séances d'écriture", E, seances.size >= 10, peau = "ibuprofene"),
            Badge("seances25", "25 séances", "25 séances d'écriture", E, seances.size >= 25, peau = "melatonine"),
            Badge("seances50", "50 séances", "50 séances d'écriture", E, seances.size >= 50, peau = "diplomee"),
            Badge("dix_heures", "10 h écrites", "10 heures de séances au total", E, minutes >= 600, peau = "paracetamol"),
            Badge("vingtcinq_heures", "25 h écrites", "25 heures de séances au total", E, minutes >= 1500, peau = "charbon"),
            Badge("marathon", "Marathon", "Une séance de 90 minutes ou plus", E, seances.any { it.minutes >= 90 }, peau = "fer"),
            Badge("pile", "Pile 1500", "Un cadre entre 1 490 et 1 500 caractères", E, caracteres.any { it in 1490..MAX_CARACTERES }, peau = "vitamine_c"),
            Badge("relectrice", "Relectrice", "5 relectures faites", E, relectures >= 5, peau = "omeprazole"),
            Badge("idees", "Boîte à idées", "10 idées de situations notées", E, etat.notes.size >= 10, peau = "phloroglucinol"),

            Badge("reguliere", "Régulière", "3 séances dans la même semaine", R, parSemaine.values.any { l -> l.count { it.minutes >= 20 } >= 3 }),
            Badge("serie3", "3 semaines", "3 semaines validées d'affilée", R, Jeu.meilleureSerie(etat) >= 3, peau = "ibuprofene"),
            Badge("serie5", "5 semaines", "5 semaines validées d'affilée", R, Jeu.meilleureSerie(etat) >= 5, peau = "amoxicilline"),
            Badge("serie10", "10 semaines", "10 semaines validées d'affilée", R, Jeu.meilleureSerie(etat) >= 10, peau = "diplomee"),
            Badge("sans_joker", "Sans filet", "8 semaines validées d'affilée sans joker", R, sansJoker >= 8, peau = "charbon"),
            Badge("retour", "Retour en forme", "Valider une semaine juste après une semaine ratée", R, retourEnForme, peau = "vitamine_c"),
            Badge("leve_tot", "Lève-tôt", "Une séance avant 8 h", R, seances.any { heure(it.debut).hour in 4..7 }, peau = "paracetamol"),
            Badge("dimanche", "Dimanche studieux", "Une séance un dimanche", R, seances.any { heure(it.debut).dayOfWeek == DayOfWeek.SUNDAY }),

            Badge("posologie", "Posologie respectée", "4 séances de 25 min dans la même semaine", F, parSemaine.values.any { l -> l.count { it.minutes in 24..26 } >= 4 }, peau = "paracetamol"),
            Badge("garde", "Garde de nuit", "Écrire après 23 h (puis dodo)", F, seances.any { heure(it.debut).hour == 23 || heure(it.debut).hour < 4 }, peau = "melatonine"),
            Badge("magistrale", "Préparation magistrale", "Une séance de 2 h d'affilée", F, seances.any { it.minutes >= 120 }, peau = "omeprazole"),
            Badge("palindrome", "Palindrome", "Un cadre à 1 001, 1 111, 1 221… caractères", F, caracteres.any { it in 1000..MAX_CARACTERES && it.toString() == it.toString().reversed() }, peau = "phloroglucinol"),
            Badge("peremption", "Date de péremption dépassée", "Revenir après 3 semaines sans écrire", F, ecarts, peau = "fer"),
            Badge("double", "Double dose", "Deux séances le même jour", F, parJour.values.any { it.size >= 2 }, peau = "amoxicilline"),
            Badge("lundi", "Lundi au soleil", "Une séance le lundi avant 9 h", F, seances.any { heure(it.debut).let { h -> h.dayOfWeek == DayOfWeek.MONDAY && h.hour in 4..8 } }, peau = "vitamine_c"),
            Badge("placebo", "Effet placebo", "Ouvrir l'appli 5 fois dans la semaine sans écrire", F, ouverturesSansSeance, peau = "charbon"),
            Badge("ciseaux", "Ciseaux d'or", "Repasser un cadre de plus de 1 700 à moins de 1 500 caractères", F, "ciseaux" in etat.exploits, peau = "sterile"),

            Badge("effervescente", "Effervescente", "Trois « ! », et ça pétille…", S, analyses.any { it.exclamations >= 3 }, word = true, peau = "vitamine_c"),
            Badge("narcisse", "Narcisse", "Quelqu'un se reconnaîtra dans le livret", S, analyses.any { it.prenom }, word = true, peau = "phloroglucinol"),
            Badge("malheureusement", "Malheureusement…", "Un mot triste, encore et encore", S, analyses.sumOf { it.malheureusement } >= 3, word = true, peau = "charbon"),
            Badge("sigles", "Soupe de sigles", "PUI, ZAC, DMI, MDS… (pense à les expliquer)", S, analyses.flatMap { it.sigles }.toSet().size >= 10, word = true, peau = "omeprazole"),
            Badge("copie", "Déjà-vu", "Deux cadres qui commencent pareil, tiens tiens", S, debuts.size != debuts.toSet().size, word = true, peau = "fer"),
            Badge("etc", "Et cætera", "« etc. » n'est pas une conclusion", S, analyses.sumOf { it.etc } >= 3, word = true, peau = "ibuprofene"),
            Badge("cure", "Cure minceur", "Un cadre qui maigrit de 300 caractères d'un coup", S, "cure" in etat.exploits, word = true, peau = "sterile"),
            Badge("cafe", "Pause café", "Une boisson chaude s'est glissée dans le livret", S, analyses.any { it.cafe }, word = true, peau = "charbon"),
            Badge("stups", "Stup' de chez stup", "Le même mot interdit dans 3 cadres", S, analyses.count { it.stupefiant } >= 3, word = true, peau = "melatonine"),
            Badge("je", "Je, moi, je", "Le jury veut savoir ce que TU as fait", S, analyses.sumOf { it.je } >= 20 && analyses.sumOf { it.je } > analyses.sumOf { it.nous }, word = true, peau = "diplomee"),
            Badge("fleuve", "Phrase fleuve", "Une phrase qui n'en finit pas…", S, analyses.any { it.motsPhraseMax > 60 }, word = true, peau = "paracetamol"),
            Badge("mot_long", "Mot à rallonge", "Un mot d'au moins 20 lettres", S, analyses.any { it.motLePlusLong >= 20 }, word = true, peau = "amoxicilline"),
            Badge("lune", "Lunatique", "La lune est pleine ce soir…", S, parJour.keys.any { ageLune(it) in 13.8..15.8 }, peau = "melatonine"),
            Badge("weekend", "Week-end à la PUI", "Samedi ET dimanche…", S, weekEnd, peau = "ibuprofene"),
            Badge("voeu", "Fais un vœu", "11:11, 12:34 ou 22:22…", S, seances.any { heure(it.debut).let { h -> (h.hour to h.minute) in setOf(11 to 11, 12 to 34, 22 to 22) } }, peau = "vitamine_c"),
            Badge("fashion", "Fashion week", "Pilou change de tenue un peu trop souvent", S, etat.changementsTenue >= 10, peau = "phloroglucinol"),
            Badge("vendredi13", "Vendredi 13", "Un vendredi pas comme les autres", S, parJour.keys.any { it.dayOfWeek == DayOfWeek.FRIDAY && it.dayOfMonth == 13 }, peau = "charbon"),
            Badge("hors_amm", "Hors AMM", "Les fêtes, c'est sacré… ou pas", S, parJour.keys.any { (it.monthValue == 12 && it.dayOfMonth in setOf(24, 25, 31)) || (it.monthValue == 1 && it.dayOfMonth == 1) }, peau = "amoxicilline"),

            Badge("pieces", "Pièces prêtes", "Les pièces justificatives sont numérotées", J, "pieces" in etat.jalons),
            Badge("relu", "Relu", "Relecture avec l'accompagnateur faite", J, "relu" in etat.jalons, peau = "omeprazole"),
            Badge("depose", "Livret déposé", "Le livret 2 est déposé", J, "depose" in etat.jalons, peau = "paracetamol"),
            Badge("jury", "Devant le jury", "L'entretien avec le jury est passé", J, "jury" in etat.jalons, peau = "fer"),
            Badge("diplomee", "Diplômée", "Le diplôme est obtenu", J, "diplomee" in etat.jalons, peau = "diplomee"),
        )
    }
}
