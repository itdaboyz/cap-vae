package fr.capvae

import fr.capvae.ui.pilou.ANIMATIONS
import fr.capvae.ui.pilou.PilouData
import fr.capvae.ui.pilou.decorSvg
import fr.capvae.ui.pilou.phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chaque scène animée retire bien de son décor les éléments qu'elle redessine en mouvement. */
class AnimationsTest {
    @Test
    fun toutesLesScenesSontAnimees() {
        assertEquals(PilouData.decors.keys, ANIMATIONS.keys)
    }

    @Test
    fun lesElementsMobilesExistentDansLeDecor() {
        ANIMATIONS.forEach { (id, a) ->
            val svg = decorSvg(id)
            a.retirer.forEach { assertTrue("$id : élément introuvable : ${it.take(60)}", it in svg) }
            assertTrue("$id : aucun calque", a.calques.isNotEmpty())
        }
    }

    @Test
    fun lesPosesRestentRaisonnables() {
        ANIMATIONS.forEach { (id, a) ->
            a.calques.forEach { c ->
                (0 until 120).forEach { i ->
                    val p = c.pose(i * 0.1f)
                    assertTrue("$id : alpha ${p.alpha}", p.alpha in -0.01f..1.01f)
                    assertTrue("$id : déplacement", kotlin.math.abs(p.dx) <= 70 && kotlin.math.abs(p.dy) <= 70)
                }
            }
        }
        assertEquals(0.25f, phase(1.25f, 1f), 1e-4f)
    }
}
