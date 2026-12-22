package fr.capvae

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import fr.capvae.update.MiseAJour
import fr.capvae.update.RetourInstall
import kotlinx.coroutines.launch
import fr.capvae.notif.Rappels
import fr.capvae.ui.App
import fr.capvae.ui.CapTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    private val permissionNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Rappels.creerCanaux(this)
        Rappels.planifier(this)
        if (Build.VERSION.SDK_INT >= 33) permissionNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        recevoir(intent)
        // Si « Supprimer les animations » est activé dans Android, Pilou et ses scènes restent immobiles.
        val animations = android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        setContent {
            CapTheme {
                androidx.compose.runtime.CompositionLocalProvider(fr.capvae.ui.pilou.LocalAnimations provides animations) { App(vm) }
            }
        }
        suivreInstallation()
    }

    /** Ouvre la confirmation d'installation d'Android depuis l'activité visible (toujours autorisé). */
    private fun suivreInstallation() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                MiseAJour.retour.collect { r ->
                    when (r) {
                        null -> Unit
                        is RetourInstall.Confirmation -> {
                            MiseAJour.retour.value = null
                            runCatching { startActivity(r.intent); vm.confirmationOuverte = true }
                                .onFailure { vm.echecMaj("Android n'a pas ouvert l'installation (${it.javaClass.simpleName}).") }
                        }
                        is RetourInstall.Echec -> { MiseAJour.retour.value = null; vm.echecMaj(r.message) }
                        RetourInstall.Reussi -> MiseAJour.retour.value = null
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recevoir(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.auDemarrage()
    }

    /** Fichier Word reçu par « Partager » ou « Ouvrir avec ». */
    private fun recevoir(intent: Intent?) {
        val uri: Uri? = when (intent?.action) {
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33)
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
            Intent.ACTION_VIEW -> intent.data
            else -> null
        }
        if (uri != null) {
            vm.choisirDocument(uri, persistant = false)
            intent?.action = null
        }
    }
}
