package com.supernova.launcher.ui

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.supernova.launcher.data.BlankIcon
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.GlassPainter
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.SettingEnumSerializer
import kotlin.math.ceil

@kotlinx.serialization.Serializable(with = FolderPreviewStyle.Names::class)
enum class FolderPreviewStyle {
    GRID,
    STACK,
    FAN,
    LINE,
    RADIAL,
    RADIAL_DENSE,
    GRID_3X3,

    // Nebula: from here on (FolderPreviewLayout, FolderPreviewPick.autoGrid).
    FIRST_IN_FRONT,
    GRID_AUTO,
    FIRST_ABOVE,
    RING_FIVE,
    FIRST_BESIDE,
    FIRST_CORNER,
    FIRST_ARC,
    HALO,
    FIRST_BADGE,
    TWO_OVER_THREE,
    CAROUSEL,
    PILE,
    TRAIL,
    GRID_NESTED;

    // Nebula: without one the first app is nearly the icon's own size, and a
    // plate would show as a rim round it.
    val hasPlate: Boolean get() = this != FIRST_IN_FRONT && this != FIRST_BADGE

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<FolderPreviewStyle>("FolderPreviewStyle", entries, GRID)

    companion object {
        fun fromName(name: String): FolderPreviewStyle = Names.parse(name)
    }
}

