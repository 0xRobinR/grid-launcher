package app.gridlauncher.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

object ShareCode {
    private const val TAG = "GL1:"
    private const val SCREENS_FORMAT = "grid-launcher-screens"

    sealed interface Shared {
        data class Launcher(val settings: LauncherSettings) : Shared

        data class Screens(val pages: List<LauncherPage>) : Shared
    }

    fun interface SlotLookup {
        fun slotFor(appWidgetId: Int): Pair<String, String>?
    }

    fun launcherCode(s: LauncherSettings, slots: SlotLookup = SlotLookup { null }): String =
        pack(JSONObject(Backup.encode(portable(s, slots))).toString())

    fun screenCode(page: LauncherPage, slots: SlotLookup = SlotLookup { null }): String = pack(
        JSONObject()
            .put("format", SCREENS_FORMAT)
            .put("version", 1)
            .put("pages", JSONArray(Codec.encodePages(listOf(portable(page, slots)))))
            .toString(),
    )

    fun read(text: String, localKey: (String) -> String?): Shared? {
        val json = unpack(text) ?: return null
        Backup.decode(json)?.let { return Shared.Launcher(localize(it, localKey)) }
        val o = try {
            JSONObject(json)
        } catch (_: JSONException) {
            return null
        }
        if (o.optString("format") != SCREENS_FORMAT) return null
        val pages = Codec.decodePages(o.optJSONArray("pages")?.toString())
        return if (pages.isEmpty()) null else Shared.Screens(pages.map { localize(it, localKey) })
    }

    fun portableKey(key: String): String = if (AppFolder.idOf(key) != null) key else key.substringBefore('#')

    private fun portable(s: LauncherSettings, slots: SlotLookup): LauncherSettings = s.copy(
        hiddenApps = emptySet(),
        musicLive = false,
        lockedApps = emptySet(),
        launchCounts = emptyMap(),
        recents = emptyList(),
        favorites = s.favorites.map(::portableKey),
        customOrder = if (s.sortMode == app.gridlauncher.domain.SortMode.CUSTOM) s.customOrder.map(::portableKey) else emptyList(),
        pinnedActions = s.pinnedActions.mapKeys { portableKey(it.key) },
        iconSizes = s.iconSizes.mapKeys { portableKey(it.key) },
        pages = s.pages.map { portable(it, slots) },
    )

    private fun portable(p: LauncherPage, slots: SlotLookup): LauncherPage = p.copy(
        apps = p.apps.map(::portableKey),
        folders = p.folders.map { f -> f.copy(apps = f.apps.map(::portableKey)) },
        widgets = p.widgets.mapNotNull { w ->
            if (w.kind == WidgetKind.APP_WIDGET) {
                slots.slotFor(w.appWidgetId)?.let { (provider, label) ->
                    w.copy(kind = WidgetKind.WIDGET_SLOT, appWidgetId = -1, provider = provider, label = label)
                }
            } else {
                w
            }
        }.map { w ->
            w.copy(appKey = if (w.appKey.isEmpty()) "" else portableKey(w.appKey), image = "", timerEndsAt = 0L, timerLengthMs = 0L, habits = w.habits.map { it.copy(done = emptySet()) })
        },
        rule = p.rule.copy(wifiEnabled = false, wifiName = ""),
    )

    private fun localize(s: LauncherSettings, localKey: (String) -> String?): LauncherSettings {
        val map = { k: String -> localKey(k) }
        return s.copy(
            favorites = s.favorites.mapNotNull(map),
            customOrder = s.customOrder.mapNotNull(map),
            pinnedActions = s.pinnedActions.mapNotNull { (k, v) -> map(k)?.let { it to v } }.toMap(),
            iconSizes = s.iconSizes.mapNotNull { (k, v) -> map(k)?.let { it to IconSizes.clamp(v) } }.toMap(),
            pages = s.pages.map { localize(it, localKey) },
        )
    }

    private fun localize(p: LauncherPage, localKey: (String) -> String?): LauncherPage = p.copy(
        apps = p.apps.mapNotNull { k -> if (AppFolder.idOf(k) != null) k else localKey(k) },
        folders = p.folders.map { f -> f.copy(apps = f.apps.mapNotNull(localKey)) },
        widgets = p.widgets.filter { w -> w.kind != WidgetKind.APP || localKey(w.appKey) != null }
            .map { w -> if (w.kind == WidgetKind.APP) w.copy(appKey = localKey(w.appKey) ?: w.appKey) else w },
    )

    private fun pack(json: String): String {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(json.toByteArray())
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf))
        deflater.end()
        return TAG + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    fun forQr(code: String): String {
        if (!code.startsWith(TAG)) return code
        val bytes = runCatching { Base64.getUrlDecoder().decode(code.removePrefix(TAG).filterNot { it.isWhitespace() }) }.getOrNull() ?: return code
        return QR_TAG + Base45.encode(bytes)
    }

    private const val QR_TAG = "GL2:"

    private fun unpack(text: String): String? {
        val raw = text.trim { it == '\n' || it == '\r' || it == '\t' }.trimStart()
        if (raw.startsWith(QR_TAG)) return Base45.decode(raw.removePrefix(QR_TAG))?.let(::inflate)
        val t = text.trim()
        if (t.startsWith("{")) return t
        val body = t.filterNot { it.isWhitespace() }.substringAfter(TAG, missingDelimiterValue = "")
        if (body.isEmpty()) return null
        return runCatching { Base64.getUrlDecoder().decode(body) }.getOrNull()?.let(::inflate)
    }

    private fun inflate(bytes: ByteArray): String? = runCatching {
        val inflater = Inflater()
        inflater.setInput(bytes)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            out.write(buf, 0, n)
            if (out.size() > 4_000_000) return null
        }
        inflater.end()
        out.toString(Charsets.UTF_8.name())
    }.getOrNull()
}

object Base45 {
    private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ $%*+-./:"

    fun encode(bytes: ByteArray): String {
        val out = StringBuilder(bytes.size * 3 / 2 + 2)
        var i = 0
        while (i + 1 < bytes.size) {
            val n = (bytes[i].toInt() and 0xFF) * 256 + (bytes[i + 1].toInt() and 0xFF)
            out.append(ALPHABET[n % 45]).append(ALPHABET[n / 45 % 45]).append(ALPHABET[n / 2025])
            i += 2
        }
        if (i < bytes.size) {
            val n = bytes[i].toInt() and 0xFF
            out.append(ALPHABET[n % 45]).append(ALPHABET[n / 45])
        }
        return out.toString()
    }

    fun decode(text: String): ByteArray? {
        val values = text.map { ALPHABET.indexOf(it).takeIf { v -> v >= 0 } ?: return null }
        if (values.size % 3 == 1) return null
        val out = java.io.ByteArrayOutputStream(values.size * 2 / 3)
        var i = 0
        while (i + 2 < values.size) {
            val n = values[i] + values[i + 1] * 45 + values[i + 2] * 2025
            if (n > 0xFFFF) return null
            out.write(n shr 8)
            out.write(n and 0xFF)
            i += 3
        }
        if (i + 1 < values.size || (i < values.size && values.size - i == 2)) {
            val n = values[i] + values[i + 1] * 45
            if (n > 0xFF) return null
            out.write(n)
        }
        return out.toByteArray()
    }
}
