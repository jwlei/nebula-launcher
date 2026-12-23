package com.supernova.launcher.widget

import android.content.Context
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.ui.FolderOwnStyle
import com.supernova.launcher.ui.FolderPopup
import com.supernova.launcher.ui.FolderSpacing
import com.supernova.launcher.ui.GlassPillDrawable
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.ui.theme.gradientPick
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

// Nebula: an open folder's card as it is drawn now (FolderPopup), for a
// Folder widget to wear (LookSource.FOLDER): the Folder style with the
// folder's own look over it. surface: its colour with its opacity, which a
// gradient keeps the opacity of; blur: in percent, as BlurPanelConfig's;
// cornersDp: top left, top right, bottom right, bottom left; padding: from
// the card's edges to what is in it.
data class FolderCard(
    val surface: Int,
    val text: Int,
    val gradient: GradientPick?,
    val blur: Int,
    val cornersDp: List<Float>,
    val outline: SurfaceBorder.Outline,
    val glass: PaneGlass?,
    val padding: WidgetRoom
) {

    // The look in this card's colours, and with its corners and blur while
    // it has none of its own (cornerFollows, blurFollows). Where the corners
    // differ, the look has the smallest, which cuts into none of them
    // (uneven has each).
    fun wear(look: BlurPanelConfig): BlurPanelConfig {
        val worn = look.copy(
            color = HexColor.format(surface), gradient = gradient != null,
            contentColor = HexColor.format(text), contentGradient = null,
            cornerDp = if (look.cornerFollows) cornersDp.min().roundToInt() else look.cornerDp,
            blur = if (look.blurFollows) blur else look.blur
        )
        val pick = gradient ?: return worn
        return worn.copy(
            gradientIndex = pick.index, gradientLight = pick.light, gradientFlip = pick.flip, gradientAngle = pick.angle
        )
    }

    // Each corner's radius, for a look that follows them where they differ;
    // null for one radius all round, the look's.
    fun uneven(look: BlurPanelConfig): List<Float>? =
        cornersDp.takeIf { look.cornerFollows && it.distinct().size > 1 }

    // The card's glass, in place of its colour, blur and border, as the
    // open folder has it; null while that is off, or for a look with its
    // colours from elsewhere. look: as worn.
    fun pane(look: BlurPanelConfig, density: Float): GlassPillDrawable? =
        glass?.takeIf { look.source == LookSource.FOLDER }?.let {
            GlassPillDrawable(
                it, look.cornerDp * density,
                uneven(look)?.let { dp -> FloatArray(dp.size) { corner -> dp[corner] * density } },
                edgePx = FolderPopup.GLASS_EDGE_DP * density
            )
        }

    companion object {
        // A Folder widget's look until something on it is changed: the card's.
        val DEFAULT_LOOK: BlurPanelConfig =
            BlurPanelConfig.plain(FolderPopup.DEFAULT_WINDOW_RADIUS_DP).from(LookSource.FOLDER)

        private const val CORNERS = 4

        // prefs: the folder's, its own look already in them (FolderLooks.prefs).
        fun of(context: Context, prefs: LauncherPrefs, own: FolderLook?): FolderCard {
            val drawn = Styles.resolve(context, prefs).of(SurfaceId.FOLDER)
            val room = FolderSpacing.of(prefs)
            return FolderCard(
                surface = drawn.surface,
                text = drawn.text,
                gradient = gradient(context, prefs),
                blur = LookColors.percentOf(blur(prefs, own)),
                cornersDp = drawn.cornerRadiiDp?.toList()
                    ?: List(CORNERS) { FolderPopup.DEFAULT_WINDOW_RADIUS_DP.toFloat() },
                outline = drawn.outline,
                glass = GlassPrefs.folder(prefs),
                padding = WidgetRoom(side = room.cardPadH, top = room.cardPadV, bottom = room.cardPadBottom)
            )
        }

        // Read from these prefs' own style: SurfaceGradients has only the
        // gradients of whichever prefs were resolved last.
        private fun gradient(context: Context, prefs: LauncherPrefs): GradientPick? =
            MaterialSurfaces.drawn(StyleConfig.decode(prefs.styleConfig), prefs, ThemedColors.isNight(context))
                .getValue(SurfaceId.FOLDER).surface.gradientPick()

        // The folder's own blur, else every folder's. A folder with a style
        // of its own no longer follows Windows and menus in its prefs, whose
        // blur its card still has: that is read from the launcher's prefs,
        // as the card's plate does (BackdropDrawable).
        private fun blur(prefs: LauncherPrefs, own: FolderLook?): Int = own?.let(FolderOwnStyle::blur)
            ?: BackdropStrength.of(if (own?.style == null) prefs else Backdrop.prefs, SurfaceId.FOLDER)
    }
}

// Nebula: the card each Folder widget shows, by widget id: a look is drawn
// from the id alone (WidgetLooks), which doesn't say which folder it is of.
// What draws the widget keeps it here, with each change of the settings or
// of the folder.
object FolderCards {

    private val cards = ConcurrentHashMap<Int, FolderCard>()

    // Null until the widget's folder has been drawn once.
    fun of(id: Int): FolderCard? = cards[id]

    // The widget is drawn again when its card changed.
    fun keep(id: Int, card: FolderCard) {
        if (cards.put(id, card) != card) BlurPanels.redraw(id)
    }

    fun forget(ids: IntArray) = ids.forEach { cards.remove(it) }

    // Whether any card blurs, so the wallpaper's picture is wanted
    // (Backdrop.wanted). Glass is drawn without it.
    val anyBlur: Boolean get() = cards.values.any { it.blur > 0 && it.glass == null }
}
