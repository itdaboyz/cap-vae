package fr.capvae.logic

import fr.capvae.data.Etat

/**
 * La boutique de Pilou : chaque article se débloque à un niveau, puis s'achète avec des
 * gélules. Les gélules se gagnent en écrivant ; l'XP, elle, ne se dépense jamais.
 */
object Boutique {
    enum class Rayon(val titre: String) { Peau("Collection Pilou"), Tenue("Tenues"), Icone("Icône de l'appli"), Titre("Titres"), Fiche("Fiches de Pilou"), Option("Options") }

    data class Article(
        val id: String,
        val rayon: Rayon,
        val nom: String,
        val description: String,
        val niveau: Int,
        val prix: Int,
    )

    data class Peau(val id: String, val nom: String, val haut: String, val bas: String, val accessoire: String?, val clin: String, val niveau: Int, val prix: Int)

    val peaux = listOf(
        Peau("classique", "Pilou classique", "#F9A8D4", "#FFF7FB", null, "Le tout premier", 1, 0),
        Peau("paracetamol", "Paracétamol", "#2563EB", "#FDE047", null, "Bleu et jaune, le plus connu", 1, 50),
        Peau("ibuprofene", "Ibuprofène", "#F97316", "#FFFFFF", null, "Orange et blanc", 2, 80),
        Peau("phloroglucinol", "Phloroglucinol", "#F472B6", "#FBCFE8", null, "Rose bonbon, anti-spasmes", 2, 80),
        Peau("amoxicilline", "Amoxicilline", "#DC2626", "#FACC15", null, "La gélule rouge et jaune", 3, 120),
        Peau("vitamine_c", "Vitamine C", "#FB923C", "#FED7AA", null, "Effervescente !", 3, 120),
        Peau("melatonine", "Mélatonine", "#312E81", "#A5B4FC", null, "Pour les séances de nuit", 5, 150),
        Peau("fer", "Fer", "#9F1239", "#FDA4AF", null, "Pour tenir la distance", 6, 150),
        Peau("charbon", "Charbon", "#27272A", "#71717A", null, "Le côté obscur", 7, 180),
        Peau("omeprazole", "Oméprazole", "#A78BFA", "#F5D0FE", null, "Pour digérer le livret", 8, 180),
        Peau("sterile", "Pilou stérile", "#BAE6FD", "#F0F9FF", "charlotte", "Tenue de salle blanche complète", 9, 200),
        Peau("diplomee", "Pilou diplômée", "#FDE68A", "#FFFBEB", "diplome", "Le jour du jury", 12, 250),
    )

    fun peau(id: String) = peaux.firstOrNull { it.id == id } ?: peaux.first()

    data class Icone(val id: String, val nom: String, val fond: String, val peau: String?, val niveau: Int, val prix: Int)

    /** Icônes de l'appli sur le téléphone (une activity-alias chacune dans le manifeste). */
    val icones = listOf(
        Icone("boussole", "Boussole", "#DB2777", null, 1, 0),
        Icone("pilou", "Pilou rose", "#FCE7F3", "classique", 1, 150),
        Icone("paracetamol", "Pilou paracétamol", "#CCFBF1", "paracetamol", 3, 150),
        Icone("lavande", "Pilou lavande", "#EDE9FE", "classique", 5, 150),
        Icone("nuit", "Pilou de nuit", "#1E1B2E", "melatonine", 8, 200),
    )

    data class Fiche(val id: String, val titre: String, val resume: String, val niveau: Int, val prix: Int, val texte: String)

