package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerTransition
import com.jwlei.nebula.ui.LaunchAnimation
import com.jwlei.nebula.ui.ScrollEffect

// What a Preview row renders; each kind maps to one build/tick path in
// SettingsPreviewView. HOME and SEARCH_BAR are drawn over the wallpaper.
enum class PreviewKind {
    ICON_ROW, HOME, WIDGETS, DOCK, FOLDER, DRAWER, SEARCH, SEARCH_BAR, INDEX, LIST, THEME, SETTINGS,

    // Nebula: the feed's miniature (FeedPreview).
    FEED,

    // Nebula: the Icons and labels page's icons, with no menu beside them (IconSamples).
    ICONS,

    // Nebula: the foot of edit mode, with its bar of buttons (EditModePreview).
    EDIT
}

// One user-facing setting row. The catalogue declares these; the adapter
// renders them. Values are always read through the latest LauncherPrefs
// snapshot so rows never hold state of their own.
sealed class SettingItem {
    @get:StringRes
    abstract val title: Int
    abstract val visibleIf: (LauncherPrefs) -> Boolean

    // Nebula (K1): the settings inside the dialog a row opens, or in the
    // row itself, which have no row of their own: the settings search finds
    // each by its own name, leading to the row.
    var searchTitles: List<Int> = emptyList()
        internal set

    fun findsInside(@StringRes vararg titles: Int): SettingItem = apply { searchTitles = titles.toList() }

    // Why the row can't do anything now, or null while it can: a row whose
    // effect waits on a setting elsewhere stays listed, greyed, with a line
    // saying what to turn on, rather than vanishing (blockedWhen). Nebula: a
    // tap leads to that setting: a new reason gets its place in NeededRow.
    var blockedBy: (LauncherPrefs) -> Int? = { null }
        private set

    fun blockedWhen(reason: (LauncherPrefs) -> Int?): SettingItem = apply { blockedBy = reason }

    // The row on the same page this one waits on, or null while it works:
    // it stays greyed with no reason line, and a tap scrolls to that row and
    // flashes it (a search bar's rows while its Placement is None, #323).
    var waitingOn: (LauncherPrefs) -> Int? = { null }
        private set

    // Called again, the row waits on that one too; the row named last is
    // the one a tap leads to while both hold (the dock's switch before its
    // colours).
    fun waitsOn(@StringRes row: Int, waiting: (LauncherPrefs) -> Boolean): SettingItem = apply {
        val before = waitingOn
        waitingOn = { prefs -> row.takeIf { waiting(prefs) } ?: before(prefs) }
        waitsFor = waitsFor + row
    }

    // Nebula: every row it can wait on, whether it does now or not: the
    // settings search lists such a row before this one (SearchHeads).
    var waitsFor: List<Int> = emptyList()
        private set

    // The setting that hides the row while it is set one way, or null while
    // the row shows: the page leaves the row out, and the settings search
    // still lists it, says what brings it back and leads there (#133).
    // visibleIf stays for what no setting can change (Android version,
    // work apps), which the search leaves out.
    var hiddenBy: (LauncherPrefs) -> HiddenBy? = { null }
        private set

    // Called again, the reasons add up: the first that holds hides it.
    fun hiddenWhen(reason: (LauncherPrefs) -> HiddenBy?): SettingItem = apply {
        val before = hiddenBy
        hiddenBy = { prefs -> before(prefs) ?: reason(prefs) }
    }

    fun shownIn(prefs: LauncherPrefs): Boolean = ownPlace == null && offeredIn(prefs)

    // Nebula: opens the place the setting has instead of a row on its page
    // (Relock automatically, in the menu of a lock's button). The page leaves
    // the row out; search and Changed settings list it and lead there.
    var ownPlace: (() -> Unit)? = null
        internal set

    // Nebula: whether the row starts a card of its own without a label over
    // it: an Accordion, a kind's row on the Theme page, or one that says so.
    val headsCard: Boolean get() = leadsCard || this is Accordion || (this is StyleTarget && group != null)

    private var leadsCard = false

    fun leadingCard(): SettingItem = apply { leadsCard = true }

    // Nebula: where on the screen what the row sets is now, among the rows next
    // to it that say so too: the page lists them in that order (ScreenOrder).
    var standsAt: ((LauncherPrefs) -> Int)? = null
        internal set

