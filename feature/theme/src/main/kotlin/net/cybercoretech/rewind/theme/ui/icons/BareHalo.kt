package net.cybercoretech.rewind.theme.ui.icons

import net.cybercoretech.rewind.theme.BARE_MIN_MEAN
import net.cybercoretech.rewind.theme.Contrast

/** A pixel at or above this alpha counts as part of the drawing for the halo. */
private const val SOLID = 0x80

/** The halo's opacity: nearly solid, so the drawing's edge is crisp against it. */
private const val HALO_ALPHA = 0xE6

/**
 * True when a bare picture (ARGB [px]) is too dark to read on the List page's [dark] backdrop: its pixels' contrast,
 * weighted by their alpha, averages under [BARE_MIN_MEAN]. Only the dark side is judged because the halo is light
 * (the pack's text colour) and can only help there. An empty picture needs nothing.
 */
internal fun needsHalo(px: IntArray, dark: Int): Boolean {
    var weight = 0.0
    var sum = 0.0
    for (p in px) {
        val a = (p ushr 24) / 255.0
        if (a == 0.0) continue
        weight += a
        sum += a * Contrast.ratio(p and 0xFFFFFF, dark)
    }
    return weight > 0 && sum / weight < BARE_MIN_MEAN
}

/**
 * [px] ([w] x [h]) with a [radius]-pixel ring of [colour] around its drawing, under it: clear pixels within [radius]
 * (a disc) of a solid one take [colour] at [HALO_ALPHA]; the drawing itself is untouched.
 */
internal fun withHalo(px: IntArray, w: Int, h: Int, colour: Int, radius: Int): IntArray {
    val out = px.copyOf()
    val ring = (HALO_ALPHA shl 24) or (colour and 0xFFFFFF)
    val r2 = radius * radius
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        if ((px[i] ushr 24) != 0) continue
        var near = false
        loop@ for (dy in -radius..radius) for (dx in -radius..radius) {
            if (dx * dx + dy * dy > r2 + radius) continue
            val nx = x + dx
            val ny = y + dy
            if (nx in 0 until w && ny in 0 until h && (px[ny * w + nx] ushr 24) >= SOLID) { near = true; break@loop }
        }
        if (near) out[i] = ring
    }
    return out
}
