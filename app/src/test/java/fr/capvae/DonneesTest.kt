package fr.capvae

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import fr.capvae.data.Note
import fr.capvae.data.Store
import fr.capvae.notif.Rappels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

/** Sauvegarde, restauration et relance la veille du jour d'écriture. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DonneesTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun uneSauvegardeSeRestaureEtGardeLeLivretDuTelephone() {
        val store = Store.get(ctx)
        store.maj { it.copy(prenom = "Camille", accueilFait = true, notes = listOf(Note(1, 1, null, "Double contrôle d'une préparation")), docNom = "ancien.docx") }
        val sauvegarde = store.exporter()
        store.maj { it.copy(prenom = "", notes = emptyList(), docNom = "livret-actuel.docx") }

        store.importer(sauvegarde)
        val e = store.etat.value
        assertEquals("Camille", e.prenom)
        assertEquals(1, e.notes.size)
        assertEquals("livret-actuel.docx", e.docNom)
        assertNull(e.enCours)

        val refus = runCatching { store.importer("{\"rien\":1}") }
        assertTrue(refus.isFailure)
        assertEquals("Camille", store.etat.value.prenom)
    }

    @Test
    fun pilouRelanceLaVeilleDuJourDEcriture() {
        val store = Store.get(ctx)
        val lundi = LocalDate.of(2027, 1, 4)
        store.maj { fr.capvae.logic.Jeu.preparerSemaine(it.copy(accueilFait = true, rappelsActifs = true, jourEcriture = 3, rappelHeure = 19), lundi) }
        // Mercredi = jour d'écriture : relance le mardi soir, pas avant 19 h, et plus le jeudi.
        assertNull(Rappels.choisirRappel(ctx, LocalTime.of(18, 0), lundi.plusDays(1)))
        assertTrue(Rappels.choisirRappel(ctx, LocalTime.of(19, 30), lundi.plusDays(1))!!.first.startsWith("veille-"))
        assertNull(Rappels.choisirRappel(ctx, LocalTime.of(20, 0), lundi.plusDays(3)))
    }
}
