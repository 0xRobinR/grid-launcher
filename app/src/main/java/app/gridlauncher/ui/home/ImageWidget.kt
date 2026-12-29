package app.gridlauncher.ui.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gridlauncher.data.ImageShape
import app.gridlauncher.data.ImageStore
import app.gridlauncher.ui.theme.LauncherIcons
import app.gridlauncher.ui.theme.LocalWidgetCorner
import app.gridlauncher.ui.components.WidgetLoader
import app.gridlauncher.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImageWidget(path: String, shape: ImageShape, interactive: Boolean, onLongPress: () -> Unit) {
    val context = LocalContext.current
    val photo by produceState<PhotoState>(if (path.isEmpty()) PhotoState.Missing else PhotoState.Loading, path) {
        if (path.isEmpty()) {
            value = PhotoState.Missing
            return@produceState
        }
        value = PhotoState.Loading
        val image = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(ImageStore.file(context, path).path)?.asImageBitmap() }.getOrNull()
        }
        value = if (image != null) PhotoState.Ready(image) else PhotoState.Missing
    }
    val outline = rememberShapeFor(shape)
    Box(
        Modifier
            .fillMaxSize()
            .clip(outline)
            .background(Palette.Surface)
            .combinedClickable(enabled = interactive, interactionSource = null, indication = null, onLongClick = onLongPress, onClick = {})
            .semantics { contentDescription = "Photo" },
        contentAlignment = Alignment.Center,
    ) {
        val state = photo
        if (state is PhotoState.Ready) {
            Image(state.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else if (state is PhotoState.Loading) {
            WidgetLoader(outline)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                Icon(LauncherIcons.Wallpaper, contentDescription = null, tint = Palette.Muted, modifier = Modifier.size(24.dp))
                Text(
                    if (path.isEmpty()) "Choose a photo" else "Photo missing. Edit the screen and tap Change photo.",
                    fontSize = 11.sp,
                    color = Palette.Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private sealed interface PhotoState {
    data object Loading : PhotoState
    data object Missing : PhotoState
    class Ready(val image: ImageBitmap) : PhotoState
}

fun ImageShape.toShape(corner: Dp): Shape = when (this) {
    ImageShape.ROUNDED -> RoundedCornerShape(corner)
    ImageShape.OVAL -> PathShape { size -> Path().apply { addOval(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)) } }
    ImageShape.ARCH -> PathShape { size ->
        val r = minOf(size.width / 2f, size.height)
        val b = minOf(size.width, size.height) * 0.08f
        Path().apply {
            moveTo(0f, r)
            arcTo(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, r * 2f), 180f, 180f, false)
            lineTo(size.width, size.height - b)
            quadraticTo(size.width, size.height, size.width - b, size.height)
            lineTo(b, size.height)
            quadraticTo(0f, size.height, 0f, size.height - b)
            close()
        }
    }
    ImageShape.SCALLOP -> PathShape { size -> wavy(size, waves = 12, depth = 0.045f) }
    ImageShape.CLOVER -> PathShape { size -> wavy(size, waves = 4, depth = 0.11f) }
}

private fun wavy(size: Size, waves: Int, depth: Float): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = cx / (1f + depth)
    val ry = cy / (1f + depth)
    val steps = 180
    return Path().apply {
        for (i in 0..steps) {
            val a = 2.0 * PI * i / steps
            val k = 1f + depth * cos(waves * a).toFloat()
            val x = cx + rx * k * cos(a).toFloat()
            val y = cy + ry * k * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private class PathShape(private val build: (Size) -> Path) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Generic(build(size))
}

@Composable
internal fun rememberShapeFor(shape: ImageShape): Shape {
    val corner = LocalWidgetCorner.current
    return remember(shape, corner) { shape.toShape(corner) }
}
