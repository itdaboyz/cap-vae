package fr.capvae.model

/**
 * Questions d'entraînement pour l'entretien avec le jury, par compétence. Écrites à la main, sans IA :
 * elles reprennent ce que le livret demande et ce qu'un jury creuse en général (le pourquoi, les risques,
 * ce qu'on ferait autrement).
 */
data class QuestionJury(val id: String, val competence: String?, val texte: String)

object QuestionsJury {
    private val brut: Map<String?, List<String>> = mapOf(
        null to listOf(
            "Présentez-vous et expliquez votre parcours en deux minutes.",
            "Pourquoi souhaitez-vous obtenir ce diplôme aujourd'hui ?",
            "Qu'est-ce que la VAE vous a appris sur votre pratique ?",
            "Où vous voyez-vous dans cinq ans ?",
        ),
        "C1" to listOf(
            "Quelles vérifications faites-vous systématiquement à l'analyse d'une ordonnance ?",
            "Que faites-vous face à une prescription que vous jugez anormale ?",
            "Comment se passe la délivrance d'un médicament à statut particulier dans votre PUI ?",
            "Comment s'organise la dispensation nominative dans votre établissement ?",
        ),
        "C2" to listOf(
            "Quelles sources utilisez-vous pour établir un bilan médicamenteux ?",
            "Comment gérez-vous une divergence entre deux sources d'information ?",
            "À qui transmettez-vous le bilan, et sous quelle forme ?",
        ),
        "C3" to listOf(
            "Comment adaptez-vous votre discours à un patient qui ne comprend pas son traitement ?",
            "Comment vérifiez-vous que le message est bien compris ?",
            "Quelle est la différence entre une information et une action d'éducation thérapeutique ?",
        ),
        "C4" to listOf(
            "Quels sont les points critiques d'une préparation que vous réalisez souvent ?",
            "Comment vous protégez-vous lors d'une reconstitution d'anticancéreux ?",
            "Qu'auriez-vous fait si un contrôle avant libération avait été non conforme ?",
            "Comment assurez-vous la traçabilité d'un lot conditionné ou préparé ?",
            "Quelles règles de radioprotection appliquez-vous en radiopharmacie ?",
        ),
        "C5" to listOf(
            "Quels contrôles réalisez-vous sur une matière première à réception ?",
            "Que faites-vous d'un résultat hors spécification ?",
            "Comment vérifiez-vous qu'un appareil de mesure est fiable ?",
        ),
        "C6" to listOf(
            "Comment analysez-vous une demande de dispositifs médicaux stériles ?",
            "Comment assurez-vous la traçabilité d'un dispositif médical implantable ?",
            "Que faites-vous en cas de rappel de lot sur un dispositif médical ?",
        ),
        "C7" to listOf(
            "Décrivez les étapes d'un cycle de stérilisation et ses points de contrôle.",
            "Que faites-vous si un test de Bowie-Dick est non conforme ?",
            "Quand décidez-vous qu'une charge ne peut pas être libérée ?",
        ),
        "C8" to listOf(
            "Quels contrôles d'environnement réalisez-vous, et à quelle fréquence ?",
            "Que se passe-t-il si un prélèvement d'environnement dépasse les seuils ?",
            "Comment la tenue et les flux limitent-ils la contamination ?",
        ),
        "C9" to listOf(
            "Comment gérez-vous une rupture de stock d'un médicament indispensable ?",
            "Comment fixez-vous les seuils de commande ?",
            "Comment luttez-vous contre les périmés ?",
        ),
        "C10" to listOf(
            "Comment vous assurez-vous qu'une information importante est bien transmise à l'équipe ?",
            "Racontez une transmission qui s'est mal passée. Qu'avez-vous changé ?",
            "Quels outils de transmission utilisez-vous au quotidien ?",
        ),
        "C11" to listOf(
            "Comment accueillez-vous un nouvel arrivant ou un stagiaire ?",
            "Comment vérifiez-vous qu'un geste est acquis par la personne que vous formez ?",
            "Que faites-vous si une personne en formation commet une erreur ?",
        ),
        "C12" to listOf(
            "Comment vérifiez-vous qu'une source d'information est fiable ?",
            "Racontez une recherche documentaire qui a changé votre pratique.",
            "Comment restez-vous à jour sur la réglementation ?",
        ),
        "C13" to listOf(
            "Racontez une erreur ou un incident déclaré. Qu'en est-il sorti ?",
            "Quelle action d'amélioration avez-vous menée ou proposée ?",
            "Comment mesure-t-on qu'une action d'amélioration a fonctionné ?",
        ),
    )

    val toutes: List<QuestionJury> = brut.flatMap { (c, l) -> l.mapIndexed { i, t -> QuestionJury("${c ?: "general"}-$i", c, t) } }
}
