package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: the person's own home page and dock for a picture of them
// (HomePreviewView): that page as the first one, each item under the name it
// shows there, and its icon by its id. Renders, so off the main thread.
internal class HomePageSample private constructor(val model: LauncherModel, val icons: Map<String, Drawable>) {

    companion object {
        fun of(context: Context, viewModel: LauncherViewModel): HomePageSample {
            val model = viewModel.state.value.model
            val samples = ItemSamples(context, viewModel)
            val icons = HashMap<String, Drawable>()
            val items = model.items
                .filter {
                    it.container == ContainerType.DOCK ||
                        it.container == ContainerType.WORKSPACE && it.page == model.defaultPage
                }
                .map { item ->
                    val placed = if (item.container == ContainerType.WORKSPACE) item.copy(page = 0) else item
                    if (item.itemType == ItemType.WIDGET) return@map placed
                    val (label, icon) = samples.of(item)
                    icon?.let { icons[item.id] = it }
                    placed.copy(label = label)
                }
            return HomePageSample(model.copy(items = items), icons)
        }
    }
}
