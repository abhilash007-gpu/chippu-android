package app.chippu.timer.ui

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chippu.timer.R
import app.chippu.timer.data.ChippuSettings
import app.chippu.timer.data.LogEntry
import app.chippu.timer.data.SettingsStore
import app.chippu.timer.data.TodoItem
import app.chippu.timer.timer.TimerPhase
import app.chippu.timer.timer.TimerSnapshot
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class WorkspaceTab(val label: String) {
    TASKS_LOGS("Tasks & Logs"),
    APPEARANCE("Appearance"),
    SETTINGS("Settings")
}

@Composable
fun WorkspaceScreen(
    settings: ChippuSettings,
    logs: List<LogEntry>,
    activeTask: String,
    activeMinutes: Int,
    onSelectModeMinutes: (Int) -> Unit,
    onLogCurrentSession: (Int, String) -> Unit,
    onUpdateTodos: (List<TodoItem>) -> Unit,
    onFocusTodo: (String, Int) -> Unit,
    onSelectAvatar: (String) -> Unit,
    onUpdateScale: (Float) -> Unit,
    onToggleEndChime: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onPickFolder: () -> Unit,
    onPickFile: () -> Unit,
    onResetDefaultLog: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val todayIso = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
    }

    var activeTab by remember { mutableStateOf(WorkspaceTab.TASKS_LOGS) }
    var todoDraft by remember { mutableStateOf("") }
    var logSearch by remember { mutableStateOf("") }
    var logDateFilter by remember { mutableStateOf(todayIso) }

    val buddy = BuddyCatalog.byId(settings.avatarId)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChippuColors.WsBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChippuColors.WsSurface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    bitmap = ImageBitmap.imageResource(R.drawable.chippu_logo),
                    contentDescription = "Chippu logo",
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "Chippu",
                    color = ChippuColors.WsInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .background(ChippuColors.WsSurfaceAlt, RoundedCornerShape(8.dp))
                        .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Todo & Settings",
                        color = ChippuColors.WsMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChippuColors.WsAccent)
                    .clickable(onClick = onClose)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Widget",
                    color = ChippuColors.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ChippuColors.WsBorder)
        )

        // Quick Mode Bar (25m Focus / 5m Break / Log Session)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChippuColors.WsSurface.copy(alpha = 0.85f))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .background(ChippuColors.WsSurfaceAlt, RoundedCornerShape(9.dp))
                    .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(9.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ModePillButton(
                    label = "25m Focus",
                    selected = activeMinutes == 25,
                    onClick = { onSelectModeMinutes(25) }
                )
                ModePillButton(
                    label = "5m Break",
                    selected = activeMinutes == 5,
                    onClick = { onSelectModeMinutes(5) }
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChippuColors.WsSurface)
                    .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(8.dp))
                    .clickable { onLogCurrentSession(activeMinutes, activeTask) }
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Log Session",
                    color = ChippuColors.WsInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Workspace Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .background(ChippuColors.WsSurfaceAlt, RoundedCornerShape(10.dp))
                .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WorkspaceTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) ChippuColors.WsSurface else Color.Transparent)
                        .then(
                            if (selected) {
                                Modifier.border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(8.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { activeTab = tab }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) ChippuColors.WsInk else ChippuColors.WsMuted,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Scrollable Tab Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                WorkspaceTab.TASKS_LOGS -> {
                    TodoCard(
                        todos = settings.todos,
                        todoDraft = todoDraft,
                        onDraftChange = { todoDraft = it.take(48) },
                        onAddTodo = {
                            val clean = todoDraft.trim().take(48)
                            if (clean.isNotEmpty()) {
                                val next = listOf(
                                    TodoItem(
                                        id = "t_${System.currentTimeMillis()}",
                                        text = clean,
                                        done = false
                                    )
                                ) + settings.todos
                                todoDraft = ""
                                onUpdateTodos(next)
                            }
                        },
                        onToggleTodo = { id ->
                            onUpdateTodos(
                                settings.todos.map { if (it.id == id) it.copy(done = !it.done) else it }
                            )
                        },
                        onDeleteTodo = { id ->
                            onUpdateTodos(settings.todos.filterNot { it.id == id })
                        },
                        onFocusTodo = { text ->
                            onFocusTodo(text.take(24), activeMinutes)
                        }
                    )

                    LogsCard(
                        logs = logs,
                        searchQuery = logSearch,
                        onSearchChange = { logSearch = it },
                        dateFilter = logDateFilter,
                        todayIso = todayIso,
                        onToggleTodayOrAll = {
                            logDateFilter = if (logDateFilter.isEmpty()) todayIso else ""
                        },
                        onPickDate = {
                            val initial = runCatching { LocalDate.parse(logDateFilter) }
                                .getOrDefault(LocalDate.now())
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    logDateFilter = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                },
                                initial.year,
                                initial.monthValue - 1,
                                initial.dayOfMonth
                            ).show()
                        }
                    )
                }

                WorkspaceTab.APPEARANCE -> {
                    // Live Preview Card (no bobbing, blinking only)
                    WsCard(title = "Live Preview") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BuddyStage(
                                buddy = buddy,
                                snapshot = TimerSnapshot(
                                    phase = TimerPhase.SETUP,
                                    plannedMinutes = activeMinutes
                                ),
                                minutesText = activeMinutes.toString(),
                                taskText = activeTask,
                                onMinutesChange = {},
                                onTaskChange = {},
                                onStart = {},
                                onStop = {},
                                onAckAlarm = {},
                                onLog = {},
                                onSkip = {},
                                scale = 0.72f,
                                previewOnly = true
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(ChippuColors.WsBg, RoundedCornerShape(999.dp))
                                    .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${buddy.label} · Ready · ${activeMinutes}m",
                                    color = ChippuColors.WsMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Buddy Avatar Picker Card
                    WsCard(
                        title = "Buddy Avatar",
                        trailing = "${BuddyCatalog.all.size} presets"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BuddyCatalog.all.chunked(4).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        val selected = item.id == settings.avatarId
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (selected) Color(0xFFFFF6F1) else ChippuColors.White
                                                )
                                                .border(
                                                    width = if (selected) 2.dp else 1.5.dp,
                                                    color = if (selected) ChippuColors.Coral else ChippuColors.WsBorder,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSelectAvatar(item.id) }
                                                .padding(8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.drawableRes == null) {
                                                PixelAvocado(modifier = Modifier.fillMaxSize())
                                            } else {
                                                Image(
                                                    bitmap = ImageBitmap.imageResource(item.drawableRes),
                                                    contentDescription = item.label,
                                                    filterQuality = FilterQuality.None,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Widget / Buddy Size Card
                    val pct = (settings.widgetScale * 100f).roundToInt()
                    WsCard(
                        title = "Buddy Size",
                        trailing = "$pct%"
                    ) {
                        Slider(
                            value = settings.widgetScale,
                            onValueChange = { onUpdateScale(SettingsStore.clampScale(it)) },
                            valueRange = SettingsStore.MIN_SCALE..SettingsStore.MAX_SCALE,
                            colors = SliderDefaults.colors(
                                thumbColor = ChippuColors.WsAccent,
                                activeTrackColor = ChippuColors.WsAccent,
                                inactiveTrackColor = ChippuColors.WsBorder
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ChippuColors.White, RoundedCornerShape(9.dp))
                                .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(9.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Small" to 0.82f,
                                "Medium" to 1.00f,
                                "Large" to 1.25f
                            ).forEach { (label, presetScale) ->
                                val isPreset = kotlin.math.abs(settings.widgetScale - presetScale) < 0.02f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isPreset) ChippuColors.WsAccent else Color.Transparent)
                                        .clickable { onUpdateScale(presetScale) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isPreset) ChippuColors.White else ChippuColors.WsMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                WorkspaceTab.SETTINGS -> {
                    WsCard(title = "Simple Settings") {
                        SettingToggleRow(
                            label = "Keep screen on",
                            checked = settings.keepScreenOn,
                            onCheckedChange = onToggleKeepScreenOn
                        )

                        SettingToggleRow(
                            label = "End chime",
                            checked = settings.endChime,
                            onCheckedChange = onToggleEndChime
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(ChippuColors.WsSurfaceAlt)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Log file location",
                                color = ChippuColors.WsMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ChippuColors.White, RoundedCornerShape(8.dp))
                                    .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = settings.logLabel,
                                    color = ChippuColors.WsInk,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SmallOutlineBtn(
                                    label = "File",
                                    onClick = onPickFile,
                                    modifier = Modifier.weight(1f)
                                )
                                SmallOutlineBtn(
                                    label = "Folder / Vault",
                                    onClick = onPickFolder,
                                    modifier = Modifier.weight(1.4f)
                                )
                                SmallOutlineBtn(
                                    label = "Default",
                                    onClick = onResetDefaultLog,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) ChippuColors.WsAccent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) ChippuColors.White else ChippuColors.WsMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WsCard(
    title: String,
    trailing: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChippuColors.WsSurface, RoundedCornerShape(16.dp))
            .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = ChippuColors.WsInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            if (trailing != null) {
                Text(
                    text = trailing,
                    color = ChippuColors.WsMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        content()
    }
}

@Composable
private fun TodoCard(
    todos: List<TodoItem>,
    todoDraft: String,
    onDraftChange: (String) -> Unit,
    onAddTodo: () -> Unit,
    onToggleTodo: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onFocusTodo: (String) -> Unit
) {
    val doneCount = todos.count { it.done }
    WsCard(
        title = "Todo List",
        trailing = "$doneCount / ${todos.size} done"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WsTextInput(
                value = todoDraft,
                placeholder = "Add a quick task...",
                onValueChange = onDraftChange,
                onDone = onAddTodo,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChippuColors.WsAccent)
                    .clickable(onClick = onAddTodo)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "Add",
                    color = ChippuColors.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (todos.isEmpty()) {
            Text(
                text = "No tasks yet — add one above.",
                color = ChippuColors.WsMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                todos.forEach { todo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ChippuColors.WsBg, RoundedCornerShape(9.dp))
                            .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (todo.done) ChippuColors.WsAccent else ChippuColors.White
                                )
                                .border(
                                    1.5.dp,
                                    if (todo.done) ChippuColors.WsAccent else ChippuColors.WsBorder,
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable { onToggleTodo(todo.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (todo.done) {
                                Text(
                                    text = "✓",
                                    color = ChippuColors.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = todo.text,
                            color = if (todo.done) ChippuColors.WsMuted else ChippuColors.WsInk,
                            fontSize = 12.5.sp,
                            textDecoration = if (todo.done) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        SmallOutlineBtn(
                            label = "Focus",
                            onClick = { onFocusTodo(todo.text) }
                        )

                        Text(
                            text = "×",
                            color = ChippuColors.WsMuted,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onDeleteTodo(todo.id) }
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LogsCard(
    logs: List<LogEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    dateFilter: String,
    todayIso: String,
    onToggleTodayOrAll: () -> Unit,
    onPickDate: () -> Unit
) {
    val q = searchQuery.trim().lowercase(Locale.US)
    val filtered = remember(logs, q, dateFilter) {
        logs.filter { entry ->
            val matchDate = dateFilter.isEmpty() || entry.date == dateFilter
            val matchQuery = q.isEmpty() ||
                entry.task.lowercase(Locale.US).contains(q) ||
                entry.status.lowercase(Locale.US).contains(q)
            matchDate && matchQuery
        }
    }

    WsCard(
        title = if (dateFilter == todayIso) "Today's Log" else if (dateFilter.isEmpty()) "All Logs" else "Logs ($dateFilter)",
        trailing = "${filtered.size} saved"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WsTextInput(
                value = searchQuery,
                placeholder = "Search logs...",
                onValueChange = onSearchChange,
                onDone = {},
                modifier = Modifier.weight(1f)
            )
            SmallOutlineBtn(
                label = if (dateFilter.isEmpty()) "All dates" else dateFilter,
                onClick = onPickDate
            )
            SmallOutlineBtn(
                label = if (dateFilter.isEmpty()) "Today" else "All",
                onClick = onToggleTodayOrAll
            )
        }

        if (filtered.isEmpty()) {
            Text(
                text = "No matching sessions logged.",
                color = ChippuColors.WsMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filtered.take(30).forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ChippuColors.WsBg, RoundedCornerShape(8.dp))
                            .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (entry.completed) Color(0xFF4F9D38) else ChippuColors.Coral
                                    )
                            )
                            Text(
                                text = entry.task.ifEmpty { "(no label)" },
                                color = ChippuColors.WsInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (dateFilter.isEmpty()) {
                                "${entry.plannedMinutes}m · ${entry.date.takeLast(5)} ${entry.time}"
                            } else {
                                "${entry.plannedMinutes}m · ${entry.time}"
                            },
                            color = ChippuColors.WsMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WsTextInput(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(ChippuColors.White, RoundedCornerShape(8.dp))
            .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = ChippuColors.WsMuted.copy(alpha = 0.75f),
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(ChippuColors.WsAccent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            textStyle = TextStyle(
                color = ChippuColors.WsInk,
                fontSize = 12.sp
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SmallOutlineBtn(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(ChippuColors.WsSurface)
            .border(1.dp, ChippuColors.WsBorder, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = ChippuColors.WsInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = ChippuColors.WsInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ChippuColors.White,
                checkedTrackColor = ChippuColors.WsAccent,
                uncheckedThumbColor = ChippuColors.WsMuted,
                uncheckedTrackColor = ChippuColors.WsSurfaceAlt,
                uncheckedBorderColor = ChippuColors.WsBorder
            )
        )
    }
}
