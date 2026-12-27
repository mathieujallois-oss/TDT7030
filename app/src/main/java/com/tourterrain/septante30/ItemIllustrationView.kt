package com.tourterrain.septante30

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Image de chaque item, dessinée dans l'application (aucun fichier
 * externe, aucun réseau) : un pictogramme en scène, propre à l'item,
 * aux couleurs de son pilier. Les 40 items du catalogue ont chacun
 * leur scène ; un item ajouté ou renommé retombe sur une scène
 * choisie d'après ses mots-clés, puis d'après son pilier.
 */
class ItemIllustrationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var scene: String = "chart"
        set(value) {
            field = value
            invalidate()
        }

    var accent: Int = 0xFF219653.toInt()
        set(value) {
            field = value
            invalidate()
        }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    companion object {
        // Une scène par item du catalogue d'origine (par identifiant,
        // donc l'image suit l'item même si son intitulé est modifié).
        private val SCENE_BY_ID = mapOf(
            "item_1" to "chart",          // F0 + F1 + F2, graphique
            "item_2" to "klt",            // conditionnement, boîtes KLT
            "item_3" to "client",         // incident client externe
            "item_4" to "retouche",       // transmission en retouche
            "item_5" to "shieldCheck",    // sécurisation
            "item_6" to "absent",         // moniteur absent
            "item_7" to "breakdown",      // machine en panne
            "item_8" to "truck",          // livraison client
            "item_9" to "signals",        // irritants, signaux faibles
            "item_10" to "rules",         // règles de sécurité
            "item_11" to "tidy",          // 3S propre, rangé, ordonné
            "item_12" to "talkSafety",    // échanges sécurité
            "item_13" to "nearMiss",      // presqu'accident
            "item_14" to "docs",          // remplissage de documents
            "item_15" to "talkQuality",   // échanges qualité
            "item_16" to "rejectBin",     // bac à rebuts
            "item_17" to "escalation",    // escalades
            "item_18" to "change",       // points de changement
            "item_19" to "praise",        // renforcements positifs
            "item_20" to "management",    // système de management
            "item_21" to "forklift",      // écarts du cariste
            "item_22" to "zoning",        // zoning
            "item_23" to "audit",         // audit 5S
            "item_24" to "safetyTour",    // safety tour
            "item_25" to "board",         // tableau Kamishibai / TPM
            "item_26" to "ats",           // conformité ATS
            "item_27" to "pedestrian",    // piétons et allées
            "item_28" to "phone",         // téléphone
            "item_29" to "vest",          // gilet en zone logistique
            "item_30" to "forkliftCheck", // conformité des engins
            "item_31" to "forkliftState", // état de l'engin
            "item_32" to "environment",   // écarts environnementaux
            "item_33" to "forkliftClean", // propreté du chariot
            "item_34" to "training",      // plan de formation
            "item_35" to "crash",         // choc chariot
            "item_36" to "stacking",      // gerbage, stabilité
            "item_37" to "deliveryCart",  // chariots de livraison
            "item_38" to "barcode",       // identification des US
            "item_39" to "inventory",     // inventaire, stock
            "item_40" to "picking"        // préparation interne
        )

        fun sceneFor(item: MeasureItem): String {
            SCENE_BY_ID[item.id]?.let { return it }
            val t = item.title.lowercase()
            return when {
                "chariot" in t || "cariste" in t || "engin" in t -> "forklift"
                "téléphone" in t || "telephone" in t -> "phone"
                "gilet" in t -> "vest"
                "piéton" in t || "pieton" in t || "allée" in t -> "pedestrian"
                "livraison" in t || "camion" in t -> "truck"
                "machine" in t || "panne" in t -> "breakdown"
                "document" in t || "doc" in t -> "docs"
                "formation" in t -> "training"
                "environnement" in t || "fuite" in t || "énergie" in t -> "environment"
                "stock" in t || "inventaire" in t -> "inventory"
                "préparation" in t || "preparation" in t -> "picking"
                "client" in t -> "client"
                "sécurité" in t || "securite" in t -> "shieldCheck"
                "qualité" in t || "qualite" in t -> "talkQuality"
                else -> when (item.pillar) {
                    "S" -> "shieldCheck"
                    "Q" -> "audit"
                    "C" -> "breakdown"
                    "D" -> "truck"
                    "H" -> "praise"
                    else -> "chart"
                }
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val surface = ContextCompat.getColor(context, R.color.bg_surface)
        val dark = (Color.red(surface) * 0.299 + Color.green(surface) * 0.587 +
            Color.blue(surface) * 0.114) < 128
        val ink = if (dark) 0xFFF2F4F7.toInt() else 0xFF22303F.toInt()
        val paper = if (dark) 0xFF23262B.toInt() else 0xFFFFFFFF.toInt()
        val u = min(w, h) / 100f
        val cx = w / 2f
        val cy = h / 2f
        val ground = h * 0.86f
        val amber = 0xFFF2994A.toInt()
        val red = 0xFFE5484D.toInt()
        val green = 0xFF2FBF71.toInt()
        val blue = 0xFF3B8CFF.toInt()
        val yellow = 0xFFF2C94C.toInt()

        // Fond : surface teintée de la couleur du pilier, décor discret.
        fill.color = surface
        canvas.drawRoundRect(RectF(0f, 0f, w, h), 14f * u, 14f * u, fill)
        fill.color = accent
        fill.alpha = if (dark) 46 else 34
        canvas.drawRoundRect(RectF(0f, 0f, w, h), 14f * u, 14f * u, fill)
        fill.alpha = 255
        fill.color = accent
        fill.alpha = if (dark) 70 else 55
        canvas.drawCircle(w * 0.90f, h * 0.16f, 15f * u, fill)
        canvas.drawCircle(w * 0.07f, h * 0.92f, 18f * u, fill)
        fill.alpha = 255
        stroke.color = accent
        stroke.alpha = 150
        stroke.strokeWidth = 2.2f * u
        canvas.drawLine(w * 0.08f, ground, w * 0.92f, ground, stroke)
        stroke.alpha = 255

        // ---- Petits éléments réutilisés d'une scène à l'autre ----
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, widthU: Float = 4f) {
            stroke.color = color
            stroke.strokeWidth = widthU * u
            canvas.drawLine(x1, y1, x2, y2, stroke)
        }
        fun disc(x: Float, y: Float, r: Float, color: Int) {
            fill.color = color
            canvas.drawCircle(x, y, r, fill)
        }
        fun ring(x: Float, y: Float, r: Float, color: Int, widthU: Float = 4f) {
            stroke.color = color
            stroke.strokeWidth = widthU * u
            canvas.drawCircle(x, y, r, stroke)
        }
        fun rect(x: Float, y: Float, rw: Float, rh: Float, color: Int, radiusU: Float = 3f) {
            fill.color = color
            canvas.drawRoundRect(RectF(x, y, x + rw, y + rh), radiusU * u, radiusU * u, fill)
        }
        fun rectStroke(x: Float, y: Float, rw: Float, rh: Float, color: Int, widthU: Float = 3.5f) {
            stroke.color = color
            stroke.strokeWidth = widthU * u
            canvas.drawRoundRect(RectF(x, y, x + rw, y + rh), 3f * u, 3f * u, stroke)
        }
        fun check(x: Float, y: Float, s: Float, color: Int) {
            line(x - s, y, x - s * 0.3f, y + s * 0.75f, color, 5f)
            line(x - s * 0.3f, y + s * 0.75f, x + s, y - s * 0.8f, color, 5f)
        }
        fun cross(x: Float, y: Float, s: Float, color: Int) {
            line(x - s, y - s, x + s, y + s, color, 5f)
            line(x + s, y - s, x - s, y + s, color, 5f)
        }
        fun sparkle(x: Float, y: Float, s: Float, color: Int) {
            val p = Path()
            p.moveTo(x, y - s)
            p.lineTo(x + s * 0.28f, y - s * 0.28f)
            p.lineTo(x + s, y)
            p.lineTo(x + s * 0.28f, y + s * 0.28f)
            p.lineTo(x, y + s)
            p.lineTo(x - s * 0.28f, y + s * 0.28f)
            p.lineTo(x - s, y)
            p.lineTo(x - s * 0.28f, y - s * 0.28f)
            p.close()
            fill.color = color
            canvas.drawPath(p, fill)
        }
        fun person(x: Float, baseY: Float, s: Float, color: Int) {
            disc(x, baseY - s * 1.62f, s * 0.30f, color)
            line(x, baseY - s * 1.28f, x, baseY - s * 0.55f, color, 6f)
            line(x, baseY - s * 1.12f, x - s * 0.42f, baseY - s * 0.78f, color, 5f)
            line(x, baseY - s * 1.12f, x + s * 0.42f, baseY - s * 0.78f, color, 5f)
            line(x, baseY - s * 0.55f, x - s * 0.34f, baseY, color, 5.5f)
            line(x, baseY - s * 0.55f, x + s * 0.34f, baseY, color, 5.5f)
        }
        fun box(x: Float, y: Float, s: Float, color: Int) {
            rect(x, y, s, s * 0.78f, color, 2f)
            line(x, y + s * 0.24f, x + s, y + s * 0.24f, ink, 2.6f)
            line(x + s / 2f, y, x + s / 2f, y + s * 0.78f, ink, 2.6f)
        }
        fun document(x: Float, y: Float, s: Float) {
            rect(x, y, s * 0.78f, s, paper, 2f)
            rectStroke(x, y, s * 0.78f, s, ink, 3f)
            for (i in 0..2) {
                line(
                    x + s * 0.14f, y + s * (0.30f + i * 0.20f),
                    x + s * 0.64f, y + s * (0.30f + i * 0.20f), ink, 3f
                )
            }
        }
        fun shield(x: Float, y: Float, s: Float, color: Int) {
            val p = Path()
            p.moveTo(x, y - s)
            p.lineTo(x + s * 0.78f, y - s * 0.72f)
            p.lineTo(x + s * 0.78f, y + s * 0.15f)
            p.quadTo(x + s * 0.78f, y + s * 0.78f, x, y + s)
            p.quadTo(x - s * 0.78f, y + s * 0.78f, x - s * 0.78f, y + s * 0.15f)
            p.lineTo(x - s * 0.78f, y - s * 0.72f)
            p.close()
            fill.color = color
            canvas.drawPath(p, fill)
        }
        fun warning(x: Float, y: Float, s: Float) {
            val p = Path()
            p.moveTo(x, y - s)
            p.lineTo(x + s * 0.95f, y + s * 0.8f)
            p.lineTo(x - s * 0.95f, y + s * 0.8f)
            p.close()
            fill.color = yellow
            canvas.drawPath(p, fill)
            stroke.color = ink
            stroke.strokeWidth = 3.5f * u
            canvas.drawPath(p, stroke)
            line(x, y - s * 0.32f, x, y + s * 0.28f, ink, 5f)
            disc(x, y + s * 0.52f, 3.2f * u, ink)
        }
        fun speech(x: Float, y: Float, s: Float, color: Int) {
            rect(x - s, y - s * 0.62f, s * 2f, s * 1.15f, color, 6f)
            val p = Path()
            p.moveTo(x - s * 0.35f, y + s * 0.5f)
            p.lineTo(x - s * 0.55f, y + s * 0.95f)
            p.lineTo(x + s * 0.12f, y + s * 0.5f)
            p.close()
            fill.color = color
            canvas.drawPath(p, fill)
            disc(x - s * 0.45f, y - s * 0.05f, 3.4f * u, paper)
            disc(x, y - s * 0.05f, 3.4f * u, paper)
            disc(x + s * 0.45f, y - s * 0.05f, 3.4f * u, paper)
        }
        fun gear(x: Float, y: Float, s: Float, color: Int) {
            for (i in 0 until 8) {
                val a = i * Math.PI / 4.0
                line(
                    x + (cos(a) * s * 0.72f).toFloat(), y + (sin(a) * s * 0.72f).toFloat(),
                    x + (cos(a) * s).toFloat(), y + (sin(a) * s).toFloat(), color, 7f
                )
            }
            disc(x, y, s * 0.72f, color)
            disc(x, y, s * 0.34f, paper)
        }
        fun forklift(x: Float, baseY: Float, s: Float, withLoad: Boolean = true) {
            // Mât et fourches à droite, corps, roues.
            line(x + s * 0.72f, baseY - s * 1.55f, x + s * 0.72f, baseY - s * 0.18f, ink, 5f)
            line(x + s * 0.88f, baseY - s * 1.55f, x + s * 0.88f, baseY - s * 0.18f, ink, 4f)
            line(x + s * 0.72f, baseY - s * 1.55f, x + s * 0.88f, baseY - s * 1.55f, ink, 4f)
            line(x + s * 0.80f, baseY - s * 0.16f, x + s * 1.45f, baseY - s * 0.16f, ink, 4.5f)
            if (withLoad) box(x + s * 0.86f, baseY - s * 0.78f, s * 0.62f, amber)
            rect(x - s * 0.85f, baseY - s * 0.72f, s * 1.45f, s * 0.52f, accent, 4f)
            // Arceau de protection et cariste.
            line(x - s * 0.70f, baseY - s * 0.72f, x - s * 0.70f, baseY - s * 1.42f, ink, 4.5f)
            line(x + s * 0.28f, baseY - s * 0.72f, x + s * 0.28f, baseY - s * 1.42f, ink, 4.5f)
            line(x - s * 0.78f, baseY - s * 1.42f, x + s * 0.36f, baseY - s * 1.42f, ink, 5f)
            disc(x - s * 0.18f, baseY - s * 1.12f, s * 0.20f, ink)
            line(x - s * 0.18f, baseY - s * 0.92f, x - s * 0.10f, baseY - s * 0.62f, ink, 5f)
            disc(x - s * 0.52f, baseY - s * 0.16f, s * 0.20f, ink)
            disc(x + s * 0.42f, baseY - s * 0.14f, s * 0.16f, ink)
            disc(x - s * 0.52f, baseY - s * 0.16f, s * 0.08f, paper)
            disc(x + s * 0.42f, baseY - s * 0.14f, s * 0.06f, paper)
        }
        fun magnifier(x: Float, y: Float, s: Float, color: Int) {
            ring(x, y, s, color, 6f)
            line(x + s * 0.72f, y + s * 0.72f, x + s * 1.35f, y + s * 1.35f, color, 7f)
        }
        fun calendar(x: Float, y: Float, s: Float) {
            rect(x - s * 0.8f, y - s * 0.8f, s * 1.6f, s * 1.6f, paper, 3f)
            rectStroke(x - s * 0.8f, y - s * 0.8f, s * 1.6f, s * 1.6f, ink, 3.5f)
            rect(x - s * 0.8f, y - s * 0.8f, s * 1.6f, s * 0.42f, accent, 3f)
            line(x - s * 0.45f, y - s * 0.98f, x - s * 0.45f, y - s * 0.62f, ink, 4.5f)
            line(x + s * 0.45f, y - s * 0.98f, x + s * 0.45f, y - s * 0.62f, ink, 4.5f)
            for (r in 0..1) for (c in 0..2) {
                disc(x + (c - 1) * s * 0.42f, y + s * (0.05f + r * 0.42f), 3.4f * u, ink)
            }
        }
        fun shelves(x: Float, baseY: Float, s: Float) {
            line(x - s, baseY, x - s, baseY - s * 1.9f, ink, 4.5f)
            line(x + s, baseY, x + s, baseY - s * 1.9f, ink, 4.5f)
            for (i in 0..2) {
                val y = baseY - i * s * 0.62f
                line(x - s, y, x + s, y, ink, 4.5f)
            }
            box(x - s * 0.85f, baseY - s * 0.52f, s * 0.62f, amber)
            box(x + s * 0.10f, baseY - s * 0.52f, s * 0.62f, blue)
            box(x - s * 0.55f, baseY - s * 1.14f, s * 0.62f, green)
            box(x + s * 0.25f, baseY - s * 1.76f, s * 0.62f, amber)
        }
        fun clipboard(x: Float, y: Float, s: Float) {
            rect(x - s * 0.62f, y - s * 0.85f, s * 1.24f, s * 1.7f, paper, 3f)
            rectStroke(x - s * 0.62f, y - s * 0.85f, s * 1.24f, s * 1.7f, ink, 3.5f)
            rect(x - s * 0.30f, y - s * 1.02f, s * 0.60f, s * 0.34f, accent, 3f)
            for (i in 0..2) {
                val ly = y - s * 0.35f + i * s * 0.45f
                check(x - s * 0.34f, ly, s * 0.16f, green)
                line(x - s * 0.05f, ly, x + s * 0.42f, ly, ink, 3.2f)
            }
        }

        val s = 32f * u
        when (scene) {
            "chart" -> {
                line(cx - s * 1.5f, ground, cx + s * 1.6f, ground, ink, 4f)
                line(cx - s * 1.5f, ground, cx - s * 1.5f, cy - s * 1.2f, ink, 4f)
                rect(cx - s * 1.25f, ground - s * 0.75f, s * 0.55f, s * 0.75f, green, 2f)
                rect(cx - s * 0.45f, ground - s * 1.15f, s * 0.55f, s * 1.15f, amber, 2f)
                rect(cx + s * 0.35f, ground - s * 1.55f, s * 0.55f, s * 1.55f, red, 2f)
                line(cx - s, ground - s * 0.95f, cx + s * 0.65f, ground - s * 1.8f, ink, 4f)
                disc(cx + s * 0.65f, ground - s * 1.8f, 4f * u, ink)
            }
            "klt" -> {
                box(cx - s * 1.35f, ground - s * 0.85f, s * 1.25f, blue)
                box(cx + s * 0.05f, ground - s * 0.85f, s * 1.25f, amber)
                box(cx - s * 0.65f, ground - s * 1.82f, s * 1.25f, green)
                check(cx + s * 1.35f, cy - s * 0.9f, s * 0.34f, green)
            }
            "client" -> {
                person(cx - s * 0.45f, ground, s * 1.05f, ink)
                // Casque téléphonique.
                stroke.color = accent
                stroke.strokeWidth = 5f * u
                canvas.drawArc(
                    RectF(cx - s * 0.82f, ground - s * 2.15f, cx - s * 0.08f, ground - s * 1.35f),
                    180f, 180f, false, stroke
                )
                rect(cx - s * 0.92f, ground - s * 1.78f, s * 0.22f, s * 0.42f, accent, 3f)
                line(cx - s * 0.82f, ground - s * 1.38f, cx - s * 0.30f, ground - s * 1.30f, accent, 4f)
                warning(cx + s * 1.05f, cy - s * 0.55f, s * 0.62f)
            }
            "retouche" -> {
                box(cx - s * 0.85f, ground - s * 1.05f, s * 1.5f, amber)
                stroke.color = accent
                stroke.strokeWidth = 5.5f * u
                canvas.drawArc(
                    RectF(cx - s * 0.35f, cy - s * 1.85f, cx + s * 1.15f, cy - s * 0.35f),
                    -40f, 235f, false, stroke
                )
                val p = Path()
                p.moveTo(cx - s * 0.52f, cy - s * 1.02f)
                p.lineTo(cx - s * 0.05f, cy - s * 1.28f)
                p.lineTo(cx - s * 0.18f, cy - s * 0.72f)
                p.close()
                fill.color = accent
                canvas.drawPath(p, fill)
            }
            "shieldCheck" -> {
                shield(cx, cy, s * 1.15f, accent)
                check(cx, cy, s * 0.48f, paper)
                sparkle(cx + s * 1.25f, cy - s * 0.85f, s * 0.34f, yellow)
            }
            "absent" -> {
                person(cx - s * 0.35f, ground, s * 1.05f, ink)
                line(cx - s * 1.05f, ground - s * 2.05f, cx + s * 0.35f, ground - s * 0.15f, red, 6f)
                ring(cx + s * 1.05f, cy - s * 0.75f, s * 0.52f, accent, 5f)
                line(cx + s * 1.05f, cy - s * 0.75f, cx + s * 1.05f, cy - s * 1.12f, ink, 4f)
                line(cx + s * 1.05f, cy - s * 0.75f, cx + s * 1.32f, cy - s * 0.60f, ink, 4f)
            }
            "breakdown" -> {
                gear(cx - s * 0.35f, cy, s * 1.05f, accent)
                val p = Path()
                p.moveTo(cx + s * 0.95f, cy - s * 1.25f)
                p.lineTo(cx + s * 0.45f, cy - s * 0.18f)
                p.lineTo(cx + s * 0.82f, cy - s * 0.18f)
                p.lineTo(cx + s * 0.38f, cy + s * 0.95f)
                p.lineTo(cx + s * 1.22f, cy - s * 0.42f)
                p.lineTo(cx + s * 0.82f, cy - s * 0.42f)
                p.close()
                fill.color = yellow
                canvas.drawPath(p, fill)
            }
            "truck" -> {
                rect(cx - s * 1.85f, ground - s * 1.55f, s * 2.0f, s * 1.15f, accent, 3f)
                box(cx - s * 1.55f, ground - s * 1.32f, s * 0.72f, paper)
                val cab = Path()
                cab.moveTo(cx + s * 0.22f, ground - s * 0.40f)
                cab.lineTo(cx + s * 0.22f, ground - s * 1.18f)
                cab.lineTo(cx + s * 0.85f, ground - s * 1.18f)
                cab.lineTo(cx + s * 1.45f, ground - s * 0.72f)
                cab.lineTo(cx + s * 1.45f, ground - s * 0.40f)
                cab.close()
                fill.color = ink
                canvas.drawPath(cab, fill)
                rect(cx + s * 0.38f, ground - s * 1.05f, s * 0.42f, s * 0.38f, paper, 2f)
                disc(cx - s * 1.25f, ground - s * 0.24f, s * 0.26f, ink)
                disc(cx + s * 0.95f, ground - s * 0.24f, s * 0.26f, ink)
                disc(cx - s * 1.25f, ground - s * 0.24f, s * 0.11f, paper)
                disc(cx + s * 0.95f, ground - s * 0.24f, s * 0.11f, paper)
            }
            "signals" -> {
                speech(cx - s * 0.45f, cy - s * 0.25f, s * 0.95f, accent)
                for (i in 0..2) {
                    stroke.color = amber
                    stroke.strokeWidth = 4.5f * u
                    val r = s * (0.45f + i * 0.38f)
                    canvas.drawArc(
                        RectF(cx + s * 0.85f - r, cy - s * 0.55f - r, cx + s * 0.85f + r, cy - s * 0.55f + r),
                        -55f, 110f, false, stroke
                    )
                }
                disc(cx + s * 0.85f, cy - s * 0.55f, 4.5f * u, amber)
            }
            "rules" -> {
                // Casque de chantier + bouclier.
                fill.color = yellow
                canvas.drawArc(
                    RectF(cx - s * 1.15f, cy - s * 1.25f, cx + s * 0.35f, cy + s * 0.25f),
                    180f, 180f, true, fill
                )
                rect(cx - s * 1.35f, cy - s * 0.52f, s * 1.9f, s * 0.24f, yellow, 4f)
                rect(cx - s * 0.62f, cy - s * 1.42f, s * 0.44f, s * 0.55f, yellow, 3f)
                shield(cx + s * 0.95f, cy + s * 0.35f, s * 0.72f, accent)
                check(cx + s * 0.95f, cy + s * 0.35f, s * 0.30f, paper)
            }
            "tidy" -> {
                shelves(cx - s * 0.45f, ground, s * 0.95f)
                // Balai.
                line(cx + s * 1.15f, ground - s * 1.85f, cx + s * 0.72f, ground - s * 0.55f, amber, 5f)
                val p = Path()
                p.moveTo(cx + s * 0.72f, ground - s * 0.62f)
                p.lineTo(cx + s * 1.22f, ground - s * 0.62f)
                p.lineTo(cx + s * 1.38f, ground)
                p.lineTo(cx + s * 0.52f, ground)
                p.close()
                fill.color = yellow
                canvas.drawPath(p, fill)
                sparkle(cx + s * 0.55f, cy - s * 1.05f, s * 0.30f, yellow)
            }
            "talkSafety", "talkQuality" -> {
                person(cx - s * 1.05f, ground, s * 0.92f, ink)
                person(cx + s * 1.05f, ground, s * 0.92f, accent)
                speech(cx, cy - s * 0.95f, s * 0.72f, if (scene == "talkSafety") green else blue)
                if (scene == "talkSafety") {
                    shield(cx, cy - s * 1.02f, s * 0.30f, paper)
                } else {
                    check(cx, cy - s * 1.02f, s * 0.30f, paper)
                }
            }
            "nearMiss" -> {
                person(cx - s * 0.85f, ground, s * 0.98f, ink)
                warning(cx + s * 0.75f, cy - s * 0.35f, s * 0.85f)
            }
            "docs" -> {
                document(cx - s * 0.95f, cy - s * 1.05f, s * 1.95f)
                check(cx - s * 0.18f, cy - s * 0.28f, s * 0.34f, green)
                // Crayon.
                line(cx + s * 0.55f, ground - s * 0.25f, cx + s * 1.25f, cy - s * 0.95f, amber, 9f)
                val p = Path()
                p.moveTo(cx + s * 0.40f, ground - s * 0.08f)
                p.lineTo(cx + s * 0.72f, ground - s * 0.42f)
                p.lineTo(cx + s * 0.30f, ground - s * 0.48f)
                p.close()
                fill.color = ink
                canvas.drawPath(p, fill)
            }
            "rejectBin" -> {
                val p = Path()
                p.moveTo(cx - s * 0.85f, cy - s * 0.75f)
                p.lineTo(cx + s * 0.85f, cy - s * 0.75f)
                p.lineTo(cx + s * 0.62f, ground)
                p.lineTo(cx - s * 0.62f, ground)
                p.close()
                fill.color = red
                canvas.drawPath(p, fill)
                rect(cx - s * 1.02f, cy - s * 1.02f, s * 2.04f, s * 0.28f, ink, 3f)
                cross(cx, cy + s * 0.28f, s * 0.36f, paper)
                box(cx + s * 0.95f, ground - s * 0.72f, s * 0.72f, amber)
            }
            "escalation" -> {
                // Escalier + flèche montante.
                var x = cx - s * 1.55f
                var y = ground
                for (i in 0 until 4) {
                    line(x, y, x + s * 0.72f, y, ink, 5f)
                    line(x + s * 0.72f, y, x + s * 0.72f, y - s * 0.42f, ink, 5f)
                    x += s * 0.72f
                    y -= s * 0.42f
                }
                line(cx - s * 1.25f, ground - s * 0.55f, cx + s * 1.15f, cy - s * 1.25f, accent, 6f)
                val p = Path()
                p.moveTo(cx + s * 1.42f, cy - s * 1.42f)
                p.lineTo(cx + s * 0.82f, cy - s * 1.38f)
                p.lineTo(cx + s * 1.18f, cy - s * 0.82f)
                p.close()
                fill.color = accent
                canvas.drawPath(p, fill)
            }
            "change" -> {
                calendar(cx - s * 0.45f, cy, s * 0.95f)
                stroke.color = accent
                stroke.strokeWidth = 5.5f * u
                canvas.drawArc(
                    RectF(cx + s * 0.35f, cy - s * 1.05f, cx + s * 1.55f, cy + s * 0.15f),
                    -70f, 250f, false, stroke
                )
                val p = Path()
                p.moveTo(cx + s * 1.62f, cy - s * 0.72f)
                p.lineTo(cx + s * 1.12f, cy - s * 0.88f)
                p.lineTo(cx + s * 1.38f, cy - s * 0.30f)
                p.close()
                fill.color = accent
                canvas.drawPath(p, fill)
            }
            "praise" -> {
                // Pouce levé.
                rect(cx - s * 1.05f, cy - s * 0.05f, s * 0.55f, s * 1.0f, accent, 3f)
                val p = Path()
                p.moveTo(cx - s * 0.42f, ground - s * 0.12f)
                p.lineTo(cx - s * 0.42f, cy - s * 0.02f)
                p.lineTo(cx + s * 0.05f, cy - s * 0.85f)
                p.quadTo(cx + s * 0.42f, cy - s * 1.15f, cx + s * 0.48f, cy - s * 0.72f)
                p.lineTo(cx + s * 0.30f, cy - s * 0.28f)
                p.lineTo(cx + s * 0.95f, cy - s * 0.28f)
                p.quadTo(cx + s * 1.22f, cy - s * 0.28f, cx + s * 1.12f, cy + s * 0.08f)
                p.lineTo(cx + s * 0.92f, ground - s * 0.12f)
                p.close()
                fill.color = yellow
                canvas.drawPath(p, fill)
                sparkle(cx + s * 1.25f, cy - s * 0.95f, s * 0.38f, amber)
                sparkle(cx - s * 1.35f, cy - s * 0.85f, s * 0.28f, yellow)
            }
            "management" -> {
                calendar(cx - s * 0.55f, cy, s * 0.92f)
                gear(cx + s * 0.95f, cy + s * 0.55f, s * 0.58f, accent)
            }
            "forklift" -> forklift(cx - s * 0.35f, ground, s * 1.05f)
            "zoning" -> {
                // Zones au sol en perspective.
                val zones = listOf(green, yellow, blue, red)
                for (i in 0 until 4) {
                    val x0 = cx - s * 1.9f + i * s * 0.95f
                    val p = Path()
                    p.moveTo(x0, ground)
                    p.lineTo(x0 + s * 0.28f, cy - s * 0.55f)
                    p.lineTo(x0 + s * 1.05f, cy - s * 0.55f)
                    p.lineTo(x0 + s * 0.82f, ground)
                    p.close()
                    fill.color = zones[i]
                    fill.alpha = 185
                    canvas.drawPath(p, fill)
                    fill.alpha = 255
                    stroke.color = paper
                    stroke.strokeWidth = 3f * u
                    canvas.drawPath(p, stroke)
                }
                person(cx, cy - s * 0.15f, s * 0.62f, ink)
            }
            "audit" -> {
                clipboard(cx - s * 0.45f, cy, s * 0.98f)
                magnifier(cx + s * 0.78f, cy + s * 0.28f, s * 0.52f, accent)
                sparkle(cx + s * 1.25f, cy - s * 0.95f, s * 0.30f, yellow)
            }
            "safetyTour" -> {
                // Parcours pointillé + repère + bouclier.
                stroke.color = accent
                stroke.strokeWidth = 4.5f * u
                stroke.pathEffect = android.graphics.DashPathEffect(floatArrayOf(9f * u, 8f * u), 0f)
                val route = Path()
                route.moveTo(cx - s * 1.7f, ground - s * 0.15f)
                route.quadTo(cx - s * 0.6f, cy - s * 1.15f, cx + s * 0.25f, cy - s * 0.35f)
                route.quadTo(cx + s * 0.85f, cy + s * 0.25f, cx + s * 1.35f, cy - s * 0.55f)
                canvas.drawPath(route, stroke)
                stroke.pathEffect = null
                disc(cx - s * 1.7f, ground - s * 0.15f, 5f * u, accent)
                val pin = Path()
                pin.moveTo(cx + s * 1.35f, cy - s * 0.05f)
                pin.quadTo(cx + s * 0.95f, cy - s * 0.72f, cx + s * 1.35f, cy - s * 1.18f)
                pin.quadTo(cx + s * 1.75f, cy - s * 0.72f, cx + s * 1.35f, cy - s * 0.05f)
                fill.color = red
                canvas.drawPath(pin, fill)
                disc(cx + s * 1.35f, cy - s * 0.82f, s * 0.17f, paper)
                shield(cx - s * 0.95f, cy - s * 0.85f, s * 0.52f, green)
                check(cx - s * 0.95f, cy - s * 0.85f, s * 0.22f, paper)
            }
            "board" -> {
                rect(cx - s * 1.55f, cy - s * 1.15f, s * 3.1f, s * 2.05f, paper, 3f)
                rectStroke(cx - s * 1.55f, cy - s * 1.15f, s * 3.1f, s * 2.05f, ink, 4f)
                val cardColors = listOf(green, yellow, red, blue, amber, green)
                for (r in 0..1) for (c in 0..2) {
                    rect(
                        cx - s * 1.32f + c * s * 0.92f, cy - s * 0.92f + r * s * 0.92f,
                        s * 0.72f, s * 0.72f, cardColors[r * 3 + c], 3f
                    )
                }
                line(cx - s * 0.85f, ground, cx - s * 0.55f, cy + s * 0.9f, ink, 4.5f)
                line(cx + s * 0.85f, ground, cx + s * 0.55f, cy + s * 0.9f, ink, 4.5f)
            }
            "ats" -> {
                document(cx - s * 1.05f, cy - s * 1.05f, s * 1.95f)
                // Jauge de conformité.
                stroke.color = accent
                stroke.strokeWidth = 7f * u
                canvas.drawArc(
                    RectF(cx + s * 0.15f, cy - s * 0.75f, cx + s * 1.65f, cy + s * 0.75f),
                    180f, 180f, false, stroke
                )
                line(cx + s * 0.90f, cy, cx + s * 1.38f, cy - s * 0.52f, red, 5f)
                disc(cx + s * 0.90f, cy, 5f * u, ink)
                check(cx + s * 0.90f, cy + s * 0.62f, s * 0.30f, green)
            }
            "pedestrian" -> {
                // Allée piétonne en perspective + piéton.
                val p = Path()
                p.moveTo(cx - s * 1.15f, ground)
                p.lineTo(cx - s * 0.42f, cy - s * 0.75f)
                p.lineTo(cx + s * 0.42f, cy - s * 0.75f)
                p.lineTo(cx + s * 1.15f, ground)
                p.close()
                fill.color = ink
                fill.alpha = 60
                canvas.drawPath(p, fill)
                fill.alpha = 255
                for (i in 0..2) {
                    val yy = ground - i * s * 0.48f
                    val half = s * (0.82f - i * 0.20f)
                    line(cx - half, yy - s * 0.16f, cx + half, yy - s * 0.16f, paper, 6f)
                }
                person(cx, ground - s * 0.55f, s * 0.78f, accent)
            }
            "phone" -> {
                rect(cx - s * 0.52f, cy - s * 1.18f, s * 1.04f, s * 2.15f, ink, 7f)
                rect(cx - s * 0.40f, cy - s * 0.92f, s * 0.80f, s * 1.55f, paper, 3f)
                disc(cx, cy + s * 0.80f, 3.6f * u, paper)
                line(cx - s * 0.95f, cy + s * 1.05f, cx + s * 0.95f, cy - s * 1.15f, red, 7f)
            }
            "vest" -> {
                val p = Path()
                p.moveTo(cx - s * 0.85f, cy - s * 1.15f)
                p.lineTo(cx - s * 0.30f, cy - s * 1.15f)
                p.quadTo(cx, cy - s * 0.72f, cx + s * 0.30f, cy - s * 1.15f)
                p.lineTo(cx + s * 0.85f, cy - s * 1.15f)
                p.lineTo(cx + s * 0.68f, cy - s * 0.35f)
                p.lineTo(cx + s * 0.78f, ground - s * 0.08f)
                p.lineTo(cx - s * 0.78f, ground - s * 0.08f)
                p.lineTo(cx - s * 0.68f, cy - s * 0.35f)
                p.close()
                fill.color = yellow
                canvas.drawPath(p, fill)
                stroke.color = ink
                stroke.strokeWidth = 3.5f * u
                canvas.drawPath(p, stroke)
                line(cx, cy - s * 0.72f, cx, ground - s * 0.08f, ink, 3.5f)
                rect(cx - s * 0.72f, cy + s * 0.18f, s * 1.44f, s * 0.24f, Color.rgb(190, 200, 210), 1f)
                rect(cx - s * 0.75f, cy + s * 0.62f, s * 1.50f, s * 0.24f, Color.rgb(190, 200, 210), 1f)
            }
            "forkliftCheck" -> {
                forklift(cx - s * 0.55f, ground, s * 0.98f)
                shield(cx + s * 1.18f, cy - s * 0.72f, s * 0.55f, green)
                check(cx + s * 1.18f, cy - s * 0.72f, s * 0.24f, paper)
            }
            "forkliftState" -> {
                forklift(cx - s * 0.55f, ground, s * 0.98f)
                ring(cx + s * 1.12f, cy - s * 0.72f, s * 0.55f, accent, 5f)
                line(cx + s * 1.12f, cy - s * 0.72f, cx + s * 1.42f, cy - s * 1.02f, red, 5f)
                disc(cx + s * 1.12f, cy - s * 0.72f, 4.5f * u, ink)
            }
            "environment" -> {
                // Feuille.
                val leaf = Path()
                leaf.moveTo(cx - s * 0.95f, ground - s * 0.15f)
                leaf.quadTo(cx - s * 1.05f, cy - s * 1.25f, cx + s * 0.15f, cy - s * 1.35f)
                leaf.quadTo(cx + s * 0.25f, cy - s * 0.15f, cx - s * 0.95f, ground - s * 0.15f)
                fill.color = green
                canvas.drawPath(leaf, fill)
                line(cx - s * 0.88f, ground - s * 0.22f, cx + s * 0.02f, cy - s * 1.22f, paper, 3.5f)
                // Goutte.
                val drop = Path()
                drop.moveTo(cx + s * 0.95f, cy - s * 1.18f)
                drop.quadTo(cx + s * 1.45f, cy - s * 0.45f, cx + s * 1.28f, cy - s * 0.02f)
                drop.quadTo(cx + s * 1.12f, cy + s * 0.38f, cx + s * 0.95f, cy + s * 0.38f)
                drop.quadTo(cx + s * 0.78f, cy + s * 0.38f, cx + s * 0.62f, cy - s * 0.02f)
                drop.quadTo(cx + s * 0.45f, cy - s * 0.45f, cx + s * 0.95f, cy - s * 1.18f)
                fill.color = blue
                canvas.drawPath(drop, fill)
                // Ampoule éteinte / énergie maîtrisée.
                disc(cx + s * 0.55f, ground - s * 0.52f, s * 0.34f, yellow)
                rect(cx + s * 0.42f, ground - s * 0.24f, s * 0.26f, s * 0.22f, ink, 2f)
            }
            "forkliftClean" -> {
                forklift(cx - s * 0.45f, ground, s * 1.0f)
                sparkle(cx + s * 1.15f, cy - s * 1.05f, s * 0.40f, yellow)
                sparkle(cx - s * 1.35f, cy - s * 0.85f, s * 0.30f, blue)
                sparkle(cx + s * 0.72f, cy - s * 0.35f, s * 0.26f, yellow)
            }
            "training" -> {
                person(cx - s * 0.75f, ground, s * 0.95f, ink)
                // Toque de formation.
                val cap = Path()
                cap.moveTo(cx - s * 0.75f, ground - s * 2.02f)
                cap.lineTo(cx - s * 0.08f, ground - s * 1.78f)
                cap.lineTo(cx - s * 0.75f, ground - s * 1.55f)
                cap.lineTo(cx - s * 1.42f, ground - s * 1.78f)
                cap.close()
                fill.color = accent
                canvas.drawPath(cap, fill)
                line(cx - s * 0.08f, ground - s * 1.78f, cx - s * 0.08f, ground - s * 1.42f, yellow, 4f)
                // Livre ouvert.
                val book = Path()
                book.moveTo(cx + s * 0.78f, cy - s * 0.55f)
                book.quadTo(cx + s * 0.38f, cy - s * 0.78f, cx + s * 0.05f, cy - s * 0.55f)
                book.lineTo(cx + s * 0.05f, cy + s * 0.55f)
                book.quadTo(cx + s * 0.38f, cy + s * 0.34f, cx + s * 0.78f, cy + s * 0.55f)
                book.quadTo(cx + s * 1.18f, cy + s * 0.34f, cx + s * 1.52f, cy + s * 0.55f)
                book.lineTo(cx + s * 1.52f, cy - s * 0.55f)
                book.quadTo(cx + s * 1.18f, cy - s * 0.78f, cx + s * 0.78f, cy - s * 0.55f)
                book.close()
                fill.color = paper
                canvas.drawPath(book, fill)
                stroke.color = ink
                stroke.strokeWidth = 3.5f * u
                canvas.drawPath(book, stroke)
                line(cx + s * 0.78f, cy - s * 0.55f, cx + s * 0.78f, cy + s * 0.55f, ink, 3f)
            }
            "crash" -> {
                forklift(cx - s * 0.65f, ground, s * 0.98f, withLoad = false)
                // Éclat de choc contre un mur.
                rect(cx + s * 1.28f, cy - s * 1.25f, s * 0.34f, s * 2.1f, ink, 2f)
                sparkle(cx + s * 0.88f, cy - s * 0.55f, s * 0.52f, red)
                sparkle(cx + s * 0.55f, cy - s * 1.15f, s * 0.30f, yellow)
            }
            "stacking" -> {
                // Gerbage penché : pile inclinée + alerte.
                canvas.save()
                canvas.rotate(-7f, cx - s * 0.35f, ground)
                box(cx - s * 1.15f, ground - s * 0.72f, s * 1.35f, amber)
                box(cx - s * 1.05f, ground - s * 1.72f, s * 1.35f, blue)
                box(cx - s * 0.92f, ground - s * 2.62f, s * 1.15f, green)
                canvas.restore()
                line(cx - s * 1.45f, ground, cx + s * 0.75f, ground, ink, 6f)
                warning(cx + s * 1.15f, cy - s * 0.55f, s * 0.58f)
            }
            "deliveryCart" -> {
                // Chariot de livraison : plateau, caisse, poignée, roues.
                box(cx - s * 0.95f, ground - s * 1.55f, s * 1.25f, amber)
                line(cx - s * 1.25f, ground - s * 0.52f, cx + s * 0.95f, ground - s * 0.52f, ink, 6f)
                line(cx + s * 0.95f, ground - s * 0.52f, cx + s * 1.35f, ground - s * 1.45f, ink, 5f)
                line(cx + s * 1.35f, ground - s * 1.45f, cx + s * 1.62f, ground - s * 1.45f, ink, 5f)
                disc(cx - s * 0.85f, ground - s * 0.24f, s * 0.24f, ink)
                disc(cx + s * 0.62f, ground - s * 0.24f, s * 0.24f, ink)
                disc(cx - s * 0.85f, ground - s * 0.24f, s * 0.10f, paper)
                disc(cx + s * 0.62f, ground - s * 0.24f, s * 0.10f, paper)
            }
            "barcode" -> {
                // Étiquette code-barres + loupe.
                rect(cx - s * 1.45f, cy - s * 0.95f, s * 2.15f, s * 1.55f, paper, 4f)
                rectStroke(cx - s * 1.45f, cy - s * 0.95f, s * 2.15f, s * 1.55f, ink, 3.5f)
                disc(cx - s * 1.18f, cy - s * 0.68f, 4.5f * u, accent)
                var bx = cx - s * 1.15f
                val widths = listOf(0.10f, 0.22f, 0.08f, 0.16f, 0.08f, 0.26f, 0.10f, 0.14f)
                for (bw in widths) {
                    rect(bx, cy - s * 0.35f, s * bw, s * 0.78f, ink, 0f)
                    bx += s * (bw + 0.10f)
                }
                magnifier(cx + s * 0.95f, cy + s * 0.42f, s * 0.50f, accent)
            }
            "inventory" -> {
                shelves(cx - s * 0.55f, ground, s * 0.95f)
                magnifier(cx + s * 0.92f, cy + s * 0.18f, s * 0.55f, accent)
            }
            "picking" -> {
                box(cx - s * 1.45f, ground - s * 1.15f, s * 1.55f, amber)
                clipboard(cx + s * 0.85f, cy, s * 0.82f)
                check(cx - s * 0.68f, ground - s * 0.58f, s * 0.36f, green)
            }
            else -> {
                shield(cx, cy, s * 1.15f, accent)
                check(cx, cy, s * 0.48f, paper)
            }
        }
    }
}
