package app.gridlauncher.ui.utilities

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gridlauncher.data.IconSizes
import app.gridlauncher.data.LauncherSettings
import app.gridlauncher.data.Utilities
import app.gridlauncher.data.UtilityApp
import app.gridlauncher.ui.LauncherViewModel
import app.gridlauncher.ui.components.AppTile
import app.gridlauncher.ui.components.rememberAppIcon
import app.gridlauncher.ui.components.startSafely
import app.gridlauncher.ui.theme.LauncherIcons
import app.gridlauncher.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UtilitiesScreen(vm: LauncherViewModel, settings: LauncherSettings) {
    val context = LocalContext.current
    val allApps by vm.allApps.collectAsStateWithLifecycle()
    val version by vm.contentVersion.collectAsStateWithLifecycle()
    val apps = remember(allApps, settings.hiddenApps) { allApps.filter { it.key !in settings.hiddenApps } }
    val utilities by produceState<List<UtilityApp>?>(null, apps, version) {
        value = withContext(Dispatchers.IO) { Utilities.resolve(context.packageManager, apps) }
    }
    val torch = rememberTorch(context)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val iconSize = settings.gridSize.iconDp.dp

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = statusTop + 32.dp, bottom = navBottom + 96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("UTILITIES", fontSize = 12.sp, letterSpacing = 0.08.em, color = Palette.Muted)
                Text(
                    "Everyday tools",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.02).em,
                    modifier = Modifier.semantics { heading() },
                )
                Text("The apps you reach for most, found for you.", fontSize = 13.sp, color = Palette.Muted)
            }
        }
        item(key = "quick", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (torch.available) {
                    QuickTool("Flashlight", LauncherIcons.Torch, on = torch.on, modifier = Modifier.weight(1f)) {
                        if (!torch.toggle()) vm.toast("The flashlight is busy. Close the camera and try again.")
                    }
                }
                QuickTool("Internet", LauncherIcons.Wifi, modifier = Modifier.weight(1f)) {
                    if (!context.startSafely(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))) context.startSafely(Intent(Settings.ACTION_WIFI_SETTINGS))
                }
                QuickTool("Bluetooth", LauncherIcons.Bluetooth, modifier = Modifier.weight(1f)) {
                    context.startSafely(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
                QuickTool("Volume", LauncherIcons.Volume, modifier = Modifier.weight(1f)) {
                    if (!context.startSafely(Intent(Settings.Panel.ACTION_VOLUME))) context.startSafely(Intent(Settings.ACTION_SOUND_SETTINGS))
                }
            }
        }
        item(key = "apps-label", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "EVERYDAY APPS",
                fontSize = 12.sp,
                letterSpacing = 0.08.em,
                color = Palette.Muted,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp),
            )
        }
        val list = utilities.orEmpty()
        items(list, key = { it.utility.id }) { entry ->
            UtilityCell(vm, entry, settings, iconSize, version)
        }
        if (utilities != null) {
            item(key = "note", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    if (list.isEmpty()) "No everyday apps found yet." else "Each one opens your default app. Install another and it shows up here.",
                    fontSize = 12.sp,
                    color = Palette.Subtle,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun UtilityCell(vm: LauncherViewModel, entry: UtilityApp, settings: LauncherSettings, size: Dp, version: Int) {
    val name = entry.utility.label
    BoxWithConstraints {
        val tile = IconSizes.scaled(size.value, IconSizes.of(settings.iconSizes, entry.app.key), (maxWidth - 8.dp).value).dp
        val icon = rememberAppIcon(vm, entry.app, settings.themedIcons, tile, version)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = "Open ${entry.app.label}") { vm.launch(entry.app, null, null) }
                .semantics { contentDescription = if (name == entry.app.label) name else "$name, ${entry.app.label}" }
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppTile(icon, tile)
            if (settings.showLabels) {
                Text(
                    name,
                    fontSize = settings.gridSize.labelSp.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickTool(label: String, icon: ImageVector, modifier: Modifier = Modifier, on: Boolean? = null, onClick: () -> Unit) {
    val active = on == true
    Column(
        modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) Palette.Accent else Palette.Surface2)
            .border(1.dp, if (active) Palette.Accent else Palette.Line, RoundedCornerShape(18.dp))
            .clickable(role = if (on == null) Role.Button else Role.Switch, onClick = onClick)
            .semantics { if (on != null) stateDescription = if (on) "On" else "Off" }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (active) Palette.Ground else Palette.Fg, modifier = Modifier.size(22.dp))
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (active) Palette.Ground else Palette.Fg, maxLines = 1)
    }
}

private class Torch(private val manager: CameraManager?, private val id: String?) {
    var on by mutableStateOf(false)
    val available get() = manager != null && id != null

    fun toggle(): Boolean = try {
        manager!!.setTorchMode(id!!, !on)
        true
    } catch (e: Exception) {
        false
    }

    val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == id) on = enabled
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == id) on = false
        }
    }
}

@Composable
private fun rememberTorch(context: Context): Torch {
    val torch = remember {
        val manager = context.getSystemService(CameraManager::class.java)
        val id = runCatching {
            manager?.cameraIdList?.firstOrNull { cid ->
                val c = manager.getCameraCharacteristics(cid)
                c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
        Torch(manager, id)
    }
    DisposableEffect(torch) {
        if (torch.available) runCatching { context.getSystemService(CameraManager::class.java)?.registerTorchCallback(torch.callback, Handler(Looper.getMainLooper())) }
        onDispose { runCatching { context.getSystemService(CameraManager::class.java)?.unregisterTorchCallback(torch.callback) } }
    }
    return torch
}
