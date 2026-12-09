package com.thal.materialidentifier

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView

class LibraryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = Ui.dp(this@LibraryActivity, 16)
            setPadding(p, p / 2, p, p)
        }
        Materials.all.forEach { m ->
            val card = Ui.card(this)
            card.addView(Ui.header(this, m))
            Ui.materialDetails(this, card, m)
            list.addView(card)
        }
        setContentView(ScrollView(this).apply { addView(list) })
    }

    override fun onNavigateUp(): Boolean {
        finish()
        return true
    }
}
