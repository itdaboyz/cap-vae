package fr.capvae.model

/**
 * Structure du dossier de validation (livret 2) du DE de préparateur en pharmacie
 * hospitalière (modèle ASP 0638, juillet 2025, arrêté du 31 juillet 2024) : un projet,
 * puis 5 domaines et 13 compétences. Chaque compétence commence par une question
 * Oui / Non, puis demande 1 à 3 exemples de 1 500 caractères maximum, avec une consigne
 * et des questions auxquelles chaque exemple doit répondre.
 */
const val MAX_CARACTERES = 1500

/** Seuil à partir duquel un cadre compte comme rédigé (sauf marquage manuel). */
const val SEUIL_REDIGE = 900

data class Domaine(val numero: Int, val titre: String, val court: String)

/** Un exemple demandé : son nom court et ce qu'il doit contenir. */
data class ExempleDemande(val nom: String, val sous: String)

data class Competence(
    val code: String,
    val domaine: Int,
    val titre: String,
    /** La question « Avez-vous… ? » à laquelle on répond Oui ou Non dans le livret. */
    val question: String,
    /** Consigne du livret pour le choix des exemples. */
    val consigne: String,
    val exemples: List<ExempleDemande>,
    /** Questions du livret auxquelles chaque exemple doit répondre. */
    val questions: List<String>,
    /** Décor de Pilou débloqué quand la compétence est terminée. */
    val scene: String,
) {
    val nbExemples get() = exemples.size
}

/** Un cadre à remplir dans le livret : le projet ou un exemple d'une compétence. */
data class Cadre(val id: String, val competence: Competence?, val numero: Int) {
    val demande: ExempleDemande? get() = competence?.exemples?.getOrNull(numero - 1)

    /** Nom complet, par ex. « C4 · Exemple 1 · Préparation radiopharmaceutique ». */
    val libelle: String
        get() = when {
            competence == null -> "Projet professionnel"
            else -> "${competence.code} · ${nomCourt}"
        }

    /** Nom sans la compétence, par ex. « Exemple 1 · Préparation radiopharmaceutique ». */
    val nomCourt: String
        get() = when {
            competence == null -> "Projet professionnel"
            competence.nbExemples == 1 -> "Exemple · ${demande?.nom}"
            else -> "Exemple $numero · ${demande?.nom}"
        }

    val questions: List<String> get() = competence?.questions ?: Referentiel.questionsProjet
    val consigne: String get() = competence?.consigne ?: Referentiel.consigneProjet
}

private const val ACQUIS = "Quelles compétences et/ou connaissances avez-vous mobilisées ou acquises ?"

object Referentiel {
    val domaines = listOf(
        Domaine(1, "Délivrer des produits de santé après analyse des ordonnances ou des demandes", "Délivrance"),
        Domaine(2, "Réaliser des préparations dans un cadre hospitalier", "Préparations"),
        Domaine(3, "Mettre à disposition des dispositifs médicaux stériles et implantables", "Dispositifs stériles"),
        Domaine(4, "Travailler au sein d'une équipe pluri professionnelle", "Travail en équipe"),
        Domaine(5, "Mettre en œuvre des travaux de recherche et des actions de développement de compétences", "Recherche et qualité"),
    )

    val consigneProjet = "Synthétise en 1 500 caractères maximum ton projet professionnel et les raisons qui motivent ta demande de VAE pour le DE de préparateur en pharmacie hospitalière. Le jury doit comprendre pourquoi tu fais cette démarche."
    val questionsProjet = listOf(
        "Quel est ton projet professionnel ?",
        "Quelles raisons motivent ta demande de VAE ?",
        "Qu'est-ce que le diplôme va changer pour toi et pour ton travail ?",
        "En quoi ton parcours t'a menée vers la pharmacie hospitalière ?",
    )

