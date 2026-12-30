package app.gridlauncher.data

import android.content.ComponentName
import android.os.UserHandle
import app.gridlauncher.domain.SortMode
import app.gridlauncher.domain.WidgetBounds
import app.gridlauncher.ui.theme.FontCatalog

data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val isPrimaryUser: Boolean,
    val isSystemApp: Boolean,
) {
    val packageName: String get() = component.packageName
}

enum class WidgetKind {
    APP_WIDGET,
    CLOCK,
    TEXT,

    BATTERY,

    CONTROLS,

    AGENDA,

    TIMER,

    NOTE,

    PROGRESS,

    HABITS,

    APP,

    IMAGE,

    WIDGET_SLOT;

    val builtIn: Boolean get() = this != APP_WIDGET
}

enum class TextAlignment { START, CENTER, END }

enum class ImageShape(val title: String) { ROUNDED("Rounded"), OVAL("Oval"), ARCH("Arch"), SCALLOP("Scallop"), CLOVER("Clover") }

enum class TextTone { PRIMARY, MUTED, ACCENT }

data class TextSpec(
    val text: String = "Label",
    val font: String = "",
    val weight: Int = 500,
    val align: TextAlignment = TextAlignment.START,
    val tone: TextTone = TextTone.PRIMARY,
)

data class PlacedWidget(
    val uid: String,
    val kind: WidgetKind,
    val appWidgetId: Int,
    val bounds: WidgetBounds,
    val text: TextSpec? = null,
    val timerEndsAt: Long = 0L,
    val timerLengthMs: Long = 0L,
    val appKey: String = "",
    val image: String = "",
    val shape: ImageShape = ImageShape.ROUNDED,
    val board: String = "",
    val provider: String = "",
    val label: String = "",
    val habits: List<Habit> = emptyList(),
)

data class Board(val uid: String, val afterRow: Int)

enum class PageApps {
    ALL,
    CUSTOM,
    NONE,
}

data class ScreenRule(
    val timeEnabled: Boolean = false,
    val fromMinute: Int = 9 * 60,
    val toMinute: Int = 17 * 60,
    val wifiEnabled: Boolean = false,
    val wifiName: String = "",
) {
    val active: Boolean get() = timeEnabled || (wifiEnabled && wifiName.isNotBlank())

    fun matches(minuteOfDay: Int, currentWifi: String?): Boolean {
        if (!active) return false
        val timeOk = !timeEnabled || fromMinute == toMinute || if (fromMinute < toMinute) {
            minuteOfDay in fromMinute until toMinute
        } else {
            minuteOfDay >= fromMinute || minuteOfDay < toMinute
        }
        val wifiOk = !wifiEnabled || (currentWifi != null && currentWifi.equals(wifiName, ignoreCase = false))
        return timeOk && wifiOk
    }
}

enum class GestureAction { NONE, NOTIFICATIONS, QUICK_SETTINGS, LOCK }

enum class DotStyle { OFF, DOT, COUNT }

enum class GridSize(val title: String, val columns: Int, val iconDp: Int, val labelSp: Int) {
    XS("XS", 5, 44, 11),
    S("S", 4, 52, 12),
    M("M", 3, 60, 13),
    L("L", 3, 72, 14),
    XL("XL", 2, 88, 15),
}

data class PageLook(
    val quickActions: Int = 2,
    val dots: DotStyle = DotStyle.DOT,
    val labels: Boolean = true,
    val themedIcons: Boolean = true,
    val gridSize: GridSize = GridSize.M,
)

enum class ChargingStyle(val title: String) {
    OFF("Off"),
    GLOW("Glow"),
    FIRE("Fire"),
    WAVE("Wave"),
    RINGS("Rings"),
    BUBBLES("Bubbles"),
    ELECTRIC("Electric"),
    AURORA("Aurora"),
    NEON("Neon"),
    ORB("Orb"),
    FOUNTAIN("Fountain"),
    HEARTBEAT("Heartbeat"),
    RAINBOW("Rainbow"),
}