    // How deep the row sits under the switch it depends on, 0 for none: a
    // Toggle followed by deeper rows opens and closes them like the Label
    // group, and they sit on its band (#227).
    var nestLevel: Int = 0
        private set

    // Nebula: the row over it, for one whose title says too little without that
    // (Darken, under Behind folders): where the row is listed away from
    // its page, in search and Changed settings, its line names it. 0 for none.
    @get:StringRes
    var partOf: Int = 0
        private set

    // Nebula: the row's name with what a label over it adds (Darken, under App
    // drawer): for a screen reader, search and Changed settings, where that
    // label isn't read with it. The title for a row that says enough.
    @get:StringRes
    var fullName: Int = 0
        get() = if (field == 0) title else field

    fun nested(level: Int = 1, @StringRes partOf: Int = this.partOf): SettingItem = apply {
        nestLevel = level
        this.partOf = partOf
    }

    // Nebula: whether the row goes on from the one over it, the two being one
    // setting, or of one place (Blur under Darken, and both under the label
    // that names the place): no line comes between them
    // (SettingsBlocks.divided). For a row that never shows without that one.
    var goesOn: Boolean = false

    // A row's hiding setting: its title, which way it needs to go, and its
    // page when that is not the row's own (0).
    class HiddenBy(@StringRes val setting: Int, val needs: Needs, @StringRes val page: Int = 0) {
        enum class Needs { ON, OFF, OTHER }

        // Nebula: the page to open for it, from a row on the page named own.
        @StringRes
        fun pageFrom(@StringRes own: Int): Int = when (page) {
            0 -> own
            MAIN_LIST -> PageTrail.ROOT
            else -> page
        }

        companion object {
            // Nebula: a setting on the main list itself (Launcher style).
            const val MAIN_LIST = -1
        }
    }

    // More words the settings search finds the row by, space-separated in
    // one string each ("landscape" finds Screen orientation); none for none.
    // Each call adds one (K2: a renamed row keeps its old name besides).
    var keywords: List<Int> = emptyList()
        private set

    fun searchableBy(@StringRes words: Int): SettingItem = apply { keywords = keywords + words }

    // The fixed sentence under a Row's title, for the settings search to
    // match after titles (#218); 0 for none. A Toggle's subtitle counts
    // without this. Never a value that changes with the settings.
    @StringRes
    var description: Int = 0
        private set

    fun describedBy(@StringRes text: Int): SettingItem = apply { description = text }

    // Nebula: whether its description is all there is to it (HowToRow): said
    // under it in the settings search's results too, however it was found.
    var tells: Boolean = false

    // Nebula: whether it only leads to a setting on another page (SeeAlso).
    var elsewhere: Boolean = false

    // Nebula: how the row goes back to a value (RowReset): a page resets all of
    // its rows. Toggles and sliders have it from their get and set; a choice or
    // colour row is given it where it is built; null with nothing to reset.
    var reset: RowReset? = null
        internal set

    fun resettable(reset: RowReset): SettingItem = apply { this.reset = reset }

    // Nebula: for a row that a choice over it moves as well (Darken, by Behind
    // folders): the defaults with that choice made on them as it is now. At
    // that value the row only follows the choice, which is the one thing that
    // was changed (SettingsSearchIndex.changed). Null for a row only its own
    // tap sets.
    var movedBy: ((now: LauncherPrefs, fresh: LauncherPrefs) -> LauncherPrefs)? = null

    // Nebula: what a hold on the row does (a row of Changed settings offers its
    // reset), and what a screen reader calls that; null for none.
    var hold: Hold? = null

    // Nebula: for a row of the search's results or of Changed settings, the
    // page's own row, which is the one with the reset; null on a page.
    var standsFor: SettingItem? = null

    class Hold(@StringRes val label: Int, val action: () -> Unit)

    // What the settings search reads as the row's description.
    @get:StringRes
    val searchDescription: Int
        get() = (this as? Toggle)?.subtitle?.takeIf { it != 0 } ?: description

