package fr.capvae.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import fr.capvae.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Version(val nom: String, val apkUrl: String, val notes: String)

/** Ce que l'installateur d'Android répond après l'envoi de l'APK. */
sealed interface RetourInstall {
    /** Android attend la confirmation de la personne : l'écran est ouvert par l'activité visible. */
    data class Confirmation(val intent: Intent) : RetourInstall
    data class Echec(val message: String) : RetourInstall
    data object Reussi : RetourInstall
}

/**
 * Mises à jour depuis les versions publiées sur GitHub (tags vX.Y.Z).
 * L'appli télécharge l'APK de la dernière version puis demande à Android de l'installer.
 */
object MiseAJour {

    /** Dernier retour de l'installateur, lu par MainActivity (qui seule peut ouvrir la confirmation). */
    val retour = kotlinx.coroutines.flow.MutableStateFlow<RetourInstall?>(null)

    /** Dernier statut reçu de l'installateur depuis l'envoi (null : Android n'a encore rien répondu). */
    @Volatile var statutRecu: Int? = null

    /** Page de la dernière version, pour l'installer à la main si besoin. */
    val pageVersions get() = "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest"

    fun comparer(a: String, b: String): Int {
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    /** Choisit la version la plus récente parmi la réponse JSON de l'API GitHub. */
    fun choisir(json: String, prefixe: String): Version? {
        val releases = Json.parseToJsonElement(json) as? JsonArray ?: return null
        return releases.mapNotNull { r ->
            val o = r.jsonObject
            val tag = o["tag_name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            if (!tag.startsWith(prefixe)) return@mapNotNull null
            if (o["draft"]?.jsonPrimitive?.boolean == true || o["prerelease"]?.jsonPrimitive?.boolean == true) return@mapNotNull null
            val apk = o["assets"]?.jsonArray?.map { it.jsonObject }
                ?.firstOrNull { it["name"]?.jsonPrimitive?.content?.endsWith(".apk") == true }
                ?.get("browser_download_url")?.jsonPrimitive?.content ?: return@mapNotNull null
            Version(tag.removePrefix(prefixe), apk, o["body"]?.jsonPrimitive?.content ?: "")
        }.maxWithOrNull { a, b -> comparer(a.nom, b.nom) }
    }

    /** Renvoie la nouvelle version si elle est plus récente que celle installée. */
    suspend fun verifier(): Version? = withContext(Dispatchers.IO) {
        val c = URL("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases?per_page=30")
            .openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "CapVAE")
        c.connectTimeout = 15000
        c.readTimeout = 15000
        try {
            if (c.responseCode != 200) return@withContext null
            val v = choisir(c.inputStream.bufferedReader().readText(), BuildConfig.TAG_PREFIX)
            v?.takeIf { comparer(it.nom, BuildConfig.VERSION_NAME) > 0 }
        } finally {
            c.disconnect()
        }
    }

    fun peutInstaller(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun ouvrirAutorisation(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Télécharge l'APK puis lance l'installation (Android demande confirmation). */
    suspend fun installer(context: Context, version: Version, progression: (Float) -> Unit) {
        val fichier = File(context.cacheDir, "cap-vae-${version.nom}.apk")
        withContext(Dispatchers.IO) {
            var url = URL(version.apkUrl)
            var c: HttpURLConnection
            var redirections = 0
            while (true) {
                c = url.openConnection() as HttpURLConnection
                c.instanceFollowRedirects = false
                c.setRequestProperty("User-Agent", "CapVAE")
                val code = c.responseCode
                if (code in 300..399 && redirections++ < 5) {
                    url = URL(url, c.getHeaderField("Location"))
                    c.disconnect()
                    continue
                }
                if (code != 200) throw IllegalStateException("Téléchargement impossible ($code)")
                break
            }
            val taille = c.contentLengthLong
            c.inputStream.use { input ->
                fichier.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var lu = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        lu += n
                        if (taille > 0) progression(lu.toFloat() / taille)
                    }
                }
            }
            c.disconnect()
            installerFichier(context, fichier)
        }
    }

    /** Envoie l'APK téléchargé à l'installateur d'Android. Le retour arrive dans [RetourInstallation]. */
    fun installerFichier(context: Context, fichier: File) {
        retour.value = null
        statutRecu = null
        run {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(context.packageName)
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                session.openWrite("cap-vae.apk", 0, fichier.length()).use { out ->
                    fichier.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val intent = Intent(context, RetourInstallation::class.java).setPackage(context.packageName)
                val pi = PendingIntent.getBroadcast(context, id, intent, flags)
                session.commit(pi.intentSender)
            }
        }
    }
}

/**
 * Reçoit l'état de l'installation. Lancer l'écran de confirmation depuis ici est souvent bloqué par
 * Android (démarrage d'activité en arrière-plan) : on le confie à l'activité visible.
 */
class RetourInstallation : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val statut = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        MiseAJour.statutRecu = statut
        MiseAJour.retour.value = interpreter(statut, intent)
    }

    companion object {
        /** Traduit la réponse de l'installateur d'Android. */
        fun interpreter(statut: Int, intent: Intent): RetourInstall = when (statut) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmation = if (Build.VERSION.SDK_INT >= 33)
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                if (confirmation == null) RetourInstall.Echec("Android n'a pas proposé l'installation.")
                else RetourInstall.Confirmation(confirmation)
            }
            PackageInstaller.STATUS_SUCCESS -> RetourInstall.Reussi
            PackageInstaller.STATUS_FAILURE_ABORTED -> RetourInstall.Echec("Installation annulée.")
            else -> RetourInstall.Echec(
                "Installation refusée par Android" +
                    (intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)?.let { " : $it" } ?: ".")
            )
        }
    }
}
