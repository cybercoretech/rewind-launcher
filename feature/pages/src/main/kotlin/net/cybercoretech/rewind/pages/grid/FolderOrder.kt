package net.cybercoretech.rewind.pages.grid

import java.text.Collator
import net.cybercoretech.rewind.catalog.AppEntry

/** The folder's apps as shown: their saved order, or A–Z by label (case and accents ignored) when [sortAz]. */
internal fun List<AppEntry>.inFolderOrder(sortAz: Boolean): List<AppEntry> {
    if (!sortAz) return this
    val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    return sortedWith { a, b -> collator.compare(a.label, b.label) }
}
