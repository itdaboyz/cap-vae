package fr.capvae.ui.pilou

import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animations des décors : chaque scène retire de son dessin fixe les éléments qui bougent,
 * et les redessine en calques dont la position change avec le temps (en secondes).
 * Toutes les coordonnées sont celles du décor (200 x 140).
 */
internal data class Pose(
    val dx: Float = 0f,
    val dy: Float = 0f,
    val rotation: Float = 0f,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val echelleX: Float = 1f,
    val echelleY: Float = 1f,
    val alpha: Float = 1f,
)

internal class Calque(val svg: String, val pose: (Float) -> Pose)

internal class AnimDecor(val retirer: List<String>, val calques: List<Calque>)

// ---------- Petites fonctions de mouvement ----------

/** Position dans le cycle, de 0 à 1. */
internal fun phase(t: Float, periode: Float, decalage: Float = 0f): Float {
    val p = ((t + decalage) / periode) % 1f
    return if (p < 0) p + 1f else p
}

/** Oscillation douce entre -1 et 1. */
internal fun onde(t: Float, periode: Float, decalage: Float = 0f): Float = sin(2 * PI * phase(t, periode, decalage)).toFloat()

/** Interpolation par images clés : des couples (instant du cycle de 0 à 1, valeur), adoucis. */
internal fun cles(p: Float, vararg points: Pair<Float, Float>): Float {
    if (p <= points.first().first) return points.first().second
    for (i in 1 until points.size) {
        val (t1, v1) = points[i]
        val (t0, v0) = points[i - 1]
        if (p <= t1) {
            val x = if (t1 == t0) 1f else (p - t0) / (t1 - t0)
            val doux = x * x * (3 - 2 * x)
            return v0 + (v1 - v0) * doux
        }
    }
    return points.last().second
}

private const val S = """stroke="#3B2440" stroke-width="2" stroke-linejoin="round" stroke-linecap="round""""

private fun etincelle(x: Float, y: Float, couleur: String) =
    """<path d="M$x ${y - 5}l1.5 3.5 3.5 1.5-3.5 1.5-1.5 3.5-1.5-3.5-3.5-1.5 3.5-1.5z" fill="$couleur" stroke="#3B2440" stroke-width="1"/>"""

/** Étincelle qui apparaît, tourne et disparaît vers l'instant [a] du cycle. */
private fun poseEtincelle(t: Float, periode: Float, x: Float, y: Float, a: Float = 0.55f): Pose {
    val p = phase(t, periode)
    val e = cles(p, 0f to 0f, a to 0f, a + 0.1f to 1.2f, a + 0.25f to 0.8f, a + 0.4f to 0f, 1f to 0f)
    return Pose(rotation = p * 120, pivotX = x, pivotY = y, echelleX = e, echelleY = e, alpha = if (e > 0.01f) 1f else 0f)
}

/** Apparition « pop » à l'instant [a] du cycle, puis disparition en fin de cycle. */
private fun posePop(t: Float, periode: Float, x: Float, y: Float, a: Float, decalage: Float = 0f): Pose {
    val p = phase(t, periode, decalage)
    val e = cles(p, 0f to 0f, a to 0f, a + 0.06f to 1.3f, a + 0.1f to 1f, 0.88f to 1f, 1f to 0f)
    return Pose(pivotX = x, pivotY = y, echelleX = e, echelleY = e, alpha = if (e > 0.01f) 1f else 0f)
}

private val PILULES = listOf("#F472B6", "#A78BFA", "#F27059", "#DB2777")

