package fr.capvae

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import fr.capvae.update.MiseAJour
import fr.capvae.update.RetourInstall
import fr.capvae.update.RetourInstallation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** Le parcours d'installation d'une mise à jour, de l'envoi à Android jusqu'à l'écran de confirmation. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MiseAJourTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    @org.junit.Before
    fun workManager() {
        runCatching {
            androidx.work.WorkManager.initialize(ctx, androidx.work.Configuration.Builder().setExecutor { it.run() }.build())
        }
    }

    private fun retour(statut: Int, extra: Intent.() -> Unit = {}) =
        Intent(ctx, RetourInstallation::class.java).putExtra(PackageInstaller.EXTRA_STATUS, statut).apply(extra)

    @Test
    fun lApkEstEnvoyeALInstallateur() {
        val apk = File(ctx.cacheDir, "test.apk").apply { writeBytes(ByteArray(2048) { it.toByte() }) }
        MiseAJour.installerFichier(ctx, apk)
        val sessions = ctx.packageManager.packageInstaller.allSessions
        assertEquals(1, sessions.size)
        assertEquals(ctx.packageName, sessions.first().appPackageName)
    }

    @Test
    fun laConfirmationDAndroidEstOuverteParLActiviteVisible() {
        // Animations coupées comme dans les réglages d'accessibilité d'Android : Robolectric ne fait pas tourner les boucles d'images.
        android.provider.Settings.Global.putFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        val activite = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val confirmation = Intent("android.content.pm.action.CONFIRM_INSTALL")
        RetourInstallation().onReceive(ctx, retour(PackageInstaller.STATUS_PENDING_USER_ACTION) { putExtra(Intent.EXTRA_INTENT, confirmation) })
        assertEquals(PackageInstaller.STATUS_PENDING_USER_ACTION, MiseAJour.statutRecu)
        shadowOf(Looper.getMainLooper()).idle()
        // L'activité a ouvert l'écran d'Android, et le retour est consommé.
        var ouverte: Intent? = shadowOf(activite).nextStartedActivity
        while (ouverte != null && ouverte.action != confirmation.action) ouverte = shadowOf(activite).nextStartedActivity
        assertEquals(confirmation.action, ouverte?.action)
        assertEquals(null, MiseAJour.retour.value)
    }

    @Test
    fun unRefusDAndroidEstAffiche() {
        val i = retour(PackageInstaller.STATUS_FAILURE_CONFLICT) { putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "INSTALL_FAILED_UPDATE_INCOMPATIBLE") }
        RetourInstallation().onReceive(ctx, i)
        assertEquals(PackageInstaller.STATUS_FAILURE_CONFLICT, MiseAJour.statutRecu)
        val r = RetourInstallation.interpreter(PackageInstaller.STATUS_FAILURE_CONFLICT, i)
        assertTrue(r is RetourInstall.Echec && "INCOMPATIBLE" in r.message)
    }
}
