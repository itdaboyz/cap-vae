package fr.capvae.model

/**
 * Les étapes après l'écriture, dans l'ordre : finaliser, rassembler les pièces, déposer, préparer le jury.
 * Chaque tâche peut porter une date (dépôt, jury…) ou une note (qui a relu…).
 */
data class Tache(
    val id: String,
    val titre: String,
    val aide: String,
    val date: String? = null,      // libellé du champ date, si la tâche en a une
    val note: String? = null,      // libellé du champ texte, si la tâche en a un
    val jalon: String? = null,     // ancien jalon équivalent (badges)
)

data class Etape(val numero: Int, val titre: String, val court: String, val resume: String, val scene: String, val parole: String, val taches: List<Tache>)

object Etapes {
    val liste = listOf(
        Etape(
            1, "Finaliser le livret", "Finaliser", "Relire, faire relire, compléter les rubriques", "qualite",
            "Dernière ligne droite ! Je sors ma loupe.",
            listOf(
                Tache("relire_exemples", "Relire chaque exemple", "« Je » plutôt que « nous », des faits concrets, 1 500 caractères au plus"),
                Tache("questions", "Vérifier les questions du livret", "Chaque question officielle trouve sa réponse dans ton texte"),
                Tache("tableaux", "Remplir les rubriques du début", "Vos expériences professionnelles, vos expériences personnelles, votre parcours de formation"),
                Tache("projet", "Relire le projet professionnel", "Il ouvre le livret : c'est la première chose que lit le jury"),
                Tache("faire_relire", "Faire relire", "Collègue, cadre ou accompagnateur VAE", date = "Relu le", note = "Relu par", jalon = "relu"),
                Tache("corrections", "Corriger après la relecture", "Reprends les remarques une par une"),
            ),
        ),
        Etape(
            2, "Rassembler les pièces", "Pièces", "La liste exacte est dans ta notification de recevabilité", "stocks",
            "On range tout bien dans la pochette, comme à la réserve.",
            listOf(
                Tache("liste_pieces", "Relire la liste des pièces demandées", "Elle figure dans ta notification de recevabilité"),
                Tache("attestations", "Attestations d'emploi ou de stage", "Avec les fonctions et les périodes"),
                Tache("afgsu", "AFGSU de niveau 2", "Elle doit être valide le jour du jury", date = "Valide jusqu'au"),
                Tache("diplomes", "Diplômes et attestations de formation", "Copies lisibles"),
                Tache("numeroter", "Numéroter les pièces justificatives", "Et remplir le récapitulatif de vos pièces justificatives", jalon = "pieces"),
            ),
        ),
        Etape(
            3, "Déposer sur l'espace ASP", "Dépôt", "Avant la date limite de ta session", "projet",
            "Grand jour ! On vérifie tout deux fois, comme une double validation.",
            listOf(
                Tache("date_limite", "Noter la date limite de dépôt", "Elle est dans le calendrier de ta notification", date = "Date limite"),
                Tache("format", "Vérifier le format demandé", "Nom du fichier, Word ou PDF, taille"),
                Tache("deposer", "Restituer le livret et les pièces", "Dans ton espace numérique de l'ASP", date = "Déposé le", jalon = "depose"),
                Tache("accuse", "Garder l'accusé de réception", "Une capture ou le courriel suffit"),
            ),
        ),
        Etape(
            4, "Préparer l'entretien avec le jury", "Jury", "Entretien de 45 minutes au plus avec deux membres du jury", "jury",
            "Je joue le jury quand tu veux. Va dans le carnet !",
            listOf(
                Tache("convocation", "Convocation reçue", "Date, heure et lieu de l'entretien", date = "Entretien le"),
                Tache("relire_livret", "Relire tout ton livret", "Le jury te questionne sur ce que tu as écrit"),
                Tache("entrainement", "S'entraîner avec le carnet", "Au moins 10 questions travaillées"),
                Tache("afgsu_jour", "AFGSU 2 valide ce jour-là", "Sinon, prévois le recyclage à temps"),
                Tache("jury_passe", "Entretien passé", "Bravo, le plus dur est fait", jalon = "jury"),
                Tache("resultat", "Diplôme obtenu", "Préparatrice en pharmacie hospitalière !", jalon = "diplomee"),
            ),
        ),
    )

    val taches: List<Tache> get() = liste.flatMap { it.taches }
    fun tache(id: String) = taches.firstOrNull { it.id == id }
    fun etapeDe(tacheId: String) = liste.first { e -> e.taches.any { it.id == tacheId } }
}