internal val ANIMATIONS: Map<String, AnimDecor> = mapOf(
    // Autoclave : le tambour tourne, la vapeur monte, le voyant clignote.
    "sterilisation" to AnimDecor(
        retirer = listOf(
            """<path d="M128 14q-4-6 0-10M148 14q-4-6 0-10M168 14q-4-6 0-10" fill="none" stroke="#A396A6" stroke-width="2.4" stroke-linecap="round"/>""",
            """<rect x="118" y="104" width="10" height="6" fill="#22C55E"/>""",
        ),
        calques = listOf(
            Calque("""<rect x="138" y="56" width="8" height="5" rx="1.5" fill="#93C5FD" $S/><rect x="151" y="70" width="9" height="5" rx="1.5" fill="#F9A8D4" $S/><path d="M142 74l6-4" stroke="#94A3B8" stroke-width="2.4" stroke-linecap="round"/>""") { t ->
                Pose(rotation = phase(t, 2.4f) * 360, pivotX = 148f, pivotY = 66f)
            },
        ) + listOf(128f to 0f, 148f to 0.7f, 168f to 1.4f).map { (x, d) ->
            Calque("""<path d="M$x 16q-4-6 0-10" fill="none" stroke="#A396A6" stroke-width="2.4" stroke-linecap="round"/>""") { t ->
                val p = phase(t, 2.2f, d)
                Pose(dy = 6 - 16 * p, alpha = cles(p, 0f to 0f, 0.3f to 0.9f, 1f to 0f))
            }
        } + Calque("""<rect x="118" y="104" width="10" height="6" fill="#22C55E"/>""") { t -> Pose(alpha = if (phase(t, 1.2f) < 0.5f) 1f else 0.25f) },
    ),
    // Conditionnement : la presse descend en rythme, les blisters défilent sur le tapis.
    "conditionnement" to AnimDecor(
        retirer = listOf(
            """<g transform="translate(150 78)"><rect width="42" height="16" rx="3" fill="#fff" $S/><ellipse cx="7.0" cy="8" rx="3.4" ry="5" fill="#F9A8D4" stroke="#3B2440" stroke-width="1.4"/><ellipse cx="16.5" cy="8" rx="3.4" ry="5" fill="#F9A8D4" stroke="#3B2440" stroke-width="1.4"/><ellipse cx="26.0" cy="8" rx="3.4" ry="5" fill="#F9A8D4" stroke="#3B2440" stroke-width="1.4"/><ellipse cx="35.5" cy="8" rx="3.4" ry="5" fill="#F9A8D4" stroke="#3B2440" stroke-width="1.4"/></g>""",
            """<path d="M150 28l6-6M160 32l8-3M144 24l1-8" stroke="#F472B6" stroke-width="2.4" stroke-linecap="round"/>""",
        ),
        calques = listOf(
            Calque("""<rect x="114" y="64" width="26" height="8" rx="2" fill="#C4B5FD" $S/>""") { t ->
                Pose(dy = cles(phase(t, 1.5f), 0f to 0f, 0.4f to 0f, 0.48f to 9f, 0.56f to 9f, 0.7f to 0f, 1f to 0f))
            },
        ) + listOf(0f, 1.5f).map { d ->
            Calque("""<rect x="150" y="80" width="34" height="14" rx="3" fill="#fff" $S/>""" + (0..3).joinToString("") { i ->
                """<ellipse cx="${156 + i * 7.4f}" cy="87" rx="2.8" ry="4.2" fill="#F9A8D4" stroke="#3B2440" stroke-width="1.3"/>"""
            }) { t ->
                val p = phase(t, 3f, d)
                Pose(dx = -46 + 64 * p, alpha = cles(p, 0f to 0f, 0.12f to 1f, 0.8f to 1f, 1f to 0f))
            }
        } + Calque("""<path d="M150 28l6-6M160 32l8-3M144 24l1-8" stroke="#F472B6" stroke-width="2.4" stroke-linecap="round"/>""") { t ->
            Pose(alpha = cles(phase(t, 1.5f), 0f to 0.2f, 0.48f to 0.2f, 0.52f to 1f, 0.75f to 0.2f, 1f to 0.2f))
        },
    ),
    // Commandes : un carton arrive sur la pile, « +1 » s'envole, le chariot roule à l'écran.
    "commandes" to AnimDecor(
        retirer = listOf(
            """<path d="M118 44h4l4 11h14l3-8h-19" fill="none" stroke="#9D174D" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/><circle cx="128" cy="59" r="1.8" fill="#9D174D"/><circle cx="138" cy="59" r="1.8" fill="#9D174D"/>""",
        ),
        calques = listOf(
            Calque("""<path d="M118 44h4l4 11h14l3-8h-19" fill="none" stroke="#9D174D" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/><circle cx="128" cy="59" r="1.8" fill="#9D174D"/><circle cx="138" cy="59" r="1.8" fill="#9D174D"/>""") { t ->
                Pose(dx = 2.5f + 2.5f * onde(t, 1.6f))
            },
            Calque("""<rect x="168" y="30" width="20" height="20" rx="2" fill="#FBCFE8" $S/><path d="M168 40h20" stroke="#B4432F" stroke-width="1.4" opacity=".5"/>""") { t ->
                val p = phase(t, 3.2f)
                val chute = if (p < 0.45f) { val x = p / 0.45f; -60 * (1 - x * x) } else 0f
                val ecrase = cles(p, 0f to 1f, 0.45f to 1f, 0.52f to 0.85f, 0.6f to 1f, 1f to 1f)
                Pose(dy = chute, pivotX = 178f, pivotY = 50f, echelleX = 2 - ecrase, echelleY = ecrase, alpha = cles(p, 0f to 0f, 0.1f to 1f, 0.88f to 1f, 1f to 0f))
            },
            Calque("""<path d="M150 25h6M153 22v6M160 22h3v8" fill="none" stroke="#DB2777" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>""") { t ->
                val p = phase(t, 3.2f)
                Pose(dy = cles(p, 0f to 0f, 0.5f to 0f, 0.6f to -6f, 1f to -16f), alpha = cles(p, 0f to 0f, 0.48f to 0f, 0.55f to 1f, 0.8f to 1f, 1f to 0f))
            },
        ),
    ),
    // Dispensation EHPAD : le pilulier se remplit case par case, du lundi au dimanche.
    "ehpad" to AnimDecor(
        retirer = (0 until 7).flatMap { i -> (0 until 4).filter { j -> (i + j) % 3 != 1 }.map { j -> """<circle cx="${109 + i * 12}" cy="${52 + j * 14}" r="2.3" fill="${PILULES[j]}"/>""" } },
        calques = (0 until 7).flatMap { i -> (0 until 4).filter { j -> (i + j) % 3 != 1 }.map { j -> i to j } }.map { (i, j) ->
            val x = 109f + i * 12; val y = 52f + j * 14
            Calque("""<circle cx="$x" cy="$y" r="2.6" fill="${PILULES[j]}"/>""") { t ->
                val p = phase(t, 5.6f)
                val a = (i * 4 + j) * 0.16f / 5.6f
                val e = cles(p, 0f to 0f, a to 0f, a + 0.06f to 1.3f, a + 0.1f to 1f, 0.85f to 1f, 1f to 0f)
                Pose(pivotX = x, pivotY = y, echelleX = e, echelleY = e, alpha = if (e > 0.01f) 1f else 0f)
            }
        },
    ),
    // Dispensation nominative contrôlée : la loupe passe sur chaque bac, une coche apparaît.
    "controle" to AnimDecor(
        retirer = listOf("""<g transform="translate(150 16)"><circle r="13" cx="13" cy="13" fill="#fff" $S/><path d="M7 13l4 4 8-9" stroke="#7C3AED" stroke-width="3" fill="none" stroke-linecap="round"/><path d="M22 22l9 9" stroke="#3B2440" stroke-width="4" stroke-linecap="round"/></g>"""),
        calques = listOf(Triple(120f, 60f, 0.04f), Triple(142f, 60f, 0.29f), Triple(164f, 80f, 0.54f), Triple(142f, 80f, 0.79f)).map { (x, y, a) ->
            Calque("""<circle cx="$x" cy="$y" r="5" fill="#7C3AED"/><path d="M${x - 2.5f} ${y}l1.8 1.8 3.4-3.6" stroke="#fff" stroke-width="1.6" fill="none" stroke-linecap="round"/>""") { t -> posePop(t, 4.8f, x, y, a) }
        } + Calque("""<circle cx="115" cy="63" r="11" fill="#fff" opacity=".55"/><circle cx="115" cy="63" r="11" fill="none" $S/><path d="M123 71l7 7" stroke="#3B2440" stroke-width="4" stroke-linecap="round"/>""") { t ->
            val p = phase(t, 4.8f)
            Pose(dx = cles(p, 0f to 0f, 0.25f to 22f, 0.5f to 44f, 0.75f to 22f, 1f to 0f), dy = cles(p, 0f to 0f, 0.25f to 0f, 0.5f to 20f, 0.75f to 20f, 1f to 0f))
        },
    ),
    // Délivrance : l'ordonnance frémit, la boîte glisse sur le comptoir.
    "delivrance" to AnimDecor(
        retirer = listOf(
            """<g transform="translate(128 56) rotate(8)"><rect width="34" height="44" rx="3" fill="#fff" $S/><path d="M7 10h20M7 17h16M7 24h20M7 31h12" stroke="#A396A6" stroke-width="2"/></g>""",
            """<rect x="150" y="70" width="34" height="22" rx="3" fill="#2563EB" $S/><rect x="150" y="70" width="12" height="22" fill="#FDE047" stroke="none"/><rect x="150" y="70" width="34" height="22" rx="3" fill="none" $S/>""",
        ),
        calques = listOf(
            Calque("""<rect x="128" y="56" width="34" height="44" rx="3" fill="#fff" $S/><path d="M135 66h20M135 73h16M135 80h20M135 87h12" stroke="#A396A6" stroke-width="2"/>""") { t ->
                Pose(rotation = 5.5f + 2.5f * onde(t, 2.8f), pivotX = 145f, pivotY = 100f, dy = -1f + onde(t, 2.8f))
            },
            Calque("""<rect x="150" y="70" width="34" height="22" rx="3" fill="#2563EB" $S/><rect x="151" y="71" width="11" height="20" fill="#FDE047"/><rect x="150" y="70" width="34" height="22" rx="3" fill="none" $S/>""") { t ->
                val p = phase(t, 3.6f)
                Pose(dx = cles(p, 0f to -40f, 0.55f to 0f, 0.8f to 0f, 1f to 30f), alpha = cles(p, 0f to 0f, 0.15f to 1f, 0.8f to 1f, 1f to 0f))
            },
            Calque(etincelle(188f, 64f, "#FDE047")) { t -> poseEtincelle(t, 3.6f, 188f, 64f) },
        ),
    ),
    // Salle blanche : l'air filtré descend dans la hotte.
    "zac" to AnimDecor(
        retirer = listOf("""<path d="M112 40l10-6M118 52l16-10" stroke="#fff" stroke-width="3"/>"""),
        calques = listOf(0f, 0.9f).map { d ->
            Calque("""<path d="M112 40l10-6M118 52l16-10" stroke="#fff" stroke-width="3" stroke-linecap="round"/>""") { t ->
                val p = phase(t, 1.8f, d)
                Pose(dx = 40 * p, dy = 12 * p, alpha = cles(p, 0f to 0f, 0.2f to 1f, 0.7f to 1f, 1f to 0f))
            }
        },
    ),
    // Radiopharmacie : le trèfle tourne doucement et le voyant pulse.
    "radio" to AnimDecor(
        retirer = listOf("""<path d="M148 82l-6-11a12 12 0 0112 0zM148 82l12 1a12 12 0 01-6 10zM148 82l-6 11a12 12 0 01-6-10z" fill="#3B2440"/>"""),
        calques = listOf(
            Calque("""<circle cx="148" cy="82" r="17" fill="#FDE047" opacity=".5"/>""") { t ->
                val e = 1f + 0.12f * (onde(t, 1.8f) + 1)
                Pose(pivotX = 148f, pivotY = 82f, echelleX = e, echelleY = e, alpha = 0.6f - 0.25f * onde(t, 1.8f))
            },
            Calque("""<circle cx="148" cy="82" r="14" fill="#FDE047" $S/><path d="M148 82l-6-11a12 12 0 0112 0zM148 82l12 1a12 12 0 01-6 10zM148 82l-6 11a12 12 0 01-6-10z" fill="#3B2440"/><circle cx="148" cy="82" r="3" fill="#FDE047" stroke="#3B2440" stroke-width="1.5"/>""") { t ->
                Pose(rotation = phase(t, 6f) * 360, pivotX = 148f, pivotY = 82f)
            },
        ),
    ),
    // Dispositifs médicaux : le scanner clignote sur le code-barres.
    "dmi" to AnimDecor(
        retirer = listOf(
            """<path d="M138 44l20 18" stroke="#EF4444" stroke-width="2" stroke-dasharray="4 3"/>""",
            """<path d="M110 40l26 -8 4 12-26 8z" fill="#F472B6" $S/>""",
        ),
        calques = listOf(
            Calque("""<path d="M138 44l20 18" stroke="#EF4444" stroke-width="2" stroke-dasharray="4 3"/><path d="M126 80h50" stroke="#EF4444" stroke-width="2.4" stroke-linecap="round" opacity=".7"/>""") { t ->
                Pose(alpha = cles(phase(t, 1.6f), 0f to 0f, 0.3f to 0f, 0.35f to 1f, 0.6f to 1f, 0.65f to 0f, 1f to 0f))
            },
            Calque("""<path d="M110 40l26 -8 4 12-26 8z" fill="#F472B6" $S/>""") { t ->
                Pose(rotation = 3 * onde(t, 1.6f), pivotX = 112f, pivotY = 46f)
            },
            Calque(etincelle(182f, 56f, "#22C55E")) { t -> poseEtincelle(t, 1.6f, 182f, 56f, 0.4f) },
        ),
    ),
    // Stocks : une boîte saute sur l'étagère, une autre arrive.
    "stocks" to AnimDecor(
        retirer = listOf(
            """<rect x="112" y="26" width="20" height="22" rx="2" fill="#2563EB" $S/>""",
            """<rect x="172" y="60" width="16" height="24" rx="2" fill="#22C55E" $S/>""",
        ),
        calques = listOf(
            Calque("""<rect x="112" y="26" width="20" height="22" rx="2" fill="#2563EB" $S/>""") { t ->
                val p = phase(t, 2.4f)
                Pose(dy = cles(p, 0f to 0f, 0.6f to 0f, 0.72f to -7f, 0.84f to 0f, 1f to 0f), pivotX = 122f, pivotY = 48f,
                    echelleY = cles(p, 0f to 1f, 0.84f to 1f, 0.88f to 0.88f, 0.94f to 1f, 1f to 1f))
            },
            Calque("""<rect x="172" y="60" width="16" height="24" rx="2" fill="#22C55E" $S/>""") { t ->
                val p = phase(t, 4.8f)
                Pose(dx = cles(p, 0f to 40f, 0.3f to 0f, 0.9f to 0f, 1f to 0f), alpha = cles(p, 0f to 0f, 0.15f to 1f, 1f to 1f))
            },
        ),
    ),
    // Contrôle qualité : la boîte de Petri pulse sous le microscope.
    "qualite" to AnimDecor(
        retirer = listOf("""<circle cx="122" cy="62" r="10" fill="#FBCFE8" $S/><path d="M117 62h10M122 57v10" stroke="#3B2440" stroke-width="1.6"/>"""),
        calques = listOf(
            Calque("""<circle cx="122" cy="62" r="10" fill="#FBCFE8" $S/><path d="M117 62h10M122 57v10" stroke="#3B2440" stroke-width="1.6"/>""") { t ->
                val e = 1f + 0.06f * onde(t, 2f)
                Pose(pivotX = 122f, pivotY = 62f, echelleX = e, echelleY = e, rotation = 8 * onde(t, 4f))
            },
            Calque(etincelle(160f, 30f, "#C4B5FD")) { t -> poseEtincelle(t, 2.6f, 160f, 30f) },
        ),
    ),
    // Formation : les lignes s'écrivent au tableau.
    "formation" to AnimDecor(
        retirer = listOf("""<path d="M114 32h40M114 44h56M114 56h30" stroke="#fff" stroke-width="2.4" stroke-linecap="round"/>"""),
        calques = listOf(Triple(32f, 40f, 0f), Triple(44f, 56f, 0.25f), Triple(56f, 30f, 0.5f)).map { (y, l, a) ->
            Calque("""<path d="M114 ${y}h$l" stroke="#fff" stroke-width="2.4" stroke-linecap="round"/>""") { t ->
                val p = phase(t, 4.4f)
                Pose(pivotX = 114f, pivotY = y, echelleX = cles(p, 0f to 0.01f, a to 0.01f, a + 0.2f to 1f, 0.9f to 1f, 1f to 0.01f), alpha = cles(p, 0f to 0f, a to 0f, a + 0.02f to 1f, 0.9f to 1f, 1f to 0f))
            }
        },
    ),
    // Nuit : les étoiles scintillent, le café fume.
    "nuit" to AnimDecor(
        retirer = listOf(
            """<circle cx="120" cy="20" r="2" fill="#fff"/><circle cx="140" cy="48" r="1.6" fill="#fff"/><circle cx="186" cy="62" r="1.8" fill="#fff"/>""",
            """<path d="M138 78q-3-5 0-9M150 78q-3-5 0-9" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round"/>""",
        ),
        calques = listOf(Triple(120f, 20f, 0f), Triple(140f, 48f, 0.6f), Triple(186f, 62f, 1.2f)).map { (x, y, d) ->
            Calque("""<circle cx="$x" cy="$y" r="2" fill="#fff"/>""") { t ->
                val e = 0.8f + 0.35f * onde(t, 1.8f, d)
                Pose(pivotX = x, pivotY = y, echelleX = e, echelleY = e, alpha = 0.55f + 0.45f * onde(t, 1.8f, d))
            }
        } + listOf(138f to 0f, 150f to 0.9f).map { (x, d) ->
            Calque("""<path d="M$x 78q-3-5 0-9" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round"/>""") { t ->
                val p = phase(t, 1.8f, d)
                Pose(dy = 4 - 10 * p, alpha = cles(p, 0f to 0f, 0.3f to 1f, 1f to 0f))
            }
        },
    ),
    // Jury : les membres du jury posent leurs questions à tour de rôle.
    "jury" to AnimDecor(
        retirer = emptyList(),
        calques = listOf(136f to 0f, 174f to 0.5f).map { (x, a) ->
            Calque("""<rect x="${x - 10}" y="14" width="20" height="12" rx="6" fill="#fff" $S/><circle cx="${x - 5}" cy="20" r="1.4" fill="#3B2440"/><circle cx="$x" cy="20" r="1.4" fill="#3B2440"/><circle cx="${x + 5}" cy="20" r="1.4" fill="#3B2440"/>""") { t ->
                val p = phase(t, 4f)
                val e = cles(p, 0f to 0f, a to 0f, a + 0.05f to 1f, a + 0.4f to 1f, a + 0.45f to 0f, 1f to 0f)
                Pose(pivotX = x, pivotY = 26f, echelleX = e, echelleY = e, alpha = if (e > 0.01f) 1f else 0f)
            }
        },
    ),
    // Conciliation : la coche apparaît, le flacon s'agite.
    "conciliation" to AnimDecor(
        retirer = listOf(
            """<path d="M122 86l6 6 10-12" stroke="#22C55E" stroke-width="3" fill="none" stroke-linecap="round"/>""",
            """<rect x="164" y="84" width="22" height="30" rx="5" fill="#FB923C" $S/><rect x="162" y="78" width="26" height="9" rx="3" fill="#fff" $S/>""",
        ),
        calques = listOf(
            Calque("""<path d="M122 86l6 6 10-12" stroke="#22C55E" stroke-width="3" fill="none" stroke-linecap="round"/>""") { t -> posePop(t, 3f, 129f, 86f, 0.3f) },
            Calque("""<rect x="164" y="84" width="22" height="30" rx="5" fill="#FB923C" $S/><rect x="162" y="78" width="26" height="9" rx="3" fill="#fff" $S/>""") { t ->
                val p = phase(t, 3f)
                Pose(rotation = if (p in 0.6f..0.8f) 6 * sin((p - 0.6f) * 50) else 0f, pivotX = 175f, pivotY = 114f)
            },
        ),
    ),
    // Entretien : les points de la bulle s'animent comme une conversation.
    "entretien" to AnimDecor(
        retirer = listOf("""<circle cx="108" cy="35" r="3" fill="#3B2440"/><circle cx="119" cy="35" r="3" fill="#3B2440"/><circle cx="130" cy="35" r="3" fill="#3B2440"/>"""),
        calques = listOf(108f to 0f, 119f to 0.15f, 130f to 0.3f).map { (x, d) ->
            Calque("""<circle cx="$x" cy="35" r="3" fill="#3B2440"/>""") { t ->
                Pose(dy = cles(phase(t, 1.2f, -d * 1.2f), 0f to 0f, 0.15f to -4f, 0.3f to 0f, 1f to 0f))
            }
        },
    ),
    // Environnement : les pilules sautillent dans le bac, l'écran défile.
    "environnement" to AnimDecor(
        retirer = listOf("""<circle cx="138" cy="90" r="3" fill="#F472B6"/><circle cx="152" cy="88" r="2.4" fill="#A78BFA"/><circle cx="162" cy="92" r="3.2" fill="#22C55E"/>"""),
        calques = listOf(Triple(138f, 90f, 3f) to "#F472B6", Triple(152f, 88f, 2.4f) to "#A78BFA", Triple(162f, 92f, 3.2f) to "#22C55E").mapIndexed { i, (c, couleur) ->
            Calque("""<circle cx="${c.first}" cy="${c.second}" r="${c.third}" fill="$couleur"/>""") { t ->
                Pose(dy = cles(phase(t, 1.4f, i * 0.35f), 0f to 0f, 0.2f to -6f, 0.4f to 0f, 1f to 0f))
            }
        },
    ),
    // Transmissions : les ondes partent de Pilou.
    "transmissions" to AnimDecor(
        retirer = listOf("""<path d="M92 30q8-10 16 0M88 22q12-16 24 0" fill="none" stroke="#F472B6" stroke-width="3" stroke-linecap="round"/>"""),
        calques = listOf("""<path d="M92 30q8-10 16 0" fill="none" stroke="#F472B6" stroke-width="3" stroke-linecap="round"/>""" to 0f,
            """<path d="M88 22q12-16 24 0" fill="none" stroke="#F472B6" stroke-width="3" stroke-linecap="round"/>""" to 0.3f).map { (svg, a) ->
            Calque(svg) { t -> Pose(alpha = cles(phase(t, 1.6f), 0f to 0.15f, a to 0.15f, a + 0.15f to 1f, a + 0.5f to 0.15f, 1f to 0.15f)) }
        },
    ),
    // Recherche : le curseur clignote et la ligne s'écrit à l'écran.
    "recherche" to AnimDecor(
        retirer = listOf("""<path d="M126 80h40M126 88h28" stroke="#fff" stroke-width="3" stroke-linecap="round"/>"""),
        calques = listOf(
            Calque("""<path d="M126 80h40" stroke="#fff" stroke-width="3" stroke-linecap="round"/>""") { Pose() },
            Calque("""<path d="M126 88h28" stroke="#fff" stroke-width="3" stroke-linecap="round"/>""") { t ->
                Pose(pivotX = 126f, pivotY = 88f, echelleX = cles(phase(t, 3f), 0f to 0.05f, 0.6f to 1f, 0.9f to 1f, 1f to 0.05f))
            },
            Calque("""<path d="M158 84v8" stroke="#334155" stroke-width="2" stroke-linecap="round"/>""") { t ->
                val p = phase(t, 3f)
                Pose(dx = cles(p, 0f to -28f, 0.6f to 0f, 0.9f to 0f, 1f to -28f), alpha = if (phase(t, 0.8f) < 0.5f) 1f else 0f)
            },
        ),
    ),
    // Amélioration des pratiques : les coches apparaissent une à une.
    "amelioration" to AnimDecor(
        retirer = listOf("""<path d="M124 46l5 5 9-10M124 66l5 5 9-10M124 86l5 5 9-10" stroke="#22C55E" stroke-width="3" fill="none" stroke-linecap="round"/>"""),
        calques = listOf(46f to 0.1f, 66f to 0.3f, 86f to 0.5f).map { (y, a) ->
            Calque("""<path d="M124 ${y}l5 5 9-10" stroke="#22C55E" stroke-width="3" fill="none" stroke-linecap="round"/>""") { t -> posePop(t, 3.6f, 131f, y, a) }
        },
    ),
    // Projet : le nuage du diplôme flotte et les petites bulles respirent.
    "projet" to AnimDecor(
        retirer = listOf(
            """<path d="M120 60a16 16 0 010-32a20 20 0 0138-6a16 16 0 0124 18a12 12 0 01-6 20z" fill="#fff" $S/><path d="M138 38l12-5 12 5-12 5z" fill="#1E293B"/><path d="M144 41v5q6 3 12 0v-5" fill="#1E293B"/>""",
            """<circle cx="110" cy="72" r="4" fill="#fff" $S/><circle cx="102" cy="82" r="2.6" fill="#fff" $S/>""",
        ),
        calques = listOf(
            Calque("""<path d="M120 60a16 16 0 010-32a20 20 0 0138-6a16 16 0 0124 18a12 12 0 01-6 20z" fill="#fff" $S/><path d="M138 38l12-5 12 5-12 5z" fill="#1E293B"/><path d="M144 41v5q6 3 12 0v-5" fill="#1E293B"/>""") { t ->
                Pose(dy = 2.5f * onde(t, 3.2f), dx = 1.5f * onde(t, 6.4f))
            },
            Calque("""<circle cx="110" cy="72" r="4" fill="#fff" $S/>""") { t -> val e = 1f + 0.15f * onde(t, 1.6f); Pose(pivotX = 110f, pivotY = 72f, echelleX = e, echelleY = e) },
            Calque("""<circle cx="102" cy="82" r="2.6" fill="#fff" $S/>""") { t -> val e = 1f + 0.2f * onde(t, 1.6f, 0.4f); Pose(pivotX = 102f, pivotY = 82f, echelleX = e, echelleY = e) },
        ),
    ),
    // Rétrocession : la sacoche avance vers le patient, avec une étincelle.
    "retrocession" to AnimDecor(
        retirer = listOf("""<rect x="92" y="64" width="26" height="28" rx="3" fill="#fff" $S/><path d="M98 64v-5a7 7 0 0114 0v5" fill="none" $S/><path d="M105 72v12M99 78h12" stroke="#DB2777" stroke-width="3" stroke-linecap="round"/>"""),
        calques = listOf(
            Calque("""<rect x="92" y="64" width="26" height="28" rx="3" fill="#fff" $S/><path d="M98 64v-5a7 7 0 0114 0v5" fill="none" $S/><path d="M105 72v12M99 78h12" stroke="#DB2777" stroke-width="3" stroke-linecap="round"/>""") { t ->
                val p = phase(t, 3.4f)
                Pose(dx = cles(p, 0f to 0f, 0.35f to 14f, 0.7f to 14f, 1f to 0f), dy = cles(p, 0f to 0f, 0.17f to -4f, 0.35f to 0f, 1f to 0f))
            },
            Calque(etincelle(140f, 56f, "#F472B6")) { t -> poseEtincelle(t, 3.4f, 140f, 56f, 0.38f) },
        ),
    ),
    // Dispensation globale : la seringue oscille, une boîte saute sur l'étagère.
    "globale" to AnimDecor(
        retirer = listOf(
            """<g transform="translate(146 64) rotate(-20)"><rect width="26" height="6" rx="2" fill="#fff" $S/><path d="M26 3h6M-4 3h4" stroke="#3B2440" stroke-width="2" stroke-linecap="round"/></g>""",
            """<rect x="156" y="28" width="22" height="18" rx="2" fill="#FFE4DC" $S/>""",
        ),
        calques = listOf(
            Calque("""<g transform="translate(146 64) rotate(-20)"><rect width="26" height="6" rx="2" fill="#fff" $S/><path d="M26 3h6M-4 3h4" stroke="#3B2440" stroke-width="2" stroke-linecap="round"/></g>""") { t ->
                Pose(rotation = 6 * onde(t, 2.4f), pivotX = 159f, pivotY = 62f)
            },
            Calque("""<rect x="156" y="28" width="22" height="18" rx="2" fill="#FFE4DC" $S/>""") { t ->
                val p = phase(t, 2.8f)
                Pose(dy = cles(p, 0f to 0f, 0.55f to 0f, 0.68f to -6f, 0.8f to 0f, 1f to 0f))
            },
        ),
    ),
)

