package app.gridlauncher.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.gridlauncher.data.Habit
import app.gridlauncher.data.Habits
import app.gridlauncher.ui.theme.LauncherIcons
import app.gridlauncher.ui.theme.Palette
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Composable
private fun rememberToday(): Long {
    var today by remember { mutableLongStateOf(Habits.today()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
            delay(ChronoUnit.MILLIS.between(now, midnight) + 500L)
            today = Habits.today()
        }
    }
    LifecycleResumeEffect(Unit) {
        today = Habits.today()
        onPauseOrDispose { }
    }
    return today
}

@Composable
fun HabitsWidget(
    habits: List<Habit>,
    interactive: Boolean,
    onLongPress: () -> Unit,
    onToggle: (Int) -> Unit,
    onEdit: () -> Unit,
) {
    val today = rememberToday()
    SmartCard(interactive, onLongPress, onClick = if (habits.isEmpty()) onEdit else null) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { CardLabel("Habits") }
                if (habits.isNotEmpty()) {
                    val done = Habits.doneToday(habits, today)
                    Text(
                        if (done == habits.size) "All done today" else "$done of ${habits.size} today",
                        fontSize = 11.sp,
                        color = if (done == habits.size) Palette.Accent else Palette.Muted,
                        maxLines = 1,
                    )
                }
            }
            if (habits.isEmpty()) {
                Text("Tap to add a few daily habits", fontSize = 15.sp, color = Palette.Subtle)
            } else {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val fit = ((maxHeight.value + 6f) / 38f).toInt().coerceAtLeast(1)
                    val shown = habits.take(fit)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shown.forEachIndexed { i, h -> HabitRow(h, today, interactive) { onToggle(i) } }
                        if (habits.size > shown.size) {
                            Text("+${habits.size - shown.size} more · make the widget taller", fontSize = 11.sp, color = Palette.Muted, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitRow(habit: Habit, today: Long, interactive: Boolean, onToggle: () -> Unit) {
    val done = Habits.isDone(habit, today)
    val streak = Habits.streak(habit, today)
    val fill by animateColorAsState(if (done) Palette.Accent else Color.Transparent, label = "habit")
    Row(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = interactive, role = Role.Checkbox, onClickLabel = if (done) "Untick" else "Tick", onClick = onToggle)
            .semantics(mergeDescendants = true) {
                stateDescription = (if (done) "Done today" else "Not done today") + if (streak > 0) ", $streak day streak" else ""
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.5.dp, if (done) Palette.Accent else Palette.LineStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(LauncherIcons.Check, contentDescription = null, tint = Palette.Ground, modifier = Modifier.size(14.dp))
        }
        Text(
            habit.name,
            fontSize = 14.sp,
            color = if (done) Palette.Muted else Palette.Fg,
            textDecoration = if (done) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (streak > 0) {
            Text(
                if (streak == 1) "1 day" else "$streak days",
                fontSize = 11.sp,
                fontWeight = if (streak >= 7) FontWeight.SemiBold else FontWeight.Normal,
                color = if (streak >= 7) Palette.Accent else Palette.Muted,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(initial: List<Habit>, onDismiss: () -> Unit, onSave: (List<String>) -> Unit) {
    val names = remember { mutableStateListOf<String>().apply { addAll(initial.map { it.name }.ifEmpty { listOf("") }) } }
    val changed = names.map { it.trim() }.filter { it.isNotEmpty() } != initial.map { it.name }
    ModalBottomSheet(
        onDismissRequest = { if (changed) onSave(names.toList()) else onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = Palette.Surface,
        contentColor = Palette.Fg,
        scrimColor = Color.Black.copy(alpha = 0.55f),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Habits", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.Muted) }
                TextButton(onClick = { onSave(names.toList()) }) { Text("Save", color = Palette.Accent, fontWeight = FontWeight.SemiBold) }
            }
            names.forEachIndexed { i, name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { names[i] = it.take(Habits.NAME_LENGTH) },
                        placeholder = { Text(listOf("Drink water", "Read 10 pages", "Walk", "Stretch", "No phone in bed", "Journal")[i % 6]) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Palette.Accent,
                            unfocusedBorderColor = Palette.Line,
                            cursorColor = Palette.Accent,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { if (names.size > 1) names.removeAt(i) else names[0] = "" },
                        modifier = Modifier.semantics { contentDescription = "Remove habit ${i + 1}" },
                    ) {
                        Icon(LauncherIcons.Close, contentDescription = null, tint = Palette.Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (names.size < Habits.MAX) {
                TextButton(onClick = { names.add("") }) {
                    Icon(LauncherIcons.Plus, contentDescription = null, tint = Palette.Accent, modifier = Modifier.size(16.dp))
                    Text("  Add a habit", color = Palette.Accent)
                }
            }
            Text(
                "Ticks reset every morning. Streaks count the days in a row you've ticked a habit. Renaming a habit keeps its streak. Habits stay on this phone.",
                fontSize = 12.sp,
                color = Palette.Muted,
            )
        }
    }
}
