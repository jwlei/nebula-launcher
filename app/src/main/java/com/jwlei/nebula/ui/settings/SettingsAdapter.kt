package com.jwlei.nebula.ui.settings

import android.content.res.ColorStateList
import android.graphics.Outline
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.CompoundButton
import android.widget.SeekBar
import androidx.annotation.StringRes
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemSettingAccordionBinding
import com.jwlei.nebula.databinding.ItemSettingGroupLabelBinding
import com.jwlei.nebula.databinding.ItemSettingGroupRowBinding
import com.jwlei.nebula.databinding.ItemSettingLabelGroupBinding
import com.jwlei.nebula.databinding.ItemSettingPreviewBinding
import com.jwlei.nebula.databinding.ItemSettingSectionBinding
import com.jwlei.nebula.databinding.ItemSettingSliderBinding
import com.jwlei.nebula.databinding.ItemSettingStyleTargetBinding
import com.jwlei.nebula.databinding.ItemSettingToggleBinding
import com.jwlei.nebula.ui.StepperSpeech
import com.jwlei.nebula.ui.Steppers

// Renders SettingItems from the latest LauncherPrefs snapshot. Prefs updates
// rebind rows; controls the user is actively touching are left alone so a
// state emission can't clobber an in-progress gesture.
class SettingsAdapter(private val previews: PreviewController) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // The row a tap came from, reported before the row's own action runs.
    // Choice actions are plain () -> Unit and have no view of their own, so
    // this is how a settings menu knows what to open under.
    var onRowTapped: ((View) -> Unit)? = null

    // Scrolls to a row of this page and pulses it: where a greyed row's tap
    // leads (SettingItem.waitsOn).
    var onShowRow: ((RowSpot) -> Unit)? = null

    // Nebula: the same for a row on a page of its own (SettingItem.blockedWhen).
    var onShowNeeded: ((NeededRow) -> Unit)? = null

    // Nebula: what a hold on a row does now, null for nothing (HoldToReset).
    var holdOf: (SettingItem, LauncherPrefs) -> SettingItem.Hold? = { item, _ -> item.hold }

    // Nebula: debuggable builds log rows nested under nothing (E6).
    var checksNests = false


    private var items: List<SettingItem> = emptyList()
    private var visible: List<SettingItem> = emptyList()

    // Each Toggle with deeper rows right after it, and those rows: it opens
    // and closes them as the Label group does its band (#227).
    private val nests = java.util.IdentityHashMap<SettingItem, List<SettingItem>>()

    // Nebula: the rows of each row that has them on a page of its own
    // (SettingItem.Row.openAt), which never show here.
    private val paged = java.util.IdentityHashMap<SettingItem.Row, List<SettingItem>>()

    // Each item keeps one id for as long as it is on the page, so a prefs
    // change rebinds every row in its own view. Without them, a rebuild
    // hands the rows out to whichever views come back from the pool, and the
    // row just tapped can lose its view mid-ripple.
    private val ids = java.util.IdentityHashMap<SettingItem, Long>()
    private var nextId = 0L

    init {
        setHasStableIds(true)
    }
    private var prefs = LauncherPrefs()
    // One-shot search-navigation cue, consumed by the next bind of the row
    // it names; null = none. Nebula: by which row it is, as a page can
    // repeat a title (RowSpot).
    private var highlight: RowSpot? = null

    fun setHighlight(spot: RowSpot) {
        highlight = spot
    }

    private fun rowAt(spot: RowSpot): SettingItem? = spot.on(items) { it.shownIn(prefs) }

    // Everything that folds rows is closed by default, and remembered
    // (OpenFolds) per page, and per card where a page repeats a title.
    private val open = mutableSetOf<FoldKey>()
    private var foldKeys: Map<SettingItem, FoldKey> = emptyMap()

    private fun isOpen(item: SettingItem) = foldKeys[item] in open

    private fun openUp(item: SettingItem) {
        foldKeys[item]?.let(open::add)
    }

    // The page the items belong to (a section's title), set with them.
    private var page = 0

    // Every page's rows sit in rounded cards, one per run between Headers,
    // and each Header labels the card under it. An Accordion heads a card of
    // its own, and each Cards page entry is one. SettingsGroupDecoration
    // draws the cards from these. A tiled page (the root list and Style)
    // leads its rows with icon tiles, so its dividers and its untiled rows'
    // text start past the tiles; a section page's start 16dp in.
    var tiled = false
        private set

    fun isGroupCard(position: Int): Boolean =
        position in visible.indices && visible[position] !is SettingItem.Header &&
            visible[position] !is SettingItem.Preview && visible[position] !is AboutBanner &&
            visible[position] !is LockButtons && (visible[position] as? OwnRow)?.inCard != false

    // Whether a hairline goes under the row at position: not by a row that is a
    // line itself (OwnRow.isRule).
    fun hasHairline(position: Int): Boolean =
        listOf(position, position + 1).none { (visible.getOrNull(it) as? OwnRow)?.isRule == true }

    fun isLabel(position: Int): Boolean = position in visible.indices && visible[position] is SettingItem.Header

    // The group label over the row at position: the nearest Header at or
    // before it, unless a Preview comes between (rows under a Preview have
    // no label). 0 for none.
    @StringRes
    fun labelOver(position: Int): Int {
        if (position !in visible.indices) return 0
        val opener = (position downTo 0).asSequence().map { visible[it] }
            .firstOrNull { it is SettingItem.Header || it is SettingItem.Preview }
        return (opener as? SettingItem.Header)?.title ?: 0
    }

    // Where the row sits among the open groups (SettingsBlocks): inside as
    // many as its nesting depth, one more under an open accordion, whether
    // it is an open one's own row, and whether it goes on from the row over it.
    fun placeOf(position: Int): SettingsBlocks.Place = places.getOrNull(position) ?: SettingsBlocks.Place(0)

    private var places: List<SettingsBlocks.Place> = emptyList()

    // How deep each row is nested among the rows that show (shownNests).
    private var nestDepths: Map<SettingItem, Int> = emptyMap()

    // Where each shown row's text starts, in dp.
    private var starts: List<Int> = emptyList()

    fun textStart(position: Int): Int = starts[position]

    private fun place(position: Int, item: SettingItem): SettingsBlocks.Place {
        val opens = when (item) {
            is SettingItem.LabelGroup -> item.shown(prefs)
            is SettingItem.Accordion -> true
            else -> nestOf(item)?.opens == true
        }
        val nested = nestDepths[item] ?: 0
        val depth = if (isGroupCard(position)) SettingsBlocks.depth(nested, underAccordion[position]) else 0
        return SettingsBlocks.Place(depth, opens && isOpen(item), item.goesOn)
    }

    private fun shape(position: Int, item: SettingItem): SettingsBlocks.Shape {
        val icon = when (item) {
            is SettingItem.StyleTarget -> item.strip
            is SettingItem.Row -> item.look.icon != 0
            is SettingItem.Toggle -> item.icon != 0
            else -> false
        }
        return SettingsBlocks.Shape(
            places[position].depth,
            head = item in nests || item is SettingItem.Accordion,
            icon = icon,
            pastIcons = tiled && !icon && (item is SettingItem.Toggle || item is SettingItem.Row)
        )
    }

    // Whether each shown row is one of an open accordion's (its rows run to
    // the next Header, Accordion or Preview).
    private var underAccordion = BooleanArray(0)

    fun startsCard(position: Int): Boolean =
        isGroupCard(position) && (!isGroupCard(position - 1) || breaksBefore(position))

    fun endsCard(position: Int): Boolean =
        isGroupCard(position) && (!isGroupCard(position + 1) || breaksBefore(position + 1))

    private fun breaksBefore(position: Int): Boolean =
        visible[position].headsCard

    // The open ones, for the activity to carry across a recreate and to keep.
    // Set before the first submit, the list's saved scroll finds the rows it
    // was on.
    var openFolds: IntArray
        get() = OpenFolds.toIds(open)
        set(ids) {
            open.clear()
            open.addAll(OpenFolds.fromIds(ids))
            rebuild()
        }

    private fun toggleFold(item: SettingItem) {
        val key = foldKeys[item] ?: return
        if (!open.remove(key)) open.add(key)
        rebuild()
    }

    fun clearHighlight() {
        highlight = null
    }

    // Position of the row in the currently visible list, or -1 (also for
    // title 0, which Preview headers share).
    fun positionOf(spot: RowSpot): Int {
        val row = rowAt(spot)
        return if (row == null) -1 else visible.indexOfFirst { it === row }
    }

    fun spotAt(position: Int): RowSpot? = visible.getOrNull(position)?.let { RowSpot.of(it, items) }

    // Sets the row to flash on its next bind and opens what folds it away.
    // Its position, or -1 for a row the page doesn't show.
    fun reveal(spot: RowSpot): Int {
        setHighlight(spot)
        if (positionOf(spot) < 0) rebuild()
        return positionOf(spot).also { if (it < 0) clearHighlight() }
    }

    // Nebula: the row whose own page has the one asked for, null where that is
    // on this one or hidden.
    fun pageWith(spot: RowSpot): SettingItem.Row? {
        val row = rowAt(spot)?.takeIf { it.shownIn(prefs) } ?: return null
        return paged.entries.firstOrNull { (_, rows) -> rows.any { it === row } }?.key
    }

    // page names the list: a section's title, or 0 for one without
    // accordions. It picks which accordions are open.
    fun submit(items: List<SettingItem>, prefs: LauncherPrefs, @StringRes page: Int = 0, tiled: Boolean = false) {
        this.items = items
        nests.clear()
        paged.clear()
        for ((index, item) in items.withIndex()) {
            // A switch, or a row (Border, over its sides and colour; a kind's
            // row on Theme, over its surfaces), folds the deeper rows under
            // it, closed until opened.
            if (item !is SettingItem.Toggle && item !is SettingItem.Row && item !is SettingItem.StyleTarget) continue
            val rows = items.drop(index + 1).takeWhile { it.nestLevel > item.nestLevel }
            if (item is SettingItem.Row && item.openAt != null) paged[item] = rows
            else if (rows.isNotEmpty()) nests[item] = rows
        }
        if (checksNests) {
            orphanNests(items).forEach { android.util.Log.w(TAG, "Nested row with no switch over it: ${it.title}") }
        }
        val kept = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<SettingItem, Boolean>())
        kept.addAll(items)
        ids.keys.retainAll(kept)
        this.prefs = prefs
        this.page = page
        foldKeys = FoldKey.of(page, items) {
            it in nests || it is SettingItem.Accordion || it is SettingItem.LabelGroup
        }
        this.tiled = tiled
        previews.latestPrefs = prefs
        anew = true
        rebuild()
    }

    fun updatePrefs(prefs: LauncherPrefs) {
        openRevealed(this.prefs, prefs)
        this.prefs = prefs
        previews.latestPrefs = prefs
        rebuild()
    }

    private fun rebuild() {
        // A pending search highlight must be reachable: expand the accordion
        // that covers it before computing visibility.
        val landing = highlight?.let(::rowAt)
        if (landing != null) {
            var scope: SettingItem? = null
            // The switches the current row sits under, outermost first.
            val under = ArrayList<SettingItem>()
            for (item in items) {
                while (under.isNotEmpty() && under.last().nestLevel >= item.nestLevel) under.removeAt(under.lastIndex)
                if (item === landing) under.forEach(::openUp)
                if (item in nests) under.add(item)
                when (item) {
                    is SettingItem.Header, is SettingItem.Preview -> scope = null
                    is SettingItem.Accordion -> scope = item
                    else -> if (item === landing) {
                        scope?.let(::openUp)
                        // Search lands on the Label card for the controls
                        // inside it, so the card opens too.
                        if (item is SettingItem.LabelGroup) openUp(item)
                    }
                }
            }
        }
        val out = ArrayList<SettingItem>(items.size)
        var hidden = false
        // The depth of a closed switch whose deeper rows are skipped, or -1.
        var folded = -1
        for ((index, item) in items.withIndex()) {
            if (folded >= 0 && item.nestLevel > folded) continue
            folded = -1
            val opensGroup = item is SettingItem.Header || item is SettingItem.Accordion
            if (opensGroup || item is SettingItem.Preview) hidden = false
            // A group label or accordion whose rows are all hidden would
            // stand alone over nothing, so it goes with them.
            val shown = item.shownIn(prefs) && (!opensGroup || groupHasRows(index))
            if (!hidden && shown) out.add(item)
            if (item is SettingItem.Accordion) hidden = !isOpen(item)
            // A switch its page hides can't be opened, so it folds nothing:
            // its rows go by their own conditions.
            if (shown && item in nests && !isOpen(item)) folded = item.nestLevel
            if (item in paged) folded = item.nestLevel
        }
        val before = visible
        val rows = ScreenOrder.sorted(out, prefs)
        visible = rows
        underAccordion = accordionRows(rows)
        nestDepths = shownNests(items, rows)
        places = rows.mapIndexed(::place)
        starts = SettingsBlocks.starts(rows.mapIndexed(::shape))
        notifyRows(before, rows)
    }

    // The rows were just submitted: another page's, or the same made anew.
    private var anew = false

    // Those come in at once. Else the rows that came and went are told
    // apart, so they can slide (FoldAnimator), and the rest are rebound in
    // their own views.
    private fun notifyRows(before: List<SettingItem>, after: List<SettingItem>) {
        if (anew) {
            anew = false
            notifyDataSetChanged()
            return
        }
        // A change on top of one still on its way starts from its end.
        if (before != after) list?.itemAnimator?.endAnimations()
        androidx.recyclerview.widget.DiffUtil.calculateDiff(RowsDiff(before, after), false).dispatchUpdatesTo(this)
    }

    private var list: RecyclerView? = null

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        list = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        list = null
    }

    // The same item is the same row, always rebound: what it shows comes
    // from the prefs. The payload keeps it in its own view.
    private class RowsDiff(private val before: List<SettingItem>, private val after: List<SettingItem>) :
        androidx.recyclerview.widget.DiffUtil.Callback() {
        override fun getOldListSize() = before.size
        override fun getNewListSize() = after.size
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
            before[oldItemPosition] === after[newItemPosition]
        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) = false
        override fun getChangePayload(oldItemPosition: Int, newItemPosition: Int): Any = REBIND
    }

    // For each row, whether an open accordion above it heads its card.
    private fun accordionRows(rows: List<SettingItem>): BooleanArray {
        val under = BooleanArray(rows.size)
        var inAccordion = false
        rows.forEachIndexed { index, item ->
            when (item) {
                is SettingItem.Accordion -> inAccordion = true
                is SettingItem.Header, is SettingItem.Preview -> inAccordion = false
                else -> under[index] = inAccordion
            }
        }
        return under
    }

    // Nebula: a change that brings a closed switch's rows into being (a
    // background turned on, a Border set) opens them under it, so what the
    // switch made possible is in view without a second tap (E1).
    private fun openRevealed(before: LauncherPrefs, after: LauncherPrefs) {
        for ((item, rows) in nests) {
            if (item.title == 0 || isOpen(item) || !item.shownIn(after)) continue
            if (rows.none { it.shownIn(before) } && rows.any { it.shownIn(after) }) openUp(item)
        }
    }

    // Whether the Header or Accordion at index has a row its prefs show,
    // collapsed or not: its rows run to the next Header, Accordion or
    // Preview.
    private fun groupHasRows(index: Int): Boolean = groupRows(index).any { it.shownIn(prefs) }

    private fun groupRows(index: Int): List<SettingItem> =
        items.drop(index + 1)
            .takeWhile { it !is SettingItem.Header && it !is SettingItem.Accordion && it !is SettingItem.Preview }

    // Nebula: how many rows an accordion's tap brings, for its pill: counted
    // as a switch's are (rowsOpened), a closed switch among them keeping its
    // own away.
    private fun rowsUnder(accordion: SettingItem.Accordion): Int =
        rowsOpened(groupRows(items.indexOfFirst { it === accordion }), { it.shownIn(prefs) }) {
            it in nests && !isOpen(it)
        }

    override fun getItemCount(): Int = visible.size

    override fun getItemId(position: Int): Long = ids.getOrPut(visible[position]) { nextId++ }

    override fun getItemViewType(position: Int): Int = when (visible[position]) {
        is SettingItem.Toggle -> TYPE_TOGGLE
        is SettingItem.Slider -> TYPE_SLIDER
        is SettingItem.Row -> TYPE_ROW
        is SettingItem.SectionLink -> TYPE_SECTION
        is SettingItem.Preview -> TYPE_PREVIEW
        is SettingItem.Header -> TYPE_HEADER
        is SettingItem.Accordion -> TYPE_ACCORDION
        is SettingItem.StyleTarget -> TYPE_STYLE_TARGET
        is SettingItem.LabelGroup -> TYPE_LABEL_GROUP
        is AboutBanner -> TYPE_ABOUT_BANNER
        is LockButtons -> TYPE_LOCK_BUTTONS
        is OwnRow -> (visible[position] as OwnRow).viewType
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_TOGGLE -> ToggleHolder(
                ItemSettingToggleBinding.inflate(inflater, parent, false), ::toggleFold, ::showNeeded
            )
            TYPE_SLIDER -> SliderHolder(
                ItemSettingSliderBinding.inflate(inflater, parent, false), previews, ::showNeeded
            )
            TYPE_PREVIEW -> PreviewHolder(ItemSettingPreviewBinding.inflate(inflater, parent, false), previews)
            TYPE_HEADER -> GroupLabelHolder(ItemSettingGroupLabelBinding.inflate(inflater, parent, false))
            TYPE_ACCORDION -> AccordionHolder(
                ItemSettingAccordionBinding.inflate(inflater, parent, false), ::toggleFold
            )
            TYPE_STYLE_TARGET -> StyleTargetHolder(
                ItemSettingStyleTargetBinding.inflate(inflater, parent, false), ::showNeeded, ::toggleFold
            ) { onRowTapped?.invoke(it) }
            TYPE_LABEL_GROUP -> LabelGroupHolder(
                ItemSettingLabelGroupBinding.inflate(inflater, parent, false), previews, ::toggleFold
            ) { onRowTapped?.invoke(it) }
            TYPE_ABOUT_BANNER -> AboutBanner.Holder(
                com.jwlei.nebula.databinding.ItemSettingAboutBannerBinding.inflate(inflater, parent, false)
            )
            TYPE_LOCK_BUTTONS -> LockButtons.Holder(
                com.jwlei.nebula.databinding.ItemSettingLockButtonsBinding.inflate(inflater, parent, false)
            )
            TYPE_SECTION -> SectionHolder(
                ItemSettingSectionBinding.inflate(inflater, parent, false)
            ) { onRowTapped?.invoke(it) }
            !in 0 until OWN_ROWS -> visible.first { (it as? OwnRow)?.viewType == viewType }
                .let { (it as OwnRow).holder(inflater, parent) }
            else -> GroupRowHolder(
                ItemSettingGroupRowBinding.inflate(inflater, parent, false), ::showNeeded, ::toggleFold
            ) { onRowTapped?.invoke(it) }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = visible[position]) {
            is SettingItem.Toggle -> (holder as ToggleHolder).bind(item, prefs, nestOf(item))
            is SettingItem.Slider -> (holder as SliderHolder).bind(item, prefs)
            is SettingItem.Row -> (holder as GroupRowHolder).bind(item, prefs, nestOf(item))
            is SettingItem.SectionLink -> (holder as SectionHolder).bind(item, prefs)
            is SettingItem.Preview -> (holder as PreviewHolder).bind(item)
            is SettingItem.Header -> (holder as GroupLabelHolder).bind(item)
            is SettingItem.Accordion ->
                (holder as AccordionHolder).bind(item, isOpen(item), turnMs, rowsUnder(item))
            is SettingItem.StyleTarget -> (holder as StyleTargetHolder).bind(item, prefs, nestOf(item))
            is SettingItem.LabelGroup ->
                (holder as LabelGroupHolder).bind(item, prefs, isOpen(item), turnMs)
            is AboutBanner -> (holder as AboutBanner.Holder).bind()
            is LockButtons -> (holder as LockButtons.Holder).bind(item, prefs)
            is OwnRow -> item.bind(holder, prefs)
        }
        HoldRow.bind(rowOf(holder), holdOf(visible[position], prefs)) { onRowTapped?.invoke(it) }
        indent(holder.itemView, position)
        closeUp(holder.itemView, position)
        clipToCard(holder.itemView, position)
        holder.itemView.background = null
        flashIfLanding(holder, visible[position])
    }

    // The rows' text starts where their place puts it (SettingsBlocks.starts).
    // A slider's bar runs 8dp past its text, so its row starts that much
    // sooner; the Label group and the rows outside the cards set their own.
    private fun indent(view: View, position: Int) {
        val item = visible[position]
        val start = textStart(position) - if (item is SettingItem.Slider) SLIDER_OVERHANG_DP else 0
        val placed = item is SettingItem.Toggle || item is SettingItem.Row || item is SettingItem.Slider ||
            item is SettingItem.StyleTarget || item is SettingItem.Accordion
        if (!placed) return
        val px = (start * view.resources.displayMetrics.density).toInt()
        view.setPaddingRelative(px, view.paddingTop, view.paddingEnd, view.paddingBottom)
    }

    // A bar, a switch or a choice stands nearer the row under it when its
    // setting goes on there: by as much for each, off its bottom padding, which
    // is otherwise its top one. A block's label keeps its room.
    private fun closeUp(view: View, position: Int) {
        val item = visible[position]
        val closes = item is SettingItem.Slider || item is SettingItem.Toggle ||
            item is SettingItem.Row && !item.look.label
        if (!closes) return
        val nearer = if (placeOf(position + 1).goesOn) view.resources.getDimensionPixelSize(R.dimen.space_sm) else 0
        view.updatePadding(bottom = view.paddingTop - nearer)
    }

    // The row a greyed one needs: on the same page its own card's, where the
    // page has one of that title on each.
    private fun showNeeded(greyed: SettingItem, needed: NeededRow) {
        if (needed.page == NeededRow.OWN && needed.phone == null) {
            onShowRow?.invoke(RowSpot.over(greyed, needed.row, items) { it.shownIn(prefs) })
        } else {
            onShowNeeded?.invoke(needed)
        }
    }

    private fun nestOf(item: SettingItem): Nest? =
        nests[item]?.let { rows ->
            val brings = rowsOpened(rows, { it.shownIn(prefs) }, { it in nests && !isOpen(it) })
            Nest(brings > 0, isOpen(item), turnMs, brings)
        }

    private val turnMs: Long get() = com.jwlei.nebula.ui.Animations.duration(prefs, TURN_MS)

    private fun flashIfLanding(holder: RecyclerView.ViewHolder, item: SettingItem) {
        if (highlight?.let(::rowAt) !== item) return
        highlight = null
        flashHighlight(rowOf(holder))
    }

    // The row itself: the Label group's view holds its open controls too.
    private fun rowOf(holder: RecyclerView.ViewHolder): View =
        (holder as? LabelGroupHolder)?.header ?: holder.itemView

    // A card's first and last rows are clipped to its rounded corners, so a
    // press ripple or the search-landing wash doesn't square them off. The
    // row's corners are the card's less the card's 4dp inset.
    private fun clipToCard(view: View, position: Int) {
        val top = startsCard(position)
        val bottom = endsCard(position)
        if (!top && !bottom) {
            view.clipToOutline = false
            view.outlineProvider = ViewOutlineProvider.BACKGROUND
            return
        }
        val radius = view.resources.displayMetrics.density * ROW_CORNER_DP
        val overhang = radius.toInt() + 1
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(
                    0, if (top) 0 else -overhang, v.width, if (bottom) v.height else v.height + overhang, radius
                )
            }
        }
        view.clipToOutline = true
    }

    // The cue on a row a search result or a greyed row led to: a translucent
    // accent wash that comes and goes a few times (LandingPulse), or with
    // animations off stays as long and then goes. Rows keep
    // no background of their own (the ripple is a foreground), nested rows
    // included: they sit on the card like the rows around them.
    private fun flashHighlight(view: View) {
        val accent = com.jwlei.nebula.ui.theme.CustomAccent.of(view) and 0xFFFFFF
        fun wash(strength: Float) {
            val alpha = (strength * 0x44).toInt()
            view.setBackgroundColor((alpha shl 24) or accent)
        }
        val pulseMs = com.jwlei.nebula.ui.Animations.duration(prefs, LandingPulse.TOTAL_MS)
        if (pulseMs <= 0L) {
            wash(1f)
            view.postDelayed({ view.background = null }, LandingPulse.TOTAL_MS)
            return
        }
        android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = LandingPulse.WAIT_MS
            duration = pulseMs
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { animator -> wash(LandingPulse.strength(animator.animatedFraction)) }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    view.background = null
                }
            })
            start()
        }
    }

    // Nebula: a greyed row's tap leads to the row it needs. A screen reader
    // says that the tap shows it and, for a row that gives no reason of its
    // own, what it waits on, "Needs Border on", in place of a row that reads
    // as working.
    private object WaitingRow {
        fun say(root: View, needed: NeededRow, reasoned: Boolean) {
            val context = root.context
            if (!reasoned) {
                androidx.core.view.ViewCompat.setStateDescription(
                    root, context.getString(R.string.settings_search_needs_on, context.getString(needed.row))
                )
            }
            if (needed.name == 0) return
            androidx.core.view.ViewCompat.replaceAccessibilityAction(
                root,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                context.getString(R.string.a11y_show_setting, context.getString(needed.name)), null
            )
        }

        // Rows are reused: one that waits on nothing says nothing of it.
        fun clear(root: View) = com.jwlei.nebula.ui.SpokenRole.plain(root)
    }

    // A switch's nested rows: whether any shows (something to open), and
    // whether they are open.
    // count: how many a tap brings, for the row's pill (NestPill).
    private class Nest(val opens: Boolean, val expanded: Boolean, val turnMs: Long, val count: Int = 0)

    // The button that opens or closes the rows nested under a row whose own
    // tap does something else, in place of the row's own chevron: the pill a
    // switch row has (NestPill), with how many rows it brings.
    // divider: the hairline before it, which says the fold is a button of
    // its own beside the row's.
    private class FoldEnd(
        private val chevron: View,
        private val fold: View,
        private val divider: View,
        private val pill: com.jwlei.nebula.databinding.ViewSettingNestPillBinding
    ) {
        fun bind(item: SettingItem, nest: Nest?, row: CharSequence, toggle: () -> Unit) {
            val shown = when {
                nest == null -> View.GONE
                nest.opens -> View.VISIBLE
                else -> View.INVISIBLE
            }
            fold.visibility = shown
            divider.visibility = shown
            // The fold's room, seen or not, stands in for the row's own end.
            if (nest != null) chevron.visibility = View.GONE
            if (nest?.opens != true) {
                fold.setOnClickListener(null)
                return
            }
            NestPill.bind(pill, View.VISIBLE, nest.count, nest.expanded)
            ChevronTurn.set(pill.nestChevron, item, nest.expanded, nest.turnMs)
            // Named from its row: on its own it is only "Expand".
            val verb = fold.context.getString(if (nest.expanded) R.string.a11y_collapse else R.string.a11y_expand)
            fold.contentDescription = fold.context.getString(R.string.a11y_named, row, verb)
            fold.setOnClickListener { toggle() }
        }
    }

    private class ToggleHolder(
        private val binding: ItemSettingToggleBinding,
        private val onToggleNest: (SettingItem) -> Unit,
        private val onShowNeeded: (SettingItem, NeededRow) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            // Nebula: an On track that stands out from the page (SwitchTrack).
            com.jwlei.nebula.ui.theme.SwitchTrack.inSettings(binding.settingSwitch)
        }

        fun bind(item: SettingItem.Toggle, prefs: LauncherPrefs, nest: Nest?) {
            bindIcon(item.icon)
            val titleText = item.titleText
            if (titleText != null) binding.settingTitle.text = titleText else binding.settingTitle.setText(item.title)
            val blocked = item.blockedBy(prefs)
            // Why it does nothing first, then the text made for these prefs:
            // a row with both (Expandable dock) has the fixed one for search.
            val subtitleText = item.subtitleText?.invoke(prefs).takeIf { blocked == null }
            val subtitle = blocked ?: item.subtitle
            when {
                subtitleText != null -> binding.settingSubtitle.text = subtitleText
                subtitle != 0 -> binding.settingSubtitle.setText(subtitle)
            }
            binding.settingSubtitle.visibility = if (subtitle != 0 || subtitleText != null) View.VISIBLE else View.GONE
            // Detach the listener before syncing state so rebinding never
            // reports a phantom user toggle.
            binding.settingSwitch.setOnCheckedChangeListener(null)
            binding.settingSwitch.isChecked = item.get(prefs)
            binding.settingSwitch.setOnCheckedChangeListener { _, checked -> item.set(checked) }
            val open = item.onOpen
            val opensNest = nest?.opens == true
            val needed = NeededRow.of(item, prefs)
            binding.root.setOnClickListener {
                when {
                    needed != null -> onShowNeeded(item, needed)
                    open != null -> open()
                    opensNest -> onToggleNest(item)
                    else -> binding.settingSwitch.toggle()
                }
            }
            bindNest(item, nest)
            // A row that opens something leaves the switch its own taps; on
            // the rest the whole row is the switch. Set both ways: rows are
            // reused.
            val ownTaps = (open != null || opensNest) && needed == null
            binding.settingSwitch.isClickable = ownTaps
            binding.settingSwitch.isFocusable = ownTaps
            bindSpoken(ownTaps, needed, blocked != null)
            bindGreyed(blocked != null, needed)
        }

        // A switch with taps of its own is a stop of its own for a screen
        // reader, which would say "switch, off" and not which one. A row
        // that waits on another says what on (bindNest has set its state).
        private fun bindSpoken(ownTaps: Boolean, needed: NeededRow?, blocked: Boolean) {
            binding.settingSwitch.contentDescription = if (ownTaps) binding.settingTitle.text else null
            if (needed != null) WaitingRow.say(binding.root, needed, reasoned = blocked)
        }

        private fun bindIcon(icon: Int) {
            binding.settingIcon.visibility = if (icon != 0) View.VISIBLE else View.GONE
            if (icon != 0) binding.settingIcon.setImageResource(icon)
        }

        // Greyed: the title and switch fade, the reason stays readable. A
        // row waiting on another fades whole. Both take the tap that leads on.
        private fun bindGreyed(blocked: Boolean, needed: NeededRow?) {
            val waiting = needed != null && !blocked
            val alpha = if (blocked || waiting) BLOCKED_ALPHA else 1f
            binding.settingTitle.alpha = alpha
            binding.settingSubtitle.alpha = if (waiting) BLOCKED_ALPHA else 1f
            binding.settingSwitch.alpha = alpha
            binding.settingIcon.alpha = alpha
            binding.settingSwitch.isEnabled = !blocked && !waiting
            binding.root.isEnabled = !blocked || needed != null
        }

        // As the Label group: a chevron before the switch while there is something
        // to open. A switch that can open rows but has none yet (Border off) keeps
        // their room, so turning it on doesn't slide it from under the finger.
        private fun bindNest(item: SettingItem, nest: Nest?) {
            val context = binding.root.context
            val shown = when {
                nest == null -> View.GONE
                nest.opens -> View.VISIBLE
                else -> View.INVISIBLE
            }
            NestPill.bind(binding.settingNest, shown, nest?.count ?: 0, nest?.expanded == true)
            binding.settingNestDivider.visibility = shown
            ChevronTurn.set(binding.settingNest.nestChevron, item, nest?.expanded == true, nest?.turnMs ?: 0L)
            val params = binding.settingSwitch.layoutParams as ViewGroup.MarginLayoutParams
            params.marginStart = context.resources.getDimensionPixelSize(
                if (nest == null) R.dimen.space_md else R.dimen.space_sm
            )
            binding.settingSwitch.layoutParams = params
            val state = if (nest?.opens == true) {
                context.getString(if (nest.expanded) R.string.a11y_expanded else R.string.a11y_collapsed)
            } else {
                null
            }
            androidx.core.view.ViewCompat.setStateDescription(binding.root, state)
            androidx.core.view.ViewCompat.replaceAccessibilityAction(
                binding.root,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                if (nest?.opens == true) {
                    context.getString(if (nest.expanded) R.string.a11y_collapse else R.string.a11y_expand)
                } else {
                    null
                },
                null
            )
        }
    }

    private class SliderHolder(
        private val binding: ItemSettingSliderBinding,
        private val previews: PreviewController,
        private val onShowNeeded: (SettingItem, NeededRow) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        // The bound item's max: Big grid can raise it, and a value set while
        // it was on keeps its room after it goes off, so a step from there
        // moves from the real value rather than from a clamped bar.
        private var max = 0

        // Nebula: and its min, which a value set before it was so keeps too.
        private var min = 0

        // Nebula: the steppers take a touch a little around them too, short
        // of the bar.
        init {
            com.jwlei.nebula.ui.TouchRoom.attach(binding.root, others = { listOf(binding.settingSeek) }) {
                listOf(binding.stepDown, binding.stepUp)
            }
        }

        fun bind(item: SettingItem.Slider, prefs: LauncherPrefs) {
            binding.settingTitle.setText(item.title)
            val current = item.get(prefs)
            max = maxOf(item.maxFor(prefs), current)
            min = minOf(item.minFor(prefs), current)
            binding.settingSeek.max = max - min
            // Nebula: not by isPressed, which the whole row is, its bar with it,
            // while it is held to be reset: the bar stayed where it was.
            if (!binding.settingBarHeader.held) {
                binding.settingSeek.progress = current - min
            }
            binding.settingValue.text = item.display(current)
            binding.settingBarHeader.others = BarHeader.texts(item, prefs)
            // Nebula: a bar that can't do anything now says why under it, in
            // place of its note, as a switch or a row does under its title.
            val blocked = item.blockedBy(prefs)
            val note = blocked?.let { binding.root.context.getString(it) } ?: item.note?.invoke(prefs)
            binding.settingNote.say(note, if (blocked == null) BarNote.texts(item, prefs) else emptyList())
            // A note with a link in it (blur's Take the picture now) takes taps.
            val linked = note is android.text.Spanned &&
                note.getSpans(0, note.length, android.text.style.ClickableSpan::class.java).isNotEmpty()
            binding.settingNote.movementMethod =
                if (linked) android.text.method.LinkMovementMethod.getInstance() else null
            val needed = NeededRow.of(item, prefs)
            bindGreyed(item, needed, blocked != null)
            // Named, and its value read as the row shows it (not a percent).
            val title = binding.root.context.getString(item.fullName)
            binding.settingTitle.contentDescription = title
            binding.settingSeek.contentDescription = title
            androidx.core.view.ViewCompat.setStateDescription(binding.settingSeek, item.display(current))
            StepperSpeech.state(binding.stepDown, binding.stepUp, item.display(current))
            binding.stepDown.contentDescription = binding.root.context.getString(R.string.a11y_decrease, title)
            binding.stepUp.contentDescription = binding.root.context.getString(R.string.a11y_increase, title)
            binding.settingSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    val value = min + progress
                    binding.settingValue.text = item.display(value)
                    androidx.core.view.ViewCompat.setStateDescription(seekBar, item.display(value))
                    // A stepper's tap lands here too: its new value is spoken from the stepper.
                    StepperSpeech.state(binding.stepDown, binding.stepUp, item.display(value))
                    item.noteAt?.let { binding.settingNote.say(it(previews.latestPrefs, value)) }
                    if (!fromUser) return
                    previews.onTick(item, value)
                    // No finger on it: an assistive change, with no release to write it.
                    if (!previews.isTracking) {
                        showPreview()
                        SliderCommit.later(seekBar) { item.set(value) }
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) {
                    previews.isTracking = true
                    binding.settingBarHeader.held = true
                    showPreview()
                    previews.measuring(item, min + seekBar.progress)
                }

                // Committing on release keeps a drag from writing a value (and
                // rebuilding the workspace) on every tick.
                override fun onStopTrackingTouch(seekBar: SeekBar) {
                    previews.isTracking = false
                    binding.settingBarHeader.held = false
                    previews.measured()
                    item.set(min + seekBar.progress)
                }
            })
            if (needed != null) {
                Steppers.tap(binding.stepDown) { onShowNeeded(item, needed) }
                Steppers.tap(binding.stepUp) { onShowNeeded(item, needed) }
            } else {
                val commit = { item.set(min + binding.settingSeek.progress) }
                // A tap moves the value by one, as the bar does.
                Steppers.hold(binding.stepDown, { step(item, -1) }, commit)
                Steppers.hold(binding.stepUp, { step(item, 1) }, commit)
            }
        }

        // Waiting on another row: all of it fades, the bar ignores touches
        // (a disabled SeekBar passes them on) and any tap leads to that row.
        // Blocked (blockedWhen): the same, but its reason, in the note, stays
        // readable, and it takes no touch where no setting would help.
        private fun bindGreyed(item: SettingItem, needed: NeededRow?, blocked: Boolean) {
            val greyed = needed != null || blocked
            val alpha = if (greyed) BLOCKED_ALPHA else 1f
            for (view in listOf(binding.settingTitle, binding.settingValue, binding.settingSeek)) {
                view.alpha = alpha
            }
            binding.settingNote.alpha = if (needed != null && !blocked) BLOCKED_ALPHA else 1f
            binding.stepDown.alpha = alpha
            binding.stepUp.alpha = alpha
            binding.settingSeek.isEnabled = !greyed
            // A greyed row's steppers still take the tap that leads on.
            binding.stepDown.isEnabled = !blocked || needed != null
            binding.stepUp.isEnabled = !blocked || needed != null
            if (needed != null) {
                binding.root.setOnClickListener { onShowNeeded(item, needed) }
                WaitingRow.say(binding.root, needed, reasoned = blocked)
            } else {
                binding.root.setOnClickListener(null)
                binding.root.isClickable = false
                WaitingRow.clear(binding.root)
            }
        }

        // The bar, the label and the preview move on every step; the value is
        // written when the press ends, so a hold saves once. Says whether it
        // moved, which stops a hold at the end of the range.
        private fun step(item: SettingItem.Slider, delta: Int): Boolean {
            val current = min + binding.settingSeek.progress
            val target = (current + delta).coerceIn(min, max)
            if (target == current) return false
            binding.settingSeek.progress = target - min
            binding.settingValue.text = item.display(target)
            showPreview()
            previews.onTick(item, target)
            return true
        }

        private fun showPreview() = previews.onHeld?.invoke(binding.settingBarHeader, binding.settingSeek)
    }

    // A Row in a card: its icon, the title, and its value on the right
    // (with the swatch dot before it) - or, too long for there, under the
    // title.
    private class GroupRowHolder(
        private val binding: ItemSettingGroupRowBinding,
        private val onShowNeeded: (SettingItem, NeededRow) -> Unit,
        private val onToggleNest: (SettingItem) -> Unit,
        private val onTap: (View) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        // The layout's accent tint, which a warning's amber replaces.
        private val accentTint = binding.groupRowIcon.imageTintList

        fun bind(item: SettingItem.Row, prefs: LauncherPrefs, nest: Nest?) {
            bindTitle(item)
            val density = binding.root.resources.displayMetrics.density
            bindIcon(item.look)
            bindEnd(item.look)
            val twoLines = bindValue(item, prefs)
            // Two lines get the taller row's padding: 64dp, as on the root list.
            val vertical = ((if (twoLines) TWO_LINE_PADDING_DP else ONE_LINE_PADDING_DP) * density).toInt()
            binding.root.setPaddingRelative(binding.root.paddingStart, vertical, binding.root.paddingEnd, vertical)
            val blocked = item.blockedBy(prefs)
            if (blocked != null) {
                // Greyed: the reason stands in for the value, under the title.
                binding.settingSubtitle.setText(blocked)
                binding.settingSubtitle.setTextColor(binding.root.context.getColor(R.color.settingsTextSecondary))
                binding.settingSubtitle.visibility = View.VISIBLE
                binding.groupRowValue.visibility = View.GONE
                binding.groupRowSwatch.visibility = View.GONE
                binding.root.setPaddingRelative(
                    binding.root.paddingStart, (TWO_LINE_PADDING_DP * density).toInt(),
                    binding.root.paddingEnd, (TWO_LINE_PADDING_DP * density).toInt()
                )
            }
            val needed = NeededRow.of(item, prefs)
            val waits = needed != null && blocked == null
            val alpha = if (blocked != null || waits) BLOCKED_ALPHA else 1f
            binding.settingTitle.alpha = alpha
            binding.groupRowIcon.alpha = alpha
            binding.groupRowChevron.alpha = alpha
            // Waiting on another row, with no reason to read: the value fades too.
            val valueAlpha = if (waits) BLOCKED_ALPHA else 1f
            binding.settingSubtitle.alpha = valueAlpha
            binding.groupRowValue.alpha = valueAlpha
            binding.groupRowSwatch.alpha = valueAlpha
            binding.root.isEnabled = blocked == null || needed != null
            if (needed != null) {
                binding.root.setOnClickListener { onShowNeeded(item, needed) }
            } else if (item.look.folds) {
                binding.root.setOnClickListener { if (nest?.opens == true) onToggleNest(item) }
            } else if (item.look.tappable) {
                binding.root.setOnClickListener {
                    onTap(it)
                    item.onClick()
                }
            } else {
                binding.root.setOnClickListener(null)
                binding.root.isClickable = false
            }
            FoldEnd(binding.groupRowChevron, binding.groupRowFold, binding.groupRowFoldDivider, binding.groupRowNest)
                .bind(item, nest, binding.settingTitle.text) { onToggleNest(item) }
            bindSpoken(item, nest, needed, blocked != null)
        }

        // What the row's tap does, where only its look says so: it waits on
        // another row, or it is a fold's head, open or closed. A head's
        // chevron is the same tap again, and no stop of its own.
        private fun bindSpoken(item: SettingItem.Row, nest: Nest?, needed: NeededRow?, blocked: Boolean) {
            val folds = needed == null && item.look.folds && nest?.opens == true
            binding.groupRowFold.importantForAccessibility =
                if (folds) View.IMPORTANT_FOR_ACCESSIBILITY_NO else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            when {
                needed != null -> {
                    com.jwlei.nebula.ui.SpokenRole.plain(binding.root)
                    WaitingRow.say(binding.root, needed, reasoned = blocked)
                }
                folds -> com.jwlei.nebula.ui.SpokenRole.folds(binding.root, nest?.expanded == true)
                else -> com.jwlei.nebula.ui.SpokenRole.plain(binding.root)
            }
            // A block's label inside a fold is a heading over its rows.
            androidx.core.view.ViewCompat.setAccessibilityHeading(binding.settingTitle, item.look.label)
        }

        private fun bindTitle(item: SettingItem.Row) {
            if (item.titleText != null) {
                binding.settingTitle.text = item.titleText
            } else {
                binding.settingTitle.setText(item.title)
            }
            // A block's label inside a fold reads as a label, not a setting.
            val color = if (item.look.label) R.color.settingsTextSecondary else R.color.settingsText
            binding.settingTitle.setTextColor(binding.root.context.getColor(color))
        }

        private fun bindEnd(look: SettingItem.RowLook) {
            val shows = look.end != 0 && look.tappable
            if (shows) binding.groupRowChevron.setImageResource(look.end)
            binding.groupRowChevron.visibility = if (shows) View.VISIBLE else View.INVISIBLE
        }

        // In the accent, or a warning's amber.
        private fun bindIcon(look: SettingItem.RowLook) {
            binding.groupRowIcon.visibility = if (look.icon != 0) View.VISIBLE else View.GONE
            if (look.icon == 0) return
            binding.groupRowIcon.setImageResource(look.icon)
            val context = binding.root.context
            binding.groupRowIcon.imageTintList =
                if (look.warn) ColorStateList.valueOf(context.getColor(R.color.settingsWarn)) else accentTint
        }

        // The value on the right, with its swatch, or under the title when
        // it is too long for there. True when it went under the title. Nebula:
        // TitleValueRow takes it there too, where the title needs the room.
        private fun bindValue(item: SettingItem.Row, prefs: LauncherPrefs): Boolean {
            val value = item.subtitle(prefs)
            val swatch = item.look.swatch?.invoke(prefs)
            // Nebula: one with a swatch stays with it, on whichever line.
            val trailing = value != null && (swatch != null || fitsBeside(value))
            binding.groupRowValue.text = if (trailing) value else null
            binding.groupRowValue.visibility = if (trailing) View.VISIBLE else View.GONE
            val below = value != null && !trailing
            binding.settingSubtitle.text = if (below) value else null
            binding.settingSubtitle.visibility = if (below) View.VISIBLE else View.GONE
            val context = binding.root.context
            binding.settingSubtitle.setTextColor(
                context.getColor(
                    if (item.look.positive?.invoke(prefs) == true) R.color.settingsOk else R.color.settingsTextSecondary
                )
            )
            binding.groupRowSwatch.visibility = if (swatch != null && trailing) View.VISIBLE else View.GONE
            if (swatch != null) binding.groupRowSwatch.backgroundTintList = ColorStateList.valueOf(swatch)
            return below
        }

        // Measured too: as many letters take more room in some languages,
        // and at a larger font size, and would be cut off.
        private fun fitsBeside(value: CharSequence): Boolean {
            val view = binding.groupRowValue
            return value.length <= TRAILING_VALUE_MAX && '\n' !in value &&
                view.paint.measureText(value, 0, value.length) <= view.maxWidth
        }
    }

    private class GroupLabelHolder(private val binding: ItemSettingGroupLabelBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SettingItem.Header) {
            binding.settingHeader.setText(item.title)
        }
    }

    private class SectionHolder(
        private val binding: ItemSettingSectionBinding,
        private val onTap: (View) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SettingItem.SectionLink, prefs: LauncherPrefs) {
            binding.sectionTitle.setText(item.title)
            if (item.icon != 0) {
                binding.sectionIcon.setImageResource(item.icon)
            } else {
                binding.sectionIcon.setImageDrawable(null)
            }
            binding.sectionEnd.setImageResource(item.end)
            val subtitle = item.subtitle(prefs)
            binding.sectionSubtitle.text = subtitle
            binding.sectionSubtitle.visibility = if (subtitle.isNullOrEmpty()) View.GONE else View.VISIBLE
            binding.root.setOnClickListener {
                onTap(it)
                item.onClick()
            }
        }
    }

    private class PreviewHolder(
        private val binding: ItemSettingPreviewBinding,
        private val previews: PreviewController
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SettingItem.Preview) {
            // Mirrors the isPressed seekbar guard: a prefs emission mid-drag
            // must not rebuild the preview out from under the tick stream.
            if (previews.isTracking) return
            binding.root.onSample = item.onSample
            previews.attach(binding.root, item.kind)
        }
    }

    private class StyleTargetHolder(
        private val binding: ItemSettingStyleTargetBinding,
        private val onShowNeeded: (SettingItem, NeededRow) -> Unit,
        private val onToggleNest: (SettingItem) -> Unit,
        private val onTap: (View) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SettingItem.StyleTarget, prefs: LauncherPrefs, nest: Nest?) {
            binding.styleTargetChevron.visibility = View.VISIBLE
            binding.settingTitle.setText(item.title)
            FoldEnd(
                binding.styleTargetChevron, binding.styleTargetFold, binding.styleTargetFoldDivider,
                binding.styleTargetNest
            )
                .bind(item, nest, binding.settingTitle.text) { onToggleNest(item) }
            val subtitle = item.subtitle?.invoke(prefs)
            binding.settingSubtitle.text = subtitle
            binding.settingSubtitle.visibility = if (subtitle == null) View.GONE else View.VISIBLE
            binding.styleIcon.visibility = if (item.strip) View.VISIBLE else View.GONE
            val needed = NeededRow.of(item, prefs)
            val alpha = if (needed != null) BLOCKED_ALPHA else 1f
            binding.settingTitle.alpha = alpha
            binding.styleIcon.alpha = alpha
            binding.styleTargetChevron.alpha = alpha
            binding.root.setOnClickListener {
                if (needed != null) {
                    onShowNeeded(item, needed)
                } else {
                    onTap(it)
                    item.onClick()
                }
            }
        }
    }

    private class LabelGroupHolder(
        private val binding: ItemSettingLabelGroupBinding,
        private val previews: PreviewController,
        private val onToggle: (SettingItem) -> Unit,
        private val onTap: (View) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            // Nebula: an On track that stands out from the page (SwitchTrack).
            com.jwlei.nebula.ui.theme.SwitchTrack.inSettings(binding.labelSwitch)
            // Nebula: the size steppers' room to touch, as a slider row's.
            com.jwlei.nebula.ui.TouchRoom.attach(binding.root, others = { listOf(binding.labelSizeSeek) }) {
                listOf(binding.labelSizeDown, binding.labelSizeUp)
            }
        }

        val header: View get() = binding.labelHeader

        fun bind(item: SettingItem.LabelGroup, prefs: LauncherPrefs, expanded: Boolean, turnMs: Long) {
            binding.labelTitle.setText(item.title)
            val summary = binding.root.context.getString(
                R.string.label_group_summary, item.sizeDisplay(item.size(prefs)), item.fontInSummary(prefs)
            )
            binding.labelSummary.text = listOfNotNull(summary, item.note(prefs)).joinToString("\n")
            // With labels off there is nothing to set: no summary, no band,
            // and the row's tap is the switch's.
            val shown = item.shown(prefs)
            binding.labelSummary.visibility = if (shown) View.VISIBLE else View.GONE
            // Nebula: the pill every fold has, counting the card's own
            // controls (size, font, one line).
            NestPill.bind(binding.labelNest, if (shown) View.VISIBLE else View.INVISIBLE, LABEL_CONTROLS, expanded)
            binding.labelNestDivider.visibility = when {
                !item.hasSwitch -> View.GONE
                shown -> View.VISIBLE
                else -> View.INVISIBLE
            }
            binding.labelSwitch.visibility = if (item.hasSwitch) View.VISIBLE else View.GONE
            ChevronTurn.set(binding.labelNest.nestChevron, item, expanded, turnMs)
            binding.labelBody.visibility = if (expanded && shown) View.VISIBLE else View.GONE
            binding.labelHeader.setOnClickListener {
                if (shown) onToggle(item) else binding.labelSwitch.toggle()
            }
            speakFold(shown, expanded)
            bindCheck(binding.labelSwitch, shown, item.setShown)

            // Same contract as a Slider row: ticks preview, release commits,
            // and a rebind never yanks the thumb out from under a finger.
            val seek = binding.labelSizeSeek
            seek.max = item.sizeMax - item.sizeMin
            val size = item.size(prefs)
            if (!seek.isPressed) seek.progress = size - item.sizeMin
            binding.labelSizeValue.text = item.sizeDisplay(size)
            binding.labelSizeHeader.others = listOf(item.sizeMin, item.sizeMax).map(item.sizeDisplay)
            StepperSpeech.name(binding.labelSizeDown, binding.labelSizeUp, R.string.label_size)
            speakSize(item.sizeDisplay(size))
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    val value = item.sizeMin + progress
                    binding.labelSizeValue.text = item.sizeDisplay(value)
                    speakSize(item.sizeDisplay(value))
                    if (!fromUser) return
                    previews.onTick(item.previewSize, value)
                    if (!previews.isTracking) {
                        showPreview()
                        SliderCommit.later(seekBar) { item.setSize(value) }
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) {
                    previews.isTracking = true
                    binding.labelSizeHeader.held = true
                    showPreview()
                }

                override fun onStopTrackingTouch(seekBar: SeekBar) {
                    previews.isTracking = false
                    binding.labelSizeHeader.held = false
                    item.setSize(item.sizeMin + seekBar.progress)
                }
            })

            val commitSize = { item.setSize(item.sizeMin + binding.labelSizeSeek.progress) }
            Steppers.hold(binding.labelSizeDown, { stepSize(item, -1) }, commitSize)
            Steppers.hold(binding.labelSizeUp, { stepSize(item, 1) }, commitSize)

            binding.labelFontValue.text = item.font(prefs)
            // The box's name stands in for the texts in it: the font goes into it.
            binding.labelFontBox.contentDescription = binding.root.context.getString(
                R.string.a11y_named, binding.root.context.getString(R.string.label_font), item.font(prefs)
            )
            // The font menu drops out of the box itself.
            binding.labelFontBox.setOnClickListener {
                onTap(it)
                item.pickFont()
            }

            bindCheck(binding.labelSingleLineCheck, item.singleLine(prefs), item.setSingleLine)
            binding.labelSingleLineCell.setOnClickListener { binding.labelSingleLineCheck.toggle() }
        }

        // Nebula: open or closed, said as well as drawn by the pill; with
        // labels off nothing opens, and the tap is named as the switch's.
        private fun speakFold(shown: Boolean, expanded: Boolean) {
            val header = binding.labelHeader
            if (shown) return com.jwlei.nebula.ui.SpokenRole.folds(header, expanded)
            com.jwlei.nebula.ui.SpokenRole.plain(header)
            androidx.core.view.ViewCompat.replaceAccessibilityAction(
                header,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                header.context.getString(R.string.show_labels), null
            )
        }

        // The size read out as the row shows it, on the bar and on its
        // steppers, rather than as a percent of the bar.
        private fun speakSize(shown: String) {
            androidx.core.view.ViewCompat.setStateDescription(binding.labelSizeSeek, shown)
            StepperSpeech.state(binding.labelSizeDown, binding.labelSizeUp, shown)
        }

        // As a Slider row's steppers: the bar and value move on every step,
        // and the size commits once the press ends.
        private fun stepSize(item: SettingItem.LabelGroup, delta: Int): Boolean {
            val current = item.sizeMin + binding.labelSizeSeek.progress
            val target = (current + delta).coerceIn(item.sizeMin, item.sizeMax)
            if (target == current) return false
            binding.labelSizeSeek.progress = target - item.sizeMin
            binding.labelSizeValue.text = item.sizeDisplay(target)
            showPreview()
            previews.onTick(item.previewSize, target)
            return true
        }

        private fun showPreview() = previews.onHeld?.invoke(binding.labelSizeHeader, binding.labelSizeSeek)

        // Detached while syncing, so a rebind never reports a phantom toggle.
        private fun bindCheck(button: CompoundButton, checked: Boolean, set: (Boolean) -> Unit) {
            button.setOnCheckedChangeListener(null)
            button.isChecked = checked
            button.setOnCheckedChangeListener { _, isChecked -> set(isChecked) }
        }
    }

    private class AccordionHolder(
        private val binding: ItemSettingAccordionBinding,
        private val onToggle: (SettingItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        // count: how many rows its tap brings, for the pill (NestPill).
        fun bind(item: SettingItem.Accordion, expanded: Boolean, turnMs: Long, count: Int) {
            binding.settingTitle.setText(item.title)
            NestPill.bind(binding.accordionNest, View.VISIBLE, count, expanded)
            ChevronTurn.set(binding.accordionNest.nestChevron, item, expanded, turnMs)
            binding.root.setOnClickListener { onToggle(item) }
            // Open or closed, said as well as drawn by the chevron.
            val context = binding.root.context
            androidx.core.view.ViewCompat.setStateDescription(
                binding.root, context.getString(if (expanded) R.string.a11y_expanded else R.string.a11y_collapsed)
            )
            androidx.core.view.ViewCompat.replaceAccessibilityAction(
                binding.root,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                context.getString(if (expanded) R.string.a11y_collapse else R.string.a11y_expand), null
            )
        }
    }

    private companion object {
        const val TYPE_TOGGLE = 0
        const val TYPE_SLIDER = 1
        const val TYPE_ROW = 2
        const val TYPE_PREVIEW = 3
        const val TYPE_HEADER = 4
        const val TYPE_ACCORDION = 5
        const val TYPE_STYLE_TARGET = 6
        const val TYPE_SECTION = 8
        const val TYPE_LABEL_GROUP = 9
        const val TYPE_ABOUT_BANNER = 10
        const val TYPE_LOCK_BUTTONS = 11

        // An OwnRow's types start here.
        const val OWN_ROWS = OwnRow.WHATS_NEW

        const val ROW_CORNER_DP = 16f
        const val SLIDER_OVERHANG_DP = 8
        // A fold's chevron turns for as long as its rows take to open or
        // close, rather than Motion.SHORT_MS: it keeps step with them.
        const val TURN_MS = com.jwlei.nebula.ui.LIST_FOLD_MS
        const val REBIND = "rebind"
        const val TAG = "SettingsAdapter"
        // Values longer than this, or too wide for their view, go under the
        // title, not on the right.
        const val TRAILING_VALUE_MAX = 24
        // A card row's vertical padding: 56dp on one line, 64dp on two.
        const val ONE_LINE_PADDING_DP = 8
        const val TWO_LINE_PADDING_DP = 12
        // A greyed row's title and control: Material's disabled emphasis.
        const val BLOCKED_ALPHA = 0.38f

        // Nebula: what the Label card's body holds, for its pill: the size
        // bar, the font, Shadow and Single line.
        const val LABEL_CONTROLS = 3
    }
}
