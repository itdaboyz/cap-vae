package fr.capvae.ui.pilou

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Petit moteur SVG pour dessiner Pilou et ses décors avec Compose : il ne gère que ce
 * dont les dessins ont besoin (svg imbriqués, g, rect, circle, ellipse, path, translate,
 * rotate, scale, remplissage, contour, opacité et pointillés).
 */
class DessinSvg internal constructor(val largeur: Float, val hauteur: Float, internal val formes: List<Forme>) {

    internal class Forme(
        val chemin: Path,
        val fond: Color?,
        val contour: Color?,
        val epaisseur: Float,
        val opacite: Float,
        val pointilles: FloatArray?,
        val arrondi: Boolean,
    )

    /** Dessine le SVG dans la zone [rect] en gardant ses proportions. */
    fun dessiner(scope: DrawScope, rect: Rect = Rect(Offset.Zero, scope.size), alpha: Float = 1f) = with(scope) {
        val echelle = minOf(rect.width / largeur, rect.height / hauteur)
        val dx = rect.left + (rect.width - largeur * echelle) / 2
        val dy = rect.top + (rect.height - hauteur * echelle) / 2
        val agrandir = Matrix().apply { scale(echelle, echelle) }
        val placer = Matrix().apply { translate(dx, dy) }
        for (f in formes) {
            val p = Path().apply { addPath(f.chemin) }
            p.transform(agrandir)
            p.transform(placer)
            f.fond?.let { drawPath(p, it, alpha = f.opacite * alpha, style = Fill) }
            f.contour?.let {
                drawPath(
                    p, it, alpha = f.opacite * alpha,
                    style = Stroke(
                        width = f.epaisseur * echelle,
                        cap = if (f.arrondi) StrokeCap.Round else StrokeCap.Butt,
                        join = StrokeJoin.Round,
                        pathEffect = f.pointilles?.let { d -> PathEffect.dashPathEffect(FloatArray(d.size) { d[it] * echelle }) },
                    ),
                )
            }
        }
    }

    companion object {
        private val cache = HashMap<String, DessinSvg>()

        fun lire(svg: String): DessinSvg = synchronized(cache) { cache.getOrPut(svg) { analyser(svg) } }

        private fun analyser(svg: String): DessinSvg {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(svg.toByteArray()))
            val racine = doc.documentElement
            val vb = racine.getAttribute("viewBox").split(Regex("[ ,]+")).mapNotNull { it.toFloatOrNull() }
            val (l, h) = if (vb.size == 4) vb[2] to vb[3] else (racine.num("width", 100f) to racine.num("height", 100f))
            val formes = mutableListOf<Forme>()
            parcourir(racine, emptyList(), Style(), formes, racine = true)
            return DessinSvg(l, h, formes)
        }

        private data class Style(
            val fond: String? = "#000",
            val contour: String? = null,
            val epaisseur: Float = 1f,
            val opacite: Float = 1f,
            val pointilles: FloatArray? = null,
            val arrondi: Boolean = false,
        )

        private fun Element.num(nom: String, defaut: Float = 0f) = getAttribute(nom).removeSuffix("px").toFloatOrNull() ?: defaut

        private fun styleDe(e: Element, parent: Style): Style {
            fun a(n: String) = e.getAttribute(n).takeIf { it.isNotEmpty() }
            return parent.copy(
                fond = a("fill") ?: parent.fond,
                contour = a("stroke") ?: parent.contour,
                epaisseur = a("stroke-width")?.toFloatOrNull() ?: parent.epaisseur,
                opacite = parent.opacite * (a("opacity")?.toFloatOrNull() ?: 1f),
                pointilles = a("stroke-dasharray")?.split(Regex("[ ,]+"))?.mapNotNull { it.toFloatOrNull() }?.toFloatArray() ?: parent.pointilles,
                arrondi = a("stroke-linecap")?.let { it == "round" } ?: parent.arrondi,
            )
        }

        /** Étapes simples d'une transformation SVG, dans l'ordre où elles s'appliquent au dessin. */
        private fun etapes(t: String): List<Matrix> {
            val liste = mutableListOf<Matrix>()
            Regex("""(translate|rotate|scale)\(([^)]*)\)""").findAll(t).forEach { r ->
                val v = r.groupValues[2].split(Regex("[ ,]+")).mapNotNull { it.toFloatOrNull() }
                val ops = when (r.groupValues[1]) {
                    "translate" -> listOf(Matrix().apply { translate(v.getOrElse(0) { 0f }, v.getOrElse(1) { 0f }) })
                    "scale" -> listOf(Matrix().apply { scale(v.getOrElse(0) { 1f }, v.getOrElse(1) { v.getOrElse(0) { 1f } }) })
                    else -> if (v.size >= 3) listOf(
                        Matrix().apply { translate(-v[1], -v[2]) },
                        Matrix().apply { rotateZ(v[0]) },
                        Matrix().apply { translate(v[1], v[2]) },
                    ) else listOf(Matrix().apply { rotateZ(v.getOrElse(0) { 0f }) })
                }
                liste += ops
            }
            // En SVG, la transformation la plus à droite s'applique en premier.
            return groupesInverses(t, liste)
        }

