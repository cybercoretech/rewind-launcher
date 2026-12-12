package net.cybercoretech.rewind.pages.drag

/**
 * Turns a dragging finger held near the left or right edge into page flips: within [edgePx] of an edge for [holdMs]
 * fires once, then the hold starts over (so holding keeps flipping, one page per [holdMs]). Leaving the zone resets.
 */
internal class EdgeFlipTimer(private val edgePx: Float, private val holdMs: Long = 600L) {
    private var side = 0
    private var since = 0L

    /** -1 (flip back), +1 (flip forward) or 0, for the finger at [x] on a pager [width] wide at time [nowMs]. */
    fun update(x: Float, width: Float, nowMs: Long, canBack: Boolean, canForward: Boolean): Int {
        val now = when {
            x <= edgePx && canBack -> -1
            x >= width - edgePx && canForward -> 1
            else -> 0
        }
        if (now != side) {
            side = now
            since = nowMs
            return 0
        }
        if (side == 0 || nowMs - since < holdMs) return 0
        since = nowMs
        return side
    }

    fun reset() {
        side = 0
        since = 0L
    }
}
