package app.gridlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UtilitiesTest {
    private data class App(val pkg: String, val label: String, val primary: Boolean = true, val system: Boolean = false)

    private fun pick(keywords: List<String>, packages: List<String>, apps: List<App>) =
        Utilities.pickBy(keywords, packages, apps, App::pkg, App::label, App::primary, App::system)

    @Test
    fun prefersTheDefaultPackageInOrder() {
        val apps = listOf(App("com.other.camera", "Open Camera"), App("com.android.camera", "Camera"))
        assertEquals("com.android.camera", pick(listOf("camera"), listOf("com.android.camera", "com.other.camera"), apps)?.pkg)
    }

    @Test
    fun prefersThePersonalProfileOverWork() {
        val apps = listOf(App("com.android.contacts", "Contacts", primary = false), App("com.android.contacts", "Contacts"))
        assertEquals(true, pick(listOf("contacts"), listOf("com.android.contacts"), apps)?.primary)
    }

    @Test
    fun fallsBackToALabelMatchPreferringSystemApps() {
        val apps = listOf(App("com.store.calc", "Calculator"), App("com.oem.calc", "calculator", system = true))
        assertEquals("com.oem.calc", pick(listOf("calculator"), emptyList(), apps)?.pkg)
    }

    @Test
    fun skipsPackagesThatAreNotInstalledAndLabelsThatOnlyContainTheWord() {
        val apps = listOf(App("com.fancy", "Calculator Pro"))
        assertNull(pick(listOf("calculator"), listOf("com.gone"), apps))
    }

    @Test
    fun everyUtilityHasAUniqueId() {
        assertEquals(Utilities.ALL.size, Utilities.ALL.map { it.id }.toSet().size)
    }
}
