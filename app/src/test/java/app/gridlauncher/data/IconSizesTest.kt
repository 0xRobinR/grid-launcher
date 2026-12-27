package app.gridlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class IconSizesTest {
    @Test
    fun clampsAndSnapsToSteps() {
        assertEquals(50, IconSizes.clamp(10))
        assertEquals(160, IconSizes.clamp(400))
        assertEquals(120, IconSizes.clamp(117))
        assertEquals(110, IconSizes.clamp(113))
    }

    @Test
    fun defaultSizeIsNotStored() {
        val sized = IconSizes.set(emptyMap(), "a", 130)
        assertEquals(mapOf("a" to 130), sized)
        assertEquals(emptyMap<String, Int>(), IconSizes.set(sized, "a", 100))
        assertEquals(100, IconSizes.of(emptyMap(), "b"))
    }

    @Test
    fun scaledSizeNeverOutgrowsTheCell() {
        assertEquals(72f, IconSizes.scaled(60f, 120), 0.01f)
        assertEquals(80f, IconSizes.scaled(60f, 160, maxDp = 80f), 0.01f)
        assertEquals(30f, IconSizes.scaled(60f, 50), 0.01f)
    }
}
