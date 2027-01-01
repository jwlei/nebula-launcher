package com.jwlei.nebula.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.theme.ContrastRatio
import com.jwlei.nebula.ui.theme.Styles
import kotlin.math.roundToInt

// Nebula: the parts of the drawer's list with an icon in the letter column
// (DrawerLetters.marks): the folders above or below the apps, those just
// installed (DrawerLetterList.isNew), and the private space at the end.
// spoken: what a screen reader calls it, and its heading in the list.
internal enum class SectionMark(@DrawableRes val icon: Int, @StringRes val spoken: Int) {
    FOLDERS(R.drawable.ic_folder, R.string.group_folders_header),
    NEW(R.drawable.ic_section_new, R.string.drawer_new),
    PRIVATE(R.drawable.ic_padlock, R.string.action_private_space)
}

// The fast scrollbar's arithmetic, apart from the view: the list's letter
// sections, and where the thumb sits for the list.
internal object FastScrollMath {

    // A letter the name-sorted list reaches, from the adapter position of
    // its first item. Nebula: or, with a mark, a part of the list no letter
    // stands for, which the letter column draws as an icon; its label is then
    // the mark's name.
    data class Section(val label: String, val position: Int, val mark: SectionMark? = null) {
        constructor(mark: SectionMark, position: Int) : this(mark.name, position, mark)
    }

    // Nebula: the letter in the bubble beside the finger, on the bubble's
    // colour: white, or dark on one too pale for white to be read.
    fun bubbleInk(bubble: Int): Int = ContrastRatio.readable(WHITE, bubble, dark = Styles.DARK_TEXT)

    private const val WHITE = -1

    // `labels` is the list's name-sorted run as (position, the name's
    // letter: LabelSections), in list order. Each letter starts a section
    // where it first appears.
    fun sections(labels: List<Pair<Int, String>>): List<Section> {
        val sections = mutableListOf<Section>()
        for ((position, label) in labels) {
            if (sections.lastOrNull()?.label != label) sections += Section(label, position)
        }
        return sections
    }

    // A name's letter where the alphabet has none for it: its first letter
    // as it is, and "#" for a digit or a symbol.
    fun plainLabel(name: String): String {
        val initial = name.trimStart().firstOrNull() ?: return "#"
        return if (initial.isLetter()) initial.uppercaseChar().toString() else "#"
    }

    // The letter for the list at `position`: the section the item is in.
    // Above the first letter (the frequent row, folders shown first) it is
    // the first letter; a list not sorted by name has none.
    fun label(position: Int, sections: List<Section>): String? =
        (sections.lastOrNull { it.position <= position } ?: sections.firstOrNull())?.label

    // Nebula: the sections with one of these items in them, by label; an item
    // above the first section is in none.
    fun holding(items: List<Int>, sections: List<Section>): Set<String> =
        items.mapNotNullTo(HashSet()) { at -> sections.lastOrNull { it.position <= at }?.label }

    // Nebula: where a section's items end: at the next one's first, and the
    // last one's with the list, or at the private space after it, which is a
    // section itself only while it has an icon in the letter column.
    // privateSpace: where that starts, -1 for nowhere.
    fun end(section: Section, sections: List<Section>, privateSpace: Int, itemCount: Int): Int =
        sections.getOrNull(sections.indexOf(section) + 1)?.position
            ?: privateSpace.takeIf { it > section.position }
            ?: itemCount

    // Nebula: the items of a section's letter: its own, and those of every other
    // with the same one, as an order dragged by hand has a letter in many places.
    fun itemsOf(section: Section, sections: List<Section>, privateSpace: Int, itemCount: Int): List<IntRange> =
        sections.filter { it.label == section.label }
            .map { it.position until end(it, sections, privateSpace, itemCount) }

    // Where a thumb dragged `progress` (0 to 1) down the track takes the
    // list when every letter gets the same length of track: the letter's
    // index, and the offset between the letter's start and the next one's,
    // as far as the drag is into its share. `starts` are the letters'
    // offsets down the list, in order; the first counts from the top and
    // the last runs to the end. By rows instead, a letter of one app had a
    // few pixels of track, and a quick drag passed it without showing it.
    fun sectionTarget(progress: Float, starts: IntArray, scrollable: Int): IntArray {
        val count = starts.size
        if (count == 0) return intArrayOf(-1, (progress * scrollable).roundToInt())
        val along = progress.coerceIn(0f, 1f) * count
        val index = along.toInt().coerceAtMost(count - 1)
        val from = if (index == 0) 0 else starts[index].coerceIn(0, scrollable)
        val to = if (index + 1 < count) starts[index + 1].coerceIn(from, scrollable) else scrollable
        return intArrayOf(index, from + ((along - index).coerceIn(0f, 1f) * (to - from)).roundToInt())
    }

    // The thumb's top on a track `span` long (its length less the thumb's),
    // for a list scrolled `offset` of the `scrollable` it can scroll; null
    // when there is nothing to scroll.
    fun thumbOffset(offset: Int, scrollable: Int, span: Float): Float? {
        if (scrollable <= 0) return null
        return (offset.toFloat() / scrollable).coerceIn(0f, 1f) * span.coerceAtLeast(0f)
    }
}