    class Toggle(
        @StringRes override val title: Int,
        val get: (LauncherPrefs) -> Boolean,
        val set: (Boolean) -> Unit,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true },
        // Most toggles carry an explanation under the title; 0 = none.
        @StringRes val subtitle: Int = 0,
        // A row that names something of the user's (a feed card): its own
        // title and subtitle text (title 0 keeps it out of search), and a
        // tap on the row that opens it while the switch alone toggles.
        val titleText: CharSequence? = null,
        val subtitleText: ((LauncherPrefs) -> CharSequence?)? = null,
        val onOpen: (() -> Unit)? = null
    ) : SettingItem() {
        // Nebula: an icon before the title, 0 for none.
        @DrawableRes
        var icon: Int = 0
            private set

        fun withIcon(@DrawableRes icon: Int): Toggle = apply { this.icon = icon }

        init {
            resettable(RowReset({ a, b -> get(a) != get(b) }) { set(get(it)) })
        }
    }

    class Slider(
        @StringRes override val title: Int,
        val min: Int,
        val max: Int,
        val get: (LauncherPrefs) -> Int,
        val set: (Int) -> Unit,
        val display: (Int) -> String,
        // Maps an uncommitted drag value onto a prefs snapshot so the section's
        // Preview row can render it without a DataStore round-trip.
        val preview: ((LauncherPrefs, Int) -> LauncherPrefs)? = null,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true },
        // The max while Labs' Big grid size options is on; null = max.
        val bigGridMax: Int? = null,
        // A note under the bar; null = none.
        val note: ((LauncherPrefs) -> CharSequence?)? = null,
        // Nebula: the stretch of the screen it sets, lit in the preview while it moves; null = none.
        val measure: Measure? = null
    ) : SettingItem() {
        // Nebula: each step of a drag, for a value kept outside the prefs
        // that the preview reads where it is kept (a widget's look).
        var tick: ((Int) -> Unit)? = null

        // Nebula: the note for a value not written yet, for one that says
        // what the value does: it follows the bar as it is dragged. The
        // prefs are the committed ones. null: the note stays as bound. The
        // row keeps room for what it says at either end (BarNote).
        var noteAt: ((LauncherPrefs, Int) -> CharSequence?)? = null

        // Nebula: what a row that can follow another value says when it does,
        // longer than its numbers (BarHeader.texts).
        var following: (() -> CharSequence)? = null

        // Nebula: the max where it goes with another setting; null = max.
        var maxBy: ((LauncherPrefs) -> Int)? = null

        init {
            resettable(RowReset({ a, b -> get(a) != get(b) }) { set(get(it)) })
        }

        // Nebula: the min the same way; null = min.
        var minBy: ((LauncherPrefs) -> Int)? = null

        fun minFor(prefs: LauncherPrefs): Int = minBy?.invoke(prefs) ?: min

        fun maxFor(prefs: LauncherPrefs): Int =
            maxBy?.invoke(prefs) ?: bigGridMax?.takeIf { prefs.labs.labsBigGrid } ?: max
    }

    // Choice pickers, action buttons, and in-section links all render as a
    // tappable row with an optional current-value subtitle. A row for a
    // user-authored thing (a custom card) carries its name in titleText with
    // title = 0, which keeps it out of the settings search index.
    class Row(
        @StringRes override val title: Int,
        val subtitle: (LauncherPrefs) -> CharSequence? = { null },
        val onClick: () -> Unit,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true },
        val titleText: CharSequence? = null,
        val look: RowLook = RowLook()
    ) : SettingItem() {
        // Nebula: the rows nested under it are on a page of its own, not under
        // it here: opens that at the row of a title (SettingsFold.onPage).
        var openAt: ((Int) -> Unit)? = null
            internal set

        fun withLook(look: RowLook): Row =
            Row(title, subtitle, onClick, visibleIf, titleText, look).also { row ->
                row.searchTitles = searchTitles
                row.hold = hold
                row.openAt = openAt
                reset?.let { row.resettable(it) }
            }
    }

    // How a Row dresses in its card: the icon in its leading tile, 0 for
    // none; a colour shown as a dot before its value; no chevron for an
    // action that runs on the tap; a warning (a card that needs access),
    // which tints the tile; and a status that reads as good news (a granted
    // permission), which colours the value under the title when it holds.
    class RowLook(
        @DrawableRes val icon: Int = 0,
        val swatch: ((LauncherPrefs) -> Int?)? = null,
        // The glyph at the row's end, saying what a tap does: the chevron
        // (opens something), another (Copy), or 0 for none.
        @DrawableRes val end: Int = com.jwlei.nebula.R.drawable.ic_settings_chevron,
        val warn: Boolean = false,
        val positive: ((LauncherPrefs) -> Boolean)? = null,
        val role: RowRole = RowRole.PLAIN
    ) {
        val tappable: Boolean get() = role == RowRole.PLAIN || role == RowRole.FOLD
        val folds: Boolean get() = role == RowRole.FOLD
        val label: Boolean get() = role == RowRole.LABEL
    }

    // What a tap on a row does. NOTICE only explains and takes no taps.
    // Nebula (I1), a fold's rows (SettingsFold): FOLD, its head, opens and
    // closes its rows on a tap anywhere on it; LABEL names a block inside a
    // fold, takes no taps and is no search result of its own.
    enum class RowRole { PLAIN, NOTICE, FOLD, LABEL }

    // An entry on the root list: a leading icon, a larger title,
    // and its description always under the title (never a value pill).
    class SectionLink(
        @StringRes override val title: Int,
        @DrawableRes val icon: Int,
        val subtitle: (LauncherPrefs) -> CharSequence? = { null },
        val onClick: () -> Unit,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true },
        // Nebula: the glyph at the row's end, as RowLook's.
        @DrawableRes val end: Int = com.jwlei.nebula.R.drawable.ic_settings_chevron
    ) : SettingItem()

    // A group's label, over the card of rows after it. Ends any accordion
    // scope.
    class Header(
        @StringRes override val title: Int,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true }
    ) : SettingItem()

    // A collapsible group toggle, heading a card of its own: the items after
    // it (until the next Header, Accordion, or Preview) hide while it is
    // collapsed.
    class Accordion(
        @StringRes override val title: Int,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true }
    ) : SettingItem()

    // The Label group: a switch in its row shows or hides the labels,
    // and the rest of the row opens a band under it holding their size,
    // font, shadow and single-line options. It opens and closes like an
    // Accordion (same remembered state) but holds its controls itself, so
    // it hides no rows after it.
    class LabelGroup(
        @StringRes override val title: Int,
        val shown: (LauncherPrefs) -> Boolean,
        val setShown: (Boolean) -> Unit,
        val sizeMin: Int,
        val sizeMax: Int,
        val size: (LauncherPrefs) -> Int,
        val setSize: (Int) -> Unit,
        val sizeDisplay: (Int) -> String,
        val font: (LauncherPrefs) -> CharSequence,
        val pickFont: () -> Unit,
        val singleLine: (LauncherPrefs) -> Boolean,
        val setSingleLine: (Boolean) -> Unit,
        // As Slider.preview, for the size bar.
        val previewSize: ((LauncherPrefs, Int) -> LauncherPrefs)? = null,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true }
    ) : SettingItem() {
        // Nebula: the font as the line under the title says it, "Custom
        // font"; its own box names the file as well.
        var fontInSummary: (LauncherPrefs) -> CharSequence = font
            private set

        // Nebula: the default labels have no switch: each place shows or
        // hides its labels on its own page.
        var hasSwitch: Boolean = true
            private set

        fun withoutSwitch(): LabelGroup = apply { hasSwitch = false }

        // Nebula: a second line under the first, null for none.
        var note: (LauncherPrefs) -> CharSequence? = { null }
            private set

        fun noting(note: (LauncherPrefs) -> CharSequence?): LabelGroup = apply { this.note = note }

        fun summedUpAs(font: (LauncherPrefs) -> CharSequence): LabelGroup = apply { fontInSummary = font }
    }

    // A Style-tab target row, with the colour icon (F6).
    class StyleTarget(
        @StringRes override val title: Int,
        val surface: com.jwlei.nebula.ui.theme.SurfaceId,
        val onClick: () -> Unit,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true },
        // Nebula: a kind's general style, shown on its sample surface as
        // if that followed it; null for the surface as drawn.
        val group: com.jwlei.nebula.ui.theme.SurfaceGroup? = null,
        // Nebula: a line under the title, or null for none.
        val subtitle: ((LauncherPrefs) -> CharSequence?)? = null
    ) : SettingItem() {
        // Nebula: whether it leads with the colour icon. A surface listed
        // under its kind's row on the Theme page doesn't (withoutStrip).
        var strip: Boolean = true
            private set

        fun withoutStrip(): StyleTarget = apply { strip = false }
    }

    // A live preview header; has no title of its own.
    class Preview(
        val kind: PreviewKind,
        override val visibleIf: (LauncherPrefs) -> Boolean = { true },
        // Nebula: the Theme preview's samples, each a tap to its kind's style.
        val onSample: ((com.jwlei.nebula.ui.theme.SurfaceGroup) -> Unit)? = null
    ) : SettingItem() {
        override val title: Int = 0
    }
}

