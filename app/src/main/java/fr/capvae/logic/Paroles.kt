package fr.capvae.logic

import fr.capvae.data.Etat
import fr.capvae.model.Referentiel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Ce que dit Pilou : il félicite, motive, et donne un coup de pouce selon la situation. */
object Paroles {
    private fun choisir(options: List<String>, graine: Long): String = options[((graine % options.size) + options.size).toInt() % options.size]

    /** La bulle de Pilou sur l'écran « Ma semaine ». */
    fun accueil(etat: Etat, aujourdHui: LocalDate, heure: LocalTime = LocalTime.now()): String {
        val semaine = Jeu.semaineCourante(etat, aujourdHui)
        val obligatoires = semaine?.objectifs?.filter { !it.bonus }.orEmpty()
        val faits = if (semaine == null) 0 else obligatoires.count { Jeu.progression(etat, semaine, it).fait }
        val validee = semaine != null && (Jeu.estValidee(etat, semaine) || semaine.joker)
        val graine = aujourdHui.toEpochDay()
        val derniere = etat.seances.maxOfOrNull { it.debut }
        val joursSans = derniere?.let { java.time.temporal.ChronoUnit.DAYS.between(Jeu.jour(it), aujourdHui) }
        val prochain = semaine?.objectifs?.firstOrNull { it.type == fr.capvae.data.TypeObjectif.REDIGER && !Jeu.progression(etat, semaine, it).fait }
            ?.cadreId?.let { Referentiel.cadre(it) }

        if (heure.hour >= 23 || heure.hour < 5) return choisir(listOf(
            "Il est tard… Une petite séance et au lit, promis ?",
            "Garde de nuit ? Je prépare la tisane.",
        ), graine)
        if (Jeu.cadresApplicables(etat).isNotEmpty() && Jeu.cadresRestants(etat).isEmpty()) return "Tout est rédigé ! Maintenant, on relit et on prépare le jury."
        if (joursSans != null && joursSans >= 14) return "Tu m'as manqué ! On reprend doucement, 15 minutes suffisent."
        if (validee) return choisir(listOf(
            "Semaine validée ! Je suis trop fier de toi.",
            "Objectifs bouclés, tu gères ! Le reste, c'est du bonus.",
            "Semaine dans la poche. On s'offre une tenue à la boutique ?",
        ), graine)
        return when (aujourdHui.dayOfWeek) {
            DayOfWeek.MONDAY -> prochain?.let { "Nouvelle semaine ! On attaque ${it.libelle} ?" } ?: "Nouvelle semaine ! Trois petits objectifs et c'est gagné."
            DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> if (faits < obligatoires.size) "Encore ${obligatoires.size - faits} objectif${if (obligatoires.size - faits > 1) "s" else ""} pour valider la semaine. Une séance ce week-end ?"
            else "Week-end tranquille, la semaine est en bonne voie."
            else -> when {
                faits == 0 && prochain != null -> "Cette semaine, c'est ${prochain.nomCourt.lowercase()}. Je mets ma blouse !"
                faits * 2 >= obligatoires.size -> choisir(listOf("Déjà $faits sur ${obligatoires.size}, continue comme ça !", "Ça avance bien ! Encore un petit effort."), graine)
                else -> choisir(listOf(
                    "25 minutes aujourd'hui ? Je lance le chrono quand tu veux.",
                    "Un exemple, c'est une histoire vraie. Raconte-la comme à une collègue.",
                    "Pense à dire « je » : le jury veut savoir ce que TU as fait.",
                ), graine)
            }
        }
    }

    /** Ce que dit Pilou à la fin d'une séance. */
    fun finSeance(minutes: Int, gainCaracteres: Int, cadre: String?, graine: Long): String {
        val debut = when {
            minutes >= 60 -> "Une heure d'écriture, quelle endurance !"
            minutes >= 20 -> "$minutes minutes, bravo !"
            minutes >= 1 -> "Chaque minute compte !"
            else -> "Même courte, une séance garde le rythme."
        }
        val milieu = when {
            gainCaracteres >= 300 -> " +$gainCaracteres caractères, ça prend forme !"
            gainCaracteres > 0 -> " +$gainCaracteres caractères de plus."
            else -> ""
        }
        val fin = choisir(listOf(" Je suis trop fier de toi !", " On continue comme ça !", " Pense à bien enregistrer ton Word.", " Le jury n'a qu'à bien se tenir !"), graine)
        return debut + milieu + (cadre?.let { "" } ?: "") + fin
    }

    fun notifLundi(serie: Int): Pair<String, String> =
        "Pilou : nouvelle semaine !" to (if (serie > 0) "Ta série en est à $serie semaine${if (serie > 1) "s" else ""}. Trois petits objectifs t'attendent, on commence par 25 minutes ?"
        else "Trois petits objectifs t'attendent. On commence par 25 minutes ?")

    fun notifJeudi(faits: Int, total: Int): Pair<String, String> =
        "Pilou : on fait le point ?" to "Pas de panique, $faits sur $total. Une séance ce soir et on est dans les clous. Je prépare le café !"

    fun notifDimanche(reste: Int, serie: Int, joker: Boolean): Pair<String, String> =
        (if (serie > 0) "Pilou : ta série de $serie semaine${if (serie > 1) "s" else ""} est en danger !" else "Pilou : dernier jour de la semaine") to
            ("Il reste $reste objectif${if (reste > 1) "s" else ""} pour valider la semaine." + if (joker) " Sinon, j'ai un joker pour toi." else "")

    fun notifFinSeance(): Pair<String, String> = "Pilou : séance terminée !" to "Bravo ! Ouvre Cap VAE pour enregistrer ta séance."
}
