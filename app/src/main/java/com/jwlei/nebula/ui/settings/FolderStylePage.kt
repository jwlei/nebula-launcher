package com.jwlei.nebula.ui.settings

import android.content.Context
import android.view.View
import android.widget.Toast
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.FolderLabelAt
import com.jwlei.nebula.ui.FolderSpacing
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.OwnFont
import com.jwlei.nebula.ui.PillToast
import com.jwlei.nebula.ui.settings.FolderStyleLenses.label
import com.jwlei.nebula.ui.settings.FolderStyleLenses.own
import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import kotlin.math.roundToInt

// Nebula (F2): the Folders page for one folder, opened from its Edit
// sheet's Style row. Only the settings a folder can have its own of show,
// each its own or the Folders page's; "Reset this folder's style" in the page's
// menu puts every one back to following. Its preview draws this folder.
internal class FolderStylePage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    val target: FolderTarget,
    private val resets: SettingsResets
) : ItemPage {
    private val rows = FolderStyleRows(context, viewModel, target, resets, actions.pickChoice)
    // For what every folder has as one.
    private val shared = SettingsCatalogue.Rows(context, viewModel, actions)
    private val dp: (Int) -> String = { context.getString(R.string.padding_dp_value, it) }

    override val section: SettingsSection by lazy {
        SettingsSection(
            TITLE,
            listOf(SettingItem.Preview(PreviewKind.FOLDER)) +
                // Nebula: the icon, then the open folder, as the Folders page.
                FolderIconRows.own(context, viewModel, target, rows) +
                FolderOpenRows.own(context, rows) +
                FolderAppearanceRows(context, viewModel, target, rows, actions).rows() +
                SettingItem.Header(R.string.group_open_folder_layout) +
                FolderGridRows.own(context, rows) +
                // Not the folder's own, so Reset this folder leaves it.
                FolderScrollRows.ownHint(context, viewModel, shared) { rows.look().scroll } +
                naming() + spacing() + icons() + labels() +
                // Nebula: in the list too, as one widget's page has its Reset.
                SettingItem.Row(
                    R.string.folder_style_reset, onClick = ::reset, look = SettingItem.RowLook(end = 0)
                ).leadingCard()
        )
    }

    // "Folders · Work"; the folder gone, the page's own name.
    override fun title(): String = target.name(viewModel)?.let { context.getString(R.string.folder_style_title, it) }
        ?: context.getString(TITLE)

    // What the preview draws: this folder as it opens.
    override fun shown(prefs: LauncherPrefs): LauncherPrefs = FolderStyleRows.previewed(prefs, rows.look())

    override fun key(): String = target.key()

    override fun folder() = com.jwlei.nebula.ui.settings.preview.ShownFolder.of(context, viewModel, target)

    // The page menu's Reset this folder, and the row at the page's end.
    override fun offerReset(anchor: View) =
        resets.offerOne(anchor, context.getString(R.string.folder_style_reset), ::reset)

    private fun reset() {
        if (rows.look().isDefault) {
            PillToast.makeText(context, R.string.folder_style_reset_nothing, Toast.LENGTH_SHORT).show()
        } else {
            rows.write(FolderLook())
        }
    }

    // Nebula: the window's room as the Folders page has it, last in the Layout
    // group (FolderWindowRows on the template): one fold, its padding in from
    // the card's edge, then the gap between its icons. A folder keeps top and
    // bottom as one value (FolderLook.marginV), so they are one row here.
    private fun spacing(): List<SettingItem> {
        // Unset, the Folders page's edge: its Side and Top padding.
        val side = own({ it.marginH }) { l, v -> l.copy(marginH = v) }
        val topBottom = own({ it.marginV }) { l, v -> l.copy(marginV = v) }
        return listOf(
            SettingsFold.head(R.string.padding_margins) { prefs ->
                SettingsFold.pair(
                    context, R.string.padding,
                    side.get(rows.look()) ?: FolderSpacing.of(prefs).marginH,
                    topBottom.get(rows.look()) ?: FolderSpacing.of(prefs).marginV
                )
            },
            SettingsFold.label(R.string.padding),
            rows.slider(R.string.folder_padding_top_bottom, MARGIN, topBottom, { FolderSpacing.of(it).marginV }, dp)
                .nested(),
            rows.slider(R.string.surface_padding_side, MARGIN, side, { FolderSpacing.of(it).marginH }, dp).nested(),
            SettingsFold.label(R.string.dock_spacing_icons),
            rows.slider(R.string.folder_gap_side, PADDING, own({ it.paddingH }) { l, v -> l.copy(paddingH = v) }, {
                it.folders.folderPaddingH
            }, dp).nested(),
            rows.slider(R.string.folder_gap_ends, PADDING, own({ it.paddingV }) { l, v -> l.copy(paddingV = v) }, {
                it.folders.folderPaddingV
            }, dp).nested()
        )
    }

    private fun icons(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_open_folder_apps),
        // On, the folder has a size of its own; the look stores whether it
        // matches the home screen's, the other way round.
        rows.toggle(R.string.icon_size_own, own({ it.matchIcons?.not() }) { l, v -> l.copy(matchIcons = v?.not()) }) {
            !it.folders.folderMatchDesktop
        },
        rows.slider(
            R.string.folder_icon_scale, ICON_SCALE,
            own({ l -> l.iconScale?.let { (it * PERCENT).roundToInt() } }) { l, v ->
                l.copy(iconScale = v?.div(PERCENT))
            },
            { (it.folders.folderIconScale * PERCENT).roundToInt() }
        ) { context.getString(R.string.opacity_percent, it) }
            .waitsOn(R.string.icon_size_own) { rows.look().matchIcons ?: it.folders.folderMatchDesktop }
            .nested(),
        rows.toggle(
            R.string.folder_labels, own({ it.labels }) { l, v -> l.copy(labels = v) }, R.string.folder_labels_summary
        ) { it.folders.folderLabels },
        rows.choice(
            R.string.folder_label_at, FolderLabelAt.entries, { context.getString(EnumLabels.of(it)) },
            own({ it.labelAt }) { l, v -> l.copy(labelAt = v) }
        ) { context.getString(EnumLabels.of(it.folders.folderLabelAt)) }.hiddenWhen {
            needsOn(R.string.folder_labels, !(rows.look().labels ?: it.folders.folderLabels))
        }.nested()
    )

    private fun labels(): List<SettingItem> {
        fun page(prefs: LauncherPrefs): LabelOverride =
            LabelConfig.decode(prefs.labels.labelConfig).of(LabelContext.FOLDER)
        val labelsOff: (LauncherPrefs) -> SettingItem.HiddenBy? = {
            needsOn(R.string.folder_labels, !(rows.look().labels ?: it.folders.folderLabels))
        }
        val fontName: (LabelFont) -> String = { CustomFont.label(context, it) }
        return listOf(
            rows.slider(R.string.label_size, LABEL_SIZES, label({ it.size }) { o, v -> o.copy(size = v) }, {
                page(it).size ?: it.labels.labelSize
            }) { context.getString(R.string.label_size_value, it) },
            rows.choice(
                R.string.label_font, CustomFont.offered, fontName,
                label({ o -> o.font?.let(LabelFont::fromName) }) { o, v -> o.copy(font = v?.name) }
                    .gated { chosen, current, set -> CustomFont.pick(context, actions, chosen, current, set) }
            ) { fontName(page(it).font?.let(LabelFont::fromName) ?: it.labels.labelFont) },
            rows.toggle(R.string.label_shadow, label({ it.shadow }) { o, v -> o.copy(shadow = v) }) {
                page(it).shadow ?: it.labels.labelShadow
            },
            rows.toggle(R.string.label_single_line, label({ it.singleLine }) { o, v -> o.copy(singleLine = v) }) {
                page(it).singleLine ?: it.labels.labelSingleLine
            }
        ).onEach { it.hiddenWhen(labelsOff).nested() }
    }

    private fun naming(): List<SettingItem> {
        val nameOff: (LauncherPrefs) -> SettingItem.HiddenBy? = {
            needsOn(R.string.folder_show_name, !(rows.look().showName ?: it.folders.folderShowName))
        }
        val placeName: (HeaderAt) -> String = { context.getString(EnumLabels.of(it)) }
        return listOf(
            rows.toggle(
                R.string.folder_show_name, own({ it.showName }) { l, v -> l.copy(showName = v) },
                R.string.folder_show_name_summary
            ) { it.folders.folderShowName },
            rows.choice(
                R.string.folder_name_at, HeaderAt.entries, placeName, own({ it.nameAt }) { l, v -> l.copy(nameAt = v) }
            ) { placeName(DrawerExtras.of(it).folderNameAt) }.hiddenWhen(nameOff).nested(),
            rows.toggle(R.string.folder_show_count, own({ it.showCount }) { l, v -> l.copy(showCount = v) }) {
                it.folders.folderShowCount
            }.hiddenWhen(nameOff).nested()
        )
    }

    companion object {
        // The page's name in the catalogue's terms: kept apart from the
        // Folders page, out of search and the main list.
        val TITLE = R.string.folder_style_page

        private const val PERCENT = 100f

        // Nebula: the Folders page's bars, a step of 1 as theirs.
        private val PADDING = Pref.PADDING_MIN..48
        private val MARGIN = 0..FolderSpacing.MARGIN_MAX
        private val ICON_SCALE = Pref.ICON_PERCENT_MIN..200
        private val LABEL_SIZES = 9..18
    }
}
