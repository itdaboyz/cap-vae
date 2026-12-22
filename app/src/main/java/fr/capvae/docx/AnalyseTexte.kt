package fr.capvae.docx

import fr.capvae.data.AnalyseCadre
import java.text.Normalizer

/** Quelques mesures sur le texte d'un cadre, pour les badges et les conseils de Pilou. */
object AnalyseTexte {
    private val reMot = Regex("""[\p{L}][\p{L}'’-]*""")
    private val reSigle = Regex("""\b[A-Z]{2,5}\b""")
    private val sansSigle = setOf("OK", "NB", "PS")

    private fun sansAccents(s: String) =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    fun analyser(texte: String, prenom: String = ""): AnalyseCadre {
        val bas = sansAccents(texte.lowercase())
        val mots = reMot.findAll(bas).map { it.value.trim('\'', '’', '-') }.filter { it.isNotEmpty() }.toList()
        // « j'ai », « je », « moi » comptent pour « je » ; « nous », « on » pour « nous ».
        val je = mots.count { it == "je" || it.startsWith("j'") || it.startsWith("j’") || it == "moi" }
        val nous = mots.count { it == "nous" || it == "on" }
        val phrases = texte.split(Regex("""[.!?…]+\s|\n""")).map { p -> reMot.findAll(p).count() }
        val p = prenom.trim()
        return AnalyseCadre(
            je = je,
            nous = nous,
            malheureusement = mots.count { it == "malheureusement" },
            etc = Regex("""\betc\b""").findAll(bas).count(),
            exclamations = texte.count { it == '!' },
            sigles = reSigle.findAll(texte).map { it.value }.filter { it !in sansSigle }.toSet(),
            motsPhraseMax = phrases.maxOrNull() ?: 0,
            motLePlusLong = mots.maxOfOrNull { m -> m.count { it.isLetter() } } ?: 0,
            stupefiant = "stupefiant" in bas,
            cafe = mots.any { it == "cafe" || it == "cafes" },
            prenom = p.length >= 2 && mots.contains(sansAccents(p.lowercase())),
            debut = mots.take(6).joinToString(" "),
        )
    }
}
