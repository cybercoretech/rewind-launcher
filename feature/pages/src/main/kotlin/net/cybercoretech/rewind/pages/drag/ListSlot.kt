package net.cybercoretech.rewind.pages.drag

/**
 * The insertion index for a finger at [y] over [rows] (each row's top..bottom, in list order): the top half of a row
 * (its middle included) goes before it, the bottom half after it; above the first row is 0, below the last the end.
 */
internal fun slotAt(y: Float, rows: List<ClosedFloatingPointRange<Float>>): Int {
    rows.forEachIndexed { i, r -> if (y <= (r.start + r.endInclusive) / 2f) return i }
    return rows.size
}