// ---------- Dessin ----------

/** Le décor sans les éléments qui bougent. */
internal fun decorFixeSvg(id: String): String {
    var svg = decorSvg(id)
    ANIMATIONS[id]?.retirer?.forEach { svg = svg.replace(it, "") }
    return svg
}

internal fun calqueSvg(svg: String) = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 140">$svg</svg>"""

/** Temps écoulé en secondes, mis à jour à chaque image quand les animations sont actives (sinon figé à [figé]). */
@androidx.compose.runtime.Composable
internal fun rememberTemps(fige: Float = 1.3f): androidx.compose.runtime.State<Float> {
    val anime = LocalAnimations.current
    val temps = androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(fige) }
    if (anime) androidx.compose.runtime.LaunchedEffect(Unit) {
        val debut = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            androidx.compose.runtime.withFrameNanos { temps.floatValue = (it - debut) / 1e9f + fige }
            // Rend la main entre deux images (sinon les tests Robolectric tournent sans fin).
            kotlinx.coroutines.delay(1)
        }
    }
    return temps
}

/** Dessine un décor et ses calques animés dans une zone 200 x 140 (lecture du temps au moment du dessin). */
@androidx.compose.runtime.Composable
internal fun DecorAnime(id: String, temps: androidx.compose.runtime.State<Float>, modifier: androidx.compose.ui.Modifier) {
    val fixe = androidx.compose.runtime.remember(id) { DessinSvg.lire(decorFixeSvg(id)) }
    val calques = androidx.compose.runtime.remember(id) { ANIMATIONS[id]?.calques.orEmpty().map { DessinSvg.lire(calqueSvg(it.svg)) to it.pose } }
    androidx.compose.foundation.Canvas(modifier) {
        fixe.dessiner(this)
        if (calques.isEmpty()) return@Canvas
        val t = temps.value
        val k = size.width / 200f
        for ((dessin, mouvement) in calques) {
            val p = mouvement(t)
            if (p.alpha <= 0.01f) continue
            val pivot = androidx.compose.ui.geometry.Offset(p.pivotX * k, p.pivotY * k)
            withTransform({
                translate(p.dx * k, p.dy * k)
                if (p.rotation != 0f) rotate(p.rotation, pivot)
                if (p.echelleX != 1f || p.echelleY != 1f) scale(p.echelleX, p.echelleY, pivot)
            }) { dessin.dessiner(this, alpha = p.alpha.coerceIn(0f, 1f)) }
        }
    }
}

/** Pilou respire et se penche régulièrement vers son poste. */
internal fun respiration(t: Float): Float = onde(t, 2.6f)
internal fun penche(t: Float): Float = cles(phase(t, 4.2f), 0f to 0f, 0.62f to 0f, 0.68f to 6f, 0.74f to 2f, 0.8f to 7f, 0.88f to 0f, 1f to 0f)
