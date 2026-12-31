package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.FolderWidgetContents
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.widget.FolderWidgetSettings
import kotlin.math.roundToInt

// Nebula: a Folder widget's icons, their labels and the space between them:
// the rows one folder's page has (FolderStylePage), of the widget's own. Each
// reads as the widget is drawn, its folder's value until it is set here.
internal class FolderWidgetIconRows(
    private val held: HeldWidget,
    private val rows: HeldRows,
    private val actions: SettingsCatalogue.Actions,
    private val get: () -> FolderWidgetSettings,
    private val set: (FolderWidgetSettings) -> Unit
) {

    fun rows(): List<SettingItem> = size() + labels() + spacing()

    // Its app count, with the header.
    fun count(): SettingItem = rows.toggle(R.string.folder_show_count, { drawn().folders.folderShowCount }) {
        edit { copy(showCount = it) }
    }

    private fun drawn(): LauncherPrefs {
        val settings = get()
        return FolderWidgetContents(held.context, held.viewModel).of(settings).prefs(held.prefs(), settings)
    }

    private fun edit(change: FolderLook.() -> FolderLook) =
        set(get().let { it.copy(look = FolderLook.orNull((it.look ?: FolderLook()).change())) })

    // On, it has a size of its own; the look stores whether it matches the
    // home screen's, the other way round.
    private fun size(): List<SettingItem> = listOf(
        rows.toggle(R.string.icon_size_own, { !drawn().folders.folderMatchDesktop }) {
            edit { copy(matchIcons = !it) }
        },
        rows.slider(
            R.string.folder_icon_scale, ICON_SCALE, { (drawn().folders.folderIconScale * PERCENT).roundToInt() },
            rows::percent
        ) { edit { copy(iconScale = it / PERCENT) } }
            .hiddenWhen { needsOn(R.string.icon_size_own, drawn().folders.folderMatchDesktop) }.nested()
    )

    private fun labels(): List<SettingItem> = listOf(
        rows.toggle(R.string.folder_labels, { drawn().folders.folderLabels }) { set(get().copy(labels = it)) }
    ) + listOf(
        rows.slider(
            R.string.label_size, LABEL_SIZES, { style().size ?: drawn().labels.labelSize },
            { held.context.getString(R.string.label_size_value, it) }
        ) { restyle { copy(size = it) } },
        rows.choiceText(
            R.string.label_font, CustomFont.offered, { CustomFont.label(held.context, it) }, ::font
        ) { chosen -> CustomFont.pick(held.context, actions, chosen, font()) { restyle { copy(font = chosen.name) } } },
        rows.toggle(R.string.label_shadow, { style().shadow ?: drawn().labels.labelShadow }) {
            restyle { copy(shadow = it) }
        },
        rows.toggle(R.string.label_single_line, { style().singleLine ?: drawn().labels.labelSingleLine }) {
            restyle { copy(singleLine = it) }
        }
    ).onEach { row -> row.hiddenWhen { needsOn(R.string.folder_labels, !drawn().folders.folderLabels) }.nested() }

    private fun style(): LabelOverride = LabelConfig.decode(drawn().labels.labelConfig).of(LabelContext.FOLDER)

    private fun font(): LabelFont = style().font?.let(LabelFont::fromName) ?: drawn().labels.labelFont

    private fun restyle(change: LabelOverride.() -> LabelOverride) =
        edit { copy(labelStyle = (labelStyle ?: LabelOverride()).change()) }

    private fun spacing(): List<SettingItem> = listOf(
        rows.slider(R.string.folder_gap_side, GAP, { drawn().folders.folderPaddingH }, rows::dp) {
            edit { copy(paddingH = it) }
        },
        rows.slider(R.string.folder_gap_ends, GAP, { drawn().folders.folderPaddingV }, rows::dp) {
            edit { copy(paddingV = it) }
        }
    )

    // One folder's page's own ranges (FolderStylePage).
    private companion object {
        const val PERCENT = 100f
        val ICON_SCALE = Pref.ICON_PERCENT_MIN..200
        val LABEL_SIZES = 9..18
        val GAP = Pref.PADDING_MIN..48
    }
}