        private fun groupesInverses(t: String, liste: List<Matrix>): List<Matrix> {
            // Chaque fonction peut donner plusieurs étapes (rotation autour d'un point) : on inverse par fonction.
            val tailles = Regex("""(translate|rotate|scale)\(([^)]*)\)""").findAll(t).map { r ->
                if (r.groupValues[1] == "rotate" && r.groupValues[2].split(Regex("[ ,]+")).count { it.isNotEmpty() } >= 3) 3 else 1
            }.toList()
            val groupes = mutableListOf<List<Matrix>>()
            var i = 0
            for (n in tailles) { groupes += liste.subList(i, i + n); i += n }
            return groupes.reversed().flatten()
        }

        private fun couleur(s: String?): Color? {
            if (s == null || s == "none" || s == "transparent") return null
            val hex = s.removePrefix("#")
            val plein = when (hex.length) {
                3 -> hex.map { "$it$it" }.joinToString("")
                6 -> hex
                else -> return null
            }
            return Color(("ff$plein").toLong(16).toInt())
        }

        private fun parcourir(e: Element, parent: List<Matrix>, styleParent: Style, formes: MutableList<Forme>, racine: Boolean = false) {
            var m = parent
            val style = styleDe(e, styleParent)
            if (e.hasAttribute("transform")) m = etapes(e.getAttribute("transform")) + m
            if (e.tagName == "svg" && !racine) {
                // svg imbriqué : position, taille et viewBox.
                val vb = e.getAttribute("viewBox").split(Regex("[ ,]+")).mapNotNull { it.toFloatOrNull() }
                val w = e.num("width", vb.getOrElse(2) { 100f })
                val h = e.num("height", vb.getOrElse(3) { 100f })
                val locale = listOfNotNull(
                    if (vb.size == 4) Matrix().apply { scale(w / vb[2], h / vb[3]) } else null,
                    Matrix().apply { translate(e.num("x"), e.num("y")) },
                )
                m = locale + m
            }
            val chemin: Path? = when (e.tagName) {
                "path" -> PathParser().parsePathString(normaliserArcs(e.getAttribute("d"))).toPath()
                "rect" -> Path().apply {
                    val r = e.num("rx")
                    val rect = Rect(e.num("x"), e.num("y"), e.num("x") + e.num("width"), e.num("y") + e.num("height"))
                    addRoundRect(RoundRect(rect, CornerRadius(r, e.num("ry", r))))
                }
                "circle" -> Path().apply {
                    val r = e.num("r")
                    addOval(Rect(e.num("cx") - r, e.num("cy") - r, e.num("cx") + r, e.num("cy") + r))
                }
                "ellipse" -> Path().apply {
                    val rx = e.num("rx"); val ry = e.num("ry")
                    addOval(Rect(e.num("cx") - rx, e.num("cy") - ry, e.num("cx") + rx, e.num("cy") + ry))
                }
                else -> null
            }
            if (chemin != null) {
                m.forEach { chemin.transform(it) }
                formes += Forme(
                    chemin, couleur(style.fond), couleur(style.contour), style.epaisseur * echelleDe(m),
                    style.opacite, style.pointilles, style.arrondi,
                )
            }
            var n: Node? = e.firstChild
            while (n != null) {
                if (n is Element) parcourir(n, m, style, formes)
                n = n.nextSibling
            }
        }

        /** Facteur d'agrandissement d'une matrice (pour l'épaisseur des traits). */
        private fun echelleDe(m: List<Matrix>): Float {
            var o = Offset.Zero
            var x = Offset(1f, 0f)
            m.forEach { o = it.map(o); x = it.map(x) }
            return (x - o).getDistance()
        }
    }
}

/**
 * Le SVG compact écrit les drapeaux des arcs collés (« a27 27 0 0154 0 » = drapeaux 0 et 1, puis 54 0),
 * ce que le lecteur de chemins de Compose ne comprend pas : on les sépare.
 */
internal fun normaliserArcs(d: String): String {
    if (d.none { it == 'a' || it == 'A' }) return d
    val sortie = StringBuilder()
    var i = 0
    fun espaces() { while (i < d.length && (d[i] == ' ' || d[i] == ',' || d[i] == '\n' || d[i] == '\t')) i++ }
    fun nombre(): String {
        espaces()
        val debut = i
        if (i < d.length && (d[i] == '-' || d[i] == '+')) i++
        var point = false
        while (i < d.length) {
            val c = d[i]
            if (c.isDigit()) i++
            else if (c == '.' && !point) { point = true; i++ }
            else if ((c == 'e' || c == 'E') && i + 1 < d.length) { i++; if (d[i] == '-' || d[i] == '+') i++ }
            else break
        }
        return d.substring(debut, i)
    }
    fun drapeau(): String { espaces(); return if (i < d.length && (d[i] == '0' || d[i] == '1')) d[i++].toString() else nombre() }
    while (i < d.length) {
        val c = d[i]
        if (c == 'a' || c == 'A') {
            sortie.append(c); i++
            while (true) {
                espaces()
                if (i >= d.length || !(d[i].isDigit() || d[i] == '-' || d[i] == '.' || d[i] == '+')) break
                val rx = nombre(); val ry = nombre(); val rot = nombre()
                val grand = drapeau(); val sens = drapeau()
                val x = nombre(); val y = nombre()
                sortie.append("$rx $ry $rot $grand $sens $x $y ")
            }
        } else { sortie.append(c); i++ }
    }
    return sortie.toString()
}
