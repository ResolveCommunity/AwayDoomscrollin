package com.resolvecommunity.awaydoomscrollin

/**
 * Instagram's floating tab bar (seen on Instagram 457, Galaxy S23, 2026-12-01).
 *
 * The bar is no longer a full-width strip glued to the bottom. It is a rounded,
 * translucent pill inset from the screen edges, and the feed scrolls around
 * and under it. Its `tab_bar` node still reports the old full-width strip
 * ([0,2103][1080,2340]), so a curtain that ends at that top left a band above
 * the pill, both sides of it and the gap below it uncovered: the feed (and the
 * "watch more Reels" row and a playing video's sound icon) showed there.
 *
 * Measured pixel by pixel on the S23 (1080 x 2340, 480 dpi, density 3.0):
 * tabs [72,2139]-[1008,2283], pill [48,2127]-[1032,2295], i.e. the pill
 * reaches 8 dp beyond the tabs sideways and 4 dp above and below them.
 */
internal object InstagramFloatingTabBar {
    /** How far the pill reaches beyond its tabs, in dp. */
    const val PILL_SIDE_DP = 8f
    const val PILL_VERTICAL_DP = 4f

    /** A bar whose tabs stay at least this far (dp) from both bar edges floats. */
    const val FLOATING_INSET_DP = 16f

    /**
     * The pill when [tabs] (the union of the five tab cells) sit inset inside
     * [bar] on both sides; null for the classic edge-to-edge bar or a bad
     * sample. The pill never leaves the bar.
     */
    fun pill(
        bar: InstagramGeometrySample,
        tabs: InstagramGeometrySample,
        density: Float
    ): InstagramGeometrySample? {
        if (tabs.right <= tabs.left || tabs.bottom <= tabs.top) return null
        if (tabs.left < bar.left || tabs.right > bar.right ||
            tabs.top < bar.top || tabs.bottom > bar.bottom) return null
        val inset = (FLOATING_INSET_DP * density).toInt()
        if (tabs.left - bar.left < inset || bar.right - tabs.right < inset) return null
        val side = Math.round(PILL_SIDE_DP * density)
        val vertical = Math.round(PILL_VERTICAL_DP * density)
        return InstagramGeometrySample(
            left = (tabs.left - side).coerceAtLeast(bar.left),
            top = (tabs.top - vertical).coerceAtLeast(bar.top),
            right = (tabs.right + side).coerceAtMost(bar.right),
            bottom = (tabs.bottom + vertical).coerceAtMost(bar.bottom)
        )
    }

    /**
     * The pill is a stadium: its ends are half circles (S23: a 168 px tall pill
     * whose left edge follows a circle of radius 84 px centred at its middle).
     * The four corners of its rectangle outside that shape show the feed, so
     * they are painted over by a window that lets touches through.
     */
    fun cornerRadius(pill: InstagramGeometrySample): Float =
        (pill.bottom - pill.top).coerceAtLeast(0) / 2f

    /** The mounted curtain plus the pieces that frame the pill. */
    data class Cover(
        val curtain: InstagramGeometrySample,
        val pieces: List<InstagramGeometrySample>
    )

    /**
     * A feed curtain that ends at the old bar top ([barTop], within
     * [tolerance]) reaches down to the pill instead, and three pieces cover the
     * left side, the right side and the gap below the pill down to
     * [screenBottom]. The pill itself stays uncovered so its tabs stay
     * reachable. Any other curtain (a different bottom, a pill outside it) is
     * returned unchanged without pieces: protection never shrinks.
     */
    fun cover(
        curtain: InstagramGeometrySample,
        barTop: Int,
        pill: InstagramGeometrySample,
        screenBottom: Int,
        tolerance: Int
    ): Cover {
        val unchanged = Cover(curtain, emptyList())
        if (kotlin.math.abs(curtain.bottom - barTop) > tolerance) return unchanged
        if (pill.top < curtain.bottom - tolerance || pill.bottom > screenBottom) return unchanged
        if (pill.left < curtain.left || pill.right > curtain.right) return unchanged
        val extended = curtain.copy(bottom = maxOf(curtain.bottom, pill.top))
        val pieces = listOf(
            InstagramGeometrySample(curtain.left, extended.bottom, pill.left, screenBottom),
            InstagramGeometrySample(pill.right, extended.bottom, curtain.right, screenBottom),
            InstagramGeometrySample(pill.left, pill.bottom, pill.right, screenBottom)
        ).filter { it.right > it.left && it.bottom > it.top }
        return Cover(extended, pieces)
    }
}
