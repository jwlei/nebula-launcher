package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.NebulaAccessibilityService
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.settings.EnumLabels

// What the action picker hands back. A Legacy pick still has to run the
// app's own shortcut screen (ACTION_CREATE_SHORTCUT) for the intent it makes,
// which needs an activity result, so that part is the caller's.
sealed class ActionPick {
    data object None : ActionPick()
    data class Action(val action: GestureAction, val label: String) : ActionPick()
    data class Page(val index: Int, val label: String) : ActionPick()
    // A position in the folder the swiped icon stands for; index is 0-based.
    data class FolderItem(val index: Int, val label: String) : ActionPick()
    data class App(val app: LaunchableApp) : ActionPick()
    data class Shortcut(val app: LaunchableApp, val shortcutId: String, val label: String) : ActionPick()
    data class Legacy(val component: ComponentName, val label: String) : ActionPick()
    // Any exported activity of any app, as the add sheet's Activities row
    // places one: its launch intent, as an intent URI.
    data class Activity(val intentUri: String, val label: String) : ActionPick()
}

// The action picker for gestures and icon swipes: three tabs, each a list
// with icons - the launcher's own actions, every app (hidden ones too; an app
// kept out of the drawer is exactly the one a gesture should reach), and the
// apps' shortcut screens (a direct dial, a Maps route, a Gmail label).
class ActionPickerSheet private constructor(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: List<GestureAction>,
    private val lists: Lists,
    private val onPick: (ActionPick) -> Unit,
    // Nebula: set, the Apps list has only the apps it takes, and none of
    // their shortcuts.
    private val justApps: ((LaunchableApp) -> Boolean)? = null
) {

    enum class Lists {
        ALL,
        // Only the Apps list, with no tabs: a feed card's apps and shortcuts.
        APPS,
        // Only the given actions, with no tabs, no Nothing and no
        // app screens: the shortcut screen other apps open (#591).
        ACTIONS
    }

    // keys: what a search matches - the label, plus the app's name for a
    // shortcut screen.
    // Nebula: note, a second line saying what the row still needs; the icon,
    // drawn once the row is on screen, as a search builds every tab's rows;
    // and no onClick for a label over a group.
    private class Row(
        val label: CharSequence,
        val keys: List<String> = listOf(label.toString()),
        val note: CharSequence? = null,
        icon: () -> Drawable? = { null },
        val onClick: (() -> Unit)?
    ) {
        val icon: Drawable? by lazy(LazyThreadSafetyMode.NONE, icon)
    }

    private val sheet = Sheets.open(context)
    private val adapter = RowAdapter(context.getColor(R.color.textPrimary))

    private fun picked(pick: ActionPick) {
        sheet.dismiss()
        onPick(pick)
    }

    private fun show(title: CharSequence): android.app.Dialog {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, context.dp(BOTTOM_PADDING_DP))
        }
        LayoutInflater.from(context).inflate(R.layout.sheet_handle, root, true)
        root.addView(TextView(context, null, 0, R.style.SheetTitle).apply { text = title })
        val list = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = this@ActionPickerSheet.adapter
        }
        val search = LayoutInflater.from(context).inflate(R.layout.sheet_picker_search, root, false) as EditText
        root.addView(search)
        if (lists != Lists.APPS) search.setHint(R.string.search_hint)
        if (lists != Lists.ALL) {
            val rows by lazy { if (lists == Lists.APPS) appRows() else launcherRows() }
            showSearchable(root, search, list, null) { query ->
                if (query.isEmpty()) rows else found(listOf(rows), query)[0].orEmpty()
            }
            return sheet
        }
        // Nebula: the search sits over the tabs and looks through all three:
        // while something is typed, the tabs make way for what each has,
        // under its name. Each tab's rows are built once.
        val tabs = TabLayout(context).apply {
            tabMode = TabLayout.MODE_FIXED
            tabGravity = TabLayout.GRAVITY_FILL
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setTabTextColors(context.getColor(R.color.textSecondary), context.getColor(R.color.textPrimary))
            setSelectedTabIndicatorColor(com.jwlei.nebula.ui.theme.CustomAccent.of(this))
            TAB_NAMES.forEach { addTab(newTab().setText(it)) }
        }
        TabSwipe.attach(list, tabs)
        val built = listOf(lazy(::launcherRows), lazy(::appRows), lazy(::shortcutRows))
        val refilter = showSearchable(root, search, list, tabs) { query ->
            tabs.isVisible = query.isEmpty()
            if (query.isEmpty()) {
                built[tabs.selectedTabPosition.coerceAtLeast(0)].value
            } else {
                found(built.map { it.value }, query)
                    .flatMap { (tab, hits) -> listOf(label(context, TAB_NAMES[tab])) + hits }
            }
        }
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = refilter()

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        return sheet
    }

    // Rows under a search field, as Select apps has: typing narrows the list
    // with the drawer's matching, clearing brings every row back. The
    // keyboard waits for a tap on the field, and the window shrinks over it
    // with the list, as the Activities picker's does. Returns the re-filter,
    // for when the rows themselves change (a tab switch).
    // Nebula: rows, those for what is typed ("" for all of them); tabs, over
    // the list and in its room, so hiding them leaves the sheet's height be.
    private fun showSearchable(
        root: LinearLayout,
        search: EditText,
        list: RecyclerView,
        tabs: View?,
        rows: (String) -> List<Row>
    ): () -> Unit {
        val empty = TextView(context).apply {
            setTextColor(context.getColor(R.color.textSecondary))
            textSize = LABEL_SP
            gravity = Gravity.CENTER
            val gutter = context.dp(ROW_GUTTER_DP)
            setPadding(gutter, 0, gutter, 0)
            visibility = View.GONE
        }
        val match = ViewGroup.LayoutParams.MATCH_PARENT
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            tabs?.let { addView(it, LinearLayout.LayoutParams(match, context.dp(TABS_HEIGHT_DP))) }
            addView(list, LinearLayout.LayoutParams(match, 0, 1f))
        }
        val frame = FrameLayout(context).apply {
            addView(column, FrameLayout.LayoutParams(match, match))
            addView(empty, FrameLayout.LayoutParams(match, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
        val listHeight = context.dp(if (tabs == null) LIST_HEIGHT_DP else LIST_HEIGHT_DP + TABS_HEIGHT_DP)
        root.addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listHeight))
        val refilter = {
            val query = search.text?.toString()?.trim().orEmpty()
            adapter.rows = rows(query)
            list.scrollToPosition(0)
            empty.text = context.getString(R.string.widget_search_no_matches, query)
            empty.visibility = if (adapter.rows.isEmpty()) View.VISIBLE else View.GONE
        }
        search.doAfterTextChanged { refilter() }
        // The keyboard's Search key just puts it away: the list is the answer.
        search.setOnEditorActionListener { view, _, _ ->
            view.hideKeyboardForWindow()
            true
        }
        refilter()
        sheet.setContentView(root)
        fitAboveKeyboard(root, frame, listHeight)
        sheet.show()
        return refilter
    }

    private fun fitAboveKeyboard(root: View, frame: View, listHeight: Int) {
        sheet.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val parent = sheet.findViewById<View>(com.google.android.material.R.id.coordinator) ?: return
        parent.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top == oldBottom - oldTop) return@addOnLayoutChangeListener
            val chrome = root.height - frame.height
            val fits = (bottom - top - chrome - context.dp(KEYBOARD_GAP_DP))
                .coerceIn(context.dp(MIN_TYPING_LIST_DP), listHeight)
            if (frame.layoutParams.height != fits) frame.post { frame.updateLayoutParams { height = fits } }
        }
    }

    // Nebula: Nothing, the actions in their groups (ActionGroup), and last,
    // under Advanced, any app's screen.
    private fun launcherRows(): List<Row> {
        val none = Row(context.getString(R.string.swipe_none)) { picked(ActionPick.None) }
            .takeIf { lists == Lists.ALL }
        val offered = com.jwlei.nebula.gesture.ActionShortcut.offered(
            actions, viewModel.appCatalog().hasPrivateSpace()
        )
        val prefs = HomeScreens.onHome(viewModel.state.value.prefs)
        val serviceOn = NebulaAccessibilityService.isEnabled(context)
        val actionRows = ActionGroup.of(offered).flatMap { (group, inGroup) ->
            listOf(label(context, group.title)) + inGroup.map { action ->
                actionRow(action, ActionNeeds.missing(action, prefs, serviceOn)?.let(context::getString))
            }
        }
        // Any app's exported activity, picked from the same list as the add
        // sheet's launcher group opens.
        val owner = OpenDialogs.ownerOf(context) as? ComponentActivity
        val screens = owner?.takeIf { lists == Lists.ALL }?.let { host ->
            val name = context.getString(R.string.app_screens)
            val names = listOf(name, context.getString(R.string.add_category_activities))
            Row(name, names, icon = { tile(GestureAction.LAUNCH_INTENT) }) {
                val icons = WidgetPickerIcons.of(viewModel.appCatalog())
                ActivitiesPickerSheet.show(host, viewModel.state.value.prefs, icons) { pick ->
                    val intent = Intent().setComponent(pick.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    picked(ActionPick.Activity(intent.toUri(Intent.URI_INTENT_SCHEME), pick.label))
                }
            }
        }
        return listOfNotNull(none) + actionRows +
            listOfNotNull(screens?.let { label(context, R.string.advanced) }, screens)
    }

    private fun actionRow(action: GestureAction, note: String?): Row {
        val label = context.getString(EnumLabels.of(action))
        return Row(label, note = note, icon = { tile(action) }) {
            when (action) {
                // A folder's own swipe picks a position inside it (the first
                // app); the payload leaves room for others.
                GestureAction.LAUNCH_FOLDER_ITEM -> picked(ActionPick.FolderItem(0, label))
                GestureAction.JUMP_TO_PAGE -> {
                    val state = viewModel.state.value
                    PagePicker.show(PickerLook.of(context, state.prefs), state.model.pageCount) { index, pageLabel ->
                        picked(ActionPick.Page(index, pageLabel))
                    }
                }
                else -> picked(ActionPick.Action(action, label))
            }
        }
    }

    // The same shaped tile the action gets as a home icon.
    private fun tile(action: GestureAction): Drawable? =
        AppCompatResources.getDrawable(context, ActionIcons.of(action))
            ?.let { viewModel.appCatalog().renderActionTile(it) }

    private fun appRows(): List<Row> {
        val apps = viewModel.appsForPicking().filter { justApps?.invoke(it) ?: true }
        return com.jwlei.nebula.data.LabelOrder.sorted(apps) { it.label }.map { app ->
            Row(app.label, icon = { viewModel.appCatalog().iconFor(app) }) { pickAppOrShortcut(app) }
        }
    }

    // The app itself, or one of its own shortcuts when it has any.
    private fun pickAppOrShortcut(app: LaunchableApp) {
        val shortcuts = if (justApps == null) {
            viewModel.appCatalog().appShortcuts(app.packageName, app.userSerial)
        } else {
            emptyList()
        }
        if (shortcuts.isEmpty()) {
            picked(ActionPick.App(app))
            return
        }
        val names = shortcuts.map { (it.shortLabel ?: it.longLabel ?: it.id).toString() }
        PickSheet(PickerLook.of(context, viewModel.state.value.prefs), app.label, listOf(app.label) + names)
            .one { which ->
                if (which == 0) {
                    picked(ActionPick.App(app))
                } else {
                    val label = context.getString(R.string.app_shortcut_label, app.label, names[which - 1])
                    picked(ActionPick.Shortcut(app, shortcuts[which - 1].id, label))
                }
            }
    }

    private fun shortcutRows(): List<Row> {
        val pm = context.packageManager
        val prefs = viewModel.state.value.prefs
        val serial = viewModel.appCatalog().ownSerial
        val screens = runCatching { pm.queryIntentActivities(Intent(Intent.ACTION_CREATE_SHORTCUT), 0) }
            .getOrDefault(emptyList())
            .filter { it.activityInfo.exported && it.activityInfo.packageName != context.packageName }
            // Nebula: not a private app's, as its icon's menu leaves them out.
            .filterNot { PackageLock.hides(prefs, serial, it.activityInfo.packageName) }
        return screens
            .map { info -> info to runCatching { info.loadLabel(pm).toString() }.getOrDefault(info.activityInfo.name) }
            .let { labelled -> com.jwlei.nebula.data.LabelOrder.sorted(labelled) { (_, label) -> label } }
            .map { (info, label) ->
                val component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
                val appName = runCatching { info.activityInfo.applicationInfo.loadLabel(pm).toString() }.getOrNull()
                val icon = { runCatching { info.loadIcon(pm) }.getOrNull() }
                Row(label, listOfNotNull(label, appName), icon = icon) { picked(ActionPick.Legacy(component, label)) }
            }
    }

    private class RowAdapter(private val textColor: Int) : RecyclerView.Adapter<RowAdapter.Holder>() {

        // A tab switch replaces every row at once.
        @SuppressLint("NotifyDataSetChanged")
        var rows: List<Row> = emptyList()
            set(value) {
                field = value
                notifyDataSetChanged()
            }

        // Nebula: a label over a group is its text alone.
        class Holder(root: View, val label: TextView, val note: TextView? = null, val icon: ImageView? = null) :
            RecyclerView.ViewHolder(root)

        override fun getItemViewType(position: Int): Int = if (rows[position].onClick == null) LABEL else ROW

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val holder = if (viewType == LABEL) labelHolder(parent.context) else rowHolder(parent.context)
            holder.itemView.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return holder
        }

        private fun labelHolder(context: Context): Holder {
            val label = TextView(context, null, 0, R.style.SheetSectionLabel)
            SpokenRole.heading(label)
            return Holder(label, label)
        }

        private fun rowHolder(context: Context): Holder {
            val icon = ImageView(context).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            val label = TextView(context).apply {
                textSize = LABEL_SP
                setTextColor(textColor)
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            val note = TextView(context, null, 0, R.style.SheetRowSubtitle)
            val texts = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(label)
                addView(note)
            }
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                // An app icon's shadow falls outside it.
                clipChildren = false
                clipToPadding = false
                minimumHeight = context.dp(ROW_MIN_HEIGHT_DP)
                val gutter = context.dp(ROW_GUTTER_DP)
                val inset = context.dp(ROW_INSET_DP)
                setPadding(gutter, inset, gutter, inset)
                context.withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackground)) {
                    background = getDrawable(0)
                }
                val side = context.dp(ICON_DP)
                addView(icon, LinearLayout.LayoutParams(side, side))
                addView(
                    texts,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = context.dp(LABEL_GAP_DP)
                    }
                )
            }
            return Holder(root, label, note, icon)
        }

        override fun getItemCount(): Int = rows.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = rows[position]
            holder.label.text = row.label
            val onClick = row.onClick ?: return
            holder.note?.text = row.note
            holder.note?.isVisible = row.note != null
            holder.icon?.setImageDrawable(row.icon)
            holder.itemView.setOnClickListener { onClick() }
        }

        private companion object {
            const val ROW = 0
            const val LABEL = 1
        }
    }

    companion object {
        private const val LIST_HEIGHT_DP = 440
        private const val BOTTOM_PADDING_DP = 8
        private const val ROW_MIN_HEIGHT_DP = 56
        private const val ROW_GUTTER_DP = 24
        private const val ROW_INSET_DP = 6
        private const val ICON_DP = 40
        private const val LABEL_GAP_DP = 20
        private const val LABEL_SP = 16f
        private const val KEYBOARD_GAP_DP = 24
        private const val MIN_TYPING_LIST_DP = 120
        private const val TABS_HEIGHT_DP = 48

        // Nebula: the first by what is on it, not by the app's name.
        private val TAB_NAMES =
            listOf(R.string.picker_tab_actions, R.string.picker_tab_apps, R.string.picker_tab_shortcuts)

        fun show(
            context: Context,
            viewModel: LauncherViewModel,
            title: CharSequence,
            actions: List<GestureAction>,
            onPick: (ActionPick) -> Unit
        ) = ActionPickerSheet(dressed(context, viewModel), viewModel, actions, Lists.ALL, onPick).show(title)

        // Apps alone, with icons: tapping one offers it or one of its own
        // shortcuts, as the gesture picker's Apps tab does.
        fun showApps(
            context: Context,
            viewModel: LauncherViewModel,
            title: CharSequence,
            onPick: (ActionPick) -> Unit
        ) = ActionPickerSheet(dressed(context, viewModel), viewModel, emptyList(), Lists.APPS, onPick).show(title)

        // Nebula: apps alone, without their shortcuts, and only those offered.
        fun showJustApps(
            context: Context,
            viewModel: LauncherViewModel,
            title: CharSequence,
            offered: (LaunchableApp) -> Boolean,
            onPick: (LaunchableApp) -> Unit
        ): android.app.Dialog = ActionPickerSheet(
            dressed(context, viewModel), viewModel, emptyList(), Lists.APPS,
            onPick = { pick -> if (pick is ActionPick.App) onPick(pick.app) }, justApps = offered
        ).show(title)

        // The given actions alone. Returns the sheet, so the caller can
        // tell a pick from the sheet just being closed.
        fun showActions(
            context: Context,
            viewModel: LauncherViewModel,
            title: CharSequence,
            actions: List<GestureAction>,
            onPick: (ActionPick) -> Unit
        ): android.app.Dialog =
            ActionPickerSheet(dressed(context, viewModel), viewModel, actions, Lists.ACTIONS, onPick).show(title)

        // Nebula: a label over a group of rows.
        private fun label(context: Context, @StringRes title: Int) = Row(context.getString(title), onClick = null)

        // Nebula: what a search finds in each list, its labels aside.
        private fun found(lists: List<List<Row>>, query: String): Map<Int, List<Row>> =
            PickerSearch.hits(lists.map { rows -> rows.filter { it.onClick != null } }, query) { it.keys }

        // Nebula: in the settings colours.
        private fun dressed(context: Context, viewModel: LauncherViewModel) =
            SettingsContext.of(context, viewModel.state.value.prefs)
    }
}
