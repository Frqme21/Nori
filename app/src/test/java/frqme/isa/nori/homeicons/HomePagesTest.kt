package frqme.isa.nori.homeicons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePagesTest {
    @Test
    fun oldAndOutOfRangePageCountsFallBackSafely() {
        assertEquals(1, normalizeHomePageCount(0))
        assertEquals(4, normalizeHomePageCount(4))
        assertEquals(8, normalizeHomePageCount(99))
        assertEquals(0, normalizeHomePage(-2, 3))
        assertEquals(2, normalizeHomePage(9, 3))
    }

    @Test
    fun horizontalSwipeMovesOnePageOnlyWhenCommitted() {
        assertNull(resolveHomePageSwipe(40f, 80f, 0, 3))
        assertEquals(1, resolveHomePageSwipe(-120f, 80f, 0, 3))
        assertEquals(0, resolveHomePageSwipe(120f, 80f, 1, 3))
        assertNull(resolveHomePageSwipe(-120f, 80f, 2, 3))
        assertNull(resolveHomePageSwipe(120f, 80f, 0, 3))
    }

    @Test
    fun itemsOnDifferentPagesDoNotBlockEachOther() {
        val first = HomeIconItem(packageName = "com.example.one", column = 0, row = 0, page = 0)
        val otherPage = HomeIconItem(packageName = "com.example.two", column = 0, row = 0, page = 1)
        assertTrue(fits(first, listOf(otherPage)))
    }
}