    val competences = listOf(
        Competence(
            "C1", 1, "Délivrer des produits de santé après analyse des ordonnances ou des demandes",
            "Avez-vous réalisé la délivrance de produits de santé au sein d'une pharmacie à usage intérieur (PUI) ?",
            "Deux exemples où l'analyse de la prescription a été complexe ou avec des anomalies. Au moins un doit porter sur un produit de santé à statut particulier (stupéfiant, MDS…).",
            listOf(
                ExempleDemande("Analyse de prescription complexe", "Anomalies identifiées, le cas échéant"),
                ExempleDemande("Produit de santé à statut particulier", "Un des deux exemples au moins"),
            ),
            listOf(
                "Décrivez la prescription et ses caractéristiques. De quel type de médicament s'agissait-il ?",
                "Comment avez-vous analysé la prescription ? Décrivez votre démarche en détail (vérifications réalisées et manière de les réaliser), justifiez-la point par point. Quels outils avez-vous utilisés ?",
                "Avez-vous observé une anomalie ? Quelle en était la cause ? Quelles mesures avez-vous prises ?",
                "À quoi êtes-vous attentive lors de la préparation et la délivrance de produits de santé ?",
                "Avez-vous été confrontée à des non-conformités ? Pourquoi ? Comment avez-vous réagi ? Quelles actions correctives ?",
                "Quelles actions avez-vous réalisées pour assurer le suivi et la traçabilité des produits de santé ?",
                "Quelles informations avez-vous transmises aux personnes soignées, aux utilisateurs ou aux aidants ? Pour quels objectifs ?",
                ACQUIS,
            ),
            "delivrance",
        ),
        Competence(
            "C2", 1, "Réaliser des bilans médicamenteux dans le cadre de la conciliation médicamenteuse",
            "Avez-vous réalisé des bilans médicamenteux dans le cadre de la conciliation médicamenteuse ?",
            "Un exemple de bilan médicamenteux que vous avez réalisé.",
            listOf(ExempleDemande("Bilan médicamenteux", "Dans le cadre de la conciliation médicamenteuse")),
            listOf(
                "Quelles informations avez-vous recueillies auprès des personnes soignées et des professionnels pour vérifier l'éligibilité au bilan ou au plan de prise personnalisé ?",
                "Comment avez-vous recueilli et tracé les informations ?",
                "Comment avez-vous réalisé le bilan médicamenteux ou le plan de prise ? Quelles méthodes ? À quoi étiez-vous vigilante ?",
                ACQUIS,
            ),
            "conciliation",
        ),
        Competence(
            "C3", 1, "Conduire des entretiens ciblés de prévention, d'information et d'actions d'éducation thérapeutique",
            "Avez-vous conduit des entretiens de prévention, d'information et d'éducation thérapeutique (bon usage, observance) ?",
            "Deux exemples d'entretiens de prévention, d'information ou d'éducation thérapeutique. Au moins un doit porter sur une action d'éducation thérapeutique.",
            listOf(
                ExempleDemande("Entretien de prévention ou d'information", "Bon usage, observance du traitement"),
                ExempleDemande("Éducation thérapeutique", "Un des deux exemples au moins"),
            ),
            listOf(
                "Quelles méthodes avez-vous utilisées pour conduire l'entretien auprès de la personne soignée, de ses aidants ou des professionnels ?",
                "À quoi étiez-vous vigilante ?",
                "Quelles informations ou recommandations avez-vous formulées ?",
                ACQUIS,
            ),
            "entretien",
        ),
        Competence(
            "C4", 2, "Réaliser des préparations au sein de la PUI et des préparations radiopharmaceutiques",
            "Avez-vous réalisé des préparations au sein de la PUI, dont des préparations radiopharmaceutiques ?",
            "Trois exemples de préparations en PUI : un sur des médicaments radiopharmaceutiques, un sur une reconstitution d'anticancéreux. Montrez comment vous tenez compte de la réglementation, de l'hygiène, de la sécurité et de la radioprotection.",
            listOf(
                ExempleDemande("Préparation radiopharmaceutique", "Exemple imposé par le livret"),
                ExempleDemande("Reconstitution d'anticancéreux", "Exemple imposé par le livret"),
                ExempleDemande("Préparation au sein de la PUI", "Au choix : ton activité courante compte"),
            ),
            listOf(
                "Décrivez la prescription : type de produit, caractéristiques, indications, composants et leur rôle.",
                "Quelles informations avez-vous recherchées avant la préparation ? Comment avez-vous calculé le dosage (détaillez) ou l'activité radioactive ?",
                "Expliquez les étapes de la préparation : paramètres, résultats attendus, points critiques et risques de chaque étape.",
                "Comment réalisez-vous ces étapes : espace de travail, flux, équipements, réglages, contrôles, règles d'hygiène, de sécurité et d'environnement ?",
                "Quelles précautions particulières avez-vous prises tout au long de la préparation (tenue, gestuelle…) ?",
                "Avez-vous coordonné des collègues ou des sous-traitants ? Qu'avez-vous vérifié ?",
                "Avez-vous été confrontée à un incident, une exposition ou une contamination ? Quelles mesures ? Quels protocoles ?",
                "Décrivez les opérations réalisées en fin de préparation.",
                ACQUIS,
            ),
            "conditionnement",
        ),
        Competence(
            "C5", 2, "Réaliser des analyses adaptées pour contrôler la qualité des produits",
            "Avez-vous réalisé des analyses adaptées (physico-chimiques, biologiques, microbiologiques, de radioactivité) pour contrôler la qualité des produits ?",
            "Pour chacun des trois exemples de C4, décrivez les analyses de contrôle de la qualité des produits (physico-chimiques, biologiques, microbiologiques, de radioactivité).",
            listOf(
                ExempleDemande("Contrôles de la préparation radiopharmaceutique", "Même préparation que C4 · Exemple 1"),
                ExempleDemande("Contrôles de la reconstitution d'anticancéreux", "Même préparation que C4 · Exemple 2"),
                ExempleDemande("Contrôles de la préparation au sein de la PUI", "Même préparation que C4 · Exemple 3"),
            ),
            listOf(
                "Quels contrôles et vérifications préalables avant les analyses ? Des non-conformités ? Quelles mesures correctives ou préventives ?",
                "Quels contrôles sur les matières premières et les produits fabriqués ? À quelles étapes ? Avec quels équipements ?",
                "Sur quels supports avez-vous enregistré les résultats ? À quoi avez-vous été vigilante ?",
                "Avez-vous identifié des non-conformités ? Avez-vous dû rectifier des opérations de production ? Expliquez votre démarche.",
                ACQUIS,
            ),
            "qualite",
        ),
        Competence(
            "C6", 3, "Mettre à disposition des dispositifs médicaux stériles et implantables",
            "Avez-vous réalisé la préparation et la délivrance des dispositifs médicaux stériles et implantables ?",
            "Deux exemples : l'analyse d'une demande de dispositifs médicaux stériles (avec anomalies le cas échéant), et un dispositif médical implantable.",
            listOf(
                ExempleDemande("Analyse d'une demande de DM stériles", "Anomalies identifiées, le cas échéant"),
                ExempleDemande("Dispositif médical implantable", "Exemple imposé par le livret"),
            ),
            listOf(
                "Décrivez la demande ou la prescription. De quel type de dispositif s'agissait-il ?",
                "Comment avez-vous analysé la demande ? Vérifications réalisées, justifiées point par point.",
                "Avez-vous observé une anomalie dans la demande ? Pourquoi ? Quelles mesures ?",
                "Quelles opérations de mise à disposition avez-vous réalisées ? À quoi étiez-vous attentive ?",
                "Quels contrôles avez-vous réalisés ? Dans quels objectifs ?",
                "Non-conformités ou anomalies : lesquelles, comment avez-vous réagi ?",
                "Sur quels supports avez-vous enregistré les données ? À quoi avez-vous été vigilante ?",
                "Avez-vous donné aux utilisateurs des informations ou conseils sur les dispositifs ? Lesquels ?",
                ACQUIS,
            ),
            "dmi",
        ),
        Competence(
            "C7", 3, "Mettre en œuvre les étapes du processus de stérilisation des dispositifs médicaux",
            "Avez-vous réalisé des opérations de stérilisation de dispositifs médicaux ?",
            "Deux exemples d'opérations de stérilisation, dont au moins un où vous avez traité des anomalies ou des écarts.",
            listOf(
                ExempleDemande("Opération de stérilisation", "Étapes, paramètres, points critiques"),
                ExempleDemande("Traitement d'anomalies ou d'écarts", "Un des deux exemples au moins"),
            ),
            listOf(
                "Décrivez l'opération : type de produit, équipements, étapes, paramètres, résultats attendus et points critiques.",
                "Quelles informations avez-vous recherchées avant de démarrer ?",
                "Quels contrôles et vérifications ? Des non-conformités ? Quelles mesures ?",
                "Quelles précautions particulières tout au long de la stérilisation (tenue, gestuelle…) ?",
                "Quels étaient les points critiques et les risques ?",
                "Comment réalisez-vous les étapes : espace de travail, flux, équipements, contrôles ?",
                "Quels documents avez-vous utilisés pendant les opérations ?",
                "Décrivez les opérations après le passage dans le stérilisateur.",
                ACQUIS,
            ),
            "sterilisation",
        ),
        Competence(
            "C8", 3, "Contrôler l'environnement et les équipements en stérilisation",
            "Avez-vous contrôlé l'environnement et les équipements en stérilisation afin de prévenir tout risque infectieux ?",
            "Pour chacun des deux exemples de C7, décrivez les contrôles de l'environnement et des équipements (zones de production, normes).",
            listOf(
                ExempleDemande("Contrôles liés à la 1re stérilisation", "Même opération que C7 · Exemple 1"),
                ExempleDemande("Contrôles liés à la 2e stérilisation", "Même opération que C7 · Exemple 2"),
            ),
            listOf(
                "Quels contrôles des zones de production avez-vous réalisés ? Quelles normes devaient être respectées ?",
                "Sur quels supports avez-vous enregistré les résultats ? À quoi avez-vous été vigilante ?",
                "Avez-vous été confrontée à des non-conformités lors des contrôles ? Comment avez-vous réagi ?",
                ACQUIS,
            ),
            "environnement",
        ),
        Competence(
            "C9", 4, "Gérer les flux et les stocks de médicaments, de dispositifs et fluides médicaux",
            "Avez-vous géré les flux et les stocks de médicaments, dispositifs et fluides médicaux (PUI ou stocks des services) ?",
            "Un exemple de dysfonctionnement dans la gestion ou l'approvisionnement sur lequel vous êtes intervenue.",
            listOf(ExempleDemande("Dysfonctionnement de gestion ou d'approvisionnement", "Médicaments, dispositifs ou fluides médicaux")),
            listOf(
                "À quel dysfonctionnement avez-vous été confrontée ?",
                "Comment l'avez-vous identifié ?",
                "Décrivez et expliquez votre action pour traiter cette anomalie ou l'anticiper.",
                ACQUIS,
            ),
            "stocks",
        ),
        Competence(
            "C10", 4, "Transmettre des informations et données en lien avec la personne soignée",
            "Avez-vous organisé et coordonné votre activité au sein d'une équipe pluriprofessionnelle ou d'un réseau de professionnels ?",
            "Un exemple où vous avez transmis des informations sur une personne soignée à l'équipe, pour la coopération et la continuité de service.",
            listOf(ExempleDemande("Transmission d'informations", "Coopération et continuité de service")),
            listOf(
                "Précisez le contexte et la thématique.",
                "Quelles informations avez-vous transmises (pharmacien, équipe, services) et par quels moyens ? À quoi avez-vous été vigilante ?",
                "Pourquoi cette transmission est-elle importante ? Quelles conséquences si elle est mal faite ?",
                "Avez-vous enregistré des données de la personne soignée dans le système informatisé ? À quoi avez-vous été vigilante ?",
                ACQUIS,
            ),
            "transmissions",
        ),
        Competence(
            "C11", 4, "Accompagner les pairs, les personnes en formation et les autres professionnels",
            "Avez-vous accompagné vos pairs, des personnes en formation et d'autres professionnels ?",
            "Un exemple où vous avez accueilli, accompagné et formé des personnes en formation ou des nouveaux arrivants.",
            listOf(ExempleDemande("Accueil et formation", "Personnes en formation ou nouveaux arrivants")),
            listOf(
                "Comment avez-vous organisé l'accueil et l'intégration ?",
                "Comment avez-vous accompagné ou supervisé les apprentissages ? À quoi avez-vous été vigilante ?",
                "Avez-vous mené des actions de formation ou de transmission de savoir-faire ? Avec quelles méthodes ?",
                "Comment évaluez-vous la progression ? Avec quels outils ?",
                "Que mettez-vous en place en cas de difficulté dans l'encadrement ?",
                ACQUIS,
            ),
            "formation",
        ),
        Competence(
            "C12", 5, "Analyser des données scientifiques et professionnelles",
            "Avez-vous participé à des travaux de recherche et/ou à des démarches d'amélioration des pratiques professionnelles ?",
            "Deux exemples : votre participation à des travaux de recherche ou d'amélioration des pratiques, et une situation où vous avez pris en compte les enjeux du numérique en santé.",
            listOf(
                ExempleDemande("Recherche ou amélioration des pratiques", "Ta participation aux travaux"),
                ExempleDemande("Enjeux du numérique en santé", "Exemple imposé par le livret"),
            ),
            listOf(
                "Comment recherchez-vous des ressources documentaires ou des publications, y compris européennes et internationales ? Pour quels objectifs ?",
                "Quelles données en anglais avez-vous recherchées et sélectionnées ?",
                "Comment analysez-vous les données scientifiques et professionnelles ? Dans quel but ?",
                "Décrivez votre participation aux travaux de recherche ou d'amélioration des pratiques.",
                "Avez-vous rédigé des documents professionnels ? Lesquels, sur quels sujets ?",
                "Avez-vous analysé votre propre pratique ? Qu'avez-vous pu mettre en œuvre ?",
                ACQUIS,
            ),
            "recherche",
        ),
        Competence(
            "C13", 5, "Mettre en œuvre le processus d'amélioration continue de la qualité",
            "Avez-vous mis en œuvre des actions d'amélioration continue de la qualité et/ou de gestion des risques ?",
            "Un exemple d'actions correctives ou d'amélioration de la qualité que vous avez mises en place.",
            listOf(ExempleDemande("Action corrective ou d'amélioration", "Amélioration de la qualité")),
            listOf(
                "Expliquez votre action corrective ou d'amélioration pour traiter une non-conformité, dans le respect des règles de vigilance. Justifiez votre démarche.",
                "Quelle était précisément cette non-conformité ?",
                "Comment avez-vous analysé la gravité et les causes de la non-conformité ?",
                "Avez-vous élaboré des procédures ou des modes opératoires ?",
                ACQUIS,
            ),
            "amelioration",
        ),
    )

    val projet = Cadre("projet", null, 1)

    /** Tous les cadres, dans l'ordre du livret. */
    val cadres: List<Cadre> = listOf(projet) + competences.flatMap { c ->
        (1..c.nbExemples).map { Cadre("${c.code}-$it", c, it) }
    }

    /** Items pour structurer chaque exemple. */
    val planConseille = listOf(
        "Objectifs", "Ressources et méthodes", "Tâches réalisées", "Contraintes",
        "Résultats", "Problèmes rencontrés",
    )

    fun cadre(id: String): Cadre? = cadres.firstOrNull { it.id == id }
    fun competence(code: String): Competence? = competences.firstOrNull { it.code == code }
    fun cadresDuDomaine(numero: Int): List<Cadre> = cadres.filter { it.competence?.domaine == numero }
    fun cadresDe(c: Competence): List<Cadre> = cadres.filter { it.competence == c }
    fun domaine(numero: Int): Domaine = domaines.first { it.numero == numero }
}
