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
import androidx.core.graphics.withRotation
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.GlassPainter
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.SettingEnumSerializer
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
) : Drawable() {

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
    // the view and need none; a larger sizePx would thin the outline.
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

    // draw() runs every frame; slice the member lists once.
    private val shownFour = members.take(4)
    private val shownThree = members.take(3)
    private val shownSeven = members.take(7)
    private val shownNine = members.take(9)

    // Nebula: where the styles laid out in FolderPreviewLayout put them.
    private val spots = FolderPreviewLayout.spots(style, members.size)
    private val drawOrder = FolderPreviewLayout.drawOrder(style, spots.size)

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

    private fun drawMembers(canvas: Canvas) {
        if (prioritizeFirst) {
            drawPrioritized(canvas)
            return
        }
        when (style) {
            FolderPreviewStyle.GRID -> drawGrid(canvas)
            FolderPreviewStyle.STACK -> drawStack(canvas)
            FolderPreviewStyle.FAN -> drawFan(canvas)
            FolderPreviewStyle.LINE -> drawLine(canvas)
            FolderPreviewStyle.RADIAL -> drawRadial(canvas, shownSeven, ringScale = 0.26f, centerScale = 0.34f)
            FolderPreviewStyle.RADIAL_DENSE -> drawRadial(canvas, shownNine, ringScale = 0.22f, centerScale = 0.30f)
            FolderPreviewStyle.GRID_3X3 -> drawGrid3x3(canvas)
            FolderPreviewStyle.GRID_AUTO ->
                if (FolderPreviewPick.autoGrid(members.size) == FolderPreviewStyle.GRID) {
                    drawGrid(canvas)
                } else {
                    drawGrid3x3(canvas)
                }
            FolderPreviewStyle.FIRST_IN_FRONT, FolderPreviewStyle.FIRST_ABOVE,
            FolderPreviewStyle.RING_FIVE, FolderPreviewStyle.FIRST_BESIDE, FolderPreviewStyle.FIRST_CORNER,
            FolderPreviewStyle.FIRST_ARC, FolderPreviewStyle.HALO, FolderPreviewStyle.FIRST_BADGE,
            FolderPreviewStyle.TWO_OVER_THREE, FolderPreviewStyle.CAROUSEL, FolderPreviewStyle.PILE,
            FolderPreviewStyle.TRAIL, FolderPreviewStyle.GRID_NESTED -> drawSpots(canvas)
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

    // folderPrioritizeFirst pref: the first member fills most of the plate,
    // the next three sit in a small row along the bottom edge.
    private fun drawPrioritized(canvas: Canvas) {
        val size = bounds.width().toFloat()
        val first = members.first()
        val mainSize = (size * 0.62f).toInt()
        val mainLeft = (bounds.left + (size - mainSize) / 2f).toInt()
        val mainTop = (bounds.top + size * 0.08f).toInt()
        first.setBounds(mainLeft, mainTop, mainLeft + mainSize, mainTop + mainSize)
        first.draw(canvas)

        val rest = members.drop(1).take(3)
        if (rest.isEmpty()) return
        val miniSize = (size * 0.20f).toInt()
        val gap = size * 0.04f
        val rowWidth = rest.size * miniSize + (rest.size - 1) * gap
        var x = bounds.left + (size - rowWidth) / 2f
        val y = (bounds.bottom - size * 0.08f - miniSize).toInt()
        rest.forEach { drawable ->
            drawable.setBounds(x.toInt(), y, x.toInt() + miniSize, y + miniSize)
            drawable.draw(canvas)
            x += miniSize + gap
        }
    }

    private fun drawSpots(canvas: Canvas) {
        val side = bounds.width()
        for (index in drawOrder) {
            val spot = spots[index]
            val left = bounds.left + (spot.left * side).roundToInt()
            val top = bounds.top + (spot.top * side).roundToInt()
            val size = (spot.size * side).toInt()
            members[index].setBounds(left, top, left + size, top + size)
            canvas.withRotation(spot.turn, left + size / 2f, top + size / 2f) { members[index].draw(this) }
        }
    }

    private fun drawGrid(canvas: Canvas) {
        val padding = bounds.width() * 0.12f
        val gap = bounds.width() * 0.04f
        val cell = ((bounds.width() - (padding * 2) - gap) / 2f).toInt()
        shownFour.forEachIndexed { index, drawable ->
            val col = index % 2
            val row = index / 2
            val left = (bounds.left + padding + col * (cell + gap)).toInt()
            val top = (bounds.top + padding + row * (cell + gap)).toInt()
            drawable.setBounds(left, top, left + cell, top + cell)
            drawable.draw(canvas)
        }
    }

    // Up to three icons overlapping toward the bottom-right, first on top.
    private fun drawStack(canvas: Canvas) {
        val iconSize = (bounds.width() * 0.52f).toInt()
        val step = (bounds.width() * 0.12f).toInt()
        val shown = shownThree
        val start = (bounds.width() - iconSize - step * (shown.size - 1)) / 2
        shown.asReversed().forEachIndexed { reversedIndex, drawable ->
            val index = shown.size - 1 - reversedIndex
            val left = bounds.left + start + index * step
            val top = bounds.top + start + index * step
            drawable.setBounds(left, top, left + iconSize, top + iconSize)
            drawable.draw(canvas)
        }
    }

    // Up to three icons splayed like held cards.
    private fun drawFan(canvas: Canvas) {
        val iconSize = (bounds.width() * 0.5f).toInt()
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        val shown = shownThree
        val angles = when (shown.size) {
            1 -> listOf(0f)
            2 -> listOf(-14f, 14f)
            else -> listOf(-22f, 0f, 22f)
        }
        shown.forEachIndexed { index, drawable ->
            canvas.save()
            canvas.rotate(angles[index], cx, cy + bounds.height() * 0.3f)
            val left = (cx - iconSize / 2f).toInt()
            val top = (cy - iconSize / 2f).toInt()
            drawable.setBounds(left, top, left + iconSize, top + iconSize)
            drawable.draw(canvas)
            canvas.restore()
        }
    }

    // Up to three icons in a centered row.
    private fun drawLine(canvas: Canvas) {
        val shown = shownThree
        val gap = bounds.width() * 0.06f
        val iconSize = ((bounds.width() * 0.8f - gap * (shown.size - 1)) / shown.size).toInt()
        val totalWidth = iconSize * shown.size + gap * (shown.size - 1)
        var left = bounds.left + ((bounds.width() - totalWidth) / 2f)
        val top = (bounds.exactCenterY() - iconSize / 2f).toInt()
        shown.forEach { drawable ->
            drawable.setBounds(left.toInt(), top, left.toInt() + iconSize, top + iconSize)
            drawable.draw(canvas)
            left += iconSize + gap
        }
    }

    // One center icon with the rest evenly spaced on a ring around it,
    // starting at 12 o'clock. Positions are trig-computed per icon; nothing
    // allocates.
    private fun drawRadial(canvas: Canvas, shown: List<Drawable>, ringScale: Float, centerScale: Float) {
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        val centerSize = (bounds.width() * centerScale).toInt()
        val first = shown.first()
        first.setBounds(
            (cx - centerSize / 2f).toInt(), (cy - centerSize / 2f).toInt(),
            (cx + centerSize / 2f).toInt(), (cy + centerSize / 2f).toInt()
        )
        first.draw(canvas)

        val ring = shown.size - 1
        if (ring <= 0) return
        val ringSize = (bounds.width() * ringScale).toInt()
        val radius = bounds.width() * 0.335f
        for (index in 0 until ring) {
            val angle = -Math.PI / 2 + index * (2 * Math.PI / ring)
            val ix = cx + (radius * cos(angle)).toFloat()
            val iy = cy + (radius * sin(angle)).toFloat()
            val drawable = shown[index + 1]
            drawable.setBounds(
                (ix - ringSize / 2f).toInt(), (iy - ringSize / 2f).toInt(),
                (ix + ringSize / 2f).toInt(), (iy + ringSize / 2f).toInt()
            )
            drawable.draw(canvas)
        }
    }

    // Nine mini icons tiled 3 x 3.
    private fun drawGrid3x3(canvas: Canvas) {
        val padding = bounds.width() * 0.10f
        val gap = bounds.width() * 0.03f
        val cell = ((bounds.width() - (padding * 2) - gap * 2) / 3f).toInt()
        shownNine.forEachIndexed { index, drawable ->
            val col = index % 3
            val row = index / 3
            val left = (bounds.left + padding + col * (cell + gap)).toInt()
            val top = (bounds.top + padding + row * (cell + gap)).toInt()
            drawable.setBounds(left, top, left + cell, top + cell)
            drawable.draw(canvas)
        }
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
