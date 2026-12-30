package com.jwlei.nebula.ui.settings

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemSettingWhatsNewBinding
import com.jwlei.nebula.onboarding.UpdateGuide
import com.jwlei.nebula.onboarding.UpdateGuideActivity
import com.jwlei.nebula.onboarding.UpdateGuideGate
import com.jwlei.nebula.ui.LauncherViewModel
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
) : OwnRow() {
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

    override val viewType: Int = UPDATE_GUIDE
    override val inCard: Boolean = false

    override fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder =
        Holder(ItemSettingWhatsNewBinding.inflate(inflater, parent, false))

    override fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs) = (holder as Holder).bind(this)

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