// Nebula: on its page, or in the place it has instead (SettingItem.ownPlace).
private fun SettingItem.offeredIn(prefs: LauncherPrefs): Boolean = visibleIf(prefs) && hiddenBy(prefs) == null

internal fun SettingItem.keptAt(open: () -> Unit): SettingItem = apply { ownPlace = open }

// Nebula: for a switch whose value isn't its own in the prefs (kept with
// Settings' own state, or part of another row's): no reset could tell
// whether it is at its default.
internal fun SettingItem.withoutReset(): SettingItem = apply { reset = null }

// Nebula: whether what the row is set to does anything now: no setting hides
// it, greys it or holds it back.
internal fun SettingItem.worksIn(prefs: LauncherPrefs): Boolean =
    offeredIn(prefs) && blockedBy(prefs) == null && waitingOn(prefs) == null

// Nebula: what the row is called away from its page: its title, or that of the
// user's own thing it is for.
internal fun SettingItem.nameIn(context: Context): CharSequence {
    val own = (this as? SettingItem.Toggle)?.titleText ?: (this as? SettingItem.Row)?.titleText
    return own ?: context.getString(fullName)
}

class SettingsSection(
    @StringRes val title: Int,
    val items: List<SettingItem>
)

// A single choice the activity shows for a row, as a menu under the row:
// the title, the labels in order, the one that holds now (-1 for none),
// and what a pick writes. The catalogue builds these; see Actions.pickChoice.
class Choice(
    @StringRes val title: Int,
    val labels: List<CharSequence>,
    val selected: Int,
    val onPick: (Int) -> Unit,
    // A colour per option, drawn as a dot before its label (a colour choice);
    // a null entry is an option with no colour of its own (Default).
    val swatches: List<Int?>? = null,
    // A motion setting's live preview: the choice opens as a sheet that
    // plays the option in force over its list (#260).
    val preview: ChoicePreview<*>? = null
) {
    // Nebula: nine ways in reading order, top left to bottom right, the
    // middle one all around: the choice opens as a 3 by 3 grid that draws
    // them (CompassSheet).
    var compass: Boolean = false

    // Nebula: what each option looks like, by its index, drawn off the main
    // thread: the choice opens as a page of tiles (PictureChoicePage). Null
    // for a menu of names.
    var picture: ((Int) -> android.graphics.drawable.Drawable?)? = null
}