enum class MusicStyle(val title: String) {
    OFF("Off"),
    BARS("Bars"),
    PULSE("Pulse"),
    WAVE("Waveform"),
}

enum class NavStyle(val title: String) {
    PILL("Pill"),
    ICONS("Icons"),
    LABELS("Labels"),
    DOTS("Dots"),
    SNAKE("Snake"),
    LINE("Line"),
    OFF("Off"),
}

data class AppFolder(val id: String, val name: String, val apps: List<String>) {
    val marker: String get() = MARKER_PREFIX + id

    companion object {
        const val MARKER_PREFIX = "folder:"
        fun idOf(marker: String): String? = marker.takeIf { it.startsWith(MARKER_PREFIX) }?.removePrefix(MARKER_PREFIX)
    }
}

data class LauncherPage(
    val uid: String,
    val widgets: List<PlacedWidget> = emptyList(),
    val appsMode: PageApps = PageApps.ALL,
    val apps: List<String> = emptyList(),
    val name: String = "",
    val icon: String = "",
    val rule: ScreenRule = ScreenRule(),
    val folders: List<AppFolder> = emptyList(),
    val layoutWidth: Float = 0f,
    val look: PageLook? = null,
    val boards: List<Board> = emptyList(),
)

data class LauncherSettings(
    val quickActionCount: Int = 2,
    val sortMode: SortMode = SortMode.AZ,
    val showLabels: Boolean = true,
    val themedIcons: Boolean = true,
    val favoritesEnabled: Boolean = false,
    val showWallpaper: Boolean = false,
    val snapToGrid: Boolean = true,
    val lockLayout: Boolean = false,
    val fontFamily: String = FontCatalog.DEFAULT,
    val hiddenApps: Set<String> = emptySet(),
    val favorites: List<String> = emptyList(),
    val customOrder: List<String> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val pinnedActions: Map<String, List<String>> = emptyMap(),
    val iconSizes: Map<String, Int> = emptyMap(),
    val pages: List<LauncherPage> = emptyList(),
    val monitorEnabled: Boolean = false,
    val utilitiesEnabled: Boolean = false,
    val accentColor: Int = DEFAULT_ACCENT,
    val widgetCorner: Float = 22f,
    val wallpaperDim: Float = 0.55f,
    val wallpaperBlur: Boolean = false,
    val tutorialDone: Boolean = false,
    val swipeDown: GestureAction = GestureAction.NOTIFICATIONS,
    val swipeUp: GestureAction = GestureAction.NONE,
    val doubleTap: GestureAction = GestureAction.LOCK,
    val notificationDots: DotStyle = DotStyle.DOT,
    val gridSize: GridSize = GridSize.M,
    val navStyle: NavStyle = NavStyle.PILL,
    val chargingStyle: ChargingStyle = ChargingStyle.GLOW,
    val musicStyle: MusicStyle = MusicStyle.OFF,
    val musicLive: Boolean = false,
    val notifyFlash: Boolean = false,
    val lowBatteryPulse: Boolean = true,
    val fullChargeBurst: Boolean = true,
    val timerEdge: Boolean = true,
    val timeOfDaySky: Boolean = false,
    val recentsEnabled: Boolean = false,
    val recents: List<String> = emptyList(),
    val lockedApps: Set<String> = emptySet(),
    val iconPack: String = "",
    val monitorAlerts: Boolean = false,
    val gesturePromptDeclined: Boolean = false,
) {
    companion object {
        const val DEFAULT_ACCENT = 0xFF9DB8FF.toInt()
    }
}

fun LauncherSettings.lookNow() = PageLook(quickActionCount, notificationDots, showLabels, themedIcons, gridSize)

fun LauncherSettings.forPage(page: LauncherPage?): LauncherSettings {
    val look = page?.look ?: return this
    return copy(
        quickActionCount = look.quickActions,
        notificationDots = look.dots,
        showLabels = look.labels,
        themedIcons = look.themedIcons,
        gridSize = look.gridSize,
    )
}
