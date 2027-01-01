package com.jwlei.nebula.data

import com.jwlei.nebula.modes.homePiece
import kotlinx.serialization.Serializable

// Nebula: one widget of a stack, several in one spot on the home screen. With
// no id it waits to be bound again (a restored backup), as a widget alone does.
@Serializable
data class StackedWidget(
    val appWidgetId: Int? = null,
    val provider: String? = null,
    val label: String = "",
    // Its provider's profile, as LauncherItem.userSerial.
    val userSerial: Long = 0L
)

// A stack is one widget item: its first widget in the item's own fields, the
// rest in LauncherItem.stacked. So a stack moves, resizes and comes back with
// Undo as a widget does. All that keeps track of widget ids must ask here:
// the orphan sweep deletes any id it isn't told of.
object WidgetStacks {

    const val MAX = 4

    // A widget alone is a stack of one. Empty for anything but a widget.
    fun of(item: LauncherItem): List<StackedWidget> =
        if (item.itemType != ItemType.WIDGET || item.homePiece != null) {
            emptyList()
        } else {
            listOf(StackedWidget(item.appWidgetId, item.widgetProvider, item.label, item.userSerial)) + item.stacked
        }

    fun ids(item: LauncherItem): List<Int> = of(item).mapNotNull { it.appWidgetId }

    // Drawn as a stack: more than one widget, or placed as a Widget stack.
    fun isStack(item: LauncherItem): Boolean = of(item).size > 1 || (item.stackStyle != null && of(item).isNotEmpty())

    fun style(item: LauncherItem): StackStyle = item.stackStyle ?: StackStyle()

    // The item with these in it. As it was with none: an empty one is removed,
    // not stored.
    fun with(item: LauncherItem, widgets: List<StackedWidget>): LauncherItem {
        val first = widgets.firstOrNull() ?: return item
        return item.copy(
            appWidgetId = first.appWidgetId, widgetProvider = first.provider,
            label = first.label, userSerial = first.userSerial, stacked = widgets.drop(1).take(MAX - 1)
        )
    }

    // The item as if the widget at that place were its only one, for a menu
    // that is about the one showing.
    fun only(item: LauncherItem, index: Int): LauncherItem =
        of(item).getOrNull(index)?.let { with(item, listOf(it)) } ?: item

    // Those widgets in that order. Only the ones there now: none is lost or
    // comes back for being in the order or not, as one added meanwhile, which
    // goes last.
    fun ordered(now: List<StackedWidget>, order: List<StackedWidget>): List<StackedWidget> =
        now.sortedBy { widget -> order.indexOf(widget).takeIf { it >= 0 } ?: order.size }

    fun edited(
        model: LauncherModel, itemId: String, edit: (List<StackedWidget>) -> List<StackedWidget>
    ): LauncherModel = model.copy(
        items = model.items.map { if (it.id == itemId) with(it, edit(of(it))) else it }
    )

    // An uninstalled app's widgets leave the stacks they share with others.
    // An item with none left stays as it was, for PackageRemoval to take.
    // inProfile: whether a widget's profile (its userSerial) lost the app.
    fun withoutPackage(model: LauncherModel, packageName: String, inProfile: (Long) -> Boolean): LauncherModel {
        if (model.items.none { it.stacked.isNotEmpty() }) return model
        val items = model.items.map { item ->
            with(
                item,
                of(item).filterNot { it.provider?.substringBefore('/') == packageName && inProfile(it.userSerial) }
            )
        }
        return if (items == model.items) model else model.copy(items = items)
    }
}