    val articles: List<Article> by lazy {
        peaux.map { Article("peau:${it.id}", Rayon.Peau, it.nom, it.clin, it.niveau, it.prix) } +
            listOf(
                Article("tenue:aucun", Rayon.Tenue, "Sans rien", "Pilou au naturel", 1, 0),
                Article("tenue:noeud", Rayon.Tenue, "Nœud rose", "Le nœud du début", 1, 0),
                Article("tenue:lunettes", Rayon.Tenue, "Lunettes", "Pour relire ses cadres", 1, 60),
                Article("tenue:noel", Rayon.Tenue, "Bonnet de Noël", "Ho ho ho", 1, 100),
                Article("tenue:charlotte", Rayon.Tenue, "Charlotte", "Hygiène avant tout", 2, 90),
                Article("tenue:fleur", Rayon.Tenue, "Fleur", "Un peu de douceur", 3, 120),
                Article("tenue:stetho", Rayon.Tenue, "Stéthoscope", "Pour faire sérieux", 4, 120),
                Article("tenue:couronne", Rayon.Tenue, "Couronne", "Reine du livret", 6, 200),
                Article("tenue:diplome", Rayon.Tenue, "Toque de diplômée", "Pour le grand jour", 10, 300),
            ) +
            icones.map { Article("icone:${it.id}", Rayon.Icone, it.nom, "Sur l'écran d'accueil du téléphone", it.niveau, it.prix) } +
            titres.map { (id, t) -> Article("titre:$id", Rayon.Titre, t.first, "Titre affiché sous ton prénom", t.second, t.third) } +
            fiches.map { Article("fiche:${it.id}", Rayon.Fiche, it.titre, it.resume, it.niveau, it.prix) } +
            listOf(Article("option:joker", Rayon.Option, "Joker de plus", "Sauve une semaine ratée (2 au plus en réserve)", 2, 150))
    }

    /** id -> (titre, niveau, prix) */
    val titres: Map<String, Triple<String, Int, Int>> = linkedMapOf(
        "debutante" to Triple("Plume débutante", 1, 0),
        "reine_stups" to Triple("Reine des stups", 2, 60),
        "fee_zac" to Triple("As du conditionnement", 3, 80),
        "assidue" to Triple("Plume assidue", 4, 0),
        "magicienne_dmi" to Triple("Magicienne des DMI", 5, 100),
        "cheffe_autoclave" to Triple("Cheffe de l'autoclave", 6, 100),
        "maitresse_sterile" to Triple("Maîtresse du stérile", 7, 120),
        "plume_or" to Triple("Plume d'or", 10, 200),
    )

    val fiches = listOf(
        Fiche(
            "situation", "Raconter une situation", "Le plan qui marche pour un exemple", 1, 100,
            """Un bon exemple, c'est une histoire vraie, précise, où l'on voit ce que TU as fait.

1. Le contexte en 2 lignes : où, quand, quel service, quel patient ou quelle demande (sans nom).
2. Ce qui était demandé et ce qui posait question.
3. Ce que tu as fait, étape par étape, avec des verbes d'action : j'ai vérifié, j'ai calculé, j'ai alerté…
4. Pourquoi tu l'as fait comme ça : la règle, la procédure, le risque évité.
5. Le résultat, et ce que tu en retiens.

Astuce : écris d'abord sans compter, puis coupe. Un premier jet de 2 000 caractères se réduit bien à 1 500.""",
        ),
        Fiche(
            "je", "Dire « je », pas « nous »", "Le jury veut savoir ce que tu as fait", 2, 80,
            """Dans une équipe, on dit souvent « on » ou « nous ». Dans le livret, le jury évalue TES compétences.

À la place de « nous avons vérifié la prescription », écris « j'ai vérifié la posologie et la compatibilité, puis j'ai demandé l'avis du pharmacien ».

Garde « nous » pour ce qui est vraiment collectif, et précise alors ton rôle à toi.""",
        ),
        Fiche(
            "verbes", "Les verbes d'action", "Pour montrer ce que tu sais faire", 3, 80,
            """Analyser, vérifier, contrôler, calculer, tracer, alerter, transmettre, préparer, reconstituer, étiqueter, libérer, stériliser, conditionner, ranger, commander, former, accompagner, évaluer, déclarer, proposer, rédiger, améliorer.

Évite « participer à » ou « aider à » quand c'est toi qui as fait : dis ce que tu as fait.""",
        ),
        Fiche(
            "couper", "Couper sans perdre le fond", "Tenir dans 1 500 caractères", 4, 100,
            """• Supprime les phrases d'introduction (« Dans cet exemple, je vais vous présenter… »).
• Explique les sigles la première fois, puis garde le sigle.
• Remplace les tournures longues : « afin de » → « pour », « au niveau de » → « pour » ou « dans ».
• Une idée par phrase. Les phrases de plus de 40 mots se coupent presque toujours en deux.
• Garde les détails techniques (dosage, contrôle, paramètre) : ce sont eux qui prouvent ta compétence.""",
        ),
        Fiche(
            "pieces", "Les pièces justificatives", "Ce qu'il faut joindre au livret", 5, 80,
            """Numérote chaque pièce et cite-la dans ton texte (« voir pièce 3 »).
Diplômes et attestations de formation, attestations d'employeur, fiches de poste, éventuellement des documents que tu as rédigés (procédure, mode opératoire) sans aucune donnée de patient.
Garde une copie de tout ce que tu envoies.""",
        ),
        Fiche(
            "jury", "Préparer l'entretien avec le jury", "Les questions qui reviennent souvent", 8, 150,
            """L'entretien dure 45 minutes au plus. Le jury part de ton livret : relis chaque exemple et prépare 2 minutes d'explication orale pour chacun.

Questions fréquentes :
• Pourquoi avez-vous choisi cet exemple ?
• Que feriez-vous différemment aujourd'hui ?
• Quelle réglementation s'applique ici ?
• Que se passe-t-il si cette étape est mal faite ?
• Comment travaillez-vous avec le pharmacien et les services ?

N'oublie pas ton AFGSU 2 en cours de validité le jour de l'entretien.""",
        ),
    )

