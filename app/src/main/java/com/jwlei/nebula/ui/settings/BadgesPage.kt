package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.BadgeLimits
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.OwnSettings
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withBadge
import com.jwlei.nebula.ui.BadgeDrawable
import com.jwlei.nebula.ui.BadgePosition
import com.jwlei.nebula.ui.BadgeStyle
import com.jwlei.nebula.ui.BadgedApps
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras
import kotlin.math.roundToInt

// Nebula: the badges on icons, a page of its own under Icons and labels: which
// apps have one, the dot on a new app, and how a badge looks and where it sits.
internal class BadgesPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val rows: SettingsCatalogue.Rows
) {

    private val badgesOff: (LauncherPrefs) -> Boolean = { !it.badge.badges }

    fun section(): SettingsSection = SettingsSection(
        TITLE,
        // The looks are not nested under the switch: they are what the page is
        // opened for.
        listOf(SettingItem.Preview(PreviewKind.ICONS)) + which() + NewAppDotRows.all(viewModel, rows) +
            SettingItem.Header(R.string.group_appearance) + look() +
            SettingItem.Header(R.string.group_layout) + place()
    )

    // "On · Dots", or Off.
    fun link(): SettingItem = SettingItem.SectionLink(
        TITLE,
        icon = R.drawable.ic_settings_badges,
        subtitle = {
            if (badgesOff(it)) {
                context.getString(R.string.mode_off)
            } else {
                context.getString(R.string.state_on_with, context.getString(EnumLabels.of(BadgeStyle.effective(it))))
            }
        },
        onClick = { actions.openSection(TITLE) }
    )

    private fun SettingItem.waitsForBadges(): SettingItem = waitsOn(R.string.badges, badgesOff)

    private fun which(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.badges,
            get = { it.badge.badges },
            set = { enabled ->
                viewModel.set(Pref.badges, enabled)
                if (enabled) actions.onBadgesEnabled()
            }
        ),
        rows.needsNotificationAccess(R.string.badges_need_access_summary) { it.badge.badges }.nested(),
        SettingItem.Row(
            R.string.badged_apps,
            // An empty store means every app.
            subtitle = { prefs ->
                val count = prefs.badge.badgeApps.size
                if (count == 0) {
                    context.getString(R.string.badged_apps_all)
                } else {
                    context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
                }
            },
            onClick = actions.editBadgedApps
        ).resettable(
            RowReset.of({ it.badge.badgeApps }) { viewModel.set(Pref.badgeApps, it) }
        ).waitsForBadges(),
        // A badge to look at without waiting for a message.
        SettingItem.Row(
            R.string.badge_test,
            // It badges one app's icon, which Badged apps may leave out: it
            // says so, or badges look broken.
            subtitle = { prefs ->
                val settings = OwnSettings.key(context, viewModel.appCatalog().ownSerial)
                val badged = BadgedApps.shows(prefs.badge.badgeApps, settings)
                context.getString(if (badged) R.string.badge_test_summary else R.string.badge_test_not_badged)
            },
            onClick = actions.postTestBadge
        ).describedBy(R.string.badge_test_summary).waitsForBadges()
    )

    private fun look(): List<SettingItem> = listOf(
        rows.choice(
            R.string.badge_style, listOf(BadgeStyle.DYNAMIC, BadgeStyle.DOTS, BadgeStyle.NUMERIC),
            { BadgeStyle.effective(it) }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.badgeStyle, it.name) }.waitsForBadges(),
        rows.color(
            R.string.badge_color, { it.badge.badgeColor },
            // Unset, Dots take the app icon's color.
            subtitle = { prefs ->
                if (prefs.badge.badgeColor.isBlank() && BadgeStyle.effective(prefs) == BadgeStyle.DOTS) {
                    context.getString(R.string.badge_color_icon)
                } else {
                    SettingsCatalogue.colorLabel(context, prefs.badge.badgeColor, BadgeDrawable.DEFAULT_BADGE_COLOR)
                }
            },
            default = BadgeDrawable.DEFAULT_BADGE_COLOR
        ) { viewModel.set(Pref.badgeColor, it) }.hiddenWhen {
            dependsOn(R.string.badge_style, BadgeStyle.effective(it) == BadgeStyle.DYNAMIC)
        }.waitsForBadges(),
        // The number's own look.
        rows.color(
            R.string.badge_number_color, { it.badge.badgeTextColor }
        ) { viewModel.set(Pref.badgeTextColor, it) }.hiddenWhen(::noNumber).waitsForBadges(),
        SettingItem.Slider(
            R.string.badge_corner,
            min = 0, max = BadgeLimits.CORNER_ROUND,
            get = { it.badge.badgeCornerRadius },
            set = { viewModel.set(Pref.badgeCornerRadius, it) },
            display = ::percent,
            preview = { prefs, value -> prefs.withBadge { copy(badgeCornerRadius = value) } }
        ).hiddenWhen(::noNumber).waitsForBadges(),
        SettingItem.Toggle(
            R.string.badge_outline_named,
            get = { it.badge.badgeOutline },
            set = { viewModel.set(Pref.badgeOutline, it) }
        ).waitsForBadges(),
        SettingItem.Slider(
            R.string.badge_size,
            min = SIZE_MIN, max = SIZE_MAX,
            get = { (it.badge.badgeScale * WHOLE).roundToInt() },
            set = { viewModel.set(Pref.badgeScale, it / WHOLE) },
            display = ::percent,
            preview = { prefs, value -> prefs.withBadge { copy(badgeScale = value / WHOLE) } }
        ).waitsForBadges(),
        SettingItem.Toggle(
            R.string.badge_pops,
            get = { DrawerExtras.of(it).badgePops },
            set = { on -> viewModel.editDrawerExtras { copy(badgePops = on) } },
            subtitle = R.string.badge_pops_summary
        ).waitsForBadges().blockedWhen {
            LauncherSettingsPage.animationsOff(it) ?: LauncherSettingsPage.phoneAnimationsOff(it)
        }
    )

    private fun place(): List<SettingItem> = listOf(
        rows.choice(
            R.string.badge_position, BadgePosition.entries,
            { it.badge.badgePosition }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.badgePosition, it) }.waitsForBadges(),
        SettingItem.Toggle(
            R.string.badge_on_corner,
            get = { it.badge.badgeOnCorner },
            set = { viewModel.set(Pref.badgeOnCorner, it) },
            subtitle = R.string.badge_on_corner_summary
        ).waitsForBadges()
    )

    private fun noNumber(prefs: LauncherPrefs) =
        dependsOn(R.string.badge_style, BadgeStyle.effective(prefs) != BadgeStyle.NUMERIC)

    private fun percent(value: Int): String = context.getString(R.string.opacity_percent, value)

    companion object {
        val TITLE = R.string.group_badges

        private const val WHOLE = 100f
        private const val SIZE_MIN = 60
        private const val SIZE_MAX = 160
    }
}
