package com.jwlei.nebula.onboarding

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.HomeRole
import com.jwlei.nebula.NebulaDeviceAdmin
import com.jwlei.nebula.R
import com.jwlei.nebula.appGraph
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.databinding.ActivityUpdateGuideBinding
import com.jwlei.nebula.databinding.ItemUpdateGuideStepBinding
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PermissionPrompts
import com.jwlei.nebula.ui.PillToast
import com.jwlei.nebula.ui.PressScale
import com.jwlei.nebula.ui.SpokenRole
import com.jwlei.nebula.ui.WideScreen
import com.jwlei.nebula.ui.theme.AccentTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: "Finish updating", once after the update that renamed Nebula's
// classes (UpdateGuide). One page in the first run's look: what happened, the
// steps this phone needs with the ones done ticked, and the white button for
// the next of them. Each step is read off the phone whenever the page comes
// back in view, so one done in Android's settings is ticked on the way back.
class UpdateGuideActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUpdateGuideBinding
    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph) }
    private val homeAsk = HomeAsk()
    private var state: UpdateGuideState? = null
    private val rows = mutableMapOf<UpdateGuide.Step, ItemUpdateGuideStepBinding>()

    private val requestHomeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (homeAsk.wasDeclined(this)) UpdateGuideEntry.askedForHome = false
        refresh()
    }

    // A step's name, what it is for, and what the white button says for it.
    private class Look(
        @DrawableRes val icon: Int,
        @StringRes val title: Int,
        @StringRes val use: Int,
        @StringRes val button: Int
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AccentTheme.apply(this, viewModel.state.value.prefs)
        binding = ActivityUpdateGuideBinding.inflate(layoutInflater)
        setContentView(binding.root)
        homeAsk.restore(savedInstanceState)
        darkEdgeToEdge(binding.root)
        PressScale.attach(binding.updateGuideNext)
        listOf(binding.updateGuideNext, binding.updateGuideLater).forEach(SpokenRole::button)
        binding.updateGuideNext.setOnClickListener { next()?.let(::run) ?: leave() }
        binding.updateGuideLater.setOnClickListener { leave() }
        onBackPressedDispatcher.addCallback(this) { leave() }
        lifecycleScope.launch {
            val kept = UpdateGuide.decode(viewModel.updateGuide()) ?: return@launch finish()
            state = kept
            kept.steps.forEach(::addRow)
            refresh()
            viewModel.state.collect { if (it.loaded) binding.tellOfWidgets(kept.widgets, it.model) }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        homeAsk.save(outState)
    }

    private fun next(): UpdateGuide.Step? = state?.steps?.firstOrNull { !UpdateGuideGate.isDone(this, it) }

    private fun run(step: UpdateGuide.Step) {
        when (step) {
            UpdateGuide.Step.HOME -> askForHome()
            UpdateGuide.Step.NOTIFICATIONS -> PermissionPrompts.openNotificationAccess(this)
            UpdateGuide.Step.ACCESSIBILITY -> PermissionPrompts.explainAccessibility(this, withRestrictedHelp = false)
            UpdateGuide.Step.DEVICE_ADMIN -> NebulaDeviceAdmin.ask(this)
        }
    }

    private fun askForHome() {
        val request = (if (HomeRole.isHeldButUnset(this)) HomeRole.chooserIntent() else homeAsk.request(this)) ?: return
        UpdateGuideEntry.askedForHome = true
        runLogged("ask for home role") { requestHomeRole.launch(request) }
            .onFailure { UpdateGuideEntry.askedForHome = false }
    }

    private fun addRow(step: UpdateGuide.Step) {
        val look = LOOKS.getValue(step)
        val row = ItemUpdateGuideStepBinding.inflate(layoutInflater, binding.updateGuideSteps, true)
        // In code: the layout attribute is read only from Android 12.
        row.root.clipToOutline = true
        row.stepIcon.setImageResource(look.icon)
        row.stepTitle.setText(look.title)
        // Spoken without the soft hyphens a long word can have.
        row.stepTitle.contentDescription = getString(look.title).replace(SOFT_HYPHEN, "")
        row.stepUse.setText(look.use)
        row.stepRow.setOnClickListener { run(step) }
        row.stepLink.setOnClickListener { PermissionPrompts.explainRestricted(this) }
        listOf(row.stepRow, row.stepLink).forEach(SpokenRole::button)
        if (step == UpdateGuide.Step.HOME) homeAsk.bind(row.stepNote)
        rows[step] = row
    }

    private fun refresh() {
        if (state == null) return
        rows.forEach { (step, row) -> show(row, UpdateGuideGate.isDone(this, step)) }
        val blocked = UpdateGuide.restrictedHelpUnder(rows.keys.filterNot { UpdateGuideGate.isDone(this, it) })
        val restricted = PermissionPrompts.mayBeRestricted(this)
        rows.forEach { (step, row) -> row.stepLink.isVisible = restricted && step == blocked }
        val next = next()
        binding.updateGuideTitle.setText(
            if (next == null) R.string.update_guide_done_title else R.string.update_guide_title
        )
        binding.updateGuideSummary.setText(
            if (next == null) R.string.update_guide_done_summary else R.string.update_guide_summary
        )
        binding.updateGuideNext.setText(next?.let { LOOKS.getValue(it).button } ?: R.string.onboarding_done_rerun)
        binding.updateGuideLater.isInvisible = next == null
    }

    private fun show(row: ItemUpdateGuideStepBinding, done: Boolean) {
        row.stepMark.isSelected = done
        row.stepMark.setImageResource(if (done) R.drawable.ic_check else 0)
        row.stepRow.isClickable = !done
        if (done) row.stepNote.isVisible = false
        if (row === rows[UpdateGuide.Step.HOME] && HomeRole.isHeldButUnset(this)) {
            row.stepNote.setText(R.string.update_guide_home_chooser)
            row.stepNote.isVisible = true
        }
        ViewCompat.setStateDescription(
            row.stepRow, getString(if (done) R.string.onboarding_done_rerun else R.string.update_guide_to_do)
        )
    }

    // Done with every step ticked; else put off, for the card in Settings.
    private fun leave() {
        val left = state
        val done = next() == null
        UpdateGuideEntry.askedForHome = false
        lifecycleScope.launch {
            if (left != null) {
                val kept = if (done) UpdateGuide.FINISHED else UpdateGuide.encode(left.copy(later = true))
                withContext(NonCancellable) { viewModel.keepUpdateGuide(kept) }
            }
            if (!done) {
                PillToast.makeText(applicationContext, R.string.update_guide_later_where, Toast.LENGTH_LONG).show()
            }
            finish()
        }
    }

    private companion object {
        const val SOFT_HYPHEN = "\u00AD"
        val LOOKS = mapOf(
            UpdateGuide.Step.HOME to Look(
                R.drawable.ic_settings_default, R.string.update_guide_home, R.string.update_guide_home_use,
                R.string.update_guide_home_button
            ),
            UpdateGuide.Step.NOTIFICATIONS to Look(
                R.drawable.ic_menu_notification, R.string.update_guide_notifications,
                R.string.update_guide_notifications_use, R.string.update_guide_notifications_button
            ),
            UpdateGuide.Step.ACCESSIBILITY to Look(
                R.drawable.ic_settings_gestures, R.string.update_guide_accessibility,
                R.string.update_guide_accessibility_use, R.string.update_guide_accessibility_button
            ),
            UpdateGuide.Step.DEVICE_ADMIN to Look(
                R.drawable.ic_menu_lock, R.string.update_guide_device_admin,
                R.string.update_guide_device_admin_use, R.string.update_guide_device_admin_button
            )
        )
    }
}

