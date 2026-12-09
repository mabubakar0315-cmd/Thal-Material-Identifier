package com.thal.materialidentifier

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Colour and texture measurements of a photo, all 0..1 except hue (degrees). */
data class Features(
    val hue: Float,
    val sat: Float,
    val value: Float,
    val contrast: Float,
    val edges: Float,
    val shine: Float,
)

data class Match(val material: Material, val confidence: Float)

object Analyzer {
    private const val SIZE = 160

    fun extract(source: Bitmap): Features {
        // Centre crop (80%) to avoid background at the photo's edges, then shrink.
        val cw = (source.width * 0.8f).toInt().coerceAtLeast(1)
        val ch = (source.height * 0.8f).toInt().coerceAtLeast(1)
        val cropped = Bitmap.createBitmap(source, (source.width - cw) / 2, (source.height - ch) / 2, cw, ch)
        val bmp = Bitmap.createScaledBitmap(cropped, SIZE, SIZE, true)

        val px = IntArray(SIZE * SIZE)
        bmp.getPixels(px, 0, SIZE, 0, 0, SIZE, SIZE)

        val gray = FloatArray(px.size)
        val hsv = FloatArray(3)
        var sumS = 0.0; var sumV = 0.0; var sumV2 = 0.0
        var hx = 0.0; var hy = 0.0
        var shiny = 0
        for (i in px.indices) {
            Color.colorToHSV(px[i], hsv)
            val s = hsv[1]; val v = hsv[2]
            sumS += s; sumV += v; sumV2 += v * v
            val rad = Math.toRadians(hsv[0].toDouble())
            hx += cos(rad) * s; hy += sin(rad) * s
            if (v > 0.9f && s < 0.2f) shiny++
            val c = px[i]
            gray[i] = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
        }
        val n = px.size.toDouble()
        val meanV = sumV / n
        val std = sqrt((sumV2 / n - meanV * meanV).coerceAtLeast(0.0))
        var hue = Math.toDegrees(atan2(hy, hx)).toFloat()
        if (hue < 0) hue += 360f

        // Sobel edge density: share of pixels with a noticeable intensity change.
        var edgeCount = 0
        var total = 0
        for (y in 1 until SIZE - 1) for (x in 1 until SIZE - 1) {
            fun g(dx: Int, dy: Int) = gray[(y + dy) * SIZE + (x + dx)]
            val gx = (g(1, -1) + 2 * g(1, 0) + g(1, 1)) - (g(-1, -1) + 2 * g(-1, 0) + g(-1, 1))
            val gy = (g(-1, 1) + 2 * g(0, 1) + g(1, 1)) - (g(-1, -1) + 2 * g(0, -1) + g(1, -1))
            if (hypot(gx, gy) > 0.25f) edgeCount++
            total++
        }

        if (cropped !== source) cropped.recycle()
        bmp.recycle()

        return Features(
            hue = hue,
            sat = (sumS / n).toFloat(),
            value = meanV.toFloat(),
            contrast = std.toFloat(),
            edges = edgeCount.toFloat() / total,
            shine = shiny / n.toFloat(),
        )
    }

    fun rank(f: Features): List<Match> {
        val scores = Materials.all.map { m ->
            fun term(x: Float, mu: Float, tol: Float): Float { val d = (x - mu) / tol; return d * d }
            var d = term(f.sat, m.sat, m.satTol) +
                term(f.value, m.value, m.valueTol) +
                term(f.contrast, m.contrast, m.contrastTol) +
                term(f.edges, m.edges, m.edgesTol) +
                term(f.shine, m.shine, m.shineTol)
            if (m.hue != null) {
                // Hue only matters when the photo actually has colour.
                var dh = abs(f.hue - m.hue)
                if (dh > 180f) dh = 360f - dh
                val weight = min(1f, f.sat / 0.25f)
                d += weight * (dh / m.hueTol) * (dh / m.hueTol)
            }
            m to exp(-0.5 * d / 3.0)
        }
        val sum = scores.sumOf { it.second }.takeIf { it > 1e-12 } ?: 1.0
        return scores
            .map { Match(it.first, (it.second / sum).toFloat()) }
            .sortedByDescending { it.confidence }
    }

    fun describe(f: Features): List<Pair<String, String>> {
        val tone = when {
            f.sat < 0.12f -> if (f.value > 0.75f) "light grey / white" else if (f.value < 0.3f) "dark / black" else "grey, low colour"
            f.hue < 20f || f.hue >= 340f -> "red / red-brown"
            f.hue < 45f -> if (f.value > 0.65f) "tan / golden" else "brown"
            f.hue < 70f -> "yellow"
            f.hue < 170f -> "green"
            f.hue < 260f -> "blue"
            else -> "purple / pink"
        }
        val texture = when {
            f.edges < 0.1f -> "smooth"
            f.edges < 0.3f -> "fine-grained"
            else -> "coarse / strongly patterned"
        }
        val finish = when {
            f.shine > 0.08f -> "glossy, reflective"
            f.shine > 0.02f -> "some sheen"
            else -> "matte"
        }
        return listOf("Colour" to tone, "Texture" to texture, "Finish" to finish)
    }
}
