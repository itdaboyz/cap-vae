package fr.capvae.logic

import fr.capvae.data.BilanSemaine
import fr.capvae.data.Etat
import fr.capvae.data.EtatCadre
import fr.capvae.data.Objectif
import fr.capvae.data.Semaine
import fr.capvae.data.TypeObjectif
import fr.capvae.model.Cadre
import fr.capvae.model.MAX_CARACTERES
import fr.capvae.model.Referentiel
import fr.capvae.model.SEUIL_REDIGE
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Règles du jeu : objectifs, progression, XP, séries et badges. Tout est calculé à partir de l'état. */
object Jeu {
    var zone: ZoneId = ZoneId.systemDefault()

    fun lundi(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    fun jour(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun debutMs(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

    // ---------- Cadres ----------

    fun etatCadre(etat: Etat, id: String) = etat.cadres[id] ?: EtatCadre()

    fun estRedige(e: EtatCadre) = e.redigeManuel || e.caracteres >= SEUIL_REDIGE

    /** Cadres à remplir (hors compétences non exercées). */
    fun cadresApplicables(etat: Etat): List<Cadre> =
        Referentiel.cadres.filter { !etatCadre(etat, it.id).nonConcerne }

    // ---------- Entraînement au jury ----------
    /**
     * Prochaine question : d'abord celles « à revoir », puis les jamais vues, en commençant par les compétences
     * déjà rédigées (le jury interroge sur ce qui est écrit). Les compétences non exercées sont écartées.
     */
    fun questionSuivante(etat: Etat, aleatoire: kotlin.random.Random = kotlin.random.Random): fr.capvae.model.QuestionJury {
        val ok = fr.capvae.model.QuestionsJury.toutes.filter { q -> q.competence == null || !competenceNonExercee(etat, q.competence) }
        val redigees = Referentiel.competences.filter { c -> Referentiel.cadresDe(c).any { estRedige(etatCadre(etat, it.id)) } }.map { it.code }.toSet()
        val aRevoir = ok.filter { etat.jury[it.id] == 2 }
        val jamais = ok.filter { it.id !in etat.jury }
        val prioritaires = jamais.filter { it.competence == null || it.competence in redigees }
        val tas = when {
            aRevoir.isNotEmpty() && aleatoire.nextInt(3) == 0 -> aRevoir
            prioritaires.isNotEmpty() -> prioritaires
            jamais.isNotEmpty() -> jamais
            aRevoir.isNotEmpty() -> aRevoir
            else -> ok
        }
        return tas.random(aleatoire)
    }

    // ---------- Étapes après l'écriture ----------
    fun tachesFaites(etat: Etat, e: fr.capvae.model.Etape) = e.taches.count { it.id in etat.taches }
    fun etapeFinie(etat: Etat, e: fr.capvae.model.Etape) = e.taches.all { it.id in etat.taches }
    /** L'étape en cours : la première pas finie (null si tout est fini). */
    fun etapeEnCours(etat: Etat) = fr.capvae.model.Etapes.liste.firstOrNull { !etapeFinie(etat, it) }

    /** Coche ou décoche une tâche, et garde les anciens jalons (badges) en phase. */
    fun basculerTache(etat: Etat, id: String): Etat {
        val taches = if (id in etat.taches) etat.taches - id else etat.taches + id
        val jalons = etat.jalons.toMutableSet()
        fr.capvae.model.Etapes.taches.mapNotNull { t -> t.jalon?.let { t.id to it } }.forEach { (t, j) ->
            if (t in taches) jalons += j else jalons -= j
        }
        return etat.copy(taches = taches, jalons = jalons)
    }

    /** Anciennes installations : les jalons cochés deviennent des tâches. */
    fun migrerJalons(etat: Etat): Etat {
        if (etat.jalons.isEmpty() || etat.taches.isNotEmpty()) return etat
        val t = fr.capvae.model.Etapes.taches.filter { it.jalon != null && it.jalon in etat.jalons }.map { it.id }.toSet()
        return etat.copy(taches = t)
    }

    /** Part du livret rédigée (projet compris, compétences non exercées exclues), de 0 à 1. */
    fun progressionLivret(etat: Etat): Float {
        val n = cadresApplicables(etat).size
        return if (n == 0) 0f else cadresRediges(etat).size.toFloat() / n
    }

    fun cadresRediges(etat: Etat): List<Cadre> =
        cadresApplicables(etat).filter { estRedige(etatCadre(etat, it.id)) }

    fun cadresRestants(etat: Etat): List<Cadre> =
        cadresApplicables(etat).filter { !estRedige(etatCadre(etat, it.id)) }

    fun pourcentage(etat: Etat): Int {
        val total = cadresApplicables(etat).size
        return if (total == 0) 0 else (cadresRediges(etat).size * 100.0 / total).roundToInt()
    }

    fun progressionCadre(etat: Etat, id: String): Float {
        val e = etatCadre(etat, id)
        return if (estRedige(e)) 1f else (e.caracteres.toFloat() / SEUIL_REDIGE).coerceIn(0f, 1f)
    }

    /** Cadres restants, ceux déjà commencés d'abord (les plus avancés en tête), puis dans l'ordre du livret. */
    fun cadresAEcrire(etat: Etat): List<Cadre> =
        cadresRestants(etat).sortedWith(compareByDescending<Cadre> { etatCadre(etat, it.id).caracteres > 0 }
            .thenByDescending { etatCadre(etat, it.id).caracteres })

    fun competenceTerminee(etat: Etat, code: String): Boolean {
        val c = Referentiel.competence(code) ?: return false
        val cadres = Referentiel.cadresDe(c)
        return cadres.none { etatCadre(etat, it.id).nonConcerne } && cadres.all { estRedige(etatCadre(etat, it.id)) }
    }

    fun competenceNonExercee(etat: Etat, code: String): Boolean {
        val c = Referentiel.competence(code) ?: return false
        return Referentiel.cadresDe(c).all { etatCadre(etat, it.id).nonConcerne }
    }

    /** Cadres relus (objectif « Relire » coché). */
    fun cadresRelus(etat: Etat): Set<String> = etat.semaines.flatMap { s ->
        s.objectifs.filter { it.type == TypeObjectif.RELIRE && it.faitManuel }.mapNotNull { it.cadreId }
    }.toSet()

    data class Suggestion(val cadreId: String, val raison: String, val relire: Boolean = false)

    /** Trois idées pour la prochaine séance, selon ce qui est déjà fait. */
    fun suggestions(etat: Etat): List<Suggestion> {
        val liste = mutableListOf<Suggestion>()
        val restants = cadresRestants(etat)
        // 1. Finir le cadre le plus avancé.
        restants.filter { etatCadre(etat, it.id).caracteres > 0 }.maxByOrNull { etatCadre(etat, it.id).caracteres }?.let { c ->
            val e = etatCadre(etat, c.id)
            val resteQ = (c.questions.size - e.questions.size).coerceAtLeast(0)
            val domaine = c.competence?.domaine
            val dernier = domaine != null && restants.count { it.competence?.domaine == domaine } == 1
            val r = buildString {
                append("Déjà ${e.caracteres} caractères")
                if (e.questions.isNotEmpty()) append(", plus que $resteQ question${if (resteQ > 1) "s" else ""}")
                if (dernier) append(" : le finir boucle le domaine $domaine")
            }
            liste += Suggestion(c.id, r)
        }
        // 2. Un exemple imposé par le livret, pas encore commencé, sinon le prochain du livret.
        val pasCommences = restants.filter { etatCadre(etat, it.id).caracteres == 0 && it.id !in liste.map { s -> s.cadreId } }
        (pasCommences.firstOrNull { it.demande?.sous?.contains("imposé") == true } ?: pasCommences.firstOrNull())?.let { c ->
            liste += Suggestion(c.id, if (c.demande?.sous?.contains("imposé") == true) "Exemple imposé par le livret, pas encore commencé" else "Le prochain du livret, pas encore commencé")
        }
        // 3. Relire un cadre rédigé depuis longtemps.
        val relus = cadresRelus(etat)
        cadresRediges(etat).filter { it.id !in relus }.minByOrNull { etatCadre(etat, it.id).redigeLe ?: Long.MAX_VALUE }?.let { c ->
            val le = etatCadre(etat, c.id).redigeLe
            val semaines = le?.let { ChronoUnit.WEEKS.between(jour(it), LocalDate.now()) } ?: 0
            liste += Suggestion(c.id, if (semaines >= 1) "Rédigé il y a ${semaines} semaine${if (semaines > 1) "s" else ""}, jamais relu" else "Rédigé, pas encore relu", relire = true)
        }
        // Compléter avec les suivants si besoin.
        for (c in restants) {
            if (liste.size >= 3) break
            if (liste.none { it.cadreId == c.id }) liste += Suggestion(c.id, "À écrire")
        }
        return liste.take(3)
    }

    /** Le décor de Pilou du moment : la compétence sur laquelle elle travaille. */
    fun sceneDuMoment(etat: Etat, aujourdHui: LocalDate): String {
        val semaine = semaineCourante(etat, aujourdHui)
        val cadre = semaine?.objectifs?.firstOrNull { it.type == TypeObjectif.REDIGER && !progression(etat, semaine, it).fait }?.cadreId
            ?: etat.seances.lastOrNull()?.cadreId
            ?: cadresAEcrire(etat).firstOrNull()?.id
        val c = cadre?.let { Referentiel.cadre(it) }
        val heure = java.time.LocalTime.now().hour
        if (heure >= 23 || heure < 5) return "nuit"
        // Délivrance ou rien de précis : Pilou tourne sur ses postes débloqués, un par jour.
        val postes = POSTES.filter { posteDebloque(etat, it.first) }.map { it.first }
        if ((c == null || c.competence?.domaine == 1) && postes.isNotEmpty()) return postes[aujourdHui.dayOfYear % postes.size]
        return c?.competence?.scene ?: "projet"
    }

    /** Les postes de Pilou (paillasses de la PUI), débloqués au fil des séances. */
    val POSTES = listOf(
        Triple("commandes", "Commandes", 1),
        Triple("globale", "Dispensation globale", 5),
        Triple("controle", "Nominative contrôlée", 10),
        Triple("ehpad", "Dispensation EHPAD", 20),
        Triple("retrocession", "Rétrocession", 30),
    )

    fun posteDebloque(etat: Etat, id: String): Boolean {
        val seuil = POSTES.firstOrNull { it.first == id }?.third ?: return false
        return etat.seances.count { it.minutes >= 10 } >= seuil
    }

    data class SceneAlbum(val id: String, val nom: String, val groupe: String, val debloquee: Boolean, val condition: String)

    /** L'album « Pilou au travail » : une scène par compétence, plus quelques moments. */
    fun album(etat: Etat): List<SceneAlbum> {
        val noms = mapOf(
            "delivrance" to "À la délivrance", "conciliation" to "Bilan médicamenteux", "entretien" to "Éducation thérapeutique",
            "conditionnement" to "Aux préparations", "qualite" to "Analyses de contrôle", "dmi" to "Dispositifs stériles et implantables",
            "sterilisation" to "Stérilisation", "environnement" to "Environnement et équipements", "stocks" to "Flux et stocks",
            "transmissions" to "Transmission des informations", "formation" to "Tutorat", "recherche" to "Recherche et veille", "amelioration" to "Amélioration continue",
        )
        val l = mutableListOf(SceneAlbum("projet", "Rêve de diplôme", "Projet", estRedige(etatCadre(etat, "projet")), "Rédiger le projet professionnel"))
        for (c in Referentiel.competences) {
            val d = Referentiel.domaine(c.domaine)
            l += SceneAlbum(
                c.scene, noms[c.scene] ?: c.titre, "Domaine ${d.numero} · ${d.court}", competenceTerminee(etat, c.code),
                if (competenceNonExercee(etat, c.code)) "« Non » coché pour ${c.code}" else "Terminer ${c.code}",
            )
        }
        for ((id, nom, seuil) in POSTES) {
            l += SceneAlbum(id, nom, "Les postes", posteDebloque(etat, id), if (seuil == 1) "1re séance d'écriture" else "$seuil séances d'écriture")
        }
        val badges = Badges.liste(etat)
        l += SceneAlbum("zac", "En salle blanche", "Moments", estRedige(etatCadre(etat, "C4-2")), "Rédiger la reconstitution d'anticancéreux")
        l += SceneAlbum("radio", "Au plomb", "Moments", competenceTerminee(etat, "C4"), "Terminer C4 (radiopharmacie)")
        l += SceneAlbum("nuit", "Garde de nuit", "Moments", badges.any { it.id == "garde" && it.obtenu }, "Badge Garde de nuit")
        l += SceneAlbum("jury", "Devant le jury", "Moments", "jury" in etat.jalons, "Passer l'entretien avec le jury")
        return l
    }

    fun tropLong(etat: Etat): List<Cadre> =
        Referentiel.cadres.filter { etatCadre(etat, it.id).caracteres > MAX_CARACTERES }

    /** Applique une lecture du Word : met à jour les caractères et la date de rédaction. */
    fun appliquerLecture(
        etat: Etat,
        caracteres: Map<String, Int>,
        maintenant: Long,
        analyses: Map<String, fr.capvae.data.AnalyseCadre> = emptyMap(),
    ): Etat {
        val cadres = etat.cadres.toMutableMap()
        val exploits = etat.exploits.toMutableSet()
        for ((id, n) in caracteres) {
            val avant = cadres[id] ?: EtatCadre()
            if (avant.caracteres > 1700 && n in 1..MAX_CARACTERES) exploits += "ciseaux"
            if (avant.caracteres - n >= 300 && n > 0) exploits += "cure"
            val apres = avant.copy(caracteres = n)
            cadres[id] = if (estRedige(apres) && avant.redigeLe == null) apres.copy(redigeLe = maintenant)
            else if (!estRedige(apres)) apres.copy(redigeLe = null) else apres
        }
        val total = cadres.values.sumOf { it.caracteres }
        return etat.copy(
            cadres = cadres,
            lectures = (etat.lectures + fr.capvae.data.Lecture(maintenant, total, caracteres.size)).takeLast(400),
            analyse = if (analyses.isEmpty()) etat.analyse else analyses,
            exploits = exploits,
        )
    }

    // ---------- Semaines et objectifs ----------

    fun semaineCourante(etat: Etat, aujourdHui: LocalDate): Semaine? =
        etat.semaines.firstOrNull { it.debut == lundi(aujourdHui).toString() }

    /** Rythme conseillé : nombre de cadres à rédiger par semaine. */
    fun rythmeConseille(etat: Etat, aujourdHui: LocalDate): Int {
        val restants = cadresRestants(etat).size
        if (restants == 0) return 0
        val depot = etat.dateDepot?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (depot != null) {
            // On garde 2 semaines pour la relecture avant le dépôt.
            val semaines = (ChronoUnit.DAYS.between(aujourdHui, depot) / 7.0 - 2).coerceAtLeast(1.0)
            return ceil(restants / semaines).toInt().coerceIn(1, 4)
        }
        val il3Semaines = debutMs(lundi(aujourdHui).minusWeeks(3))
        val recents = etat.cadres.values.count { (it.redigeLe ?: 0) >= il3Semaines }
        return (recents / 3.0).roundToInt().coerceIn(1, 3)
    }

    fun semainesRestantes(etat: Etat, aujourdHui: LocalDate): Long? =
        etat.dateDepot?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.let { ChronoUnit.WEEKS.between(aujourdHui, it) }

    private val bonusIdees = listOf(
        "Envoyer un extrait à ton accompagnateur",
        "Relire une compétence du référentiel",
        "Rassembler 2 pièces justificatives",
        "Lire un exemple à voix haute",
    )

    /** Séances proposées quand elle n'a pas choisi son rythme dans les réglages. */
    fun seancesConseillees(etat: Etat, lundi: LocalDate): Int = (2 + rythmeConseille(etat, lundi)).coerceAtMost(5)

    /** Objectifs proposés pour une semaine. */
    fun suggerer(etat: Etat, lundi: LocalDate): List<Objectif> {
        val rythme = rythmeConseille(etat, lundi)
        val restants = cadresAEcrire(etat)
        val liste = mutableListOf<Objectif>()
        liste += Objectif("seances", TypeObjectif.SEANCES, cible = etat.seancesParSemaine ?: seancesConseillees(etat, lundi))
        restants.take(rythme).forEach { liste += Objectif("rediger-${it.id}", TypeObjectif.REDIGER, cadreId = it.id) }
        liste += Objectif("notes", TypeObjectif.NOTES, cible = 2)
        val aRelire = cadresRediges(etat).maxByOrNull { etatCadre(etat, it.id).redigeLe ?: 0 }
        if (aRelire != null) liste += Objectif("relire-${aRelire.id}", TypeObjectif.RELIRE, cadreId = aRelire.id)
        val idee = bonusIdees[(lundi.toEpochDay() / 7 % bonusIdees.size).toInt()]
        liste += Objectif("bonus", TypeObjectif.LIBRE, texte = idee, bonus = true)
        return liste
    }

    /** Crée la semaine en cours si besoin, et fige le bilan des semaines passées. */
    fun preparerSemaine(etat: Etat, aujourdHui: LocalDate): Etat {
        val debut = lundi(aujourdHui).toString()
        val semaines = etat.semaines.map { s ->
            if (s.bilan == null && s.debut < debut) {
                val faits = s.objectifs.filter { !it.bonus }.count { progression(etat, s, it).fait }
                val total = s.objectifs.count { !it.bonus }
                s.copy(bilan = BilanSemaine(validee = total > 0 && faits == total, faits = faits, total = total))
            } else s
        }.toMutableList()
        if (semaines.none { it.debut == debut }) {
            semaines += Semaine(debut, suggerer(etat, lundi(aujourdHui)))
        }
        return etat.copy(semaines = semaines.sortedBy { it.debut }.takeLast(156))
    }

    data class Progression(val actuel: Int, val cible: Int, val fait: Boolean, val detail: String)

    fun progression(etat: Etat, semaine: Semaine, o: Objectif): Progression {
        val debut = LocalDate.parse(semaine.debut)
        val du = debutMs(debut)
        val au = debutMs(debut.plusWeeks(1))
        return when (o.type) {
            TypeObjectif.SEANCES -> {
                val n = etat.seances.count { it.debut in du until au && it.minutes >= 20 }
                Progression(n.coerceAtMost(o.cible), o.cible, n >= o.cible, "$n/${o.cible}")
            }
            TypeObjectif.REDIGER -> {
                val e = etatCadre(etat, o.cadreId ?: "")
                val fait = estRedige(e) || o.faitManuel
                Progression(e.caracteres, MAX_CARACTERES, fait, "${e.caracteres}/$MAX_CARACTERES")
            }
            TypeObjectif.CARACTERES -> {
                val n = gainEntre(etat, du, au)
                Progression(n.coerceAtMost(o.cible), o.cible, n >= o.cible, "$n/${o.cible}")
            }
            TypeObjectif.NOTES -> {
                val n = etat.notes.count { it.date in du until au }
                Progression(n.coerceAtMost(o.cible), o.cible, n >= o.cible, "$n/${o.cible}")
            }
            TypeObjectif.RELIRE, TypeObjectif.LIBRE ->
                Progression(if (o.faitManuel) 1 else 0, 1, o.faitManuel, if (o.faitManuel) "fait" else "à faire")
        }
    }

    fun gainEntre(etat: Etat, du: Long, au: Long): Int {
        val avant = etat.lectures.lastOrNull { it.date < du }?.total
            ?: etat.lectures.firstOrNull { it.date in du until au }?.total ?: return 0
        val fin = etat.lectures.lastOrNull { it.date < au }?.total ?: return 0
        return (fin - avant).coerceAtLeast(0)
    }

    fun libelle(o: Objectif): String = when (o.type) {
        TypeObjectif.SEANCES -> if (o.cible == 1) "1 séance d'écriture" else "${o.cible} séances d'écriture"
        TypeObjectif.REDIGER -> "Rédiger ${Referentiel.cadre(o.cadreId ?: "")?.libelle ?: "un exemple"}"
        TypeObjectif.CARACTERES -> "Écrire ${o.cible} caractères"
        TypeObjectif.NOTES -> if (o.cible == 1) "Noter 1 idée" else "Noter ${o.cible} idées"
        TypeObjectif.RELIRE -> "Relire ${Referentiel.cadre(o.cadreId ?: "")?.libelle ?: "un exemple"}"
        TypeObjectif.LIBRE -> (if (o.bonus) "Défi bonus : " else "") + (o.texte ?: "")
    }

    fun xpObjectif(o: Objectif): Int = when {
        o.bonus -> 50
        o.type == TypeObjectif.REDIGER -> 40
        else -> 20
    }

    fun estValidee(etat: Etat, s: Semaine): Boolean {
        s.bilan?.let { return it.validee }
        val obligatoires = s.objectifs.filter { !it.bonus }
        return obligatoires.isNotEmpty() && obligatoires.all { progression(etat, s, it).fait }
    }

    // ---------- Séries et jokers ----------

    /** Série de semaines validées (un joker compte comme validée), jusqu'à la semaine en cours. */
    fun serie(etat: Etat, aujourdHui: LocalDate): Int {
        val parDebut = etat.semaines.associateBy { it.debut }
        var lundi = lundi(aujourdHui)
        var n = 0
        val courante = parDebut[lundi.toString()]
        if (courante != null && (estValidee(etat, courante) || courante.joker)) n++
        lundi = lundi.minusWeeks(1)
        while (true) {
            val s = parDebut[lundi.toString()] ?: break
            if (!(estValidee(etat, s) || s.joker)) break
            n++
            lundi = lundi.minusWeeks(1)
        }
        return n
    }

    fun meilleureSerie(etat: Etat): Int {
        var meilleure = 0
        var courante = 0
        var precedent: LocalDate? = null
        for (s in etat.semaines.sortedBy { it.debut }) {
            val d = LocalDate.parse(s.debut)
            val ok = estValidee(etat, s) || s.joker
            courante = if (ok && precedent != null && d == precedent.plusWeeks(1)) courante + 1 else if (ok) 1 else 0
            meilleure = maxOf(meilleure, courante)
            precedent = d
        }
        return meilleure
    }

    /** 1 joker au départ, puis 1 de plus toutes les 4 semaines validées ; 2 au maximum en réserve. */
    fun jokersDisponibles(etat: Etat): Int {
        val validees = etat.semaines.count { !it.joker && estValidee(etat, it) }
        val utilises = etat.semaines.count { it.joker }
        return (1 + validees / 4 + etat.jokersAchetes - utilises).coerceIn(0, 2)
    }

    // ---------- XP et niveaux ----------

    fun xp(etat: Etat): Int {
        var total = 0
        total += etat.seances.sumOf { (it.minutes * 0.8).roundToInt() }
        // Ce qui était déjà écrit avant l'appli compte dans la progression, pas dans l'XP.
        total += cadresRediges(etat).count { it.id !in etat.depart } * 100
        total += etat.notes.size * 10
        for (s in etat.semaines) {
            if (s.joker) continue
            total += s.objectifs.filter { progression(etat, s, it).fait }.sumOf { xpObjectif(it) }
            if (estValidee(etat, s)) total += 100
        }
        return total
    }

    data class Niveau(val niveau: Int, val xpDansNiveau: Int, val xpPourSuivant: Int)

    fun niveau(xp: Int): Niveau {
        var niveau = 1
        var reste = xp
        while (true) {
            val besoin = 150 + 50 * (niveau - 1)
            if (reste < besoin) return Niveau(niveau, reste, besoin)
            reste -= besoin
            niveau++
        }
    }

    // ---------- Bilan ----------

    data class Bilan(val debut: LocalDate, val validee: Boolean, val faits: Int, val total: Int, val minutes: Int, val cadres: Int)

    fun bilanSemaineDerniere(etat: Etat, aujourdHui: LocalDate): Bilan? {
        val debut = lundi(aujourdHui).minusWeeks(1)
        val s = etat.semaines.firstOrNull { it.debut == debut.toString() } ?: return null
        val du = debutMs(debut)
        val au = debutMs(debut.plusWeeks(1))
        val obligatoires = s.objectifs.filter { !it.bonus }
        return Bilan(
            debut = debut,
            validee = estValidee(etat, s) || s.joker,
            faits = s.bilan?.faits ?: obligatoires.count { progression(etat, s, it).fait },
            total = s.bilan?.total ?: obligatoires.size,
            minutes = etat.seances.filter { it.debut in du until au }.sumOf { it.minutes },
            cadres = etat.cadres.values.count { (it.redigeLe ?: -1) in du until au },
        )
    }

    /** Le créneau où elle écrit le plus (4 dernières semaines), par ex. « le mardi soir ». */
    fun meilleurMoment(etat: Etat, aujourdHui: LocalDate): String? {
        val depuis = debutMs(aujourdHui.minusWeeks(4))
        val recentes = etat.seances.filter { it.debut >= depuis }
        if (recentes.size < 3) return null
        val (jourSem, moment) = recentes.groupBy {
            val z = Instant.ofEpochMilli(it.debut).atZone(zone)
            z.dayOfWeek to when (z.hour) { in 5..11 -> "matin"; in 12..17 -> "après-midi"; else -> "soir" }
        }.maxBy { e -> e.value.sumOf { it.minutes } }.key
        val jours = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
        return "le ${jours[jourSem.value - 1]} $moment"
    }
}
