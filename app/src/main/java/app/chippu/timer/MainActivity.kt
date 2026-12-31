package app.chippu.timer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chippu.timer.data.ChippuSettings
import app.chippu.timer.data.LogEntry
import app.chippu.timer.data.LogMode
import app.chippu.timer.data.MarkdownLogger
import app.chippu.timer.data.SettingsStore
import app.chippu.timer.timer.PomodoroService
import app.chippu.timer.timer.TimerPhase
import app.chippu.timer.ui.BuddyCatalog
import app.chippu.timer.ui.BuddyStage
import app.chippu.timer.ui.ChippuColors
import app.chippu.timer.ui.WorkspaceScreen
import kotlin.math.min

class MainActivity : ComponentActivity() {
    private lateinit var store: SettingsStore
    private var settingsState = mutableStateOf(ChippuSettings())
    private var logsState = mutableStateOf<List<LogEntry>>(emptyList())

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            persistTreePermission(uri)
            val folderName = DocumentsContract.getTreeDocumentId(uri).substringAfterLast('/').ifEmpty { "vault" }
            val label = "$folderName/${MarkdownLogger.DEFAULT_FILENAME}"
            store.setLogDestination(uri.toString(), LogMode.FOLDER, label)
            refreshSettingsAndLogs()
        }
    }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri: Uri? ->
        if (uri != null) {
            persistFilePermission(uri)
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: MarkdownLogger.DEFAULT_FILENAME
            store.setLogDestination(uri.toString(), LogMode.FILE, label)
            refreshSettingsAndLogs()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SettingsStore(this)
        refreshSettingsAndLogs()
        PomodoroService.setEndChime(settingsState.value.endChime)

        setContent {
            val settings = settingsState.value

            DisposableEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            ChippuScreen(
                settings = settings,
                logs = logsState.value,
                onSelectAvatar = { id ->
                    store.setAvatar(id)
                    settingsState.value = store.load()
                },
                onUpdateScale = { scale ->
                    store.setWidgetScale(scale)
                    settingsState.value = store.load()
                },
                onToggleEndChime = { enabled ->
                    store.setEndChime(enabled)
                    PomodoroService.setEndChime(enabled)
                    settingsState.value = store.load()
                },
                onToggleKeepScreenOn = { enabled ->
                    store.setKeepScreenOn(enabled)
                    settingsState.value = store.load()
                },
                onUpdateTodos = { todos ->
                    store.setTodos(todos)
                    settingsState.value = store.load()
                },
                onUpdateLastMinutes = { mins ->
                    store.setLastMinutes(mins)
                    settingsState.value = store.load()
                },
                onPickFolder = { folderPickerLauncher.launch(null) },
                onPickFile = { filePickerLauncher.launch(MarkdownLogger.DEFAULT_FILENAME) },
                onResetDefaultLog = {
                    store.resetLogDestination()
                    refreshSettingsAndLogs()
                },
                onOpenWorkspace = {
                    logsState.value = MarkdownLogger.readEntries(this, settingsState.value)
                },
                onStartTimer = { mins, task ->
                    ensureNotificationPermission()
                    store.setLastMinutes(mins)
                    settingsState.value = store.load()
                    PomodoroService.start(this, mins, task, settingsState.value.endChime)
                },
                onStopTimer = { PomodoroService.stop(this) },
                onAckAlarm = { PomodoroService.acknowledgeAlarm(this) },
                onLogSession = { completed, plannedMins, elapsedSec, task ->
                    val res = MarkdownLogger.appendEntry(
                        context = this,
                        settings = settingsState.value,
                        completed = completed,
                        plannedMinutes = plannedMins,
                        elapsedSeconds = elapsedSec,
                        task = task
                    )
                    res.onSuccess { dest ->
                        logsState.value = MarkdownLogger.readEntries(this, settingsState.value)
                        Toast.makeText(this, "Logged to $dest", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(this, "Log failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                    PomodoroService.reset(this)
                },
                onQuickLogSession = { mins, task ->
                    val res = MarkdownLogger.appendEntry(
                        context = this,
                        settings = settingsState.value,
                        completed = true,
                        plannedMinutes = mins,
                        elapsedSeconds = mins * 60,
                        task = task
                    )
                    res.onSuccess { dest ->
                        logsState.value = MarkdownLogger.readEntries(this, settingsState.value)
                        Toast.makeText(this, "Logged to $dest", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(this, "Log failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                },
                onSkipSession = { PomodoroService.reset(this) }
            )
        }
    }

    private fun refreshSettingsAndLogs() {
        val loaded = store.load()
        settingsState.value = loaded
        logsState.value = MarkdownLogger.readEntries(this, loaded)
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun persistTreePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
    }

    private fun persistFilePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
    }
}

@Composable
private fun ChippuScreen(
    settings: ChippuSettings,
    logs: List<LogEntry>,
    onSelectAvatar: (String) -> Unit,
    onUpdateScale: (Float) -> Unit,
    onToggleEndChime: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onUpdateTodos: (List<app.chippu.timer.data.TodoItem>) -> Unit,
    onUpdateLastMinutes: (Int) -> Unit,
    onPickFolder: () -> Unit,
    onPickFile: () -> Unit,
    onResetDefaultLog: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onStopTimer: () -> Unit,
    onAckAlarm: () -> Unit,
    onLogSession: (Boolean, Int, Int, String) -> Unit,
    onQuickLogSession: (Int, String) -> Unit,
    onSkipSession: () -> Unit
) {
    val snapshot by PomodoroService.state.collectAsState()
    var showWorkspace by remember { mutableStateOf(false) }
    var minutesText by remember(settings.lastMinutes) { mutableStateOf(settings.lastMinutes.toString()) }
    var taskText by remember { mutableStateOf("") }
    var blinkNonce by remember { mutableIntStateOf(0) }

    val buddy = BuddyCatalog.byId(settings.avatarId)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ChippuColors.BgCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val maxFitScale = min(
            (maxWidth.value - 12f) / 280f,
            (maxHeight.value - 24f) / 385f
        ).coerceIn(0.55f, 1.35f)
        val effectiveScale = min(settings.widgetScale, maxFitScale)

        BuddyStage(
            buddy = buddy,
            snapshot = snapshot,
            minutesText = minutesText,
            taskText = taskText,
            onMinutesChange = { minutesText = it },
            onTaskChange = { taskText = it },
            onStart = {
                val parsed = minutesText.toIntOrNull()?.coerceIn(1, 180) ?: 25
                minutesText = parsed.toString()
                blinkNonce++
                onStartTimer(parsed, taskText)
            },
            onStop = onStopTimer,
            onAckAlarm = onAckAlarm,
            onLog = {
                onLogSession(
                    snapshot.outcomeCompleted,
                    snapshot.plannedMinutes,
                    snapshot.elapsedSeconds,
                    snapshot.task
                )
                taskText = ""
            },
            onSkip = {
                taskText = ""
                onSkipSession()
            },
            scale = effectiveScale,
            blinkNonce = blinkNonce
        )

        // Subtle transparent top-right "•••" button matching Desktop widget
        Text(
            text = "•••",
            color = ChippuColors.BrownInk,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            letterSpacing = (-1).sp,
            style = TextStyle(
                shadow = Shadow(
                    color = Color.White.copy(alpha = 0.85f),
                    offset = Offset(1f, 1f),
                    blurRadius = 0f
                )
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clickable {
                    onOpenWorkspace()
                    showWorkspace = true
                }
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }

    if (showWorkspace) {
        WorkspaceScreen(
            settings = settings,
            logs = logs,
            activeTask = if (snapshot.phase == TimerPhase.TIMER && snapshot.task.isNotEmpty()) snapshot.task else taskText,
            activeMinutes = minutesText.toIntOrNull()?.coerceIn(1, 180) ?: settings.lastMinutes,
            onSelectModeMinutes = { mins ->
                minutesText = mins.toString()
                onUpdateLastMinutes(mins)
            },
            onLogCurrentSession = onQuickLogSession,
            onUpdateTodos = onUpdateTodos,
            onFocusTodo = { focusedTask, mins ->
                taskText = focusedTask.take(24)
                minutesText = mins.toString()
                onUpdateLastMinutes(mins)
                showWorkspace = false
            },
            onSelectAvatar = onSelectAvatar,
            onUpdateScale = onUpdateScale,
            onToggleEndChime = onToggleEndChime,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onPickFolder = onPickFolder,
            onPickFile = onPickFile,
            onResetDefaultLog = onResetDefaultLog,
            onClose = { showWorkspace = false }
        )
    }
}