    fun article(id: String) = articles.firstOrNull { it.id == id }

    // ---------- Gélules ----------

    /** Gélules gagnées depuis le début (calculées à partir de l'historique). */
    fun gagnees(etat: Etat): Int {
        var total = 0
        total += etat.seances.count { it.minutes >= 10 } * 10
        for (s in etat.semaines) {
            if (s.joker) continue
            total += s.objectifs.filter { Jeu.progression(etat, s, it).fait }.sumOf { if (it.bonus) 30 else 20 }
            if (Jeu.estValidee(etat, s)) total += 50
        }
        total += Badges.liste(etat).count { it.obtenu } * 30
        total += (Jeu.niveau(Jeu.xp(etat)).niveau - 1) * 50
        total += fr.capvae.model.Etapes.liste.count { Jeu.etapeFinie(etat, it) } * 100
        total += etat.jury.size.coerceAtMost(30) * 5
        return total
    }

    fun depensees(etat: Etat): Int =
        etat.achats.sumOf { article(it)?.prix ?: 0 } + etat.jokersAchetes * (article("option:joker")?.prix ?: 0)

    fun solde(etat: Etat): Int = gagnees(etat) - depensees(etat)

    /** Ce qu'on a sans l'acheter : les articles gratuits. */
    fun possede(etat: Etat, id: String): Boolean = id in etat.achats || (article(id)?.prix == 0 && debloque(etat, id))

    fun debloque(etat: Etat, id: String): Boolean = (article(id)?.niveau ?: 99) <= Jeu.niveau(Jeu.xp(etat)).niveau

    enum class Refus { Verrouille, PasAssez, DejaAchete, TropDeJokers }

    fun peutAcheter(etat: Etat, id: String): Refus? {
        val a = article(id) ?: return Refus.Verrouille
        if (!debloque(etat, id)) return Refus.Verrouille
        if (a.rayon == Rayon.Option) {
            if (Jeu.jokersDisponibles(etat) >= 2) return Refus.TropDeJokers
        } else if (possede(etat, id)) return Refus.DejaAchete
        if (solde(etat) < a.prix) return Refus.PasAssez
        return null
    }

    fun acheter(etat: Etat, id: String): Etat {
        if (peutAcheter(etat, id) != null) return etat
        val a = article(id)!!
        return if (a.rayon == Rayon.Option) etat.copy(jokersAchetes = etat.jokersAchetes + 1)
        else equiper(etat.copy(achats = etat.achats + id), id)
    }

    /** Porte ou utilise un article qu'on possède. */
    fun equiper(etat: Etat, id: String): Etat {
        if (!possede(etat, id)) return etat
        val (rayon, cle) = id.split(":", limit = 2).let { it[0] to it[1] }
        return when (rayon) {
            "peau" -> etat.copy(peau = cle, changementsTenue = etat.changementsTenue + 1)
            "tenue" -> etat.copy(tenue = cle, changementsTenue = etat.changementsTenue + 1)
            "icone" -> etat.copy(icone = cle)
            "titre" -> etat.copy(titre = cle)
            else -> etat
        }
    }

    /** Articles débloqués exactement à ce niveau (pour la fête du passage de niveau). */
    fun nouveautes(niveau: Int): List<Article> = articles.filter { it.niveau == niveau }

    fun titreDe(etat: Etat): String = titres[etat.titre]?.first ?: titres.values.first().first
}
