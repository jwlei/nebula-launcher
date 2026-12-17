package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.app.Activity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.databinding.ItemFavoriteBinding
import com.supernova.launcher.databinding.SheetFavoritesBinding
import com.supernova.launcher.ui.AppChecklist
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MoveActions
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets

// Nebula: the A-Z list's favorites: dragged into order, taken off,
// put in folders, widgets added and sized. Every change is kept as it is made.
class FavoritesSheet(
    private val activity: Activity,
    private val viewModel: LauncherViewModel,
    // Picks a widget, on the home screen: only that can host one.
    private val addWidget: (() -> Unit)? = null
) {

    private val apps = viewModel.visibleApps()
    private var favorites: List<Favorite> =
        HomeScreens.list(viewModel.state.value.prefs).favorites
            ?: Favorites.seed(LauncherModes.grid(viewModel.state.value.model))
    private val adapter = Rows()
    private val reorder = ItemTouchHelper(Reorder())
    private lateinit var binding: SheetFavoritesBinding

    fun show() {
        val colors = SettingsContext.of(activity, viewModel.state.value.prefs)
        binding = SheetFavoritesBinding.inflate(LayoutInflater.from(colors))
        binding.favoritesList.layoutManager = LinearLayoutManager(activity)
        binding.favoritesList.adapter = adapter
        reorder.attachToRecyclerView(binding.favoritesList)
        binding.favoritesPick.setOnClickListener { pickApps() }
        binding.favoritesFolder.setOnClickListener { editFolder(null) }
        showEmpty()
        val sheet = Sheets.open(colors)
        binding.favoritesWidget.setOnClickListener {
            if (addWidget == null) {
                Toast.makeText(activity, R.string.list_widget_where, Toast.LENGTH_LONG).show()
            } else {
                sheet.dismiss()
                addWidget()
            }
        }
        sheet.setContentView(binding.root)
        sheet.show()
    }

    private fun showEmpty() {
        binding.favoritesEmpty.isVisible = favorites.isEmpty()
    }

    @SuppressLint("NotifyDataSetChanged") // A picker can change every row.
    private fun change(now: List<Favorite>) {
        keep(now)
        adapter.notifyDataSetChanged()
    }

    private fun keep(now: List<Favorite>) {
        favorites = now
        FavoriteStore.edit(viewModel) { now }
        showEmpty()
    }

    private fun checklist(ticked: (String) -> Boolean): AppChecklist<LaunchableApp> = AppChecklist(
        PickerLook.of(activity, viewModel.state.value.prefs),
        apps, apps.map { ticked(AppKeys.of(it)) }.toBooleanArray(),
        viewModel.appCatalog()::iconFor, LaunchableApp::label
    )

    private fun tickedKeys(ticks: BooleanArray): List<String> =
        apps.filterIndexed { index, _ -> ticks[index] }.map(AppKeys::of)

    private fun pickApps() {
        checklist { Favorites.has(favorites, it) }.show(activity.getString(R.string.list_favorites)) { ticks ->
            change(Favorites.picked(favorites, apps.map(AppKeys::of), tickedKeys(ticks)))
        }
    }

    // index: the folder's place, null for a new one.
    private fun editFolder(index: Int?) {
        val folder = index?.let(favorites::getOrNull)
        val held = folder?.apps.orEmpty()
        val name = folder?.folder ?: activity.getString(R.string.list_folder)
        checklist { it in held }.showRenamable(name) { ticks, typed ->
            val ticked = tickedKeys(ticks)
            // Those already in it keep their order.
            val members = held.filter { it in ticked } + ticked.filterNot { it in held }
            change(Favorites.withFolder(favorites, index, typed.ifEmpty { name }, members))
        }
    }

    private fun sizeWidget(index: Int) {
        val widget = favorites.getOrNull(index)?.widget ?: return
        val inGrid = HomeScreens.list(viewModel.state.value.prefs).favoriteGrid
        FavoriteWidgetSize.show(activity, widget, inGrid) { sized ->
            change(favorites.mapIndexed { i, old -> if (i == index) Favorite(widget = sized) else old })
        }
    }

    private class Holder(val row: ItemFavoriteBinding) : RecyclerView.ViewHolder(row.root)

    private inner class Rows : RecyclerView.Adapter<Holder>() {

        override fun getItemCount(): Int = favorites.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemFavoriteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        @SuppressLint("ClickableViewAccessibility") // The handle only starts the drag.
        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = holder.row
            val favorite = favorites[position]
            when {
                favorite.widget != null -> bindWidget(holder, favorite.widget)
                favorite.isFolder -> bindFolder(holder, favorite)
                else -> bindApp(row, favorite)
            }
            row.favoriteRemove.contentDescription =
                activity.getString(R.string.list_favorite_remove, row.favoriteName.text)
            row.favoriteRemove.setOnClickListener { remove(holder.bindingAdapterPosition) }
            row.favoriteHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) reorder.startDrag(holder)
                false
            }
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(row.favoriteHandle) { delta -> move(holder.bindingAdapterPosition, delta) }
        }

        private fun bindWidget(holder: Holder, widget: FavoriteWidget) =
            bindNamed(holder, R.drawable.ic_menu_widgets, widget.label, ::sizeWidget)

        private fun bindFolder(holder: Holder, favorite: Favorite) =
            bindNamed(holder, R.drawable.ic_folder, favorite.folder) { editFolder(it) }

        private fun bindNamed(holder: Holder, icon: Int, name: String, onTap: (Int) -> Unit) {
            holder.row.favoriteIcon.setImageResource(icon)
            holder.row.favoriteIcon.setColorFilter(holder.row.root.context.getColor(R.color.textSecondary))
            holder.row.favoriteName.text = name
            holder.row.root.setOnClickListener { onTap(holder.bindingAdapterPosition) }
        }

        private fun bindApp(row: ItemFavoriteBinding, favorite: Favorite) {
            val app = AppKeys.resolve(listOf(favorite.app), apps).firstOrNull()
            row.favoriteIcon.clearColorFilter()
            row.favoriteIcon.setImageDrawable(app?.let(viewModel.appCatalog()::iconFor))
            row.favoriteName.text = app?.label ?: activity.getString(R.string.list_favorite_gone)
            row.root.setOnClickListener(null)
            row.root.isClickable = false
        }

        private fun move(from: Int, delta: Int): Boolean {
            val to = from + delta
            if (from < 0 || to !in favorites.indices) return false
            keep(Favorites.moved(favorites, from, to))
            notifyItemMoved(from, to)
            return true
        }

        private fun remove(at: Int) {
            if (at < 0) return
            keep(Favorites.without(favorites, at))
            notifyItemRemoved(at)
        }
    }

    private inner class Reorder : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            if (from < 0 || to < 0) return false
            favorites = Favorites.moved(favorites, from, to)
            adapter.notifyItemMoved(from, to)
            return true
        }

        // Stored once, as the row is let go.
        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            keep(favorites)
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit
    }
}
