package fr.capvae.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import fr.capvae.MainActivity
import fr.capvae.R
import fr.capvae.data.Store
import fr.capvae.logic.Jeu
import fr.capvae.logic.Paroles
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Rappels {
    const val CANAL_RAPPELS = "rappels"
    const val CANAL_SEANCE = "seance"
    private const val ID_RAPPEL = 1
    private const val ID_SEANCE = 2
    private const val ID_MAJ = 3
    const val CANAL_MAJ = "maj"

    /** Toutes les 6 h au plus : si une version plus récente est publiée, une notification (une seule par version). */
    suspend fun verifierVersion(context: Context) {
        val prefs = context.getSharedPreferences("rappels", Context.MODE_PRIVATE)
        val maintenant = System.currentTimeMillis()
        if (!Store.get(context).etat.value.notifVersions) return
        if (maintenant - prefs.getLong("maj-controle", 0) < 6 * 3600_000L) return
        prefs.edit().putLong("maj-controle", maintenant).apply()
        val v = runCatching { fr.capvae.update.MiseAJour.verifier() }.getOrNull() ?: return
        if (prefs.getString("maj-annoncee", null) == v.nom) return
        notifier(context, CANAL_MAJ, ID_MAJ, "Pilou : nouvelle version ${v.nom}", "Ouvre Cap VAE et touche « Mettre à jour ».")
        prefs.edit().putString("maj-annoncee", v.nom).apply()
    }

    fun creerCanaux(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL_RAPPELS, "Rappels d'écriture", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CANAL_SEANCE, "Fin de séance", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CANAL_MAJ, "Nouvelles versions", NotificationManager.IMPORTANCE_DEFAULT))
    }

    /** Vérifie toutes les heures s'il faut envoyer un rappel. */
    fun planifier(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "rappels",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RappelWorker>(1, TimeUnit.HOURS).build(),
        )
    }

    fun planifierFinSeance(context: Context, dansMs: Long) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "fin-seance",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<FinSeanceWorker>().setInitialDelay(dansMs.coerceAtLeast(0), TimeUnit.MILLISECONDS).build(),
        )
    }

    fun annulerFinSeance(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("fin-seance")
        NotificationManagerCompat.from(context).cancel(ID_SEANCE)
    }

    fun notifier(context: Context, canal: String, id: Int, titre: String, texte: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val pi = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(titre)
            .setContentText(texte)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texte))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    /**
     * Au plus 3 rappels par semaine : lundi (objectifs), la veille de son jour d'écriture,
     * dimanche après-midi si la semaine n'est pas validée. Renvoie (clé, titre, texte).
     */
    fun choisirRappel(context: Context, maintenant: LocalTime, aujourdHui: LocalDate): Triple<String, String, String>? {
        val etat = Store.get(context).etat.value
        if (!etat.rappelsActifs || !etat.accueilFait) return null
        val semaine = Jeu.semaineCourante(etat, aujourdHui)
        val obligatoires = semaine?.objectifs?.filter { !it.bonus }.orEmpty()
        val faits = if (semaine == null) 0 else obligatoires.count { Jeu.progression(etat, semaine, it).fait }
        val validee = semaine != null && (Jeu.estValidee(etat, semaine) || semaine.joker)
        val serie = Jeu.serie(etat, aujourdHui.minusWeeks(1))

        if (aujourdHui.dayOfWeek == DayOfWeek.MONDAY && maintenant.hour >= 9) {
            val (titre, texte) = Paroles.notifLundi(serie)
            return Triple("lundi-$aujourdHui", titre, texte)
        }
        // La veille de son jour d'écriture (jeudi soir par défaut, pour un vendredi).
        if (aujourdHui.plusDays(1).dayOfWeek.value == etat.jourEcriture.coerceIn(1, 7) && maintenant.hour >= etat.rappelHeure &&
            !validee && obligatoires.isNotEmpty()
        ) {
            val (titre, texte) = Paroles.notifVeille(faits, obligatoires.size)
            return Triple("veille-$aujourdHui", titre, texte)
        }
        if (aujourdHui.dayOfWeek == DayOfWeek.SUNDAY && maintenant.hour >= 15 && !validee && obligatoires.isNotEmpty()) {
            val (titre, texte) = Paroles.notifDimanche(obligatoires.size - faits, serie, Jeu.jokersDisponibles(etat) > 0)
            return Triple("dimanche-$aujourdHui", titre, texte)
        }
        return null
    }

    fun verifier(context: Context) {
        val prefs = context.getSharedPreferences("rappels", Context.MODE_PRIVATE)
        val (cle, titre, texte) = choisirRappel(context, LocalTime.now(), LocalDate.now()) ?: return
        if (prefs.getBoolean(cle, false)) return
        notifier(context, CANAL_RAPPELS, ID_RAPPEL, titre, texte)
        prefs.edit().putBoolean(cle, true).apply()
    }

    fun finSeance(context: Context) {
        val (titre, texte) = Paroles.notifFinSeance()
        notifier(context, CANAL_SEANCE, ID_SEANCE, titre, texte)
    }
}

class RappelWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Rappels.verifier(applicationContext)
        Rappels.verifierVersion(applicationContext)
        return Result.success()
    }
}

class FinSeanceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (Store.get(applicationContext).etat.value.enCours != null) Rappels.finSeance(applicationContext)
        return Result.success()
    }
}
