package com.jwlei.nebula.ui.settings.groups

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.SmartGroupPlan
import com.jwlei.nebula.data.SmartKind
import com.jwlei.nebula.databinding.ItemSmartCategoryBinding
import com.jwlei.nebula.databinding.PageSmartGroupsBinding
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.allHidesFolderApps
import com.jwlei.nebula.ui.destructive
import com.jwlei.nebula.ui.dialogColors
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.outlinedDialog
import com.jwlei.nebula.ui.ownCopy
import com.jwlei.nebula.ui.showTracked
import com.jwlei.nebula.ui.theme.SwitchTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: Smart folders and tabs, from its row on the App drawer page: what it
// would make, before it makes it. Folders or tabs, and each app category that
// has an app, with how many and the first of their icons; on where a pass
// would make it, or has. Apply makes exactly the ones that are on, as the kind
// chosen, and turns Smart folders on if it was off; one that is off is left
// alone by every later pass (SmartGroupPlan.confirmed). The other settings
// pages save as you go; this one waits for Apply, as one change can move many
// apps out of the drawer's list, and Back asks before it drops a choice.
//
// It stands in for the settings list inside SettingsActivity, as
// DrawerGroupsPane does, which keeps the toolbar and Back.
internal class SmartGroupsPage(
    private val activity: AppCompatActivity,
    private val container: ViewGroup,
    private val viewModel: LauncherViewModel,
    // Back to the page it was opened from.
    private val leave: () -> Unit
) {
    // Each visit's own, made as it opens and gone as it is left.
    private var views: PageSmartGroupsBinding? = null
    private var choice: SmartChoice? = null
    // What it loads and draws, stopped as it is left.
    private var work: CoroutineScope? = null

    // What was chosen before a recreate, until the page has loaded again.
    private var restored: Array<String>? = null

    var cardColor: Int = 0
        set(value) {
            field = value
            views?.let(::tintCards)
        }

    fun show(visible: Boolean) {
        container.isVisible = visible
        if (!visible) close() else if (views == null) open()
    }

    fun save(): Array<String>? = choice?.takeIf { it.changed }?.save() ?: restored

    fun restore(saved: Array<String>?) {
        restored = saved
    }

    // Asks before choices are lost; false where there are none, and Back
    // leaves as it does any settings page. then: where discarding them leads.
    fun handleBack(then: () -> Unit = leave): Boolean {
        if (choice?.changed != true) return false
        outlinedDialog(activity.dialogColors())
            .setTitle(R.string.discard_changes_title)
            .setPositiveButton(R.string.discard_changes) { _, _ ->
                close()
                then()
            }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
            .destructive()
        return true
    }

    private fun closeAndLeave() {
        close()
        leave()
    }

    private fun close() {
        work?.cancel()
        work = null
        choice = null
        restored = null
        views = null
        container.removeAllViews()
    }

    private fun open() {
        val page = PageSmartGroupsBinding.inflate(activity.layoutInflater, container, true)
        views = page
        // The switches share their ids, and Android saves by id: what is
        // chosen is kept by save.
        page.root.isSaveFromParentEnabled = false
        page.smartKindLabel.root.setText(R.string.smart_make_as)
        page.smartCategoriesLabel.root.setText(R.string.smart_categories)
        page.smartCategories.clipToOutline = true
        tintCards(page)
        // Nothing to choose from until the apps are there.
        page.smartScroll.isVisible = false
        val scope = CoroutineScope(activity.lifecycleScope.coroutineContext.let { it + SupervisorJob(it.job) })
        work = scope
        scope.launch {
            viewModel.state.first { it.apps.isNotEmpty() }
            fill(page, viewModel.smartPreview())
        }
    }

    private fun tintCards(page: PageSmartGroupsBinding) {
        val tint = ColorStateList.valueOf(cardColor)
        page.smartKindCard.backgroundTintList = tint
        page.smartCategories.backgroundTintList = tint
    }

    private fun fill(page: PageSmartGroupsBinding, preview: LauncherViewModel.SmartPreview) {
        val chosen = SmartChoice(preview.proposals, preview.kind, preview.turningOn)
        restored?.let(chosen::restore)
        restored = null
        choice = chosen

        fun render() {
            page.smartKindHint.setText(hintFor(chosen.kind, viewModel))
            page.smartApply.isEnabled = chosen.applies
        }

        page.smartKind.check(if (chosen.kind == SmartKind.TABS) R.id.smartKindTabs else R.id.smartKindFolders)
        page.smartKind.addOnButtonCheckedListener { _, id, checked ->
            if (checked) {
                chosen.kind = if (id == R.id.smartKindTabs) SmartKind.TABS else SmartKind.FOLDERS
                render()
            }
        }
        preview.proposals.forEachIndexed { index, proposal ->
            val row = addRow(page, proposal, proposal.apps.mapNotNull(preview.apps::get))
            row.smartDivider.isVisible = index > 0
            row.smartRow.settingSwitch.isChecked = proposal.category in chosen.ticked
            row.smartRow.settingSwitch.setOnCheckedChangeListener { _, on ->
                chosen.tick(proposal.category, on)
                render()
            }
        }
        page.smartNone.isVisible = preview.proposals.isEmpty()
        page.smartApply.setOnClickListener {
            viewModel.confirmSmartGroups(preview, chosen.ticked, chosen.kind)
            closeAndLeave()
        }
        render()
        page.smartScroll.isVisible = true
    }

    private fun addRow(
        page: PageSmartGroupsBinding,
        proposal: SmartGroupPlan.Proposal,
        apps: List<LaunchableApp>
    ): ItemSmartCategoryBinding {
        val row = ItemSmartCategoryBinding.inflate(activity.layoutInflater, page.smartCategories, true)
        val count = proposal.apps.size
        row.smartRow.settingTitle.text = proposal.name
        row.smartRow.settingSubtitle.text =
            activity.resources.getQuantityString(R.plurals.group_apps_count, count, count)
        row.smartRow.settingSubtitle.isVisible = true
        SwitchTrack.inSettings(row.smartRow.settingSwitch)
        // The press shows on the whole row, icons and all, not on this part too.
        row.smartRow.root.foreground = null
        row.root.setOnClickListener { row.smartRow.settingSwitch.toggle() }
        row.smartIcons.doOnLayout { strip ->
            work?.launch { SmartIconStrip.fill(strip as LinearLayout, apps, viewModel.appCatalog()::iconFor) }
        }
        return row
    }
}

