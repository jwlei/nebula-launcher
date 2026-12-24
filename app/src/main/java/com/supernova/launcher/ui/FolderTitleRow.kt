package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import com.supernova.launcher.widget.FolderWidgetSettings.Side
import kotlin.math.ceil

// Nebula: the name row of an open folder's card (popup_folder.xml), and of the
// settings' preview of it. The name is first and has all the width the app
// count and the buttons after it leave, so at the end it stands beside them
// and never under them. In the middle it is the card's middle that counts,
// not the middle of what they leave (lead).
class FolderTitleRow @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val name: TextView get() = getChildAt(0) as TextView

    // What the name's start padding has over its own now.
    private var lead = 0

    // Set once the row has its views.
    var side: Side = Side.START
        set(value) {
            field = value
            val rest = name.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK.inv()
            name.gravity = rest or gravityOf(value)
            requestLayout()
        }

    override fun onFinishInflate() {
        super.onFinishInflate()
        // A field as wide as this one lays nothing out again as it is typed in.
        name.doAfterTextChanged { if (side == Side.CENTER) requestLayout() }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        // The card asks once how wide the row would be, then gives it its width.
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.EXACTLY) return
        val field = name.measuredWidth
        val next = if (side == Side.CENTER) lead(field, measuredWidth - field, nameWidth()) else 0
        if (next == lead) return
        val own = name.paddingStart - lead
        name.setPaddingRelative(own + next, name.paddingTop, name.paddingEnd, name.paddingBottom)
        lead = next
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    // The name as it is typed, or the hint in its place, with its own padding.
    private fun nameWidth(): Int {
        val shown = name.text.ifEmpty { name.hint ?: "" }
        val text = ceil(name.paint.measureText(shown, 0, shown.length)).toInt()
        return text + name.paddingStart - lead + name.paddingEnd
    }

    // By gravity: an app with no right-to-left layouts (supportsRtl) has its
    // views' text alignment ignored. The end is the row's, where Gravity.END
    // is the text's: an Arabic name would be back at the start. The start
    // stays the text's, as the name always had it.
    private fun gravityOf(side: Side): Int = when (side) {
        Side.START -> Gravity.START
        Side.CENTER -> Gravity.CENTER_HORIZONTAL
        Side.END -> Gravity.getAbsoluteGravity(Gravity.END, layoutDirection)
    }

    companion object {
        // The room to keep free before a name in the middle: as much as what
        // comes after its field takes, so its middle is the card's. A name
        // too long for that needs some of it back, and moves towards the
        // start until it has the whole field.
        fun lead(field: Int, after: Int, name: Int): Int = (field - name).coerceIn(0, after.coerceAtLeast(0))
    }
}
