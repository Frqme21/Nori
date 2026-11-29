package frqme.isa.nori.homeicons

import kotlin.math.abs

/** Home pages are additive: old layouts have no page key and load as page 0. */
const val MIN_HOME_PAGES = 1
const val MAX_HOME_PAGES = 8

fun normalizeHomePageCount(value: Int): Int = value.coerceIn(MIN_HOME_PAGES, MAX_HOME_PAGES)

fun normalizeHomePage(page: Int, pageCount: Int = MAX_HOME_PAGES): Int =
    page.coerceIn(0, normalizeHomePageCount(pageCount) - 1)

/**
 * Resolve one horizontal home swipe. A leftward drag advances a page, a
 * rightward drag goes back. Returns null when the drag is too short or already
 * at the first/last page.
 */
fun resolveHomePageSwipe(
    totalDx: Float,
    thresholdPx: Float,
    startPage: Int,
    pageCount: Int,
): Int? {
    if (thresholdPx <= 0f || abs(totalDx) < thresholdPx) return null
    val count = normalizeHomePageCount(pageCount)
    val current = normalizeHomePage(startPage, count)
    val target = current + if (totalDx < 0f) 1 else -1
    return target.takeIf { it in 0 until count }
}