// What the kind does with its apps, or that tabs don't show.
private fun hintFor(kind: SmartKind, viewModel: LauncherViewModel): Int = when {
    // Beside tabs All has their apps too, unless it hides them (AllList).
    kind == SmartKind.FOLDERS && viewModel.allBesideTabs() && !viewModel.allHidesFolderApps() ->
        R.string.smart_as_folders_all_hint
    kind == SmartKind.FOLDERS -> R.string.smart_as_folders_hint
    viewModel.state.value.prefs.drawer.drawerTabBar == DrawerTabBar.NONE -> R.string.tab_bar_hidden_notice
    else -> R.string.smart_as_tabs_hint
}

// The first of a category's icons, under its row.
internal object SmartIconStrip {
    private const val ICON_DP = 32
    private const val ICON_GAP_DP = 8

    // How many of them show: all that fit, or one fewer to leave a place for
    // "+n".
    fun shown(apps: Int, places: Int): Int = when {
        places <= 0 -> 0
        apps <= places -> apps
        else -> places - 1
    }

    // As many as the strip is wide, the last place saying how many more there
    // are. Only the ones shown are drawn.
    suspend fun fill(strip: LinearLayout, apps: List<LaunchableApp>, iconFor: (LaunchableApp) -> Drawable?) {
        val context = strip.context
        val size = context.dp(ICON_DP)
        val gap = context.dp(ICON_GAP_DP)
        val shown = shown(apps.size, (strip.width + gap) / (size + gap))
        val drawn = withContext(Dispatchers.Default) { apps.take(shown).map(iconFor) }
        strip.removeAllViews()
        drawn.forEach { icon ->
            val params = LinearLayout.LayoutParams(size, size).apply { marginEnd = gap }
            strip.addView(ImageView(context).apply { setImageDrawable(icon?.ownCopy()) }, params)
        }
        if (shown < apps.size) {
            strip.addView(
                TextView(context).apply {
                    text = context.getString(R.string.group_more_apps, apps.size - shown)
                    setTextColor(context.getColor(R.color.settingsTextSecondary))
                }
            )
        }
    }
}
