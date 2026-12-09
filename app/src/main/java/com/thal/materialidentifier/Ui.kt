package com.thal.materialidentifier

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/** Small helpers for building cards in code. */
object Ui {
    fun dp(ctx: Context, v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    fun card(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.card_bg)
        val p = dp(ctx, 14)
        setPadding(p, p, p, p)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(ctx, 10) }
    }

    fun text(ctx: Context, s: String, size: Float = 14f, bold: Boolean = false, muted: Boolean = false) =
        TextView(ctx).apply {
            text = s
            textSize = size
            setTextColor(ctx.getColor(if (muted) R.color.text_muted else R.color.text))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    fun header(ctx: Context, m: Material, trailing: String? = null): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            val sw = View(ctx).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(m.swatch)
                    setStroke(dp(ctx, 1), 0x33000000)
                }
                layoutParams = LinearLayout.LayoutParams(dp(ctx, 22), dp(ctx, 22)).apply { marginEnd = dp(ctx, 10) }
            }
            addView(sw)
            addView(text(ctx, m.name, 18f, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (trailing != null) addView(text(ctx, trailing, 18f, bold = true).apply {
                setTextColor(ctx.getColor(R.color.sand_dark))
            })
        }

    fun bar(ctx: Context, fraction: Float): ProgressBar =
        ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = (fraction * 1000).toInt()
            progressTintList = android.content.res.ColorStateList.valueOf(ctx.getColor(R.color.sand_dark))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 8)
            ).apply { topMargin = dp(ctx, 6) }
        }

    fun row(ctx: Context, label: String, value: String) = text(ctx, "$label:  $value", 13f).apply {
        setPadding(0, dp(ctx, 3), 0, 0)
    }

    fun materialDetails(ctx: Context, parent: LinearLayout, m: Material) {
        parent.addView(text(ctx, m.summary, 14f).apply { setPadding(0, dp(ctx, 8), 0, dp(ctx, 4)) })
        m.properties.forEach { (k, v) -> parent.addView(row(ctx, k, v)) }
        parent.addView(text(ctx, "How to confirm", 13f, bold = true).apply { setPadding(0, dp(ctx, 8), 0, 0) })
        parent.addView(text(ctx, m.fieldTest, 13f, muted = true))
    }
}