// Folder preview: a plate with member icons arranged per the chosen style -
// tiled grids, offset stack, rotated fan, a single row, icon rings, or a
// large first app with the next behind or below it. The
// plate clips to `shape` when one is set (plateShape: the folder's own pick,
// else the icons'), and can carry an accent outline; member icons are kept
// inside the plate, unless they are set larger than usual (appsScale). It
// is dressed as the icons are: a glass pane for iconGlass, the icons' drop
// shadow for iconShadow.
class FolderIconDrawable(
    private val members: List<Drawable>,
    private val sizePx: Int,
    private val style: FolderPreviewStyle = FolderPreviewStyle.GRID,
    plateColor: Int = DEFAULT_PLATE_COLOR,
    private val shape: IconShape? = null,
    private val customSpec: CustomShapeSpec? = null,
    outlineColor: Int = 0,
    private val outlineWidthPx: Float = 0f,
    // First member drawn large and centred, the next three small along the
    // bottom; overrides the arrangement of every style.
    private val prioritizeFirst: Boolean = false,
    // The plate as glass, the pane an icon with this colour's background
    // gets; OFF fills it with plateColor.
    private val glass: PaneGlass? = null,
    // The icons' drop shadow, cast by the plate's outline.
    private val shadow: Boolean = false
) : Drawable(), BlankIcon.IconHolder {

    override val held: List<Drawable> get() = members

    private val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = plateColor
    }

    // The plate, its shadow and rim, painted once per size and drawn from
    // here every frame: a blur and a pane are too slow for draw(). plateArea
    // is where it goes: past the bounds on every side, room for the shadow.
    private var plate: Bitmap? = null
    private val plateArea = RectF()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    // Nebula: how many times its size the plate is painted, for a view that
    // stretches this drawable to its own (a Large folder's is twice as big).
    // Set before it is drawn. The apps and the outline are drawn straight on
    // the view and need none.
    var plateScale: Float = 1f

    // Nebula: how many times their usual size the apps are drawn: the size set
    // (FolderAppSize) of what fits the plate (FolderIconFit). Set over 100
    // they lie on the plate, reaching over its edge and outline, rather than
    // being cut by it, and past the bounds, as the plate's shadow does. A view
    // that shows it is drawn again by the caller.
    private var appsScale: Float = 1f
    private var overEdge = false
    private var appSize = PERCENT.toInt()
    private var fit = 1f

    // Nebula: whether the plate is shown (FolderPlate). Hidden, its outline,
    // shadow and glass go with it, and it has no shape the apps must fit.
    private var plateShown = true

    // The size the apps are set to, and whether they have a plate behind them.
    fun setAppSize(prefs: LauncherPrefs, own: FolderLook? = null) {
        appSize = FolderAppSize.of(prefs, own)
        plateShown = FolderPlate.shown(prefs, own)
        fit = if (plateShown) fitOnPlate(prefs) else 1f
        fitApps()
    }

    private fun fitOnPlate(prefs: LauncherPrefs): Float {
        val icon = IconOutlines.of(prefs.iconShape, CustomShapeSpec.decode(prefs.iconShapeCustom))
        return FolderIconFit.of(style, prioritizeFirst, members.size, IconOutlines.of(shape, customSpec), icon)
    }

    // How far past its edge the apps may go where it is shown, as a share of
    // its side (FolderAppSize.room). Set by the tile's view as it draws it
    // (TileIconView); a tenth anywhere else.
    var room: Float = ICON_PICTURE_ROOM_FRACTION
        set(value) {
            if (field == value) return
            field = value
            fitApps()
        }

    private fun fitApps() {
        val drawn = FolderAppSize.drawn(appSize, style, prioritizeFirst, room, fit)
        overEdge = drawn > PERCENT
        appsScale = drawn / PERCENT * fit
    }

    // Nebula: how many times its size the view shows it, set as room is. The
    // outline is drawn that much thinner, so it is its own width on the
    // screen, on a Large folder as on the others.
    var stretch: Float = 1f
        set(value) {
            if (field == value || value <= 0f) return
            field = value
            outlinePaint?.strokeWidth = outlineWidthPx / value
        }

    init {
        // A folder inside keeps to its own plate: this one's room is only
        // measured for the apps it draws itself.
        members.forEach { (it as? FolderIconDrawable)?.room = 0f }
    }

    private val outlinePaint: Paint? = if (outlineColor != 0 && outlineWidthPx > 0f) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            this.style = Paint.Style.STROKE
            strokeWidth = outlineWidthPx
        }
    } else {
        null
    }

    // Nebula: where the apps stand, for every style from one table, the one
    // the fit goes by (FolderIconFit); in px once the bounds are known.
    private val apps = if (members.isEmpty()) emptyList() else FolderIconApps.of(style, prioritizeFirst, members.size)
    private val drawOrder = FolderIconApps.drawOrder(style, prioritizeFirst, apps.size)
    private var drawn = emptyList<FolderIconApps.Drawn>()

    // The apps as they are drawn now, those underneath first, by their place
    // among the icon's memberCount: what Apps fly out starts from (FolderFlight).
    internal val appsDrawn: List<IndexedValue<FolderIconApps.App>>
        get() = drawOrder.map { index ->
            val app = apps[index]
            IndexedValue(
                index, app.copy(x = app.x * appsScale, y = app.y * appsScale, side = app.side * appsScale)
            )
        }
    internal val memberCount: Int get() = members.size

    private val styleHasPlate = !FolderAppSize.plateless(style, prioritizeFirst)

    // An empty folder keeps its plate, or there would be nothing to see.
    private val plateless: Boolean get() = members.isNotEmpty() && !(plateShown && styleHasPlate)

    // Plate path rebuilt only when bounds change, never in draw().
    private var platePath = Path()

    override fun onBoundsChange(bounds: Rect) {
        platePath = IconOutlines.path(shape, customSpec, bounds.width())
            .apply { offset(bounds.left.toFloat(), bounds.top.toFloat()) }
        plate?.recycle()
        plate = null
        drawn = apps.map { it.drawnIn(bounds.width()) }
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        if (plateless) {
            drawScaled(canvas)
            return
        }
        val painted = plate ?: paintPlate().also { plate = it }
        canvas.drawBitmap(painted, null, plateArea, bitmapPaint)

        if (members.isNotEmpty() && !overEdge) {
            canvas.withClip(platePath) { drawScaled(this) }
        }

        outlinePaint?.let { canvas.drawPath(platePath, it) }
        if (members.isNotEmpty() && overEdge) drawScaled(canvas)
    }

    private fun drawScaled(canvas: Canvas) =
        canvas.withScale(appsScale, appsScale, bounds.exactCenterX(), bounds.exactCenterY()) { drawMembers(this) }

    // Nebula: moved and scaled to its place, never rounded to whole px: these
    // are the drawable's own px, which a Large folder's view stretches four
    // times, and rounded ones put the apps off the middle by that much.
    private fun drawMembers(canvas: Canvas) {
        for (index in drawOrder) {
            val app = drawn[index]
            canvas.withTranslation(bounds.exactCenterX() + app.x, bounds.exactCenterY() + app.y) {
                if (app.turn != 0f) rotate(app.turn)
                scale(app.scale, app.scale)
                translate(-app.px / 2f, -app.px / 2f)
                members[index].setBounds(0, 0, app.px, app.px)
                members[index].draw(this)
            }
        }
    }

    // Shadow first, then the plate over it: plateColor, or the glass pane and
    // its rim. The shadow is kept only outside the plate, as a glass icon's
    // is - seen through a pane or a translucent plate it just muddies it. It
    // is the icons' (IconRenderer.withShadow): 30% black, blurred 2dp and
    // dropped 1dp at the 48dp base size, scaled with the plate.
    private fun paintPlate(): Bitmap {
        val size = ceil(bounds.width() * plateScale).toInt()
        val height = ceil(bounds.height() * plateScale).toInt()
        val local = Path(platePath).apply {
            offset(-bounds.left.toFloat(), -bounds.top.toFloat())
            transform(Matrix().apply { setScale(plateScale, plateScale) })
        }
        val blur = size * SHADOW_BLUR / BASE_SIZE
        val drop = size * SHADOW_DROP / BASE_SIZE
        val margin = if (shadow) ceil(blur + drop).toInt() else 0
        val bitmap = createBitmap(size + 2 * margin, height + 2 * margin)
        plateArea.set(0f, 0f, bitmap.width / plateScale, bitmap.height / plateScale)
        plateArea.offset(bounds.left - margin / plateScale, bounds.top - margin / plateScale)
        val canvas = Canvas(bitmap)
        canvas.withTranslation(margin.toFloat(), margin.toFloat()) {
            if (shadow && blur > 0f) {
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = SHADOW_COLOR
                    maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
                }
                withTranslation(0f, drop) { drawPath(local, shadowPaint) }
                drawPath(local, Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = CLEAR })
            }
            if (glass == null) {
                drawPath(local, platePaint)
            } else {
                withClip(local) { painter.drawPane(this, glass, size, height) }
                painter.drawEdge(this, local, glass, size, height)
            }
        }
        return bitmap
    }

    override fun getIntrinsicWidth(): Int = sizePx

    override fun getIntrinsicHeight(): Int = sizePx

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        const val DEFAULT_PLATE_COLOR = 0x59FFFFFF

        // Nebula: a folder's icon of its members' icons as prefs set it.
        // ItemIcons makes home's, the dock's and the drawer's with it, and
        // the Folders page's preview its own. own: the folder's own look.
        fun composed(
            context: android.content.Context,
            prefs: LauncherPrefs,
            icons: List<Drawable>,
            sizePx: Int,
            own: FolderLook? = null
        ): FolderIconDrawable {
            val apps = FolderLooks.iconPrefs(prefs, own)
            val folder = com.supernova.launcher.ui.theme.Styles.resolve(context, prefs)
                .of(com.supernova.launcher.ui.theme.SurfaceId.FOLDER)
            return FolderIconDrawable(
                icons, sizePx,
                style = apps.folderPreviewStyle,
                plateColor = plateColor(
                    com.supernova.launcher.ui.theme.MaterialSurfaces.folderIconMatches(prefs),
                    com.supernova.launcher.ui.theme.MaterialOverrides.folderIcon(prefs), folder.surface
                ),
                shape = plateShape(prefs.folderIconShape, prefs),
                customSpec = CustomShapeSpec.decode(prefs.iconShapeCustom),
                outlineColor = if (prefs.folderIconOutline) folder.accent else 0,
                outlineWidthPx = 2f * context.resources.displayMetrics.density,
                prioritizeFirst = apps.folderPrioritizeFirst,
                glass = glassFor(prefs),
                shadow = prefs.iconShadow
            ).apply { setAppSize(prefs, own) }
        }

        // The plate: the folder window's colour when matched, else the
        // picked one (Default = see-through white).
        fun plateColor(match: Boolean, picked: String, windowSurface: Int): Int =
            if (match) windowSurface else LabelStyler.parseColor(picked, DEFAULT_PLATE_COLOR)

        // What a folder's own icon is drawn from, for the page and dock
        // signatures: a custom icon, or Reshape turned off for one, changes
        // nothing else they look at, and the old icon stayed on screen.
        // What an item's icon is drawn from beyond its app: a folder's or a
        // launcher action's picked icon, a shortcut's picture and its Edit.
        fun customIconKey(folder: com.supernova.launcher.data.LauncherItem): String =
            "${folder.customIconPack}/${folder.customIconName}/${folder.iconBase64?.hashCode()}/${folder.iconRaw}" +
                "/${folder.shortcutEdit?.hashCode()}/${folder.appEdit?.hashCode()}"

        // The plate's shape: the folder's own pick, else the icons' -
        // "" (Default) follows the icon shape.
        fun plateShape(folderIconShape: String, prefs: LauncherPrefs): IconShape =
            if (folderIconShape.isEmpty()) prefs.iconShape else IconShape.fromName(folderIconShape)

        // The icons' glass, unless the folder's icon has a colour of its own:
        // the glass hid it, and Color did nothing (upstream #761).
        fun glassFor(prefs: LauncherPrefs): PaneGlass? =
            GlassPrefs.icons(prefs)
                .takeUnless { com.supernova.launcher.ui.theme.folderIconColored(prefs) }

        private const val SHADOW_COLOR = 0x4D000000
        private const val BASE_SIZE = 48f
        private const val PERCENT = 100f
        private const val SHADOW_BLUR = 2f
        private const val SHADOW_DROP = 1f
        private val CLEAR = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        // Stateless apart from its grain tile, which every plate can share.
        private val painter = GlassPainter()
    }
}
