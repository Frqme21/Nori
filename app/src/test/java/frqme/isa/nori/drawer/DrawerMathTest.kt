package frqme.isa.nori.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrawerMathTest {
    @Test
    fun evaluatesRequestedForms() {
        assertEquals("25", evaluateDrawerMath("5*5")?.value)
        assertEquals("25", evaluateDrawerMath("= 5*5")?.value)
        assertEquals("32", evaluateDrawerMath("128 / 4")?.value)
        assertEquals("60", evaluateDrawerMath("(12 + 8) * 3")?.value)
        assertEquals("9", evaluateDrawerMath("7+2")?.value)
    }

    @Test
    fun ignoresOrdinaryAppSearches() {
        assertNull(evaluateDrawerMath("camera"))
        assertNull(evaluateDrawerMath("5 / 0"))
    }
}
