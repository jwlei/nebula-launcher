package com.supernova.launcher.ui.settings.groups

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.SmartCategory
import com.supernova.launcher.data.SmartGroupPlan
import com.supernova.launcher.data.SmartKind
import com.supernova.launcher.databinding.ItemSmartCategoryBinding
import com.supernova.launcher.databinding.SheetSmartGroupsBinding
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.ownCopy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: Smart folders, from its row on the App drawer page: what it would
// make, before it makes it. Folders or tabs, and each app category that has
// an app, with how many and the first of their icons; ticked where a pass
// would make it, or has. Apply makes exactly the ticked ones, as the kind
// chosen, and turns Smart folders on if it was off; one not ticked is left
// alone by every later pass (SmartGroupPlan.confirmed). Cancel and Back
// change nothing; a stray drag or a tap outside doesn't close it.
internal object SmartGroupsSheet {

    // onClosed: the sheet is gone, applied or not.
    fun show(activity: AppCompatActivity, viewModel: LauncherViewModel, onClosed: () -> Unit) {
        activity.lifecycleScope.launch { open(activity, viewModel, viewModel.smartPreview(), onClosed) }
    }

    private fun open(
        activity: AppCompatActivity,
        viewModel: LauncherViewModel,
        preview: LauncherViewModel.SmartPreview,
        onClosed: () -> Unit
    ) {
        val prefs = viewModel.state.value.prefs
        val colors = SettingsContext.of(activity, prefs)
        val views = SheetSmartGroupsBinding.inflate(LayoutInflater.from(colors))
        val dialog = Sheets.open(colors)
        dialog.setContentView(views.root)
        Sheets.guardEdits(dialog)
        // The icons are drawn until the sheet is gone.
        val drawing = CoroutineScope(activity.lifecycleScope.coroutineContext.let { it + SupervisorJob(it.job) })
        dialog.setOnDismissListener {
            drawing.cancel()
            onClosed()
        }

        fun kind() = if (views.smartKind.checkedButtonId == R.id.smartKindTabs) SmartKind.TABS else SmartKind.FOLDERS

        fun renderKind() {
            val tabs = kind() == SmartKind.TABS
            views.smartKindHint.setText(
                when {
                    tabs && prefs.drawerTabBar == DrawerTabBar.NONE -> R.string.tab_bar_hidden_notice
                    tabs -> R.string.smart_as_tabs_hint
                    else -> R.string.smart_as_folders_hint
                }
            )
        }

        views.smartKind.check(if (preview.kind == SmartKind.TABS) R.id.smartKindTabs else R.id.smartKindFolders)
        views.smartKind.addOnButtonCheckedListener { _, _, checked -> if (checked) renderKind() }
        renderKind()

        val ticked = preview.proposals.filter { it.ticked }.mapTo(HashSet()) { it.category }
        val icons = { app: LaunchableApp -> viewModel.appCatalog().iconFor(app) }
        preview.proposals.forEach { proposal ->
            val row = ItemSmartCategoryBinding.inflate(LayoutInflater.from(colors), views.smartCategories, false)
            val count = proposal.apps.size
            row.smartTick.text = colors.getString(
                R.string.placed_icons_place, proposal.name,
                colors.resources.getQuantityString(R.plurals.group_apps_count, count, count)
            )
            row.smartTick.isChecked = proposal.category in ticked
            row.smartTick.setOnCheckedChangeListener { _, on -> ticked.toggle(proposal.category, on) }
            row.smartIcons.setOnClickListener { row.smartTick.toggle() }
            val apps = proposal.apps.mapNotNull(preview.apps::get)
            row.smartIcons.doOnLayout { strip -> drawing.launch { fill(strip as LinearLayout, apps, icons) } }
            views.smartCategories.addView(row.root)
        }
        views.smartNone.isVisible = preview.proposals.isEmpty()

        views.smartConfirm.setText(R.string.icon_pack_apply)
        views.smartConfirm.setOnClickListener {
            viewModel.confirmSmartGroups(preview, ticked.toSet(), kind())
            dialog.dismiss()
        }
        views.smartCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun MutableSet<SmartCategory>.toggle(category: SmartCategory, on: Boolean) {
        if (on) add(category) else remove(category)
    }

    // As many icons as the strip is wide, the last place saying how many
    // more there are. Only the ones shown are drawn.
    private suspend fun fill(strip: LinearLayout, apps: List<LaunchableApp>, iconFor: (LaunchableApp) -> Drawable?) {
        val context = strip.context
        val size = context.dp(ICON_DP)
        val gap = context.dp(ICON_GAP_DP)
        val shown = SmartIconStrip.shown(apps.size, (strip.width + gap) / (size + gap))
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
                    setTextColor(context.getColor(R.color.textSecondary))
                }
            )
        }
    }

    private const val ICON_DP = 32
    private const val ICON_GAP_DP = 8
}

// How many of a category's icons its strip shows: all that fit, or one fewer
// to leave a place for "+n".
internal object SmartIconStrip {
    fun shown(apps: Int, places: Int): Int = when {
        places <= 0 -> 0
        apps <= places -> apps
        else -> places - 1
    }
}