// What a Choice's sheet previews: its options, in the order the sheet
// lists them.
sealed class ChoicePreview<T>(val values: List<T>) {
    object PageEffect : ChoicePreview<ScrollEffect>(ScrollEffect.entries)
    object Launch : ChoicePreview<LaunchAnimation>(LaunchAnimation.entries)
    // Nebula: None last, wherever it is in the enum.
    object Drawer : ChoicePreview<DrawerTransition>(
        DrawerTransition.entries - DrawerTransition.NONE + DrawerTransition.NONE
    )
    // Nebula: the drawer's closing, after the opening that is set.
    object DrawerShut : ChoicePreview<com.jwlei.nebula.ui.DrawerClosing>(
        com.jwlei.nebula.ui.DrawerClosing.entries
    )
    // Nebula: the home screen's icons as it comes back (ReturnPreviewView).
    object Return : ChoicePreview<com.jwlei.nebula.ui.ReturningHome>(
        com.jwlei.nebula.ui.ReturningHome.entries
    )
    // Nebula: the drawer's swipes, on drawer pages (PageEffectPreviewView).
    object DrawerPage : ChoicePreview<com.jwlei.nebula.ui.DrawerPageEffect>(
        com.jwlei.nebula.ui.DrawerPageEffect.entries
    )
    // Nebula: a folder's window out of its icon (FolderPreviewView).
    object Folder : ChoicePreview<com.jwlei.nebula.ui.FolderAnimation>(
        com.jwlei.nebula.ui.FolderAnimation.entries
    )
}
