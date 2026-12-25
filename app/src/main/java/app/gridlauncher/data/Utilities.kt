package app.gridlauncher.data

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings

data class Utility(val id: String, val label: String, val keywords: List<String>, val intent: () -> Intent)

data class UtilityApp(val utility: Utility, val app: AppEntry)

object Utilities {
    private fun category(name: String): () -> Intent = { Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, name) }

    val ALL = listOf(
        Utility("phone", "Phone", listOf("phone", "dialer")) { Intent(Intent.ACTION_DIAL) },
        Utility("contacts", "Contacts", listOf("contacts", "people"), category(Intent.CATEGORY_APP_CONTACTS)),
        Utility("messages", "Messages", listOf("messages", "messaging", "sms"), category(Intent.CATEGORY_APP_MESSAGING)),
        Utility("camera", "Camera", listOf("camera")) { Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) },
        Utility("photos", "Photos", listOf("photos", "gallery"), category(Intent.CATEGORY_APP_GALLERY)),
        Utility("clock", "Clock", listOf("clock", "alarm")) { Intent(AlarmClock.ACTION_SHOW_ALARMS) },
        Utility("calendar", "Calendar", listOf("calendar"), category(Intent.CATEGORY_APP_CALENDAR)),
        Utility("calculator", "Calculator", listOf("calculator"), category(Intent.CATEGORY_APP_CALCULATOR)),
        Utility("files", "Files", listOf("files", "file manager", "my files"), category(Intent.CATEGORY_APP_FILES)),
        Utility("browser", "Browser", listOf("chrome", "browser", "internet"), category(Intent.CATEGORY_APP_BROWSER)),
        Utility("email", "Email", listOf("gmail", "email", "mail"), category(Intent.CATEGORY_APP_EMAIL)),
        Utility("maps", "Maps", listOf("maps"), category(Intent.CATEGORY_APP_MAPS)),
        Utility("music", "Music", listOf("music"), category(Intent.CATEGORY_APP_MUSIC)),
        Utility("store", "App store", listOf("play store", "galaxy store", "app store"), category(Intent.CATEGORY_APP_MARKET)),
        Utility("settings", "Settings", listOf("settings")) { Intent(Settings.ACTION_SETTINGS) },
    )

    private val RESOLVERS = setOf("android", "com.android.internal.app")

    fun resolve(pm: PackageManager, apps: List<AppEntry>): List<UtilityApp> {
        val used = mutableSetOf<String>()
        return ALL.mapNotNull { utility ->
            val candidates = runCatching { candidates(pm, utility.intent()) }.getOrDefault(emptyList())
            pick(utility, candidates, apps, used)?.also { used += it.key }?.let { UtilityApp(utility, it) }
        }
    }

    private fun candidates(pm: PackageManager, intent: Intent): List<String> {
        val default = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val all = pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }
        return (listOfNotNull(default) + all).filter { it !in RESOLVERS }.distinct()
    }

    fun pick(utility: Utility, packages: List<String>, apps: List<AppEntry>, used: Set<String> = emptySet()): AppEntry? =
        pickBy(utility.keywords, packages, apps.filter { it.key !in used }, AppEntry::packageName, AppEntry::label, AppEntry::isPrimaryUser, AppEntry::isSystemApp)

    internal fun <T> pickBy(
        keywords: List<String>,
        packages: List<String>,
        items: List<T>,
        packageOf: (T) -> String,
        labelOf: (T) -> String,
        primary: (T) -> Boolean,
        system: (T) -> Boolean,
    ): T? {
        fun best(list: List<T>) = list.firstOrNull(primary) ?: list.firstOrNull()
        packages.forEach { pkg -> best(items.filter { packageOf(it) == pkg })?.let { return it } }
        val named = items.filter { item -> keywords.any { labelOf(item).equals(it, ignoreCase = true) } }
        return best(named.filter(system)) ?: best(named)
    }
}
