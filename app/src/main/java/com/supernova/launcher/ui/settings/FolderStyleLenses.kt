package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderOwnStyle
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import kotlin.math.roundToInt

// Nebula (F2): the settings of a folder's own, one by one: what the folder
// has (null follows the Folders page) and the look with another value.
internal object FolderStyleLenses {

    private const val CORNERS = 4

    fun <T> own(get: (FolderLook) -> T?, put: (FolderLook, T?) -> FolderLook) = FolderStyleRows.Own(get, put)

    // One of its label settings; none left is no label style of its own.
    fun <T> label(get: (LabelOverride) -> T?, put: (LabelOverride, T?) -> LabelOverride) = FolderStyleRows.Own(
        { look -> look.labelStyle?.let(get) },
        { look, v -> look.copy(labelStyle = put(look.labelStyle ?: LabelOverride(), v).takeUnless { it.isEmpty() }) }
    )

    // Its colours (opacity and blur too); cleared, its shape and border stay.
    val colors = FolderStyleRows.Own<Boolean>(
        { look -> true.takeIf { look.style?.let(FolderOwnStyle::hasColors) == true } },
        { look, _ -> look.copy(style = look.style?.let { styleWith(it, SurfaceStyle()) }) }
    )

    val radius = FolderStyleRows.Own<Int>(
        { look -> look.style?.cornerRadii?.firstOrNull()?.roundToInt() },
        { look, v ->
            val style = (look.style ?: SurfaceStyle()).copy(cornerRadii = v?.let { r -> List(CORNERS) { r.toFloat() } })
            look.copy(style = FolderOwnStyle.orNull(style))
        }
    )

    // Its border width (0 none); one of its own starts from the page's
    // sides and kind. Its colour is a part of its own (borderColor).
    fun border(prefs: () -> LauncherPrefs) = FolderStyleRows.Own<Int>(
        { look -> look.style?.borderWidth },
        { look, v ->
            val style = look.style ?: SurfaceStyle()
            val from = if (style.borderWidth != null) {
                style
            } else {
                StyleConfig.decode(prefs().styleConfig).effective(SurfaceId.FOLDER)
            }
            val own = style.copy(
                borderWidth = v,
                borderSides = from.borderSides.takeIf { v != null }, borderType = from.borderType.takeIf { v != null }
            )
            look.copy(style = FolderOwnStyle.orNull(own))
        }
    )

    // Its border's colour ("#AARRGGBB"), the same by day and by night.
    val borderColor = FolderStyleRows.Own<String>(
        { look -> look.style?.borderColor },
        { look, v -> look.copy(style = FolderOwnStyle.orNull((look.style ?: SurfaceStyle()).copy(borderColor = v))) }
    )

    // The colours picked on the sheet, kept with its own shape and border.
    fun withColors(look: FolderLook, picked: SurfaceStyle): FolderLook =
        look.copy(style = styleWith(look.style ?: SurfaceStyle(), picked))

    private fun styleWith(style: SurfaceStyle, colors: SurfaceStyle): SurfaceStyle? =
        FolderOwnStyle.orNull(FolderOwnStyle.withColors(style, colors))
}
