package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.Intent
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ItemSettingWhatsNewBinding
import com.supernova.launcher.onboarding.UpdateGuide
import com.supernova.launcher.onboarding.UpdateGuideActivity
import com.supernova.launcher.onboarding.UpdateGuideGate
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Nebula: first on Settings' main list while the "Finish updating" guide has
// steps left (UpdateGuide), and the way back into it. The What's new card,
// outlined as a warning, and dismissed the same way: for good. What was left is
// then said where it always is, by Default launcher and the rows that need an
// access.
class UpdateGuideCard(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val scope: CoroutineScope,
    // It came, went or counts another number: the list is to look again.
    private val onChanged: () -> Unit
) : SettingItem() {
    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { stepsLeft > 0 }

    private var stepsLeft = 0

    // Whenever Settings comes in view: a step may have been done since.
    fun refresh() {
        scope.launch {
            val state = UpdateGuideGate.pending(context, viewModel)
            show(UpdateGuide.stepsLeft(state) { UpdateGuideGate.isDone(context, it) })
        }
    }

    private fun show(left: Int) {
        if (left == stepsLeft) return
        stepsLeft = left
        onChanged()
    }

    private fun dismiss() {
        show(0)
        scope.launch { viewModel.keepUpdateGuide(UpdateGuide.FINISHED) }
    }

    class Holder(private val binding: ItemSettingWhatsNewBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: UpdateGuideCard) {
            val context = binding.root.context
            binding.whatsNewCard.setBackgroundResource(R.drawable.bg_update_guide_card)
            binding.whatsNewCardTitle.setText(R.string.update_guide_card_title)
            binding.whatsNewCardHint.text = context.resources
                .getQuantityString(R.plurals.update_guide_steps_left, item.stepsLeft, item.stepsLeft)
            binding.whatsNewCard.setOnClickListener {
                context.startActivity(Intent(context, UpdateGuideActivity::class.java))
            }
            binding.whatsNewDismiss.setOnClickListener { item.dismiss() }
        }
    }
}
