package fr.capvae

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.capvae.data.Etat
import fr.capvae.data.Note
import fr.capvae.data.Objectif
import fr.capvae.data.Seance
import fr.capvae.data.SeanceEnCours
import fr.capvae.data.Store
import fr.capvae.docx.DocxReader
import fr.capvae.logic.Badges
import fr.capvae.logic.Boutique
import fr.capvae.logic.Jeu
import fr.capvae.docx.AnalyseTexte
import fr.capvae.notif.Rappels
import fr.capvae.update.MiseAJour
import fr.capvae.update.Version
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store.get(app)
    val etat: StateFlow<Etat> = store.etat

    /** Message court à afficher (snackbar). */
    val message = MutableStateFlow<String?>(null)
    val nouvelleVersion = MutableStateFlow<Version?>(null)
    val telechargement = MutableStateFlow<Float?>(null)
    /** Vrai après un échec de mise à jour : on propose alors de la télécharger à la main. */
    val majEnEchec = MutableStateFlow(false)

    fun aujourdHui(): LocalDate = LocalDate.now()

    /** Bilan affiché à la fin d'une séance (les gains se calculent en direct, le Word étant relu). */
    data class BilanSeance(val minutes: Int, val xpAvant: Int, val gelulesAvant: Int, val caracteresAvant: Int, val objectifsAvant: Int, val cadreId: String?, val graine: Long)
    val bilanSeance = MutableStateFlow<BilanSeance?>(null)

    fun auDemarrage() {
        val maintenant = System.currentTimeMillis()
        store.maj { e ->
            var n = Jeu.preparerSemaine(e, aujourdHui())
            if (n.ouvertures.lastOrNull()?.let { maintenant - it < 10 * 60_000L } != true) n = n.copy(ouvertures = (n.ouvertures + maintenant).takeLast(60))
            // Passage à la v2 : ce qui est déjà rédigé devient le point de départ, sans fête rétroactive.
            if (n.accueilFait && !n.departFait) n = n.copy(depart = Jeu.cadresRediges(n).map { it.id }.toSet(), departFait = true)
            if (n.niveauVu == 0) n = n.copy(niveauVu = Jeu.niveau(Jeu.xp(n)).niveau)
            if (n.badgesVus == null) n = n.copy(badgesVus = Badges.liste(n).filter { it.obtenu }.map { it.id }.toSet())
            n = Jeu.migrerJalons(n)
            n
        }
        relireDocument(silencieux = true)
        val e = etat.value
        // À chaque ouverture (au plus toutes les 10 min) : une nouvelle version doit se voir tout de suite.
        if (System.currentTimeMillis() - e.dernierControleMaj > 10 * 60_000L) verifierMaj(silencieux = true)
    }

    // ---------- Livret Word ----------

    private fun fichierCopie() = File(getApplication<Application>().filesDir, "livret.docx")

    /** Fichier choisi dans le sélecteur (accès conservé) ou reçu par « Partager ». */
    fun choisirDocument(uri: Uri, persistant: Boolean) {
        val ctx = getApplication<Application>()
        if (persistant) runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val nom = runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: "livret.docx"
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    // Copie locale : sert si l'accès au fichier d'origine se perd.
                    ctx.contentResolver.openInputStream(uri)!!.use { input -> fichierCopie().outputStream().use { input.copyTo(it) } }
                }.isSuccess
            }
            if (!ok) {
                message.value = "Impossible d'ouvrir ce fichier."
                return@launch
            }
            store.maj { it.copy(docUri = if (persistant) uri.toString() else null, docNom = nom) }
            lireCopie(silencieux = false)
        }
    }

    /** Relit le fichier d'origine si on y a encore accès, sinon la dernière copie. */
    fun relireDocument(silencieux: Boolean = false) {
        val ctx = getApplication<Application>()
        val uri = etat.value.docUri
        viewModelScope.launch {
            if (uri != null) withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(Uri.parse(uri))!!.use { input -> fichierCopie().outputStream().use { input.copyTo(it) } }
                }
            }
            lireCopie(silencieux)
        }
    }

    private suspend fun lireCopie(silencieux: Boolean) {
        val f = fichierCopie()
        if (!f.exists()) return
        val lecture = withContext(Dispatchers.IO) { runCatching { f.inputStream().use { DocxReader.lire(it) } } }
        lecture.onSuccess { l ->
            val avant = etat.value.cadres.values.sumOf { it.caracteres }
            val prenom = etat.value.prenom
            val analyses = l.textes.mapValues { AnalyseTexte.analyser(it.value, prenom) }
            store.maj { Jeu.appliquerLecture(it, l.caracteres, System.currentTimeMillis(), analyses) }
            val apres = etat.value.cadres.values.sumOf { it.caracteres }
            if (!silencieux) {
                message.value = when {
                    l.cadresReperes == 0 -> "Aucun cadre « Exemple » trouvé. Est-ce bien le modèle officiel du livret 2 ?"
                    apres > avant -> "Livret relu : +${apres - avant} caractères. ${l.cadresReperes} cadres repérés."
                    else -> "Livret relu : ${l.cadresReperes} cadres repérés."
                }
            }
        }.onFailure { if (!silencieux) message.value = it.message ?: "Lecture impossible." }
    }

    // ---------- Séances ----------

    fun demarrerSeance(dureeMin: Int?, cadreId: String?) {
        val maintenant = System.currentTimeMillis()
        store.maj { it.copy(enCours = SeanceEnCours(maintenant, dureeMin, cadreId)) }
        dureeMin?.let { Rappels.planifierFinSeance(getApplication(), it * 60_000L) }
    }

    fun ecouleMs(s: SeanceEnCours, maintenant: Long = System.currentTimeMillis()): Long =
        (s.pauseDepuis ?: maintenant) - s.debut - s.pauseCumulMs

    fun pause() {
        val s = etat.value.enCours ?: return
        if (s.pauseDepuis != null) {
            val cumul = s.pauseCumulMs + (System.currentTimeMillis() - s.pauseDepuis)
            val reprise = s.copy(pauseDepuis = null, pauseCumulMs = cumul)
            store.maj { it.copy(enCours = reprise) }
            reprise.dureeMin?.let { Rappels.planifierFinSeance(getApplication(), it * 60_000L - ecouleMs(reprise)) }
        } else {
            store.maj { it.copy(enCours = s.copy(pauseDepuis = System.currentTimeMillis())) }
            Rappels.annulerFinSeance(getApplication())
        }
    }

    fun changerCadre(cadreId: String?) {
        val s = etat.value.enCours ?: return
        store.maj { it.copy(enCours = s.copy(cadreId = cadreId, question = 0)) }
    }

    fun autreQuestion() {
        val s = etat.value.enCours ?: return
        store.maj { it.copy(enCours = s.copy(question = s.question + 1)) }
    }

    /** Termine la séance ; renvoie le nombre de minutes enregistrées. */
    fun terminerSeance(ressenti: String?): Int {
        val s = etat.value.enCours ?: return 0
        val minutes = (ecouleMs(s) / 60_000L).toInt().let { m -> s.dureeMin?.let { m.coerceAtMost(it) } ?: m }
        Rappels.annulerFinSeance(getApplication())
        val e = etat.value
        val sem = Jeu.semaineCourante(e, aujourdHui())
        bilanSeance.value = BilanSeance(
            minutes, Jeu.xp(e), Boutique.gagnees(e), e.cadres.values.sumOf { it.caracteres },
            sem?.objectifs?.count { !it.bonus && Jeu.progression(e, sem, it).fait } ?: 0, s.cadreId, s.debut,
        )
        store.maj {
            it.copy(
                enCours = null,
                seances = if (minutes >= 1) it.seances + Seance(s.debut, minutes, s.cadreId, ressenti) else it.seances,
            )
        }
        relireDocument(silencieux = false)
        return minutes
    }

    fun annulerSeance() {
        Rappels.annulerFinSeance(getApplication())
        store.maj { it.copy(enCours = null) }
    }

    // ---------- Objectifs ----------

    private fun majSemaine(f: (List<Objectif>) -> List<Objectif>) {
        val debut = Jeu.lundi(aujourdHui()).toString()
        store.maj { e ->
            e.copy(semaines = e.semaines.map { if (it.debut == debut) it.copy(objectifs = f(it.objectifs)) else it })
        }
    }

    fun basculerObjectif(id: String) = majSemaine { l -> l.map { if (it.id == id) it.copy(faitManuel = !it.faitManuel) else it } }
    fun supprimerObjectif(id: String) = majSemaine { l -> l.filter { it.id != id } }
    fun ajouterObjectif(o: Objectif) = majSemaine { l -> if (l.any { it.id == o.id }) l else l + o }
    fun reproposerObjectifs() = majSemaine { Jeu.suggerer(etat.value, Jeu.lundi(aujourdHui())) }

    fun utiliserJoker() {
        if (Jeu.jokersDisponibles(etat.value) <= 0) return
        val debut = Jeu.lundi(aujourdHui()).toString()
        store.maj { e -> e.copy(semaines = e.semaines.map { if (it.debut == debut) it.copy(joker = true) else it }) }
        message.value = "Joker utilisé : ta série de semaines est protégée."
    }

    // ---------- Cadres, notes, réglages ----------

    fun basculerRedige(id: String) = store.maj { e ->
        val c = Jeu.etatCadre(e, id)
        val nouveau = c.copy(redigeManuel = !c.redigeManuel)
        val date = if (Jeu.estRedige(nouveau)) (c.redigeLe ?: System.currentTimeMillis()) else null
        e.copy(cadres = e.cadres + (id to nouveau.copy(redigeLe = date)))
    }

    /** Réponse Oui / Non à la question d'une compétence (Non = rien à écrire). */
    fun repondreCompetence(code: String, oui: Boolean) = store.maj { e ->
        val ids = fr.capvae.model.Referentiel.cadres.filter { it.competence?.code == code }.map { it.id }
        e.copy(cadres = e.cadres + ids.associateWith { Jeu.etatCadre(e, it).copy(nonConcerne = !oui) })
    }

    fun basculerQuestion(cadreId: String, index: Int) = store.maj { e ->
        val c = Jeu.etatCadre(e, cadreId)
        val q = if (index in c.questions) c.questions - index else c.questions + index
        e.copy(cadres = e.cadres + (cadreId to c.copy(questions = q)))
    }

    // ---------- Point de départ, Pilou et boutique ----------

    /** Fin du premier lancement : ce qui est déjà rédigé devient le point de départ. */
    fun validerDepart() = store.maj { e ->
        val n = e.copy(depart = Jeu.cadresRediges(e).map { it.id }.toSet(), departFait = true)
        n.copy(niveauVu = Jeu.niveau(Jeu.xp(n)).niveau, badgesVus = Badges.liste(n).filter { it.obtenu }.map { it.id }.toSet())
    }

    fun acheter(id: String) {
        val refus = Boutique.peutAcheter(etat.value, id)
        if (refus != null) {
            message.value = when (refus) {
                Boutique.Refus.Verrouille -> "Pas encore débloqué : monte de niveau !"
                Boutique.Refus.PasAssez -> "Pas assez de gélules pour l'instant."
                Boutique.Refus.DejaAchete -> "Tu l'as déjà."
                Boutique.Refus.TropDeJokers -> "Tu as déjà 2 jokers en réserve."
            }
            return
        }
        store.maj { Boutique.acheter(it, id) }
        if (id.startsWith("icone:")) appliquerIcone()
        message.value = if (id == "option:joker") "Joker ajouté à ta réserve !" else "Acheté ! Pilou adore."
    }

    fun equiper(id: String) {
        store.maj { Boutique.equiper(it, id) }
        if (id.startsWith("icone:")) appliquerIcone()
    }

    /** Active l'icône choisie sur l'écran d'accueil du téléphone (une activity-alias par icône). */
    private fun appliquerIcone() {
        val ctx = getApplication<Application>()
        val pm = ctx.packageManager
        val choisie = etat.value.icone
        Boutique.icones.forEach { i ->
            val nom = android.content.ComponentName(ctx, "fr.capvae.Icone_${i.id}")
            val voulu = if (i.id == choisie) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            runCatching { pm.setComponentEnabledSetting(nom, voulu, android.content.pm.PackageManager.DONT_KILL_APP) }
        }
    }

    fun niveauFete(niveau: Int) = store.maj { it.copy(niveauVu = maxOf(it.niveauVu, niveau)) }
    fun badgesAnnonces(ids: Set<String>) = store.maj { it.copy(badgesVus = (it.badgesVus ?: emptySet()) + ids) }
    fun fermerBilan() { bilanSeance.value = null }

    fun basculerNonConcerne(code: String) = store.maj { e ->
        val ids = fr.capvae.model.Referentiel.cadres.filter { it.competence?.code == code }.map { it.id }
        val nc = ids.all { Jeu.etatCadre(e, it).nonConcerne }
        e.copy(cadres = e.cadres + ids.associateWith { Jeu.etatCadre(e, it).copy(nonConcerne = !nc) })
    }

    fun ajouterNote(texte: String, competence: String?) {
        if (texte.isBlank()) return
        store.maj { it.copy(notes = it.notes + Note(System.currentTimeMillis(), System.currentTimeMillis(), competence, texte.trim())) }
    }

    fun supprimerNote(id: Long) = store.maj { e -> e.copy(notes = e.notes.filter { it.id != id }) }

    fun noterJury(question: String, aRevoir: Boolean) = store.maj { e ->
        var n = e.copy(jury = e.jury + (question to if (aRevoir) 2 else 1))
        if (n.jury.size >= 10 && "entrainement" !in n.taches) n = Jeu.basculerTache(n, "entrainement")
        n
    }

    fun basculerTache(id: String) = store.maj { Jeu.basculerTache(it, id) }
    fun dateTache(id: String, date: String?) = store.maj { e -> e.copy(datesTaches = if (date == null) e.datesTaches - id else e.datesTaches + (id to date)) }
    fun noteTache(id: String, note: String) = store.maj { e -> e.copy(notesTaches = if (note.isBlank()) e.notesTaches - id else e.notesTaches + (id to note)) }

    fun basculerJalon(j: String) = store.maj { e -> e.copy(jalons = if (j in e.jalons) e.jalons - j else e.jalons + j) }

    fun reglages(f: (Etat) -> Etat) = store.maj(f)

    // ---------- Mes données ----------

    fun nomSauvegarde(): String = "cap-vae-sauvegarde-${aujourdHui()}.json"

    fun sauvegarder(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(store.exporter().toByteArray()) }
                }.isSuccess
            }
            message.value = if (ok) "Sauvegarde enregistrée. Range-la en lieu sûr !" else "La sauvegarde n'a pas pu être écrite."
        }
    }

    fun restaurer(uri: Uri) {
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val texte = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                    store.importer(texte)
                }
            }
            message.value = if (r.isSuccess) "Sauvegarde restaurée : Pilou a tout retrouvé !" else "Ce fichier n'est pas une sauvegarde de Cap VAE."
            if (r.isSuccess) appliquerIcone()
        }
    }

    fun toutEffacer() {
        Rappels.annulerFinSeance(getApplication())
        fichierCopie().delete()
        store.maj { Etat() }
        appliquerIcone()
    }

    fun terminerAccueil(prenom: String, dateDepot: String?) {
        store.maj { it.copy(prenom = prenom.trim(), dateDepot = dateDepot, accueilFait = true) }
        validerDepart()
        store.maj { e ->
            // Les objectifs de la semaine tiennent compte de la date de dépôt saisie.
            val debut = Jeu.lundi(aujourdHui()).toString()
            e.copy(semaines = e.semaines.map { if (it.debut == debut) it.copy(objectifs = Jeu.suggerer(e, Jeu.lundi(aujourdHui()))) else it })
        }
    }

    // ---------- Mises à jour ----------

    fun verifierMaj(silencieux: Boolean) {
        viewModelScope.launch {
            val v = runCatching { MiseAJour.verifier() }.getOrNull()
            store.maj { it.copy(dernierControleMaj = System.currentTimeMillis()) }
            nouvelleVersion.value = v
            if (!silencieux) message.value = if (v == null) "Tu as la dernière version (${BuildConfig.VERSION_NAME})." else "Version ${v.nom} disponible."
        }
    }

    fun installerMaj() {
        val v = nouvelleVersion.value ?: return
        val ctx = getApplication<Application>()
        if (!MiseAJour.peutInstaller(ctx)) {
            message.value = "Autorise Cap VAE à installer ses mises à jour, puis réessaie."
            MiseAJour.ouvrirAutorisation(ctx)
            return
        }
        viewModelScope.launch {
            telechargement.value = 0f
            majEnEchec.value = false
            confirmationOuverte = false
            val envoye = runCatching { MiseAJour.installer(ctx, v) { p -> telechargement.value = p } }
                .onFailure { echecMaj(it.message ?: "Mise à jour impossible.") }
                .isSuccess
            telechargement.value = null
            // Si Android ne répond pas (ni confirmation ni erreur) dans les 20 s, on le dit et on propose le téléchargement à la main.
            if (envoye) {
                kotlinx.coroutines.delay(20_000)
                if (MiseAJour.statutRecu == null && !confirmationOuverte) {
                    echecMaj("Android n'a pas ouvert l'installation. Télécharge la version à la main.")
                }
            }
        }
    }

    /** Mis à vrai par MainActivity quand l'écran de confirmation d'Android a été ouvert. */
    @Volatile var confirmationOuverte = false

    fun echecMaj(texte: String) {
        message.value = texte
        majEnEchec.value = true
    }
}
