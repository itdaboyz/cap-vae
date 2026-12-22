package fr.capvae.data

import kotlinx.serialization.Serializable

@Serializable
data class EtatCadre(
    val caracteres: Int = 0,
    /** Marqué rédigé à la main (si la lecture du Word ne suffit pas). */
    val redigeManuel: Boolean = false,
    /** Compétence non exercée : la candidate coche « Non » dans le livret. */
    val nonConcerne: Boolean = false,
    /** Date (ms) à laquelle le cadre est passé « rédigé ». */
    val redigeLe: Long? = null,
    /** Questions du livret cochées comme traitées (indices). */
    val questions: Set<Int> = emptySet(),
)

/** Ce que l'appli retient du texte d'un cadre (pour les badges lus dans le Word). Le texte lui-même n'est pas gardé. */
@Serializable
data class AnalyseCadre(
    val je: Int = 0,
    val nous: Int = 0,
    val malheureusement: Int = 0,
    val etc: Int = 0,
    val exclamations: Int = 0,
    val sigles: Set<String> = emptySet(),
    val motsPhraseMax: Int = 0,
    val motLePlusLong: Int = 0,
    val stupefiant: Boolean = false,
    val cafe: Boolean = false,
    val prenom: Boolean = false,
    /** Les premiers mots, pour repérer deux cadres qui commencent pareil. */
    val debut: String = "",
)

@Serializable
data class Seance(
    val debut: Long,
    val minutes: Int,
    val cadreId: String? = null,
    val ressenti: String? = null,
    val gainCaracteres: Int = 0,
)

@Serializable
data class Note(val id: Long, val date: Long, val competence: String? = null, val texte: String)

@Serializable
enum class TypeObjectif { SEANCES, REDIGER, CARACTERES, NOTES, RELIRE, LIBRE }

@Serializable
data class Objectif(
    val id: String,
    val type: TypeObjectif,
    val cible: Int = 1,
    val cadreId: String? = null,
    val texte: String? = null,
    val faitManuel: Boolean = false,
    val bonus: Boolean = false,
)

@Serializable
data class BilanSemaine(val validee: Boolean, val faits: Int, val total: Int)

@Serializable
data class Semaine(
    /** Lundi de la semaine, au format AAAA-MM-JJ. */
    val debut: String,
    val objectifs: List<Objectif>,
    val joker: Boolean = false,
    /** Figé quand la semaine est terminée. */
    val bilan: BilanSemaine? = null,
)

@Serializable
data class SeanceEnCours(
    val debut: Long,
    /** null = séance libre, sans durée. */
    val dureeMin: Int?,
    val cadreId: String?,
    val pauseDepuis: Long? = null,
    val pauseCumulMs: Long = 0,
    val question: Int = 0,
)

@Serializable
data class Lecture(val date: Long, val total: Int, val reperes: Int)

@Serializable
data class Etat(
    val prenom: String = "",
    val dateDepot: String? = null,
    val docUri: String? = null,
    val docNom: String? = null,
    val cadres: Map<String, EtatCadre> = emptyMap(),
    val seances: List<Seance> = emptyList(),
    val notes: List<Note> = emptyList(),
    val semaines: List<Semaine> = emptyList(),
    val enCours: SeanceEnCours? = null,
    val lectures: List<Lecture> = emptyList(),
    /** Étapes déclarées à la main : "depose", "diplomee". */
    val jalons: Set<String> = emptySet(),
    /** Tâches des étapes après l'écriture (voir model/Etapes), avec leurs dates et notes. */
    val taches: Set<String> = emptySet(),
    val datesTaches: Map<String, String> = emptyMap(),
    val notesTaches: Map<String, String> = emptyMap(),
    /** Entraînement au jury : question → 1 (à l'aise) ou 2 (à revoir). */
    val jury: Map<String, Int> = emptyMap(),
    val rappelsActifs: Boolean = true,
    val rappelHeure: Int = 19,
    /** Durée habituelle d'une séance en minutes (0 = libre). */
    val dureeHabituelle: Int = 25,
    /** Séances visées par semaine (null = l'appli propose selon le rythme). */
    val seancesParSemaine: Int? = null,
    /** Jour où elle écrit le plus (1 = lundi … 7 = dimanche) : Pilou relance la veille. */
    val jourEcriture: Int = 5,
    /** Notification quand une nouvelle version sort. */
    val notifVersions: Boolean = true,
    val dernierControleMaj: Long = 0,
    val accueilFait: Boolean = false,
    /** Cadres déjà rédigés avant de commencer avec l'appli : ils comptent dans la progression, pas dans l'XP. */
    val depart: Set<String> = emptySet(),
    val departFait: Boolean = false,
    // ---------- Pilou et la boutique ----------
    val achats: Set<String> = emptySet(),
    val jokersAchetes: Int = 0,
    val peau: String = "classique",
    /** Petites vibrations quand Pilou parle. */
    val vibrations: Boolean = true,
    val tenue: String = "noeud",
    val icone: String = "boussole",
    val titre: String = "debutante",
    val changementsTenue: Int = 0,
    /** Dernières ouvertures de l'appli (badge secret). */
    val ouvertures: List<Long> = emptyList(),
    /** Dernier niveau fêté (0 = pas encore initialisé). */
    val niveauVu: Int = 0,
    /** Badges déjà annoncés (null = pas encore initialisé). */
    val badgesVus: Set<String>? = null,
    val analyse: Map<String, AnalyseCadre> = emptyMap(),
    /** Évènements ponctuels qui débloquent des badges (cadre raccourci, etc.). */
    val exploits: Set<String> = emptySet(),
)