// Edge to edge on the dark page, as the first run's (OnboardingActivity).
private fun AppCompatActivity.darkEdgeToEdge(root: View) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.attributes = window.attributes.apply {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
    @Suppress("DEPRECATION")
    window.statusBarColor = Color.TRANSPARENT
    @Suppress("DEPRECATION")
    window.navigationBarColor = Color.TRANSPARENT
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    WindowCompat.getInsetsController(window, root).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val width = view.resources.displayMetrics.widthPixels - bars.left - bars.right
        val gutter = WideScreen.gutterPx(view.context, width)
        view.setPadding(bars.left + gutter, bars.top, bars.right + gutter, bars.bottom)
        insets
    }
}

private fun ActivityUpdateGuideBinding.tellOfWidgets(kept: UpdateGuide.OwnWidgets, model: LauncherModel) {
    val text = when (UpdateGuide.widgetsNow(kept, UpdateGuideGate.ownWidgets(root.context, model))) {
        UpdateGuide.OwnWidgets.NONE -> null
        UpdateGuide.OwnWidgets.RESTORED -> R.string.update_guide_widgets_restored
        UpdateGuide.OwnWidgets.WAITING -> R.string.update_guide_widgets_waiting
    }
    updateGuideWidgets.isVisible = text != null
    text?.let(updateGuideWidgets::setText)
}
