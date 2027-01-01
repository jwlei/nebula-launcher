package com.jwlei.nebula.ui.settings

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isGone
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.breakAnewIn
import com.jwlei.nebula.ui.isWhole

// Nebula: a switch's row. Where the title or what is under it would
// break inside a word beside the pill and the switch (a narrow phone, a large
// font), the pill drops how many rows it opens and keeps its chevron.
internal class SwitchRow(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val pill = findViewById<NestPillView>(R.id.settingNest)
        pill.measureAnew(brief = false)
        texts().forEach { it.breakAnewIn(this) }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (pill.isGone || wordsWhole()) return
        pill.measureAnew(brief = true)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun texts(): List<TextView> = TEXTS.map { findViewById(it) }

    private fun wordsWhole(): Boolean = texts().all { it.isGone || isWhole(it) }

    private companion object {
        val TEXTS = listOf(R.id.settingTitle, R.id.settingSubtitle)
    }
}

// The pill of NestPill (view_setting_nest_pill.xml), which can go without its
// count. Decided while its row is measured, so nothing here asks for a layout.
internal class NestPillView(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {

    private var brief = false

    fun measureAnew(brief: Boolean) {
        this.brief = brief
        forceLayout()
    }

    override fun measureChildWithMargins(
        child: View,
        widthSpec: Int,
        usedWidth: Int,
        heightSpec: Int,
        usedHeight: Int
    ) {
        if (brief && child.id == R.id.nestCount) {
            child.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
        } else {
            super.measureChildWithMargins(child, widthSpec, usedWidth, heightSpec, usedHeight)
        }
    }
}
